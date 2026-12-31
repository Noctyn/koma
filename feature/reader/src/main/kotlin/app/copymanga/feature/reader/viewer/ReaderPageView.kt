package app.copymanga.feature.reader.viewer

import android.content.Context
import android.graphics.Color
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.drawable.Animatable
import android.net.Uri
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.os.postDelayed
import androidx.core.view.isVisible
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ZoomStartPosition
import app.copymanga.feature.reader.decode.ImageProcessor
import app.copymanga.feature.reader.model.PageStatus
import coil3.asDrawable
import coil3.dispose
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import com.davemorrissey.labs.subscaleview.ImageSource
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.EASE_IN_OUT_QUAD
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.EASE_OUT_QUAD
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.SCALE_TYPE_FIT_HEIGHT
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.SCALE_TYPE_FIT_WIDTH
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.SCALE_TYPE_ORIGINAL_SIZE
import com.davemorrissey.labs.subscaleview.SubsamplingScaleImageView.SCALE_TYPE_SMART_FIT
import com.github.chrisbanes.photoview.PhotoView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

data class ReaderPageConfig(
    val cropBorders: Boolean = false,
    val scaleType: ImageScaleType = ImageScaleType.FIT_SCREEN,
    val zoomStartPosition: ZoomStartPosition = ZoomStartPosition.AUTOMATIC,
    val landscapeZoom: Boolean = true,
    val doubleTapZoom: Boolean = true,
    val dualPageSplit: Boolean = false,
    val dualPageSplitInvert: Boolean = false,
    val dualPageRotateToFit: Boolean = false,
    val dualPageRotateInvert: Boolean = false,
    val isRtl: Boolean = false,
    val autoBackground: Boolean = false,
    val fallbackBgColor: Int = Color.BLACK,
)

/**
 * Komikku-parity page view wrapping tiled [SubsamplingScaleImageView] (and [PhotoView] for GIFs):
 * - 5 ImageScaleTypes (FIT_SCREEN / FIT_WIDTH / FIT_HEIGHT / ORIGINAL / SMART_FIT)
 * - ZoomStartPosition (LEFT / CENTER / RIGHT / AUTOMATIC)
 * - Landscape double-page auto-zoom (`onPageSelected`)
 * - Zoomed pan-before-flip (`canPanLeft/Right/Up/Down`, `panLeft/Right/Up/Down`)
 * - Wide-image split & auto-rotate (`ImageProcessor`)
 * - Automatic edge background color extraction
 * - Long-tap callback for Save / Share page
 */
class ReaderPageView(
    context: Context,
    private val isWebtoon: Boolean,
) : FrameLayout(context) {

    private val viewScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var processJob: Job? = null
    private var bgColorJob: Job? = null
    private var animatedDisposable: coil3.request.Disposable? = null
    private val webtoonMinHeightPx: Int = (280 * resources.displayMetrics.density).toInt()

    private var imageContainer: View? = null
    private var primarySsiv: SubsamplingScaleImageView? = null
    private var loadedSignature: String? = null
    private var currentConfig: ReaderPageConfig = ReaderPageConfig()
    private var spineAlignment: Int = Gravity.CENTER
    private var activePointerCount: Int = 0

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        activePointerCount = when (ev.actionMasked) {
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> 0
            else -> ev.pointerCount
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (!isWebtoon && disallowIntercept && activePointerCount <= 1) {
            val ssiv = primarySsiv
            if (ssiv == null || !ssiv.isReady || ssiv.scale <= ssiv.minScale * 1.02f) {
                super.requestDisallowInterceptTouchEvent(false)
                return
            }
        }
        super.requestDisallowInterceptTouchEvent(disallowIntercept)
    }

    fun setSpineAlignment(gravity: Int) {
        if (spineAlignment == gravity) return
        spineAlignment = gravity
        primarySsiv?.let { updateSpreadSpineBounds(it) }
    }

    private fun updateSpreadSpineBounds(ssiv: SubsamplingScaleImageView) {
        if (isWebtoon) return
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return
        if (spineAlignment == Gravity.CENTER) {
            val lp = ssiv.layoutParams as? LayoutParams
            if (lp == null || lp.width != MATCH_PARENT || lp.gravity != Gravity.CENTER) {
                ssiv.layoutParams = LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER)
            }
            return
        }
        val sw = ssiv.sWidth
        val sh = ssiv.sHeight
        if (sw <= 0 || sh <= 0) return
        val fittedWidth = ((h.toFloat() * sw) / sh).toInt().coerceIn(1, w)
        val lp = ssiv.layoutParams as? LayoutParams
        if (lp == null || lp.width != fittedWidth || lp.gravity != spineAlignment) {
            ssiv.layoutParams = LayoutParams(fittedWidth, MATCH_PARENT, spineAlignment)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw || h != oldh) {
            primarySsiv?.let { ssiv ->
                post { updateSpreadSpineBounds(ssiv) }
            }
        }
    }
    private var currentSourceFile: File? = null

    private val progressContainer: LinearLayout
    private val progressText: TextView
    private val errorContainer: LinearLayout
    private val errorText: TextView

    var onRetryClick: (() -> Unit)? = null
    var onTap: ((x: Float, y: Float) -> Unit)? = null
    var onLongTap: ((File) -> Unit)? = null
    var onWideImageDetected: (() -> Unit)? = null
    var onUserZoom: (() -> Unit)? = null

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                onTap?.invoke(e.x, e.y)
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                currentSourceFile?.let { file -> onLongTap?.invoke(file) }
            }
        },
    )

    init {
        val dp = resources.displayMetrics.density
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, if (isWebtoon) WRAP_CONTENT else MATCH_PARENT)
        if (isWebtoon) {
            minimumHeight = (280 * dp).toInt()
        }

        progressContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pb = ProgressBar(context).apply { isIndeterminate = true }
            progressText = TextView(context).apply {
                setTextColor(Color.LTGRAY)
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(0, (8 * dp).toInt(), 0, 0)
            }
            addView(pb)
            addView(progressText)
        }
        addView(progressContainer, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))

        errorContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pad = (16 * dp).toInt()
            setPadding(pad, pad, pad, pad)
            isVisible = false
            errorText = TextView(context).apply {
                setTextColor(Color.LTGRAY)
                textSize = 13f
                gravity = Gravity.CENTER
            }
            val retryBtn = Button(context).apply {
                text = "重试加载"
                setOnClickListener { onRetryClick?.invoke() }
            }
            addView(errorText)
            addView(
                retryBtn,
                LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                    topMargin = (10 * dp).toInt()
                },
            )
        }
        addView(errorContainer, LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
    }

    fun getCurrentFile(): File? = currentSourceFile

    fun render(status: PageStatus, pageNumber: Int, config: ReaderPageConfig, splitHalf: Int = -1) {
        currentConfig = config
        if (!config.autoBackground) {
            setBackgroundColor(config.fallbackBgColor)
        }
        when (status) {
            is PageStatus.Queued -> {
                currentSourceFile = null
                progressContainer.isVisible = true
                progressText.text = "第 $pageNumber 页准备中..."
                errorContainer.isVisible = false
                imageContainer?.isVisible = false
            }
            is PageStatus.Loading -> {
                currentSourceFile = null
                progressContainer.isVisible = true
                progressText.text = if (status.progress > 0) {
                    "第 $pageNumber 页 · ${status.progress}%"
                } else {
                    "正在加载第 $pageNumber 页..."
                }
                errorContainer.isVisible = false
                imageContainer?.isVisible = false
            }
            is PageStatus.Error -> {
                currentSourceFile = null
                progressContainer.isVisible = false
                errorContainer.isVisible = true
                errorText.text = "第 $pageNumber 页加载失败\n${status.message}"
                imageContainer?.isVisible = false
            }
            is PageStatus.Ready -> {
                currentSourceFile = status.file
                errorContainer.isVisible = false
                val sig = buildString {
                    append(status.file.absolutePath)
                    append("|crop=").append(config.cropBorders)
                    append("|scale=").append(config.scaleType.value)
                    append("|zoom=").append(config.zoomStartPosition.value)
                    append("|split=").append(config.dualPageSplit).append(config.dualPageSplitInvert).append(':').append(splitHalf)
                    append("|rot=").append(config.dualPageRotateToFit).append(config.dualPageRotateInvert)
                    append("|rtl=").append(config.isRtl)
                    append("|autoBg=").append(config.autoBackground)
                }
                if (loadedSignature == sig && imageContainer?.isVisible == true) {
                    progressContainer.isVisible = false
                    return
                }
                loadedSignature = sig
                processJob?.cancel()
                bgColorJob?.cancel()
                if (status.isAnimated) {
                    showAnimatedImage(status.file)
                } else {
                    if (config.autoBackground) {
                        bgColorJob = viewScope.launch {
                            val bg = ImageProcessor.extractEdgeBackgroundColor(status.file)
                            setBackgroundColor(bg)
                        }
                    }
                    val needsProcess = config.dualPageSplit || config.dualPageRotateToFit || onWideImageDetected != null
                    if (!needsProcess) {
                        showSingleStaticImage(status.file, config)
                    } else {
                        processJob = viewScope.launch {
                            val processed = ImageProcessor.processForDisplay(
                                context = context,
                                sourceFile = status.file,
                                splitWide = config.dualPageSplit,
                                splitInvert = config.dualPageSplitInvert,
                                rotateWide = config.dualPageRotateToFit,
                                rotateInvert = config.dualPageRotateInvert,
                                isRtlOrder = config.isRtl,
                            )
                            if (processed.isWideSource) {
                                onWideImageDetected?.invoke()
                            }
                            if (processed.files.size > 1 && isWebtoon) {
                                showStackedSplitImages(processed.files, config)
                            } else if (processed.files.size > 1 && splitHalf in processed.files.indices) {
                                showSingleStaticImage(processed.files[splitHalf], config)
                            } else {
                                showSingleStaticImage(processed.files.first(), config)
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Triggers Komikku-style smooth landscape auto-zoom when a wide page becomes active in Pager mode.
     */
    fun onPageSelected(forward: Boolean) {
        val ssiv = primarySsiv ?: return
        if (isWebtoon || !currentConfig.landscapeZoom) return
        if (ssiv.isReady) {
            triggerLandscapeZoom(ssiv, forward)
        }
    }

    private fun triggerLandscapeZoom(ssiv: SubsamplingScaleImageView, forward: Boolean) {
        if (!currentConfig.landscapeZoom) return
        if (currentConfig.scaleType != ImageScaleType.FIT_SCREEN) return
        if (ssiv.sWidth <= ssiv.sHeight || ssiv.scale != ssiv.minScale) return

        ssiv.handler?.postDelayed(400) {
            if (!ssiv.isReady || ssiv.sHeight <= 0) return@postDelayed
            val startPos = resolvedZoomStart(currentConfig)
            val point = when (startPos) {
                ZoomStartPosition.LEFT -> if (forward) PointF(0f, 0f) else PointF(ssiv.sWidth.toFloat(), 0f)
                ZoomStartPosition.RIGHT -> if (forward) PointF(ssiv.sWidth.toFloat(), 0f) else PointF(0f, 0f)
                else -> ssiv.center ?: PointF(ssiv.sWidth / 2f, ssiv.sHeight / 2f)
            }
            val targetScale = (ssiv.height.toFloat() / ssiv.sHeight.toFloat()).coerceAtLeast(ssiv.scale * 1.3f)
            ssiv.animateScaleAndCenter(targetScale, point)
                ?.withDuration(450)
                ?.withEasing(EASE_IN_OUT_QUAD)
                ?.withInterruptible(true)
                ?.start()
        }
    }

    // ---- Pan-before-flip support for zoomed pager reading ----

    fun canPanLeft(): Boolean = canPan { it.left }
    fun canPanRight(): Boolean = canPan { it.right }
    fun canPanUp(): Boolean = canPan { it.top }
    fun canPanDown(): Boolean = canPan { it.bottom }

    private fun canPan(edge: (RectF) -> Float): Boolean {
        val view = primarySsiv ?: return false
        if (!view.isReady) return false
        val rect = RectF()
        view.getPanRemaining(rect)
        return edge(rect) > 4f
    }

    fun panLeft() = pan { c, v -> c.apply { x -= v.width / v.scale * 0.85f } }
    fun panRight() = pan { c, v -> c.apply { x += v.width / v.scale * 0.85f } }
    fun panUp() = pan { c, v -> c.apply { y -= v.height / v.scale * 0.85f } }
    fun panDown() = pan { c, v -> c.apply { y += v.height / v.scale * 0.85f } }

    private fun pan(compute: (PointF, SubsamplingScaleImageView) -> PointF) {
        val view = primarySsiv ?: return
        val current = view.center ?: return
        val target = compute(PointF(current.x, current.y), view)
        view.animateCenter(target)
            ?.withEasing(EASE_OUT_QUAD)
            ?.withDuration(240)
            ?.start()
    }

    private fun showSingleStaticImage(file: File, config: ReaderPageConfig) {
        val ssiv = (imageContainer as? SubsamplingScaleImageView) ?: run {
            clearImageContainer()
            val created = if (isWebtoon) {
                WebtoonSubsamplingImageView(context)
            } else {
                SubsamplingScaleImageView(context)
            }.apply {
                setMaxTileSize(4096)
                setMinimumTileDpi(180)
                setMinimumDpi(1)
                setPanLimit(SubsamplingScaleImageView.PAN_LIMIT_INSIDE)
                setDoubleTapZoomStyle(SubsamplingScaleImageView.ZOOM_FOCUS_CENTER)
                if (!isWebtoon) {
                    setOnTouchListener { _, ev ->
                        gestureDetector.onTouchEvent(ev)
                        false
                    }
                    setOnStateChangedListener(
                        object : SubsamplingScaleImageView.DefaultOnStateChangedListener() {
                            override fun onScaleChanged(newScale: Float, origin: Int) {
                                if (origin == SubsamplingScaleImageView.ORIGIN_TOUCH ||
                                    origin == SubsamplingScaleImageView.ORIGIN_DOUBLE_TAP_ZOOM
                                ) {
                                    onUserZoom?.invoke()
                                }
                            }
                        },
                    )
                }
            }
            imageContainer = created
            primarySsiv = created
            addView(created, 0, LayoutParams(MATCH_PARENT, MATCH_PARENT, spineAlignment))
            created
        }

        ssiv.setMinimumScaleType(resolveSsivScaleType(config))
        ssiv.setCropBorders(config.cropBorders)
        ssiv.setOnImageEventListener(
            object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                override fun onReady() {
                    progressContainer.isVisible = false
                    if (isWebtoon) {
                        minimumHeight = 0
                    } else {
                        updateSpreadSpineBounds(ssiv)
                        ssiv.maxScale = ssiv.scale * 5f
                        ssiv.setDoubleTapZoomScale(if (config.doubleTapZoom) ssiv.scale * 2f else ssiv.scale)
                        applyInitialZoomPosition(ssiv, config)
                    }
                }

                override fun onImageLoadError(e: Exception) {
                    progressContainer.isVisible = false
                    errorContainer.isVisible = true
                    errorText.text = "图片解码失败：${e.message ?: "格式不支持"}"
                }
            },
        )
        ssiv.isVisible = true
        ssiv.setImage(ImageSource.uri(context, Uri.fromFile(file)))
    }

    /**
     * When `dualPageSplit` is enabled in Webtoon mode, stacks both half-pages vertically inside a
     * LinearLayout so wide double-page spreads split cleanly into two full-width panels.
     */
    private fun showStackedSplitImages(files: List<File>, config: ReaderPageConfig) {
        clearImageContainer()
        val stack = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        }
        var loadedCount = 0
        files.forEach { halfFile ->
            val ssiv = WebtoonSubsamplingImageView(context).apply {
                setMaxTileSize(4096)
                setMinimumTileDpi(180)
                setMinimumDpi(1)
                setMinimumScaleType(SCALE_TYPE_FIT_WIDTH)
                setCropBorders(config.cropBorders)
                setOnImageEventListener(
                    object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                        override fun onReady() {
                            loadedCount++
                            if (loadedCount >= 1) {
                                progressContainer.isVisible = false
                                minimumHeight = 0
                            }
                        }

                        override fun onImageLoadError(e: Exception) {
                            progressContainer.isVisible = false
                            errorContainer.isVisible = true
                            errorText.text = "图片解码失败：${e.message ?: ""}"
                        }
                    },
                )
            }
            stack.addView(ssiv, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            ssiv.setImage(ImageSource.uri(context, Uri.fromFile(halfFile)))
        }
        imageContainer = stack
        primarySsiv = null
        addView(stack, 0, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun showAnimatedImage(file: File) {
        val iv = (imageContainer as? AppCompatImageView) ?: run {
            clearImageContainer()
            val created = if (isWebtoon) {
                AppCompatImageView(context).apply { adjustViewBounds = true }
            } else {
                PhotoView(context).apply {
                    adjustViewBounds = true
                    setOnPhotoTapListener { _, x, y ->
                        onTap?.invoke(x * width, y * height)
                    }
                    setOnLongClickListener {
                        currentSourceFile?.let { onLongTap?.invoke(it) }
                        true
                    }
                }
            }
            imageContainer = created
            primarySsiv = null
            addView(created, 0, LayoutParams(MATCH_PARENT, if (isWebtoon) WRAP_CONTENT else MATCH_PARENT))
            created
        }

        val request = ImageRequest.Builder(context)
            .data(file)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .allowHardware(false)
            .crossfade(false)
            .target(
                onSuccess = { result ->
                    val drawable = result.asDrawable(context.resources)
                    iv.setImageDrawable(drawable)
                    (drawable as? Animatable)?.start()
                    iv.isVisible = true
                    progressContainer.isVisible = false
                    if (isWebtoon) minimumHeight = 0
                },
            )
            .listener(
                onError = { _, err ->
                    progressContainer.isVisible = false
                    errorContainer.isVisible = true
                    errorText.text = "动图加载失败：${err.throwable.message ?: ""}"
                },
            )
            .build()
        animatedDisposable?.dispose()
        animatedDisposable = context.imageLoader.enqueue(request)
    }

    private fun resolveSsivScaleType(config: ReaderPageConfig): Int {
        if (isWebtoon) return SCALE_TYPE_FIT_WIDTH
        return when (config.scaleType) {
            ImageScaleType.FIT_SCREEN -> SCALE_TYPE_CENTER_INSIDE
            ImageScaleType.FIT_WIDTH -> SCALE_TYPE_FIT_WIDTH
            ImageScaleType.FIT_HEIGHT -> SCALE_TYPE_FIT_HEIGHT
            ImageScaleType.ORIGINAL -> SCALE_TYPE_ORIGINAL_SIZE
            ImageScaleType.SMART_FIT -> SCALE_TYPE_SMART_FIT
        }
    }

    private fun resolvedZoomStart(config: ReaderPageConfig): ZoomStartPosition {
        return when (config.zoomStartPosition) {
            ZoomStartPosition.AUTOMATIC -> if (config.isRtl) ZoomStartPosition.RIGHT else ZoomStartPosition.LEFT
            else -> config.zoomStartPosition
        }
    }

    private fun applyInitialZoomPosition(ssiv: SubsamplingScaleImageView, config: ReaderPageConfig) {
        when (resolvedZoomStart(config)) {
            ZoomStartPosition.LEFT -> ssiv.setScaleAndCenter(ssiv.scale, PointF(0f, 0f))
            ZoomStartPosition.RIGHT -> ssiv.setScaleAndCenter(ssiv.scale, PointF(ssiv.sWidth.toFloat(), 0f))
            ZoomStartPosition.CENTER, ZoomStartPosition.AUTOMATIC -> ssiv.setScaleAndCenter(ssiv.scale, ssiv.center)
        }
    }

    private fun clearImageContainer() {
        animatedDisposable?.dispose()
        animatedDisposable = null
        when (val v = imageContainer) {
            is SubsamplingScaleImageView -> v.recycle()
            is AppCompatImageView -> {
                (v.drawable as? Animatable)?.stop()
                v.setImageDrawable(null)
                v.dispose()
            }
            is LinearLayout -> {
                for (i in 0 until v.childCount) {
                    (v.getChildAt(i) as? SubsamplingScaleImageView)?.recycle()
                }
            }
        }
        imageContainer?.let { removeView(it) }
        imageContainer = null
        primarySsiv = null
    }

    fun recycle() {
        processJob?.cancel()
        processJob = null
        bgColorJob?.cancel()
        bgColorJob = null
        loadedSignature = null
        currentSourceFile = null
        if (isWebtoon) {
            minimumHeight = webtoonMinHeightPx
        }
        clearImageContainer()
    }

    override fun onDetachedFromWindow() {
        processJob?.cancel()
        bgColorJob?.cancel()
        animatedDisposable?.dispose()
        animatedDisposable = null
        super.onDetachedFromWindow()
    }
}

/**
 * Side-by-side two-page spread view for landscape / tablet double-page pager mode.
 */
class DoublePageSpreadView(
    context: Context,
    private val isRtl: Boolean,
) : LinearLayout(context) {

    val firstView = ReaderPageView(context, isWebtoon = false)
    val secondView = ReaderPageView(context, isWebtoon = false)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        val lp = LayoutParams(0, MATCH_PARENT, 1f)
        if (isRtl) {
            secondView.setSpineAlignment(Gravity.END)
            firstView.setSpineAlignment(Gravity.START)
            addView(secondView, lp)
            addView(firstView, lp)
        } else {
            firstView.setSpineAlignment(Gravity.END)
            secondView.setSpineAlignment(Gravity.START)
            addView(firstView, lp)
            addView(secondView, lp)
        }
    }

    fun setHasSecondPage(hasSecond: Boolean) {
        secondView.isVisible = hasSecond
        if (hasSecond) {
            firstView.setSpineAlignment(if (isRtl) Gravity.START else Gravity.END)
            secondView.setSpineAlignment(if (isRtl) Gravity.END else Gravity.START)
        } else {
            firstView.setSpineAlignment(Gravity.CENTER)
        }
    }

    fun recycle() {
        firstView.recycle()
        secondView.recycle()
    }
}

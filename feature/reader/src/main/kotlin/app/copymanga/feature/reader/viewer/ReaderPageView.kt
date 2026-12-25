package app.copymanga.feature.reader.viewer

import android.content.Context
import android.graphics.Color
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
import androidx.core.view.isVisible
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
import com.github.chrisbanes.photoview.PhotoView
import java.io.File

/**
 * Displays a single comic page using tiled [SubsamplingScaleImageView] (zero-OOM even for
 * ultra-tall webtoon strips) or [PhotoView]/[AppCompatImageView] for animated GIFs,
 * with built-in loading progress and error retry controls.
 */
class ReaderPageView(
    context: Context,
    private val isWebtoon: Boolean,
) : FrameLayout(context) {

    private var imageView: View? = null
    private var loadedFilePath: String? = null
    private var loadedCropBorders: Boolean = false

    private val progressContainer: LinearLayout
    private val progressText: TextView
    private val errorContainer: LinearLayout
    private val errorText: TextView

    var onRetryClick: (() -> Unit)? = null
    var onTap: ((x: Float, y: Float) -> Unit)? = null

    private val tapDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                onTap?.invoke(e.x, e.y)
                return true
            }
        },
    )

    init {
        val dp = resources.displayMetrics.density
        val minHeightPx = if (isWebtoon) (280 * dp).toInt() else MATCH_PARENT
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, if (isWebtoon) WRAP_CONTENT else MATCH_PARENT)
        if (isWebtoon) {
            minimumHeight = minHeightPx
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

    fun render(status: PageStatus, pageNumber: Int, cropBorders: Boolean) {
        when (status) {
            is PageStatus.Queued -> {
                progressContainer.isVisible = true
                progressText.text = "第 $pageNumber 页准备中..."
                errorContainer.isVisible = false
                imageView?.isVisible = false
            }
            is PageStatus.Loading -> {
                progressContainer.isVisible = true
                progressText.text = if (status.progress > 0) {
                    "第 $pageNumber 页 · ${status.progress}%"
                } else {
                    "正在加载第 $pageNumber 页..."
                }
                errorContainer.isVisible = false
                imageView?.isVisible = false
            }
            is PageStatus.Error -> {
                progressContainer.isVisible = false
                errorContainer.isVisible = true
                errorText.text = "第 $pageNumber 页加载失败\n${status.message}"
                imageView?.isVisible = false
            }
            is PageStatus.Ready -> {
                errorContainer.isVisible = false
                if (loadedFilePath == status.file.absolutePath && loadedCropBorders == cropBorders && imageView?.isVisible == true) {
                    progressContainer.isVisible = false
                    return
                }
                loadedFilePath = status.file.absolutePath
                loadedCropBorders = cropBorders
                if (status.isAnimated) {
                    showAnimatedImage(status.file)
                } else {
                    showStaticImage(status.file, cropBorders)
                }
            }
        }
    }

    private fun showStaticImage(file: File, cropBorders: Boolean) {
        val ssiv = (imageView as? SubsamplingScaleImageView) ?: run {
            imageView?.let { removeView(it) }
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
                    setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE)
                    setOnTouchListener { _, ev ->
                        tapDetector.onTouchEvent(ev)
                        false
                    }
                } else {
                    setMinimumScaleType(SubsamplingScaleImageView.SCALE_TYPE_FIT_WIDTH)
                }
            }
            imageView = created
            addView(created, 0, LayoutParams(MATCH_PARENT, MATCH_PARENT))
            created
        }

        ssiv.setCropBorders(cropBorders)
        ssiv.setOnImageEventListener(
            object : SubsamplingScaleImageView.DefaultOnImageEventListener() {
                override fun onReady() {
                    progressContainer.isVisible = false
                    if (isWebtoon) {
                        minimumHeight = 0
                    } else {
                        ssiv.maxScale = ssiv.scale * 5f
                        ssiv.setDoubleTapZoomScale(ssiv.scale * 2f)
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

    private fun showAnimatedImage(file: File) {
        val iv = (imageView as? AppCompatImageView) ?: run {
            imageView?.let { removeView(it) }
            val created = if (isWebtoon) {
                AppCompatImageView(context).apply { adjustViewBounds = true }
            } else {
                PhotoView(context).apply {
                    adjustViewBounds = true
                    setOnPhotoTapListener { _, x, y ->
                        onTap?.invoke(x * width, y * height)
                    }
                }
            }
            imageView = created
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
        context.imageLoader.enqueue(request)
    }

    fun recycle() {
        loadedFilePath = null
        when (val v = imageView) {
            is SubsamplingScaleImageView -> v.recycle()
            is AppCompatImageView -> v.dispose()
        }
        imageView?.isVisible = false
    }
}

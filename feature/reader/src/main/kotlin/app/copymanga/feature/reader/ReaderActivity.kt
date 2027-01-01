package app.copymanga.feature.reader

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.prefs.ColorFilterBlendMode
import app.copymanga.core.data.prefs.DoublePageMode
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.TappingInvertMode
import app.copymanga.core.data.prefs.ZoomStartPosition
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmOptionPickerSheet
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSheetOption
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmTheme
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.rememberSystemAnimationsEnabled
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.feature.reader.decode.ImageProcessor
import app.copymanga.feature.reader.model.ReaderChapterItem
import app.copymanga.feature.reader.viewer.PagerViewer
import app.copymanga.feature.reader.viewer.ReaderPageConfig
import app.copymanga.feature.reader.viewer.WebtoonViewer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.koin.android.ext.android.get
import java.io.File

class ReaderActivity : ComponentActivity() {

    private lateinit var viewModel: ReaderViewModel
    private lateinit var readerPrefs: ReaderPreferences
    private lateinit var copyPrefs: CopyMangaPreferences
    private lateinit var chapterStorage: ChapterStorage

    private var activeWebtoonViewer: WebtoonViewer? = null
    private var activePagerViewer: PagerViewer? = null
    private var activeReadingMode: ReadingMode = ReadingMode.WEBTOON
    private var onToggleOverlayKey: (() -> Unit)? = null
    private var onOpenChaptersKey: (() -> Unit)? = null
    private var onOpenSettingsKey: (() -> Unit)? = null
    private var onDismissActivePanelKey: (() -> Boolean)? = null
    private var lastWheelStepMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        readerPrefs = get()
        copyPrefs = get()
        chapterStorage = get()

        val comicPathWord = intent.getStringExtra(EXTRA_COMIC_PATH_WORD).orEmpty()
        val comicTitle = intent.getStringExtra(EXTRA_COMIC_TITLE).orEmpty()
        val comicCover = intent.getStringExtra(EXTRA_COMIC_COVER).orEmpty()
        val chapterUuid = intent.getStringExtra(EXTRA_CHAPTER_UUID).orEmpty()
        val chapterName = intent.getStringExtra(EXTRA_CHAPTER_NAME).orEmpty()
        val startPage = intent.getIntExtra(EXTRA_START_PAGE, 0)

        if (comicPathWord.isBlank() || chapterUuid.isBlank()) {
            Toast.makeText(this, "章节参数缺失", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        viewModel = ReaderViewModel(
            comicPathWord = comicPathWord,
            comicTitle = comicTitle,
            comicCover = comicCover,
            initialChapterUuid = chapterUuid,
            initialChapterName = chapterName,
            initialStartPage = startPage,
            apiService = get<CopyMangaApiService>(),
            baseClient = get<OkHttpClient>(),
            copyMangaPreferences = copyPrefs,
            readerPreferences = readerPrefs,
            storage = chapterStorage,
            bookshelfRepository = get<BookshelfRepository>(),
            historyRepository = get<HistoryRepository>(),
        )

        setContent {
            val reduceMotionPref by remember { copyPrefs.reduceMotion().changes() }
                .collectAsState(initial = copyPrefs.reduceMotion().get())
            val systemAnimationsEnabled by rememberSystemAnimationsEnabled()
            CmTheme(
                darkTheme = true,
                glassEnabled = false,
                reducedMotion = reduceMotionPref || !systemAnimationsEnabled,
                feedbackBottomInset = 76.dp,
            ) {
                ReaderScreenContent()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (readerPrefs.volumeKeysEnabled().get()) {
            val inverted = readerPrefs.volumeKeysInverted().get()
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    stepPage(forward = !inverted)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    stepPage(forward = inverted)
                    return true
                }
            }
        }
        val isRtl = activeReadingMode == ReadingMode.RIGHT_TO_LEFT
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                stepPage(forward = !isRtl)
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                stepPage(forward = isRtl)
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                stepPage(forward = true)
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                stepPage(forward = false)
                return true
            }
            KeyEvent.KEYCODE_SPACE -> {
                val shiftPressed = event?.isShiftPressed == true
                stepPage(forward = !shiftPressed)
                return true
            }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_M -> {
                onToggleOverlayKey?.invoke()
                return true
            }
            KeyEvent.KEYCODE_L -> {
                onOpenChaptersKey?.invoke()
                return true
            }
            KeyEvent.KEYCODE_S -> {
                onOpenSettingsKey?.invoke()
                return true
            }
            KeyEvent.KEYCODE_ESCAPE -> {
                if (onDismissActivePanelKey?.invoke() == true) {
                    return true
                }
                finish()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
        if (event != null &&
            event.action == MotionEvent.ACTION_SCROLL &&
            event.isFromSource(InputDevice.SOURCE_CLASS_POINTER) &&
            activePagerViewer != null
        ) {
            val vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            val now = System.currentTimeMillis()
            if (vScroll != 0f && now - lastWheelStepMs > 180L) {
                lastWheelStepMs = now
                stepPage(forward = vScroll < 0f)
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    private fun stepPage(forward: Boolean) {
        activeWebtoonViewer?.scrollByPage(forward)
        activePagerViewer?.stepPage(forward)
    }

    private fun setImmersiveBars(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun applyOrientation(orientation: ReaderOrientation) {
        requestedOrientation = when (orientation) {
            ReaderOrientation.FREE -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ReaderOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ReaderOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun applyBrightness(enabled: Boolean, value: Int) {
        val lp = window.attributes
        lp.screenBrightness = if (!enabled) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else if (value <= 0) {
            0.01f
        } else {
            (value / 100f).coerceIn(0.01f, 1f)
        }
        window.attributes = lp
    }

    private fun applyCutoutMode(shortEdges: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = if (shortEdges) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            }
            window.attributes = lp
        }
    }

    private fun applyHardwareColorMatrix(view: View, grayscale: Boolean, inverted: Boolean) {
        val desiredState = (if (grayscale) 1 else 0) or (if (inverted) 2 else 0)
        if (view.tag == desiredState) return
        view.tag = desiredState
        if (!grayscale && !inverted) {
            view.setLayerType(View.LAYER_TYPE_NONE, null)
            return
        }
        val matrix = ColorMatrix()
        if (grayscale) {
            matrix.setSaturation(0f)
        }
        if (inverted) {
            val inv = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, 0f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            matrix.postConcat(inv)
        }
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        view.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
    }

    override fun onStop() {
        if (::viewModel.isInitialized) {
            viewModel.flushProgress()
        }
        super.onStop()
    }

    override fun onDestroy() {
        activeWebtoonViewer?.destroy()
        activePagerViewer?.destroy()
        activeWebtoonViewer = null
        activePagerViewer = null
        if (::viewModel.isInitialized) {
            viewModel.destroy()
        }
        super.onDestroy()
    }

    private data class LongPressPageTarget(
        val chapterUuid: String,
        val chapterName: String,
        val pageIndex: Int,
        val file: File,
        val info: String,
    )

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun ReaderScreenContent() {
        val state by viewModel.state.collectAsState()
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current

        val globalModeVal by remember { readerPrefs.defaultReadingMode().changes() }
            .collectAsState(initial = readerPrefs.defaultReadingMode().get())
        val comicModeOverride by remember(viewModel.comicPathWord) {
            readerPrefs.comicReadingMode(viewModel.comicPathWord).changes()
        }.collectAsState(initial = readerPrefs.comicReadingMode(viewModel.comicPathWord).get())

        val globalOrientVal by remember { readerPrefs.defaultOrientation().changes() }
            .collectAsState(initial = readerPrefs.defaultOrientation().get())
        val comicOrientOverride by remember(viewModel.comicPathWord) {
            readerPrefs.comicOrientation(viewModel.comicPathWord).changes()
        }.collectAsState(initial = readerPrefs.comicOrientation(viewModel.comicPathWord).get())

        val scaleTypeVal by remember { readerPrefs.imageScaleType().changes() }
            .collectAsState(initial = readerPrefs.imageScaleType().get())
        val zoomStartVal by remember { readerPrefs.zoomStartPosition().changes() }
            .collectAsState(initial = readerPrefs.zoomStartPosition().get())
        val landscapeZoom by remember { readerPrefs.landscapeZoom().changes() }
            .collectAsState(initial = readerPrefs.landscapeZoom().get())
        val doubleTapZoom by remember { readerPrefs.doubleTapZoom().changes() }
            .collectAsState(initial = readerPrefs.doubleTapZoom().get())
        val dualPageSplit by remember { readerPrefs.dualPageSplit().changes() }
            .collectAsState(initial = readerPrefs.dualPageSplit().get())
        val dualPageSplitWebtoon by remember { readerPrefs.dualPageSplitWebtoon().changes() }
            .collectAsState(initial = readerPrefs.dualPageSplitWebtoon().get())
        val dualPageSplitInvert by remember { readerPrefs.dualPageSplitInvert().changes() }
            .collectAsState(initial = readerPrefs.dualPageSplitInvert().get())
        val dualPageRotate by remember { readerPrefs.dualPageRotateToFit().changes() }
            .collectAsState(initial = readerPrefs.dualPageRotateToFit().get())
        val dualPageRotateWebtoon by remember { readerPrefs.dualPageRotateToFitWebtoon().changes() }
            .collectAsState(initial = readerPrefs.dualPageRotateToFitWebtoon().get())
        val dualPageRotateInvert by remember { readerPrefs.dualPageRotateInvert().changes() }
            .collectAsState(initial = readerPrefs.dualPageRotateInvert().get())
        val doublePagesLegacy by remember { readerPrefs.doublePages().changes() }
            .collectAsState(initial = readerPrefs.doublePages().get())
        val doublePageModeRaw by remember { readerPrefs.doublePageMode().changes() }
            .collectAsState(initial = readerPrefs.doublePageMode().get())
        val doublePageMode = remember(doublePageModeRaw, doublePagesLegacy) {
            readerPrefs.resolveDoublePageMode(doublePageModeRaw, doublePagesLegacy)
        }
        val shiftDoublePage by remember { readerPrefs.shiftDoublePage().changes() }
            .collectAsState(initial = readerPrefs.shiftDoublePage().get())

        val sidePadding by remember { readerPrefs.webtoonSidePadding().changes() }
            .collectAsState(initial = readerPrefs.webtoonSidePadding().get())
        val webtoonGaps by remember { readerPrefs.webtoonGaps().changes() }
            .collectAsState(initial = readerPrefs.webtoonGaps().get())
        val webtoonDisableZoomOut by remember { readerPrefs.webtoonDisableZoomOut().changes() }
            .collectAsState(initial = readerPrefs.webtoonDisableZoomOut().get())
        val autoScrollSpeed by remember { readerPrefs.autoScrollSpeed().changes() }
            .collectAsState(initial = readerPrefs.autoScrollSpeed().get())

        val tapZoneVal by remember { readerPrefs.tapZoneLayout().changes() }
            .collectAsState(initial = readerPrefs.tapZoneLayout().get())
        val invertTappingLegacy by remember { readerPrefs.invertTapping().changes() }
            .collectAsState(initial = readerPrefs.invertTapping().get())
        val tappingInvertModeRaw by remember { readerPrefs.tappingInvertMode().changes() }
            .collectAsState(initial = readerPrefs.tappingInvertMode().get())
        val tappingInvertMode = remember(tappingInvertModeRaw, invertTappingLegacy) {
            readerPrefs.resolveTappingInvertMode(tappingInvertModeRaw, invertTappingLegacy)
        }
        val navigateToPan by remember { readerPrefs.navigateToPan().changes() }
            .collectAsState(initial = readerPrefs.navigateToPan().get())
        val volumeKeys by remember { readerPrefs.volumeKeysEnabled().changes() }
            .collectAsState(initial = readerPrefs.volumeKeysEnabled().get())
        val volumeKeysInverted by remember { readerPrefs.volumeKeysInverted().changes() }
            .collectAsState(initial = readerPrefs.volumeKeysInverted().get())
        val cropBorders by remember { readerPrefs.cropBorders().changes() }
            .collectAsState(initial = readerPrefs.cropBorders().get())
        val cropBordersWebtoon by remember { readerPrefs.cropBordersWebtoon().changes() }
            .collectAsState(initial = readerPrefs.cropBordersWebtoon().get())
        val keepScreenOn by remember { readerPrefs.keepScreenOn().changes() }
            .collectAsState(initial = readerPrefs.keepScreenOn().get())
        val cutoutShortEdges by remember { readerPrefs.cutoutShortEdges().changes() }
            .collectAsState(initial = readerPrefs.cutoutShortEdges().get())
        val showPageNumber by remember { readerPrefs.showPageNumber().changes() }
            .collectAsState(initial = readerPrefs.showPageNumber().get())
        val bgVal by remember { readerPrefs.backgroundColor().changes() }
            .collectAsState(initial = readerPrefs.backgroundColor().get())

        val customBrightness by remember { readerPrefs.customBrightness().changes() }
            .collectAsState(initial = readerPrefs.customBrightness().get())
        val customBrightnessValue by remember { readerPrefs.customBrightnessValue().changes() }
            .collectAsState(initial = readerPrefs.customBrightnessValue().get())
        val colorFilter by remember { readerPrefs.colorFilter().changes() }
            .collectAsState(initial = readerPrefs.colorFilter().get())
        val colorFilterValue by remember { readerPrefs.colorFilterValue().changes() }
            .collectAsState(initial = readerPrefs.colorFilterValue().get())
        val colorFilterBlendVal by remember { readerPrefs.colorFilterBlendMode().changes() }
            .collectAsState(initial = readerPrefs.colorFilterBlendMode().get())
        val grayscale by remember { readerPrefs.grayscale().changes() }
            .collectAsState(initial = readerPrefs.grayscale().get())
        val invertedColors by remember { readerPrefs.invertedColors().changes() }
            .collectAsState(initial = readerPrefs.invertedColors().get())

        val imageQuality by remember { copyPrefs.imageQuality().changes() }
            .collectAsState(initial = copyPrefs.imageQuality().get())
        val useWebp by remember { copyPrefs.useWebp().changes() }
            .collectAsState(initial = copyPrefs.useWebp().get())
        val token by remember { copyPrefs.token().changes() }
            .collectAsState(initial = copyPrefs.token().get())

        val readingMode = ReadingMode.fromValue(if (comicModeOverride >= 0) comicModeOverride else globalModeVal)
        val orientation = ReaderOrientation.fromValue(if (comicOrientOverride >= 0) comicOrientOverride else globalOrientVal)
        val scaleType = ImageScaleType.fromValue(scaleTypeVal)
        val zoomStart = ZoomStartPosition.fromValue(zoomStartVal)
        val tapZone = TapZoneLayout.fromValue(tapZoneVal)
        val readerBg = ReaderBackground.fromValue(bgVal)
        val blendMode = ColorFilterBlendMode.fromValue(colorFilterBlendVal)

        val fallbackBgInt = when (readerBg) {
            ReaderBackground.BLACK, ReaderBackground.AUTO -> AndroidColor.BLACK
            ReaderBackground.DARK_GRAY -> AndroidColor.rgb(24, 28, 34)
            ReaderBackground.WHITE -> AndroidColor.WHITE
        }

        val isWebtoonMode = readingMode == ReadingMode.WEBTOON
        val effectiveCropBorders = if (isWebtoonMode) cropBordersWebtoon else cropBorders
        val effectiveDualPageSplit = if (isWebtoonMode) dualPageSplitWebtoon else dualPageSplit
        val effectiveDualPageRotate = if (isWebtoonMode) dualPageRotateWebtoon else dualPageRotate

        val pageConfig = remember(
            effectiveCropBorders, scaleType, zoomStart, landscapeZoom, doubleTapZoom,
            effectiveDualPageSplit, dualPageSplitInvert, effectiveDualPageRotate, dualPageRotateInvert,
            readingMode, readerBg, fallbackBgInt,
        ) {
            ReaderPageConfig(
                cropBorders = effectiveCropBorders,
                scaleType = scaleType,
                zoomStartPosition = zoomStart,
                landscapeZoom = landscapeZoom,
                doubleTapZoom = doubleTapZoom,
                dualPageSplit = effectiveDualPageSplit,
                dualPageSplitInvert = dualPageSplitInvert,
                dualPageRotateToFit = effectiveDualPageRotate,
                dualPageRotateInvert = dualPageRotateInvert,
                isRtl = readingMode == ReadingMode.RIGHT_TO_LEFT,
                autoBackground = readerBg == ReaderBackground.AUTO,
                fallbackBgColor = fallbackBgInt,
            )
        }

        val containerSize = LocalWindowInfo.current.containerSize
        val density = LocalDensity.current
        val windowWidthDp = with(density) { containerSize.width.toDp() }
        val windowHeightDp = with(density) { containerSize.height.toDp() }
        val isTabletLandscape = windowWidthDp >= 840.dp && windowWidthDp > windowHeightDp

        val effectiveDoublePages = doublePageMode.isEffective(isTabletLandscape) &&
            (readingMode == ReadingMode.LEFT_TO_RIGHT || readingMode == ReadingMode.RIGHT_TO_LEFT) &&
            !dualPageSplit
        val effectivePagerSplit = dualPageSplit && readingMode != ReadingMode.WEBTOON
        LaunchedEffect(effectiveDoublePages, shiftDoublePage, effectivePagerSplit) {
            viewModel.updateLayoutFlags(
                doublePages = effectiveDoublePages,
                shiftDoublePage = shiftDoublePage,
                pagerDualSplit = effectivePagerSplit,
            )
        }

        // Immersive entry by default; only bottom page capsule provides position cue.
        var overlayVisible by remember { mutableStateOf(false) }
        var showImmersiveHint by remember { mutableStateOf(false) }
        var showSettingsSheet by remember { mutableStateOf(false) }
        var settingsInitialTab by remember { mutableIntStateOf(0) }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showRoastSheet by remember { mutableStateOf(false) }
        var roastAutoFocus by remember { mutableStateOf(false) }
        var showChaptersSheet by remember { mutableStateOf(false) }
        var showModePicker by remember { mutableStateOf(false) }
        var moreMenuExpanded by remember { mutableStateOf(false) }
        var autoScrollPaused by remember { mutableStateOf(false) }
        var longPressTarget by remember { mutableStateOf<LongPressPageTarget?>(null) }
        var tapGuideTrigger by remember { mutableIntStateOf(0) }
        var tapGuideVisible by remember { mutableStateOf(false) }
        var pageActionBusy by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!readerPrefs.readerChromeHintShown().get()) {
                readerPrefs.readerChromeHintShown().set(true)
                showImmersiveHint = true
                delay(2500L)
                showImmersiveHint = false
            }
        }

        DisposableEffect(readingMode) {
            activeReadingMode = readingMode
            onToggleOverlayKey = { overlayVisible = !overlayVisible }
            onOpenChaptersKey = {
                showSettingsSheet = false
                showRoastSheet = false
                showChaptersSheet = !showChaptersSheet
            }
            onOpenSettingsKey = {
                showChaptersSheet = false
                showRoastSheet = false
                showSettingsSheet = !showSettingsSheet
            }
            onDismissActivePanelKey = {
                when {
                    showModePicker -> { showModePicker = false; true }
                    showQualityDialog -> { showQualityDialog = false; true }
                    longPressTarget != null -> { longPressTarget = null; true }
                    showSettingsSheet -> { showSettingsSheet = false; true }
                    showChaptersSheet -> { showChaptersSheet = false; true }
                    showRoastSheet -> { showRoastSheet = false; true }
                    overlayVisible -> { overlayVisible = false; true }
                    else -> false
                }
            }
            onDispose {
                onToggleOverlayKey = null
                onOpenChaptersKey = null
                onOpenSettingsKey = null
                onDismissActivePanelKey = null
            }
        }

        // Android hardware back priority: sheets handle their own Dialog back; then non-dialog panels -> overlay -> exit
        BackHandler {
            when {
                longPressTarget != null -> longPressTarget = null
                showChaptersSheet -> showChaptersSheet = false
                showSettingsSheet -> showSettingsSheet = false
                showRoastSheet -> showRoastSheet = false
                overlayVisible -> overlayVisible = false
                else -> finish()
            }
        }


        LaunchedEffect(autoScrollSpeed) {
            if (autoScrollSpeed == 0) {
                autoScrollPaused = false
            }
        }

        LaunchedEffect(tapGuideTrigger) {
            if (tapGuideTrigger > 0) {
                tapGuideVisible = true
                delay(2200L)
                tapGuideVisible = false
            }
        }
        LaunchedEffect(overlayVisible) { setImmersiveBars(overlayVisible) }
        LaunchedEffect(orientation) { applyOrientation(orientation) }
        LaunchedEffect(cutoutShortEdges) { applyCutoutMode(cutoutShortEdges) }
        LaunchedEffect(customBrightness, customBrightnessValue) {
            applyBrightness(customBrightness, customBrightnessValue)
        }
        LaunchedEffect(keepScreenOn) {
            if (keepScreenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(fallbackBgInt)),
        ) {
            if (state.displayItems.isNotEmpty()) {
                if (readingMode == ReadingMode.WEBTOON) {
                    var boundResetRev by remember(readingMode) { mutableIntStateOf(-1) }
                    var boundListRev by remember(readingMode) { mutableIntStateOf(-1) }
                    val viewerHolder = remember(readingMode) { arrayOfNulls<WebtoonViewer>(1) }

                    DisposableEffect(readingMode) {
                        onDispose {
                            val old = viewerHolder[0]
                            viewerHolder[0] = null
                            old?.destroy()
                            if (activeWebtoonViewer === old) {
                                activeWebtoonViewer = null
                            }
                        }
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebtoonViewer(
                                context = ctx,
                                onDisplayItemVisible = viewModel::onDisplayItemVisible,
                                onToggleMenu = { overlayVisible = !overlayVisible },
                                onHideMenu = { overlayVisible = false },
                                onJumpToChapter = { uuid, name -> viewModel.loadChapter(uuid, name, startPage = 0) },
                                onPageLongTap = { chUuid, chName, pageIdx, file ->
                                    scope.launch {
                                        val info = withContext(Dispatchers.IO) {
                                            ImageProcessor.formatPageInfo(file)
                                        }
                                        longPressTarget = LongPressPageTarget(
                                            chapterUuid = chUuid,
                                            chapterName = chName,
                                            pageIndex = pageIdx,
                                            file = file,
                                            info = info,
                                        )
                                    }
                                },
                                endCommentsFlow = viewModel.endCommentsStates,
                                onOpenChapterComments = { chUuid, chName, autoFocus ->
                                    viewModel.openRoastsForChapter(chUuid, chName)
                                    roastAutoFocus = autoFocus
                                    showRoastSheet = true
                                },
                                onRetryEndComments = { chUuid -> viewModel.loadEndComments(chUuid, force = true) },
                            ).also { viewer ->
                                viewerHolder[0] = viewer
                                activeWebtoonViewer = viewer
                                activePagerViewer = null
                                viewer.updateConfig(
                                    pageConfig = pageConfig,
                                    tapZoneLayout = tapZone,
                                    tappingInvertMode = tappingInvertMode,
                                    sidePaddingPercent = sidePadding,
                                    webtoonGaps = webtoonGaps,
                                    disableZoomOut = webtoonDisableZoomOut,
                                    doubleTapZoom = doubleTapZoom,
                                    autoScrollSpeed = autoScrollSpeed,
                                    overlayVisible = overlayVisible || showSettingsSheet || showChaptersSheet || showRoastSheet || showQualityDialog || longPressTarget != null || autoScrollPaused,
                                )
                                applyHardwareColorMatrix(viewer.container, grayscale, invertedColors)
                                val startIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, state.currentPage)
                                viewer.setItems(state.displayItems, resetToPosition = startIdx)
                                boundResetRev = state.resetRevision
                                boundListRev = state.listRevision
                            }.container
                        },
                        update = { frame ->
                            val viewer = viewerHolder[0] ?: return@AndroidView
                            viewer.updateConfig(
                                pageConfig = pageConfig,
                                tapZoneLayout = tapZone,
                                tappingInvertMode = tappingInvertMode,
                                sidePaddingPercent = sidePadding,
                                webtoonGaps = webtoonGaps,
                                disableZoomOut = webtoonDisableZoomOut,
                                doubleTapZoom = doubleTapZoom,
                                autoScrollSpeed = autoScrollSpeed,
                                overlayVisible = overlayVisible || showSettingsSheet || showChaptersSheet || showRoastSheet || showQualityDialog || longPressTarget != null || autoScrollPaused,
                            )
                            applyHardwareColorMatrix(frame, grayscale, invertedColors)
                            if (boundResetRev != state.resetRevision) {
                                val startIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, state.initialTargetPage)
                                viewer.setItems(state.displayItems, resetToPosition = startIdx)
                                boundResetRev = state.resetRevision
                                boundListRev = state.listRevision
                            } else if (boundListRev != state.listRevision) {
                                viewer.setItems(state.displayItems, resetToPosition = null)
                                boundListRev = state.listRevision
                            }
                        },
                    )
                } else {
                    key(readingMode) {
                        var boundResetRev by remember(readingMode) { mutableIntStateOf(-1) }
                        var boundListRev by remember(readingMode) { mutableIntStateOf(-1) }
                        val viewerHolder = remember(readingMode) { arrayOfNulls<PagerViewer>(1) }

                        DisposableEffect(readingMode) {
                            onDispose {
                                val old = viewerHolder[0]
                                viewerHolder[0] = null
                                old?.destroy()
                                if (activePagerViewer === old) {
                                    activePagerViewer = null
                                }
                            }
                        }

                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                PagerViewer(
                                    context = ctx,
                                    mode = readingMode,
                                    onDisplayItemVisible = viewModel::onDisplayItemVisible,
                                    onToggleMenu = { overlayVisible = !overlayVisible },
                                    onHideMenu = { overlayVisible = false },
                                    onJumpToChapter = { uuid, name -> viewModel.loadChapter(uuid, name, startPage = 0) },
                                    onWidePageDetected = viewModel::onWidePageDetected,
                                    onPageLongTap = { chUuid, chName, pageIdx, file ->
                                        scope.launch {
                                            val info = withContext(Dispatchers.IO) {
                                                ImageProcessor.formatPageInfo(file)
                                            }
                                            longPressTarget = LongPressPageTarget(
                                                chapterUuid = chUuid,
                                                chapterName = chName,
                                                pageIndex = pageIdx,
                                                file = file,
                                                info = info,
                                            )
                                        }
                                    },
                                    endCommentsFlow = viewModel.endCommentsStates,
                                    onOpenChapterComments = { chUuid, chName, autoFocus ->
                                        viewModel.openRoastsForChapter(chUuid, chName)
                                        roastAutoFocus = autoFocus
                                        showRoastSheet = true
                                    },
                                    onRetryEndComments = { chUuid -> viewModel.loadEndComments(chUuid, force = true) },
                                ).also { viewer ->
                                    viewerHolder[0] = viewer
                                    activePagerViewer = viewer
                                    activeWebtoonViewer = null
                                    viewer.updateConfig(pageConfig, tapZone, tappingInvertMode, navigateToPan)
                                    applyHardwareColorMatrix(viewer.container, grayscale, invertedColors)
                                    val startIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, state.currentPage)
                                    viewer.setItems(state.displayItems, resetToPosition = startIdx)
                                    boundResetRev = state.resetRevision
                                    boundListRev = state.listRevision
                                }.container
                            },
                            update = { frame ->
                                val viewer = viewerHolder[0] ?: return@AndroidView
                                viewer.updateConfig(pageConfig, tapZone, tappingInvertMode, navigateToPan)
                                applyHardwareColorMatrix(frame, grayscale, invertedColors)
                                if (boundResetRev != state.resetRevision) {
                                    val startIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, state.initialTargetPage)
                                    viewer.setItems(state.displayItems, resetToPosition = startIdx)
                                    boundResetRev = state.resetRevision
                                    boundListRev = state.listRevision
                                } else if (boundListRev != state.listRevision) {
                                    viewer.setItems(state.displayItems, resetToPosition = null)
                                    boundListRev = state.listRevision
                                }
                            },
                        )
                    }
                }
            }

            ReaderVisualFilterOverlay(
                customBrightness = customBrightness,
                customBrightnessValue = customBrightnessValue,
                colorFilter = colorFilter,
                colorFilterValue = colorFilterValue,
                blendMode = blendMode,
            )

            TapZoneGuideOverlay(
                visible = tapGuideVisible,
                layout = tapZone,
                invertHorizontal = if (readingMode == ReadingMode.RIGHT_TO_LEFT) {
                    !tappingInvertMode.shouldInvertHorizontal
                } else {
                    tappingInvertMode.shouldInvertHorizontal
                },
                invertVertical = tappingInvertMode.shouldInvertVertical,
            )

            // Loading / Error states with high-contrast dark surface
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xA60A0E13))
                        .clickable { overlayVisible = !overlayVisible },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(CmRadius.lg),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CmLoading(size = 36.dp)
                            Text(
                                text = "正在加载 ${state.chapterName.ifBlank { "章节" }}…",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            } else if (state.error != null && state.displayItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xF50A0E13))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CopyMangaErrorView(
                        message = state.error ?: "章节加载失败",
                        onRetry = { viewModel.loadChapter(state.chapterUuid, state.chapterName, state.currentPage) },
                        secondaryActionLabel = "退出阅读器",
                        onSecondaryAction = { finish() },
                        onSurfaceColor = Color.White,
                        onSurfaceVariantColor = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            // Immersive page counter + bottom hairline progress
            if (!overlayVisible && showPageNumber && state.totalPages > 0) {
                val progressFraction = ((state.currentPage + 1).toFloat() / state.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC12181F),
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                    ) {
                        Text(
                            text = "${state.chapterName}  ·  ${state.currentPage + 1}/${state.totalPages}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color.White.copy(alpha = 0.10f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressFraction)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }

            // One-time first-launch non-blocking immersive hint (auto fades after 2.5s, no clickable)
            AnimatedVisibility(
                visible = !overlayVisible && showImmersiveHint,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(420)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 68.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xF218202B),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.2f)),
                ) {
                    Text(
                        text = "轻点画面中央显示菜单",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }

            // Auto-scroll controller: >=48dp buttons, positioned >=8dp above the page pill
            AnimatedVisibility(
                visible = !overlayVisible && readingMode == ReadingMode.WEBTOON && autoScrollSpeed > 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 12.dp, bottom = if (showPageNumber && state.totalPages > 0) 62.dp else 14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(
                        onClick = { autoScrollPaused = !autoScrollPaused },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (autoScrollPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (autoScrollPaused) "继续滚动" else "暂停滚动",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { readerPrefs.autoScrollSpeed().set((autoScrollSpeed - 1).coerceAtLeast(1)) },
                        enabled = autoScrollSpeed > 1,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "减速",
                            tint = if (autoScrollSpeed > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${autoScrollSpeed}x",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 26.dp),
                    )
                    IconButton(
                        onClick = { readerPrefs.autoScrollSpeed().set((autoScrollSpeed + 1).coerceAtMost(10)) },
                        enabled = autoScrollSpeed < 10,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "加速",
                            tint = if (autoScrollSpeed < 10) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = { readerPrefs.autoScrollSpeed().set(0) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭自动滚动",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            val anySheetOpen = showChaptersSheet || showModePicker || showRoastSheet || showSettingsSheet || showQualityDialog
            val showOverlayChrome = overlayVisible && !anySheetOpen

            // High-contrast top bar: Back + Title/Chapter/Non-click badge + Roast + More menu
            AnimatedVisibility(
                visible = showOverlayChrome,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                val qualityBadge = if (state.isOfflineChapter) {
                    "离线缓存"
                } else {
                    val qText = if (imageQuality == "raw") "原图" else "${imageQuality}px"
                    "$qText · ${if (useWebp) "WebP" else "JPG"}"
                }
                val barColor = MaterialTheme.colorScheme.surfaceContainer
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(barColor.copy(alpha = 0.96f))
                            .statusBarsPadding()
                            .padding(horizontal = CmSpace.xs, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        IconButton(onClick = { finish() }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = state.comicTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = state.chapterName.ifBlank { "加载中" },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { moreMenuExpanded = true },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "更多阅读选项",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            DropdownMenu(
                                expanded = moreMenuExpanded,
                                onDismissRequest = { moreMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("画质与线路热切（$qualityBadge）") },
                                    leadingIcon = { Icon(Icons.Rounded.HighQuality, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        showQualityDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("重新加载本话") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.hotReloadCurrentChapter()
                                        feedback.show("正在重新加载本话…")
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (showPageNumber) "隐藏沉浸页码胶囊" else "显示沉浸页码胶囊") },
                                    leadingIcon = { Icon(Icons.Rounded.Check, contentDescription = null, tint = if (showPageNumber) MaterialTheme.colorScheme.primary else Color.Transparent) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        readerPrefs.showPageNumber().set(!showPageNumber)
                                    },
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(barColor.copy(alpha = 0.72f), Color.Transparent),
                                ),
                            ),
                    )
                }
            }

            // Unified single rounded tonal Bottom Dock (maxWidth 640dp, single navigationBarsPadding)
            AnimatedVisibility(
                visible = showOverlayChrome,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                var sliderPos by remember(state.chapterUuid) {
                    mutableFloatStateOf(state.currentPage.toFloat())
                }
                var isDraggingSlider by remember(state.chapterUuid) { mutableStateOf(false) }

                LaunchedEffect(state.currentPage, state.chapterUuid) {
                    if (!isDraggingSlider) {
                        sliderPos = state.currentPage.toFloat()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = isDraggingSlider && state.totalPages > 1,
                        enter = fadeIn() + scaleIn(initialScale = 0.92f),
                        exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shadowElevation = 4.dp,
                        ) {
                            Text(
                                text = "跳转到第 ${sliderPos.toInt().coerceIn(0, (state.totalPages - 1).coerceAtLeast(0)) + 1} 页",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                            )
                        }
                    }

                    val dockShape = RoundedCornerShape(CmRadius.sheet)
                    Surface(
                        shape = dockShape,
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.97f),
                        border = BorderStroke(0.5.dp, cardBorderColor()),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = if (state.totalPages > 0) {
                                        "第 ${sliderPos.toInt().coerceIn(0, (state.totalPages - 1).coerceAtLeast(0)) + 1} / ${state.totalPages} 页"
                                    } else {
                                        "暂无页码"
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { viewModel.openPrevChapter() },
                                    enabled = state.hasPrevChapter,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "上一话",
                                        tint = if (state.hasPrevChapter) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Slider(
                                    value = sliderPos.coerceIn(0f, (state.totalPages - 1).coerceAtLeast(0).toFloat()),
                                    onValueChange = {
                                        isDraggingSlider = true
                                        sliderPos = it
                                    },
                                    enabled = state.totalPages > 1,
                                    onValueChangeFinished = {
                                        isDraggingSlider = false
                                        val targetPage = sliderPos.toInt().coerceIn(0, (state.totalPages - 1).coerceAtLeast(0))
                                        val displayIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, targetPage)
                                        activeWebtoonViewer?.moveToDisplayIndex(displayIdx)
                                        activePagerViewer?.moveToDisplayIndex(displayIdx, smooth = false)
                                    },
                                    valueRange = 0f..(state.totalPages - 1).coerceAtLeast(0).toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { viewModel.openNextChapter() },
                                    enabled = state.hasNextChapter,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "下一话",
                                        tint = if (state.hasNextChapter) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            val modeShortLabel = when (readingMode) {
                                ReadingMode.WEBTOON -> "条漫"
                                ReadingMode.RIGHT_TO_LEFT -> "右→左"
                                ReadingMode.LEFT_TO_RIGHT -> "左→右"
                                ReadingMode.VERTICAL -> "垂直"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ReaderDockActionButton(
                                    icon = Icons.AutoMirrored.Rounded.List,
                                    label = if (state.chapters.isNotEmpty()) "目录 ${state.chapters.size}" else "目录",
                                    highlighted = false,
                                    onClick = { showChaptersSheet = true },
                                    modifier = Modifier.weight(1f),
                                )
                                ReaderDockActionButton(
                                    icon = if (readingMode == ReadingMode.WEBTOON) {
                                        Icons.Rounded.ViewDay
                                    } else {
                                        Icons.Rounded.ViewCarousel
                                    },
                                    label = modeShortLabel,
                                    highlighted = false,
                                    onClick = { showModePicker = true },
                                    modifier = Modifier.weight(1f),
                                )
                                if (effectiveDoublePages && readingMode != ReadingMode.WEBTOON) {
                                    ReaderDockActionButton(
                                        icon = Icons.Rounded.SwapHoriz,
                                        label = if (shiftDoublePage) "已位移" else "位移",
                                        highlighted = shiftDoublePage,
                                        onClick = {
                                            val next = !shiftDoublePage
                                            readerPrefs.shiftDoublePage().set(next)
                                            feedback.show(if (next) "已位移一页：错开双页配对顺序" else "已恢复默认双页配对")
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                ReaderDockActionButton(
                                    icon = Icons.AutoMirrored.Rounded.Chat,
                                    label = "吐槽",
                                    highlighted = showRoastSheet,
                                    onClick = {
                                        viewModel.openRoastsForChapter()
                                        roastAutoFocus = false
                                        showRoastSheet = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                ReaderDockActionButton(
                                    icon = Icons.Rounded.Settings,
                                    label = "设置",
                                    highlighted = false,
                                    onClick = {
                                        settingsInitialTab = 0
                                        showSettingsSheet = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---- Mode Option Picker Sheet ----
        if (showModePicker) {
            CmOptionPickerSheet(
                title = "阅读模式",
                subtitle = "选择后立即切换，并保存为本漫画的专属阅读模式",
                options = ReadingMode.entries.map { mode ->
                    CmSheetOption(
                        value = mode.value,
                        label = mode.label.substringBefore("（"),
                        description = when (mode) {
                            ReadingMode.WEBTOON -> "纵向无缝条漫连续滚动"
                            ReadingMode.LEFT_TO_RIGHT -> "从左向右横向翻页"
                            ReadingMode.RIGHT_TO_LEFT -> "从右向左日漫翻页"
                            ReadingMode.VERTICAL -> "上下分页滑动查看"
                        },
                    )
                },
                selected = readingMode.value,
                onSelect = { value ->
                    readerPrefs.comicReadingMode(viewModel.comicPathWord).set(value)
                    feedback.show("本漫阅读模式已切换为「${ReadingMode.fromValue(value).label.substringBefore("（")}」")
                },
                onDismiss = { showModePicker = false },
            )
        }

        // ---- 3-Tab Settings Sheet ----
        if (showSettingsSheet) {
            ReaderSettingsSheet(
                snapshot = ReaderSettingsSnapshot(
                    comicModeOverride = comicModeOverride,
                    effectiveMode = readingMode,
                    comicOrientOverride = comicOrientOverride,
                    effectiveOrientation = orientation,
                    scaleType = scaleType,
                    zoomStart = zoomStart,
                    landscapeZoom = landscapeZoom,
                    doubleTapZoom = doubleTapZoom,
                    dualPageSplit = dualPageSplit,
                    dualPageSplitInvert = dualPageSplitInvert,
                    dualPageRotate = dualPageRotate,
                    dualPageRotateInvert = dualPageRotateInvert,
                    doublePageMode = doublePageMode,
                    shiftDoublePage = shiftDoublePage,
                    sidePadding = sidePadding,
                    webtoonGaps = webtoonGaps,
                    webtoonDisableZoomOut = webtoonDisableZoomOut,
                    autoScrollSpeed = autoScrollSpeed,
                    tapZone = tapZone,
                    tappingInvertMode = tappingInvertMode,
                    navigateToPan = navigateToPan,
                    volumeKeys = volumeKeys,
                    volumeKeysInverted = volumeKeysInverted,
                    cropBorders = cropBorders,
                    cropBordersWebtoon = cropBordersWebtoon,
                    dualPageSplitWebtoon = dualPageSplitWebtoon,
                    dualPageRotateWebtoon = dualPageRotateWebtoon,
                    keepScreenOn = keepScreenOn,
                    cutoutShortEdges = cutoutShortEdges,
                    showPageNumber = showPageNumber,
                    showChapterEndComments = state.endCommentsEnabled,
                    background = readerBg,
                    customBrightness = customBrightness,
                    customBrightnessValue = customBrightnessValue,
                    colorFilter = colorFilter,
                    colorFilterValue = colorFilterValue,
                    colorFilterBlendMode = blendMode,
                    grayscale = grayscale,
                    invertedColors = invertedColors,
                ),
                initialTab = settingsInitialTab,
                onSetComicMode = { readerPrefs.comicReadingMode(viewModel.comicPathWord).set(it) },
                onSetComicOrientation = { readerPrefs.comicOrientation(viewModel.comicPathWord).set(it) },
                onSetScaleType = { readerPrefs.imageScaleType().set(it.value) },
                onSetZoomStart = { readerPrefs.zoomStartPosition().set(it.value) },
                onToggleLandscapeZoom = { readerPrefs.landscapeZoom().set(it) },
                onToggleDoubleTapZoom = { readerPrefs.doubleTapZoom().set(it) },
                onToggleDualPageSplit = { readerPrefs.dualPageSplit().set(it) },
                onToggleDualPageSplitWebtoon = { readerPrefs.dualPageSplitWebtoon().set(it) },
                onToggleDualPageSplitInvert = { readerPrefs.dualPageSplitInvert().set(it) },
                onToggleDualPageRotate = { readerPrefs.dualPageRotateToFit().set(it) },
                onToggleDualPageRotateWebtoon = { readerPrefs.dualPageRotateToFitWebtoon().set(it) },
                onToggleDualPageRotateInvert = { readerPrefs.dualPageRotateInvert().set(it) },
                onSelectDoublePageMode = { mode ->
                    readerPrefs.doublePageMode().set(mode.value)
                    readerPrefs.doublePages().set(mode == DoublePageMode.ON)
                },
                onToggleShiftDoublePage = { readerPrefs.shiftDoublePage().set(it) },
                onSidePaddingChange = { readerPrefs.webtoonSidePadding().set(it) },
                onToggleWebtoonGaps = { readerPrefs.webtoonGaps().set(it) },
                onToggleWebtoonDisableZoomOut = { readerPrefs.webtoonDisableZoomOut().set(it) },
                onAutoScrollSpeedChange = { readerPrefs.autoScrollSpeed().set(it) },
                onSelectTapZone = { tz ->
                    readerPrefs.tapZoneLayout().set(tz.value)
                    tapGuideTrigger++
                },
                onPreviewTapZones = { tapGuideTrigger++ },
                onSelectTappingInvertMode = { mode ->
                    readerPrefs.tappingInvertMode().set(mode.value)
                    readerPrefs.invertTapping().set(mode.shouldInvertHorizontal)
                    tapGuideTrigger++
                },
                onToggleNavigateToPan = { readerPrefs.navigateToPan().set(it) },
                onToggleVolumeKeys = { readerPrefs.volumeKeysEnabled().set(it) },
                onToggleVolumeKeysInverted = { readerPrefs.volumeKeysInverted().set(it) },
                onToggleCropBorders = { readerPrefs.cropBorders().set(it) },
                onToggleCropBordersWebtoon = { readerPrefs.cropBordersWebtoon().set(it) },
                onToggleKeepScreenOn = { readerPrefs.keepScreenOn().set(it) },
                onToggleCutoutShortEdges = { readerPrefs.cutoutShortEdges().set(it) },
                onToggleShowPageNumber = { readerPrefs.showPageNumber().set(it) },
                onToggleChapterEndComments = { readerPrefs.showChapterEndComments().set(it) },
                onSelectBackground = { readerPrefs.backgroundColor().set(it.value) },
                onToggleCustomBrightness = { readerPrefs.customBrightness().set(it) },
                onCustomBrightnessChange = { readerPrefs.customBrightnessValue().set(it) },
                onToggleColorFilter = { readerPrefs.colorFilter().set(it) },
                onColorFilterValueChange = { readerPrefs.colorFilterValue().set(it) },
                onColorFilterBlendChange = { readerPrefs.colorFilterBlendMode().set(it.value) },
                onToggleGrayscale = { readerPrefs.grayscale().set(it) },
                onToggleInvertedColors = { readerPrefs.invertedColors().set(it) },
                onDismiss = { showSettingsSheet = false },
            )
        }

        // ---- Long-Press Save / Share Page Sheet ----
        val target = longPressTarget
        if (target != null) {
            PageActionSheet(
                chapterName = target.chapterName,
                pageNumber = target.pageIndex + 1,
                pageInfo = target.info,
                isBusy = pageActionBusy,
                onSaveToGallery = {
                    if (!pageActionBusy) {
                        scope.launch {
                            pageActionBusy = true
                            try {
                                feedback.show("正在保存图片到相册…")
                                ImageProcessor.savePageToGallery(
                                    context = this@ReaderActivity,
                                    sourceFile = target.file,
                                    comicTitle = state.comicTitle,
                                    chapterName = target.chapterName,
                                    pageNumber = target.pageIndex + 1,
                                ).onSuccess { filename ->
                                    feedback.show("已保存到相册：$filename")
                                }.onFailure { err ->
                                    feedback.show("保存失败：${err.message ?: "请稍后重试"}")
                                }
                            } finally {
                                pageActionBusy = false
                            }
                        }
                    }
                },
                onShareImage = {
                    if (!pageActionBusy) {
                        scope.launch {
                            pageActionBusy = true
                            try {
                                ImageProcessor.sharePage(
                                    context = this@ReaderActivity,
                                    sourceFile = target.file,
                                    title = "${state.comicTitle} ${target.chapterName} P${target.pageIndex + 1}",
                                ).onFailure { err ->
                                    feedback.show("分享失败：${err.message ?: "请稍后重试"}")
                                }
                            } finally {
                                pageActionBusy = false
                            }
                        }
                    }
                },
                onReloadPage = {
                    viewModel.retryPage(target.chapterUuid, target.pageIndex)
                    feedback.show("正在重新加载第 ${target.pageIndex + 1} 页…")
                },
                onDismiss = { longPressTarget = null },
            )
        }

        // ---- Quality & Line Hot-Reload Form Sheet ----
        if (showQualityDialog) {
            ReaderHotQualityDialog(
                prefs = copyPrefs,
                onDismiss = { showQualityDialog = false },
                onApplied = {
                    feedback.show("正在按新画质重载当前话…")
                    viewModel.hotReloadCurrentChapter()
                },
            )
        }

        // ---- Chapter Roast Sheet ----
        if (showRoastSheet) {
            ChapterRoastSheet(
                chapterName = state.roastChapterName.ifBlank { state.chapterName },
                roasts = state.roasts,
                total = state.roastTotal,
                isLoading = state.isRoastsLoading,
                isSubmitting = state.isRoastSubmitting,
                isLoggedIn = token.isNotBlank(),
                error = state.roastError,
                onRetry = { viewModel.loadRoasts() },
                hasMore = state.roastTotal > state.roasts.size,
                isLoadingMore = state.isRoastLoadingMore,
                onLoadMore = { viewModel.loadMoreRoasts() },
                autoFocusInput = roastAutoFocus,
                onSubmit = { text, onResult ->
                    viewModel.submitRoast(text, onResult)
                },
                onDismiss = { showRoastSheet = false },
            )
        }

        // ---- Chapter Drawer Sheet (group filter, search, offline-only, reverse, locate, resume progress) ----
        if (showChaptersSheet) {
            val currentChapterGroup = remember(state.chapters, state.chapterUuid) {
                state.chapters.firstOrNull { it.uuid == state.chapterUuid }?.groupPathWord
            }
            val groupKeys = remember(state.chapters) {
                state.chapters.map { it.groupPathWord }.distinct().sortedWith(
                    compareBy { key -> if (key == "default") 0 else 1 },
                )
            }
            var selectedDrawerGroup by remember { mutableStateOf<String?>(null) }
            var reverseChapters by remember { mutableStateOf(false) }
            var offlineOnly by remember { mutableStateOf(false) }
            var drawerSearchQuery by remember { mutableStateOf("") }
            var offlineChapterUuids by remember { mutableStateOf<Set<String>>(emptySet()) }

            val effectiveDrawerGroup = when {
                selectedDrawerGroup == DRAWER_ALL_GROUPS -> DRAWER_ALL_GROUPS
                selectedDrawerGroup != null && selectedDrawerGroup in groupKeys -> selectedDrawerGroup!!
                currentChapterGroup != null -> currentChapterGroup
                else -> groupKeys.firstOrNull() ?: "default"
            }

            LaunchedEffect(showChaptersSheet, state.chapters.map { it.uuid }) {
                if (showChaptersSheet) {
                    val uuids = state.chapters.map { it.uuid }
                    offlineChapterUuids = withContext(Dispatchers.IO) {
                        uuids.filter { uuid ->
                            runCatching { chapterStorage.isChapterDownloaded(viewModel.comicPathWord, uuid) }.getOrDefault(false)
                        }.toSet()
                    }
                }
            }

            val displayDrawerChapters = remember(
                state.chapters,
                effectiveDrawerGroup,
                reverseChapters,
                offlineOnly,
                offlineChapterUuids,
                drawerSearchQuery,
            ) {
                val q = drawerSearchQuery.trim()
                val filtered = state.chapters.filter { ch ->
                    val groupOk = effectiveDrawerGroup == DRAWER_ALL_GROUPS || ch.groupPathWord == effectiveDrawerGroup
                    val offlineOk = !offlineOnly || ch.uuid in offlineChapterUuids
                    val queryOk = q.isBlank() ||
                        ch.name.contains(q, ignoreCase = true) ||
                        (ch.index + 1).toString() == q
                    groupOk && offlineOk && queryOk
                }
                if (reverseChapters) filtered.asReversed() else filtered
            }

            val chapterListState = rememberLazyListState()
            val currentIdxInList = displayDrawerChapters.indexOfFirst { it.uuid == state.chapterUuid }

            LaunchedEffect(showChaptersSheet, effectiveDrawerGroup, reverseChapters, offlineOnly) {
                if (currentIdxInList >= 0) {
                    chapterListState.scrollToItem((currentIdxInList - 2).coerceAtLeast(0))
                } else if (chapterListState.firstVisibleItemIndex > 0) {
                    chapterListState.scrollToItem(0)
                }
            }

            val groupNamesByKey = remember(state.chapters) {
                state.chapters.associate { ch -> ch.groupPathWord to ch.groupName.ifBlank { "默认" } }
            }

            CmAdaptiveSheet(
                onDismissRequest = { showChaptersSheet = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                imePadding = true,
            ) {
                val closeSheet = LocalCmSheetClose.current
                val sortRotation by animateFloatAsState(
                    targetValue = if (reverseChapters) 180f else 0f,
                    animationSpec = tween(if (reducedMotion) 50 else 220),
                    label = "drawerSortRotation",
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = (windowLayout.heightDp * 0.84f).coerceIn(320.dp, 860.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "章节目录",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${displayDrawerChapters.size}/${state.chapters.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { reverseChapters = !reverseChapters },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = if (reverseChapters) "当前倒序，切换正序" else "当前正序，切换倒序",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = sortRotation },
                            )
                        }
                        if (currentIdxInList >= 0) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val targetIdx = (currentIdxInList - 2).coerceAtLeast(0)
                                        if (reducedMotion) chapterListState.scrollToItem(targetIdx)
                                        else chapterListState.animateScrollToItem(targetIdx)
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "定位当前章节",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = "未读完章节自动从上次页续读 · 长按章节从第 1 页开始",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = CmSpace.md),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = drawerSearchQuery,
                            onValueChange = { drawerSearchQuery = it },
                            placeholder = { Text("搜索章节或序号…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                if (drawerSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { drawerSearchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "清空搜索", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            shape = RoundedCornerShape(CmRadius.md),
                            modifier = Modifier.weight(1f),
                        )
                        CmChip(
                            label = "仅看离线",
                            selected = offlineOnly,
                            onClick = { offlineOnly = !offlineOnly },
                            leadingIcon = Icons.Rounded.Download,
                        )
                    }

                    if (groupKeys.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = CmSpace.md, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            groupKeys.forEach { key ->
                                val count = state.chapters.count { it.groupPathWord == key }
                                CmChip(
                                    label = "${groupNamesByKey[key] ?: key} ($count)",
                                    selected = effectiveDrawerGroup == key,
                                    onClick = {
                                        selectedDrawerGroup = key
                                    },
                                )
                            }
                            CmChip(
                                label = "全部",
                                selected = effectiveDrawerGroup == DRAWER_ALL_GROUPS,
                                onClick = {
                                    selectedDrawerGroup = DRAWER_ALL_GROUPS
                                },
                            )
                        }
                    }

                    LazyColumn(
                        state = chapterListState,
                        contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = CmSpace.xs),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        if (displayDrawerChapters.isEmpty()) {
                            item(key = "drawer_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = when {
                                            offlineOnly -> "当前筛选下暂无已离线的章节"
                                            drawerSearchQuery.isNotBlank() -> "没有匹配「${drawerSearchQuery.trim()}」的章节"
                                            else -> "当前分组暂无章节"
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = displayDrawerChapters,
                                key = { _, ch -> ch.uuid },
                                contentType = { _, _ -> "reader_drawer_chapter" },
                            ) { _, ch ->
                                val isCurrent = ch.uuid == state.chapterUuid
                                val isOffline = ch.uuid in offlineChapterUuids
                                val shape = RoundedCornerShape(CmRadius.md)
                                val rowBg = if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                val titleColor = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimaryContainer
                                    ch.isRead -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val subColor = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            cmItemFadeSpec(reducedMotion),
                                            cmItemPlacementSpec(reducedMotion),
                                            cmItemFadeSpec(reducedMotion),
                                        )
                                        .semantics(mergeDescendants = true) { this.selected = isCurrent }
                                        .clip(shape)
                                        .background(rowBg)
                                        .border(
                                            width = if (isCurrent) 1.dp else 0.5.dp,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                            } else {
                                                cardBorderColor()
                                            },
                                            shape = shape,
                                        )
                                        .cmPressable(
                                            pressedScale = 0.99f,
                                            onLongClick = {
                                                closeSheet()
                                                overlayVisible = false
                                                viewModel.loadChapter(ch.uuid, ch.name, startPage = 0)
                                                feedback.show("已从第 1 页开始阅读")
                                            },
                                        ) {
                                            closeSheet()
                                            overlayVisible = false
                                            if (isCurrent) {
                                                if (ch.lastPageRead > 0 && !ch.isRead && state.currentPage < ch.lastPageRead) {
                                                    val displayIdx = viewModel.findDisplayIndexForPage(ch.uuid, ch.lastPageRead)
                                                    activeWebtoonViewer?.moveToDisplayIndex(displayIdx)
                                                    activePagerViewer?.moveToDisplayIndex(displayIdx, smooth = false)
                                                }
                                            } else {
                                                val start = if (!ch.isRead && ch.lastPageRead > 0) ch.lastPageRead else 0
                                                viewModel.loadChapter(ch.uuid, ch.name, startPage = start)
                                            }
                                        }
                                        .padding(horizontal = CmSpace.sm, vertical = 10.dp)
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = ch.name.ifBlank { "第 ${ch.index + 1} 话" },
                                                color = titleColor,
                                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (ch.bookmark) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bookmark,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        val sub = buildList {
                                            if (!ch.isRead && ch.lastPageRead > 0) add("续读到第 ${ch.lastPageRead + 1} 页")
                                            if (effectiveDrawerGroup == DRAWER_ALL_GROUPS) add(groupNamesByKey[ch.groupPathWord] ?: ch.groupName)
                                        }.joinToString(" · ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                color = subColor,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (isOffline) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadDone,
                                            contentDescription = "已离线",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    if (isCurrent) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                        ) {
                                            Text(
                                                text = "当前",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    } else if (ch.isRead) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "已读",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ReaderDockActionButton(
        icon: ImageVector,
        label: String,
        highlighted: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val shape = RoundedCornerShape(CmRadius.sm)
        Column(
            modifier = modifier
                .heightIn(min = 52.dp)
                .clip(shape)
                .background(
                    if (highlighted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                )
                .cmPressable(pressedScale = 0.96f, onClick = onClick)
                .semantics(mergeDescendants = true) { selected = highlighted }
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    companion object {
        private const val EXTRA_COMIC_PATH_WORD = "comic_path_word"
        private const val EXTRA_COMIC_TITLE = "comic_title"
        private const val EXTRA_COMIC_COVER = "comic_cover"
        private const val EXTRA_CHAPTER_UUID = "chapter_uuid"
        private const val EXTRA_CHAPTER_NAME = "chapter_name"
        private const val EXTRA_START_PAGE = "start_page"
        private const val DRAWER_ALL_GROUPS = "__all_groups__"

        fun newIntent(context: Context, params: ReaderEntry.LaunchParams): Intent {
            return Intent(context, ReaderActivity::class.java).apply {
                putExtra(EXTRA_COMIC_PATH_WORD, params.comicPathWord)
                putExtra(EXTRA_COMIC_TITLE, params.comicTitle)
                putExtra(EXTRA_COMIC_COVER, params.comicCover)
                putExtra(EXTRA_CHAPTER_UUID, params.chapterUuid)
                putExtra(EXTRA_CHAPTER_NAME, params.chapterName)
                putExtra(EXTRA_START_PAGE, params.startPage)
            }
        }
    }
}

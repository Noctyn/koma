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
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import app.copymanga.core.data.prefs.ZoomStartPosition
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.feature.reader.decode.ImageProcessor
import app.copymanga.feature.reader.viewer.PagerViewer
import app.copymanga.feature.reader.viewer.ReaderPageConfig
import app.copymanga.feature.reader.viewer.WebtoonViewer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.koin.android.ext.android.get
import java.io.File

class ReaderActivity : ComponentActivity() {

    private lateinit var viewModel: ReaderViewModel
    private lateinit var readerPrefs: ReaderPreferences
    private lateinit var copyPrefs: CopyMangaPreferences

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
            storage = get<ChapterStorage>(),
            bookshelfRepository = get<BookshelfRepository>(),
            historyRepository = get<HistoryRepository>(),
        )

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7CC0FF),
                    onPrimary = Color(0xFF002F57),
                    primaryContainer = Color(0xFF0B3F7A),
                    onPrimaryContainer = Color(0xFFDCE8FF),
                    background = Color(0xFF0A0E13),
                    surface = Color(0xFF12181F),
                ),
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
                    0f, 0f, -1f, 0f, 255f,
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

    @Composable
    private fun ReaderScreenContent() {
        val state by viewModel.state.collectAsState()
        val scope = rememberCoroutineScope()

        // Global + per-comic reactive preferences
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
        val dualPageSplitInvert by remember { readerPrefs.dualPageSplitInvert().changes() }
            .collectAsState(initial = readerPrefs.dualPageSplitInvert().get())
        val dualPageRotate by remember { readerPrefs.dualPageRotateToFit().changes() }
            .collectAsState(initial = readerPrefs.dualPageRotateToFit().get())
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
        val invertTapping by remember { readerPrefs.invertTapping().changes() }
            .collectAsState(initial = readerPrefs.invertTapping().get())
        val volumeKeys by remember { readerPrefs.volumeKeysEnabled().changes() }
            .collectAsState(initial = readerPrefs.volumeKeysEnabled().get())
        val volumeKeysInverted by remember { readerPrefs.volumeKeysInverted().changes() }
            .collectAsState(initial = readerPrefs.volumeKeysInverted().get())
        val cropBorders by remember { readerPrefs.cropBorders().changes() }
            .collectAsState(initial = readerPrefs.cropBorders().get())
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

        val pageConfig = remember(
            cropBorders, scaleType, zoomStart, landscapeZoom, doubleTapZoom,
            dualPageSplit, dualPageSplitInvert, dualPageRotate, dualPageRotateInvert,
            readingMode, readerBg, fallbackBgInt,
        ) {
            ReaderPageConfig(
                cropBorders = cropBorders,
                scaleType = scaleType,
                zoomStartPosition = zoomStart,
                landscapeZoom = landscapeZoom,
                doubleTapZoom = doubleTapZoom,
                dualPageSplit = dualPageSplit,
                dualPageSplitInvert = dualPageSplitInvert,
                dualPageRotateToFit = dualPageRotate,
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

        var overlayVisible by remember { mutableStateOf(true) }
        var showSettingsSheet by remember { mutableStateOf(false) }
        var settingsInitialTab by remember { mutableIntStateOf(0) }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showRoastSheet by remember { mutableStateOf(false) }
        var showChaptersSheet by remember { mutableStateOf(false) }
        var autoScrollPaused by remember { mutableStateOf(false) }
        var longPressTarget by remember { mutableStateOf<LongPressPageTarget?>(null) }
        var tapGuideTrigger by remember { mutableIntStateOf(0) }
        var tapGuideVisible by remember { mutableStateOf(false) }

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
                    showSettingsSheet -> { showSettingsSheet = false; true }
                    showChaptersSheet -> { showChaptersSheet = false; true }
                    showRoastSheet -> { showRoastSheet = false; true }
                    showQualityDialog -> { showQualityDialog = false; true }
                    longPressTarget != null -> { longPressTarget = null; true }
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

        val hasActiveFilter = colorFilter || customBrightness || grayscale || invertedColors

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
                                        val info = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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
                            ).also { viewer ->
                                viewerHolder[0] = viewer
                                activeWebtoonViewer = viewer
                                activePagerViewer = null
                                viewer.updateConfig(
                                    pageConfig = pageConfig,
                                    tapZoneLayout = tapZone,
                                    invertTapping = invertTapping,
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
                                invertTapping = invertTapping,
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
                                            val info = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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
                                ).also { viewer ->
                                    viewerHolder[0] = viewer
                                    activePagerViewer = viewer
                                    activeWebtoonViewer = null
                                    viewer.updateConfig(pageConfig, tapZone, invertTapping)
                                    applyHardwareColorMatrix(viewer.container, grayscale, invertedColors)
                                    val startIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, state.currentPage)
                                    viewer.setItems(state.displayItems, resetToPosition = startIdx)
                                    boundResetRev = state.resetRevision
                                    boundListRev = state.listRevision
                                }.container
                            },
                            update = { frame ->
                                val viewer = viewerHolder[0] ?: return@AndroidView
                                viewer.updateConfig(pageConfig, tapZone, invertTapping)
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

            // Eye-care color filter & below-minimum-brightness dim scrim
            ReaderVisualFilterOverlay(
                customBrightness = customBrightness,
                customBrightnessValue = customBrightnessValue,
                colorFilter = colorFilter,
                colorFilterValue = colorFilterValue,
                blendMode = blendMode,
            )

            // Tap zone visual guide overlay
            TapZoneGuideOverlay(
                visible = tapGuideVisible,
                layout = tapZone,
                invertHorizontal = if (readingMode == ReadingMode.RIGHT_TO_LEFT) !invertTapping else invertTapping,
            )

            // Loading / Error states
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { overlayVisible = !overlayVisible },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "正在加载 ${state.chapterName.ifBlank { "章节" }}...",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else if (state.error != null && state.displayItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = state.error ?: "章节加载失败",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Button(onClick = { viewModel.loadChapter(state.chapterUuid, state.chapterName, state.currentPage) }) {
                            Text("重试")
                        }
                    }
                }
            }

            // Subtle immersive page counter + bottom hairline progress when overlay is hidden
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
                        color = Color(0xB80A0E13),
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .border(0.6.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                    ) {
                        Text(
                            text = "${state.chapterName}  ·  ${state.currentPage + 1}/${state.totalPages}",
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .padding(horizontal = 13.dp, vertical = 5.dp),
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
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)),
                        )
                    }
                }
            }

            // Floating mini auto-scroll controller when auto-scroll is active in immersive mode
            androidx.compose.animation.AnimatedVisibility(
                visible = !overlayVisible && readingMode == ReadingMode.WEBTOON && autoScrollSpeed > 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 52.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xE6111821))
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = { autoScrollPaused = !autoScrollPaused },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = if (autoScrollPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (autoScrollPaused) "继续滚动" else "暂停滚动",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            readerPrefs.autoScrollSpeed().set((autoScrollSpeed - 1).coerceAtLeast(1))
                        },
                        enabled = autoScrollSpeed > 1,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "减速",
                            tint = if (autoScrollSpeed > 1) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = "${autoScrollSpeed}x",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    IconButton(
                        onClick = {
                            readerPrefs.autoScrollSpeed().set((autoScrollSpeed + 1).coerceAtMost(10))
                        },
                        enabled = autoScrollSpeed < 10,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "加速",
                            tint = if (autoScrollSpeed < 10) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { readerPrefs.autoScrollSpeed().set(0) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭自动滚动",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Top frosted gradient overlay bar
            AnimatedVisibility(
                visible = overlayVisible,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xF0080C11),
                                    Color(0xCC0A0E13),
                                    Color(0x000A0E13),
                                ),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReaderGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        onClick = { finish() },
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = state.comicTitle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = state.chapterName.ifBlank { "加载中" },
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (state.isOfflineChapter) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                                } else {
                                    Color.White.copy(alpha = 0.11f)
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showQualityDialog = true },
                            ) {
                                Text(
                                    text = qualityBadge,
                                    color = if (state.isOfflineChapter) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.85f)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    ReaderGlassIconButton(
                        icon = Icons.Rounded.HighQuality,
                        contentDescription = "画质与线路热切",
                        onClick = { showQualityDialog = true },
                    )
                    ReaderGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = "章节吐槽",
                        onClick = {
                            showRoastSheet = true
                            viewModel.loadRoasts()
                        },
                    )
                    ReaderGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "重新加载本话",
                        onClick = { viewModel.hotReloadCurrentChapter() },
                    )
                }
            }

            // Bottom floating 2-tier glass dock
            AnimatedVisibility(
                visible = overlayVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                var sliderPos by remember(state.chapterUuid, state.currentPage) {
                    mutableFloatStateOf(state.currentPage.toFloat())
                }
                var isDraggingSlider by remember(state.chapterUuid) { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x00080C11),
                                    Color(0xB8080C11),
                                    Color(0xF0080C11),
                                ),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Live drag page-preview tooltip
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isDraggingSlider && state.totalPages > 1,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xF218212C),
                            modifier = Modifier.border(
                                width = 0.8.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                shape = CircleShape,
                            ),
                        ) {
                            Text(
                                text = "第 ${sliderPos.toInt() + 1} / ${state.totalPages} 页",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Tier 1: Scrubber Glass Capsule
                    if (state.totalPages > 1) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xE8111821))
                                .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    if (!viewModel.openPrevChapter()) {
                                        Toast.makeText(this@ReaderActivity, "已是第一话", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = state.hasPrevChapter,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "上一话",
                                    tint = if (state.hasPrevChapter) Color.White else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = "${sliderPos.toInt() + 1}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 24.dp),
                            )
                            Slider(
                                value = sliderPos.coerceIn(0f, (state.totalPages - 1).toFloat()),
                                onValueChange = {
                                    isDraggingSlider = true
                                    sliderPos = it
                                },
                                onValueChangeFinished = {
                                    isDraggingSlider = false
                                    val targetPage = sliderPos.toInt().coerceIn(0, state.totalPages - 1)
                                    val displayIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, targetPage)
                                    activeWebtoonViewer?.moveToDisplayIndex(displayIdx)
                                    activePagerViewer?.moveToDisplayIndex(displayIdx, smooth = false)
                                },
                                valueRange = 0f..(state.totalPages - 1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${state.totalPages}",
                                color = Color.White.copy(alpha = 0.65f),
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 24.dp),
                            )
                            IconButton(
                                onClick = {
                                    if (!viewModel.openNextChapter()) {
                                        Toast.makeText(this@ReaderActivity, "已是最新话", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = state.hasNextChapter,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一话",
                                    tint = if (state.hasNextChapter) Color.White else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // Tier 2: 4-Action Glass Pill Bar
                    val modeShortLabel = when (readingMode) {
                        ReadingMode.WEBTOON -> "条漫"
                        ReadingMode.RIGHT_TO_LEFT -> "右→左"
                        ReadingMode.LEFT_TO_RIGHT -> "左→右"
                        ReadingMode.VERTICAL -> "垂直"
                    }
                    Row(
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xE8111821))
                            .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReaderDockActionButton(
                            icon = Icons.AutoMirrored.Rounded.List,
                            label = if (state.chapters.isNotEmpty()) "目录(${state.chapters.size})" else "目录",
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
                            onClick = {
                                val modes = ReadingMode.entries
                                val next = modes[(modes.indexOf(readingMode) + 1) % modes.size]
                                readerPrefs.comicReadingMode(viewModel.comicPathWord).set(next.value)
                                Toast.makeText(this@ReaderActivity, "本漫已切换：${next.label}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        ReaderDockActionButton(
                            icon = Icons.Rounded.Brightness4,
                            label = if (hasActiveFilter) "护眼·开" else "护眼",
                            highlighted = hasActiveFilter,
                            onClick = {
                                settingsInitialTab = 2
                                showSettingsSheet = true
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
                    invertTapping = invertTapping,
                    volumeKeys = volumeKeys,
                    volumeKeysInverted = volumeKeysInverted,
                    cropBorders = cropBorders,
                    keepScreenOn = keepScreenOn,
                    cutoutShortEdges = cutoutShortEdges,
                    showPageNumber = showPageNumber,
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
                onToggleDualPageSplitInvert = { readerPrefs.dualPageSplitInvert().set(it) },
                onToggleDualPageRotate = { readerPrefs.dualPageRotateToFit().set(it) },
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
                onToggleInvertTapping = {
                    readerPrefs.invertTapping().set(it)
                    tapGuideTrigger++
                },
                onToggleVolumeKeys = { readerPrefs.volumeKeysEnabled().set(it) },
                onToggleVolumeKeysInverted = { readerPrefs.volumeKeysInverted().set(it) },
                onToggleCropBorders = { readerPrefs.cropBorders().set(it) },
                onToggleKeepScreenOn = { readerPrefs.keepScreenOn().set(it) },
                onToggleCutoutShortEdges = { readerPrefs.cutoutShortEdges().set(it) },
                onToggleShowPageNumber = { readerPrefs.showPageNumber().set(it) },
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
                onSaveToGallery = {
                    scope.launch {
                        ImageProcessor.savePageToGallery(
                            context = this@ReaderActivity,
                            sourceFile = target.file,
                            comicTitle = state.comicTitle,
                            chapterName = target.chapterName,
                            pageNumber = target.pageIndex + 1,
                        ).onSuccess { filename ->
                            Toast.makeText(this@ReaderActivity, "已保存到相册：$filename", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(this@ReaderActivity, "保存失败：${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onShareImage = {
                    scope.launch {
                        ImageProcessor.sharePage(
                            context = this@ReaderActivity,
                            sourceFile = target.file,
                            title = "${state.comicTitle} ${target.chapterName} P${target.pageIndex + 1}",
                        ).onFailure { err ->
                            Toast.makeText(this@ReaderActivity, "分享失败：${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onReloadPage = {
                    viewModel.retryPage(target.chapterUuid, target.pageIndex)
                    Toast.makeText(this@ReaderActivity, "正在重新加载第 ${target.pageIndex + 1} 页...", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { longPressTarget = null },
            )
        }

        // ---- Quality & Line Hot-Reload Dialog ----
        if (showQualityDialog) {
            ReaderHotQualityDialog(
                prefs = copyPrefs,
                onDismiss = { showQualityDialog = false },
                onApplied = {
                    Toast.makeText(this@ReaderActivity, "正在按新画质重载当前话...", Toast.LENGTH_SHORT).show()
                    viewModel.hotReloadCurrentChapter()
                },
            )
        }

        // ---- Chapter Roast Sheet ----
        if (showRoastSheet) {
            ChapterRoastSheet(
                chapterName = state.chapterName,
                roasts = state.roasts,
                total = state.roastTotal,
                isLoading = state.isRoastsLoading,
                error = state.roastError,
                onRetry = { viewModel.loadRoasts() },
                onSend = { text, clear ->
                    viewModel.submitRoast(text) { ok, msg ->
                        Toast.makeText(this@ReaderActivity, msg, Toast.LENGTH_SHORT).show()
                        if (ok) clear()
                    }
                },
                onDismiss = { showRoastSheet = false },
            )
        }

        // ---- Chapter Drawer Sheet ----
        if (showChaptersSheet) {
            var reverseChapters by remember { mutableStateOf(false) }
            val displayChapters = remember(state.chapters, reverseChapters) {
                if (reverseChapters) state.chapters.reversed() else state.chapters
            }
            val chapterListState = rememberLazyListState()
            val currentIdxInList = remember(displayChapters, state.chapterUuid) {
                displayChapters.indexOfFirst { it.uuid == state.chapterUuid }
            }

            LaunchedEffect(showChaptersSheet, reverseChapters) {
                if (currentIdxInList >= 0) {
                    chapterListState.scrollToItem((currentIdxInList - 2).coerceAtLeast(0))
                }
            }

            DarkReaderBottomSheet(
                onDismissRequest = { showChaptersSheet = false },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "章节目录",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF212D3B),
                        ) {
                            Text(
                                text = "${state.chapters.size} 话",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (currentIdxInList >= 0) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF18212C),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(0.5.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                                    .clickable {
                                        scope.launch {
                                            chapterListState.animateScrollToItem((currentIdxInList - 2).coerceAtLeast(0))
                                        }
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = "定位当前",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "定位",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF18212C),
                            modifier = Modifier
                                .clip(CircleShape)
                                .border(0.5.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                                .clickable { reverseChapters = !reverseChapters },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "切换正倒序",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (reverseChapters) "倒序" else "正序",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    LazyColumn(
                        state = chapterListState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(440.dp),
                    ) {
                        items(displayChapters, key = { it.uuid }) { ch ->
                            val isCurrent = ch.uuid == state.chapterUuid
                            val shape = RoundedCornerShape(14.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                                        } else {
                                            Color(0xFF18212C)
                                        },
                                    )
                                    .border(
                                        width = if (isCurrent) 1.dp else 0.5.dp,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        } else {
                                            Color.White.copy(alpha = 0.08f)
                                        },
                                        shape = shape,
                                    )
                                    .clickable {
                                        showChaptersSheet = false
                                        if (!isCurrent) {
                                            viewModel.loadChapter(ch.uuid, ch.name, startPage = 0)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = ch.name.ifBlank { "第 ${ch.index + 1} 话" },
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.onPrimaryContainer
                                        ch.isRead -> Color.White.copy(alpha = 0.52f)
                                        else -> Color.White.copy(alpha = 0.92f)
                                    },
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (ch.groupName.isNotBlank() && ch.groupName != "默认" && ch.groupName != "默認") {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.08f),
                                    ) {
                                        Text(
                                            text = ch.groupName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (isCurrent) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = "当前",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                } else if (ch.isRead) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "已读",
                                        tint = Color.White.copy(alpha = 0.4f),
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

    @Composable
    private fun ReaderGlassIconButton(
        icon: ImageVector,
        contentDescription: String,
        onClick: () -> Unit,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.11f))
                .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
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
        val shape = RoundedCornerShape(16.dp)
        Column(
            modifier = modifier
                .clip(shape)
                .background(
                    if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
                )
                .clickable(onClick = onClick)
                .padding(vertical = 7.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                color = if (highlighted) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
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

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
import android.view.KeyEvent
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
        return super.onKeyDown(keyCode, event)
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
        val doublePages by remember { readerPrefs.doublePages().changes() }
            .collectAsState(initial = readerPrefs.doublePages().get())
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

        val effectiveDoublePages = doublePages &&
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
        var showQualityDialog by remember { mutableStateOf(false) }
        var showRoastSheet by remember { mutableStateOf(false) }
        var showChaptersSheet by remember { mutableStateOf(false) }
        var longPressTarget by remember { mutableStateOf<LongPressPageTarget?>(null) }
        var tapGuideTrigger by remember { mutableIntStateOf(0) }
        var tapGuideVisible by remember { mutableStateOf(false) }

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
                    DisposableEffect(readingMode) {
                        onDispose {
                            activeWebtoonViewer?.destroy()
                            activeWebtoonViewer = null
                        }
                    }
                    var boundResetRev by remember(readingMode) { mutableIntStateOf(-1) }
                    var boundListRev by remember(readingMode) { mutableIntStateOf(-1) }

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
                                    longPressTarget = LongPressPageTarget(
                                        chapterUuid = chUuid,
                                        chapterName = chName,
                                        pageIndex = pageIdx,
                                        file = file,
                                        info = ImageProcessor.formatPageInfo(file),
                                    )
                                },
                            ).also { viewer ->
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
                                    overlayVisible = overlayVisible || showSettingsSheet || showChaptersSheet,
                                )
                                applyHardwareColorMatrix(viewer.container, grayscale, invertedColors)
                                val startIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, state.currentPage)
                                viewer.setItems(state.displayItems, resetToPosition = startIdx)
                                boundResetRev = state.resetRevision
                                boundListRev = state.listRevision
                            }.container
                        },
                        update = { frame ->
                            val viewer = activeWebtoonViewer ?: return@AndroidView
                            viewer.updateConfig(
                                pageConfig = pageConfig,
                                tapZoneLayout = tapZone,
                                invertTapping = invertTapping,
                                sidePaddingPercent = sidePadding,
                                webtoonGaps = webtoonGaps,
                                disableZoomOut = webtoonDisableZoomOut,
                                doubleTapZoom = doubleTapZoom,
                                autoScrollSpeed = autoScrollSpeed,
                                overlayVisible = overlayVisible || showSettingsSheet || showChaptersSheet,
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
                    DisposableEffect(readingMode) {
                        onDispose {
                            activePagerViewer?.destroy()
                            activePagerViewer = null
                        }
                    }
                    var boundResetRev by remember(readingMode) { mutableIntStateOf(-1) }
                    var boundListRev by remember(readingMode) { mutableIntStateOf(-1) }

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
                                    longPressTarget = LongPressPageTarget(
                                        chapterUuid = chUuid,
                                        chapterName = chName,
                                        pageIndex = pageIdx,
                                        file = file,
                                        info = ImageProcessor.formatPageInfo(file),
                                    )
                                },
                            ).also { viewer ->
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
                            val viewer = activePagerViewer ?: return@AndroidView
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

            // Subtle corner page counter when overlay is hidden
            if (!overlayVisible && showPageNumber && state.totalPages > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                ) {
                    Text(
                        text = "${state.chapterName} · ${state.currentPage + 1} / ${state.totalPages}",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }

            // Top translucent overlay bar
            AnimatedVisibility(
                visible = overlayVisible,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xD90A0E13))
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { finish() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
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
                            )
                            if (state.isOfflineChapter) {
                                Text(
                                    text = "离线",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showQualityDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = "画质与线路热切",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = {
                            showRoastSheet = true
                            viewModel.loadRoasts()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = "章节吐槽",
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { viewModel.hotReloadCurrentChapter() }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "重新加载本话",
                            tint = Color.White,
                        )
                    }
                }
            }

            // Bottom translucent overlay bar
            AnimatedVisibility(
                visible = overlayVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xD90A0E13))
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.totalPages > 1) {
                        var sliderPos by remember(state.chapterUuid, state.currentPage) {
                            mutableFloatStateOf(state.currentPage.toFloat())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    if (!viewModel.openPrevChapter()) {
                                        Toast.makeText(this@ReaderActivity, "已是第一话", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = state.hasPrevChapter,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "上一话",
                                    tint = if (state.hasPrevChapter) Color.White else Color.Gray,
                                )
                            }
                            Slider(
                                value = sliderPos.coerceIn(0f, (state.totalPages - 1).toFloat()),
                                onValueChange = { sliderPos = it },
                                onValueChangeFinished = {
                                    val targetPage = sliderPos.toInt().coerceIn(0, state.totalPages - 1)
                                    val displayIdx = viewModel.findDisplayIndexForPage(state.chapterUuid, targetPage)
                                    activeWebtoonViewer?.moveToDisplayIndex(displayIdx)
                                    activePagerViewer?.moveToDisplayIndex(displayIdx, smooth = false)
                                },
                                valueRange = 0f..(state.totalPages - 1).toFloat(),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${sliderPos.toInt() + 1}/${state.totalPages}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            IconButton(
                                onClick = {
                                    if (!viewModel.openNextChapter()) {
                                        Toast.makeText(this@ReaderActivity, "已是最新话", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = state.hasNextChapter,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一话",
                                    tint = if (state.hasNextChapter) Color.White else Color.Gray,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { showChaptersSheet = true }) {
                            Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("目录 (${state.chapters.size})")
                        }
                        TextButton(
                            onClick = {
                                val modes = ReadingMode.entries
                                val next = modes[(modes.indexOf(readingMode) + 1) % modes.size]
                                readerPrefs.comicReadingMode(viewModel.comicPathWord).set(next.value)
                                Toast.makeText(this@ReaderActivity, "本漫已切换：${next.label}", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Text(readingMode.label.substringBefore("（"))
                        }
                        TextButton(onClick = { showSettingsSheet = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("阅读设置")
                        }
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
                    doublePages = doublePages,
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
                onToggleDoublePages = { readerPrefs.doublePages().set(it) },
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
            ModalBottomSheet(onDismissRequest = { showChaptersSheet = false }) {
                Text(
                    text = "章节目录 (${state.chapters.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                HorizontalDivider()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(420.dp),
                ) {
                    items(state.chapters, key = { it.uuid }) { ch ->
                        val isCurrent = ch.uuid == state.chapterUuid
                        val shape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(
                                    if (isCurrent) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                )
                                .clickable {
                                    showChaptersSheet = false
                                    if (!isCurrent) {
                                        viewModel.loadChapter(ch.uuid, ch.name, startPage = 0)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = ch.name.ifBlank { "第 ${ch.index + 1} 话" },
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (ch.groupName.isNotBlank() && ch.groupName != "默认") {
                                Text(
                                    text = ch.groupName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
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

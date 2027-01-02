package app.copymanga.client.ui.novel

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BookVolumeChapterMarkerDto
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class NovelReaderScreen(
    private val bookPathWord: String,
    private val bookTitle: String,
    private val bookCover: String,
    private val volumeId: String,
    private val volumeName: String,
    private val allVolumeIds: List<String> = emptyList(),
    private val allVolumeNames: List<String> = emptyList(),
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val view = LocalView.current
        val density = LocalDensity.current
        val fontFamilyResolver = LocalFontFamilyResolver.current
        val layoutDirection = LocalLayoutDirection.current
        val scope = rememberCoroutineScope()
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val screenModel = rememberScreenModel(tag = "$bookPathWord-$volumeId") {
            NovelReaderScreenModel(
                bookPathWord = bookPathWord,
                bookTitle = bookTitle,
                bookCover = bookCover,
                initialVolumeId = volumeId,
                initialVolumeName = volumeName,
                allVolumeIds = allVolumeIds,
                allVolumeNames = allVolumeNames,
                cacheDir = File(context.cacheDir, "copymanga_novels"),
            )
        }
        val state by screenModel.state.collectAsState()

        var showChrome by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }
        var showPageModeSheet by remember { mutableStateOf(false) }
        var showToc by remember { mutableStateOf(false) }
        var viewportSize by remember { mutableStateOf(IntSize.Zero) }

        // Persisted reader settings
        var fontSize by remember { mutableIntStateOf(preferences.novelFontSize().get()) }
        var lineHeight by remember { mutableFloatStateOf(preferences.novelLineHeight().get()) }
        var letterSpacing by remember { mutableFloatStateOf(preferences.novelLetterSpacing().get()) }
        var paragraphSpacing by remember { mutableIntStateOf(preferences.novelParagraphSpacing().get()) }
        var firstLineIndent by remember { mutableStateOf(preferences.novelFirstLineIndent().get()) }
        var horizontalPadding by remember { mutableIntStateOf(preferences.novelHorizontalPadding().get()) }
        var themeIndex by remember { mutableIntStateOf(preferences.novelTheme().get().coerceIn(NOVEL_THEMES.indices)) }
        var lastLightThemeIndex by remember { mutableIntStateOf(if (themeIndex < 3) themeIndex else 1) }
        var keepScreenOn by remember { mutableStateOf(preferences.novelKeepScreenOn().get()) }
        var fontFamilyKey by remember { mutableStateOf(preferences.novelFontFamily().get()) }
        var fontWeightKey by remember { mutableStateOf(preferences.novelFontWeight().get()) }
        var textAlignKey by remember { mutableStateOf(preferences.novelTextAlign().get()) }
        var pageMode by remember { mutableStateOf(NovelPageMode.fromKey(preferences.novelPageMode().get())) }
        var volumeKeyPaging by remember { mutableStateOf(preferences.novelVolumeKeyPaging().get()) }
        var brightness by remember { mutableFloatStateOf(preferences.novelBrightness().get()) }

        val paperTheme = NOVEL_THEMES[themeIndex]
        val bodyFontFamily = if (fontFamilyKey == "serif") FontFamily.Serif else FontFamily.SansSerif
        val bodyFontWeight = if (fontWeightKey == "medium") FontWeight.Medium else FontWeight.Normal
        val bodyTextAlign = if (textAlignKey == "left") TextAlign.Start else TextAlign.Justify
        val bodyTextStyle = remember(fontSize, lineHeight, letterSpacing, bodyFontFamily, bodyFontWeight, bodyTextAlign) {
            TextStyle(
                fontSize = fontSize.sp,
                lineHeight = (fontSize * lineHeight).sp,
                letterSpacing = letterSpacing.sp,
                fontFamily = bodyFontFamily,
                fontWeight = bodyFontWeight,
                textAlign = bodyTextAlign,
            )
        }

        val reducedMotion = LocalCmReducedMotion.current
        val paperColorMs = if (reducedMotion) 0 else 250
        val animatedPaperBg by animateColorAsState(
            targetValue = paperTheme.background,
            animationSpec = tween(paperColorMs),
            label = "novelPaperBg",
        )
        val animatedPaperBar by animateColorAsState(
            targetValue = paperTheme.bar,
            animationSpec = tween(paperColorMs),
            label = "novelPaperBar",
        )
        val animatedPaperAccent by animateColorAsState(
            targetValue = paperTheme.accent,
            animationSpec = tween(paperColorMs),
            label = "novelPaperAccent",
        )
        val isLightPaper = paperTheme.background.luminance() > 0.5f

        val listState = rememberLazyListState()
        var pages by remember(state.currentVolumeId) { mutableStateOf<List<NovelPage>>(emptyList()) }
        val pagerState = rememberPagerState(initialPage = 0) { pages.size.coerceAtLeast(1) }
        var hasRestored by remember(state.currentVolumeId) { mutableStateOf(false) }
        var anchorParagraphIdx by remember(state.currentVolumeId) { mutableIntStateOf(0) }

        // Clock string for subtle footer
        var clockText by remember {
            mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
        }
        LaunchedEffect(Unit) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            while (true) {
                clockText = fmt.format(Date())
                delay(30_000L)
            }
        }

        // Background pagination whenever content, viewport, or typography changes in paged mode
        LaunchedEffect(
            state.currentVolumeId,
            state.isLoading,
            state.paragraphs,
            viewportSize,
            bodyTextStyle,
            paragraphSpacing,
            horizontalPadding,
            firstLineIndent,
            pageMode.isPaged,
        ) {
            if (!pageMode.isPaged || state.isLoading || state.paragraphs.isEmpty()) return@LaunchedEffect
            if (viewportSize.width <= 0 || viewportSize.height <= 0) return@LaunchedEffect

            val targetParaToKeep = if (hasRestored) anchorParagraphIdx else state.restoredIndex
            val computed = withContext(Dispatchers.Default) {
                val maxContentWidthPx = with(density) { 760.dp.roundToPx() }
                val horizPadPx = with(density) { (horizontalPadding * 2).dp.roundToPx() }
                val contentWidthPx = (minOf(viewportSize.width, maxContentWidthPx) - horizPadPx).coerceAtLeast(120)

                val topBottomReservePx = with(density) { (22.dp + 38.dp).toPx() }
                val pageHeightPx = (viewportSize.height - topBottomReservePx).coerceAtLeast(160f)
                val lineHeightPx = with(density) { (fontSize * lineHeight).sp.toPx() }
                val paraSpacingPx = with(density) { paragraphSpacing.dp.toPx() }
                val firstPageHeaderPx = with(density) { 80.dp.toPx() }

                val measurer = TextMeasurer(
                    defaultFontFamilyResolver = fontFamilyResolver,
                    defaultDensity = density,
                    defaultLayoutDirection = layoutDirection,
                    cacheSize = 0,
                )
                val constraints = Constraints(maxWidth = contentWidthPx)

                NovelPaginationEngine.paginate(
                    paragraphs = state.paragraphs,
                    firstLineIndent = firstLineIndent,
                    pageHeightPx = pageHeightPx,
                    lineHeightPx = lineHeightPx,
                    paragraphSpacingPx = paraSpacingPx,
                    firstPageHeaderReservePx = firstPageHeaderPx,
                ) { text ->
                    val layout = measurer.measure(
                        text = text,
                        style = bodyTextStyle,
                        constraints = constraints,
                    )
                    List(layout.lineCount) { line ->
                        NovelMeasuredLine(
                            endOffset = layout.getLineEnd(line, visibleEnd = false),
                            heightPx = (layout.getLineBottom(line) - layout.getLineTop(line)).coerceAtLeast(1f),
                        )
                    }
                }
            }
            pages = computed
            val targetPage = NovelPaginationEngine.findPageForParagraph(computed, targetParaToKeep)
            pagerState.scrollToPage(targetPage)
            hasRestored = true
        }

        // Keep anchorParagraphIdx synced with active reader position
        val currentParagraphIdx by remember(
            pageMode,
            listState,
            pagerState,
            pages,
            state.paragraphs.size,
        ) {
            derivedStateOf {
                if (state.paragraphs.isEmpty()) {
                    0
                } else if (pageMode.isPaged) {
                    val page = pages.getOrNull(pagerState.currentPage)
                    (page?.firstParagraphIndex ?: anchorParagraphIdx).coerceIn(0, state.paragraphs.lastIndex)
                } else {
                    (listState.firstVisibleItemIndex - 1).coerceIn(0, state.paragraphs.lastIndex)
                }
            }
        }
        LaunchedEffect(currentParagraphIdx, hasRestored) {
            if (hasRestored) {
                anchorParagraphIdx = currentParagraphIdx
            }
        }

        // Sync scroll position when switching into SCROLL mode
        LaunchedEffect(pageMode, state.currentVolumeId, state.isLoading, state.paragraphs.size) {
            if (!pageMode.isPaged && !state.isLoading && state.paragraphs.isNotEmpty()) {
                val targetPara = if (hasRestored) anchorParagraphIdx else state.restoredIndex
                val targetLazyIdx = if (targetPara > 0) {
                    (targetPara + 1).coerceAtMost(state.paragraphs.size)
                } else {
                    0
                }
                listState.scrollToItem(targetLazyIdx)
                hasRestored = true
            }
        }

        val progressPercent by remember(pageMode, currentParagraphIdx, pagerState, pages, state.paragraphs.size) {
            derivedStateOf {
                if (pageMode.isPaged && pages.isNotEmpty()) {
                    if (pages.size <= 1) 100
                    else ((pagerState.currentPage.toFloat() / pages.lastIndex) * 100f)
                        .roundToInt()
                        .coerceIn(0, 100)
                } else {
                    if (state.paragraphs.size <= 1) 100
                    else ((currentParagraphIdx.toFloat() / state.paragraphs.lastIndex) * 100f)
                        .roundToInt()
                        .coerceIn(0, 100)
                }
            }
        }

        val currentSubChapterName by remember(state.chapters, currentParagraphIdx, state.rawLineToParagraphIndex, state.paragraphs.size) {
            derivedStateOf {
                val activeIdx = NovelPaginationEngine.findActiveChapterIndex(
                    chapters = state.chapters,
                    rawLineToParagraphIndex = state.rawLineToParagraphIndex,
                    paragraphCount = state.paragraphs.size,
                    currentParagraphIndex = currentParagraphIdx,
                )
                if (activeIdx in state.chapters.indices) {
                    state.chapters[activeIdx].name
                } else {
                    state.currentVolumeName
                }
            }
        }

        val prevChapterPara by remember(state.chapters, currentParagraphIdx, state.rawLineToParagraphIndex, state.paragraphs.size) {
            derivedStateOf {
                NovelPaginationEngine.findPrevChapterParagraph(
                    chapters = state.chapters,
                    rawLineToParagraphIndex = state.rawLineToParagraphIndex,
                    paragraphCount = state.paragraphs.size,
                    currentParagraphIndex = currentParagraphIdx,
                )
            }
        }
        val nextChapterPara by remember(state.chapters, currentParagraphIdx, state.rawLineToParagraphIndex, state.paragraphs.size) {
            derivedStateOf {
                NovelPaginationEngine.findNextChapterParagraph(
                    chapters = state.chapters,
                    rawLineToParagraphIndex = state.rawLineToParagraphIndex,
                    paragraphCount = state.paragraphs.size,
                    currentParagraphIndex = currentParagraphIdx,
                )
            }
        }

        // Brightness override synced with Activity window
        DisposableEffect(Unit) {
            val window = (context as? Activity)?.window
            val originalBrightness = window?.attributes?.screenBrightness
                ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            onDispose {
                window?.let { w ->
                    w.attributes = w.attributes.apply { screenBrightness = originalBrightness }
                }
            }
        }
        LaunchedEffect(brightness) {
            val window = (context as? Activity)?.window ?: return@LaunchedEffect
            val target = if (brightness < 0f) {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            } else {
                brightness.coerceIn(0.05f, 1f)
            }
            window.attributes = window.attributes.apply { screenBrightness = target }
        }

        // Keep screen on while reading
        DisposableEffect(keepScreenOn) {
            val window = (context as? Activity)?.window
            if (keepScreenOn) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        // True immersive system bars synced with showChrome & paper luminance
        DisposableEffect(view) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val prevLightStatus = controller?.isAppearanceLightStatusBars
            val prevLightNav = controller?.isAppearanceLightNavigationBars
            onDispose {
                if (controller != null) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                    if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
                }
            }
        }
        LaunchedEffect(view, isLightPaper, showChrome) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            if (controller != null) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.isAppearanceLightStatusBars = isLightPaper
                controller.isAppearanceLightNavigationBars = isLightPaper
                if (showChrome) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }

        // Persist reading progress periodically once restored
        LaunchedEffect(state.currentVolumeId, state.isLoading, hasRestored) {
            if (state.isLoading || !hasRestored || state.paragraphs.isEmpty()) return@LaunchedEffect
            snapshotFlow { currentParagraphIdx }
                .debounce(600)
                .collect { paraIdx ->
                    screenModel.saveProgress(paraIdx.toLong(), state.paragraphs.size.toLong())
                }
        }

        fun flushCurrentProgress() {
            if (!state.isLoading && hasRestored && state.paragraphs.isNotEmpty()) {
                screenModel.flushProgress(
                    volumeId = state.currentVolumeId,
                    volumeName = state.currentVolumeName,
                    paragraphIdx = currentParagraphIdx.toLong(),
                    totalParagraphs = state.paragraphs.size.toLong(),
                )
            }
        }

        fun jumpToParagraph(paraIdx: Int) {
            val clamped = paraIdx.coerceIn(0, (state.paragraphs.size - 1).coerceAtLeast(0))
            anchorParagraphIdx = clamped
            if (pageMode.isPaged && pages.isNotEmpty()) {
                val targetPage = NovelPaginationEngine.findPageForParagraph(pages, clamped)
                scope.launch { pagerState.scrollToPage(targetPage) }
            } else {
                val targetLazyIdx = if (state.paragraphs.isNotEmpty()) clamped + 1 else 0
                scope.launch { listState.scrollToItem(targetLazyIdx) }
            }
        }

        fun stepPage(delta: Int) {
            showChrome = false
            if (pageMode.isPaged) {
                val target = pagerState.currentPage + delta
                when {
                    target in pages.indices -> {
                        scope.launch {
                            if (pageMode == NovelPageMode.NONE || reducedMotion) {
                                pagerState.scrollToPage(target)
                            } else {
                                pagerState.animateScrollToPage(target)
                            }
                        }
                    }
                    delta < 0 && state.hasPrevVolume -> {
                        flushCurrentProgress()
                        screenModel.goToPrevVolume()
                    }
                    delta > 0 && state.hasNextVolume -> {
                        flushCurrentProgress()
                        screenModel.goToNextVolume()
                    }
                }
            } else {
                val stepPx = (viewportSize.height.toFloat().coerceAtLeast(400f)) * 0.82f * delta
                scope.launch { listState.animateScrollBy(stepPx) }
            }
        }

        fun goPrevChapterOrVolume() {
            val prev = prevChapterPara
            if (prev != null) {
                jumpToParagraph(prev)
            } else if (state.hasPrevVolume) {
                flushCurrentProgress()
                screenModel.goToPrevVolume()
            }
        }

        fun goNextChapterOrVolume() {
            val next = nextChapterPara
            if (next != null) {
                jumpToParagraph(next)
            } else if (state.hasNextVolume) {
                flushCurrentProgress()
                screenModel.goToNextVolume()
            }
        }

        val latestState by rememberUpdatedState(state)
        val latestHasRestored by rememberUpdatedState(hasRestored)
        val latestParaIdx by rememberUpdatedState(currentParagraphIdx)
        DisposableEffect(screenModel) {
            onDispose {
                val s = latestState
                if (!s.isLoading && latestHasRestored && s.paragraphs.isNotEmpty()) {
                    screenModel.flushProgress(
                        volumeId = s.currentVolumeId,
                        volumeName = s.currentVolumeName,
                        paragraphIdx = latestParaIdx.toLong(),
                        totalParagraphs = s.paragraphs.size.toLong(),
                    )
                }
            }
        }

        val readerFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { readerFocusRequester.requestFocus() }
        }

        BackHandler {
            when {
                showToc -> showToc = false
                showPageModeSheet -> showPageModeSheet = false
                showSettings -> showSettings = false
                showChrome -> showChrome = false
                else -> navigator.pop()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedPaperBg)
                .focusRequester(readerFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.VolumeDown -> if (volumeKeyPaging) {
                            stepPage(1); true
                        } else {
                            false
                        }
                        Key.VolumeUp -> if (volumeKeyPaging) {
                            stepPage(-1); true
                        } else {
                            false
                        }
                        Key.DirectionDown, Key.DirectionRight, Key.PageDown -> {
                            stepPage(1); true
                        }
                        Key.DirectionUp, Key.DirectionLeft, Key.PageUp -> {
                            stepPage(-1); true
                        }
                        Key.Spacebar -> {
                            stepPage(if (keyEvent.isShiftPressed) -1 else 1); true
                        }
                        Key.M -> {
                            showChrome = !showChrome; true
                        }
                        Key.Escape -> {
                            when {
                                showToc -> { showToc = false; true }
                                showPageModeSheet -> { showPageModeSheet = false; true }
                                showSettings -> { showSettings = false; true }
                                showChrome -> { showChrome = false; true }
                                else -> { navigator.pop(); true }
                            }
                        }
                        else -> false
                    }
                }
                .onSizeChanged { viewportSize = it },
        ) {
            when {
                state.isLoading -> {
                    CmLoading(
                        color = paperTheme.accent,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                state.error != null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.loadVolume(state.currentVolumeId, state.currentVolumeName) },
                        onSurfaceColor = paperTheme.text,
                        onSurfaceVariantColor = paperTheme.text.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                pageMode.isPaged -> {
                    if (pages.isEmpty()) {
                        CmLoading(
                            color = paperTheme.accent,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(viewportSize, pageMode) {
                                    detectTapGestures(
                                        onTap = { tapOffset ->
                                            val w = viewportSize.width.toFloat().coerceAtLeast(1f)
                                            val nx = tapOffset.x / w
                                            when {
                                                nx < 0.30f -> stepPage(-1)
                                                nx <= 0.70f -> showChrome = !showChrome
                                                else -> stepPage(1)
                                            }
                                        },
                                    )
                                },
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize(),
                            ) { pageIdx ->
                                val page = pages.getOrNull(pageIdx) ?: return@HorizontalPager
                                val pageModifier = if (pageMode == NovelPageMode.COVER) {
                                    val pageOffset = (pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction
                                    Modifier
                                        .fillMaxSize()
                                        .zIndex(if (pageOffset < 0f) 0f else 1f)
                                        .graphicsLayer {
                                            if (pageOffset < 0f) {
                                                // Incoming next page stays anchored underneath with subtle scale reveal
                                                translationX = pageOffset * size.width
                                                val reveal = (1f + pageOffset).coerceIn(0f, 1f)
                                                val scale = 0.97f + 0.03f * reveal
                                                scaleX = scale
                                                scaleY = scale
                                                alpha = 0.88f + 0.12f * reveal
                                            } else if (pageOffset > 0f) {
                                                shadowElevation = 18.dp.toPx() * (1f - pageOffset).coerceIn(0f, 1f)
                                            }
                                        }
                                        .background(animatedPaperBg)
                                } else {
                                    Modifier
                                        .fillMaxSize()
                                        .background(animatedPaperBg)
                                }

                                Box(
                                    modifier = pageModifier,
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = 760.dp)
                                            .fillMaxSize()
                                            .padding(
                                                start = horizontalPadding.dp,
                                                end = horizontalPadding.dp,
                                                top = 22.dp,
                                                bottom = 36.dp,
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(paragraphSpacing.dp),
                                    ) {
                                        if (page.isFirstPage) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(bottom = 8.dp),
                                            ) {
                                                Text(
                                                    text = bookTitle,
                                                    fontSize = 12.sp,
                                                    color = paperTheme.text.copy(alpha = 0.55f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = state.currentVolumeName,
                                                    fontSize = (fontSize + 4).sp,
                                                    lineHeight = ((fontSize + 4) * 1.3f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = bodyFontFamily,
                                                    color = paperTheme.text,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                HorizontalDivider(
                                                    color = paperTheme.text.copy(alpha = 0.12f),
                                                    modifier = Modifier.padding(top = 6.dp),
                                                )
                                            }
                                        }

                                        page.slices.forEach { slice ->
                                            Text(
                                                text = slice.text,
                                                style = bodyTextStyle,
                                                color = paperTheme.text,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }

                                        if (page.isLastPage) {
                                            Spacer(Modifier.weight(1f))
                                            NovelVolumeFooterCard(
                                                paperTheme = paperTheme,
                                                hasPrevVolume = state.hasPrevVolume,
                                                hasNextVolume = state.hasNextVolume,
                                                onPrevVolume = {
                                                    flushCurrentProgress()
                                                    screenModel.goToPrevVolume()
                                                },
                                                onNextVolume = {
                                                    flushCurrentProgress()
                                                    screenModel.goToNextVolume()
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(viewportSize) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        val w = viewportSize.width.toFloat().coerceAtLeast(1f)
                                        val nx = tapOffset.x / w
                                        when {
                                            nx < 0.18f -> stepPage(-1)
                                            nx <= 0.82f -> showChrome = !showChrome
                                            else -> stepPage(1)
                                        }
                                    },
                                )
                            },
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = horizontalPadding.dp,
                                end = horizontalPadding.dp,
                                top = 48.dp,
                                bottom = 86.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(paragraphSpacing.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .widthIn(max = 760.dp)
                                .fillMaxSize(),
                        ) {
                            item(key = "vol_title") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(bottom = 14.dp),
                                ) {
                                    Text(
                                        text = bookTitle,
                                        fontSize = 13.sp,
                                        color = paperTheme.text.copy(alpha = 0.55f),
                                    )
                                    Text(
                                        text = state.currentVolumeName,
                                        fontSize = (fontSize + 5).sp,
                                        lineHeight = ((fontSize + 5) * 1.35f).sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = bodyFontFamily,
                                        color = paperTheme.text,
                                    )
                                    HorizontalDivider(
                                        color = paperTheme.text.copy(alpha = 0.12f),
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                            }
                            itemsIndexed(
                                items = state.paragraphs,
                                key = { idx, _ -> "${state.currentVolumeId}_$idx" },
                                contentType = { _, _ -> "novel_paragraph" },
                            ) { _, paragraph ->
                                Text(
                                    text = NovelPaginationEngine.formatParagraph(paragraph, firstLineIndent),
                                    style = bodyTextStyle,
                                    color = paperTheme.text,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            item(key = "footer_nav") {
                                NovelVolumeFooterCard(
                                    paperTheme = paperTheme,
                                    hasPrevVolume = state.hasPrevVolume,
                                    hasNextVolume = state.hasNextVolume,
                                    onPrevVolume = {
                                        flushCurrentProgress()
                                        screenModel.goToPrevVolume()
                                    },
                                    onNextVolume = {
                                        flushCurrentProgress()
                                        screenModel.goToNextVolume()
                                    },
                                    modifier = Modifier.padding(top = 28.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Subtle Immersive Bottom Reading Status Bar (when chrome is hidden)
            if (!showChrome && !state.isLoading && state.paragraphs.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(animatedPaperBg.copy(alpha = 0.96f))
                        .navigationBarsPadding(),
                ) {
                    HorizontalDivider(color = paperTheme.text.copy(alpha = 0.06f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currentSubChapterName,
                            color = paperTheme.text.copy(alpha = 0.48f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        val rightStatus = if (pageMode.isPaged && pages.isNotEmpty()) {
                            "${pagerState.currentPage + 1}/${pages.size} · $progressPercent% · $clockText"
                        } else {
                            "$progressPercent% · $clockText"
                        }
                        Text(
                            text = rightStatus,
                            color = paperTheme.text.copy(alpha = 0.62f),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(paperTheme.text.copy(alpha = 0.08f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((progressPercent / 100f).coerceIn(0f, 1f))
                                .background(animatedPaperAccent),
                        )
                    }
                }
            }

            // Top Chrome Bar
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Surface(
                    color = animatedPaperBar.copy(alpha = 1f),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = { navigator.pop() }, role = Role.Button),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(paperTheme.text.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "返回",
                                        tint = paperTheme.text,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bookTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = paperTheme.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subtitleText = if (pageMode.isPaged && pages.isNotEmpty()) {
                                    "$currentSubChapterName · 第 ${pagerState.currentPage + 1}/${pages.size} 页 ($progressPercent%)"
                                } else {
                                    "$currentSubChapterName · $progressPercent%"
                                }
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperTheme.text.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = paperTheme.accent.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showPageModeSheet = true },
                            ) {
                                Text(
                                    text = pageMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = paperTheme.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = paperTheme.text.copy(alpha = 0.08f))
                    }
                }
            }

            // Bottom Floating 2-Tier Dock
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                NovelPaperScope(paperTheme = paperTheme) {
                    val usePagedSlider = pageMode.isPaged && pages.size > 1
                    val sliderMax = if (usePagedSlider) {
                        pages.lastIndex.toFloat()
                    } else {
                        state.paragraphs.lastIndex.coerceAtLeast(1).toFloat()
                    }
                    val activeSliderValue = if (usePagedSlider) {
                        pagerState.currentPage.toFloat()
                    } else {
                        currentParagraphIdx.toFloat()
                    }
                    var sliderPos by remember(state.currentVolumeId, usePagedSlider) {
                        mutableFloatStateOf(activeSliderValue)
                    }
                    var isDraggingSlider by remember(state.currentVolumeId) { mutableStateOf(false) }
                    LaunchedEffect(activeSliderValue, state.currentVolumeId, usePagedSlider) {
                        if (!isDraggingSlider) {
                            sliderPos = activeSliderValue
                        }
                    }

                    val canGoPrev = prevChapterPara != null || state.hasPrevVolume
                    val canGoNext = nextChapterPara != null || state.hasNextVolume
                    val prevDesc = if (prevChapterPara != null) "上一章" else "上一卷"
                    val nextDesc = if (nextChapterPara != null) "下一章" else "下一卷"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Live Drag Progress Preview Pill
                        AnimatedVisibility(
                            visible = isDraggingSlider && (usePagedSlider || state.paragraphs.size > 1),
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            val previewIdx = sliderPos.roundToInt().coerceIn(0, sliderMax.toInt())
                            val previewPct = ((previewIdx.toFloat() / sliderMax.coerceAtLeast(1f)) * 100f).roundToInt()
                            val previewPara = if (usePagedSlider) {
                                pages.getOrNull(previewIdx)?.firstParagraphIndex ?: 0
                            } else {
                                previewIdx
                            }
                            val previewChapterIdx = NovelPaginationEngine.findActiveChapterIndex(
                                chapters = state.chapters,
                                rawLineToParagraphIndex = state.rawLineToParagraphIndex,
                                paragraphCount = state.paragraphs.size,
                                currentParagraphIndex = previewPara,
                            )
                            val previewChapter = state.chapters.getOrNull(previewChapterIdx)?.name
                                ?: state.currentVolumeName
                            val previewLabel = if (usePagedSlider) {
                                "$previewChapter · 第 ${previewIdx + 1}/${pages.size} 页 ($previewPct%)"
                            } else {
                                "$previewChapter · 第 ${previewIdx + 1}/${state.paragraphs.size} 段 ($previewPct%)"
                            }
                            Surface(
                                shape = CircleShape,
                                color = paperTheme.bar,
                                modifier = Modifier.border(0.8.dp, paperTheme.accent.copy(alpha = 0.5f), CircleShape),
                            ) {
                                Text(
                                    text = previewLabel,
                                    color = paperTheme.text,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                        }

                        // Tier 1: Chapter/Volume & Progress Scrubber Capsule
                        if (usePagedSlider || state.paragraphs.size > 1) {
                            val capsuleShape = RoundedCornerShape(24.dp)
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 620.dp)
                                    .fillMaxWidth()
                                    .clip(capsuleShape)
                                    .background(animatedPaperBar.copy(alpha = 1f))
                                    .border(0.6.dp, paperTheme.text.copy(alpha = 0.14f), capsuleShape)
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(
                                    enabled = canGoPrev,
                                    onClick = { goPrevChapterOrVolume() },
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = prevDesc,
                                        tint = if (canGoPrev) paperTheme.text else paperTheme.text.copy(alpha = 0.35f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Slider(
                                    value = sliderPos.coerceIn(0f, sliderMax),
                                    onValueChange = {
                                        isDraggingSlider = true
                                        sliderPos = it
                                    },
                                    onValueChangeFinished = {
                                        isDraggingSlider = false
                                        val target = sliderPos.roundToInt().coerceIn(0, sliderMax.toInt())
                                        if (usePagedSlider) {
                                            scope.launch { pagerState.scrollToPage(target) }
                                        } else {
                                            scope.launch { listState.scrollToItem(target + 1) }
                                        }
                                    },
                                    valueRange = 0f..sliderMax,
                                    colors = SliderDefaults.colors(
                                        thumbColor = paperTheme.accent,
                                        activeTrackColor = paperTheme.accent,
                                        inactiveTrackColor = paperTheme.text.copy(alpha = 0.16f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${((sliderPos / sliderMax.coerceAtLeast(1f)) * 100f).roundToInt()}%",
                                    color = paperTheme.text,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                IconButton(
                                    enabled = canGoNext,
                                    onClick = { goNextChapterOrVolume() },
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = nextDesc,
                                        tint = if (canGoNext) paperTheme.text else paperTheme.text.copy(alpha = 0.35f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        // Tier 2: 4-Action Pill Dock
                        val dockShape = RoundedCornerShape(22.dp)
                        Row(
                            modifier = Modifier
                                .widthIn(max = 620.dp)
                                .fillMaxWidth()
                                .clip(dockShape)
                                .background(animatedPaperBar.copy(alpha = 1f))
                                .border(0.6.dp, paperTheme.text.copy(alpha = 0.14f), dockShape)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NovelDockButton(
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                label = "目录",
                                textColor = paperTheme.text,
                                onClick = { showToc = true },
                                modifier = Modifier.weight(1f),
                            )
                            NovelDockButton(
                                icon = Icons.Rounded.AutoStories,
                                label = "翻页",
                                textColor = paperTheme.text,
                                onClick = { showPageModeSheet = true },
                                modifier = Modifier.weight(1f),
                            )
                            NovelDockButton(
                                icon = if (isLightPaper) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                label = if (isLightPaper) "夜间" else "日间",
                                textColor = paperTheme.text,
                                onClick = {
                                    val nextTheme = if (isLightPaper) {
                                        lastLightThemeIndex = themeIndex
                                        3
                                    } else {
                                        lastLightThemeIndex.coerceIn(0, 2)
                                    }
                                    themeIndex = nextTheme
                                    preferences.novelTheme().set(nextTheme)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            NovelDockButton(
                                icon = Icons.Rounded.Tune,
                                label = "排版",
                                textColor = paperTheme.text,
                                onClick = { showSettings = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // ---- Page Mode & Controls Sheet ----
        if (showPageModeSheet) {
            NovelPageModeSheet(
                paperTheme = paperTheme,
                pageMode = pageMode,
                volumeKeyPaging = volumeKeyPaging,
                onSelectPageMode = { mode ->
                    pageMode = mode
                    preferences.novelPageMode().set(mode.key)
                },
                onVolumeKeyPagingChange = { enabled ->
                    volumeKeyPaging = enabled
                    preferences.novelVolumeKeyPaging().set(enabled)
                },
                onDismiss = { showPageModeSheet = false },
            )
        }

        // ---- Typography & Display Settings Sheet ----
        if (showSettings) {
            NovelTypographySheet(
                paperTheme = paperTheme,
                themeIndex = themeIndex,
                fontFamilyKey = fontFamilyKey,
                fontWeightKey = fontWeightKey,
                textAlignKey = textAlignKey,
                fontSize = fontSize,
                lineHeight = lineHeight,
                letterSpacing = letterSpacing,
                paragraphSpacing = paragraphSpacing,
                horizontalPadding = horizontalPadding,
                firstLineIndent = firstLineIndent,
                keepScreenOn = keepScreenOn,
                brightness = brightness,
                onSelectTheme = { idx ->
                    themeIndex = idx
                    if (idx < 3) lastLightThemeIndex = idx
                    preferences.novelTheme().set(idx)
                },
                onSelectFontFamily = { key ->
                    fontFamilyKey = key
                    preferences.novelFontFamily().set(key)
                },
                onSelectFontWeight = { key ->
                    fontWeightKey = key
                    preferences.novelFontWeight().set(key)
                },
                onSelectTextAlign = { key ->
                    textAlignKey = key
                    preferences.novelTextAlign().set(key)
                },
                onFontSizeChange = { value, commit ->
                    fontSize = value
                    if (commit) preferences.novelFontSize().set(value)
                },
                onLineHeightChange = { value, commit ->
                    lineHeight = value
                    if (commit) preferences.novelLineHeight().set(value)
                },
                onLetterSpacingChange = { value, commit ->
                    letterSpacing = value
                    if (commit) preferences.novelLetterSpacing().set(value)
                },
                onParagraphSpacingChange = { value, commit ->
                    paragraphSpacing = value
                    if (commit) preferences.novelParagraphSpacing().set(value)
                },
                onHorizontalPaddingChange = { value, commit ->
                    horizontalPadding = value
                    if (commit) preferences.novelHorizontalPadding().set(value)
                },
                onFirstLineIndentChange = { value ->
                    firstLineIndent = value
                    preferences.novelFirstLineIndent().set(value)
                },
                onKeepScreenOnChange = { value ->
                    keepScreenOn = value
                    preferences.novelKeepScreenOn().set(value)
                },
                onBrightnessChange = { value, commit ->
                    brightness = value
                    if (commit) preferences.novelBrightness().set(value)
                },
                onResetTypography = {
                    fontSize = 18
                    lineHeight = 1.7f
                    letterSpacing = 0f
                    paragraphSpacing = 10
                    horizontalPadding = 20
                    firstLineIndent = true
                    fontFamilyKey = "sans"
                    fontWeightKey = "normal"
                    textAlignKey = "justify"
                    brightness = -1f
                    preferences.novelFontSize().set(18)
                    preferences.novelLineHeight().set(1.7f)
                    preferences.novelLetterSpacing().set(0f)
                    preferences.novelParagraphSpacing().set(10)
                    preferences.novelHorizontalPadding().set(20)
                    preferences.novelFirstLineIndent().set(true)
                    preferences.novelFontFamily().set("sans")
                    preferences.novelFontWeight().set("normal")
                    preferences.novelTextAlign().set("justify")
                    preferences.novelBrightness().set(-1f)
                },
                onDismiss = { showSettings = false },
            )
        }

        // ---- Dual-Tab TOC Sheet ----
        if (showToc) {
            NovelTocSheet(
                paperTheme = paperTheme,
                chapters = state.chapters,
                rawLineToParagraphIndex = state.rawLineToParagraphIndex,
                paragraphCount = state.paragraphs.size,
                currentSubChapterName = currentSubChapterName,
                currentVolumeId = state.currentVolumeId,
                allVolumeIds = allVolumeIds,
                allVolumeNames = allVolumeNames,
                onJumpToParagraph = { paraIdx -> jumpToParagraph(paraIdx) },
                onSelectVolume = { vid, vname ->
                    flushCurrentProgress()
                    screenModel.loadVolume(vid, vname)
                },
                onDismiss = { showToc = false },
            )
        }
    }
}

@Composable
private fun NovelVolumeFooterCard(
    paperTheme: NovelPaperTheme,
    hasPrevVolume: Boolean,
    hasNextVolume: Boolean,
    onPrevVolume: () -> Unit,
    onNextVolume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = paperTheme.card,
        modifier = modifier
            .fillMaxWidth()
            .border(0.6.dp, paperTheme.text.copy(alpha = 0.10f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                modifier = Modifier.heightIn(min = 48.dp),
                enabled = hasPrevVolume,
                onClick = onPrevVolume,
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = paperTheme.accent)
                Text(
                    "上一卷",
                    color = if (hasPrevVolume) paperTheme.accent else paperTheme.text.copy(alpha = 0.3f),
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "本卷完",
                style = MaterialTheme.typography.labelMedium,
                color = paperTheme.text.copy(alpha = 0.5f),
            )
            TextButton(
                modifier = Modifier.heightIn(min = 48.dp),
                enabled = hasNextVolume,
                onClick = onNextVolume,
            ) {
                Text(
                    "下一卷",
                    color = if (hasNextVolume) paperTheme.accent else paperTheme.text.copy(alpha = 0.3f),
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = paperTheme.accent)
            }
        }
    }
}

class NovelReaderScreenModel(
    private val bookPathWord: String,
    private val bookTitle: String,
    private val bookCover: String,
    initialVolumeId: String,
    initialVolumeName: String,
    private val allVolumeIds: List<String>,
    private val allVolumeNames: List<String>,
    private val cacheDir: File,
    private val apiService: CopyMangaApiService = koinGet(),
    private val progressStore: CopyMangaProgressStore = koinGet(),
) : StateScreenModel<NovelReaderScreenModel.State>(
    State(
        currentVolumeId = initialVolumeId,
        currentVolumeName = initialVolumeName,
    ),
) {
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loadJob: Job? = null

    init {
        loadVolume(initialVolumeId, initialVolumeName)
    }

    fun goToPrevVolume() {
        val idx = allVolumeIds.indexOf(state.value.currentVolumeId)
        if (idx > 0) {
            loadVolume(allVolumeIds[idx - 1], allVolumeNames.getOrElse(idx - 1) { "" })
        }
    }

    fun goToNextVolume() {
        val idx = allVolumeIds.indexOf(state.value.currentVolumeId)
        if (idx >= 0 && idx < allVolumeIds.lastIndex) {
            loadVolume(allVolumeIds[idx + 1], allVolumeNames.getOrElse(idx + 1) { "" })
        }
    }

    fun loadVolume(volumeId: String, volumeName: String) {
        loadJob?.cancel()
        val idx = allVolumeIds.indexOf(volumeId)
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    currentVolumeId = volumeId,
                    currentVolumeName = volumeName,
                    hasPrevVolume = idx > 0,
                    hasNextVolume = idx >= 0 && idx < allVolumeIds.lastIndex,
                    isLoading = true,
                    error = null,
                    paragraphs = emptyList(),
                    rawLineToParagraphIndex = IntArray(0),
                    restoredIndex = 0,
                )
            }
            try {
                val volDetail = apiService.getBookVolumeDetail(bookPathWord, volumeId).volume
                val cacheFile = File(cacheDir, "${bookPathWord}_$volumeId.txt")
                val rawText = if (cacheFile.exists() && cacheFile.length() > 0) {
                    withContext(Dispatchers.IO) {
                        cacheFile.setLastModified(System.currentTimeMillis())
                        cacheFile.readText()
                    }
                } else {
                    val text = if (volDetail.txtAddr.isNotBlank()) {
                        apiService.fetchNovelText(volDetail.txtAddr, volDetail.txtEncoding.ifBlank { "UTF-8" })
                    } else {
                        volDetail.contents.mapNotNull { it.content }.joinToString("\n\n")
                    }
                    withContext(Dispatchers.IO) {
                        cacheDir.mkdirs()
                        if (text.isNotBlank()) {
                            val tmpFile = File(cacheDir, "${cacheFile.name}.${System.nanoTime()}.tmp")
                            try {
                                tmpFile.writeText(text)
                                if (!tmpFile.renameTo(cacheFile)) {
                                    cacheFile.delete()
                                    if (!tmpFile.renameTo(cacheFile)) {
                                        tmpFile.copyTo(cacheFile, overwrite = true)
                                        tmpFile.delete()
                                    }
                                }
                            } finally {
                                if (tmpFile.exists()) tmpFile.delete()
                            }
                            pruneCacheDir(cacheDir, keepFile = cacheFile)
                        }
                    }
                    text
                }
                val (paragraphs, rawLineMap) = withContext(Dispatchers.Default) {
                    val filtered = ArrayList<String>(256)
                    val lineToParaList = ArrayList<Int>(256)
                    for (line in rawText.lineSequence()) {
                        val trimmed = line.trim()
                        lineToParaList.add(filtered.size)
                        if (trimmed.isNotEmpty()) {
                            filtered.add(trimmed)
                        }
                    }
                    val lineToPara = IntArray(lineToParaList.size) { lineToParaList[it] }
                    filtered to lineToPara
                }
                val saved = progressStore.get(CopyMangaProgressStore.TYPE_NOVEL, bookPathWord)
                val restoreIdx = if (saved?.itemId == volumeId) {
                    saved.positionValue.toInt().coerceIn(0, (paragraphs.size - 1).coerceAtLeast(0))
                } else {
                    0
                }
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        paragraphs = paragraphs.ifEmpty { listOf("（本卷暂无可显示的纯文本内容）") },
                        rawLineToParagraphIndex = rawLineMap,
                        chapters = volDetail.contents,
                        restoredIndex = restoreIdx,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { it.copy(isLoading = false, error = err.message ?: "加载失败") }
            }
        }
    }

    fun saveProgress(paragraphIdx: Long, totalParagraphs: Long) {
        val volId = state.value.currentVolumeId
        val volName = state.value.currentVolumeName
        flushProgress(volId, volName, paragraphIdx, totalParagraphs)
    }

    fun flushProgress(
        volumeId: String,
        volumeName: String,
        paragraphIdx: Long,
        totalParagraphs: Long,
    ) {
        if (volumeId.isBlank()) return
        persistScope.launch {
            runCatching {
                progressStore.save(
                    mediaType = CopyMangaProgressStore.TYPE_NOVEL,
                    pathWord = bookPathWord,
                    title = bookTitle,
                    cover = bookCover,
                    itemId = volumeId,
                    itemName = volumeName,
                    positionValue = paragraphIdx,
                    totalValue = totalParagraphs,
                )
            }
        }
    }

    companion object {
        private const val MAX_CACHE_BYTES = 30L * 1024L * 1024L
        private const val MAX_CACHE_FILES = 40

        private fun pruneCacheDir(dir: File, keepFile: File) {
            runCatching {
                val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".txt") } ?: return
                var totalBytes = files.sumOf { it.length() }
                if (files.size <= MAX_CACHE_FILES && totalBytes <= MAX_CACHE_BYTES) return
                val sorted = files.sortedBy { it.lastModified() }
                var remaining = files.size
                for (f in sorted) {
                    if (remaining <= MAX_CACHE_FILES && totalBytes <= MAX_CACHE_BYTES) break
                    if (f.absolutePath == keepFile.absolutePath) continue
                    val len = f.length()
                    if (f.delete()) {
                        totalBytes -= len
                        remaining--
                    }
                }
            }
        }
    }

    data class State(
        val currentVolumeId: String = "",
        val currentVolumeName: String = "",
        val hasPrevVolume: Boolean = false,
        val hasNextVolume: Boolean = false,
        val isLoading: Boolean = true,
        val paragraphs: List<String> = emptyList(),
        val rawLineToParagraphIndex: IntArray = IntArray(0),
        val chapters: List<BookVolumeChapterMarkerDto> = emptyList(),
        val restoredIndex: Int = 0,
        val error: String? = null,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is State) return false
            return currentVolumeId == other.currentVolumeId &&
                currentVolumeName == other.currentVolumeName &&
                hasPrevVolume == other.hasPrevVolume &&
                hasNextVolume == other.hasNextVolume &&
                isLoading == other.isLoading &&
                paragraphs == other.paragraphs &&
                rawLineToParagraphIndex.contentEquals(other.rawLineToParagraphIndex) &&
                chapters == other.chapters &&
                restoredIndex == other.restoredIndex &&
                error == other.error
        }

        override fun hashCode(): Int {
            var result = currentVolumeId.hashCode()
            result = 31 * result + currentVolumeName.hashCode()
            result = 31 * result + hasPrevVolume.hashCode()
            result = 31 * result + hasNextVolume.hashCode()
            result = 31 * result + isLoading.hashCode()
            result = 31 * result + paragraphs.hashCode()
            result = 31 * result + rawLineToParagraphIndex.contentHashCode()
            result = 31 * result + chapters.hashCode()
            result = 31 * result + restoredIndex
            result = 31 * result + (error?.hashCode() ?: 0)
            return result
        }
    }
}

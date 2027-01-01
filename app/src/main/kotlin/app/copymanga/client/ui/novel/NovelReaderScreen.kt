package app.copymanga.client.ui.novel

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.compositeOver
import app.copymanga.core.design.LocalCmColors
import app.copymanga.core.design.LocalCmIsDark
import app.copymanga.core.design.rememberCmColors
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmSwitchRow
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.core.data.repository.CopyMangaProgressStore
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
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private data class NovelPaperTheme(
    val name: String,
    val background: Color,
    val text: Color,
    val bar: Color,
    val card: Color,
    val accent: Color,
)

private val NOVEL_THEMES = listOf(
    NovelPaperTheme(
        name = "纯白",
        background = Color(0xFFFAFAFA),
        text = Color(0xFF1F2329),
        bar = Color(0xF0F2F4F8),
        card = Color(0xFFFFFFFF),
        accent = Color(0xFF0A6CFF),
    ),
    NovelPaperTheme(
        name = "羊皮纸",
        background = Color(0xFFF5ECD8),
        text = Color(0xFF3E3122),
        bar = Color(0xF0EAE0C8),
        card = Color(0xFFFAF3E4),
        accent = Color(0xFF9E5A1E),
    ),
    NovelPaperTheme(
        name = "护眼绿",
        background = Color(0xFFE4EFE2),
        text = Color(0xFF213325),
        bar = Color(0xF0D6E5D3),
        card = Color(0xFFEDF6EC),
        accent = Color(0xFF2E7D4F),
    ),
    NovelPaperTheme(
        name = "暗夜灰",
        background = Color(0xFF161B22),
        text = Color(0xFFD5DCE4),
        bar = Color(0xF01C232D),
        card = Color(0xFF222B36),
        accent = Color(0xFF7CC0FF),
    ),
    NovelPaperTheme(
        name = "AMOLED黑",
        background = Color(0xFF000000),
        text = Color(0xFFC8CDD4),
        bar = Color(0xF011161D),
        card = Color(0xFF18212C),
        accent = Color(0xFF7CC0FF),
    ),
)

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
        var showToc by remember { mutableStateOf(false) }
        var viewportSize by remember { mutableStateOf(IntSize.Zero) }

        var fontSize by remember { mutableIntStateOf(preferences.novelFontSize().get()) }
        var lineHeight by remember { mutableFloatStateOf(preferences.novelLineHeight().get()) }
        var paragraphSpacing by remember { mutableIntStateOf(preferences.novelParagraphSpacing().get()) }
        var firstLineIndent by remember { mutableStateOf(preferences.novelFirstLineIndent().get()) }
        var horizontalPadding by remember { mutableIntStateOf(preferences.novelHorizontalPadding().get()) }
        var themeIndex by remember { mutableIntStateOf(preferences.novelTheme().get().coerceIn(NOVEL_THEMES.indices)) }
        var lastLightThemeIndex by remember { mutableIntStateOf(if (themeIndex < 3) themeIndex else 1) }
        var keepScreenOn by remember { mutableStateOf(preferences.novelKeepScreenOn().get()) }
        var fontFamilyKey by remember { mutableStateOf(preferences.novelFontFamily().get()) }

        val paperTheme = NOVEL_THEMES[themeIndex]
        val bodyFontFamily = if (fontFamilyKey == "serif") FontFamily.Serif else FontFamily.SansSerif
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
        var hasRestored by remember(state.currentVolumeId) { mutableStateOf(false) }

        // Derived reading progress & current sub-chapter name
        val currentParagraphIdx by remember(listState, state.paragraphs.size) {
            derivedStateOf {
                if (state.paragraphs.isEmpty()) 0
                else (listState.firstVisibleItemIndex - 1).coerceIn(0, state.paragraphs.lastIndex)
            }
        }
        val progressPercent by remember(currentParagraphIdx, state.paragraphs.size) {
            derivedStateOf {
                if (state.paragraphs.size <= 1) 100
                else ((currentParagraphIdx.toFloat() / state.paragraphs.lastIndex) * 100f)
                    .roundToInt()
                    .coerceIn(0, 100)
            }
        }

        fun chapterParaIndex(marker: BookVolumeChapterMarkerDto): Int {
            return if (state.rawLineToParagraphIndex.isNotEmpty()) {
                val rawLine = marker.startLines.coerceIn(0, state.rawLineToParagraphIndex.lastIndex)
                state.rawLineToParagraphIndex[rawLine].coerceIn(0, (state.paragraphs.size - 1).coerceAtLeast(0))
            } else {
                marker.startLines.coerceIn(0, (state.paragraphs.size - 1).coerceAtLeast(0))
            }
        }

        val currentSubChapterName by remember(state.chapters, currentParagraphIdx, state.rawLineToParagraphIndex) {
            derivedStateOf {
                if (state.chapters.isEmpty()) {
                    state.currentVolumeName
                } else {
                    var active = state.chapters.first().name
                    for (marker in state.chapters) {
                        if (chapterParaIndex(marker) <= currentParagraphIdx) {
                            active = marker.name
                        } else {
                            break
                        }
                    }
                    active
                }
            }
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

        // Restore scroll index once paragraphs finish loading
        LaunchedEffect(state.currentVolumeId, state.isLoading, state.paragraphs.size, state.restoredIndex) {
            if (!state.isLoading && state.paragraphs.isNotEmpty() && !hasRestored) {
                val targetLazyIdx = if (state.restoredIndex > 0) {
                    (state.restoredIndex + 1).coerceAtMost(state.paragraphs.size)
                } else {
                    0
                }
                listState.scrollToItem(targetLazyIdx)
                hasRestored = true
            }
        }

        // Persist scroll index periodically once restored
        LaunchedEffect(listState, state.currentVolumeId, state.isLoading, hasRestored) {
            if (state.isLoading || !hasRestored || state.paragraphs.isEmpty()) return@LaunchedEffect
            snapshotFlow { listState.firstVisibleItemIndex }
                .debounce(600)
                .collect { idx ->
                    val paraIdx = (idx - 1).coerceIn(0, state.paragraphs.lastIndex)
                    screenModel.saveProgress(paraIdx.toLong(), state.paragraphs.size.toLong())
                }
        }

        fun flushCurrentProgress() {
            if (!state.isLoading && hasRestored && state.paragraphs.isNotEmpty()) {
                val paraIdx = (listState.firstVisibleItemIndex - 1).coerceIn(0, state.paragraphs.lastIndex)
                screenModel.flushProgress(
                    volumeId = state.currentVolumeId,
                    volumeName = state.currentVolumeName,
                    paragraphIdx = paraIdx.toLong(),
                    totalParagraphs = state.paragraphs.size.toLong(),
                )
            }
        }

        val latestState by rememberUpdatedState(state)
        val latestHasRestored by rememberUpdatedState(hasRestored)
        DisposableEffect(screenModel) {
            onDispose {
                val s = latestState
                if (!s.isLoading && latestHasRestored && s.paragraphs.isNotEmpty()) {
                    val paraIdx = (listState.firstVisibleItemIndex - 1).coerceIn(0, s.paragraphs.lastIndex)
                    screenModel.flushProgress(
                        volumeId = s.currentVolumeId,
                        volumeName = s.currentVolumeName,
                        paragraphIdx = paraIdx.toLong(),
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
                    val stepPx = (viewportSize.height.toFloat().coerceAtLeast(400f)) * 0.82f
                    when (keyEvent.key) {
                        Key.DirectionDown, Key.DirectionRight, Key.PageDown -> {
                            scope.launch { listState.animateScrollBy(stepPx) }
                            true
                        }
                        Key.DirectionUp, Key.DirectionLeft, Key.PageUp -> {
                            scope.launch { listState.animateScrollBy(-stepPx) }
                            true
                        }
                        Key.Spacebar -> {
                            val dir = if (keyEvent.isShiftPressed) -1f else 1f
                            scope.launch { listState.animateScrollBy(stepPx * dir) }
                            true
                        }
                        Key.M -> {
                            showChrome = !showChrome
                            true
                        }
                        Key.Escape -> {
                            when {
                                showToc -> { showToc = false; true }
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
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(viewportSize) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        val w = viewportSize.width.toFloat().coerceAtLeast(1f)
                                        val h = viewportSize.height.toFloat().coerceAtLeast(1f)
                                        val nx = tapOffset.x / w
                                        when {
                                            nx < 0.18f -> {
                                                showChrome = false
                                                scope.launch { listState.animateScrollBy(-h * 0.82f) }
                                            }
                                            nx <= 0.82f -> {
                                                showChrome = !showChrome
                                            }
                                            else -> {
                                                showChrome = false
                                                scope.launch { listState.animateScrollBy(h * 0.82f) }
                                            }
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
                            val displayPara = if (firstLineIndent && !paragraph.startsWith("　")) {
                                "\u3000\u3000$paragraph"
                            } else {
                                paragraph
                            }
                            Text(
                                text = displayPara,
                                fontSize = fontSize.sp,
                                lineHeight = (fontSize * lineHeight).sp,
                                fontFamily = bodyFontFamily,
                                color = paperTheme.text,
                            )
                        }
                        item(key = "footer_nav") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = paperTheme.card,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 28.dp)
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
                                        enabled = state.hasPrevVolume,
                                        onClick = {
                                            flushCurrentProgress()
                                            screenModel.goToPrevVolume()
                                        },
                                    ) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = paperTheme.accent)
                                        Text(
                                            "上一卷",
                                            color = if (state.hasPrevVolume) paperTheme.accent else paperTheme.text.copy(alpha = 0.3f),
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
                                        enabled = state.hasNextVolume,
                                        onClick = {
                                            flushCurrentProgress()
                                            screenModel.goToNextVolume()
                                        },
                                    ) {
                                        Text(
                                            "下一卷",
                                            color = if (state.hasNextVolume) paperTheme.accent else paperTheme.text.copy(alpha = 0.3f),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = paperTheme.accent)
                                    }
                                }
                            }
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
                        Text(
                            text = "$progressPercent%",
                            color = paperTheme.text.copy(alpha = 0.65f),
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
                                Text(
                                    text = "$currentSubChapterName · $progressPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperTheme.text.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClick = {
                                            val nextTheme = if (isLightPaper) {
                                                lastLightThemeIndex = themeIndex
                                                3 // 暗夜灰
                                            } else {
                                                lastLightThemeIndex.coerceIn(0, 2)
                                            }
                                            themeIndex = nextTheme
                                            preferences.novelTheme().set(nextTheme)
                                        },
                                    ),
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
                                        imageVector = if (isLightPaper) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                        contentDescription = if (isLightPaper) "切换夜间模式" else "切换日间模式",
                                        tint = paperTheme.text,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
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
                var sliderPos by remember(state.currentVolumeId) {
                    mutableFloatStateOf(currentParagraphIdx.toFloat())
                }
                var isDraggingSlider by remember(state.currentVolumeId) { mutableStateOf(false) }
                LaunchedEffect(currentParagraphIdx, state.currentVolumeId) {
                    if (!isDraggingSlider) {
                        sliderPos = currentParagraphIdx.toFloat()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Live Drag Progress Preview Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isDraggingSlider && state.paragraphs.size > 1,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        val previewPara = sliderPos.toInt().coerceIn(0, (state.paragraphs.size - 1).coerceAtLeast(0))
                        val previewPct = ((previewPara.toFloat() / state.paragraphs.lastIndex.coerceAtLeast(1)) * 100f).roundToInt()
                        Surface(
                            shape = CircleShape,
                            color = paperTheme.bar,
                            modifier = Modifier.border(0.8.dp, paperTheme.accent.copy(alpha = 0.5f), CircleShape),
                        ) {
                            Text(
                                text = "第 ${previewPara + 1} / ${state.paragraphs.size} 段 · $previewPct%",
                                color = paperTheme.text,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Tier 1: Volume & Paragraph Scrubber Capsule
                    if (state.paragraphs.size > 1) {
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
                                enabled = state.hasPrevVolume,
                                onClick = {
                                    flushCurrentProgress()
                                    screenModel.goToPrevVolume()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "上一卷",
                                    tint = if (state.hasPrevVolume) paperTheme.text else paperTheme.text.copy(alpha = 0.38f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Slider(
                                value = sliderPos.coerceIn(0f, state.paragraphs.lastIndex.toFloat()),
                                onValueChange = {
                                    isDraggingSlider = true
                                    sliderPos = it
                                },
                                onValueChangeFinished = {
                                    isDraggingSlider = false
                                    val targetPara = sliderPos.toInt().coerceIn(0, state.paragraphs.lastIndex)
                                    scope.launch { listState.scrollToItem(targetPara + 1) }
                                },
                                valueRange = 0f..state.paragraphs.lastIndex.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = paperTheme.accent,
                                    activeTrackColor = paperTheme.accent,
                                    inactiveTrackColor = paperTheme.text.copy(alpha = 0.16f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${((sliderPos / state.paragraphs.lastIndex.coerceAtLeast(1)) * 100f).roundToInt()}%",
                                color = paperTheme.text,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            IconButton(
                                enabled = state.hasNextVolume,
                                onClick = {
                                    flushCurrentProgress()
                                    screenModel.goToNextVolume()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一卷",
                                    tint = if (state.hasNextVolume) paperTheme.text else paperTheme.text.copy(alpha = 0.38f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // Tier 2: 3-Action Pill Dock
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
                            label = "排版设置",
                            textColor = paperTheme.text,
                            onClick = { showSettings = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                }
            }
        }

        // ---- Theme-Matched Typography Settings Sheet ----
        if (showSettings) {
            val novelSheetMaxHeight = (LocalCmWindowLayout.current.heightDp * 0.78f).coerceIn(280.dp, 680.dp)
            NovelThemedBottomSheet(
                paperTheme = paperTheme,
                onDismissRequest = { showSettings = false },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = novelSheetMaxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "轻小说排版设置",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = paperTheme.text,
                    )

                    // Paper Theme Card
                    NovelSettingsCard(paperTheme = paperTheme, title = "纸张背景主题") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            NOVEL_THEMES.forEachIndexed { idx, t ->
                                val selected = themeIndex == idx
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .heightIn(min = 74.dp)
                                        .widthIn(min = 48.dp)
                                        .semantics(mergeDescendants = true) { this.selected = selected }
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            themeIndex = idx
                                            if (idx < 3) lastLightThemeIndex = idx
                                            preferences.novelTheme().set(idx)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(t.background)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) paperTheme.accent else paperTheme.text.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            ),
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = t.accent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = t.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) paperTheme.accent else paperTheme.text.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }
                    }

                    NovelSettingsCard(paperTheme = paperTheme, title = "正文字体") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CmChip(
                                label = "黑体（无衬线）",
                                selected = fontFamilyKey != "serif",
                                onClick = {
                                    fontFamilyKey = "sans"
                                    preferences.novelFontFamily().set("sans")
                                },
                            )
                            CmChip(
                                label = "衬线（书宋感）",
                                selected = fontFamilyKey == "serif",
                                onClick = {
                                    fontFamilyKey = "serif"
                                    preferences.novelFontFamily().set("serif")
                                },
                            )
                        }
                    }

                    // Typography Card
                    NovelSettingsCard(paperTheme = paperTheme, title = "字号与版面") {
                        NovelSliderRow(
                            label = "字号",
                            valueText = "${fontSize}sp",
                            value = fontSize.toFloat(),
                            range = 13f..28f,
                            paperTheme = paperTheme,
                            onValueChange = { fontSize = it.toInt() },
                            onValueChangeFinished = { preferences.novelFontSize().set(fontSize) },
                        )
                        NovelSliderRow(
                            label = "行距",
                            valueText = "${"%.1f".format(lineHeight)}x",
                            value = lineHeight,
                            range = 1.2f..2.4f,
                            paperTheme = paperTheme,
                            onValueChange = { lineHeight = it },
                            onValueChangeFinished = { preferences.novelLineHeight().set(lineHeight) },
                        )
                        NovelSliderRow(
                            label = "段落间距",
                            valueText = "${paragraphSpacing}dp",
                            value = paragraphSpacing.toFloat(),
                            range = 4f..26f,
                            paperTheme = paperTheme,
                            onValueChange = { paragraphSpacing = it.toInt() },
                            onValueChangeFinished = { preferences.novelParagraphSpacing().set(paragraphSpacing) },
                        )
                        NovelSliderRow(
                            label = "左右边距",
                            valueText = "${horizontalPadding}dp",
                            value = horizontalPadding.toFloat(),
                            range = 10f..36f,
                            paperTheme = paperTheme,
                            onValueChange = { horizontalPadding = it.toInt() },
                            onValueChangeFinished = { preferences.novelHorizontalPadding().set(horizontalPadding) },
                        )
                    }

                    // Reading Behavior Card
                    NovelSettingsCard(paperTheme = paperTheme, title = "阅读辅助") {
                        CmSwitchRow(
                            title = "段落首行缩进（两字）",
                            checked = firstLineIndent,
                            onCheckedChange = {
                                firstLineIndent = it
                                preferences.novelFirstLineIndent().set(it)
                            },
                            contentColor = paperTheme.text,
                            secondaryTextColor = paperTheme.text.copy(alpha = 0.68f),
                        )
                        CmSwitchRow(
                            title = "阅读时保持屏幕常亮",
                            checked = keepScreenOn,
                            onCheckedChange = {
                                keepScreenOn = it
                                preferences.novelKeepScreenOn().set(it)
                            },
                            contentColor = paperTheme.text,
                            secondaryTextColor = paperTheme.text.copy(alpha = 0.68f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        // ---- Dual-Tab TOC Sheet (卷内章节 + 全书分卷) ----
        if (showToc) {
            var tocTab by remember {
                mutableIntStateOf(if (state.chapters.isNotEmpty()) 0 else 1)
            }
            val onAccentColor = if (paperTheme.accent.luminance() > 0.5f) Color(0xFF002F57) else Color.White
            val tocSheetMaxHeight = (LocalCmWindowLayout.current.heightDp * 0.78f).coerceIn(280.dp, 680.dp)
            val subChapterListState = rememberLazyListState()
            val volListState = rememberLazyListState()
            val curVolIdx = remember(allVolumeIds, state.currentVolumeId) {
                allVolumeIds.indexOf(state.currentVolumeId)
            }

            NovelThemedBottomSheet(
                paperTheme = paperTheme,
                onDismissRequest = { showToc = false },
            ) {
                val closeTocSheet = LocalCmSheetClose.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = tocSheetMaxHeight),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                            .clip(CircleShape)
                            .background(paperTheme.card)
                            .border(0.5.dp, paperTheme.text.copy(alpha = 0.10f), CircleShape)
                            .padding(3.dp),
                    ) {
                        val tabs = listOf(
                            "卷内章节 (${state.chapters.size})",
                            "全书分卷 (${allVolumeIds.size})",
                        )
                        tabs.forEachIndexed { idx, label ->
                            val selectedTabItem = tocTab == idx
                            val bg by animateColorAsState(
                                targetValue = if (selectedTabItem) paperTheme.accent else Color.Transparent,
                                animationSpec = tween(if (reducedMotion) 1 else 180),
                                label = "novelTocTabBg",
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selectedTabItem) onAccentColor else paperTheme.text,
                                animationSpec = tween(if (reducedMotion) 1 else 180),
                                label = "novelTocTabFg",
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .selectable(
                                        selected = selectedTabItem,
                                        role = Role.Tab,
                                        onClick = { tocTab = idx },
                                    ),
                            ) {
                                Text(
                                    text = label,
                                    color = fg,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = if (selectedTabItem) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = paperTheme.text.copy(alpha = 0.08f),
                        modifier = Modifier.padding(top = 6.dp),
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        AnimatedContent(
                            targetState = tocTab,
                            transitionSpec = {
                                fadeIn(tween(if (reducedMotion) 1 else 160)) togetherWith
                                    fadeOut(tween(if (reducedMotion) 1 else 140))
                            },
                            modifier = Modifier.fillMaxSize(),
                            label = "novelTocTabContent",
                        ) { tab ->
                            if (tab == 0) {
                                if (state.chapters.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "本卷暂无细分章节标记，请切换至「全书分卷」",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = paperTheme.text.copy(alpha = 0.72f),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                } else {
                                    val currentMarkerIdx = remember(state.chapters, currentSubChapterName) {
                                        state.chapters.indexOfFirst { it.name == currentSubChapterName }
                                    }
                                    LaunchedEffect(Unit) {
                                        if (currentMarkerIdx >= 0) {
                                            subChapterListState.scrollToItem((currentMarkerIdx - 2).coerceAtLeast(0))
                                        }
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = 12.dp),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    if (currentMarkerIdx >= 0) {
                                                        scope.launch {
                                                            if (reducedMotion) {
                                                                subChapterListState.scrollToItem((currentMarkerIdx - 2).coerceAtLeast(0))
                                                            } else {
                                                                subChapterListState.animateScrollToItem((currentMarkerIdx - 2).coerceAtLeast(0))
                                                            }
                                                        }
                                                    }
                                                },
                                                enabled = currentMarkerIdx >= 0,
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MyLocation,
                                                    contentDescription = null,
                                                    tint = paperTheme.accent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("定位当前位置", color = paperTheme.accent)
                                            }
                                        }
                                        LazyColumn(
                                            state = subChapterListState,
                                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                        ) {
                                            itemsIndexed(
                                                items = state.chapters,
                                                key = { _, marker -> "${chapterParaIndex(marker)}_${marker.name}" },
                                                contentType = { _, _ -> "novel_toc_chapter" },
                                            ) { _, marker ->
                                                val isActive = marker.name == currentSubChapterName
                                                val shape = RoundedCornerShape(12.dp)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 52.dp)
                                                        .semantics(mergeDescendants = true) { selected = isActive }
                                                        .clip(shape)
                                                        .background(if (isActive) paperTheme.accent.copy(alpha = 0.16f) else paperTheme.card)
                                                        .border(
                                                            width = if (isActive) 1.dp else 0.5.dp,
                                                            color = if (isActive) paperTheme.accent.copy(alpha = 0.6f) else paperTheme.text.copy(alpha = 0.08f),
                                                            shape = shape,
                                                        )
                                                        .clickable {
                                                            closeTocSheet()
                                                            val paraIdx = chapterParaIndex(marker)
                                                            val targetLazyIndex = if (state.paragraphs.isNotEmpty()) paraIdx + 1 else 0
                                                            scope.launch { listState.scrollToItem(targetLazyIndex) }
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = marker.name,
                                                        color = if (isActive) paperTheme.accent else paperTheme.text,
                                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    if (isActive) {
                                                        Text(
                                                            text = "当前",
                                                            color = paperTheme.accent,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                LaunchedEffect(curVolIdx) {
                                    if (curVolIdx >= 0) {
                                        volListState.scrollToItem((curVolIdx - 2).coerceAtLeast(0))
                                    }
                                }
                                LazyColumn(
                                    state = volListState,
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(
                                        items = allVolumeIds,
                                        key = { _, vid -> vid },
                                        contentType = { _, _ -> "novel_toc_volume" },
                                    ) { idx, vid ->
                                        val vname = allVolumeNames.getOrElse(idx) { "第 ${idx + 1} 卷" }
                                        val isCurrent = vid == state.currentVolumeId
                                        val shape = RoundedCornerShape(12.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .semantics(mergeDescendants = true) { selected = isCurrent }
                                                .clip(shape)
                                                .background(if (isCurrent) paperTheme.accent.copy(alpha = 0.16f) else paperTheme.card)
                                                .border(
                                                    width = if (isCurrent) 1.dp else 0.5.dp,
                                                    color = if (isCurrent) paperTheme.accent.copy(alpha = 0.6f) else paperTheme.text.copy(alpha = 0.08f),
                                                    shape = shape,
                                                )
                                                .clickable {
                                                    closeTocSheet()
                                                    if (!isCurrent) {
                                                        flushCurrentProgress()
                                                        screenModel.loadVolume(vid, vname)
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = vname,
                                                color = if (isCurrent) paperTheme.accent else paperTheme.text,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isCurrent) {
                                                Surface(shape = CircleShape, color = paperTheme.accent) {
                                                    Text(
                                                        text = "当前",
                                                        color = onAccentColor,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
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
            }
        }
    }
}

@Composable
private fun NovelThemedBottomSheet(
    paperTheme: NovelPaperTheme,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmAdaptiveSheet(
        onDismissRequest = onDismissRequest,
        containerColor = paperTheme.bar.copy(alpha = 1f),
        contentColor = paperTheme.text,
        imePadding = true,
    ) {
        NovelPaperScope(paperTheme = paperTheme) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun NovelPaperScope(
    paperTheme: NovelPaperTheme,
    content: @Composable () -> Unit,
) {
    val base = MaterialTheme.colorScheme
    val isLight = paperTheme.background.luminance() > 0.5f
    val unselectedChipBg = if (isLight) {
        Color.Black.copy(alpha = 0.055f).compositeOver(paperTheme.card)
    } else {
        Color.White.copy(alpha = 0.09f).compositeOver(paperTheme.card)
    }
    val selectedChipBg = paperTheme.accent
        .copy(alpha = if (isLight) 0.15f else 0.30f)
        .compositeOver(paperTheme.card)
    val selectedChipFg = if (isLight) paperTheme.accent else paperTheme.text
    val paperScheme: ColorScheme = base.copy(
        primary = paperTheme.accent,
        onPrimary = if (paperTheme.accent.luminance() > 0.45f) Color(0xFF002F57) else Color.White,
        primaryContainer = selectedChipBg,
        onPrimaryContainer = selectedChipFg,
        secondaryContainer = selectedChipBg,
        onSecondaryContainer = selectedChipFg,
        surface = paperTheme.card,
        surfaceContainerLowest = paperTheme.card,
        surfaceContainerLow = paperTheme.card,
        surfaceContainer = paperTheme.card,
        surfaceContainerHigh = unselectedChipBg,
        surfaceContainerHighest = unselectedChipBg,
        surfaceVariant = if (isLight) {
            Color.Black.copy(alpha = 0.12f).compositeOver(paperTheme.card)
        } else {
            Color.White.copy(alpha = 0.16f).compositeOver(paperTheme.card)
        },
        onSurface = paperTheme.text,
        onSurfaceVariant = paperTheme.text.copy(alpha = 0.78f),
        background = paperTheme.background,
        onBackground = paperTheme.text,
        outline = paperTheme.text.copy(alpha = 0.3f),
        outlineVariant = paperTheme.text.copy(alpha = 0.14f),
    )
    val paperCmColors = rememberCmColors(paperScheme, !isLight)
    CompositionLocalProvider(
        LocalCmIsDark provides !isLight,
        LocalCmColors provides paperCmColors,
    ) {
        MaterialTheme(colorScheme = paperScheme, content = content)
    }
}

@Composable
private fun NovelSettingsCard(
    paperTheme: NovelPaperTheme,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(paperTheme.card)
            .border(0.6.dp, paperTheme.text.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = paperTheme.accent,
        )
        content()
    }
}

@Composable
private fun NovelSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    paperTheme: NovelPaperTheme,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = paperTheme.text)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = paperTheme.accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = paperTheme.accent,
                activeTrackColor = paperTheme.accent,
                inactiveTrackColor = paperTheme.text.copy(alpha = 0.16f),
            ),
        )
    }
}

@Composable
private fun NovelDockButton(
    icon: ImageVector,
    label: String,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor.copy(alpha = 0.9f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = textColor.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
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

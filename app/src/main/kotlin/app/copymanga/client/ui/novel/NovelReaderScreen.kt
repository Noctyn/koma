package app.copymanga.client.ui.novel

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.network.dto.BookVolumeChapterMarkerDto
import app.copymanga.client.ui.components.CopyMangaErrorView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.copymanga.client.util.koinGet
import java.io.File

private data class NovelPaperTheme(
    val name: String,
    val background: Color,
    val text: Color,
    val bar: Color,
)

private val NOVEL_THEMES = listOf(
    NovelPaperTheme("纯白", Color(0xFFFAFAFA), Color(0xFF1F2329), Color(0xFFF0F2F5)),
    NovelPaperTheme("羊皮纸", Color(0xFFF6EFE0), Color(0xFF3E3122), Color(0xFFECE2CE)),
    NovelPaperTheme("护眼绿", Color(0xFFE6F0E4), Color(0xFF223325), Color(0xFFD8E6D5)),
    NovelPaperTheme("暗夜灰", Color(0xFF1C2026), Color(0xFFD5DCE4), Color(0xFF262B33)),
    NovelPaperTheme("AMOLED黑", Color(0xFF000000), Color(0xFFC8CDD4), Color(0xFF121212)),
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

        var fontSize by remember { mutableStateOf(preferences.novelFontSize().get()) }
        var lineHeight by remember { mutableStateOf(preferences.novelLineHeight().get()) }
        var horizontalPadding by remember { mutableStateOf(preferences.novelHorizontalPadding().get()) }
        var themeIndex by remember { mutableStateOf(preferences.novelTheme().get().coerceIn(NOVEL_THEMES.indices)) }
        var keepScreenOn by remember { mutableStateOf(preferences.novelKeepScreenOn().get()) }

        val paperTheme = NOVEL_THEMES[themeIndex]
        val isLightPaper = paperTheme.background.luminance() > 0.5f
        val listState = rememberLazyListState()
        var hasRestored by remember(state.currentVolumeId) { mutableStateOf(false) }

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

        // Sync system bar icon luminance with paper theme and restore on dispose
        DisposableEffect(view, isLightPaper) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val prevLightStatus = controller?.isAppearanceLightStatusBars
            val prevLightNav = controller?.isAppearanceLightNavigationBars
            controller?.isAppearanceLightStatusBars = isLightPaper
            controller?.isAppearanceLightNavigationBars = isLightPaper
            onDispose {
                if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
            }
        }

        // Restore scroll index once paragraphs finish loading (accounting for vol_title at index 0)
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

        // Flush final progress on screen exit using non-cancellable IO scope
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(paperTheme.background),
        ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.error != null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.loadVolume(state.currentVolumeId, state.currentVolumeName) },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = horizontalPadding.dp,
                            end = horizontalPadding.dp,
                            top = 48.dp,
                            bottom = 72.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy((fontSize * 0.55f).dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { showChrome = !showChrome },
                    ) {
                        item(key = "vol_title") {
                            Text(
                                text = state.currentVolumeName,
                                fontSize = (fontSize + 4).sp,
                                fontWeight = FontWeight.Bold,
                                color = paperTheme.text,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                        }
                        itemsIndexed(
                            items = state.paragraphs,
                            key = { idx, _ -> "${state.currentVolumeId}_$idx" },
                        ) { _, paragraph ->
                            Text(
                                text = paragraph,
                                fontSize = fontSize.sp,
                                lineHeight = (fontSize * lineHeight).sp,
                                color = paperTheme.text,
                            )
                        }
                        item(key = "footer_nav") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(
                                    enabled = state.hasPrevVolume,
                                    onClick = {
                                        flushCurrentProgress()
                                        screenModel.goToPrevVolume()
                                    },
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                                    Text("上一卷")
                                }
                                TextButton(
                                    enabled = state.hasNextVolume,
                                    onClick = {
                                        flushCurrentProgress()
                                        screenModel.goToNextVolume()
                                    },
                                ) {
                                    Text("下一卷")
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                                }
                            }
                        }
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
                    color = paperTheme.bar.copy(alpha = 0.94f),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = paperTheme.text)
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
                                text = state.currentVolumeName,
                                style = MaterialTheme.typography.labelSmall,
                                color = paperTheme.text.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Bottom Chrome Bar
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                val barShape = RoundedCornerShape(24.dp)
                Surface(
                    shape = barShape,
                    color = paperTheme.bar.copy(alpha = 0.94f),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .border(0.5.dp, paperTheme.text.copy(alpha = 0.14f), barShape),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            enabled = state.hasPrevVolume,
                            onClick = {
                                flushCurrentProgress()
                                screenModel.goToPrevVolume()
                            },
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "上一卷",
                                tint = paperTheme.text.copy(alpha = if (state.hasPrevVolume) 1f else 0.38f),
                            )
                        }
                        TextButton(onClick = { showToc = true }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = null, tint = paperTheme.text)
                            Text(" 目录", color = paperTheme.text)
                        }
                        TextButton(onClick = { showSettings = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = paperTheme.text)
                            Text(" 排版", color = paperTheme.text)
                        }
                        IconButton(
                            enabled = state.hasNextVolume,
                            onClick = {
                                flushCurrentProgress()
                                screenModel.goToNextVolume()
                            },
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "下一卷",
                                tint = paperTheme.text.copy(alpha = if (state.hasNextVolume) 1f else 0.38f),
                            )
                        }
                    }
                }
            }
        }

        if (showSettings) {
            ModalBottomSheet(
                onDismissRequest = { showSettings = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("轻小说排版设置", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))

                    Text("字号：${fontSize}sp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = fontSize.toFloat(),
                        onValueChange = { fontSize = it.toInt() },
                        onValueChangeFinished = { preferences.novelFontSize().set(fontSize) },
                        valueRange = 13f..28f,
                    )

                    Text("行距：${"%.1f".format(lineHeight)}x", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = lineHeight,
                        onValueChange = { lineHeight = it },
                        onValueChangeFinished = { preferences.novelLineHeight().set(lineHeight) },
                        valueRange = 1.2f..2.4f,
                    )

                    Text("左右边距：${horizontalPadding}dp", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = horizontalPadding.toFloat(),
                        onValueChange = { horizontalPadding = it.toInt() },
                        onValueChangeFinished = { preferences.novelHorizontalPadding().set(horizontalPadding) },
                        valueRange = 10f..36f,
                    )

                    Text("纸张背景主题", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        NOVEL_THEMES.forEachIndexed { idx, t ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    themeIndex = idx
                                    preferences.novelTheme().set(idx)
                                },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(t.background)
                                        .border(
                                            width = if (themeIndex == idx) 2.5.dp else 1.dp,
                                            color = if (themeIndex == idx) MaterialTheme.colorScheme.primary else Color.Gray,
                                            shape = CircleShape,
                                        ),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(t.name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("阅读时保持屏幕常亮", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = {
                                keepScreenOn = it
                                preferences.novelKeepScreenOn().set(it)
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        if (showToc) {
            ModalBottomSheet(
                onDismissRequest = { showToc = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .navigationBarsPadding(),
                ) {
                    Text(
                        text = if (state.chapters.isNotEmpty()) "卷内章节目录" else "全书分卷目录",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                        if (state.chapters.isNotEmpty()) {
                            itemsIndexed(state.chapters) { _, marker ->
                                TextButton(
                                    onClick = {
                                        showToc = false
                                        val paraIdx = if (state.rawLineToParagraphIndex.isNotEmpty()) {
                                            val rawLine = marker.startLines.coerceIn(0, state.rawLineToParagraphIndex.lastIndex)
                                            state.rawLineToParagraphIndex[rawLine].coerceIn(
                                                0,
                                                (state.paragraphs.size - 1).coerceAtLeast(0),
                                            )
                                        } else {
                                            marker.startLines.coerceIn(0, (state.paragraphs.size - 1).coerceAtLeast(0))
                                        }
                                        // +1 accounts for item(key = "vol_title") at LazyColumn index 0
                                        val targetLazyIndex = if (state.paragraphs.isNotEmpty()) paraIdx + 1 else 0
                                        scope.launch { listState.scrollToItem(targetLazyIndex) }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = marker.name,
                                        modifier = Modifier.fillMaxWidth(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(allVolumeIds) { idx, vid ->
                                val vname = allVolumeNames.getOrElse(idx) { "第 ${idx + 1} 卷" }
                                TextButton(
                                    onClick = {
                                        showToc = false
                                        flushCurrentProgress()
                                        screenModel.loadVolume(vid, vname)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = vname,
                                        fontWeight = if (vid == state.currentVolumeId) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.fillMaxWidth(),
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
                    val rawLines = rawText
                        .replace("\r\n", "\n")
                        .replace("\r", "\n")
                        .split("\n")
                    val filtered = ArrayList<String>(rawLines.size)
                    val lineToPara = IntArray(rawLines.size)
                    for (i in rawLines.indices) {
                        val trimmed = rawLines[i].trim()
                        if (trimmed.isNotEmpty()) {
                            lineToPara[i] = filtered.size
                            filtered.add(trimmed)
                        } else {
                            lineToPara[i] = filtered.size
                        }
                    }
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

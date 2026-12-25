package app.copymanga.feature.reader

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.feature.reader.viewer.PagerViewer
import app.copymanga.feature.reader.viewer.WebtoonViewer
import okhttp3.OkHttpClient
import org.koin.android.ext.android.get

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

    @Composable
    private fun ReaderScreenContent() {
        val state by viewModel.state.collectAsState()

        val modeVal by remember { readerPrefs.defaultReadingMode().changes() }
            .collectAsState(initial = readerPrefs.defaultReadingMode().get())
        val orientationVal by remember { readerPrefs.defaultOrientation().changes() }
            .collectAsState(initial = readerPrefs.defaultOrientation().get())
        val tapZoneVal by remember { readerPrefs.tapZoneLayout().changes() }
            .collectAsState(initial = readerPrefs.tapZoneLayout().get())
        val bgVal by remember { readerPrefs.backgroundColor().changes() }
            .collectAsState(initial = readerPrefs.backgroundColor().get())
        val cropBorders by remember { readerPrefs.cropBorders().changes() }
            .collectAsState(initial = readerPrefs.cropBorders().get())
        val keepScreenOn by remember { readerPrefs.keepScreenOn().changes() }
            .collectAsState(initial = readerPrefs.keepScreenOn().get())
        val showPageNumber by remember { readerPrefs.showPageNumber().changes() }
            .collectAsState(initial = readerPrefs.showPageNumber().get())
        val volumeKeys by remember { readerPrefs.volumeKeysEnabled().changes() }
            .collectAsState(initial = readerPrefs.volumeKeysEnabled().get())
        val sidePadding by remember { readerPrefs.webtoonSidePadding().changes() }
            .collectAsState(initial = readerPrefs.webtoonSidePadding().get())

        val readingMode = ReadingMode.fromValue(modeVal)
        val orientation = ReaderOrientation.fromValue(orientationVal)
        val tapZone = TapZoneLayout.fromValue(tapZoneVal)
        val readerBg = ReaderBackground.fromValue(bgVal)
        val bgColorInt = when (readerBg) {
            ReaderBackground.BLACK -> AndroidColor.BLACK
            ReaderBackground.DARK_GRAY -> AndroidColor.rgb(24, 28, 34)
            ReaderBackground.WHITE -> AndroidColor.WHITE
        }

        var overlayVisible by remember { mutableStateOf(true) }
        var showSettingsSheet by remember { mutableStateOf(false) }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showRoastSheet by remember { mutableStateOf(false) }
        var showChaptersSheet by remember { mutableStateOf(false) }

        LaunchedEffect(overlayVisible) {
            setImmersiveBars(overlayVisible)
        }
        LaunchedEffect(orientation) {
            applyOrientation(orientation)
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
                .background(Color(bgColorInt)),
        ) {
            val loader = state.pageLoader
            if (loader != null) {
                if (readingMode == ReadingMode.WEBTOON) {
                    DisposableEffect(readingMode) {
                        onDispose {
                            activeWebtoonViewer?.destroy()
                            activeWebtoonViewer = null
                        }
                    }
                    var boundRevision by remember(readingMode) { mutableStateOf(-1) }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebtoonViewer(
                                context = ctx,
                                onPageChanged = viewModel::onPageChanged,
                                onToggleMenu = { overlayVisible = !overlayVisible },
                                onNextChapter = {
                                    if (!viewModel.openNextChapter()) {
                                        Toast.makeText(ctx, "已经是最新一话了", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onPrevChapter = {
                                    if (!viewModel.openPrevChapter()) {
                                        Toast.makeText(ctx, "已经是第一话了", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ).also { viewer ->
                                activeWebtoonViewer = viewer
                                activePagerViewer = null
                                viewer.updateConfig(cropBorders, tapZone, sidePadding, bgColorInt)
                                viewer.setChapter(loader, state.currentPage, state.nextChapterName)
                                boundRevision = state.loaderRevision
                            }.container
                        },
                        update = {
                            val viewer = activeWebtoonViewer ?: return@AndroidView
                            viewer.updateConfig(cropBorders, tapZone, sidePadding, bgColorInt)
                            if (boundRevision != state.loaderRevision) {
                                viewer.setChapter(loader, state.currentPage, state.nextChapterName)
                                boundRevision = state.loaderRevision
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
                    var boundRevision by remember(readingMode) { mutableStateOf(-1) }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PagerViewer(
                                context = ctx,
                                mode = readingMode,
                                onPageChanged = viewModel::onPageChanged,
                                onToggleMenu = { overlayVisible = !overlayVisible },
                                onNextChapter = {
                                    if (!viewModel.openNextChapter()) {
                                        Toast.makeText(ctx, "已经是最新一话了", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onPrevChapter = {
                                    if (!viewModel.openPrevChapter()) {
                                        Toast.makeText(ctx, "已经是第一话了", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ).also { viewer ->
                                activePagerViewer = viewer
                                activeWebtoonViewer = null
                                viewer.updateConfig(cropBorders, tapZone, bgColorInt)
                                viewer.setChapter(loader, state.currentPage)
                                boundRevision = state.loaderRevision
                            }.container
                        },
                        update = {
                            val viewer = activePagerViewer ?: return@AndroidView
                            viewer.updateConfig(cropBorders, tapZone, bgColorInt)
                            if (boundRevision != state.loaderRevision) {
                                viewer.setChapter(loader, state.currentPage)
                                boundRevision = state.loaderRevision
                            }
                        },
                    )
                }
            }

            // Initial loading / error state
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
            } else if (state.error != null && loader == null) {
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
                        text = "${state.currentPage + 1} / ${state.totalPages}",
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
                    // Page slider bar
                    if (state.totalPages > 1) {
                        var sliderPos by remember(state.currentPage, state.loaderRevision) {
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
                                    val target = sliderPos.toInt().coerceIn(0, state.totalPages - 1)
                                    activeWebtoonViewer?.moveToPage(target)
                                    activePagerViewer?.moveToPage(target, smooth = false)
                                    viewModel.onPageChanged(target)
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

                    // Bottom quick action row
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
                                readerPrefs.defaultReadingMode().set(next.value)
                                Toast.makeText(this@ReaderActivity, "已切换：${next.label}", Toast.LENGTH_SHORT).show()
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

        // ---- Settings Sheet ----
        if (showSettingsSheet) {
            ReaderSettingsSheet(
                readingMode = readingMode,
                orientation = orientation,
                tapZone = tapZone,
                background = readerBg,
                cropBorders = cropBorders,
                volumeKeys = volumeKeys,
                keepScreenOn = keepScreenOn,
                showPageNumber = showPageNumber,
                sidePadding = sidePadding,
                onSelectMode = { readerPrefs.defaultReadingMode().set(it.value) },
                onSelectOrientation = { readerPrefs.defaultOrientation().set(it.value) },
                onSelectTapZone = { readerPrefs.tapZoneLayout().set(it.value) },
                onSelectBackground = { readerPrefs.backgroundColor().set(it.value) },
                onToggleCrop = { readerPrefs.cropBorders().set(it) },
                onToggleVolumeKeys = { readerPrefs.volumeKeysEnabled().set(it) },
                onToggleKeepScreenOn = { readerPrefs.keepScreenOn().set(it) },
                onTogglePageNumber = { readerPrefs.showPageNumber().set(it) },
                onSidePaddingChange = { readerPrefs.webtoonSidePadding().set(it) },
                onDismiss = { showSettingsSheet = false },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderSettingsSheet(
    readingMode: ReadingMode,
    orientation: ReaderOrientation,
    tapZone: TapZoneLayout,
    background: ReaderBackground,
    cropBorders: Boolean,
    volumeKeys: Boolean,
    keepScreenOn: Boolean,
    showPageNumber: Boolean,
    sidePadding: Int,
    onSelectMode: (ReadingMode) -> Unit,
    onSelectOrientation: (ReaderOrientation) -> Unit,
    onSelectTapZone: (TapZoneLayout) -> Unit,
    onSelectBackground: (ReaderBackground) -> Unit,
    onToggleCrop: (Boolean) -> Unit,
    onToggleVolumeKeys: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onTogglePageNumber: (Boolean) -> Unit,
    onSidePaddingChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("阅读器设置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Text("阅读模式", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = mode == readingMode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.label) },
                    )
                }
            }

            Text("屏幕方向", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderOrientation.entries.forEach { o ->
                    FilterChip(
                        selected = o == orientation,
                        onClick = { onSelectOrientation(o) },
                        label = { Text(o.label) },
                    )
                }
            }

            Text("点击翻页热区", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TapZoneLayout.entries.forEach { tz ->
                    FilterChip(
                        selected = tz == tapZone,
                        onClick = { onSelectTapZone(tz) },
                        label = { Text(tz.label) },
                    )
                }
            }

            Text("阅读背景", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderBackground.entries.forEach { bg ->
                    FilterChip(
                        selected = bg == background,
                        onClick = { onSelectBackground(bg) },
                        label = { Text(bg.label) },
                    )
                }
            }

            if (readingMode == ReadingMode.WEBTOON) {
                Text("条漫左右留白：$sidePadding%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = sidePadding.toFloat(),
                    onValueChange = { onSidePaddingChange(it.toInt()) },
                    valueRange = 0f..25f,
                    steps = 4,
                )
            }

            SettingSwitchRow("自动裁切白边", cropBorders, onToggleCrop)
            SettingSwitchRow("音量键翻页", volumeKeys, onToggleVolumeKeys)
            SettingSwitchRow("阅读时保持屏幕常亮", keepScreenOn, onToggleKeepScreenOn)
            SettingSwitchRow("底部常驻页码指示器", showPageNumber, onTogglePageNumber)

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderHotQualityDialog(
    prefs: CopyMangaPreferences,
    onDismiss: () -> Unit,
    onApplied: () -> Unit,
) {
    var selectedQuality by remember { mutableStateOf(prefs.imageQuality().get()) }
    var useWebp by remember { mutableStateOf(prefs.useWebp().get()) }
    var region by remember { mutableStateOf(prefs.region().get()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("画质与线路（即时生效）", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("图片清晰度", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyMangaConstants.IMAGE_QUALITIES.forEach { q ->
                        FilterChip(
                            selected = selectedQuality == q,
                            onClick = { selectedQuality = q },
                            label = { Text(if (q == "raw") "原图" else "${q}px") },
                        )
                    }
                }
                Text("图片格式", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = useWebp, onClick = { useWebp = true }, label = { Text("WebP (省流)") })
                    FilterChip(selected = !useWebp, onClick = { useWebp = false }, label = { Text("JPG") })
                }
                Text("网络区域", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = region == "0", onClick = { region = "0" }, label = { Text("海外加速") })
                    FilterChip(selected = region == "1", onClick = { region = "1" }, label = { Text("大陆直连") })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    prefs.imageQuality().set(selectedQuality)
                    prefs.useWebp().set(useWebp)
                    prefs.region().set(region)
                    onApplied()
                    onDismiss()
                },
            ) {
                Text("立即重载本话")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun ChapterRoastSheet(
    chapterName: String,
    roasts: List<app.copymanga.core.network.dto.RoastItemDto>,
    total: Int,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSend: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "章节吐槽 · $chapterName ($total)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            HorizontalDivider()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isLoading && roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    error != null && roasts.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(error)
                            TextButton(onClick = onRetry) { Text("重试") }
                        }
                    }
                    roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("还没有吐槽，来抢沙发吧！", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(roasts, key = { it.id }) { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = item.userName.ifBlank { "匿名读者" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = item.createAt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = item.comment,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("发一条本话吐槽...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        onSend(input) { input = "" }
                    },
                    enabled = input.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "发送")
                }
            }
        }
    }
}

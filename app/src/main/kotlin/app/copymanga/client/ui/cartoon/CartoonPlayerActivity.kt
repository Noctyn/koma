package app.copymanga.client.ui.cartoon

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import app.copymanga.client.ui.theme.CopyMangaTheme
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaErrorView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

class CartoonPlayerActivity : ComponentActivity() {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val cartoonPathWord = intent.getStringExtra(EXTRA_CARTOON_PATH).orEmpty()
        val cartoonTitle = intent.getStringExtra(EXTRA_CARTOON_TITLE).orEmpty()
        val cartoonCover = intent.getStringExtra(EXTRA_CARTOON_COVER).orEmpty()
        val initialChapterUuid = intent.getStringExtra(EXTRA_CHAPTER_UUID).orEmpty()
        val initialChapterName = intent.getStringExtra(EXTRA_CHAPTER_NAME).orEmpty()
        val linePathWords = intent.getStringArrayListExtra(EXTRA_LINE_PATHS).orEmpty()
        val lineNames = intent.getStringArrayListExtra(EXTRA_LINE_NAMES).orEmpty()
        val allChapterUuids = intent.getStringArrayListExtra(EXTRA_ALL_CHAPTER_UUIDS).orEmpty()
        val allChapterNames = intent.getStringArrayListExtra(EXTRA_ALL_CHAPTER_NAMES).orEmpty()

        setContent {
            CopyMangaTheme {
                CartoonPlayerScreen(
                    cartoonPathWord = cartoonPathWord,
                    cartoonTitle = cartoonTitle,
                    cartoonCover = cartoonCover,
                    initialChapterUuid = initialChapterUuid,
                    initialChapterName = initialChapterName,
                    linePathWords = linePathWords,
                    lineNames = lineNames,
                    allChapterUuids = allChapterUuids,
                    allChapterNames = allChapterNames,
                    onBack = { finish() },
                    onToggleOrientation = {
                        val isCurrentlyLandscape =
                            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                        requestedOrientation = if (isCurrentlyLandscape) {
                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        }
                    },
                )
            }
        }
    }

    @OptIn(UnstableApi::class)
    @Composable
    private fun CartoonPlayerScreen(
        cartoonPathWord: String,
        cartoonTitle: String,
        cartoonCover: String,
        initialChapterUuid: String,
        initialChapterName: String,
        linePathWords: List<String>,
        lineNames: List<String>,
        allChapterUuids: List<String>,
        allChapterNames: List<String>,
        onBack: () -> Unit,
        onToggleOrientation: () -> Unit,
    ) {
        val apiService: CopyMangaApiService = remember { koinGet() }
        val progressStore: CopyMangaProgressStore = remember { koinGet() }
        val scope = rememberCoroutineScope()
        val lifecycleOwner = LocalLifecycleOwner.current
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        var currentUuid by remember { mutableStateOf(initialChapterUuid) }
        var currentName by remember { mutableStateOf(initialChapterName) }
        var availableLinePaths by remember { mutableStateOf(linePathWords) }
        var availableLineNames by remember { mutableStateOf(lineNames) }
        var selectedLineIdx by remember { mutableIntStateOf(0) }
        var speed by remember { mutableFloatStateOf(1.0f) }
        var isLoading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var loadJob by remember { mutableStateOf<Job?>(null) }

        val exoPlayer = remember {
            val dataSourceFactory = OkHttpDataSource.Factory(apiService.apiClient)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            ExoPlayer.Builder(this)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        }

        fun saveCurrentProgress() {
            val pos = exoPlayer.currentPosition
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            val uuidSnapshot = currentUuid
            val nameSnapshot = currentName
            if (pos > 0L && uuidSnapshot.isNotBlank()) {
                persistScope.launch {
                    runCatching {
                        progressStore.save(
                            mediaType = CopyMangaProgressStore.TYPE_CARTOON,
                            pathWord = cartoonPathWord,
                            title = cartoonTitle,
                            cover = cartoonCover,
                            itemId = uuidSnapshot,
                            itemName = nameSnapshot,
                            positionValue = pos,
                            totalValue = dur,
                        )
                    }
                }
            }
        }

        // Hide system bars in landscape and restore on portrait / exit
        DisposableEffect(isLandscape) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isLandscape) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        // Pause & persist playback progress when activity pauses or stops
        DisposableEffect(lifecycleOwner, exoPlayer) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                    exoPlayer.pause()
                    saveCurrentProgress()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        // Drive FLAG_KEEP_SCREEN_ON from playback state & surface playback errors
        DisposableEffect(exoPlayer) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                override fun onPlayerError(playbackError: PlaybackException) {
                    exoPlayer.stop()
                    isLoading = false
                    error = when (playbackError.errorCode) {
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                        -> "网络连接异常，请检查网络或切换播放线路"
                        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "视频资源暂不可用（HTTP 异常），请尝试切换线路"
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
                        -> "不支持的视频格式，请尝试切换播放线路"
                        else -> playbackError.localizedMessage?.takeIf(String::isNotBlank)
                            ?: "视频播放出错（错误码 ${playbackError.errorCode}），请重试或切换线路"
                    }
                }
            }
            exoPlayer.addListener(listener)
            onDispose {
                loadJob?.cancel()
                saveCurrentProgress()
                exoPlayer.removeListener(listener)
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                exoPlayer.release()
            }
        }

        fun loadStream(uuid: String, name: String, lineIdx: Int, preservePosition: Boolean) {
            loadJob?.cancel()
            val preservedPos = if (preservePosition) exoPlayer.currentPosition.coerceAtLeast(0L) else 0L
            if (!preservePosition && currentUuid.isNotBlank() && currentUuid != uuid) {
                saveCurrentProgress()
            }
            exoPlayer.stop()
            currentUuid = uuid
            currentName = name
            selectedLineIdx = lineIdx
            isLoading = true
            error = null

            loadJob = scope.launch {
                val linePath = availableLinePaths.getOrNull(lineIdx).orEmpty()
                try {
                    val playRes = apiService.getCartoonChapterPlay(cartoonPathWord, uuid, linePath)
                    val streamUrl = playRes.resolveStreamUrl(linePath.ifBlank { null })
                    if (streamUrl.isBlank()) {
                        error("未获取到该集播放地址（可能需要登录拷贝漫画账号或切换线路）")
                    }
                    val resumeMs = if (preservePosition && preservedPos > 0L) {
                        preservedPos
                    } else {
                        val saved = progressStore.get(CopyMangaProgressStore.TYPE_CARTOON, cartoonPathWord)
                        if (saved?.itemId == uuid) saved.positionValue else 0L
                    }

                    val responseLineKeys = playRes.lines.keys.filter { it.isNotBlank() }
                    if (responseLineKeys.isNotEmpty() && responseLineKeys != availableLinePaths) {
                        val existingNameMap = availableLinePaths.zip(availableLineNames).toMap()
                        availableLinePaths = responseLineKeys
                        availableLineNames = responseLineKeys.mapIndexed { i, key ->
                            existingNameMap[key] ?: "线路 ${i + 1}"
                        }
                        val matchedIdx = responseLineKeys.indexOf(linePath)
                        selectedLineIdx = if (matchedIdx >= 0) matchedIdx else 0
                    }

                    isLoading = false
                    exoPlayer.setMediaItem(MediaItem.fromUri(streamUrl))
                    exoPlayer.playbackParameters = PlaybackParameters(speed)
                    exoPlayer.prepare()
                    if (resumeMs > 3000L) exoPlayer.seekTo(resumeMs)
                    exoPlayer.playWhenReady = true
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Throwable) {
                    isLoading = false
                    error = err.message ?: "获取播放地址失败"
                }
            }
        }

        LaunchedEffect(Unit) {
            loadStream(initialChapterUuid, initialChapterName, 0, preservePosition = false)
        }

        // Periodic progress auto-save every 10 seconds
        LaunchedEffect(currentUuid) {
            while (true) {
                delay(10_000)
                if (exoPlayer.isPlaying && exoPlayer.currentPosition > 0L) {
                    saveCurrentProgress()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!isLandscape) Modifier.statusBarsPadding() else Modifier)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CmGlassIconButton(
                    onClick = onBack,
                    tintColor = Color.Black,
                    size = 38.dp,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cartoonTitle,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currentName,
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                TextButton(
                    onClick = {
                        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                        val next = speeds[(speeds.indexOf(speed) + 1) % speeds.size]
                        speed = next
                        exoPlayer.playbackParameters = PlaybackParameters(next)
                    },
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White)
                    Text(" ${speed}x", color = Color.White)
                }
                CmGlassIconButton(
                    onClick = onToggleOrientation,
                    tintColor = Color.Black,
                    size = 38.dp,
                ) {
                    Icon(Icons.Rounded.ScreenRotation, contentDescription = "横竖屏切换", tint = Color.White)
                }
            }

            // Video Player Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (isLoading) {
                    CmLoading(color = Color.White)
                } else if (error != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CopyMangaErrorView(
                            message = error.orEmpty(),
                            onRetry = {
                                loadStream(
                                    uuid = currentUuid,
                                    name = currentName,
                                    lineIdx = selectedLineIdx,
                                    preservePosition = false,
                                )
                            },
                        )
                    }
                }
            }

            // Bottom Line & Episode Selector Strip (hidden in landscape fullscreen)
            if (!isLandscape) {
                Surface(
                    color = Color(0xFF12161C),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (availableLinePaths.size > 1) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(availableLinePaths) { idx, _ ->
                                    val label = availableLineNames.getOrElse(idx) { "线路 ${idx + 1}" }
                                    CmChip(
                                        label = label,
                                        selected = selectedLineIdx == idx,
                                        onClick = {
                                            if (selectedLineIdx != idx) {
                                                loadStream(
                                                    uuid = currentUuid,
                                                    name = currentName,
                                                    lineIdx = idx,
                                                    preservePosition = true,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        if (allChapterUuids.size > 1) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(allChapterUuids) { idx, uuid ->
                                    val epName = allChapterNames.getOrElse(idx) { "第${idx + 1}集" }
                                    CmChip(
                                        label = epName,
                                        selected = currentUuid == uuid,
                                        onClick = {
                                            if (currentUuid != uuid) {
                                                val safeLineIdx = selectedLineIdx.coerceIn(
                                                    0,
                                                    (availableLinePaths.size - 1).coerceAtLeast(0),
                                                )
                                                loadStream(
                                                    uuid = uuid,
                                                    name = epName,
                                                    lineIdx = safeLineIdx,
                                                    preservePosition = false,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val EXTRA_CARTOON_PATH = "cartoon_path"
        private const val EXTRA_CARTOON_TITLE = "cartoon_title"
        private const val EXTRA_CARTOON_COVER = "cartoon_cover"
        private const val EXTRA_CHAPTER_UUID = "chapter_uuid"
        private const val EXTRA_CHAPTER_NAME = "chapter_name"
        private const val EXTRA_LINE_PATHS = "line_paths"
        private const val EXTRA_LINE_NAMES = "line_names"
        private const val EXTRA_ALL_CHAPTER_UUIDS = "all_chapter_uuids"
        private const val EXTRA_ALL_CHAPTER_NAMES = "all_chapter_names"

        fun newIntent(
            context: Context,
            cartoonPathWord: String,
            cartoonTitle: String,
            cartoonCover: String,
            chapterUuid: String,
            chapterName: String,
            linePathWords: ArrayList<String>,
            lineNames: ArrayList<String>,
            allChapterUuids: ArrayList<String>,
            allChapterNames: ArrayList<String>,
        ): Intent = Intent(context, CartoonPlayerActivity::class.java).apply {
            putExtra(EXTRA_CARTOON_PATH, cartoonPathWord)
            putExtra(EXTRA_CARTOON_TITLE, cartoonTitle)
            putExtra(EXTRA_CARTOON_COVER, cartoonCover)
            putExtra(EXTRA_CHAPTER_UUID, chapterUuid)
            putExtra(EXTRA_CHAPTER_NAME, chapterName)
            putStringArrayListExtra(EXTRA_LINE_PATHS, linePathWords)
            putStringArrayListExtra(EXTRA_LINE_NAMES, lineNames)
            putStringArrayListExtra(EXTRA_ALL_CHAPTER_UUIDS, allChapterUuids)
            putStringArrayListExtra(EXTRA_ALL_CHAPTER_NAMES, allChapterNames)
        }
    }
}

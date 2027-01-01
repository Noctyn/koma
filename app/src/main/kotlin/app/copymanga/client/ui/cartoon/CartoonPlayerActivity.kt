package app.copymanga.client.ui.cartoon

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmSwitchRow
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.client.ui.theme.CopyMangaTheme
import app.copymanga.client.util.koinGet
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.network.api.CopyMangaApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PlayerDrawerTab {
    NONE,
    EPISODES,
    LINES,
    SPEED,
}

@OptIn(UnstableApi::class)
private enum class VideoResizeOption(val label: String, val media3Mode: Int) {
    FIT("适应", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    ZOOM("铺满", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FILL("拉伸", AspectRatioFrameLayout.RESIZE_MODE_FILL),
}

private enum class GestureType {
    NONE,
    SEEK,
    BRIGHTNESS,
    VOLUME,
}

class CartoonPlayerActivity : ComponentActivity() {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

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
            CopyMangaTheme(darkTheme = true) {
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
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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
        val audioManager = remember { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
        val scope = rememberCoroutineScope()
        val lifecycleOwner = LocalLifecycleOwner.current
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val reducedMotion = LocalCmReducedMotion.current

        var currentUuid by remember { mutableStateOf(initialChapterUuid) }
        var currentName by remember { mutableStateOf(initialChapterName) }
        var availableLinePaths by remember { mutableStateOf(linePathWords) }
        var availableLineNames by remember { mutableStateOf(lineNames) }
        var selectedLineIdx by remember { mutableIntStateOf(0) }

        var speed by remember { mutableFloatStateOf(1.0f) }
        var isLongPressBoosting by remember { mutableStateOf(false) }
        var resizeOption by remember { mutableStateOf(VideoResizeOption.FIT) }
        var autoPlayNext by remember { mutableStateOf(true) }

        var isLoading by remember { mutableStateOf(true) }
        var isBuffering by remember { mutableStateOf(false) }
        var isPlaying by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var loadJob by remember { mutableStateOf<Job?>(null) }

        var currentPosMs by remember { mutableLongStateOf(0L) }
        var durationMs by remember { mutableLongStateOf(0L) }
        var bufferedPosMs by remember { mutableLongStateOf(0L) }
        var isScrubbing by remember { mutableStateOf(false) }
        var scrubTargetMs by remember { mutableLongStateOf(0L) }

        var controlsVisible by remember { mutableStateOf(true) }
        var controlsBump by remember { mutableIntStateOf(0) }
        var isLocked by remember { mutableStateOf(false) }
        var lockIndicatorVisible by remember { mutableStateOf(false) }
        var activeDrawer by remember { mutableStateOf(PlayerDrawerTab.NONE) }

        // Transient gesture HUD state
        var activeGesture by remember { mutableStateOf(GestureType.NONE) }
        var gestureProgress by remember { mutableFloatStateOf(0f) }
        var gestureSeekTargetMs by remember { mutableLongStateOf(0L) }
        var gestureSeekDeltaMs by remember { mutableLongStateOf(0L) }
        var quickToastLabel by remember { mutableStateOf<String?>(null) }
        var quickToastNonce by remember { mutableIntStateOf(0) }

        // Auto-next countdown
        var autoNextCountdown by remember { mutableIntStateOf(0) }

        val currentEpIndex = remember(allChapterUuids, currentUuid) {
            allChapterUuids.indexOf(currentUuid)
        }
        val hasNextEpisode = currentEpIndex >= 0 && currentEpIndex < allChapterUuids.lastIndex

        fun showTransientHud(text: String) {
            quickToastLabel = text
            quickToastNonce++
        }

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

        fun loadStream(uuid: String, name: String, lineIdx: Int, preservePosition: Boolean) {
            loadJob?.cancel()
            autoNextCountdown = 0
            val preservedPos = if (preservePosition) exoPlayer.currentPosition.coerceAtLeast(0L) else 0L
            if (!preservePosition && currentUuid.isNotBlank() && currentUuid != uuid) {
                saveCurrentProgress()
            }
            exoPlayer.stop()
            currentUuid = uuid
            currentName = name
            selectedLineIdx = lineIdx
            isLoading = true
            isBuffering = false
            error = null
            currentPosMs = preservedPos
            if (!preservePosition) durationMs = 0L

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

        fun playNextEpisode() {
            if (!hasNextEpisode) return
            val nextIdx = currentEpIndex + 1
            val nextUuid = allChapterUuids[nextIdx]
            val nextName = allChapterNames.getOrElse(nextIdx) { "第${nextIdx + 1}集" }
            val safeLineIdx = selectedLineIdx.coerceIn(0, (availableLinePaths.size - 1).coerceAtLeast(0))
            loadStream(uuid = nextUuid, name = nextName, lineIdx = safeLineIdx, preservePosition = false)
        }

        // System bars immersion: hide completely in landscape, show dark edge-to-edge in portrait
        DisposableEffect(isLandscape) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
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

        // ExoPlayer listener
        DisposableEffect(exoPlayer) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    } else if (playbackState == Player.STATE_ENDED) {
                        saveCurrentProgress()
                        if (autoPlayNext && hasNextEpisode) {
                            autoNextCountdown = 3
                        } else {
                            controlsVisible = true
                        }
                    }
                }

                override fun onPlayerError(playbackError: PlaybackException) {
                    exoPlayer.stop()
                    isLoading = false
                    isBuffering = false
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

        LaunchedEffect(Unit) {
            loadStream(initialChapterUuid, initialChapterName, 0, preservePosition = false)
        }

        // Handle system Back: close open drawer / flash lock indicator / exit landscape before finishing
        BackHandler(enabled = activeDrawer != PlayerDrawerTab.NONE || isLocked || isLandscape) {
            when {
                activeDrawer != PlayerDrawerTab.NONE -> activeDrawer = PlayerDrawerTab.NONE
                isLocked -> lockIndicatorVisible = true
                isLandscape -> onToggleOrientation()
            }
        }

        // Live position ticker (300ms, only runs while actively playing)
        LaunchedEffect(exoPlayer, isPlaying) {
            if (!isScrubbing && activeGesture != GestureType.SEEK) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
                bufferedPosMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            }
            if (!isPlaying) return@LaunchedEffect
            while (true) {
                delay(300L)
                if (!isScrubbing && activeGesture != GestureType.SEEK) {
                    currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d
                    bufferedPosMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                }
            }
        }

        // Periodic progress auto-save every 10 seconds
        LaunchedEffect(currentUuid) {
            while (true) {
                delay(10_000L)
                if (exoPlayer.isPlaying && exoPlayer.currentPosition > 0L) {
                    saveCurrentProgress()
                }
            }
        }

        // Auto-hide controls after 4s while playing
        LaunchedEffect(controlsVisible, controlsBump, isPlaying, isScrubbing, activeDrawer, isLocked) {
            if (controlsVisible && isPlaying && !isScrubbing && activeDrawer == PlayerDrawerTab.NONE && !isLocked) {
                delay(4000L)
                controlsVisible = false
            }
        }

        // Auto-hide lock button indicator
        LaunchedEffect(lockIndicatorVisible, isLocked) {
            if (lockIndicatorVisible && isLocked) {
                delay(3000L)
                lockIndicatorVisible = false
            }
        }

        // Auto-hide quick toast pill
        LaunchedEffect(quickToastNonce) {
            if (quickToastNonce > 0) {
                delay(1200L)
                quickToastLabel = null
            }
        }

        // Auto-next episode countdown
        LaunchedEffect(autoNextCountdown) {
            if (autoNextCountdown > 0) {
                delay(1000L)
                if (autoNextCountdown == 1) {
                    autoNextCountdown = 0
                    playNextEpisode()
                } else if (autoNextCountdown > 1) {
                    autoNextCountdown -= 1
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            // Main Video Viewport + Floating Glass HUD + Gesture Layer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black),
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = resizeOption.media3Mode
                            setShutterBackgroundColor(AndroidColor.BLACK)
                        }
                    },
                    update = { pv ->
                        if (pv.resizeMode != resizeOption.media3Mode) {
                            pv.resizeMode = resizeOption.media3Mode
                        }
                    },
                    onRelease = { pv ->
                        pv.player = null
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Gesture Input Overlay (tap, double-tap ±10s/play, long-press 2x, drag brightness/volume/seek)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isLocked, activeDrawer) {
                            detectTapGestures(
                                onTap = {
                                    if (activeDrawer != PlayerDrawerTab.NONE) {
                                        activeDrawer = PlayerDrawerTab.NONE
                                    } else if (isLocked) {
                                        lockIndicatorVisible = !lockIndicatorVisible
                                    } else {
                                        controlsVisible = !controlsVisible
                                        controlsBump++
                                    }
                                },
                                onDoubleTap = { offset ->
                                    if (isLocked || activeDrawer != PlayerDrawerTab.NONE) return@detectTapGestures
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val ratio = offset.x / w
                                    when {
                                        ratio < 0.30f -> {
                                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                            exoPlayer.seekTo(target)
                                            currentPosMs = target
                                            showTransientHud("快退 10 秒")
                                        }
                                        ratio > 0.70f -> {
                                            val maxDur = exoPlayer.duration.coerceAtLeast(0L)
                                            val target = (exoPlayer.currentPosition + 10_000L)
                                                .let { if (maxDur > 0L) it.coerceAtMost(maxDur) else it }
                                            exoPlayer.seekTo(target)
                                            currentPosMs = target
                                            showTransientHud("快进 10 秒")
                                        }
                                        else -> {
                                            if (exoPlayer.isPlaying) {
                                                exoPlayer.pause()
                                                showTransientHud("已暂停")
                                            } else {
                                                exoPlayer.play()
                                                showTransientHud("继续播放")
                                            }
                                            controlsBump++
                                        }
                                    }
                                },
                                onLongPress = {
                                    if (isLocked || activeDrawer != PlayerDrawerTab.NONE || !exoPlayer.isPlaying) {
                                        return@detectTapGestures
                                    }
                                    val boost = if (speed >= 2.0f) 3.0f else 2.0f
                                    isLongPressBoosting = true
                                    exoPlayer.playbackParameters = PlaybackParameters(boost)
                                },
                                onPress = {
                                    tryAwaitRelease()
                                    if (isLongPressBoosting) {
                                        isLongPressBoosting = false
                                        exoPlayer.playbackParameters = PlaybackParameters(speed)
                                    }
                                },
                            )
                        }
                        .pointerInput(isLocked, activeDrawer) {
                            if (isLocked || activeDrawer != PlayerDrawerTab.NONE) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val touchSlop = viewConfiguration.touchSlop

                                var mode = GestureType.NONE
                                var totalDx = 0f
                                var totalDy = 0f
                                val startPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                val totalDurMs = exoPlayer.duration.coerceAtLeast(0L)
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val startVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                                val startBrightness = window.attributes.screenBrightness.let {
                                    if (it in 0f..1f) it else 0.5f
                                }

                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) break
                                    if (event.changes.size > 1) break

                                    val dx = change.position.x - change.previousPosition.x
                                    val dy = change.position.y - change.previousPosition.y
                                    totalDx += dx
                                    totalDy += dy

                                    if (mode == GestureType.NONE && !isLongPressBoosting) {
                                        if (abs(totalDx) > touchSlop * 1.5f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                            if (totalDurMs > 0L) {
                                                mode = GestureType.SEEK
                                                activeGesture = GestureType.SEEK
                                            }
                                        } else if (abs(totalDy) > touchSlop * 1.5f && abs(totalDy) > abs(totalDx) * 1.25f) {
                                            mode = if (downPos.x < w * 0.5f) GestureType.BRIGHTNESS else GestureType.VOLUME
                                            activeGesture = mode
                                        }
                                    }

                                    when (mode) {
                                        GestureType.SEEK -> {
                                            if (change.positionChanged()) change.consume()
                                            val deltaMs = ((totalDx / w) * 90_000f).toLong()
                                            val target = (startPosMs + deltaMs).coerceIn(0L, totalDurMs)
                                            gestureSeekTargetMs = target
                                            gestureSeekDeltaMs = target - startPosMs
                                            gestureProgress = (target.toFloat() / totalDurMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                        }
                                        GestureType.BRIGHTNESS -> {
                                            if (change.positionChanged()) change.consume()
                                            val nextB = (startBrightness - totalDy / (h * 0.72f)).coerceIn(0.02f, 1f)
                                            val lp = window.attributes
                                            lp.screenBrightness = nextB
                                            window.attributes = lp
                                            gestureProgress = nextB
                                        }
                                        GestureType.VOLUME -> {
                                            if (change.positionChanged()) change.consume()
                                            val nextV = (startVol - totalDy / (h * 0.72f)).coerceIn(0f, 1f)
                                            val targetVolInt = (nextV * maxVol).roundToInt().coerceIn(0, maxVol)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolInt, 0)
                                            gestureProgress = nextV
                                        }
                                        GestureType.NONE -> Unit
                                    }
                                } while (event.changes.any { it.pressed })

                                if (mode == GestureType.SEEK && totalDurMs > 0L) {
                                    exoPlayer.seekTo(gestureSeekTargetMs)
                                    currentPosMs = gestureSeekTargetMs
                                }
                                if (mode != GestureType.NONE) {
                                    activeGesture = GestureType.NONE
                                }
                            }
                        },
                )

                // Long-press 2x Speed Indicator Pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = isLongPressBoosting,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .then(if (!isLandscape) Modifier.statusBarsPadding() else Modifier.padding(top = 18.dp))
                        .padding(top = 14.dp),
                ) {
                    Box(
                        modifier = Modifier.playerPanelSurface(CircleShape, borderAlpha = 0.5f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FastForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${if (speed >= 2.0f) "3.0x" else "2.0x"} 倍速播放中",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Gesture Feedback Pill (Seek / Brightness / Volume)
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeGesture != GestureType.NONE,
                    enter = fadeIn(tween(if (reducedMotion) 60 else 140)),
                    exit = fadeOut(tween(if (reducedMotion) 60 else 120)),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    val smoothHudProgress by animateFloatAsState(
                        targetValue = gestureProgress,
                        animationSpec = tween(90),
                        label = "gestureHudProgress",
                    )
                    Box(
                        modifier = Modifier.playerPanelSurface(RoundedCornerShape(18.dp)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                        ) {
                            when (activeGesture) {
                                GestureType.SEEK -> {
                                    val sign = if (gestureSeekDeltaMs >= 0L) "+" else "-"
                                    Text(
                                        text = "${formatDurationMs(gestureSeekTargetMs)} / ${formatDurationMs(durationMs)}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "$sign${formatDurationMs(abs(gestureSeekDeltaMs))}",
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                GestureType.BRIGHTNESS -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Brightness6,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "亮度 ${(gestureProgress * 100).roundToInt()}%",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { smoothHudProgress },
                                        modifier = Modifier
                                            .width(136.dp)
                                            .height(4.dp)
                                            .clip(CircleShape),
                                    )
                                }
                                GestureType.VOLUME -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "音量 ${(gestureProgress * 100).roundToInt()}%",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { smoothHudProgress },
                                        modifier = Modifier
                                            .width(136.dp)
                                            .height(4.dp)
                                            .clip(CircleShape),
                                    )
                                }
                                GestureType.NONE -> Unit
                            }
                        }
                    }
                }

                // Quick transient HUD toast (e.g. "+10s", "-10s", "适应")
                androidx.compose.animation.AnimatedVisibility(
                    visible = quickToastLabel != null && activeGesture == GestureType.NONE && !isLongPressBoosting,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Box(
                        modifier = Modifier.playerPanelSurface(CircleShape),
                    ) {
                        Text(
                            text = quickToastLabel.orEmpty(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                // Loading / Buffering / Error Overlays
                if (isLoading || (isBuffering && error == null)) {
                    Box(
                        modifier = Modifier.align(Alignment.Center),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier.playerPanelSurface(RoundedCornerShape(18.dp), borderAlpha = 0.12f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            ) {
                                CmLoading(
                                    color = MaterialTheme.colorScheme.primary,
                                    size = 24.dp,
                                )
                                Text(
                                    text = if (isLoading) "正在解析播放线路..." else "缓冲中...",
                                    color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                } else if (error != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.88f),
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
                            onSurfaceColor = Color.White,
                            onSurfaceVariantColor = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }

                // Auto-next Episode Countdown Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = autoNextCountdown > 0 && hasNextEpisode,
                    enter = if (reducedMotion) fadeIn(tween(80))
                    else fadeIn(tween(160)) + slideInVertically(tween(180)) { it },
                    exit = if (reducedMotion) fadeOut(tween(80))
                    else fadeOut(tween(140)) + slideOutVertically(tween(160)) { it },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier.statusBarsPadding())
                        .padding(
                            top = if (controlsVisible) (if (isLandscape) 78.dp else 96.dp) else 16.dp,
                            end = 14.dp,
                        ),
                ) {
                    val nextEpName = allChapterNames.getOrElse(currentEpIndex + 1) { "下一集" }
                    Box(
                        modifier = Modifier
                            .widthIn(max = if (isLandscape) 310.dp else 300.dp)
                            .playerPanelSurface(RoundedCornerShape(18.dp), borderAlpha = 0.4f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${autoNextCountdown} 秒后自动连播",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = nextEpName,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = { autoNextCountdown = 0 },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("取消", color = Color.White)
                            }
                            Surface(
                                onClick = {
                                    autoNextCountdown = 0
                                    playNextEpisode()
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "立即播",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Screen Lock Floating Button (shown when locked & tapped, or on left edge when HUD visible)
                androidx.compose.animation.AnimatedVisibility(
                    visible = (isLocked && lockIndicatorVisible) || (!isLocked && controlsVisible && activeDrawer == PlayerDrawerTab.NONE),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier)
                        .padding(start = 16.dp),
                ) {
                    PlayerGlassIconButton(
                        icon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (isLocked) "解锁屏幕" else "锁定屏幕",
                        highlighted = isLocked,
                        onClick = {
                            isLocked = !isLocked
                            if (isLocked) {
                                controlsVisible = false
                                lockIndicatorVisible = true
                                showTransientHud("已锁屏防误触")
                            } else {
                                controlsVisible = true
                                controlsBump++
                                showTransientHud("已解锁")
                            }
                        },
                    )
                }

                // Top Floating Gradient HUD (auto-hides in BOTH portrait & landscape!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && !isLocked && activeDrawer == PlayerDrawerTab.NONE,
                    enter = if (reducedMotion) fadeIn(tween(80))
                    else fadeIn(tween(160)) + slideInVertically(tween(180)) { -it },
                    exit = if (reducedMotion) fadeOut(tween(80))
                    else fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it },
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    val currentLineLabel = availableLineNames.getOrElse(selectedLineIdx) { "默认线路" }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xEE080C11), Color(0xB8080C11), Color.Transparent),
                                ),
                            )
                            .then(
                                if (isLandscape) {
                                    Modifier.displayCutoutPadding().padding(horizontal = 16.dp, vertical = 12.dp)
                                } else {
                                    Modifier.statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp)
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerGlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            onClick = {
                                if (isLandscape) {
                                    onToggleOrientation()
                                } else {
                                    onBack()
                                }
                            },
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = cartoonTitle,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = currentName,
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (availableLinePaths.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .widthIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) { activeDrawer = PlayerDrawerTab.LINES },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = currentLineLabel,
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Resize Aspect Ratio Pill
                        PlayerGlassPillButton(
                            icon = Icons.Rounded.AspectRatio,
                            label = resizeOption.label,
                            onClick = {
                                val next = VideoResizeOption.entries[
                                    (resizeOption.ordinal + 1) % VideoResizeOption.entries.size
                                ]
                                resizeOption = next
                                showTransientHud("画面比例：${next.label}")
                                controlsBump++
                            },
                        )
                    }
                }

                // Center Play / Pause / ±10s Glass Controls
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && !isLocked && !isLoading && !isBuffering && error == null &&
                        activeGesture == GestureType.NONE && activeDrawer == PlayerDrawerTab.NONE,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                    ) {
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.Replay10,
                            contentDescription = "快退10秒",
                            size = 46.dp,
                            iconSize = 24.dp,
                            onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                currentPosMs = target
                                controlsBump++
                            },
                        )
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC10161D))
                                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                .clickable {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    controlsBump++
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "暂停" else "播放",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        PlayerGlassIconButton(
                            icon = Icons.Rounded.Forward10,
                            contentDescription = "快进10秒",
                            size = 46.dp,
                            iconSize = 24.dp,
                            onClick = {
                                val maxDur = exoPlayer.duration.coerceAtLeast(0L)
                                val target = (exoPlayer.currentPosition + 10_000L)
                                    .let { if (maxDur > 0L) it.coerceAtMost(maxDur) else it }
                                exoPlayer.seekTo(target)
                                currentPosMs = target
                                controlsBump++
                            },
                        )
                    }
                }

                // Bottom Floating Gradient HUD (Timeline + Actions)
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && !isLocked && activeDrawer == PlayerDrawerTab.NONE,
                    enter = if (reducedMotion) fadeIn(tween(80))
                    else fadeIn(tween(160)) + slideInVertically(tween(180)) { it },
                    exit = if (reducedMotion) fadeOut(tween(80))
                    else fadeOut(tween(140)) + slideOutVertically(tween(160)) { it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    val displayedPosMs = if (isScrubbing) scrubTargetMs else currentPosMs
                    val safeMaxMs = durationMs.coerceAtLeast(1L)
                    val hasPortraitStrip = !isLandscape && (availableLinePaths.size > 1 || allChapterUuids.size > 1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xC0080C11), Color(0xF2080C11)),
                                ),
                            )
                            .then(
                                if (isLandscape) {
                                    Modifier.displayCutoutPadding().padding(horizontal = 18.dp, vertical = 12.dp)
                                } else {
                                    Modifier
                                        .then(if (!hasPortraitStrip) Modifier.navigationBarsPadding() else Modifier)
                                        .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 10.dp)
                                },
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Timeline row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = formatDurationMs(displayedPosMs),
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Subtle buffered progress hairline behind slider
                                val bufferedFraction = (bufferedPosMs.toFloat() / safeMaxMs).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(bufferedFraction)
                                            .background(Color.White.copy(alpha = 0.34f)),
                                    )
                                }
                                Slider(
                                    value = (displayedPosMs.toFloat() / safeMaxMs).coerceIn(0f, 1f),
                                    onValueChange = { frac ->
                                        isScrubbing = true
                                        scrubTargetMs = (frac * durationMs).toLong()
                                    },
                                    onValueChangeFinished = {
                                        isScrubbing = false
                                        if (durationMs > 0L) {
                                            exoPlayer.seekTo(scrubTargetMs)
                                            currentPosMs = scrubTargetMs
                                        }
                                        controlsBump++
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = Color.Transparent,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Text(
                                text = formatDurationMs(durationMs),
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            )
                        }

                        // Action row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    controlsBump++
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "暂停" else "播放",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            if (hasNextEpisode) {
                                IconButton(
                                    onClick = { playNextEpisode() },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "下一集",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            PlayerGlassPillButton(
                                icon = Icons.Rounded.Speed,
                                label = "${speed}x",
                                onClick = { activeDrawer = PlayerDrawerTab.SPEED },
                            )
                            if (availableLinePaths.size > 1) {
                                PlayerGlassPillButton(
                                    icon = null,
                                    label = availableLineNames.getOrElse(selectedLineIdx) { "线路" },
                                    onClick = { activeDrawer = PlayerDrawerTab.LINES },
                                )
                            }
                            if (allChapterUuids.size > 1) {
                                PlayerGlassPillButton(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    label = "选集(${allChapterUuids.size})",
                                    onClick = { activeDrawer = PlayerDrawerTab.EPISODES },
                                )
                            }
                            IconButton(
                                onClick = onToggleOrientation,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (isLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = if (isLandscape) "退出全屏" else "全屏横屏",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }

                // Right-side Slide-out Glass Drawer (works seamlessly in Landscape AND Portrait!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeDrawer != PlayerDrawerTab.NONE,
                    enter = if (reducedMotion) fadeIn(tween(80))
                    else slideInHorizontally(tween(180)) { it } + fadeIn(tween(160)),
                    exit = if (reducedMotion) fadeOut(tween(80))
                    else slideOutHorizontally(tween(160)) { it } + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    val epListState = rememberLazyListState()
                    LaunchedEffect(activeDrawer, currentEpIndex) {
                        if (activeDrawer == PlayerDrawerTab.EPISODES && currentEpIndex >= 0) {
                            epListState.scrollToItem((currentEpIndex - 2).coerceAtLeast(0))
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(if (isLandscape) 310.dp else 270.dp)
                            .background(Color(0xF210161D))
                            .border(0.6.dp, Color.White.copy(alpha = 0.12f))
                            .then(
                                if (isLandscape) {
                                    Modifier.displayCutoutPadding()
                                } else {
                                    Modifier.statusBarsPadding().navigationBarsPadding()
                                },
                            )
                            .padding(
                                horizontal = 14.dp,
                                vertical = if (isLandscape) 6.dp else 12.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = when (activeDrawer) {
                                    PlayerDrawerTab.EPISODES -> "选集 (${allChapterUuids.size})"
                                    PlayerDrawerTab.LINES -> "切换播放线路"
                                    PlayerDrawerTab.SPEED -> "倍速与连播"
                                    PlayerDrawerTab.NONE -> ""
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = { activeDrawer = PlayerDrawerTab.NONE },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "关闭",
                                    tint = Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                        when (activeDrawer) {
                            PlayerDrawerTab.EPISODES -> {
                                LazyColumn(
                                    state = epListState,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    itemsIndexed(
                                        items = allChapterUuids,
                                        key = { _, uuid -> uuid },
                                        contentType = { _, _ -> "player_episode_row" },
                                    ) { idx, uuid ->
                                        val epName = allChapterNames.getOrElse(idx) { "第${idx + 1}集" }
                                        val isCurrent = currentUuid == uuid
                                        val shape = RoundedCornerShape(12.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .semantics(mergeDescendants = true) { selected = isCurrent }
                                                .clip(shape)
                                                .background(
                                                    if (isCurrent) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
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
                                                    activeDrawer = PlayerDrawerTab.NONE
                                                    if (!isCurrent) {
                                                        val safeLineIdx = selectedLineIdx.coerceIn(
                                                            0,
                                                            (availableLinePaths.size - 1).coerceAtLeast(0),
                                                        )
                                                        loadStream(uuid, epName, safeLineIdx, preservePosition = false)
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = epName,
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    Color.White.copy(alpha = 0.9f)
                                                },
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (isCurrent) {
                                                Text(
                                                    text = "播放中",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            PlayerDrawerTab.LINES -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    itemsIndexed(
                                        items = availableLinePaths,
                                        key = { idx, path -> "${idx}_$path" },
                                        contentType = { _, _ -> "player_line_row" },
                                    ) { idx, _ ->
                                        val label = availableLineNames.getOrElse(idx) { "线路 ${idx + 1}" }
                                        val selected = selectedLineIdx == idx
                                        val shape = RoundedCornerShape(12.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .semantics(mergeDescendants = true) { this.selected = selected }
                                                .clip(shape)
                                                .background(
                                                    if (selected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                                                    },
                                                )
                                                .border(
                                                    width = if (selected) 1.dp else 0.5.dp,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                                    } else {
                                                        Color.White.copy(alpha = 0.08f)
                                                    },
                                                    shape = shape,
                                                )
                                                .clickable {
                                                    activeDrawer = PlayerDrawerTab.NONE
                                                    if (selectedLineIdx != idx) {
                                                        loadStream(currentUuid, currentName, idx, preservePosition = true)
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = label,
                                                color = Color.White,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            if (selected) {
                                                Text(
                                                    text = "当前",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            PlayerDrawerTab.SPEED -> {
                                val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    speeds.forEach { s ->
                                        val isSpeedSelected = abs(speed - s) < 0.01f
                                        val shape = RoundedCornerShape(12.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .semantics(mergeDescendants = true) { selected = isSpeedSelected }
                                                .clip(shape)
                                                .background(
                                                    if (isSpeedSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
                                                    },
                                                )
                                                .clickable {
                                                    speed = s
                                                    exoPlayer.playbackParameters = PlaybackParameters(s)
                                                    activeDrawer = PlayerDrawerTab.NONE
                                                    showTransientHud("倍速：${s}x")
                                                }
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${s}x",
                                                color = Color.White,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = if (isSpeedSelected) FontWeight.Bold else FontWeight.Normal,
                                            )
                                            if (isSpeedSelected) {
                                                Text(
                                                    text = "当前",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(
                                        color = Color.White.copy(alpha = 0.08f),
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                    CmSwitchRow(
                                        title = "播完自动连播下一集",
                                        checked = autoPlayNext,
                                        onCheckedChange = { autoPlayNext = it },
                                        contentColor = Color.White,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                            PlayerDrawerTab.NONE -> Unit
                        }
                    }
                }
            }

            // Portrait-only Quick Line & Episode Strip below Video Viewport
            if (!isLandscape && (availableLinePaths.size > 1 || allChapterUuids.size > 1)) {
                val epRowState = rememberLazyListState()
                LaunchedEffect(currentEpIndex) {
                    if (currentEpIndex >= 0) {
                        epRowState.animateScrollToItem((currentEpIndex - 1).coerceAtLeast(0))
                    }
                }
                Surface(
                    color = Color(0xFF10161D),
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
                                itemsIndexed(items = availableLinePaths, key = { idx, path -> "line_${idx}_$path" }, contentType = { _, _ -> "player_line_chip" }) { idx, _ ->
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
                                state = epRowState,
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                itemsIndexed(items = allChapterUuids, key = { _, uuid -> uuid }, contentType = { _, _ -> "player_episode_chip" }) { idx, uuid ->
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

    @Composable
    private fun Modifier.playerPanelSurface(
        shape: Shape = RoundedCornerShape(18.dp),
        borderAlpha: Float = 0.16f,
    ): Modifier {
        return this
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f))
            .border(0.6.dp, Color.White.copy(alpha = borderAlpha), shape)
    }

    @Composable
    private fun PlayerGlassIconButton(
        icon: ImageVector,
        contentDescription: String,
        onClick: () -> Unit,
        size: androidx.compose.ui.unit.Dp = 40.dp,
        iconSize: androidx.compose.ui.unit.Dp = 20.dp,
        highlighted: Boolean = false,
    ) {
        Box(
            modifier = Modifier
                .size(size.coerceAtLeast(48.dp))
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(size)
                    .playerPanelSurface(
                        shape = CircleShape,
                        borderAlpha = if (highlighted) 0.7f else 0.18f,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (highlighted) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }

    @Composable
    private fun PlayerGlassPillButton(
        icon: ImageVector?,
        label: String,
        onClick: () -> Unit,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
                border = androidx.compose.foundation.BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    private fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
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

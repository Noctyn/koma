package app.copymanga.client.ui.portrait

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.PortraitDetailDto
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.util.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import app.copymanga.client.util.koinGet
import kotlin.math.abs

class PortraitDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "",
    private val fallbackCover: String = "",
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val screenModel = rememberScreenModel(tag = pathWord) { PortraitDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val detailHazeState = remember { HazeState() }
        val cm = MaterialTheme.cm

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                state.isLoading && state.post == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                }
                state.error != null && state.post == null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val post = state.post
                    val images = post?.resolvedImages().orEmpty().ifEmpty {
                        listOfNotNull(post?.cover?.ifBlank { fallbackCover }?.takeIf(String::isNotBlank))
                    }
                    val title = post?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
                    val coverUrl = post?.cover?.ifBlank { fallbackCover } ?: fallbackCover

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .hazeSource(state = detailHazeState),
                    ) {
                        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                            CmDetailHero(
                                title = title,
                                coverUrl = coverUrl,
                                coverAspectRatio = 0.75f,
                                metaContent = {
                                    val models = post?.mannequins?.joinToString(" / ") { it.name }.orEmpty()
                                    if (models.isNotBlank()) {
                                        Text(
                                            text = "模特：$models",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = "共 ${images.size} 张 · 人气 ${post?.popular ?: 0}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (state.isLock && !state.isBuy) {
                                        Text(
                                            text = "需登录拷贝账号并解锁完整高清图集",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                },
                                footerContent = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                navigator.push(PortraitViewerScreen(title = title, images = images, initialIndex = 0))
                                            },
                                            enabled = images.isNotEmpty(),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(19.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("沉浸看图", fontWeight = FontWeight.Bold)
                                        }
                                        FilledTonalButton(
                                            onClick = { screenModel.toggleCollect { msg -> context.toast(msg) } },
                                            shape = CircleShape,
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (state.isCollected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(19.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (state.isCollected) "已收藏" else "收藏")
                                        }
                                    }
                                },
                            )
                        }

                        itemsIndexed(images, key = { idx, imgUrl -> "${idx}_$imgUrl" }) { idx, imgUrl ->
                            val imgShape = RoundedCornerShape(CmRadius.sm)
                            val horizontalPad = when (idx % 3) {
                                0 -> PaddingValues(start = CmSpace.md)
                                2 -> PaddingValues(end = CmSpace.md)
                                else -> PaddingValues(0.dp)
                            }
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .padding(horizontalPad)
                                    .fillMaxWidth()
                                    .aspectRatio(0.75f)
                                    .clip(imgShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(0.5.dp, cm.cardBorder, imgShape)
                                    .cmPressable {
                                        navigator.push(PortraitViewerScreen(title = title, images = images, initialIndex = idx))
                                    },
                            )
                        }
                    }
                }
            }

            // Floating Glass Back Button
            CmGlassIconButton(
                onClick = { navigator.pop() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(horizontal = CmSpace.md, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

class PortraitDetailScreenModel(
    private val pathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
) : StateScreenModel<PortraitDetailScreenModel.State>(State()) {

    init {
        load()
    }

    fun load() {
        screenModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            runCatching { apiService.getPortraitDetail(pathWord) }
                .onSuccess { res ->
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            post = res.post,
                            isCollected = (res.collect ?: 0) > 0,
                            isLock = res.isLock,
                            isBuy = res.isBuy,
                        )
                    }
                }
                .onFailure { err ->
                    mutableState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun toggleCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        val uuid = state.value.post?.uuid ?: return
        val target = !state.value.isCollected
        screenModelScope.launch {
            runCatching { apiService.collectPost(uuid, target) }
                .onSuccess {
                    mutableState.update { it.copy(isCollected = target) }
                    onToast(if (target) "已加入写真云书架" else "已取消收藏")
                }
                .onFailure { onToast(it.message ?: "操作失败") }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val post: PortraitDetailDto? = null,
        val isCollected: Boolean = false,
        val isLock: Boolean = false,
        val isBuy: Boolean = false,
        val error: String? = null,
    )
}

class PortraitViewerScreen(
    private val title: String,
    private val images: List<String>,
    private val initialIndex: Int = 0,
) : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) {
            images.size
        }
        var saving by remember { mutableStateOf(false) }
        var showTopBar by remember { mutableStateOf(true) }

        // Prefetch adjacent images (page - 1, page + 1)
        LaunchedEffect(pagerState.currentPage, images) {
            val loader = SingletonImageLoader.get(context)
            listOf(pagerState.currentPage - 1, pagerState.currentPage + 1)
                .filter { it in images.indices }
                .forEach { targetPage ->
                    val request = ImageRequest.Builder(context)
                        .data(images[targetPage])
                        .build()
                    loader.enqueue(request)
                }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                var scale by remember(page) { mutableFloatStateOf(1f) }
                var offset by remember(page) { mutableStateOf(Offset.Zero) }
                var containerSize by remember(page) { mutableStateOf(IntSize.Zero) }
                var reloadKey by remember(page) { mutableIntStateOf(0) }

                LaunchedEffect(pagerState.settledPage) {
                    if (pagerState.settledPage != page && scale != 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { containerSize = it }
                        .pointerInput(page) {
                            detectTapGestures(
                                onTap = { showTopBar = !showTopBar },
                                onDoubleTap = { tapOffset ->
                                    if (scale > 1.01f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        val targetScale = 2.5f
                                        scale = targetScale
                                        offset = if (containerSize != IntSize.Zero) {
                                            val desired = Offset(
                                                x = (containerSize.width / 2f - tapOffset.x) * (targetScale - 1f),
                                                y = (containerSize.height / 2f - tapOffset.y) * (targetScale - 1f),
                                            )
                                            clampViewerOffset(desired, targetScale, containerSize)
                                        } else {
                                            Offset.Zero
                                        }
                                    }
                                },
                            )
                        }
                        .pointerInput(page) {
                            awaitEachGesture {
                                var zoom = 1f
                                var pan = Offset.Zero
                                var pastTouchSlop = false
                                val touchSlop = viewConfiguration.touchSlop

                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val canceled = event.changes.any { it.isConsumed }
                                    if (!canceled) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val pointerCount = event.changes.count { it.pressed }

                                        if (!pastTouchSlop) {
                                            zoom *= zoomChange
                                            pan += panChange
                                            val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                            val zoomMotion = abs(1f - zoom) * centroidSize
                                            val panMotion = pan.getDistance()
                                            if (zoomMotion > touchSlop || panMotion > touchSlop || pointerCount > 1) {
                                                pastTouchSlop = true
                                            }
                                        }

                                        if (pastTouchSlop) {
                                            if (pointerCount > 1 || zoomChange != 1f) {
                                                val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                                                scale = nextScale
                                                offset = clampViewerOffset(offset + panChange, nextScale, containerSize)
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            } else if (scale > 1.01f && panChange != Offset.Zero) {
                                                val maxX = ((containerSize.width * (scale - 1f)) / 2f).coerceAtLeast(0f)
                                                val atLeftEdge = offset.x >= maxX - 1f && panChange.x > 0f
                                                val atRightEdge = offset.x <= -maxX + 1f && panChange.x < 0f
                                                val horizontalDominant = abs(panChange.x) > abs(panChange.y)
                                                if ((atLeftEdge || atRightEdge) && horizontalDominant) {
                                                    // Pass edge horizontal swipes to HorizontalPager
                                                } else {
                                                    offset = clampViewerOffset(offset + panChange, scale, containerSize)
                                                    event.changes.forEach { change ->
                                                        if (change.positionChanged()) change.consume()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } while (!canceled && event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    key(reloadKey) {
                        SubcomposeAsyncImage(
                            model = images[page],
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            loading = {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CmLoading(color = Color.White)
                                }
                            },
                            error = {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CopyMangaErrorView(
                                        message = "图片加载失败",
                                        onRetry = { reloadKey++ },
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                ),
                        )
                    }
                }
            }

            // Top overlay bar
            AnimatedVisibility(
                visible = showTopBar,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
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
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${pagerState.currentPage + 1} / ${images.size}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(
                            enabled = !saving && images.isNotEmpty(),
                            onClick = {
                                val url = images[pagerState.currentPage]
                                scope.launch {
                                    saving = true
                                    val ok = saveImageToGallery(context, apiService, url)
                                    saving = false
                                    context.toast(if (ok) "已保存到系统相册" else "保存失败")
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "保存图片", tint = Color.White)
                        }
                    }
                }
            }

            // Bottom subtle indicator
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            )
        }
    }

    private fun clampViewerOffset(raw: Offset, targetScale: Float, size: IntSize): Offset {
        if (targetScale <= 1.01f || size == IntSize.Zero) return Offset.Zero
        val maxX = ((size.width * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
        val maxY = ((size.height * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY),
        )
    }

    private fun detectImageMimeAndExt(contentTypeHeader: String?, url: String): Pair<String, String> {
        val header = contentTypeHeader?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        return when {
            header == "image/webp" -> "image/webp" to "webp"
            header == "image/png" -> "image/png" to "png"
            header == "image/gif" -> "image/gif" to "gif"
            header == "image/jpeg" || header == "image/jpg" -> "image/jpeg" to "jpg"
            else -> {
                val path = url.substringBefore('?').lowercase()
                when {
                    path.endsWith(".webp") -> "image/webp" to "webp"
                    path.endsWith(".png") -> "image/png" to "png"
                    path.endsWith(".gif") -> "image/gif" to "gif"
                    else -> "image/jpeg" to "jpg"
                }
            }
        }
    }

    private suspend fun saveImageToGallery(
        context: Context,
        apiService: CopyMangaApiService,
        url: String,
    ): Boolean = withContext(Dispatchers.IO) {
        var insertedUri: Uri? = null
        try {
            val req = Request.Builder().url(url).get().build()
            apiService.apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val (mimeType, ext) = detectImageMimeAndExt(resp.header("Content-Type"), url)
                val filename = "copymanga_${System.currentTimeMillis()}.$ext"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CopyManga")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                insertedUri = uri

                val out = resolver.openOutputStream(uri) ?: error("无法打开相册写入流")
                out.use { outputStream ->
                    resp.body.byteStream().use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val completeValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, completeValues, null, null)
                }
                true
            }
        } catch (_: Throwable) {
            insertedUri?.let { uri ->
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
            false
        }
    }
}

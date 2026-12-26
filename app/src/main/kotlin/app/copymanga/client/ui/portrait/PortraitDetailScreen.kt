package app.copymanga.client.ui.portrait

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.io.File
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
import app.copymanga.client.ui.components.CmCoverLightboxDialog
import app.copymanga.client.ui.components.CmDetailGlassTopBar
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmDetailLoadingSkeleton
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.ui.design.LocalCmWindowLayout
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.isExpandedUi
import app.copymanga.client.util.useTwoPaneDetailUi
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
        val listState = rememberLazyListState()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val isTablet = windowLayout.isTablet
        val isExpanded = isExpandedUi()
        var showCoverLightbox by remember { mutableStateOf(false) }

        val scrolledPastHero by remember(isTablet) {
            derivedStateOf {
                if (isTablet) {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
                } else {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 280
                }
            }
        }

        val post = state.post
        val images = post?.resolvedImages().orEmpty().ifEmpty {
            listOfNotNull(post?.cover?.ifBlank { fallbackCover }?.takeIf(String::isNotBlank))
        }
        val title = post?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
        val coverUrl = post?.cover?.ifBlank { fallbackCover } ?: fallbackCover

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                state.isLoading && post == null -> {
                    CmDetailLoadingSkeleton()
                }
                state.error != null && post == null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val imgCols = if (isExpanded) 4 else 3
                    val imageRows = remember(images, imgCols) { images.chunked(imgCols) }

                    val heroContent: @Composable () -> Unit = {
                        CmDetailHero(
                            title = title,
                            coverUrl = coverUrl,
                            coverAspectRatio = 0.75f,
                            onCoverClick = if (coverUrl.isNotBlank()) ({ showCoverLightbox = true }) else null,
                            metaContent = {
                                val models = post?.mannequins?.joinToString(" / ") { it.name }.orEmpty()
                                if (models.isNotBlank()) {
                                    Text(
                                        text = "模特：$models",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "共 ${images.size} 张",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    val pop = post?.popular ?: 0
                                    if (pop > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = cm.flame,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = formatPopularCount(pop),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = cm.flame,
                                            )
                                        }
                                    }
                                }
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

                    val galleryItems: LazyListScope.() -> Unit = {
                        item(key = "gallery_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CmSpace.md, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "图集预览",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                ) {
                                    Text(
                                        text = "${images.size} 张",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        if (imageRows.isEmpty()) {
                            item(key = "empty_gallery") {
                                CopyMangaEmptyView("暂无可预览的写真图片")
                            }
                        } else {
                            lazyRowItemsIndexed(imageRows, key = { rowIdx, row -> "img_row_${rowIdx}_${row.first()}" }) { rowIdx, row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CmSpace.md),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    row.forEachIndexed { colIdx, imgUrl ->
                                        val globalIdx = rowIdx * imgCols + colIdx
                                        val imgShape = RoundedCornerShape(CmRadius.sm)
                                        AsyncImage(
                                            model = imgUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.75f)
                                                .clip(imgShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .border(0.5.dp, cm.cardBorder, imgShape)
                                                .cmPressable {
                                                    navigator.push(
                                                        PortraitViewerScreen(
                                                            title = title,
                                                            images = images,
                                                            initialIndex = globalIdx,
                                                        ),
                                                    )
                                                },
                                        )
                                    }
                                    repeat((imgCols - row.size).coerceAtLeast(0)) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (useTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .hazeSource(state = detailHazeState),
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(detailSidePaneWidth())
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 32.dp),
                            ) {
                                heroContent()
                            }
                            if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                                Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                            } else {
                                VerticalDivider(
                                    thickness = 0.5.dp,
                                    color = cm.cardBorder,
                                )
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(top = 68.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .statusBarsPadding(),
                            ) {
                                galleryItems()
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .hazeSource(state = detailHazeState),
                        ) {
                            item(key = "header") { heroContent() }
                            galleryItems()
                        }
                    }
                }
            }

            // Scroll-aware Haze Glass Top Bar
            CmDetailGlassTopBar(
                title = title,
                scrolledPastHero = scrolledPastHero,
                hazeState = detailHazeState,
                onBack = { navigator.pop() },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                CmGlassIconButton(
                    onClick = { screenModel.load() },
                    hazeState = detailHazeState,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "刷新",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        if (showCoverLightbox && coverUrl.isNotBlank()) {
            CmCoverLightboxDialog(
                coverUrl = coverUrl,
                title = title,
                onDismiss = { showCoverLightbox = false },
            )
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
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) {
            images.size
        }
        val filmstripState = rememberLazyListState()
        var saving by remember { mutableStateOf(false) }
        var sharing by remember { mutableStateOf(false) }
        var showChrome by remember { mutableStateOf(true) }
        var dismissDragY by remember { mutableFloatStateOf(0f) }

        val backdropAlpha by animateFloatAsState(
            targetValue = (1f - (dismissDragY / 850f)).coerceIn(0.30f, 1f),
            label = "portraitBackdropAlpha",
        )

        // True immersive system bars synced with showChrome
        DisposableEffect(view, showChrome) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val prevLightStatus = controller?.isAppearanceLightStatusBars
            val prevLightNav = controller?.isAppearanceLightNavigationBars
            if (controller != null) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
                if (showChrome) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            onDispose {
                if (controller != null) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                    if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
                }
            }
        }

        // Prefetch adjacent images & sync filmstrip thumbnail strip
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
            if (images.size > 1) {
                filmstripState.animateScrollToItem((pagerState.currentPage - 2).coerceAtLeast(0))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha)),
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

                val dragScale = if (scale <= 1.01f && dismissDragY > 0f) {
                    (1f - (dismissDragY / 1600f)).coerceIn(0.76f, 1f)
                } else {
                    1f
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { containerSize = it }
                        .pointerInput(page) {
                            detectTapGestures(
                                onTap = { showChrome = !showChrome },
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
                                var isPullingToDismiss = false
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
                                                if (pointerCount == 1 && scale <= 1.01f && pan.y > touchSlop && abs(pan.y) > abs(pan.x) * 1.4f) {
                                                    isPullingToDismiss = true
                                                }
                                            }
                                        }

                                        if (pastTouchSlop) {
                                            if (isPullingToDismiss) {
                                                dismissDragY = (dismissDragY + panChange.y).coerceAtLeast(0f)
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            } else if (pointerCount > 1 || zoomChange != 1f) {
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

                                if (isPullingToDismiss) {
                                    if (dismissDragY > 210f) {
                                        dismissDragY = 0f
                                        navigator.pop()
                                    } else {
                                        dismissDragY = 0f
                                    }
                                }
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
                                        onSurfaceColor = Color.White,
                                        onSurfaceVariantColor = Color.White.copy(alpha = 0.72f),
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale * dragScale,
                                    scaleY = scale * dragScale,
                                    translationX = offset.x,
                                    translationY = offset.y + if (scale <= 1.01f) dismissDragY else 0f,
                                ),
                        )
                    }
                }
            }

            // Subtle immersive page pill when chrome is hidden
            if (!showChrome && images.size > 1 && dismissDragY <= 1f) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xB80A0E13),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${images.size}",
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }
            }

            // Top frosted gradient bar
            AnimatedVisibility(
                visible = showChrome && dismissDragY <= 1f,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xEE080C11), Color(0xB8080C11), Color.Transparent),
                            ),
                        )
                        .statusBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PortraitGlassButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        onClick = { navigator.pop() },
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "第 ${pagerState.currentPage + 1} / ${images.size} 张 · 下拉可关闭",
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    PortraitGlassButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "分享图片",
                        loading = sharing,
                        enabled = !sharing && images.isNotEmpty(),
                        onClick = {
                            val url = images[pagerState.currentPage]
                            scope.launch {
                                sharing = true
                                val ok = shareImage(context, apiService, url, "$title (${pagerState.currentPage + 1}/${images.size})")
                                sharing = false
                                if (!ok) context.toast("分享失败")
                            }
                        },
                    )
                    PortraitGlassButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = "保存到相册",
                        loading = saving,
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
                    )
                }
            }

            // Bottom floating glass Thumbnail Filmstrip
            AnimatedVisibility(
                visible = showChrome && images.size > 1 && dismissDragY <= 1f,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xB8080C11), Color(0xEE080C11)),
                            ),
                        )
                        .navigationBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
                ) {
                    val stripShape = RoundedCornerShape(20.dp)
                    LazyRow(
                        state = filmstripState,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(stripShape)
                            .background(Color(0xE6111821))
                            .border(0.6.dp, Color.White.copy(alpha = 0.14f), stripShape),
                    ) {
                        lazyRowItemsIndexed(images, key = { idx, url -> "thumb_${idx}_$url" }) { idx, thumbUrl ->
                            val isSelected = pagerState.currentPage == idx
                            val thumbShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .size(width = 46.dp, height = 62.dp)
                                    .clip(thumbShape)
                                    .background(Color(0xFF1A222D))
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                                        shape = thumbShape,
                                    )
                                    .clickable {
                                        scope.launch { pagerState.scrollToPage(idx) }
                                    },
                            ) {
                                AsyncImage(
                                    model = thumbUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(if (isSelected) 1f else 0.58f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun PortraitGlassButton(
        icon: ImageVector,
        contentDescription: String,
        onClick: () -> Unit,
        loading: Boolean = false,
        enabled: Boolean = true,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CmLoading(
                    color = Color.White,
                    size = 18.dp,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }

    private suspend fun shareImage(
        context: Context,
        apiService: CopyMangaApiService,
        url: String,
        shareTitle: String,
    ): Boolean {
        val fileAndMime = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(url).get().build()
                apiService.apiClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val (mimeType, ext) = detectImageMimeAndExt(resp.header("Content-Type"), url)
                    val dir = File(context.cacheDir, "shared_portraits").apply { mkdirs() }
                    dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() }
                    val outFile = File(dir, "portrait_${System.currentTimeMillis()}.$ext")
                    outFile.outputStream().use { out -> resp.body.byteStream().copyTo(out) }
                    outFile to mimeType
                }
            }.getOrNull()
        } ?: return false

        val (file, mimeType) = fileAndMime
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.reader.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "分享写真图片"))
            true
        }.getOrDefault(false)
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

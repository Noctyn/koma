package app.copymanga.client.ui.portrait

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.copymanga.client.ui.detail.DetailActionTile
import app.copymanga.client.ui.detail.DetailBouncyToggleIcon
import app.copymanga.client.ui.detail.DetailPrimaryCtaButton
import app.copymanga.client.ui.detail.computeTopBarCollapseProgress
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.isExpandedUi
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.core.design.CmCoverLightboxDialog
import app.copymanga.core.design.CmDetailGlassTopBar
import app.copymanga.core.design.CmDetailHero
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.PortraitDetailDto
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import kotlin.math.abs
import app.copymanga.core.design.CmPortraitDetailSkeleton

class PortraitDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "",
    private val fallbackCover: String = "",
) : Screen() {

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val screenModel = rememberScreenModel(tag = pathWord) { PortraitDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val detailHazeState = remember { HazeState() }
        val listState = rememberLazyListState()
        val leftPaneScrollState = rememberScrollState()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val isExpanded = isExpandedUi()
        val density = LocalDensity.current
        var showCoverLightbox by remember { mutableStateOf(false) }
        var moreMenuExpanded by remember { mutableStateOf(false) }
        var topBarHeightPx by remember { mutableIntStateOf(0) }

        val collapseProgress by remember {
            derivedStateOf {
                computeTopBarCollapseProgress(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            }
        }

        val post = state.post
        val images = post?.resolvedImages().orEmpty().ifEmpty {
            listOfNotNull(post?.cover?.ifBlank { fallbackCover }?.takeIf(String::isNotBlank))
        }
        val title = post?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
        val coverUrl = post?.cover?.ifBlank { fallbackCover } ?: fallbackCover

        val statusBarDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val measuredTopBarDp = with(density) { topBarHeightPx.toDp() }
        val rightListTopPadding = if (topBarHeightPx > 0) measuredTopBarDp + 8.dp else 108.dp
        val heroTopPaddingInTwoPane = (measuredTopBarDp - statusBarDp + 12.dp).coerceAtLeast(60.dp)

        if (state.isLoading && post == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CmPortraitDetailSkeleton(
                    columns = if (isExpanded) 4 else 3,
                    useTwoPane = useTwoPane,
                    leftPaneWidth = detailSidePaneWidth(),
                    rightTopPadding = rightListTopPadding,
                )
                CmDetailGlassTopBar(
                    title = title.ifBlank { pathWord },
                    scrolledPastHero = false,
                    collapseProgress = 0f,
                    hazeState = detailHazeState,
                    onBack = { navigator.pop() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        } else if (state.error != null && post == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load() },
                    modifier = Modifier.fillMaxSize(),
                )
                CmDetailGlassTopBar(
                    title = title.ifBlank { pathWord },
                    scrolledPastHero = false,
                    collapseProgress = 0f,
                    hazeState = detailHazeState,
                    onBack = { navigator.pop() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        } else {
            val imgCols = if (isExpanded) 4 else 3
            val imageRows = remember(images, imgCols) { images.chunked(imgCols) }

            val heroContent: @Composable (Dp) -> Unit = { topPad ->
                CmDetailHero(
                    title = title.ifBlank { pathWord },
                    coverUrl = coverUrl,
                    coverAspectRatio = 0.75f,
                    topPadding = topPad,
                    coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp,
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
                                        text = formatPopularCount(pop.toLong()),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cm.flame,
                                    )
                                }
                            }
                        }
                    },
                )
            }

            val actionDockSection: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                ) {
                    DetailPrimaryCtaButton(
                        label = if (images.isEmpty()) "暂无图片" else "沉浸看图（共 ${images.size} 张）",
                        icon = Icons.Rounded.PhotoLibrary,
                        enabled = images.isNotEmpty(),
                        onClick = {
                            navigator.pushOnce(PortraitViewerScreen(title = title, images = images, initialIndex = 0))
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DetailActionTile(
                            label = if (state.isCollected) "已收藏" else "收藏",
                            highlighted = state.isCollected,
                            onClick = {
                                if (!prefs.isLoggedIn()) {
                                    feedback.show(
                                        message = "登录后可收藏写真图集",
                                        actionLabel = "去登录",
                                        onAction = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                    )
                                } else {
                                    screenModel.toggleCollect { msg -> feedback.show(msg) }
                                }
                            },
                            iconContent = { tint ->
                                DetailBouncyToggleIcon(
                                    active = state.isCollected,
                                    activeIcon = Icons.Rounded.Bookmark,
                                    inactiveIcon = Icons.Outlined.BookmarkBorder,
                                    tint = tint,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            val lockAndGalleryItems: LazyListScope.() -> Unit = {
                if (state.isLock && !state.isBuy) {
                    item(key = "lock_card", contentType = "lock_card") {
                        CmSurfaceCard(
                            containerColor = cardContainerColor(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = windowLayout.horizontalPadding, vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(CmSpace.md),
                                horizontalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "高清图集包含锁定内容",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "需登录拷贝账号并解锁完整高清图集后查看完整原图，当前展示服务端返回的可预览内容。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                            if (!prefs.isLoggedIn()) {
                                Button(
                                    onClick = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CmSpace.md)
                                        .padding(bottom = CmSpace.md)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Text("登录拷贝账号", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                item(key = "gallery_header", contentType = "list_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "图集预览",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${images.size} 张",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                if (imageRows.isEmpty()) {
                    item(key = "empty_gallery", contentType = "empty") {
                        CopyMangaEmptyView("暂无可预览的写真图片")
                    }
                } else {
                    lazyRowItemsIndexed(
                        items = imageRows,
                        key = { rowIdx, row -> "img_row_${rowIdx}_${row.first()}" },
                        contentType = { _, _ -> "portrait_img_row" },
                    ) { rowIdx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = windowLayout.horizontalPadding)
                                .animateItem(
                                    cmItemFadeSpec(reducedMotion),
                                    cmItemPlacementSpec(reducedMotion),
                                    cmItemFadeSpec(reducedMotion),
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEachIndexed { colIdx, imgUrl ->
                                val globalIdx = rowIdx * imgCols + colIdx
                                val imgShape = RoundedCornerShape(CmRadius.sm)
                                AsyncImage(
                                    model = imgUrl,
                                    contentDescription = "第 ${globalIdx + 1} 张预览，点击进入沉浸看图",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.75f)
                                        .clip(imgShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(0.5.dp, cardBorderColor(), imgShape)
                                        .cmPressable {
                                            navigator.pushOnce(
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

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                if (useTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = detailHazeState),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(detailSidePaneWidth())
                                .fillMaxHeight()
                                .verticalScroll(leftPaneScrollState)
                                .padding(bottom = 32.dp),
                        ) {
                            heroContent(heroTopPaddingInTwoPane)
                            actionDockSection()
                        }
                        if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                            Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                        } else {
                            VerticalDivider(thickness = 0.5.dp, color = cardBorderColor())
                        }
                        PullToRefreshBox(
                            isRefreshing = state.isRefreshing,
                            onRefresh = { screenModel.load(refreshing = true) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(top = rightListTopPadding, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                lockAndGalleryItems()
                            }
                        }
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { screenModel.load(refreshing = true) },
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = detailHazeState),
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(key = "header", contentType = "hero") { heroContent(58.dp) }
                            item(key = "actions", contentType = "actions") { actionDockSection() }
                            lockAndGalleryItems()
                        }
                    }
                }

                CmDetailGlassTopBar(
                    title = title.ifBlank { pathWord },
                    scrolledPastHero = useTwoPane || collapseProgress > 0.01f,
                    collapseProgress = if (useTwoPane) 1f else collapseProgress,
                    hazeState = detailHazeState,
                    onBack = { navigator.pop() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height },
                    actions = {
                        Box {
                            CmGlassIconButton(
                                onClick = { moreMenuExpanded = true },
                                hazeState = null,
                                size = 38.dp,
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "更多选项",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            DropdownMenu(
                                expanded = moreMenuExpanded,
                                onDismissRequest = { moreMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("刷新图集信息") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        screenModel.load(refreshing = true)
                                    },
                                )
                            }
                        }
                    },
                )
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

    fun load(refreshing: Boolean = false) {
        if (state.value.isLoading && refreshing) return
        screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing || it.post == null,
                    isRefreshing = refreshing && it.post != null,
                    error = if (it.post == null) null else it.error,
                )
            }
            runCatching { apiService.getPortraitDetail(pathWord) }
                .onSuccess { res ->
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            post = res.post,
                            isCollected = (res.collect ?: 0) > 0,
                            isLock = res.isLock,
                            isBuy = res.isBuy,
                            error = null,
                        )
                    }
                }
                .onFailure { err ->
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (it.post == null) (err.message ?: "加载失败") else it.error,
                        )
                    }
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
        val isRefreshing: Boolean = false,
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

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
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
        var isClosing by remember { mutableStateOf(false) }

        // Viewer-level transform state for active page
        val scaleAnim = remember { Animatable(1f) }
        val offsetAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val dismissDragYAnim = remember { Animatable(0f) }
        var containerSize by remember { mutableStateOf(IntSize.Zero) }

        val dismissProgress = (dismissDragYAnim.value / 600f).coerceIn(0f, 1f)
        val backdropAlpha by animateFloatAsState(
            targetValue = (1f - dismissProgress).coerceIn(0f, 1f),
            animationSpec = tween(80),
            label = "portraitBackdropAlpha",
        )

        // Capture & restore system bar appearance ONLY once per composition entry/exit (no showChrome key!)
        DisposableEffect(view) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val prevLightStatus = controller?.isAppearanceLightStatusBars
            val prevLightNav = controller?.isAppearanceLightNavigationBars
            if (controller != null) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            onDispose {
                if (controller != null) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                    if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
                }
            }
        }

        // Sync visibility & dark-bar icon mode for current showChrome state only
        LaunchedEffect(view, showChrome) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            if (controller != null) {
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
                if (showChrome) {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }

        fun resetZoomSmooth() {
            scope.launch {
                coroutineScope {
                    launch { scaleAnim.animateTo(1f, tween(220)) }
                    launch { offsetAnim.animateTo(Offset.Zero, tween(220)) }
                }
            }
        }

        BackHandler(enabled = !isClosing) {
            if (scaleAnim.value > 1.01f) {
                resetZoomSmooth()
            } else {
                navigator.pop()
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
                val targetStripIdx = (pagerState.currentPage - 2).coerceAtLeast(0)
                if (reducedMotion) filmstripState.scrollToItem(targetStripIdx)
                else filmstripState.animateScrollToItem(targetStripIdx)
            }
        }

        // Reset transform when settled page changes (page leave/enter resets to 1x)
        LaunchedEffect(pagerState.settledPage) {
            if (scaleAnim.value != 1f || offsetAnim.value != Offset.Zero) {
                scaleAnim.snapTo(1f)
                offsetAnim.snapTo(Offset.Zero)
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
                userScrollEnabled = scaleAnim.value <= 1.05f,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                var reloadKey by remember(page) { mutableIntStateOf(0) }
                val isActivePage = pagerState.currentPage == page

                val scale = if (isActivePage) scaleAnim.value else 1f
                val offset = if (isActivePage) offsetAnim.value else Offset.Zero
                val activeDismissY = if (isActivePage) dismissDragYAnim.value else 0f
                val dragScale = if (scale <= 1.01f && activeDismissY > 0f) {
                    (1f - (activeDismissY / 1600f)).coerceIn(0.76f, 1f)
                } else {
                    1f
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            if (isActivePage) containerSize = size
                        }
                        .pointerInput(page) {
                            detectTapGestures(
                                onTap = { showChrome = !showChrome },
                                onDoubleTap = { tapOffset ->
                                    if (isClosing) return@detectTapGestures
                                    val curScale = scaleAnim.value
                                    if (curScale > 1.01f) {
                                        resetZoomSmooth()
                                    } else {
                                        val targetScale = 2.5f
                                        val desired = if (containerSize != IntSize.Zero) {
                                            clampViewerOffset(
                                                Offset(
                                                    x = (containerSize.width / 2f - tapOffset.x) * (targetScale - 1f),
                                                    y = (containerSize.height / 2f - tapOffset.y) * (targetScale - 1f),
                                                ),
                                                targetScale,
                                                containerSize,
                                            )
                                        } else {
                                            Offset.Zero
                                        }
                                        scope.launch {
                                            launch { scaleAnim.animateTo(targetScale, tween(240)) }
                                            launch { offsetAnim.animateTo(desired, tween(240)) }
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
                                if (isClosing) return@awaitEachGesture
                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                    scaleAnim.stop()
                                    offsetAnim.stop()
                                    dismissDragYAnim.stop()
                                }
                                var lastScale = scaleAnim.value
                                var lastOffset = offsetAnim.value

                                do {
                                    val event = awaitPointerEvent()
                                    val canceled = event.changes.any { it.isConsumed }
                                    if (!canceled && !isClosing) {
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
                                                if (pointerCount == 1 && scaleAnim.value <= 1.01f && pan.y > touchSlop && abs(pan.y) > abs(pan.x) * 1.4f) {
                                                    isPullingToDismiss = true
                                                }
                                            }
                                        }

                                        if (pastTouchSlop) {
                                            if (isPullingToDismiss) {
                                                val nextDrag = (dismissDragYAnim.value + panChange.y).coerceAtLeast(0f)
                                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { dismissDragYAnim.snapTo(nextDrag) }
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            } else if (pointerCount > 1 || zoomChange != 1f) {
                                                val nextScale = (lastScale * zoomChange).coerceIn(1f, 4f)
                                                lastScale = nextScale
                                                lastOffset = clampViewerOffset(lastOffset + panChange, nextScale, containerSize)
                                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                                    scaleAnim.snapTo(nextScale)
                                                    offsetAnim.snapTo(lastOffset)
                                                }
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            } else if (scaleAnim.value > 1.01f && panChange != Offset.Zero) {
                                                val curScale = scaleAnim.value
                                                val maxX = ((containerSize.width * (curScale - 1f)) / 2f).coerceAtLeast(0f)
                                                val atLeftEdge = offsetAnim.value.x >= maxX - 1f && panChange.x > 0f
                                                val atRightEdge = offsetAnim.value.x <= -maxX + 1f && panChange.x < 0f
                                                val horizontalDominant = abs(panChange.x) > abs(panChange.y)
                                                if (!((atLeftEdge || atRightEdge) && horizontalDominant)) {
                                                    lastOffset = clampViewerOffset(offsetAnim.value + panChange, curScale, containerSize)
                                                    scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { offsetAnim.snapTo(lastOffset) }
                                                    event.changes.forEach { change ->
                                                        if (change.positionChanged()) change.consume()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } while (!canceled && event.changes.any { it.pressed })

                                if (isPullingToDismiss && !isClosing) {
                                    val shouldClose = dismissDragYAnim.value > 210f
                                    val fromY = dismissDragYAnim.value
                                    scope.launch {
                                        if (shouldClose) {
                                            isClosing = true
                                            dismissDragYAnim.animateTo(
                                                targetValue = (fromY + 320f).coerceAtMost(1200f),
                                                animationSpec = tween(durationMillis = 200),
                                            )
                                            navigator.pop()
                                        } else if (fromY > 0f) {
                                            dismissDragYAnim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.78f,
                                                    stiffness = Spring.StiffnessMediumLow,
                                                ),
                                            )
                                        }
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
                                        onSurfaceVariantColor = Color.White.copy(alpha = 0.78f),
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale * dragScale,
                                    scaleY = scale * dragScale,
                                    alpha = if (isActivePage && scale <= 1.01f && dismissProgress > 0f) {
                                        (1f - dismissProgress * 0.85f).coerceIn(0f, 1f)
                                    } else {
                                        1f
                                    },
                                    translationX = offset.x,
                                    translationY = offset.y + if (scale <= 1.01f) activeDismissY else 0f,
                                ),
                        )
                    }
                }
            }

            // Subtle immersive page pill when chrome is hidden
            if (!showChrome && images.size > 1 && dismissDragYAnim.value <= 1f) {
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
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }
            }

            // Top frosted gradient bar
            AnimatedVisibility(
                visible = showChrome && dismissDragYAnim.value <= 1f && !isClosing,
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
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "第 ${pagerState.currentPage + 1} / ${images.size} 张 · 下拉可关闭",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                    PortraitGlassButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "分享当前图片",
                        loading = sharing,
                        enabled = !sharing && images.isNotEmpty(),
                        onClick = {
                            val url = images[pagerState.currentPage]
                            val currentIdx = pagerState.currentPage + 1
                            scope.launch {
                                try {
                                    sharing = true
                                    val ok = shareImage(context, apiService, url, "$title ($currentIdx/${images.size})")
                                    if (!ok) feedback.show("分享图片失败，请检查网络后重试")
                                } finally {
                                    sharing = false
                                }
                            }
                        },
                    )
                    PortraitGlassButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = "保存当前图片到相册",
                        loading = saving,
                        enabled = !saving && images.isNotEmpty(),
                        onClick = {
                            val url = images[pagerState.currentPage]
                            scope.launch {
                                try {
                                    saving = true
                                    val ok = saveImageToGallery(context, apiService, url)
                                    feedback.show(if (ok) "已保存到系统相册" else "保存失败，请稍后重试")
                                } finally {
                                    saving = false
                                }
                            }
                        },
                    )
                }
            }

            // Bottom floating thumbnail Filmstrip
            AnimatedVisibility(
                visible = showChrome && images.size > 1 && dismissDragYAnim.value <= 1f && !isClosing,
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
                    val stripShape = RoundedCornerShape(CmRadius.lg)
                    LazyRow(
                        state = filmstripState,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(stripShape)
                            .background(Color(0xE6111821))
                            .border(0.6.dp, Color.White.copy(alpha = 0.14f), stripShape),
                    ) {
                        lazyRowItemsIndexed(
                            items = images,
                            key = { idx, url -> "thumb_${idx}_$url" },
                            contentType = { _, _ -> "portrait_thumb" },
                        ) { idx, thumbUrl ->
                            val isSelected = pagerState.currentPage == idx
                            val thumbShape = RoundedCornerShape(10.dp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 56.dp, height = 68.dp)
                                    .clip(thumbShape)
                                    .clickable {
                                        scope.launch {
                                            if (reducedMotion) pagerState.scrollToPage(idx)
                                            else pagerState.animateScrollToPage(idx)
                                        }
                                    }
                                    .semantics(mergeDescendants = true) {
                                        selected = isSelected
                                        contentDescription = "第 ${idx + 1} 张，共 ${images.size} 张"
                                    },
                            ) {
                                AsyncImage(
                                    model = thumbUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 46.dp, height = 62.dp)
                                        .clip(thumbShape)
                                        .background(Color(0xFF1A222D))
                                        .border(
                                            width = if (isSelected) 2.dp else 0.5.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.16f),
                                            shape = thumbShape,
                                        )
                                        .alpha(if (isSelected) 1f else 0.62f),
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
                .size(48.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, onClick = onClick)
                .semantics(mergeDescendants = true) {
                    this.contentDescription = contentDescription
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (enabled) 0.12f else 0.06f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
                    CmLoading(color = Color.White, size = 18.dp)
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
                        modifier = Modifier.size(19.dp),
                    )
                }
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

package app.copymanga.client.ui.cartoon

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.copymanga.client.ui.detail.DetailActionTile
import app.copymanga.client.ui.detail.DetailBouncyToggleIcon
import app.copymanga.client.ui.detail.DetailPrimaryCtaButton
import app.copymanga.client.ui.detail.DetailSortToggle
import app.copymanga.client.ui.detail.DetailTagFlow
import app.copymanga.client.ui.detail.computeTopBarCollapseProgress
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.isExpandedUi
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.core.data.repository.CopyMangaMediaProgress
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.design.CmCoverLightboxDialog
import app.copymanga.core.design.CmDetailGlassTopBar
import app.copymanga.core.design.CmDetailHero
import app.copymanga.core.design.CmDetailSynopsisCard
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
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
import app.copymanga.core.network.dto.CartoonChapterDto
import app.copymanga.core.network.dto.CartoonSummaryDto
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.core.design.CmCartoonDetailSkeleton

class CartoonDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "",
    private val fallbackCover: String = "",
) : Screen() {

    @OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val scope = rememberCoroutineScope()
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val screenModel = rememberScreenModel(tag = pathWord) { CartoonDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val lifecycleOwner = LocalLifecycleOwner.current
        val detailHazeState = remember { HazeState() }
        val listState = rememberLazyListState()
        val leftPaneScrollState = rememberScrollState()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val isExpanded = isExpandedUi()
        val density = LocalDensity.current

        var reverseOrder by remember { mutableStateOf(false) }
        var showCoverLightbox by remember { mutableStateOf(false) }
        var moreMenuExpanded by remember { mutableStateOf(false) }
        var topBarHeightPx by remember { mutableIntStateOf(0) }

        val collapseProgress by remember {
            derivedStateOf {
                computeTopBarCollapseProgress(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            }
        }

        DisposableEffect(lifecycleOwner, screenModel) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    screenModel.refreshProgress()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val cartoon = state.cartoon
        val title = cartoon?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
        val cover = cartoon?.cover?.ifBlank { fallbackCover } ?: fallbackCover

        fun launchEpisode(ep: CartoonChapterDto) {
            val intent = CartoonPlayerActivity.newIntent(
                context = context,
                cartoonPathWord = pathWord,
                cartoonTitle = title,
                cartoonCover = cover,
                chapterUuid = ep.uuid,
                chapterName = ep.name,
                linePathWords = ArrayList(ep.lines.map { it.pathWord }),
                lineNames = ArrayList(ep.lines.map { it.name }),
                allChapterUuids = ArrayList(state.chapters.map { it.uuid }),
                allChapterNames = ArrayList(state.chapters.map { it.name }),
            )
            runCatching { context.startActivity(intent) }
                .onFailure { feedback.show("无法启动播放器") }
        }

        val statusBarDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val measuredTopBarDp = with(density) { topBarHeightPx.toDp() }
        val rightListTopPadding = if (topBarHeightPx > 0) measuredTopBarDp + 8.dp else 108.dp
        val heroTopPaddingInTwoPane = (measuredTopBarDp - statusBarDp + 12.dp).coerceAtLeast(60.dp)

        if (state.isLoading && cartoon == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CmCartoonDetailSkeleton(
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
        } else if (state.error != null && cartoon == null) {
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
            val orderedEpisodes = remember(state.chapters, reverseOrder) {
                if (reverseOrder) state.chapters.asReversed() else state.chapters
            }
            val episodeCols = if (isExpanded) 4 else 3
            val episodeRows = remember(orderedEpisodes, episodeCols) { orderedEpisodes.chunked(episodeCols) }
            val resumeEp = state.lastProgress?.let { p -> state.chapters.firstOrNull { it.uuid == p.itemId } }
                ?: state.chapters.firstOrNull()

            val heroContent: @Composable (Dp) -> Unit = { topPad ->
                CmDetailHero(
                    title = title.ifBlank { pathWord },
                    coverUrl = cover,
                    topPadding = topPad,
                    coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp,
                    onCoverClick = if (cover.isNotBlank()) ({ showCoverLightbox = true }) else null,
                    metaContent = {
                        val meta = listOfNotNull(
                            cartoon?.category?.display?.takeIf(String::isNotBlank),
                            cartoon?.cartoonType?.display?.takeIf(String::isNotBlank),
                            cartoon?.grade?.display?.takeIf(String::isNotBlank),
                            cartoon?.years?.takeIf(String::isNotBlank),
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.popular > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = cm.flame,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "人气 ${formatPopularCount(state.popular)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cm.flame,
                                )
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
                        label = when {
                            resumeEp == null -> "暂无剧集"
                            state.lastProgress != null -> "续播 · ${resumeEp.name}"
                            else -> "播放 · ${resumeEp.name}"
                        },
                        icon = Icons.Rounded.PlayArrow,
                        enabled = resumeEp != null,
                        onClick = { resumeEp?.let(::launchEpisode) },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DetailActionTile(
                            label = if (state.isCollected) "已追番" else "追番",
                            highlighted = state.isCollected,
                            onClick = {
                                if (!prefs.isLoggedIn()) {
                                    feedback.show(
                                        message = "登录后可加入追番云书架",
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

            val synopsisAndTags: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
                ) {
                    if (!cartoon?.brief.isNullOrBlank()) {
                        CmDetailSynopsisCard(text = cartoon.brief)
                    }
                    if (!cartoon?.theme.isNullOrEmpty()) {
                        DetailTagFlow(tags = cartoon.theme.map { it.name to it.pathWord }, onTagClick = null)
                    }
                }
            }

            val episodeItems: LazyListScope.() -> Unit = {
                item(key = "ep_header", contentType = "list_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "选集列表",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${state.chapters.size} 集",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (state.chapters.size > 1) {
                            DetailSortToggle(
                                descending = reverseOrder,
                                onToggle = {
                                    reverseOrder = !reverseOrder
                                    scope.launch {
                                        if (reducedMotion) listState.scrollToItem(0) else listState.animateScrollToItem(0)
                                    }
                                },
                            )
                        }
                    }
                }

                if (episodeRows.isEmpty()) {
                    item(key = "empty_eps", contentType = "empty") {
                        CopyMangaEmptyView("暂无可播放剧集")
                    }
                } else {
                    itemsIndexed(
                        items = episodeRows,
                        key = { _, row -> "ep_row_${row.first().uuid}" },
                        contentType = { _, _ -> "cartoon_episode_row" },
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
                            row.forEach { ep ->
                                val isWatched = state.lastProgress?.itemId == ep.uuid
                                val epShape = RoundedCornerShape(CmRadius.sm)
                                Surface(
                                    shape = epShape,
                                    color = if (isWatched) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        cardContainerColor()
                                    },
                                    border = BorderStroke(
                                        width = if (isWatched) 1.dp else 0.5.dp,
                                        color = if (isWatched) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        } else {
                                            cardBorderColor()
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics(mergeDescendants = true) {
                                            stateDescription = if (isWatched) "最近播放" else ""
                                        }
                                        .clip(epShape)
                                        .cmPressable(pressedScale = 0.96f) { launchEpisode(ep) },
                                ) {
                                    Text(
                                        text = ep.name,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isWatched) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (isWatched) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 12.dp),
                                    )
                                }
                            }
                            repeat((episodeCols - row.size).coerceAtLeast(0)) {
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
                            synopsisAndTags()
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
                                contentPadding = PaddingValues(top = rightListTopPadding, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                episodeItems()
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
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(key = "header", contentType = "hero") { heroContent(58.dp) }
                            item(key = "actions", contentType = "actions") { actionDockSection() }
                            item(key = "brief_tags", contentType = "synopsis") { synopsisAndTags() }
                            episodeItems()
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
                                    text = { Text("刷新作品与剧集") },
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

        if (showCoverLightbox && cover.isNotBlank()) {
            CmCoverLightboxDialog(
                coverUrl = cover,
                title = title,
                onDismiss = { showCoverLightbox = false },
            )
        }
    }
}

class CartoonDetailScreenModel(
    private val pathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val progressStore: CopyMangaProgressStore = koinGet(),
) : StateScreenModel<CartoonDetailScreenModel.State>(State()) {

    init {
        load()
    }

    fun load(refreshing: Boolean = false) {
        if (state.value.isLoading && refreshing) return
        screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing || it.cartoon == null,
                    isRefreshing = refreshing && it.cartoon != null,
                    error = if (it.cartoon == null) null else it.error,
                )
            }
            val (detailRes, chaptersRes, progress) = coroutineScope {
                val detailDeferred = async { runCatching { apiService.getCartoonDetail(pathWord) } }
                val chaptersDeferred = async { runCatching { apiService.getCartoonChapters(pathWord) } }
                val progressDeferred = async {
                    runCatching { progressStore.get(CopyMangaProgressStore.TYPE_CARTOON, pathWord) }.getOrNull()
                }
                Triple(detailDeferred.await(), chaptersDeferred.await(), progressDeferred.await())
            }

            mutableState.update { prev ->
                prev.copy(
                    isLoading = false,
                    isRefreshing = false,
                    cartoon = detailRes.getOrNull()?.cartoon ?: prev.cartoon,
                    popular = detailRes.getOrNull()?.popular ?: prev.popular,
                    isCollected = if (detailRes.isSuccess) ((detailRes.getOrNull()?.collect ?: 0) > 0) else prev.isCollected,
                    chapters = chaptersRes.getOrNull()?.list?.takeIf { it.isNotEmpty() || prev.chapters.isEmpty() } ?: prev.chapters,
                    lastProgress = progress,
                    error = if (detailRes.isFailure && prev.cartoon == null) detailRes.exceptionOrNull()?.message else null,
                )
            }
        }
    }

    fun refreshProgress() {
        screenModelScope.launch {
            val progress = runCatching {
                progressStore.get(CopyMangaProgressStore.TYPE_CARTOON, pathWord)
            }.getOrNull()
            mutableState.update { it.copy(lastProgress = progress) }
        }
    }

    fun toggleCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        val uuid = state.value.cartoon?.uuid ?: return
        val target = !state.value.isCollected
        screenModelScope.launch {
            runCatching { apiService.collectCartoon(uuid, target) }
                .onSuccess {
                    mutableState.update { it.copy(isCollected = target) }
                    onToast(if (target) "已加入追番云书架" else "已取消追番")
                }
                .onFailure { onToast(it.message ?: "操作失败") }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val cartoon: CartoonSummaryDto? = null,
        val popular: Long = 0,
        val isCollected: Boolean = false,
        val chapters: List<CartoonChapterDto> = emptyList(),
        val lastProgress: CopyMangaMediaProgress? = null,
        val error: String? = null,
    )
}

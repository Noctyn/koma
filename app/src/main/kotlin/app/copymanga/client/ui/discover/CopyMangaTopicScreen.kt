package app.copymanga.client.ui.discover

import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmListSkeleton
import app.copymanga.core.design.CmTopicBannerListSkeleton
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.semantics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.TopicDetailResultsDto
import app.copymanga.core.network.dto.TopicItemDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmLazyListPaginationEffect
import app.copymanga.core.design.CmPaginationFooter
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CopyMangaListItemCard
import app.copymanga.core.design.CopyMangaViewModeToggleButton
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmPressable
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

class CopyMangaTopicListScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { CopyMangaTopicListScreenModel() }
        val state by screenModel.state.collectAsState()
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val cm = MaterialTheme.cm
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
        LaunchedEffect(state.error) {
            val err = state.error
            if (err != null && state.topics.isNotEmpty()) feedback.show("刷新失败：$err")
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "精选专题",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { screenModel.load(reset = true, refreshing = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            when {
                state.isLoading && state.topics.isEmpty() -> {
                    CmTopicBannerListSkeleton(
                        horizontalPadding = windowLayout.horizontalPadding,
                        topPadding = windowLayout.horizontalPadding,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                state.error != null && state.topics.isEmpty() -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load(reset = true) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                state.topics.isEmpty() -> {
                    CopyMangaEmptyView("暂无专题内容", modifier = Modifier.fillMaxSize())
                }
                else -> {
                    val listState = rememberLazyListState()
                    CmLazyListPaginationEffect(
                        listState = listState,
                        hasMore = state.hasMore,
                        isLoading = state.isLoading,
                        hasError = state.paginationError != null,
                        buffer = 3,
                        onLoadMore = { screenModel.load(reset = false) },
                    )
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(windowLayout.horizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            state.topics,
                            key = { idx, topic -> topic.pathWord.ifBlank { "t_$idx" } },
                            contentType = { _, _ -> "topic_card" },
                        ) { _, topic ->
                            val cardShape = RoundedCornerShape(CmRadius.lg)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 7.8f)
                                    .clip(cardShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(0.5.dp, cm.cardBorder, cardShape)
                                    .semantics(mergeDescendants = true) {}
                                    .cmPressable(pressedScale = 0.98f) {
                                        navigator.pushOnce(CopyMangaTopicDetailScreen(topic.pathWord, topic.title))
                                    }
                                    .animateItem(
                                        cmItemFadeSpec(reducedMotion),
                                        cmItemPlacementSpec(reducedMotion),
                                        cmItemFadeSpec(reducedMotion),
                                    ),
                            ) {
                                AsyncImage(
                                    model = topic.cover,
                                    contentDescription = topic.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                                            ),
                                        ),
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (topic.period.isNotBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                            ) {
                                                Text(
                                                    text = topic.period,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        if (topic.datetimeCreated.isNotBlank()) {
                                            Text(
                                                text = topic.datetimeCreated.take(10),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.72f),
                                            )
                                        }
                                    }
                                    Text(
                                        text = topic.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (topic.brief.isNotBlank()) {
                                        Text(
                                            text = topic.brief,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        if (state.isLoading || state.paginationError != null) {
                            item(key = "topic_list_footer") {
                                CmPaginationFooter(
                                    isLoading = state.isLoading,
                                    error = state.paginationError,
                                    onRetry = { screenModel.load(reset = false) },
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

class CopyMangaTopicListScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CopyMangaTopicListScreenModel.State>(State()) {

    private var loadJob: Job? = null

    init {
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val offset = if (reset) 0 else state.value.topics.size
        mutableState.update {
            it.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                error = if (reset) null else it.error,
                paginationError = null,
            )
        }
        loadJob = screenModelScope.launch {
            runCatching { apiService.getTopics(limit = 20, offset = offset) }
                .onSuccess { res ->
                    mutableState.update { prev ->
                        val merged = (if (reset) res.list else prev.topics + res.list)
                            .distinctBy { it.pathWord.ifBlank { it.title } }
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            topics = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                        )
                    }
                }
                .onFailure { err ->
                    mutableState.update { prev ->
                        if ((reset && !refreshing) || prev.topics.isEmpty()) {
                            prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                        } else {
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = if (refreshing) err.message else prev.error,
                                paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                            )
                        }
                    }
                }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val topics: List<TopicItemDto> = emptyList(),
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

class CopyMangaTopicDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "专题详情",
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel(tag = pathWord) { CopyMangaTopicDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
        LaunchedEffect(state.error) {
            val err = state.error
            if (err != null && state.comics.isNotEmpty()) feedback.show("刷新失败：$err")
        }
        var isListMode by rememberSaveable("topic-$pathWord") { mutableStateOf(false) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = state.detail?.title?.ifBlank { fallbackTitle } ?: fallbackTitle,
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        CopyMangaViewModeToggleButton(
                            isListMode = isListMode,
                            onToggle = { isListMode = !isListMode },
                        )
                    },
                )
            },
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { screenModel.load(reset = true, refreshing = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            when {
                state.isLoading && state.detail == null && state.comics.isEmpty() -> {
                    if (isListMode) {
                        CmListSkeleton(
                            horizontalPadding = windowLayout.horizontalPadding,
                            topPadding = windowLayout.horizontalPadding,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CmCoverGridSkeleton(
                            horizontalPadding = windowLayout.horizontalPadding,
                            topPadding = windowLayout.horizontalPadding,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                state.error != null && state.detail == null && state.comics.isEmpty() -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load(reset = true) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                isListMode -> {
                    val listState = rememberLazyListState()
                    CmLazyListPaginationEffect(
                        listState = listState,
                        hasMore = state.hasMore,
                        isLoading = state.isLoading,
                        hasError = state.paginationError != null,
                        onLoadMore = { screenModel.load(reset = false) },
                    )
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(windowLayout.horizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        state.detail?.let { detail ->
                            item(key = "topic_header") {
                                TopicDetailHeaderCard(
                                    detail = detail,
                                    totalCount = state.total.takeIf { it > 0 } ?: state.comics.size,
                                )
                            }
                        }
                        if (state.comics.isEmpty() && !state.isLoading) {
                            item(key = "empty") { CopyMangaEmptyView("该专题暂未关联漫画") }
                        } else {
                            itemsIndexed(
                                state.comics,
                                key = { idx, comic -> comic.pathWord.ifBlank { "td_$idx" } },
                                contentType = { _, _ -> "topic_detail_item" },
                            ) { _, comic ->
                                CopyMangaListItemCard(
                                    title = comic.name,
                                    coverUrl = comic.cover,
                                    subtitle = comic.displayAuthor().ifBlank { null },
                                    badge = comic.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                    onClick = {
                                        scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                    },
                                    modifier = Modifier.animateItem(
                                        cmItemFadeSpec(reducedMotion),
                                        cmItemPlacementSpec(reducedMotion),
                                        cmItemFadeSpec(reducedMotion),
                                    ),
                                )
                            }
                            if (state.isLoading || state.paginationError != null) {
                                item(key = "topic_detail_footer") {
                                    CmPaginationFooter(
                                        isLoading = state.isLoading,
                                        error = state.paginationError,
                                        onRetry = { screenModel.load(reset = false) },
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    val gridState = rememberLazyGridState()
                    CmLazyGridPaginationEffect(
                        gridState = gridState,
                        hasMore = state.hasMore,
                        isLoading = state.isLoading,
                        hasError = state.paginationError != null,
                        onLoadMore = { screenModel.load(reset = false) },
                    )
                    LazyVerticalGrid(
                        state = gridState,
                        columns = CmCoverGridCells(),
                        contentPadding = PaddingValues(windowLayout.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        state.detail?.let { detail ->
                            item(span = { GridItemSpan(maxLineSpan) }, key = "topic_header") {
                                TopicDetailHeaderCard(
                                    detail = detail,
                                    totalCount = state.total.takeIf { it > 0 } ?: state.comics.size,
                                )
                            }
                        }
                        if (state.comics.isEmpty() && !state.isLoading) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                                CopyMangaEmptyView("该专题暂未关联漫画")
                            }
                        } else {
                            itemsIndexed(
                                state.comics,
                                key = { idx, comic -> comic.pathWord.ifBlank { "td_$idx" } },
                                contentType = { _, _ -> "topic_detail_item" },
                            ) { _, comic ->
                                val popularBadge = comic.popular.takeIf { it > 0 }?.let { formatPopularCount(it) }
                                CopyMangaCoverCard(
                                    title = comic.name,
                                    coverUrl = comic.cover,
                                    subtitle = comic.displayAuthor().ifBlank { null },
                                    badge = popularBadge,
                                    badgeIcon = if (popularBadge != null) Icons.Rounded.LocalFireDepartment else null,
                                    onClick = {
                                        scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                    },
                                    modifier = Modifier.animateItem(
                                        cmItemFadeSpec(reducedMotion),
                                        cmItemPlacementSpec(reducedMotion),
                                        cmItemFadeSpec(reducedMotion),
                                    ),
                                )
                            }
                            if (state.isLoading || state.paginationError != null) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "topic_detail_footer") {
                                    CmPaginationFooter(
                                        isLoading = state.isLoading,
                                        error = state.paginationError,
                                        onRetry = { screenModel.load(reset = false) },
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

@Composable
private fun TopicDetailHeaderCard(
    detail: TopicDetailResultsDto,
    totalCount: Int,
) {
    val cm = MaterialTheme.cm
    val cardShape = RoundedCornerShape(CmRadius.lg)
    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, cm.cardBorder, cardShape),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (detail.cover.isNotBlank()) {
                AsyncImage(
                    model = detail.cover,
                    contentDescription = detail.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 6.2f)
                        .clip(RoundedCornerShape(CmRadius.md)),
                )
            }
            Text(
                text = detail.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val badge = detail.series?.name?.ifBlank { null } ?: detail.period.ifBlank { "专题特辑" }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (totalCount > 0) {
                    Text(
                        text = "共收录 $totalCount 部作品",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (detail.datetimeCreated.isNotBlank()) {
                    Text(
                        text = detail.datetimeCreated.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val desc = detail.intro.ifBlank { detail.brief }
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

class CopyMangaTopicDetailScreenModel(
    private val pathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CopyMangaTopicDetailScreenModel.State>(State()) {

    private var loadJob: Job? = null

    init {
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val offset = if (reset) 0 else state.value.comics.size
        mutableState.update {
            it.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                error = if (reset) null else it.error,
                paginationError = null,
            )
        }
        loadJob = screenModelScope.launch {
            val (detailResult, contentsResult) = coroutineScope {
                val detailDeferred = if (reset && state.value.detail == null) {
                    async { runCatching { apiService.getTopicDetail(pathWord) } }
                } else {
                    null
                }
                val contentsDeferred = async {
                    runCatching { apiService.getTopicContents(pathWord = pathWord, limit = 30, offset = offset) }
                }
                val dRes = detailDeferred?.await() ?: Result.success(state.value.detail)
                val cRes = contentsDeferred.await()
                dRes to cRes
            }

            val detail = detailResult.getOrNull() ?: state.value.detail
            val contents = contentsResult.getOrNull()
            val fallbackList = if (reset && contents == null) {
                detail?.comics.orEmpty().ifEmpty { detail?.list.orEmpty() }
            } else {
                emptyList()
            }
            val pageList = contents?.list ?: fallbackList

            if (!reset && contentsResult.isFailure) {
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        paginationError = contentsResult.exceptionOrNull()?.message ?: "加载更多失败",
                    )
                }
                return@launch
            }

            if (detail == null && pageList.isEmpty()) {
                val err = detailResult.exceptionOrNull()?.message
                    ?: contentsResult.exceptionOrNull()?.message
                    ?: "加载专题失败"
                mutableState.update { it.copy(isLoading = false, isRefreshing = false, error = err) }
                return@launch
            }

            mutableState.update { prev ->
                val merged = (if (reset) pageList else prev.comics + pageList)
                    .distinctBy { it.pathWord.ifBlank { it.name } }
                val total = contents?.total ?: merged.size
                prev.copy(
                    isLoading = false,
                    isRefreshing = false,
                    detail = detail,
                    comics = merged,
                    total = total,
                    hasMore = contents != null && merged.size < total && pageList.isNotEmpty(),
                    paginationError = null,
                )
            }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val detail: TopicDetailResultsDto? = null,
        val comics: List<ComicSummaryDto> = emptyList(),
        val total: Int = 0,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

package app.copymanga.client.ui.portrait

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.network.dto.PortraitSummaryDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortraitHomeContent(
    screenModel: PortraitHomeScreenModel,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    externalStaggeredState: LazyStaggeredGridState? = null,
) {
    val navigator = LocalNavigator.currentOrThrow
    val feedback = LocalCmFeedback.current
    val windowLayout = LocalCmWindowLayout.current
    val state by screenModel.state.collectAsState()

    LaunchedEffect(state.error) {
        val err = state.error
        if (err != null && state.portraits.isNotEmpty()) feedback.show("刷新失败：$err")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        val pullRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            state = pullRefreshState,
            isRefreshing = state.isRefreshing,
            onRefresh = { screenModel.load(reset = true, refreshing = true) },
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topPadding + 12.dp),
                )
            },
            modifier = Modifier.weight(1f),
        ) {
            when {
                state.isLoading && state.portraits.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(top = topPadding + 12.dp)) {
                        CmCoverGridSkeleton(
                            horizontalPadding = windowLayout.horizontalPadding,
                            columns = if (windowLayout.isTablet) null else 2,
                            minCellWidth = if (windowLayout.isTablet) 175.dp else null,
                            topPadding = 0.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                state.error != null && state.portraits.isEmpty() -> CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load(reset = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
                state.portraits.isEmpty() -> CopyMangaEmptyView(
                    message = "暂无写真画集",
                    actionLabel = "刷新",
                    onAction = { screenModel.load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
                else -> {
                    val gridState = externalStaggeredState ?: rememberLazyStaggeredGridState()
                    StaggeredGridPaginationEffect(
                        gridState = gridState,
                        hasMore = state.hasMore,
                        isLoading = state.isLoading,
                        hasError = state.paginationError != null,
                        onLoadMore = { screenModel.load(reset = false) },
                    )
                    LazyVerticalStaggeredGrid(
                        state = gridState,
                        columns = if (windowLayout.isTablet) StaggeredGridCells.Adaptive(175.dp) else StaggeredGridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = windowLayout.horizontalPadding,
                            end = windowLayout.horizontalPadding,
                            top = 0.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                        verticalItemSpacing = 14.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "top_spacer", span = StaggeredGridItemSpan.FullLine) {
                            Spacer(modifier = Modifier.height((topPadding - 2.dp).coerceAtLeast(0.dp)))
                        }
                        itemsIndexed(
                            state.portraits,
                            key = { _, post -> post.resolvedPathWord() },
                            contentType = { _, _ -> "portrait_cover_card" },
                        ) { _, post ->
                            CopyMangaCoverCard(
                                title = post.name,
                                coverUrl = post.cover,
                                subtitle = post.mannequins.firstOrNull()?.name,
                                badge = if (post.count > 0) "${post.count}P" else null,
                                aspectRatio = 0.72f,
                                onClick = {
                                    val pw = post.resolvedPathWord()
                                    navigator.pushOnce(PortraitDetailScreen(pw, post.name, post.cover))
                                },
                            )
                        }

                        item(key = "pagination_footer", span = StaggeredGridItemSpan.FullLine) {
                            if (state.isLoading || state.paginationError != null) {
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

@Composable
private fun StaggeredGridPaginationEffect(
    gridState: LazyStaggeredGridState,
    hasMore: Boolean,
    isLoading: Boolean,
    hasError: Boolean = false,
    buffer: Int = 6,
    onLoadMore: () -> Unit,
) {
    val currentHasMore by rememberUpdatedState(hasMore)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentHasError by rememberUpdatedState(hasError)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)

    LaunchedEffect(gridState) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
            val shouldLoad = total > 0 &&
                lastVisible >= (total - 1 - buffer).coerceAtLeast(0) &&
                currentHasMore &&
                !currentIsLoading &&
                !currentHasError
            shouldLoad to total
        }
            .distinctUntilChanged()
            .filter { it.first }
            .collect {
                currentOnLoadMore()
            }
    }
}

class PortraitHomeScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<PortraitHomeScreenModel.State>(State()) {

    private var loadJob: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        screenModelScope.launch {
            runCatching { apiService.getPortraitTags(limit = 40) }
                .onSuccess { res -> mutableState.update { it.copy(tags = res.list) } }
        }
        load(reset = true)
    }

    fun setTag(tag: String?) {
        if (state.value.selectedTag == tag) return
        mutableState.update { it.copy(selectedTag = tag) }
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (reset) {
            loadJob?.cancel()
        } else if (loadJob?.isActive == true) {
            return
        }
        val offset = if (reset) 0 else state.value.nextOffset
        val tag = state.value.selectedTag
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing,
                    isRefreshing = refreshing,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    portraits = if (reset && !refreshing) emptyList() else it.portraits,
                    nextOffset = if (reset && !refreshing) 0 else it.nextOffset,
                )
            }
            try {
                val (list, more, newOffset) = if (tag == null && reset) {
                    val idx = apiService.getPortraitIndex()
                    val combined = (
                        idx.newPosts.mapNotNull { it.post } +
                            idx.rankWeekPosts.list.mapNotNull { it.post } +
                            idx.rankMonthPosts.list.mapNotNull { it.post }
                        ).distinctBy { it.resolvedPathWord() }
                    if (combined.isNotEmpty()) {
                        Triple(combined, true, 0)
                    } else {
                        val newest = apiService.getNewestPortraits(limit = 30, offset = 0)
                        Triple(
                            newest.list.distinctBy { it.resolvedPathWord() },
                            newest.list.size < newest.total && newest.list.isNotEmpty(),
                            newest.list.size,
                        )
                    }
                } else {
                    val res = apiService.getPortraits(limit = 30, offset = offset, tag = tag)
                    val nextOff = offset + res.list.size
                    Triple(
                        res.list,
                        nextOff < res.total && res.list.isNotEmpty(),
                        nextOff,
                    )
                }
                mutableState.update { prev ->
                    val merged = (if (reset) list else prev.portraits + list)
                        .distinctBy { it.resolvedPathWord() }
                    prev.copy(
                        isLoading = false,
                        isRefreshing = false,
                        portraits = merged,
                        nextOffset = newOffset,
                        hasMore = more,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if ((reset && !refreshing) || prev.portraits.isEmpty()) {
                        prev.copy(isLoading = false, isRefreshing = false, error = err.message ?: "加载失败")
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (refreshing) (err.message ?: "刷新失败") else prev.error,
                            paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                        )
                    }
                }
            }
        }
    }

    data class State(
        val selectedTag: String? = null,
        val tags: List<NamedPathDto> = emptyList(),
        val portraits: List<PortraitSummaryDto> = emptyList(),
        val nextOffset: Int = 0,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

@Composable
internal fun PortraitFilterRow(
    screenModel: PortraitHomeScreenModel,
    modifier: Modifier = Modifier,
) {
    val navigator = LocalNavigator.currentOrThrow
    val state by screenModel.state.collectAsState()
    val windowLayout = LocalCmWindowLayout.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = windowLayout.horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "mannequin_rank_action") {
            CmChip(
                label = "模特打赏榜",
                selected = false,
                leadingIcon = Icons.Rounded.EmojiEvents,
                onClick = { navigator.pushOnce(RewardRankingScreen()) },
            )
        }
        item(key = "all_tags") {
            CmChip(
                label = "全部写真",
                selected = state.selectedTag == null,
                onClick = { screenModel.setTag(null) },
            )
        }
        items(state.tags, key = { it.pathWord }) { tag ->
            CmChip(
                label = tag.name,
                selected = state.selectedTag == tag.pathWord,
                onClick = { screenModel.setTag(tag.pathWord) },
            )
        }
    }
}

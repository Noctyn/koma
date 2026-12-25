package app.copymanga.client.ui.portrait

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.MaterialTheme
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
import app.copymanga.client.util.isTabletUi
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.network.dto.PortraitSummaryDto
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import app.copymanga.client.ui.components.CopyMangaCoverCard
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmSpace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

@Composable
fun PortraitHomeContent(
    screenModel: PortraitHomeScreenModel,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
) {
    val navigator = LocalNavigator.currentOrThrow
    val state by screenModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                CmChip(
                    label = "模特打赏榜",
                    selected = true,
                    leadingIcon = Icons.Rounded.EmojiEvents,
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = { navigator.push(RewardRankingScreen()) },
                )
            }
            item {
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

        when {
            state.isLoading && state.portraits.isEmpty() -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CmLoading()
                }
            }
            state.error != null && state.portraits.isEmpty() -> {
                CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load(reset = true) },
                    modifier = Modifier.padding(bottom = bottomPadding),
                )
            }
            state.portraits.isEmpty() -> {
                CopyMangaEmptyView(
                    "暂无写真画集",
                    modifier = Modifier.padding(bottom = bottomPadding),
                )
            }
            else -> {
                val isTablet = isTabletUi()
                val gridState = rememberLazyStaggeredGridState()
                StaggeredGridPaginationEffect(
                    gridState = gridState,
                    hasMore = state.hasMore,
                    isLoading = state.isLoading,
                    hasError = state.paginationError != null,
                    onLoadMore = { screenModel.load(reset = false) },
                )
                LazyVerticalStaggeredGrid(
                    state = gridState,
                    columns = if (isTablet) StaggeredGridCells.Adaptive(175.dp) else StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = CmSpace.md,
                        end = CmSpace.md,
                        top = 6.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalItemSpacing = 14.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(state.portraits, key = { _, post -> post.resolvedPathWord() }) { idx, post ->
                        CopyMangaCoverCard(
                            title = post.name,
                            coverUrl = post.cover,
                            subtitle = post.mannequins.firstOrNull()?.name,
                            badge = if (post.count > 0) "${post.count}P" else "人气 ${post.popular}",
                            aspectRatio = if (idx % 3 == 0) 0.68f else 0.80f,
                            onClick = {
                                navigator.push(PortraitDetailScreen(post.resolvedPathWord(), post.name, post.cover))
                            },
                        )
                    }

                    item(key = "pagination_footer", span = StaggeredGridItemSpan.FullLine) {
                        CmPaginationFooter(
                            isLoading = state.isLoading && state.portraits.isNotEmpty(),
                            error = state.paginationError,
                            onRetry = { screenModel.load(reset = false) },
                        )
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

    fun load(reset: Boolean) {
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
                    isLoading = true,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    portraits = if (reset) emptyList() else it.portraits,
                    nextOffset = if (reset) 0 else it.nextOffset,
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
                        // Allow subsequent pagination to continue loading via getPortraits() from offset 0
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
                        portraits = merged,
                        nextOffset = newOffset,
                        hasMore = more,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if (reset || prev.portraits.isEmpty()) {
                        prev.copy(isLoading = false, error = err.message ?: "加载失败")
                    } else {
                        prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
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
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

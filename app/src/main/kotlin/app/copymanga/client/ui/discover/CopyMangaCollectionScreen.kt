package app.copymanga.client.ui.discover

import app.copymanga.client.util.adaptiveCardMinWidth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLazyGridPaginationEffect
import app.copymanga.client.ui.components.CmLazyListPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import kotlinx.coroutines.Job
import app.copymanga.client.ui.components.CopyMangaCoverCard
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.CopyMangaListItemCard
import app.copymanga.client.ui.components.CopyMangaViewModeToggleButton
import app.copymanga.client.ui.components.formatPopularCount
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

enum class CopyMangaCollectionType(
    val title: String,
    val subtitle: String,
) {
    RECOMMEND("编辑推荐", "全站口碑与编辑部精选漫画"),
    NEWEST("全新上架", "实时同步全站最新上架与连载更新"),
}

/**
 * Dedicated collection screen matching copymanga-vue's RecommendView / NewestView,
 * powered by CopyManga App v3 `/api/v3/recs` and `/api/v3/update/newest`.
 */
class CopyMangaCollectionScreen(
    private val collectionType: CopyMangaCollectionType,
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel(tag = collectionType.name) {
            CopyMangaCollectionScreenModel(collectionType)
        }
        val state by screenModel.state.collectAsState()
        var isListMode by rememberSaveable(collectionType.name) { mutableStateOf(false) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.total > 0) "${collectionType.title} (${state.total})" else collectionType.title,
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
                    state.isLoading && state.comics.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CmLoading()
                        }
                    }
                    state.error != null && state.comics.isEmpty() -> {
                        CopyMangaErrorView(
                            message = state.error.orEmpty(),
                            onRetry = { screenModel.load(reset = true) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    state.comics.isEmpty() -> {
                        CopyMangaEmptyView("暂无作品数据", modifier = Modifier.fillMaxSize())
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
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "c_$idx" } }) { _, comic ->
                                CopyMangaListItemCard(
                                    title = comic.name,
                                    coverUrl = comic.cover,
                                    subtitle = comic.displayAuthor().ifBlank { null },
                                    badge = comic.lastChapterName?.takeIf(String::isNotBlank)
                                        ?: comic.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                    meta = comic.datetimeUpdated?.take(10),
                                    onClick = {
                                        scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                    },
                                )
                            }
                            if (state.isLoading || state.paginationError != null) {
                                item(key = "collection_footer") {
                                    CmPaginationFooter(
                                        isLoading = state.isLoading,
                                        error = state.paginationError,
                                        onRetry = { screenModel.load(reset = false) },
                                    )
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
                            columns = GridCells.Adaptive(minSize = adaptiveCardMinWidth()),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "c_$idx" } }) { _, comic ->
                                CopyMangaCoverCard(
                                    title = comic.name,
                                    coverUrl = comic.cover,
                                    subtitle = comic.displayAuthor().ifBlank { null },
                                    badge = comic.lastChapterName?.takeIf(String::isNotBlank)
                                        ?: comic.popular.takeIf { it > 0 }?.let { formatPopularCount(it) },
                                    onClick = {
                                        scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                    },
                                )
                            }
                            if (state.isLoading || state.paginationError != null) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "collection_footer") {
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

class CopyMangaCollectionScreenModel(
    private val collectionType: CopyMangaCollectionType,
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CopyMangaCollectionScreenModel.State>(State()) {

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
                comics = if (reset && !refreshing) emptyList() else it.comics,
            )
        }
        loadJob = screenModelScope.launch {
            runCatching {
                when (collectionType) {
                    CopyMangaCollectionType.RECOMMEND ->
                        apiService.getRecommendations(pos = 3200102, limit = 30, offset = offset)
                    CopyMangaCollectionType.NEWEST ->
                        apiService.getNewestUpdates(limit = 30, offset = offset)
                }
            }.onSuccess { res ->
                val resolved = res.list.mapNotNull { it.resolveComic() }
                mutableState.update { prev ->
                    val merged = (if (reset) resolved else prev.comics + resolved)
                        .distinctBy { it.pathWord.ifBlank { it.name } }
                    prev.copy(
                        isLoading = false,
                        isRefreshing = false,
                        total = res.total,
                        comics = merged,
                        hasMore = merged.size < res.total && resolved.isNotEmpty(),
                        paginationError = null,
                    )
                }
            }.onFailure { err ->
                mutableState.update { prev ->
                    if (reset || prev.comics.isEmpty()) {
                        prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            paginationError = err.message ?: "加载更多失败",
                        )
                    }
                }
            }
        }
    }

    data class State(
        val comics: List<ComicSummaryDto> = emptyList(),
        val total: Int = 0,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

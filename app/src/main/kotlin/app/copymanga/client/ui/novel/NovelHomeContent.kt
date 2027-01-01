package app.copymanga.client.ui.novel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Alignment
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.BookSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NovelHomeContent(
    screenModel: NovelHomeScreenModel,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    externalGridState: LazyGridState? = null,
) {
    val navigator = LocalNavigator.currentOrThrow
    val feedback = LocalCmFeedback.current
    val reducedMotion = LocalCmReducedMotion.current
    val windowLayout = LocalCmWindowLayout.current
    val state by screenModel.state.collectAsState()

    val orderings = listOf("-datetime_updated" to "最新更新", "-popular" to "最高人气")

    LaunchedEffect(state.error) {
        val err = state.error
        if (err != null && state.books.isNotEmpty()) feedback.show("刷新失败：$err")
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
                state.isLoading && state.books.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(top = topPadding + 12.dp)) {
                        CmCoverGridSkeleton(
                            horizontalPadding = windowLayout.horizontalPadding,
                            topPadding = 0.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                state.error != null && state.books.isEmpty() -> CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load(reset = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
                state.books.isEmpty() -> CopyMangaEmptyView(
                    message = "暂无轻小说",
                    actionLabel = "刷新",
                    onAction = { screenModel.load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
                else -> {
                    val gridState = externalGridState ?: rememberLazyGridState()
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
                        contentPadding = PaddingValues(
                            start = windowLayout.horizontalPadding,
                            end = windowLayout.horizontalPadding,
                            top = 0.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "top_spacer", span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height((topPadding - 2.dp).coerceAtLeast(0.dp)))
                        }
                        itemsIndexed(
                            state.books,
                            key = { _, book -> book.pathWord },
                            contentType = { _, _ -> "novel_cover" },
                        ) { _, book ->
                            CopyMangaCoverCard(
                                title = book.name,
                                coverUrl = book.cover,
                                subtitle = book.author.firstOrNull()?.name,
                                badge = book.popular.takeIf { it > 0 }?.let {
                                    app.copymanga.core.design.formatPopularCount(it)
                                },
                                badgeIcon = book.popular.takeIf { it > 0 }?.let {
                                    Icons.Rounded.LocalFireDepartment
                                },
                                onClick = {
                                    navigator.pushOnce(NovelDetailScreen(book.pathWord, book.name, book.cover))
                                },
                            )
                        }

                        if (state.isLoading || state.paginationError != null) {
                            item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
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

class NovelHomeScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<NovelHomeScreenModel.State>(State()) {

    private var loadJob: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        screenModelScope.launch {
            runCatching { apiService.getBookThemes(limit = 60) }
                .onSuccess { res -> mutableState.update { it.copy(themes = res.list) } }
        }
        load(reset = true)
    }

    fun setOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        mutableState.update { it.copy(ordering = ordering) }
        load(reset = true)
    }

    fun setTheme(theme: String?) {
        if (state.value.selectedTheme == theme) return
        mutableState.update { it.copy(selectedTheme = theme) }
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (reset) {
            loadJob?.cancel()
        } else if (loadJob?.isActive == true) {
            return
        }
        val offset = if (reset) 0 else state.value.nextOffset
        val ordering = state.value.ordering
        val theme = state.value.selectedTheme
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing,
                    isRefreshing = refreshing,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    books = if (reset && !refreshing) emptyList() else it.books,
                    nextOffset = if (reset && !refreshing) 0 else it.nextOffset,
                )
            }
            try {
                val res = apiService.getBooks(
                    limit = 30,
                    offset = offset,
                    ordering = ordering,
                    theme = theme,
                )
                mutableState.update { prev ->
                    val merged = (if (reset) res.list else prev.books + res.list)
                        .distinctBy { it.pathWord }
                    val newOffset = offset + res.list.size
                    prev.copy(
                        isLoading = false,
                        isRefreshing = false,
                        books = merged,
                        nextOffset = newOffset,
                        hasMore = newOffset < res.total && res.list.isNotEmpty(),
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if ((reset && !refreshing) || prev.books.isEmpty()) {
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
        val ordering: String = "-datetime_updated",
        val selectedTheme: String? = null,
        val themes: List<NamedPathDto> = emptyList(),
        val books: List<BookSummaryDto> = emptyList(),
        val nextOffset: Int = 0,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

@Composable
internal fun NovelFilterRow(
    screenModel: NovelHomeScreenModel,
    modifier: Modifier = Modifier,
) {
    val state by screenModel.state.collectAsState()
    val windowLayout = LocalCmWindowLayout.current
    val orderings = listOf("-datetime_updated" to "最新更新", "-popular" to "最高人气")
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = windowLayout.horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(orderings, key = { it.first }) { (key, label) ->
            CmChip(
                label = label,
                selected = state.ordering == key,
                onClick = { screenModel.setOrdering(key) },
            )
        }
        if (state.themes.isNotEmpty()) {
            item(key = "all_themes") {
                CmChip(
                    label = "全部题材",
                    selected = state.selectedTheme == null,
                    onClick = { screenModel.setTheme(null) },
                )
            }
            items(items = state.themes, key = { it.pathWord }, contentType = { "novel_theme_chip" }) { theme ->
                CmChip(
                    label = theme.name,
                    selected = state.selectedTheme == theme.pathWord,
                    onClick = { screenModel.setTheme(theme.pathWord) },
                )
            }
        }
    }
}

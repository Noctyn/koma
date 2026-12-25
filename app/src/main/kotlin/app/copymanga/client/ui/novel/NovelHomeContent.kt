package app.copymanga.client.ui.novel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import app.copymanga.core.network.dto.BookSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLazyGridPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import app.copymanga.client.ui.components.CopyMangaCoverCard
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmSpace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

@Composable
fun NovelHomeContent(
    screenModel: NovelHomeScreenModel,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
) {
    val navigator = LocalNavigator.currentOrThrow
    val state by screenModel.state.collectAsState()

    val orderings = listOf("-datetime_updated" to "最新更新", "-popular" to "最高人气")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(orderings) { (key, label) ->
                CmChip(
                    label = label,
                    selected = state.ordering == key,
                    onClick = { screenModel.setOrdering(key) },
                )
            }
            if (state.themes.isNotEmpty()) {
                item {
                    CmChip(
                        label = "全部题材",
                        selected = state.selectedTheme == null,
                        onClick = { screenModel.setTheme(null) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                items(state.themes, key = { it.pathWord }) { theme ->
                    CmChip(
                        label = theme.name,
                        selected = state.selectedTheme == theme.pathWord,
                        onClick = { screenModel.setTheme(theme.pathWord) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        when {
            state.isLoading && state.books.isEmpty() -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CmLoading()
                }
            }
            state.error != null && state.books.isEmpty() -> {
                CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load(reset = true) },
                    modifier = Modifier.padding(bottom = bottomPadding),
                )
            }
            state.books.isEmpty() -> {
                CopyMangaEmptyView(
                    "暂无轻小说",
                    modifier = Modifier.padding(bottom = bottomPadding),
                )
            }
            else -> {
                val isTablet = isTabletUi()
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
                    columns = if (isTablet) GridCells.Adaptive(148.dp) else GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = CmSpace.md,
                        end = CmSpace.md,
                        top = 6.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(state.books, key = { _, book -> book.pathWord }) { _, book ->
                        CopyMangaCoverCard(
                            title = book.name,
                            coverUrl = book.cover,
                            subtitle = book.author.firstOrNull()?.name,
                            badge = book.popular.takeIf { it > 0 }?.let { formatPopularCount(it) },
                            onClick = {
                                navigator.push(NovelDetailScreen(book.pathWord, book.name, book.cover))
                            },
                        )
                    }

                    item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                        CmPaginationFooter(
                            isLoading = state.isLoading && state.books.isNotEmpty(),
                            error = state.paginationError,
                            onRetry = { screenModel.load(reset = false) },
                        )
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

    fun load(reset: Boolean) {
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
                    isLoading = true,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    books = if (reset) emptyList() else it.books,
                    nextOffset = if (reset) 0 else it.nextOffset,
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
                        books = merged,
                        nextOffset = newOffset,
                        hasMore = newOffset < res.total && res.list.isNotEmpty(),
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if (reset || prev.books.isEmpty()) {
                        prev.copy(isLoading = false, error = err.message ?: "加载失败")
                    } else {
                        prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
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
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

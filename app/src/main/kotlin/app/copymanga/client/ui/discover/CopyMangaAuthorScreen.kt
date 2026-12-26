package app.copymanga.client.ui.discover

import app.copymanga.client.util.adaptiveCardMinWidth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.cm
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

/**
 * Dedicated author works screen matching copymanga-vue's AuthorView,
 * backed by CopyManga App v3 `/api/v3/comics?author=...` with `/api/v3/search/comic?q_type=author` fallback.
 */
class CopyMangaAuthorScreen(
    private val authorName: String,
    private val authorPathWord: String = "",
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel(tag = "author-$authorPathWord-$authorName") {
            CopyMangaAuthorScreenModel(authorName = authorName, authorPathWord = authorPathWord)
        }
        val state by screenModel.state.collectAsState()
        var isListMode by rememberSaveable("author-$authorName") { mutableStateOf(false) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = state.displayName,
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
            when {
                state.isLoading && state.comics.isEmpty() -> {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                }
                state.error != null && state.comics.isEmpty() -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load(reset = true) },
                        modifier = Modifier.fillMaxSize().padding(padding),
                    )
                }
                state.comics.isEmpty() -> {
                    CopyMangaEmptyView("暂无收录该作者的作品", modifier = Modifier.fillMaxSize().padding(padding))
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
                        modifier = Modifier.fillMaxSize().padding(padding),
                    ) {
                        item(key = "author_header") {
                            AuthorHeaderBanner(
                                authorName = state.displayName,
                                total = state.total.takeIf { it > 0 } ?: state.comics.size,
                            )
                        }
                        itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "a_$idx" } }) { _, comic ->
                            CopyMangaListItemCard(
                                title = comic.name,
                                coverUrl = comic.cover,
                                subtitle = comic.displayAuthor().ifBlank { state.displayName },
                                badge = comic.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                meta = comic.datetimeUpdated?.take(10),
                                onClick = {
                                    scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                },
                            )
                        }
                        if (state.isLoading || state.paginationError != null) {
                            item(key = "author_footer") {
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
                        modifier = Modifier.fillMaxSize().padding(padding),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "author_header") {
                            AuthorHeaderBanner(
                                authorName = state.displayName,
                                total = state.total.takeIf { it > 0 } ?: state.comics.size,
                            )
                        }
                        itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "a_$idx" } }) { _, comic ->
                            CopyMangaCoverCard(
                                title = comic.name,
                                coverUrl = comic.cover,
                                subtitle = comic.displayAuthor().ifBlank { state.displayName },
                                badge = comic.popular.takeIf { it > 0 }?.let { formatPopularCount(it) },
                                onClick = {
                                    scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                },
                            )
                        }
                        if (state.isLoading || state.paginationError != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "author_footer") {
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
private fun AuthorHeaderBanner(
    authorName: String,
    total: Int,
) {
    val cm = MaterialTheme.cm
    val shape = RoundedCornerShape(CmRadius.lg)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f),
                    ),
                ),
            )
            .border(0.5.dp, cm.glassStroke, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = authorName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "收录的全部漫画作品",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = "共 $total 部",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

class CopyMangaAuthorScreenModel(
    private val authorName: String,
    private val authorPathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CopyMangaAuthorScreenModel.State>(
    State(displayName = authorName.ifBlank { authorPathWord }),
) {
    private var loadJob: Job? = null

    init {
        load(reset = true)
    }

    fun load(reset: Boolean) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val offset = if (reset) 0 else state.value.comics.size
        val alreadyUsingFallback = !reset && state.value.useSearchFallback
        mutableState.update {
            it.copy(
                isLoading = true,
                error = if (reset) null else it.error,
                paginationError = null,
                comics = if (reset) emptyList() else it.comics,
                useSearchFallback = if (reset) false else it.useSearchFallback,
            )
        }
        loadJob = screenModelScope.launch {
            runCatching {
                if (alreadyUsingFallback || authorPathWord.isBlank()) {
                    apiService.searchComics(
                        keyword = authorName.ifBlank { authorPathWord },
                        qType = "author",
                        limit = 30,
                        offset = offset,
                    ) to true
                } else {
                    val primary = apiService.getComics(
                        limit = 30,
                        offset = offset,
                        ordering = "-datetime_updated",
                        author = authorPathWord,
                    )
                    if (primary.list.isNotEmpty() || !reset) {
                        primary to false
                    } else {
                        apiService.searchComics(
                            keyword = authorName.ifBlank { authorPathWord },
                            qType = "author",
                            limit = 30,
                            offset = offset,
                        ) to true
                    }
                }
            }.onSuccess { (res, usedFallback) ->
                val resolvedName = res.list.firstOrNull()?.author?.firstOrNull {
                    it.pathWord.equals(authorPathWord, ignoreCase = true) ||
                        it.name.equals(authorName, ignoreCase = true)
                }?.name
                mutableState.update { prev ->
                    val merged = (if (reset) res.list else prev.comics + res.list)
                        .distinctBy { it.pathWord.ifBlank { it.name } }
                    prev.copy(
                        displayName = resolvedName?.takeIf(String::isNotBlank) ?: prev.displayName,
                        isLoading = false,
                        total = res.total,
                        comics = merged,
                        hasMore = merged.size < res.total && res.list.isNotEmpty(),
                        useSearchFallback = usedFallback,
                        paginationError = null,
                    )
                }
            }.onFailure { err ->
                mutableState.update { prev ->
                    if (reset || prev.comics.isEmpty()) {
                        prev.copy(isLoading = false, error = err.message)
                    } else {
                        prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
                    }
                }
            }
        }
    }

    data class State(
        val displayName: String = "",
        val comics: List<ComicSummaryDto> = emptyList(),
        val total: Int = 0,
        val isLoading: Boolean = true,
        val hasMore: Boolean = true,
        val useSearchFallback: Boolean = false,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

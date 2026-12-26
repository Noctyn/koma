package app.copymanga.client.ui.discover

import app.copymanga.client.util.adaptiveCardMinWidth

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.asState
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BookSummaryDto
import app.copymanga.core.network.dto.CartoonSummaryDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.PortraitSummaryDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLazyGridPaginationEffect
import app.copymanga.client.ui.components.CmLazyListPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import kotlinx.coroutines.Job
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.CopyMangaCoverCard
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.CopyMangaListItemCard
import app.copymanga.client.ui.components.CopyMangaViewModeToggleButton
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

enum class CopyMangaSearchCategory(val label: String) {
    COMIC("漫画"),
    NOVEL("轻小说"),
    CARTOON("动画"),
    PORTRAIT("写真"),
}

class CopyMangaSearchScreen(
    private val initialQuery: String = "",
    private val initialCategory: CopyMangaSearchCategory = CopyMangaSearchCategory.COMIC,
) : Screen() {

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val copyMangaPrefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by remember { copyMangaPrefs.hideMediaHub().asState(scope) }
        val resolvedInitialCategory = if (hideMediaHub) CopyMangaSearchCategory.COMIC else initialCategory
        val screenModel = rememberScreenModel(tag = "search-$initialQuery-${resolvedInitialCategory.name}") {
            CopyMangaSearchScreenModel(initialQuery, resolvedInitialCategory)
        }
        val state by screenModel.state.collectAsState()
        LaunchedEffect(hideMediaHub) {
            if (hideMediaHub && state.category != CopyMangaSearchCategory.COMIC) {
                screenModel.selectCategory(CopyMangaSearchCategory.COMIC)
            }
        }
        var isListMode by rememberSaveable("search-list-mode") { mutableStateOf(false) }

        val qTypes = listOf("" to "全部", "name" to "按名称", "author" to "按作者", "local" to "按汉化组")
        val cm = MaterialTheme.cm

        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .border(0.5.dp, cm.cardBorder, CircleShape),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (state.query.isEmpty()) {
                                        Text(
                                            text = if (hideMediaHub) {
                                                "搜索漫画、作者、汉化组…"
                                            } else {
                                                "搜索漫画、轻小说、动画、写真…"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    BasicTextField(
                                        value = state.query,
                                        onValueChange = screenModel::onQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { screenModel.search(reset = true) }),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (state.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { screenModel.onQueryChange("") },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Clear,
                                            contentDescription = "清除",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (state.hasSearched) {
                            CopyMangaViewModeToggleButton(
                                isListMode = isListMode,
                                onToggle = { isListMode = !isListMode },
                            )
                        } else {
                            IconButton(onClick = { screenModel.search(reset = true) }) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "搜索",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    if (!hideMediaHub) {
                        CmSegmentedTabs(
                            tabs = CopyMangaSearchCategory.entries.map { it.label },
                            selectedIndex = state.category.ordinal,
                            onSelect = { screenModel.selectCategory(CopyMangaSearchCategory.entries[it]) },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.cm.cardBorder)
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (state.category == CopyMangaSearchCategory.COMIC) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = CmSpace.md, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        qTypes.forEach { (key, label) ->
                            CmChip(
                                label = label,
                                selected = state.qType == key,
                                onClick = { screenModel.selectQType(key) },
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                if (state.hasSearched && !state.isLoading && state.error == null && state.total > 0) {
                    Text(
                        text = "「${state.lastSearchedQuery}」共找到 ${state.total} 条${state.category.label}结果",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = CmSpace.md, vertical = 4.dp),
                    )
                }

                if (!state.hasSearched) {
                    Column(
                        modifier = Modifier.padding(CmSpace.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.history.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "最近搜索",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                IconButton(onClick = screenModel::clearHistory) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "清空历史")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.history.forEach { term ->
                                    CmChip(
                                        label = term,
                                        selected = false,
                                        leadingIcon = Icons.Rounded.History,
                                        onClick = {
                                            screenModel.onQueryChange(term)
                                            screenModel.search(reset = true)
                                        },
                                    )
                                }
                            }
                        } else {
                            CopyMangaEmptyView(
                                "输入关键词即可搜索拷贝全站内容",
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                } else if (state.isLoading && state.currentResultSize() == 0) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                } else if (state.error != null && state.currentResultSize() == 0) {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.search(reset = true) },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    when (state.category) {
                        CopyMangaSearchCategory.COMIC -> {
                            if (state.comics.isEmpty()) {
                                CopyMangaEmptyView("未找到相关漫画", modifier = Modifier.fillMaxSize())
                            } else if (isListMode) {
                                val listState = rememberLazyListState()
                                CmLazyListPaginationEffect(
                                    listState = listState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "sc_$idx" } }) { _, comic ->
                                        CopyMangaListItemCard(
                                            title = comic.name,
                                            coverUrl = comic.cover,
                                            subtitle = comic.displayAuthor().ifBlank { null },
                                            badge = comic.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                            onClick = {
                                                scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(key = "search_comic_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                val gridState = rememberLazyGridState()
                                CmLazyGridPaginationEffect(
                                    gridState = gridState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "sc_$idx" } }) { _, comic ->
                                        CopyMangaCoverCard(
                                            title = comic.name,
                                            coverUrl = comic.cover,
                                            subtitle = comic.displayAuthor().ifBlank { null },
                                            badge = comic.popular.takeIf { it > 0 }?.let { formatPopularCount(it) },
                                            onClick = {
                                                scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "search_comic_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        CopyMangaSearchCategory.NOVEL -> {
                            if (state.books.isEmpty()) {
                                CopyMangaEmptyView("未找到相关轻小说")
                            } else if (isListMode) {
                                val listState = rememberLazyListState()
                                CmLazyListPaginationEffect(
                                    listState = listState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    itemsIndexed(state.books, key = { idx, book -> book.pathWord.ifBlank { "sb_$idx" } }) { _, book ->
                                        CopyMangaListItemCard(
                                            title = book.name,
                                            coverUrl = book.cover,
                                            subtitle = book.author.joinToString(" / ") { it.name }.ifBlank { null },
                                            onClick = {
                                                navigator.push(NovelDetailScreen(book.pathWord, book.name, book.cover))
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(key = "search_book_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                val gridState = rememberLazyGridState()
                                CmLazyGridPaginationEffect(
                                    gridState = gridState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    itemsIndexed(state.books, key = { idx, book -> book.pathWord.ifBlank { "sb_$idx" } }) { _, book ->
                                        CopyMangaCoverCard(
                                            title = book.name,
                                            coverUrl = book.cover,
                                            subtitle = book.author.firstOrNull()?.name,
                                            onClick = {
                                                navigator.push(NovelDetailScreen(book.pathWord, book.name, book.cover))
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "search_book_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        CopyMangaSearchCategory.CARTOON -> {
                            if (state.cartoons.isEmpty()) {
                                CopyMangaEmptyView("未找到相关动画")
                            } else if (isListMode) {
                                val listState = rememberLazyListState()
                                CmLazyListPaginationEffect(
                                    listState = listState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    itemsIndexed(state.cartoons, key = { idx, cartoon -> cartoon.pathWord.ifBlank { "sca_$idx" } }) { _, cartoon ->
                                        CopyMangaListItemCard(
                                            title = cartoon.name,
                                            coverUrl = cartoon.cover,
                                            badge = cartoon.years.takeIf(String::isNotBlank),
                                            onClick = {
                                                navigator.push(
                                                    CartoonDetailScreen(cartoon.pathWord, cartoon.name, cartoon.cover),
                                                )
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(key = "search_cartoon_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                val gridState = rememberLazyGridState()
                                CmLazyGridPaginationEffect(
                                    gridState = gridState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    itemsIndexed(state.cartoons, key = { idx, cartoon -> cartoon.pathWord.ifBlank { "sca_$idx" } }) { _, cartoon ->
                                        CopyMangaCoverCard(
                                            title = cartoon.name,
                                            coverUrl = cartoon.cover,
                                            badge = cartoon.years.takeIf(String::isNotBlank),
                                            onClick = {
                                                navigator.push(
                                                    CartoonDetailScreen(cartoon.pathWord, cartoon.name, cartoon.cover),
                                                )
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "search_cartoon_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        CopyMangaSearchCategory.PORTRAIT -> {
                            if (state.portraits.isEmpty()) {
                                CopyMangaEmptyView("未找到相关写真")
                            } else if (isListMode) {
                                val listState = rememberLazyListState()
                                CmLazyListPaginationEffect(
                                    listState = listState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    itemsIndexed(state.portraits, key = { idx, post -> post.resolvedPathWord().ifBlank { "sp_$idx" } }) { _, post ->
                                        CopyMangaListItemCard(
                                            title = post.name,
                                            coverUrl = post.cover,
                                            badge = if (post.count > 0) "${post.count}P" else null,
                                            onClick = {
                                                navigator.push(
                                                    PortraitDetailScreen(post.resolvedPathWord(), post.name, post.cover),
                                                )
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(key = "search_portrait_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
                                            )
                                        }
                                    }
                                }
                            } else {
                                val gridState = rememberLazyGridState()
                                CmLazyGridPaginationEffect(
                                    gridState = gridState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.search(reset = false) },
                                )
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                    contentPadding = PaddingValues(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    itemsIndexed(state.portraits, key = { idx, post -> post.resolvedPathWord().ifBlank { "sp_$idx" } }) { _, post ->
                                        CopyMangaCoverCard(
                                            title = post.name,
                                            coverUrl = post.cover,
                                            badge = if (post.count > 0) "${post.count}P" else null,
                                            onClick = {
                                                navigator.push(
                                                    PortraitDetailScreen(post.resolvedPathWord(), post.name, post.cover),
                                                )
                                            },
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(span = { GridItemSpan(maxLineSpan) }, key = "search_portrait_footer") {
                                            CmPaginationFooter(
                                                isLoading = state.isLoading,
                                                error = state.paginationError,
                                                onRetry = { screenModel.search(reset = false) },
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
}

class CopyMangaSearchScreenModel(
    initialQuery: String,
    initialCategory: CopyMangaSearchCategory,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
) : StateScreenModel<CopyMangaSearchScreenModel.State>(
    State(
        query = initialQuery,
        category = initialCategory,
        history = loadOrderedHistory(preferences),
    ),
) {
    private var searchJob: Job? = null

    init {
        if (initialQuery.isNotBlank()) {
            search(reset = true)
        }
    }

    fun onQueryChange(value: String) {
        mutableState.update { it.copy(query = value) }
    }

    fun selectCategory(cat: CopyMangaSearchCategory) {
        if (state.value.category == cat) return
        searchJob?.cancel()
        mutableState.update { it.copy(category = cat, error = null, paginationError = null) }
        if (state.value.query.isNotBlank()) {
            search(reset = true)
        }
    }

    fun selectQType(qType: String) {
        if (state.value.qType == qType) return
        searchJob?.cancel()
        mutableState.update { it.copy(qType = qType, error = null, paginationError = null) }
        if (state.value.query.isNotBlank()) {
            search(reset = true)
        }
    }

    fun clearHistory() {
        preferences.searchHistory().set(emptySet())
        preferences.searchHistoryOrdered().set("")
        mutableState.update { it.copy(history = emptyList()) }
    }

    fun search(reset: Boolean) {
        val keyword = state.value.query.trim()
        if (keyword.isBlank()) return
        if (!reset && searchJob?.isActive == true) return
        searchJob?.cancel()

        val targetCategory = state.value.category
        val targetQType = state.value.qType
        val offset = if (reset) 0 else state.value.currentResultSize()
        val updatedHistory = if (reset) {
            val next = (listOf(keyword) + state.value.history.filterNot { it == keyword }).take(15)
            saveOrderedHistory(preferences, next)
            next
        } else {
            state.value.history
        }
        mutableState.update { prev ->
            prev.copy(
                isLoading = true,
                hasSearched = true,
                lastSearchedQuery = keyword,
                error = if (reset) null else prev.error,
                paginationError = null,
                history = updatedHistory,
                comics = if (reset && targetCategory == CopyMangaSearchCategory.COMIC) emptyList() else prev.comics,
                books = if (reset && targetCategory == CopyMangaSearchCategory.NOVEL) emptyList() else prev.books,
                cartoons = if (reset && targetCategory == CopyMangaSearchCategory.CARTOON) emptyList() else prev.cartoons,
                portraits = if (reset && targetCategory == CopyMangaSearchCategory.PORTRAIT) emptyList() else prev.portraits,
            )
        }
        searchJob = screenModelScope.launch {
            when (targetCategory) {
                CopyMangaSearchCategory.COMIC -> runCatching {
                    apiService.searchComics(keyword = keyword, qType = targetQType, limit = 30, offset = offset)
                }.onSuccess { res ->
                    mutableState.update { prev ->
                        val merged = (if (reset) res.list else prev.comics + res.list)
                            .distinctBy { it.pathWord.ifBlank { it.name } }
                        prev.copy(
                            isLoading = false,
                            total = res.total,
                            comics = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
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

                CopyMangaSearchCategory.NOVEL -> runCatching {
                    apiService.searchBooks(keyword = keyword, limit = 30, offset = offset)
                }.onSuccess { res ->
                    mutableState.update { prev ->
                        val merged = (if (reset) res.list else prev.books + res.list)
                            .distinctBy { it.pathWord.ifBlank { it.name } }
                        prev.copy(
                            isLoading = false,
                            total = res.total,
                            books = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if (reset || prev.books.isEmpty()) {
                            prev.copy(isLoading = false, error = err.message)
                        } else {
                            prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
                        }
                    }
                }

                CopyMangaSearchCategory.CARTOON -> runCatching {
                    apiService.searchCartoons(keyword = keyword, limit = 30, offset = offset)
                }.onSuccess { res ->
                    mutableState.update { prev ->
                        val merged = (if (reset) res.list else prev.cartoons + res.list)
                            .distinctBy { it.pathWord.ifBlank { it.name } }
                        prev.copy(
                            isLoading = false,
                            total = res.total,
                            cartoons = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if (reset || prev.cartoons.isEmpty()) {
                            prev.copy(isLoading = false, error = err.message)
                        } else {
                            prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
                        }
                    }
                }

                CopyMangaSearchCategory.PORTRAIT -> runCatching {
                    apiService.searchPortraits(keyword = keyword, limit = 30, offset = offset)
                }.onSuccess { res ->
                    mutableState.update { prev ->
                        val merged = (if (reset) res.list else prev.portraits + res.list)
                            .distinctBy { it.resolvedPathWord().ifBlank { it.name } }
                        prev.copy(
                            isLoading = false,
                            total = res.total,
                            portraits = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if (reset || prev.portraits.isEmpty()) {
                            prev.copy(isLoading = false, error = err.message)
                        } else {
                            prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
                        }
                    }
                }
            }
        }
    }

    data class State(
        val query: String = "",
        val lastSearchedQuery: String = "",
        val category: CopyMangaSearchCategory = CopyMangaSearchCategory.COMIC,
        val qType: String = "",
        val hasSearched: Boolean = false,
        val isLoading: Boolean = false,
        val total: Int = 0,
        val hasMore: Boolean = false,
        val history: List<String> = emptyList(),
        val comics: List<ComicSummaryDto> = emptyList(),
        val books: List<BookSummaryDto> = emptyList(),
        val cartoons: List<CartoonSummaryDto> = emptyList(),
        val portraits: List<PortraitSummaryDto> = emptyList(),
        val error: String? = null,
        val paginationError: String? = null,
    ) {
        fun currentResultSize(): Int = when (category) {
            CopyMangaSearchCategory.COMIC -> comics.size
            CopyMangaSearchCategory.NOVEL -> books.size
            CopyMangaSearchCategory.CARTOON -> cartoons.size
            CopyMangaSearchCategory.PORTRAIT -> portraits.size
        }
    }

    companion object {
        private const val HISTORY_SEP = "\u001F"

        private fun loadOrderedHistory(preferences: CopyMangaPreferences): List<String> {
            val ordered = preferences.searchHistoryOrdered().get()
            if (ordered.isNotBlank()) {
                return ordered.split(HISTORY_SEP).map { it.trim() }.filter { it.isNotBlank() }.distinct()
            }
            return preferences.searchHistory().get().toList().reversed()
        }

        private fun saveOrderedHistory(preferences: CopyMangaPreferences, items: List<String>) {
            preferences.searchHistoryOrdered().set(items.joinToString(HISTORY_SEP))
            preferences.searchHistory().set(items.toSet())
        }
    }
}

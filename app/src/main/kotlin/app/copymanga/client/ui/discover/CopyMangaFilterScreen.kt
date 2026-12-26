package app.copymanga.client.ui.discover

import app.copymanga.client.util.adaptiveCardMinWidth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.components.CmChip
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

class CopyMangaFilterScreen(
    private val title: String = "漫画发现",
    private val initialTheme: String? = null,
    private val initialThemeName: String? = null,
    private val initialTop: String? = null,
    private val initialAuthor: String? = null,
    private val initialCompany: String? = null,
    private val initialParody: String? = null,
    private val initialOrdering: String = "-datetime_updated",
    private val initialFreeOnly: Boolean = false,
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel(
            tag = "$title-$initialTheme-$initialThemeName-$initialTop-$initialAuthor-$initialCompany-$initialParody-$initialFreeOnly",
        ) {
            CopyMangaFilterScreenModel(
                initialTheme = initialTheme,
                initialThemeName = initialThemeName,
                initialTop = initialTop,
                initialAuthor = initialAuthor,
                initialCompany = initialCompany,
                initialParody = initialParody,
                initialOrdering = initialOrdering,
                initialFreeOnly = initialFreeOnly,
            )
        }
        val state by screenModel.state.collectAsState()
        var isListMode by rememberSaveable("filter-$title") { mutableStateOf(false) }

        val orderings = listOf(
            "-datetime_updated" to "最新更新",
            "-popular" to "最高人气",
            "datetime_updated" to "更新正序",
        )
        val regions = state.topOptions.ifEmpty {
            listOf(
                NamedPathDto("日漫", "japan"),
                NamedPathDto("韩漫", "korea"),
                NamedPathDto("美漫", "west"),
                NamedPathDto("已完结", "finish"),
            )
        }
        val activeFilterCount = listOfNotNull(
            state.theme?.takeIf(String::isNotBlank),
            state.top?.takeIf(String::isNotBlank),
            if (state.freeOnly) "free" else null,
        ).size

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.total > 0) "$title (${state.total})" else title,
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        if (activeFilterCount > 0) {
                            IconButton(onClick = { screenModel.resetFilters() }) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "重置筛选")
                            }
                        }
                        if (initialAuthor == null && initialCompany == null && initialParody == null) {
                            IconButton(onClick = { navigator.push(CopyMangaThemeIndexScreen()) }) {
                                Icon(Icons.Rounded.Tag, contentDescription = "全部题材索引")
                            }
                        }
                        CopyMangaViewModeToggleButton(
                            isListMode = isListMode,
                            onToggle = { isListMode = !isListMode },
                        )
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                // Row 1: Ordering & Free toggle
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(orderings) { (key, label) ->
                        CmChip(
                            label = label,
                            selected = state.ordering == key,
                            onClick = { screenModel.setOrdering(key) },
                        )
                    }
                    item(key = "free_only") {
                        CmChip(
                            label = "仅看免费",
                            selected = state.freeOnly,
                            onClick = { screenModel.toggleFreeOnly() },
                            selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                            selectedContentColor = MaterialTheme.colorScheme.onTertiary,
                        )
                    }
                }

                // Row 2: Region / Status (`top`)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "top_all") {
                        CmChip(
                            label = "全部地区/状态",
                            selected = state.top.isNullOrBlank(),
                            onClick = { screenModel.setTop(null) },
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    items(regions, key = { it.pathWord }) { opt ->
                        CmChip(
                            label = opt.name,
                            selected = state.top == opt.pathWord,
                            onClick = { screenModel.setTop(opt.pathWord) },
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                // Row 3: Hot themes first, followed by 「更多」 -> All Themes page
                if (initialAuthor == null && initialCompany == null && initialParody == null && state.themes.isNotEmpty()) {
                    val hotThemes = remember(state.themes, state.theme) {
                        val topHot = state.themes.take(20)
                        val active = state.theme?.takeIf(String::isNotBlank)
                        if (active != null && topHot.none { it.pathWord == active }) {
                            val activeTag = state.themes.firstOrNull { it.pathWord == active }
                            if (activeTag != null) listOf(activeTag) + topHot else topHot
                        } else {
                            topHot
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "theme_all") {
                            CmChip(
                                label = "全部",
                                selected = state.theme.isNullOrBlank(),
                                onClick = { screenModel.setTheme(null) },
                            )
                        }
                        items(hotThemes, key = { it.pathWord.ifBlank { it.name } }) { theme ->
                            CmChip(
                                label = theme.name,
                                selected = state.theme == theme.pathWord,
                                onClick = { screenModel.setTheme(theme.pathWord) },
                            )
                        }
                        item(key = "theme_more") {
                            CmChip(
                                label = "更多",
                                selected = false,
                                leadingIcon = Icons.Rounded.ChevronRight,
                                onClick = { navigator.push(CopyMangaThemeIndexScreen()) },
                            )
                        }
                    }
                }

                when {
                    state.isLoading && state.comics.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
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
                        CopyMangaEmptyView(message = "该筛选条件下暂无漫画", modifier = Modifier.fillMaxSize())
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
                            itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "f_$idx" } }) { _, comic ->
                                CopyMangaListItemCard(
                                    title = comic.name,
                                    coverUrl = comic.cover,
                                    subtitle = comic.displayAuthor().ifBlank { null },
                                    badge = comic.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                    meta = comic.datetimeUpdated?.take(10),
                                    onClick = {
                                        scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                    },
                                )
                            }
                            if (state.isLoading || state.paginationError != null) {
                                item(key = "filter_footer") {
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
                            itemsIndexed(state.comics, key = { idx, comic -> comic.pathWord.ifBlank { "f_$idx" } }) { _, comic ->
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
                                item(span = { GridItemSpan(maxLineSpan) }, key = "filter_footer") {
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

class CopyMangaFilterScreenModel(
    initialTheme: String?,
    private val initialThemeName: String?,
    initialTop: String?,
    private val initialAuthor: String?,
    private val initialCompany: String?,
    private val initialParody: String?,
    initialOrdering: String,
    initialFreeOnly: Boolean,
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CopyMangaFilterScreenModel.State>(
    State(
        theme = initialTheme,
        top = initialTop,
        ordering = initialOrdering,
        freeOnly = initialFreeOnly,
    ),
) {
    init {
        screenModelScope.launch {
            val (filterTags, allThemes) = coroutineScope {
                val tagsDef = async { runCatching { apiService.getComicFilterTags(type = 1) }.getOrNull() }
                val themesDef = async { runCatching { apiService.getAllComicThemes() }.getOrDefault(emptyList()) }
                tagsDef.await() to themesDef.await()
            }
            if (filterTags != null && filterTags.top.isNotEmpty()) {
                mutableState.update { it.copy(topOptions = filterTags.top) }
            }
            val loadedThemes = allThemes.ifEmpty { filterTags?.theme.orEmpty() }
            if (loadedThemes.isNotEmpty()) {
                mutableState.update { it.copy(themes = loadedThemes) }
            }

            if (state.value.theme.isNullOrBlank() && !initialThemeName.isNullOrBlank()) {
                val target = initialThemeName.trim()
                val matched = loadedThemes.firstOrNull {
                    it.name.equals(target, ignoreCase = true) ||
                        it.pathWord.equals(target, ignoreCase = true) ||
                        normalizeTagName(it.name) == normalizeTagName(target)
                }
                if (matched != null) {
                    mutableState.update { it.copy(theme = matched.pathWord) }
                }
            }
            load(reset = true)
        }
    }

    private fun normalizeTagName(raw: String): String = raw.trim()
        .replace('愛', '爱')
        .replace('歡', '欢')
        .replace('樂', '乐')
        .replace('險', '险')
        .replace('園', '园')
        .replace('東', '东')
        .replace('鬥', '斗')
        .replace('競', '竞')
        .replace('熱', '热')
        .replace('癒', '愈')
        .replace('歷', '历')
        .replace('職', '职')
        .replace('場', '场')
        .replace('懸', '悬')
        .replace('機', '机')
        .replace('戰', '战')
        .replace('轉', '转')
        .replace('後', '后')
        .replace('宮', '宫')
        .replace('純', '纯')
        .replace('輕', '轻')
        .replace('說', '说')
        .replace('編', '编')
        .replace('異', '异')
        .replace('長', '长')
        .replace('條', '条')
        .replace('顏', '颜')
        .replace('藝', '艺')
        .replace('醫', '医')
        .replace('學', '学')
        .lowercase()

    fun setTheme(theme: String?) {
        if (state.value.theme == theme) return
        mutableState.update { it.copy(theme = theme) }
        load(reset = true)
    }

    fun setTop(top: String?) {
        if (state.value.top == top) return
        mutableState.update { it.copy(top = top) }
        load(reset = true)
    }

    fun setOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        mutableState.update { it.copy(ordering = ordering) }
        load(reset = true)
    }

    fun toggleFreeOnly() {
        mutableState.update { it.copy(freeOnly = !it.freeOnly) }
        load(reset = true)
    }

    fun resetFilters() {
        mutableState.update {
            it.copy(
                theme = null,
                top = null,
                ordering = "-datetime_updated",
                freeOnly = false,
            )
        }
        load(reset = true)
    }

    private var loadJob: Job? = null

    fun load(reset: Boolean) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val offset = if (reset) 0 else state.value.comics.size
        val ordering = state.value.ordering
        val theme = state.value.theme
        val top = state.value.top
        val freeType = if (state.value.freeOnly) 1 else null
        mutableState.update {
            it.copy(
                isLoading = true,
                error = if (reset) null else it.error,
                paginationError = null,
                comics = if (reset) emptyList() else it.comics,
            )
        }
        loadJob = screenModelScope.launch {
            runCatching {
                apiService.getComics(
                    limit = 30,
                    offset = offset,
                    ordering = ordering,
                    theme = theme,
                    top = top,
                    author = initialAuthor,
                    company = initialCompany,
                    parody = initialParody,
                    freeType = freeType,
                )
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
        }
    }

    data class State(
        val theme: String? = null,
        val top: String? = null,
        val ordering: String = "-datetime_updated",
        val freeOnly: Boolean = false,
        val themes: List<NamedPathDto> = emptyList(),
        val topOptions: List<NamedPathDto> = emptyList(),
        val comics: List<ComicSummaryDto> = emptyList(),
        val total: Int = 0,
        val isLoading: Boolean = true,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

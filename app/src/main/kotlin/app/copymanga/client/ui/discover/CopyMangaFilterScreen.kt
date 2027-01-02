package app.copymanga.client.ui.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ExperimentalFoundationApi
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmLazyListPaginationEffect
import app.copymanga.core.design.CmListSkeleton
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CopyMangaListItemCard
import app.copymanga.core.design.CopyMangaViewModeToggleButton
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val filterOrderings = listOf(
    "-datetime_updated" to "最新更新",
    "-popular" to "最高人气",
    "datetime_updated" to "更新正序",
)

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

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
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
        var showFilterSheet by remember { mutableStateOf(false) }

        val regions = state.topOptions.ifEmpty {
            listOf(
                NamedPathDto("日漫", "japan"),
                NamedPathDto("韩漫", "korea"),
                NamedPathDto("美漫", "west"),
                NamedPathDto("已完结", "finish"),
            )
        }
        val contextLabel = comicFilterContextLabel(initialAuthor, initialCompany, initialParody)
        val allowRegionTheme = contextLabel == null
        val currentDraft = ComicFilterDraft(
            ordering = state.ordering,
            top = state.top,
            theme = state.theme,
            freeOnly = state.freeOnly,
        )

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        LaunchedEffect(state.error) {
            val err = state.error
            if (err != null && state.comics.isNotEmpty()) {
                feedback.show("加载失败：$err")
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.total > 0) "$title (${state.total})" else title,
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        if (currentDraft.activeFilterCount() > 0) {
                            IconButton(onClick = { screenModel.resetFilters() }) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "重置筛选")
                            }
                        }
                        if (allowRegionTheme) {
                            IconButton(onClick = { navigator.pushOnce(CopyMangaThemeIndexScreen()) }) {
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
                ComicFilterSummaryBar(
                    draft = currentDraft,
                    orderings = filterOrderings,
                    topOptions = regions,
                    themes = state.themes,
                    onApplyDraft = { screenModel.applyFilterDraft(it) },
                    onOpenFilterSheet = { showFilterSheet = true },
                    contextLabel = contextLabel,
                    allowRegionTheme = allowRegionTheme,
                )

                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { screenModel.load(reset = true, refreshing = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        state.isLoading && state.comics.isEmpty() -> {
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
                        state.error != null && state.comics.isEmpty() -> {
                            CopyMangaErrorView(
                                message = state.error.orEmpty(),
                                onRetry = { screenModel.load(reset = true) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        state.comics.isEmpty() -> {
                            CopyMangaEmptyView(
                                message = "该筛选条件下暂无漫画",
                                actionLabel = if (currentDraft.activeFilterCount() > 0) "清除筛选条件" else null,
                                onAction = if (currentDraft.activeFilterCount() > 0) {
                                    { screenModel.resetFilters() }
                                } else {
                                    null
                                },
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
                                verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(
                                    state.comics,
                                    key = { idx, comic -> comic.pathWord.ifBlank { "f_$idx" } },
                                    contentType = { _, _ -> "filter_list_row" },
                                ) { _, comic ->
                                    CopyMangaListItemCard(
                                        title = comic.name,
                                        coverUrl = comic.cover,
                                        subtitle = comic.displayAuthor().ifBlank { null },
                                        badge = comic.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                        meta = comic.datetimeUpdated?.take(10),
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
                                columns = CmCoverGridCells(),
                                contentPadding = PaddingValues(windowLayout.horizontalPadding),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(
                                    state.comics,
                                    key = { idx, comic -> comic.pathWord.ifBlank { "f_$idx" } },
                                    contentType = { _, _ -> "filter_grid_card" },
                                ) { _, comic ->
                                    val sharedKey = "${key}:filter:${comic.pathWord}"
                                    val popularBadge = comic.popular.takeIf { it > 0 }?.let { formatPopularCount(it) }
                                    CopyMangaCoverCard(
                                        title = comic.name,
                                        coverUrl = comic.cover,
                                        subtitle = comic.displayAuthor().ifBlank { null },
                                        badge = popularBadge,
                                        badgeIcon = if (popularBadge != null) Icons.Rounded.LocalFireDepartment else null,
                                        coverSharedElementKey = sharedKey,
                                        onClick = {
                                            scope.launch {
                                                CopyMangaNavigator.openComic(
                                                    navigator = navigator,
                                                    comic = comic,
                                                    coverTransitionKey = sharedKey,
                                                )
                                            }
                                        },
                                        modifier = Modifier.animateItem(
                                            cmItemFadeSpec(reducedMotion),
                                            cmItemPlacementSpec(reducedMotion),
                                            cmItemFadeSpec(reducedMotion),
                                        ),
                                    )
                                }
                                if (state.isLoading || state.paginationError != null) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "filter_grid_footer") {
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

        if (showFilterSheet) {
            ComicFilterFormSheet(
                initialDraft = currentDraft,
                orderings = filterOrderings,
                topOptions = regions,
                themes = state.themes,
                onApply = { screenModel.applyFilterDraft(it) },
                onDismiss = { showFilterSheet = false },
                contextLabel = contextLabel,
                allowRegionTheme = allowRegionTheme,
            )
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

    fun applyFilterDraft(draft: ComicFilterDraft) {
        val current = state.value
        if (current.theme == draft.theme &&
            current.top == draft.top &&
            current.ordering == draft.ordering &&
            current.freeOnly == draft.freeOnly
        ) {
            return
        }
        mutableState.update {
            it.copy(
                theme = draft.theme,
                top = draft.top,
                ordering = draft.ordering,
                freeOnly = draft.freeOnly,
            )
        }
        load(reset = true)
    }

    fun setTheme(theme: String?) {
        applyFilterDraft(currentDraftOf(state.value).copy(theme = theme))
    }

    fun setTop(top: String?) {
        applyFilterDraft(currentDraftOf(state.value).copy(top = top))
    }

    fun setOrdering(ordering: String) {
        applyFilterDraft(currentDraftOf(state.value).copy(ordering = ordering))
    }

    fun toggleFreeOnly() {
        applyFilterDraft(currentDraftOf(state.value).copy(freeOnly = !state.value.freeOnly))
    }

    fun resetFilters() {
        val current = currentDraftOf(state.value).resetConditions()
        applyFilterDraft(current.copy(ordering = "-datetime_updated"))
    }

    private fun currentDraftOf(s: State): ComicFilterDraft = ComicFilterDraft(
        ordering = s.ordering,
        top = s.top,
        theme = s.theme,
        freeOnly = s.freeOnly,
    )

    private var loadJob: Job? = null

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val offset = if (reset) 0 else state.value.comics.size
        val ordering = state.value.ordering
        val theme = state.value.theme
        val top = state.value.top
        val freeType = if (state.value.freeOnly) 1 else null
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
                        isRefreshing = false,
                        total = res.total,
                        comics = merged,
                        hasMore = merged.size < res.total && res.list.isNotEmpty(),
                        paginationError = null,
                    )
                }
            }.onFailure { err ->
                mutableState.update { prev ->
                    if (reset && !refreshing || prev.comics.isEmpty()) {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = err.message,
                        )
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (refreshing) err.message else prev.error,
                            paginationError = err.message ?: "加载更多失败",
                        )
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
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

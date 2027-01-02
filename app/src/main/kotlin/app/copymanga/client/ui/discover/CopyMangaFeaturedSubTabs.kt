package app.copymanga.client.ui.discover

import androidx.compose.foundation.layout.widthIn

import app.copymanga.client.util.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import cafe.adriel.voyager.navigator.Navigator
import coil3.compose.AsyncImage
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CopyMangaRankTrendBadge
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmWidthTier
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.formatPopularCount
import app.copymanga.client.ui.novel.NovelDetailScreen
import kotlinx.coroutines.launch
import app.copymanga.core.design.CmRankListSkeleton

/**
 * Unified cover grid card delegating to CopyMangaCoverCard:
 * 2-line reserved title, single aligned meta row (author/date + muted heat), tonal badge.
 */
@Composable
internal fun FeaturedComicGridCard(
    comic: ComicSummaryDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPopularity: Boolean = true,
    showDate: Boolean = false,
    showChapterBadge: Boolean = false,
    sharedElementKey: String? = null,
) {
    val cm = MaterialTheme.cm
    val author = comic.displayAuthor().takeIf(String::isNotBlank)
    val date = comic.datetimeUpdated?.take(10)?.takeIf(String::isNotBlank)
    val heat = comic.popular.takeIf { it > 0 && showPopularity }

    CopyMangaCoverCard(
        title = comic.name,
        coverUrl = comic.cover,
        badge = if (showPopularity) {
            heat?.let { formatPopularCount(it) }
        } else if (showChapterBadge) {
            comic.lastChapterName?.takeIf(String::isNotBlank)
        } else {
            null
        },
        badgeIcon = if (showPopularity && heat != null) Icons.Rounded.LocalFireDepartment else null,
        onClick = onClick,
        modifier = modifier,
        coverSharedElementKey = sharedElementKey,
        metaContent = {
            if (showPopularity) {
                Text(
                    text = author.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val leftText = author ?: date ?: ""
                    if (leftText.isNotBlank()) {
                        Text(
                            text = leftText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        },
    )
}

/**
 * Sub-Tab 2: 「全新上架」
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun FeaturedNewestSubTab(
    navigator: Navigator,
    screenModel: FeaturedNewestScreenModel,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    externalGridState: LazyGridState? = null,
) {
    val scope = rememberCoroutineScope()
    val feedback = LocalCmFeedback.current
    val reducedMotion = LocalCmReducedMotion.current
    val windowLayout = LocalCmWindowLayout.current
    val state by screenModel.state.collectAsState()
    val comics = state.comics
    val isLoading = state.isLoading
    val isRefreshing = state.isRefreshing
    val hasMore = state.hasMore
    val error = state.error
    val paginationError = state.paginationError
    fun load(reset: Boolean, refreshing: Boolean = false) = screenModel.load(reset, refreshing)

    LaunchedEffect(Unit) { screenModel.ensureLoaded() }

    LaunchedEffect(error) {
        if (error != null && comics.isNotEmpty()) feedback.show("刷新失败：$error")
    }

    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        state = pullState,
        isRefreshing = isRefreshing,
        onRefresh = { load(reset = true, refreshing = true) },
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding),
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            isLoading && comics.isEmpty() -> CmCoverGridSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding + 12.dp, bottom = bottomPadding),
            )
            error != null && comics.isEmpty() -> CopyMangaErrorView(
                message = error.orEmpty(),
                onRetry = { load(reset = true, refreshing = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding, bottom = bottomPadding),
            )
            comics.isEmpty() -> CopyMangaEmptyView(
                message = "暂无全新上架作品",
                actionLabel = "刷新",
                onAction = { load(reset = true, refreshing = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding, bottom = bottomPadding),
            )
            else -> {
                val gridState = externalGridState ?: rememberLazyGridState()
                CmLazyGridPaginationEffect(
                    gridState = gridState,
                    hasMore = hasMore,
                    isLoading = isLoading,
                    hasError = paginationError != null,
                    onLoadMore = { load(reset = false) },
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = CmCoverGridCells(),
                    contentPadding = PaddingValues(
                        start = windowLayout.horizontalPadding,
                        end = windowLayout.horizontalPadding,
                        top = topPadding + 12.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(
                        comics,
                        key = { idx, comic -> comic.pathWord.ifBlank { "fn_$idx" } },
                        contentType = { _, _ -> "newest_cover" },
                    ) { _, comic ->
                        val sharedKey = "discover:subNewest:${comic.pathWord}"
                        FeaturedComicGridCard(
                            comic = comic,
                            showPopularity = false,
                            showDate = true,
                            showChapterBadge = true,
                            sharedElementKey = sharedKey,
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
                    if (isLoading || paginationError != null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "newest_footer") {
                            CmPaginationFooter(
                                isLoading = isLoading,
                                error = paginationError,
                                onRetry = { load(reset = false) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val featuredSubFilterOrderings = listOf(
    "-datetime_updated" to "最新更新",
    "-popular" to "最高人气",
    "datetime_updated" to "更新正序",
)

/**
 * Sub-Tab 3: 「发现」 — single summary filter bar + draft sheet applied once.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun FeaturedFilterSubTab(
    navigator: Navigator,
    screenModel: FeaturedFilterScreenModel,
    externalTopRequest: String?,
    onExternalTopConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    externalGridState: LazyGridState? = null,
) {
    val scope = rememberCoroutineScope()
    val feedback = LocalCmFeedback.current
    val reducedMotion = LocalCmReducedMotion.current
    val windowLayout = LocalCmWindowLayout.current
    val state by screenModel.state.collectAsState()
    val comics = state.comics
    val isLoading = state.isLoading
    val isRefreshing = state.isRefreshing
    val hasMore = state.hasMore
    val error = state.error
    val paginationError = state.paginationError
    fun load(reset: Boolean, refreshing: Boolean = false) = screenModel.load(reset, refreshing)

    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { screenModel.ensureLoaded() }

    LaunchedEffect(externalTopRequest) {
        if (externalTopRequest != null) {
            screenModel.applyExternalTop(externalTopRequest)
            onExternalTopConsumed()
        }
    }

    LaunchedEffect(error) {
        if (error != null && comics.isNotEmpty()) feedback.show("刷新失败：$error")
    }

    val pullState = rememberPullToRefreshState()
    val currentDraft = ComicFilterDraft(
        ordering = state.ordering,
        top = state.selectedTop,
        theme = state.selectedTheme,
        freeOnly = state.freeOnly,
    )

    val filterBar: @Composable () -> Unit = {
        ComicFilterSummaryBar(
            draft = currentDraft,
            orderings = featuredSubFilterOrderings,
            topOptions = state.topOptions,
            themes = state.themes,
            onApplyDraft = { screenModel.applyFilterDraft(it) },
            onOpenFilterSheet = { showFilterSheet = true },
        )
    }

    PullToRefreshBox(
        state = pullState,
        isRefreshing = isRefreshing,
        onRefresh = { load(reset = true, refreshing = true) },
        indicator = {
            androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding + 12.dp),
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            isLoading && comics.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
            ) {
                filterBar()
                CmCoverGridSkeleton(
                    horizontalPadding = windowLayout.horizontalPadding,
                    topPadding = 8.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                )
            }
            error != null && comics.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
            ) {
                filterBar()
                CopyMangaErrorView(
                    message = error.orEmpty(),
                    onRetry = { load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                )
            }
            comics.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
            ) {
                filterBar()
                CopyMangaEmptyView(
                    message = "该筛选条件下暂无漫画",
                    actionLabel = if (currentDraft.activeFilterCount() > 0) "清除筛选条件" else null,
                    onAction = if (currentDraft.activeFilterCount() > 0) {
                        { screenModel.applyFilterDraft(currentDraft.resetConditions()) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                )
            }
            else -> {
                val gridState = externalGridState ?: rememberLazyGridState()
                CmLazyGridPaginationEffect(
                    gridState = gridState,
                    hasMore = hasMore,
                    isLoading = isLoading,
                    hasError = paginationError != null,
                    onLoadMore = { load(reset = false) },
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = CmCoverGridCells(),
                    contentPadding = PaddingValues(
                        start = windowLayout.horizontalPadding,
                        end = windowLayout.horizontalPadding,
                        top = topPadding + 4.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "filter_summary_bar") {
                        filterBar()
                    }
                        itemsIndexed(
                            comics,
                            key = { idx, comic -> comic.pathWord.ifBlank { "ff_$idx" } },
                            contentType = { _, _ -> "filter_sub_cover" },
                        ) { _, comic ->
                            val sharedKey = "discover:subFilter:${comic.pathWord}"
                            FeaturedComicGridCard(
                                comic = comic,
                                showPopularity = true,
                                showDate = false,
                                showChapterBadge = true,
                                sharedElementKey = sharedKey,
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
                        if (isLoading || paginationError != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "filter_subtab_footer") {
                                CmPaginationFooter(
                                    isLoading = isLoading,
                                    error = paginationError,
                                    onRetry = { load(reset = false) },
                                )
                            }
                        }
                    }
                }
            }
        }

    if (showFilterSheet) {
        ComicFilterFormSheet(
            initialDraft = currentDraft,
            orderings = featuredSubFilterOrderings,
            topOptions = state.topOptions,
            themes = state.themes,
            onApply = { screenModel.applyFilterDraft(it) },
            onDismiss = { showFilterSheet = false },
        )
    }
}

enum class RankBoardCategory(val label: String, val apiType: Int, val audienceType: String?) {
    MALE("男频", 1, "male"),
    FEMALE("女频", 1, "female"),
    NOVEL("轻小说", 5, null),
}

/**
 * Sub-Tab 4: 「排行榜」
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun FeaturedRankSubTab(
    navigator: Navigator,
    screenModel: FeaturedRankScreenModel,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    externalGridState: LazyGridState? = null,
) {
    val scope = rememberCoroutineScope()
    val feedback = LocalCmFeedback.current
    val reducedMotion = LocalCmReducedMotion.current
    val windowLayout = LocalCmWindowLayout.current
    val copyMangaPrefs: CopyMangaPreferences = remember { koinGet() }
    val hideMediaHub by copyMangaPrefs.hideMediaHub().collectAsState()
    val hideNovel by copyMangaPrefs.hideNovel().collectAsState()
    val hideNovelBoard = hideMediaHub || hideNovel
    val cm = MaterialTheme.cm
    val state by screenModel.state.collectAsState()
    val category = state.category
    val dateType = state.dateType
    val items = state.items
    val isLoading = state.isLoading
    val isRefreshing = state.isRefreshing
    val hasMore = state.hasMore
    val error = state.error
    val paginationError = state.paginationError
    fun load(reset: Boolean, refreshing: Boolean = false) = screenModel.load(reset, refreshing)

    val availableCategories = remember(hideNovelBoard) {
        if (hideNovelBoard) {
            listOf(RankBoardCategory.MALE, RankBoardCategory.FEMALE)
        } else {
            RankBoardCategory.entries
        }
    }

    LaunchedEffect(Unit) { screenModel.ensureLoaded() }

    LaunchedEffect(hideNovelBoard, category) {
        if (hideNovelBoard && category == RankBoardCategory.NOVEL) {
            screenModel.selectCategory(RankBoardCategory.MALE)
        }
    }

    LaunchedEffect(error) {
        if (error != null && items.isNotEmpty()) feedback.show("刷新失败：$error")
    }

    val dateTabs = remember {
        listOf(
            "day" to "上升最快",
            "week" to "周榜",
            "month" to "月榜",
            "total" to "总榜单",
        )
    }

    val maxPopular = remember(items) {
        items.maxOfOrNull { item ->
            item.popular.takeIf { it > 0 } ?: item.comic?.popular ?: item.book?.popular ?: 0L
        }?.coerceAtLeast(1L) ?: 1L
    }
    val pullState = rememberPullToRefreshState()
    val isTablet = windowLayout.widthTier != CmWidthTier.COMPACT

    val rankFilterBar: @Composable (Boolean) -> Unit = { applyHorizontalPadding ->
        val hPad = if (applyHorizontalPadding) windowLayout.horizontalPadding else 0.dp
        if (isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CmSegmentedTabs(
                    tabs = availableCategories.map { it.label },
                    selectedIndex = availableCategories.indexOf(category).coerceAtLeast(0),
                    onSelect = { screenModel.selectCategory(availableCategories[it]) },
                    modifier = Modifier.width(if (availableCategories.size <= 2) 220.dp else 320.dp),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dateTabs, key = { it.first }) { (key, label) ->
                        CmChip(
                            label = label,
                            selected = dateType == key,
                            onClick = { screenModel.selectDateType(key) },
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                CmSegmentedTabs(
                    tabs = availableCategories.map { it.label },
                    selectedIndex = availableCategories.indexOf(category).coerceAtLeast(0),
                    onSelect = { screenModel.selectCategory(availableCategories[it]) },
                    modifier = Modifier.padding(horizontal = hPad, vertical = 4.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = hPad),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 2.dp),
                ) {
                    items(dateTabs, key = { it.first }) { (key, label) ->
                        CmChip(
                            label = label,
                            selected = dateType == key,
                            onClick = { screenModel.selectDateType(key) },
                        )
                    }
                }
            }
        }
    }

    PullToRefreshBox(
        state = pullState,
        isRefreshing = isRefreshing,
        onRefresh = { load(reset = true, refreshing = true) },
        indicator = {
            androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding + 12.dp),
            )
        },
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            isLoading && items.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
            ) {
                rankFilterBar(true)
                CmRankListSkeleton(
                    columns = if (windowLayout.isExpanded) 2 else 1,
                    horizontalPadding = windowLayout.horizontalPadding,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
            error != null && items.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
            ) {
                rankFilterBar(true)
                CopyMangaErrorView(
                    message = error.orEmpty(),
                    onRetry = { load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                )
            }
            items.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topPadding),
            ) {
                rankFilterBar(true)
                CopyMangaEmptyView(
                    message = "暂无榜单数据",
                    actionLabel = "刷新",
                    onAction = { load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                )
            }
            else -> {
                val gridState = externalGridState ?: rememberLazyGridState()
                CmLazyGridPaginationEffect(
                    gridState = gridState,
                    hasMore = hasMore,
                    isLoading = isLoading,
                    hasError = paginationError != null,
                    buffer = 3,
                    onLoadMore = { load(reset = false) },
                )
                LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(if (windowLayout.isExpanded) 2 else 1),
                        contentPadding = PaddingValues(
                            start = windowLayout.horizontalPadding,
                            end = windowLayout.horizontalPadding,
                            top = topPadding + 4.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "rank_filter_bar") {
                            rankFilterBar(false)
                        }
                            itemsIndexed(
                                items,
                                key = { idx, it -> it.comic?.pathWord ?: it.book?.pathWord ?: "rk_$idx" },
                                contentType = { _, _ -> "rank_item_row" },
                            ) { index, item ->
                                val comic = item.comic
                                val book = item.book
                                val title = comic?.name ?: book?.name ?: return@itemsIndexed
                                val cover = comic?.cover ?: book?.cover.orEmpty()
                                val authorText = comic?.displayAuthor()
                                    ?: book?.author?.joinToString(" / ") { it.name }.orEmpty()
                                val pop = item.popular.takeIf { it > 0 } ?: comic?.popular ?: book?.popular ?: 0L
                                val rank = index + 1
                                val ratio = (pop.toFloat() / maxPopular.toFloat()).coerceIn(0.06f, 1f)
                                val isPodium = rank <= 3
                                val podiumAccent = when (rank) {
                                    1 -> cm.gold
                                    2 -> cm.silver
                                    3 -> cm.bronze
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val cardShape = RoundedCornerShape(CmRadius.lg)

                                Surface(
                                    shape = cardShape,
                                    color = if (rank == 1) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                                    } else {
                                        cardContainerColor()
                                    },
                                    border = BorderStroke(
                                        width = 0.5.dp,
                                        color = if (isPodium) podiumAccent.copy(alpha = 0.45f) else cardBorderColor(),
                                    ),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(cardShape)
                                        .semantics(mergeDescendants = true) {}
                                        .cmPressable(pressedScale = 0.985f) {
                                            if (comic != null) {
                                                scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                            } else if (book != null) {
                                                navigator.pushOnce(NovelDetailScreen(book.pathWord, book.name, book.cover))
                                            }
                                        }
                                        .animateItem(
                                            cmItemFadeSpec(reducedMotion),
                                            cmItemPlacementSpec(reducedMotion),
                                            cmItemFadeSpec(reducedMotion),
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isPodium) 12.dp else 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = if (rank < 10) "0$rank" else "$rank",
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = if (isPodium) 24.sp else 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontStyle = FontStyle.Italic,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (isPodium) podiumAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.widthIn(min = 38.dp),
                                        )

                                        AsyncImage(
                                            model = cover,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .width(if (isPodium) 70.dp else 60.dp)
                                                .aspectRatio(0.72f)
                                                .clip(RoundedCornerShape(CmRadius.sm))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .border(0.5.dp, cm.cardBorder, RoundedCornerShape(CmRadius.sm)),
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (isPodium) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.EmojiEvents,
                                                        contentDescription = null,
                                                        tint = podiumAccent,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                            if (authorText.isNotBlank()) {
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = authorText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                                        contentDescription = null,
                                                        tint = cm.flame,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = formatPopularCount(pop),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFeatureSettings = "tnum",
                                                        ),
                                                        color = if (isPodium) cm.flame else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (item.riseSort != 0) {
                                                    CopyMangaRankTrendBadge(riseSort = item.riseSort)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        if (isLoading || paginationError != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "rank_footer") {
                                CmPaginationFooter(
                                    isLoading = isLoading,
                                    error = paginationError,
                                    onRetry = { load(reset = false) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

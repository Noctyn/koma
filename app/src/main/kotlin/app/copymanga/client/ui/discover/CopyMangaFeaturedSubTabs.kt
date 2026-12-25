package app.copymanga.client.ui.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.copymanga.client.ui.design.cmIsDark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.Navigator
import coil3.compose.AsyncImage
import app.copymanga.client.util.asState
import app.copymanga.client.util.isTabletUi
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.network.dto.RankItemDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLazyGridPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import kotlinx.coroutines.Job
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.CopyMangaRankTrendBadge
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.ui.novel.NovelDetailScreen
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

/**
 * Glass Expressive 3-column manga grid card:
 * 16dp rounded 3:4 cover with hairline border + soft light-mode shadow + glass chapter pill,
 * spring press bounce, 2-line title, author, coral popularity, optional date.
 */
@Composable
internal fun FeaturedComicGridCard(
    comic: ComicSummaryDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPopularity: Boolean = true,
    showDate: Boolean = false,
    showChapterBadge: Boolean = false,
) {
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val cardShape = RoundedCornerShape(CmRadius.md)

    Column(
        modifier = modifier
            .clip(cardShape)
            .cmPressable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .then(
                    if (!isDark) {
                        Modifier.shadow(
                            elevation = 4.dp,
                            shape = cardShape,
                            ambientColor = Color.Black.copy(alpha = 0.12f),
                            spotColor = Color.Black.copy(alpha = 0.14f),
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(0.5.dp, cm.cardBorder, cardShape),
        ) {
            AsyncImage(
                model = comic.cover,
                contentDescription = comic.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            val chapterBadge = if (showChapterBadge) comic.lastChapterName?.takeIf(String::isNotBlank) else null
            if (chapterBadge != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .align(Alignment.BottomCenter)
                        .background(cm.coverScrim),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.54f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = chapterBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = comic.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        val author = comic.displayAuthor()
        if (author.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = author,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
        if (showPopularity && comic.popular > 0) {
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 1.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = cm.flame,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = formatPopularCount(comic.popular),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cm.flame,
                    maxLines = 1,
                )
            }
        }
        if (showDate) {
            val date = comic.datetimeUpdated?.take(10)?.takeIf(String::isNotBlank)
            if (date != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

/**
 * Sub-Tab 2: 「全新上架」
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeaturedNewestSubTab(
    navigator: Navigator,
    screenModel: FeaturedNewestScreenModel,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()
    val state by screenModel.state.collectAsState()
    val comics = state.comics
    val isLoading = state.isLoading
    val isRefreshing = state.isRefreshing
    val hasMore = state.hasMore
    val error = state.error
    val paginationError = state.paginationError
    fun load(reset: Boolean, refreshing: Boolean = false) = screenModel.load(reset, refreshing)

    LaunchedEffect(Unit) {
        screenModel.ensureLoaded()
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
            isLoading && comics.isEmpty() -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CmLoading()
                }
            }
            error != null && comics.isEmpty() -> {
                CopyMangaErrorView(
                    message = error.orEmpty(),
                    onRetry = { load(reset = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
            }
            comics.isEmpty() -> {
                CopyMangaEmptyView(
                    "暂无全新上架作品",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
            }
            else -> {
                val isTablet = isTabletUi()
                val gridState = rememberLazyGridState()
                CmLazyGridPaginationEffect(
                    gridState = gridState,
                    hasMore = hasMore,
                    isLoading = isLoading,
                    hasError = paginationError != null,
                    onLoadMore = { load(reset = false) },
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = if (isTablet) GridCells.Adaptive(148.dp) else GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = CmSpace.md,
                        end = CmSpace.md,
                        top = topPadding + 12.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(comics, key = { idx, comic -> comic.pathWord.ifBlank { "fn_$idx" } }) { _, comic ->
                        FeaturedComicGridCard(
                            comic = comic,
                            showPopularity = false,
                            showDate = true,
                            showChapterBadge = true,
                            onClick = {
                                scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                            },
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

/**
 * Sub-Tab 3: 「发现」
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeaturedFilterSubTab(
    navigator: Navigator,
    screenModel: FeaturedFilterScreenModel,
    externalTopRequest: String?,
    onExternalTopConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()
    val state by screenModel.state.collectAsState()
    val themes = state.themes
    val topOptions = state.topOptions
    val selectedTheme = state.selectedTheme
    val selectedTop = state.selectedTop
    val ordering = state.ordering
    val comics = state.comics
    val isLoading = state.isLoading
    val isRefreshing = state.isRefreshing
    val hasMore = state.hasMore
    val error = state.error
    val paginationError = state.paginationError
    fun load(reset: Boolean, refreshing: Boolean = false) = screenModel.load(reset, refreshing)

    LaunchedEffect(Unit) {
        screenModel.ensureLoaded()
    }

    LaunchedEffect(externalTopRequest) {
        if (externalTopRequest != null) {
            screenModel.applyExternalTop(externalTopRequest)
            onExternalTopConsumed()
        }
    }

    val isTimeSort = ordering == "-datetime_updated" || ordering == "datetime_updated"
    val isTimeDesc = ordering == "-datetime_updated"
    val isPopularSort = ordering == "-popular" || ordering == "popular"
    val isPopularDesc = ordering == "-popular"
    val cm = MaterialTheme.cm
    val pullState = rememberPullToRefreshState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding),
    ) {
        // Filter Header Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Row 1: Hot themes + 「更多」
            val hotThemes = remember(themes) { themes.take(20) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = CmSpace.md),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item(key = "theme_all") {
                    CmChip(
                        label = "全部题材",
                        selected = selectedTheme == null,
                        onClick = { screenModel.selectTheme(null) },
                    )
                }
                items(hotThemes, key = { it.pathWord.ifBlank { it.name } }) { theme ->
                    CmChip(
                        label = theme.name,
                        selected = selectedTheme == theme.pathWord,
                        onClick = { screenModel.selectTheme(theme.pathWord) },
                    )
                }
                item(key = "theme_more") {
                    CmChip(
                        label = "全部分类",
                        selected = false,
                        leadingIcon = Icons.Rounded.ChevronRight,
                        onClick = { navigator.push(CopyMangaThemeIndexScreen()) },
                    )
                }
            }

            // Row 2: Region & Status (`top`)
            LazyRow(
                contentPadding = PaddingValues(horizontal = CmSpace.md),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "top_all") {
                    CmChip(
                        label = "全部地区",
                        selected = selectedTop == null,
                        onClick = { screenModel.selectTop(null) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                items(topOptions, key = { it.pathWord }) { opt ->
                    CmChip(
                        label = opt.name,
                        selected = selectedTop == opt.pathWord,
                        onClick = { screenModel.selectTop(opt.pathWord) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            // Row 3: Segmented bidirectional sort pills
            val isTablet = isTabletUi()
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .then(if (isTablet) Modifier.widthIn(max = 360.dp) else Modifier.fillMaxWidth())
                    .padding(horizontal = CmSpace.md)
                    .border(0.5.dp, cm.cardBorder, CircleShape),
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SortTogglePill(
                        label = "更新时间",
                        selected = isTimeSort,
                        descending = isTimeDesc,
                        onClick = {
                            screenModel.selectOrdering(
                                if (isTimeSort && isTimeDesc) "datetime_updated" else "-datetime_updated",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SortTogglePill(
                        label = "热度人气",
                        selected = isPopularSort,
                        descending = isPopularDesc,
                        onClick = {
                            screenModel.selectOrdering(
                                if (isPopularSort && isPopularDesc) "popular" else "-popular",
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        PullToRefreshBox(
            state = pullState,
            isRefreshing = isRefreshing,
            onRefresh = { load(reset = true, refreshing = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                isLoading && comics.isEmpty() -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CmLoading()
                    }
                }
                error != null && comics.isEmpty() -> {
                    CopyMangaErrorView(
                        message = error.orEmpty(),
                        onRetry = { load(reset = true) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                    )
                }
                comics.isEmpty() -> {
                    CopyMangaEmptyView(
                        "该筛选条件下暂无漫画",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                    )
                }
                else -> {
                    val isTablet = isTabletUi()
                    val gridState = rememberLazyGridState()
                    CmLazyGridPaginationEffect(
                        gridState = gridState,
                        hasMore = hasMore,
                        isLoading = isLoading,
                        hasError = paginationError != null,
                        onLoadMore = { load(reset = false) },
                    )
                    LazyVerticalGrid(
                        state = gridState,
                        columns = if (isTablet) GridCells.Adaptive(148.dp) else GridCells.Fixed(3),
                        contentPadding = PaddingValues(
                            start = CmSpace.md,
                            end = CmSpace.md,
                            top = 8.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(comics, key = { idx, comic -> comic.pathWord.ifBlank { "ff_$idx" } }) { _, comic ->
                            FeaturedComicGridCard(
                                comic = comic,
                                showPopularity = true,
                                showDate = true,
                                onClick = {
                                    scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                },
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
    }
}

@Composable
private fun SortTogglePill(
    label: String,
    selected: Boolean,
    descending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        modifier = modifier
            .clip(CircleShape)
            .cmPressable(pressedScale = 0.96f, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (!selected || descending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(15.dp),
            )
        }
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeaturedRankSubTab(
    navigator: Navigator,
    screenModel: FeaturedRankScreenModel,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()
    val copyMangaPrefs: CopyMangaPreferences = remember { koinGet() }
    val hideMediaHub by remember { copyMangaPrefs.hideMediaHub().asState(scope) }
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

    val availableCategories = remember(hideMediaHub) {
        if (hideMediaHub) {
            listOf(RankBoardCategory.MALE, RankBoardCategory.FEMALE)
        } else {
            RankBoardCategory.entries
        }
    }

    LaunchedEffect(Unit) {
        screenModel.ensureLoaded()
    }

    LaunchedEffect(hideMediaHub, category) {
        if (hideMediaHub && category == RankBoardCategory.NOVEL) {
            screenModel.selectCategory(RankBoardCategory.MALE)
        }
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
    val isTablet = isTabletUi()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding),
    ) {
        if (isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CmSpace.md, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CmSegmentedTabs(
                    tabs = availableCategories.map { it.label },
                    selectedIndex = availableCategories.indexOf(category).coerceAtLeast(0),
                    onSelect = { screenModel.selectCategory(availableCategories[it]) },
                    modifier = Modifier.width(if (availableCategories.size <= 2) 220.dp else 320.dp),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(dateTabs, key = { it.first }) { (key, label) ->
                        CmChip(
                            label = label,
                            selected = dateType == key,
                            onClick = { screenModel.selectDateType(key) },
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        } else {
            // Row 1: Category Segmented Control
            CmSegmentedTabs(
                tabs = availableCategories.map { it.label },
                selectedIndex = availableCategories.indexOf(category).coerceAtLeast(0),
                onSelect = { screenModel.selectCategory(availableCategories[it]) },
                modifier = Modifier.padding(horizontal = CmSpace.md, vertical = 8.dp),
            )

            // Row 2: Date Range Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = CmSpace.md),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                items(dateTabs, key = { it.first }) { (key, label) ->
                    CmChip(
                        label = label,
                        selected = dateType == key,
                        onClick = { screenModel.selectDateType(key) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        PullToRefreshBox(
            state = pullState,
            isRefreshing = isRefreshing,
            onRefresh = { load(reset = true, refreshing = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                isLoading && items.isEmpty() -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CmLoading()
                    }
                }
                error != null && items.isEmpty() -> {
                    CopyMangaErrorView(
                        message = error.orEmpty(),
                        onRetry = { load(reset = true) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                    )
                }
                items.isEmpty() -> {
                    CopyMangaEmptyView(
                        "暂无榜单数据",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                    )
                }
                else -> {
                    val gridState = rememberLazyGridState()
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
                        columns = GridCells.Fixed(if (isTablet) 2 else 1),
                        contentPadding = PaddingValues(
                            start = CmSpace.md,
                            end = CmSpace.md,
                            top = 6.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items,
                            key = { idx, it -> it.comic?.pathWord ?: it.book?.pathWord ?: "rk_$idx" },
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
                            val cardShape = RoundedCornerShape(if (isPodium) 20.dp else CmRadius.md)

                            Surface(
                                shape = cardShape,
                                color = if (rank == 1) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isPodium) 1.dp else 0.5.dp,
                                    color = if (isPodium) podiumAccent.copy(alpha = 0.55f) else cm.cardBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .cmPressable(pressedScale = 0.985f) {
                                        if (comic != null) {
                                            scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                        } else if (book != null) {
                                            navigator.push(NovelDetailScreen(book.pathWord, book.name, book.cover))
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isPodium) 12.dp else 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    // Expressive Italic Rank Number
                                    Text(
                                        text = if (rank < 10) "0$rank" else "$rank",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = if (isPodium) 26.sp else 20.sp,
                                            fontWeight = FontWeight.Black,
                                            fontStyle = FontStyle.Italic,
                                        ),
                                        color = if (isPodium) {
                                            podiumAccent
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        },
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(36.dp),
                                    )

                                    AsyncImage(
                                        model = cover,
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(if (isPodium) 74.dp else 62.dp)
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
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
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
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = formatPopularCount(pop),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = cm.flame,
                                                )
                                            }
                                            if (item.riseSort != 0) {
                                                CopyMangaRankTrendBadge(riseSort = item.riseSort)
                                            }
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            color = if (isPodium) podiumAccent else MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape),
                                        )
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
}

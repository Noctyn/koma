package app.copymanga.client.ui.discover

import app.copymanga.core.design.CmSize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.collectAsState as prefCollectAsState
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmCoverGridSkeleton
import androidx.compose.foundation.layout.navigationBarsPadding
import app.copymanga.core.design.CmGlassTopBar
import app.copymanga.core.design.CmIconButton
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmLazyListPaginationEffect
import app.copymanga.core.design.CmListSkeleton
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CopyMangaListItemCard
import app.copymanga.core.design.CopyMangaViewModeToggleButton
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmIsDark
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BookSummaryDto
import app.copymanga.core.network.dto.CartoonSummaryDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.PortraitSummaryDto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.CmCenteredPane

enum class CopyMangaSearchCategory(val label: String) {
    COMIC("漫画"),
    NOVEL("轻小说"),
    CARTOON("动画"),
    PORTRAIT("写真"),
}

private data class CmSearchResultItem(
    val id: String,
    val title: String,
    val coverUrl: String,
    val subtitle: String?,
    val badge: String?,
    val badgeIsHeat: Boolean = false,
    val isComic: Boolean,
    val sharedKey: String?,
    val onClick: () -> Unit,
)

class CopyMangaSearchScreen(
    private val initialQuery: String = "",
    private val initialCategory: CopyMangaSearchCategory = CopyMangaSearchCategory.COMIC,
) : Screen() {

    @OptIn(
        ExperimentalLayoutApi::class,
        ExperimentalMaterial3Api::class,
        ExperimentalFoundationApi::class,
    )
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusRequester = remember { FocusRequester() }
        val copyMangaPrefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by copyMangaPrefs.hideMediaHub().prefCollectAsState()
        val hideNovel by copyMangaPrefs.hideNovel().prefCollectAsState()
        val hideCartoon by copyMangaPrefs.hideCartoon().prefCollectAsState()
        val hidePortrait by copyMangaPrefs.hidePortrait().prefCollectAsState()
        val visibleCategories = remember(hideMediaHub, hideNovel, hideCartoon, hidePortrait) {
            buildList {
                add(CopyMangaSearchCategory.COMIC)
                if (!hideMediaHub && !hideNovel) add(CopyMangaSearchCategory.NOVEL)
                if (!hideMediaHub && !hideCartoon) add(CopyMangaSearchCategory.CARTOON)
                if (!hideMediaHub && !hidePortrait) add(CopyMangaSearchCategory.PORTRAIT)
            }
        }
        val resolvedInitialCategory = if (initialCategory in visibleCategories) {
            initialCategory
        } else {
            CopyMangaSearchCategory.COMIC
        }
        val screenModel = rememberScreenModel(tag = "search-$initialQuery-${resolvedInitialCategory.name}") {
            CopyMangaSearchScreenModel(initialQuery, resolvedInitialCategory)
        }
        val state by screenModel.state.collectAsState()
        val screenKey = key
        val saveableStateHolder = rememberSaveableStateHolder()

        LaunchedEffect(visibleCategories, state.category) {
            if (state.category !in visibleCategories) {
                screenModel.selectCategory(CopyMangaSearchCategory.COMIC)
            }
        }

        // Auto-focus only on very first entry with empty initialQuery; never re-pop when returning from detail.
        var autoFocusConsumed by rememberSaveable("search-autofocus-$initialQuery") {
            mutableStateOf(false)
        }
        LaunchedEffect(Unit) {
            if (!autoFocusConsumed && initialQuery.isBlank()) {
                autoFocusConsumed = true
                runCatching { focusRequester.requestFocus() }
            }
        }

        var isListMode by rememberSaveable("search-list-mode") { mutableStateOf(false) }

        val qTypes = listOf("" to "全部", "name" to "按名称", "author" to "按作者", "local" to "按汉化组")
        val cm = MaterialTheme.cm
        val searchPlaceholder = if (hideMediaHub) "搜索漫画、作者、汉化组…" else "搜索漫画、作者或作品…"

        LaunchedEffect(state.error) {
            val err = state.error
            if (err != null && state.currentResultSize() > 0) {
                feedback.show("搜索失败：$err")
            }
        }

        val fieldBg = if (MaterialTheme.cmIsDark) {
            MaterialTheme.colorScheme.background.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
        }
        val fieldBorder = if (MaterialTheme.cmIsDark) Color.Transparent else cm.cardBorder
        val searchHazeState = remember { HazeState() }
        var topBarHeight by remember { mutableStateOf(112.dp) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            CmCenteredPane(
                maxWidth = 960.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = searchHazeState)
                    .padding(top = topBarHeight)
                    .navigationBarsPadding(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (state.category == CopyMangaSearchCategory.COMIC) {
                        FlowRow(
                            modifier = Modifier
                                .padding(horizontal = windowLayout.horizontalPadding)
                                .padding(top = 8.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            qTypes.forEach { (key, label) ->
                                CmChip(
                                    label = label,
                                    selected = state.qType == key,
                                    onClick = { screenModel.selectQType(key) },
                                )
                            }
                        }
                    }

                    if (state.hasSearched) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = windowLayout.horizontalPadding)
                                .padding(top = 8.dp, bottom = 8.dp)
                                .heightIn(min = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val countText = when {
                                state.isLoading && state.currentResultSize() == 0 -> "正在搜索…"
                                state.error != null && state.currentResultSize() == 0 -> "加载失败"
                                else -> "共 ${state.total} 条${state.category.label}结果"
                            }
                            Text(
                                text = "「${state.lastSearchedQuery}」 · $countText",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            CopyMangaViewModeToggleButton(
                                isListMode = isListMode,
                                onToggle = { isListMode = !isListMode },
                            )
                        }

                        if (state.isQueryDirty && state.query.isNotBlank()) {
                            val dirtyKeyword = state.query.trim().take(24)
                            Surface(
                                shape = RoundedCornerShape(CmRadius.md),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = windowLayout.horizontalPadding)
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(CmRadius.md))
                                    .cmPressable(onClick = {
                                        keyboardController?.hide()
                                        screenModel.search(reset = true)
                                    }),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 40.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "搜索「$dirtyKeyword」",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "点击更新",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    if (!state.hasSearched) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = windowLayout.horizontalPadding,
                                end = windowLayout.horizontalPadding,
                                top = 14.dp,
                                bottom = 20.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            if (state.history.isNotEmpty()) {
                                item(key = "search_history_block") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = "最近搜索",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                )
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(CmRadius.sm))
                                                    .cmPressable(onClick = {
                                                        val snapshot = state.history
                                                        screenModel.clearHistory()
                                                        feedback.show(
                                                            message = "已清空搜索历史",
                                                            actionLabel = "撤销",
                                                            onAction = { screenModel.restoreHistory(snapshot) },
                                                        )
                                                    })
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "清空全部搜索历史（可撤销）",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "清空",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            state.history.forEach { term ->
                                                SearchKeywordTag(
                                                    label = term,
                                                    onClick = {
                                                        keyboardController?.hide()
                                                        screenModel.onQueryChange(term)
                                                        screenModel.search(reset = true)
                                                    },
                                                    onRemove = { screenModel.removeHistoryItem(term) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.hotKeywords.isNotEmpty()) {
                                item(key = "search_hot_block") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = cm.flame,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "热门搜索",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "日榜热词 · 点击即搜",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            state.hotKeywords.forEach { term ->
                                                SearchKeywordTag(
                                                    label = term,
                                                    onClick = {
                                                        keyboardController?.hide()
                                                        screenModel.onQueryChange(term)
                                                        screenModel.search(reset = true)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.history.isEmpty() && state.hotKeywords.isEmpty()) {
                                item(key = "search_initial_empty_hint") {
                                    CopyMangaEmptyView(
                                        message = if (hideMediaHub) {
                                            "输入作品名、作者或汉化组开始搜索"
                                        } else {
                                            "输入作品名、作者开始搜索"
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 32.dp),
                                    )
                                }
                            }
                        }
                        return@Column
                    }

                // Hoisted grid/list states inside SaveableStateProvider per category so switching tabs restores position.
                saveableStateHolder.SaveableStateProvider(key = "search-cat-${state.category.name}") {
                    when {
                        state.isLoading && state.currentResultSize() == 0 -> {
                            if (isListMode) {
                                CmListSkeleton(
                                    horizontalPadding = windowLayout.horizontalPadding,
                                    modifier = Modifier.fillMaxSize().padding(top = 12.dp),
                                )
                            } else {
                                CmCoverGridSkeleton(
                                    horizontalPadding = windowLayout.horizontalPadding,
                                    topPadding = 12.dp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        state.error != null && state.currentResultSize() == 0 -> {
                            PullToRefreshBox(
                                isRefreshing = state.isRefreshing,
                                onRefresh = { screenModel.search(reset = true, refreshing = true) },
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                CopyMangaErrorView(
                                    message = state.error.orEmpty(),
                                    onRetry = { screenModel.search(reset = true) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        else -> {
                            val normalizedItems: List<CmSearchResultItem> = remember(
                                state.category,
                                state.comics,
                                state.books,
                                state.cartoons,
                                state.portraits,
                                screenKey,
                            ) {
                                when (state.category) {
                                    CopyMangaSearchCategory.COMIC -> state.comics.map { comic ->
                                        val pw = comic.pathWord.ifBlank { comic.name }
                                        val shared = "$screenKey:search:${comic.pathWord}"
                                        CmSearchResultItem(
                                            id = pw,
                                            title = comic.name,
                                            coverUrl = comic.cover,
                                            subtitle = comic.displayAuthor().ifBlank { null },
                                            badge = comic.popular.takeIf { it > 0 }?.let { formatPopularCount(it) },
                                            badgeIsHeat = true,
                                            isComic = true,
                                            sharedKey = shared,
                                            onClick = {
                                                scope.launch {
                                                    CopyMangaNavigator.openComic(
                                                        navigator = navigator,
                                                        comic = comic,
                                                        coverTransitionKey = shared,
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    CopyMangaSearchCategory.NOVEL -> state.books.map { book ->
                                        CmSearchResultItem(
                                            id = book.pathWord.ifBlank { book.name },
                                            title = book.name,
                                            coverUrl = book.cover,
                                            subtitle = book.author.firstOrNull()?.name,
                                            badge = book.popular.takeIf { it > 0 }?.let { formatPopularCount(it) },
                                            badgeIsHeat = true,
                                            isComic = false,
                                            sharedKey = null,
                                            onClick = { navigator.pushOnce(NovelDetailScreen(book.pathWord, book.name, book.cover)) },
                                        )
                                    }
                                    CopyMangaSearchCategory.CARTOON -> state.cartoons.map { cartoon ->
                                        CmSearchResultItem(
                                            id = cartoon.pathWord.ifBlank { cartoon.name },
                                            title = cartoon.name,
                                            coverUrl = cartoon.cover,
                                            subtitle = cartoon.category?.display,
                                            badge = cartoon.years.takeIf(String::isNotBlank),
                                            isComic = false,
                                            sharedKey = null,
                                            onClick = {
                                                navigator.pushOnce(
                                                    CartoonDetailScreen(cartoon.pathWord, cartoon.name, cartoon.cover),
                                                )
                                            },
                                        )
                                    }
                                    CopyMangaSearchCategory.PORTRAIT -> state.portraits.map { post ->
                                        val pw = post.resolvedPathWord()
                                        CmSearchResultItem(
                                            id = pw.ifBlank { post.name },
                                            title = post.name,
                                            coverUrl = post.cover,
                                            subtitle = post.mannequins.firstOrNull()?.name,
                                            badge = if (post.count > 0) "${post.count}P" else null,
                                            isComic = false,
                                            sharedKey = null,
                                            onClick = {
                                                navigator.pushOnce(PortraitDetailScreen(pw, post.name, post.cover))
                                            },
                                        )
                                    }
                                }
                            }

                            if (normalizedItems.isEmpty() && !state.isLoading) {
                                PullToRefreshBox(
                                    isRefreshing = state.isRefreshing,
                                    onRefresh = { screenModel.search(reset = true, refreshing = true) },
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    CopyMangaEmptyView(
                                        message = "未找到相关${state.category.label}",
                                        actionLabel = if (state.query.isNotBlank()) "清空并重新输入" else null,
                                        onAction = if (state.query.isNotBlank()) ({ screenModel.clearQuery() }) else null,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            } else {
                                SearchResultsContent(
                                    items = normalizedItems,
                                    isListMode = isListMode,
                                    lastSearchedQuery = state.lastSearchedQuery,
                                    isLoading = state.isLoading,
                                    isRefreshing = state.isRefreshing,
                                    hasMore = state.hasMore,
                                    paginationError = state.paginationError,
                                    reducedMotion = reducedMotion,
                                    horizontalPadding = windowLayout.horizontalPadding,
                                    gridSpacing = windowLayout.gridSpacing,
                                    onLoadMore = { screenModel.search(reset = false) },
                                    onRefresh = { screenModel.search(reset = true, refreshing = true) },
                                )
                            }
                        }
                    }
                }
                }
            }

            CmGlassTopBar(
                hazeState = searchHazeState,
                onHeightChanged = { if (it > 0.dp) topBarHeight = it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                CmCenteredPane(maxWidth = 960.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = windowLayout.horizontalPadding)
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CmIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                onClick = { navigator.pop() },
                                visualSize = 38.dp,
                            )
                            val fieldInteraction = remember { MutableInteractionSource() }
                            val fieldFocused by fieldInteraction.collectIsFocusedAsState()
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = CircleShape,
                                color = fieldBg,
                                border = BorderStroke(
                                    width = if (fieldFocused) 1.2.dp else 0.5.dp,
                                    color = when {
                                        fieldFocused -> MaterialTheme.colorScheme.primary
                                        else -> fieldBorder
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 4.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .cmPressable(
                                                enabled = state.query.isNotBlank(),
                                                onClick = {
                                                    keyboardController?.hide()
                                                    screenModel.search(reset = true)
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "开始搜索",
                                            tint = if (fieldFocused || state.query.isNotBlank()) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (state.query.isEmpty()) {
                                            Text(
                                                text = searchPlaceholder,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        BasicTextField(
                                            value = state.query,
                                            onValueChange = screenModel::onQueryChange,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(focusRequester),
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            interactionSource = fieldInteraction,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = {
                                                    keyboardController?.hide()
                                                    screenModel.search(reset = true)
                                                },
                                            ),
                                        )
                                    }
                                    if (state.query.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .cmPressable(onClick = screenModel::clearQuery),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "清空搜索词并返回历史",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.width(10.dp))
                                    }
                                }
                            }
                            val canSearch = state.query.isNotBlank()
                            CmIconButton(
                                icon = Icons.Rounded.Search,
                                contentDescription = "开始搜索",
                                enabled = canSearch,
                                onClick = {
                                    keyboardController?.hide()
                                    screenModel.search(reset = true)
                                },
                                visualSize = 38.dp,
                                iconSize = 20.dp,
                                containerColor = if (canSearch) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                tint = if (canSearch) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                },
                            )
                        }

                        if (visibleCategories.size > 1) {
                            val selectedVisibleIndex = visibleCategories.indexOf(state.category).coerceAtLeast(0)
                            CmSegmentedTabs(
                                tabs = visibleCategories.map { it.label },
                                selectedIndex = selectedVisibleIndex,
                                onSelect = { screenModel.selectCategory(visibleCategories[it]) },
                                modifier = Modifier
                                    .padding(horizontal = windowLayout.horizontalPadding)
                                    .padding(top = 8.dp)
                                    .widthIn(max = 440.dp)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchKeywordTag(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
) {
    val shape = CircleShape
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.widthIn(max = 220.dp),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 34.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(shape)
                    .cmPressable(onClick = onClick)
                    .padding(
                        start = 12.dp,
                        top = 7.dp,
                        bottom = 7.dp,
                        end = if (onRemove != null) 2.dp else 12.dp,
                    ),
            )
            if (onRemove != null) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .cmPressable(onClick = onRemove),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "删除搜索记录 $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SearchResultsContent(
    items: List<CmSearchResultItem>,
    isListMode: Boolean,
    lastSearchedQuery: String,
    isLoading: Boolean,
    isRefreshing: Boolean,
    hasMore: Boolean,
    paginationError: String?,
    reducedMotion: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    gridSpacing: androidx.compose.ui.unit.Dp,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var previousSearchedQuery by rememberSaveable {
        mutableStateOf(lastSearchedQuery)
    }

    LaunchedEffect(lastSearchedQuery, isListMode) {
        if (previousSearchedQuery != lastSearchedQuery) {
            previousSearchedQuery = lastSearchedQuery
            if (isListMode) {
                if (reducedMotion) listState.scrollToItem(0) else listState.animateScrollToItem(0)
            } else {
                if (reducedMotion) gridState.scrollToItem(0) else gridState.animateScrollToItem(0)
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (isListMode) {
            CmLazyListPaginationEffect(
                listState = listState,
                hasMore = hasMore,
                isLoading = isLoading,
                hasError = paginationError != null,
                onLoadMore = onLoadMore,
            )
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 4.dp,
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(
                    items,
                    key = { idx, it -> it.id.ifBlank { "srl_$idx" } },
                    contentType = { _, _ -> "search_row" },
                ) { _, item ->
                    CopyMangaListItemCard(
                        title = item.title,
                        coverUrl = item.coverUrl,
                        subtitle = item.subtitle,
                        badge = item.badge,
                        onClick = item.onClick,
                        modifier = Modifier.animateItem(
                            cmItemFadeSpec(reducedMotion),
                            cmItemPlacementSpec(reducedMotion),
                            cmItemFadeSpec(reducedMotion),
                        ),
                    )
                }
                if (isLoading || paginationError != null) {
                    item(key = "search_list_footer") {
                        CmPaginationFooter(
                            isLoading = isLoading,
                            error = paginationError,
                            onRetry = onLoadMore,
                        )
                    }
                }
            }
        } else {
            CmLazyGridPaginationEffect(
                gridState = gridState,
                hasMore = hasMore,
                isLoading = isLoading,
                hasError = paginationError != null,
                onLoadMore = onLoadMore,
            )
            LazyVerticalGrid(
                state = gridState,
                columns = CmCoverGridCells(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 4.dp,
                    bottom = 16.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(
                    items,
                    key = { idx, it -> it.id.ifBlank { "srg_$idx" } },
                    contentType = { _, _ -> "search_cover" },
                ) { _, item ->
                    CopyMangaCoverCard(
                        title = item.title,
                        coverUrl = item.coverUrl,
                        subtitle = item.subtitle,
                        badge = item.badge,
                        badgeIcon = if (item.badgeIsHeat && !item.badge.isNullOrBlank()) {
                            Icons.Rounded.LocalFireDepartment
                        } else {
                            null
                        },
                        coverSharedElementKey = if (item.isComic) item.sharedKey else null,
                        onClick = item.onClick,
                        modifier = Modifier.animateItem(
                            cmItemFadeSpec(reducedMotion),
                            cmItemPlacementSpec(reducedMotion),
                            cmItemFadeSpec(reducedMotion),
                        ),
                    )
                }
                if (isLoading || paginationError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "search_grid_footer") {
                        CmPaginationFooter(
                            isLoading = isLoading,
                            error = paginationError,
                            onRetry = onLoadMore,
                        )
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
        history = decodeHistoryOrder(
            raw = preferences.searchHistoryOrdered().get(),
            legacySet = preferences.searchHistory().get(),
        ),
    ),
) {
    private var searchJob: Job? = null

    init {
        if (initialQuery.isNotBlank()) {
            search(reset = true)
        }
        loadHotKeywords()
    }

    private fun loadHotKeywords() {
        screenModelScope.launch {
            runCatching {
                apiService.getRanks(dateType = "day", audienceType = "male", type = 1, limit = 12)
            }.onSuccess { res ->
                val terms = res.list
                    .mapNotNull { it.comic?.name?.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(10)
                if (terms.isNotEmpty()) {
                    mutableState.update { it.copy(hotKeywords = terms) }
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        mutableState.update { resolveQueryInputState(it, value) }
    }

    fun clearQuery() {
        searchJob?.cancel()
        searchJob = null
        mutableState.update { resolveClearQueryState(it) }
    }

    fun selectCategory(cat: CopyMangaSearchCategory) {
        if (state.value.category == cat) return
        searchJob?.cancel()
        mutableState.update {
            it.copy(
                category = cat,
                error = null,
                paginationError = null,
                isLoading = false,
                isRefreshing = false,
                isQueryDirty = it.query.trim() != it.lastSearchedQuery,
            )
        }
        if (state.value.query.isNotBlank()) {
            search(reset = true)
        }
    }

    fun selectQType(qType: String) {
        if (state.value.qType == qType) return
        searchJob?.cancel()
        mutableState.update {
            it.copy(qType = qType, error = null, paginationError = null, isLoading = false, isRefreshing = false)
        }
        if (state.value.query.isNotBlank()) {
            search(reset = true)
        }
    }

    fun removeHistoryItem(term: String) {
        val next = removeHistoryTerm(state.value.history, term)
        if (next == state.value.history) return
        saveOrderedHistory(preferences, next)
        mutableState.update { it.copy(history = next) }
    }

    fun clearHistory() {
        preferences.searchHistory().set(emptySet())
        preferences.searchHistoryOrdered().set("")
        mutableState.update { it.copy(history = emptyList()) }
    }

    fun restoreHistory(snapshot: List<String>) {
        val restored = snapshot.distinct().take(MAX_HISTORY)
        saveOrderedHistory(preferences, restored)
        mutableState.update { resolveRestoreHistoryState(it, restored) }
    }

    fun search(reset: Boolean, refreshing: Boolean = false) {
        val keyword = state.value.query.trim()
        if (keyword.isBlank()) return
        if (!reset && searchJob?.isActive == true) return
        searchJob?.cancel()

        val targetCategory = state.value.category
        val targetQType = state.value.qType
        val offset = if (reset) 0 else state.value.currentResultSize()
        val updatedHistory = if (reset && !refreshing) {
            val next = (listOf(keyword) + state.value.history.filterNot { it == keyword }).take(MAX_HISTORY)
            saveOrderedHistory(preferences, next)
            next
        } else {
            state.value.history
        }
        mutableState.update { prev ->
            prev.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                hasSearched = true,
                lastSearchedQuery = if (reset) keyword else prev.lastSearchedQuery,
                isQueryDirty = prev.query.trim() != keyword,
                error = if (reset) null else prev.error,
                paginationError = null,
                history = updatedHistory,
                comics = if (reset && !refreshing && targetCategory == CopyMangaSearchCategory.COMIC) emptyList() else prev.comics,
                books = if (reset && !refreshing && targetCategory == CopyMangaSearchCategory.NOVEL) emptyList() else prev.books,
                cartoons = if (reset && !refreshing && targetCategory == CopyMangaSearchCategory.CARTOON) emptyList() else prev.cartoons,
                portraits = if (reset && !refreshing && targetCategory == CopyMangaSearchCategory.PORTRAIT) emptyList() else prev.portraits,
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
                            isRefreshing = false,
                            total = res.total,
                            comics = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                            isQueryDirty = prev.query.trim() != keyword,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if ((reset && !refreshing) || prev.comics.isEmpty()) {
                            prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                        } else {
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = if (refreshing) err.message else prev.error,
                                paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                            )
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
                            isRefreshing = false,
                            total = res.total,
                            books = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                            isQueryDirty = prev.query.trim() != keyword,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if ((reset && !refreshing) || prev.books.isEmpty()) {
                            prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                        } else {
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = if (refreshing) err.message else prev.error,
                                paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                            )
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
                            isRefreshing = false,
                            total = res.total,
                            cartoons = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                            isQueryDirty = prev.query.trim() != keyword,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if ((reset && !refreshing) || prev.cartoons.isEmpty()) {
                            prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                        } else {
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = if (refreshing) err.message else prev.error,
                                paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                            )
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
                            isRefreshing = false,
                            total = res.total,
                            portraits = merged,
                            hasMore = merged.size < res.total && res.list.isNotEmpty(),
                            paginationError = null,
                            isQueryDirty = prev.query.trim() != keyword,
                        )
                    }
                }.onFailure { err ->
                    mutableState.update { prev ->
                        if ((reset && !refreshing) || prev.portraits.isEmpty()) {
                            prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                        } else {
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                error = if (refreshing) err.message else prev.error,
                                paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                            )
                        }
                    }
                }
            }
        }
    }

    data class State(
        val query: String = "",
        val lastSearchedQuery: String = "",
        val isQueryDirty: Boolean = false,
        val category: CopyMangaSearchCategory = CopyMangaSearchCategory.COMIC,
        val qType: String = "",
        val hasSearched: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val total: Int = 0,
        val hasMore: Boolean = false,
        val history: List<String> = emptyList(),
        val hotKeywords: List<String> = emptyList(),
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
        private const val MAX_HISTORY = 15

        private fun saveOrderedHistory(preferences: CopyMangaPreferences, items: List<String>) {
            preferences.searchHistoryOrdered().set(encodeHistoryOrder(items))
            preferences.searchHistory().set(items.toSet())
        }
    }
}

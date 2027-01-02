package app.copymanga.client.ui.profile

import androidx.compose.runtime.collectAsState
import app.copymanga.client.util.collectAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BrowseBookItemDto
import app.copymanga.core.network.dto.BrowseCartoonItemDto
import app.copymanga.core.network.dto.BrowseComicItemDto
import app.copymanga.core.network.dto.BrowsePostItemDto
import app.copymanga.core.network.dto.CollectBookItemDto
import app.copymanga.core.network.dto.CollectCartoonItemDto
import app.copymanga.core.network.dto.CollectComicItemDto
import app.copymanga.core.network.dto.CollectPostItemDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CloudBookshelfScreen(
    private val isHistoryMode: Boolean = false,
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = app.copymanga.core.design.LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
        val copyMangaPrefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by copyMangaPrefs.hideMediaHub().collectAsState()
        val screenModel = rememberScreenModel(tag = "cloud-$isHistoryMode") {
            CloudBookshelfScreenModel(isHistoryMode)
        }
        val state by screenModel.state.collectAsState()
        LaunchedEffect(hideMediaHub) {
            if (hideMediaHub && state.tabIndex != 0) {
                screenModel.selectTab(0)
            }
        }
        var pendingRemove by remember { mutableStateOf<Pair<String, String>?>(null) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        val tabs = listOf("漫画", "轻小说", "动画", "写真")
        val orderings = listOf(
            "-datetime_updated" to "最近更新",
            "-datetime_modifier" to "最近阅读",
            "-datetime_created" to "收藏时间",
        )
        val baseTitle = if (isHistoryMode) "云端浏览历史" else "云端书架"

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.total > 0) "$baseTitle (${state.total})" else baseTitle,
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        if (state.isLoggedIn) {
                            IconButton(onClick = { screenModel.load(reset = true, refreshing = true) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "刷新云端列表")
                            }
                        }
                        if (!isHistoryMode && state.tabIndex == 0 && state.collectComics.isNotEmpty()) {
                            IconButton(
                                enabled = !state.isSyncing,
                                onClick = {
                                    screenModel.syncComicsToLocalLibrary { msg -> feedback.show(msg) }
                                },
                            ) {
                                if (state.isSyncing) {
                                    CmLoading(size = 20.dp)
                                } else {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = "同步到本地书架")
                                }
                            }
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (!hideMediaHub) {
                    CmSegmentedTabs(
                        tabs = tabs,
                        selectedIndex = state.tabIndex,
                        onSelect = screenModel::selectTab,
                        modifier = Modifier.padding(horizontal = windowLayout.horizontalPadding, vertical = 6.dp),
                    )
                }

                if (state.isLoggedIn) {
                    OutlinedTextField(
                        value = state.keyword,
                        onValueChange = screenModel::onKeywordChange,
                        placeholder = { Text("过滤书名或作者…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.keyword.isNotEmpty()) {
                                CmIconButton(
                                    icon = Icons.Rounded.Clear,
                                    contentDescription = "清空过滤关键词",
                                    onClick = { screenModel.onKeywordChange("") },
                                    visualSize = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = Color.Transparent,
                                )
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 6.dp),
                    )
                }

                if (!isHistoryMode && state.tabIndex < 3 && state.isLoggedIn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        orderings.forEach { (key, label) ->
                            CmChip(
                                label = label,
                                selected = state.ordering == key,
                                onClick = { screenModel.setOrdering(key) },
                            )
                        }
                    }
                }

                val q = state.keyword.trim().lowercase()

                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { screenModel.load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    when {
                        !state.isLoggedIn -> {
                            CopyMangaEmptyView(
                                title = "登录拷贝漫画账号",
                                message = if (hideMediaHub) {
                                    "登录后即可同步与查看云端漫画记录"
                                } else {
                                    "登录后即可同步与查看四类云端记录"
                                },
                                icon = Icons.Rounded.AccountCircle,
                                actionLabel = "前往登录",
                                onAction = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        state.isLoading && state.currentListSize() == 0 -> {
                            CmCoverGridSkeleton(
                                rows = 4,
                                horizontalPadding = windowLayout.horizontalPadding,
                                topPadding = windowLayout.horizontalPadding,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        state.error != null && state.currentListSize() == 0 -> {
                            CopyMangaErrorView(
                                message = state.error.orEmpty(),
                                onRetry = { screenModel.load(reset = true) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        else -> {
                            key(state.tabIndex) {
                                val gridState = rememberLazyGridState()
                                CmLazyGridPaginationEffect(
                                    gridState = gridState,
                                    hasMore = state.hasMore,
                                    isLoading = state.isLoading,
                                    hasError = state.paginationError != null,
                                    onLoadMore = { screenModel.load(reset = false) },
                                )

                                when (state.tabIndex) {
                                    0 -> {
                                        val list = (
                                            if (isHistoryMode) {
                                                state.browseComics.mapNotNull { b -> b.comic?.let { it to b.lastChapterName } }
                                            } else {
                                                state.collectComics.mapNotNull { c -> c.comic?.let { it to c.lastBrowse?.lastBrowseName } }
                                            }
                                            )
                                            .distinctBy { (comic, _) -> comic.pathWord.ifBlank { comic.uuid } }
                                            .filter { (comic, _) ->
                                                q.isBlank() ||
                                                    comic.name.lowercase().contains(q) ||
                                                    comic.displayAuthor().lowercase().contains(q)
                                            }
                                        if (list.isEmpty()) {
                                            CopyMangaEmptyView(
                                                if (q.isNotBlank()) "没有匹配「${state.keyword.trim()}」的云端漫画" else if (isHistoryMode) "暂无云端漫画浏览记录" else "云端漫画书架为空",
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            LazyVerticalGrid(
                                                state = gridState,
                                                columns = CmCoverGridCells(),
                                                contentPadding = PaddingValues(
                                                    horizontal = windowLayout.horizontalPadding,
                                                    vertical = CmSpace.sm,
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                verticalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                itemsIndexed(
                                                    items = list,
                                                    key = { _, (comic, _) -> comic.pathWord.ifBlank { comic.uuid } },
                                                    contentType = { _, _ -> "cloud_comic_card" },
                                                ) { _, (comic, progressText) ->
                                                    Box(
                                                        modifier = Modifier.animateItem(
                                                            cmItemFadeSpec(reducedMotion),
                                                            cmItemPlacementSpec(reducedMotion),
                                                            cmItemFadeSpec(reducedMotion),
                                                        ),
                                                    ) {
                                                        CopyMangaCoverCard(
                                                            title = comic.name,
                                                            coverUrl = comic.cover,
                                                            subtitle = progressText?.takeIf(String::isNotBlank)
                                                                ?: comic.displayAuthor().ifBlank { null },
                                                            onClick = {
                                                                scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                                            },
                                                        )
                                                        if (!isHistoryMode && comic.uuid.isNotBlank()) {
                                                            CmIconButton(
                                                                icon = Icons.Rounded.DeleteOutline,
                                                                contentDescription = "将《${comic.name}》移出云端书架",
                                                                onClick = { pendingRemove = comic.uuid to comic.name },
                                                                visualSize = 30.dp,
                                                                iconSize = 17.dp,
                                                                tint = Color.White,
                                                                containerColor = Color.Black.copy(alpha = 0.56f),
                                                                modifier = Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .padding(4.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                                                    CmPaginationFooter(
                                                        isLoading = state.isLoading && state.currentListSize() > 0,
                                                        error = state.paginationError,
                                                        onRetry = { screenModel.load(reset = false) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    1 -> {
                                        val list = (
                                            if (isHistoryMode) {
                                                state.browseBooks.mapNotNull { b -> b.book?.let { it to b.lastChapterName } }
                                            } else {
                                                state.collectBooks.mapNotNull { c -> c.book?.let { it to c.lastBrowse?.lastBrowseName } }
                                            }
                                            )
                                            .distinctBy { (book, _) -> book.pathWord.ifBlank { book.uuid } }
                                            .filter { (book, _) ->
                                                q.isBlank() || book.name.lowercase().contains(q)
                                            }
                                        if (list.isEmpty()) {
                                            CopyMangaEmptyView(
                                                if (isHistoryMode) "暂无轻小说浏览记录" else "轻小说云端书架为空",
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            LazyVerticalGrid(
                                                state = gridState,
                                                columns = CmCoverGridCells(),
                                                contentPadding = PaddingValues(
                                                    horizontal = windowLayout.horizontalPadding,
                                                    vertical = CmSpace.sm,
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                verticalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                itemsIndexed(
                                                    items = list,
                                                    key = { _, (book, _) -> book.pathWord.ifBlank { book.uuid } },
                                                    contentType = { _, _ -> "cloud_book_card" },
                                                ) { _, (book, progressText) ->
                                                    CopyMangaCoverCard(
                                                        title = book.name,
                                                        coverUrl = book.cover,
                                                        subtitle = progressText?.takeIf(String::isNotBlank),
                                                        modifier = Modifier.animateItem(
                                                            cmItemFadeSpec(reducedMotion),
                                                            cmItemPlacementSpec(reducedMotion),
                                                            cmItemFadeSpec(reducedMotion),
                                                        ),
                                                        onClick = {
                                                            navigator.pushOnce(NovelDetailScreen(book.pathWord, book.name, book.cover))
                                                        },
                                                    )
                                                }
                                                item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                                                    CmPaginationFooter(
                                                        isLoading = state.isLoading && state.currentListSize() > 0,
                                                        error = state.paginationError,
                                                        onRetry = { screenModel.load(reset = false) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        val list = (
                                            if (isHistoryMode) {
                                                state.browseCartoons.mapNotNull { b -> b.cartoon?.let { it to b.lastChapterName } }
                                            } else {
                                                state.collectCartoons.mapNotNull { c -> c.cartoon?.let { it to c.lastBrowse?.lastBrowseName } }
                                            }
                                            )
                                            .distinctBy { (cartoon, _) -> cartoon.pathWord.ifBlank { cartoon.uuid } }
                                            .filter { (cartoon, _) ->
                                                q.isBlank() || cartoon.name.lowercase().contains(q)
                                            }
                                        if (list.isEmpty()) {
                                            CopyMangaEmptyView(
                                                if (isHistoryMode) "暂无动画观看记录" else "追番云端书架为空",
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            LazyVerticalGrid(
                                                state = gridState,
                                                columns = CmCoverGridCells(),
                                                contentPadding = PaddingValues(
                                                    horizontal = windowLayout.horizontalPadding,
                                                    vertical = CmSpace.sm,
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                verticalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                itemsIndexed(
                                                    items = list,
                                                    key = { _, (cartoon, _) -> cartoon.pathWord.ifBlank { cartoon.uuid } },
                                                    contentType = { _, _ -> "cloud_cartoon_card" },
                                                ) { _, (cartoon, progressText) ->
                                                    CopyMangaCoverCard(
                                                        title = cartoon.name,
                                                        coverUrl = cartoon.cover,
                                                        subtitle = progressText?.takeIf(String::isNotBlank),
                                                        modifier = Modifier.animateItem(
                                                            cmItemFadeSpec(reducedMotion),
                                                            cmItemPlacementSpec(reducedMotion),
                                                            cmItemFadeSpec(reducedMotion),
                                                        ),
                                                        onClick = {
                                                            navigator.pushOnce(
                                                                CartoonDetailScreen(cartoon.pathWord, cartoon.name, cartoon.cover),
                                                            )
                                                        },
                                                    )
                                                }
                                                item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                                                    CmPaginationFooter(
                                                        isLoading = state.isLoading && state.currentListSize() > 0,
                                                        error = state.paginationError,
                                                        onRetry = { screenModel.load(reset = false) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    else -> {
                                        val list = (
                                            if (isHistoryMode) {
                                                state.browsePosts.mapNotNull { it.post }
                                            } else {
                                                state.collectPosts.mapNotNull { it.post }
                                            }
                                            )
                                            .distinctBy { it.resolvedPathWord() }
                                            .filter { post ->
                                                q.isBlank() || post.name.lowercase().contains(q)
                                            }
                                        if (list.isEmpty()) {
                                            CopyMangaEmptyView(
                                                if (isHistoryMode) "暂无写真浏览记录" else "写真云端书架为空",
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            LazyVerticalGrid(
                                                state = gridState,
                                                columns = CmCoverGridCells(),
                                                contentPadding = PaddingValues(
                                                    horizontal = windowLayout.horizontalPadding,
                                                    vertical = CmSpace.sm,
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                verticalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                itemsIndexed(
                                                    items = list,
                                                    key = { _, post -> post.resolvedPathWord() },
                                                    contentType = { _, _ -> "cloud_portrait_card" },
                                                ) { _, post ->
                                                    CopyMangaCoverCard(
                                                        title = post.name,
                                                        coverUrl = post.cover,
                                                        modifier = Modifier.animateItem(
                                                            cmItemFadeSpec(reducedMotion),
                                                            cmItemPlacementSpec(reducedMotion),
                                                            cmItemFadeSpec(reducedMotion),
                                                        ),
                                                        onClick = {
                                                            navigator.pushOnce(
                                                                PortraitDetailScreen(post.resolvedPathWord(), post.name, post.cover),
                                                            )
                                                        },
                                                    )
                                                }
                                                item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                                                    CmPaginationFooter(
                                                        isLoading = state.isLoading && state.currentListSize() > 0,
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
            }
        }

        pendingRemove?.let { (uuid, name) ->
            CmConfirmDialog(
                title = "移出云端书架",
                text = "确定要将《$name》从拷贝漫画云端书架移除吗？",
                confirmText = "移除",
                onConfirm = {
                    pendingRemove = null
                    screenModel.removeComicFromCloud(uuid) { msg -> feedback.show(msg) }
                },
                onDismiss = { pendingRemove = null },
            )
        }
    }
}

class CloudBookshelfScreenModel(
    private val isHistoryMode: Boolean,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val bookshelfRepository: BookshelfRepository = koinGet(),
) : StateScreenModel<CloudBookshelfScreenModel.State>(
    State(isHistoryMode = isHistoryMode, isLoggedIn = preferences.isLoggedIn()),
) {

    private var loadJob: Job? = null
    private var loadGeneration = 0

    init {
        if (preferences.isLoggedIn()) load(reset = true)
        screenModelScope.launch {
            preferences.token().changes().collect { token ->
                val loggedIn = token.isNotBlank()
                if (loggedIn != state.value.isLoggedIn) {
                    mutableState.update { it.copy(isLoggedIn = loggedIn) }
                    if (loggedIn) {
                        load(reset = true)
                    } else {
                        loadJob?.cancel()
                        mutableState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = 0,
                                nextOffset = 0,
                                hasMore = false,
                                error = null,
                                paginationError = null,
                                collectComics = emptyList(),
                                collectBooks = emptyList(),
                                collectCartoons = emptyList(),
                                collectPosts = emptyList(),
                                browseComics = emptyList(),
                                browseBooks = emptyList(),
                                browseCartoons = emptyList(),
                                browsePosts = emptyList(),
                            )
                        }
                    }
                }
            }
        }
    }

    fun onKeywordChange(value: String) {
        mutableState.update { it.copy(keyword = value) }
    }

    fun selectTab(idx: Int) {
        if (state.value.tabIndex == idx) return
        loadJob?.cancel()
        loadGeneration++
        mutableState.update {
            it.copy(
                tabIndex = idx,
                total = 0,
                nextOffset = 0,
                hasMore = false,
                error = null,
                paginationError = null,
                isRefreshing = false,
                isLoading = false,
            )
        }
        if (preferences.isLoggedIn()) {
            val hasCache = state.value.currentListSize() > 0
            load(reset = true, refreshing = hasCache)
        }
    }

    fun setOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        loadJob?.cancel()
        loadGeneration++
        mutableState.update {
            it.copy(
                ordering = ordering,
                nextOffset = 0,
                error = null,
                paginationError = null,
            )
        }
        if (preferences.isLoggedIn()) {
            val hasCache = state.value.currentListSize() > 0
            load(reset = true, refreshing = hasCache)
        }
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        val loggedIn = preferences.isLoggedIn()
        mutableState.update { it.copy(isLoggedIn = loggedIn) }
        if (!loggedIn) return
        if (reset) {
            loadJob?.cancel()
        } else if (loadJob?.isActive == true) {
            return
        }
        val generation = if (reset) ++loadGeneration else loadGeneration
        val tabIndex = state.value.tabIndex
        val ordering = state.value.ordering
        val offset = if (reset) 0 else state.value.nextOffset
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = true,
                    isRefreshing = if (refreshing && reset) true else it.isRefreshing,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    nextOffset = if (reset) 0 else it.nextOffset,
                )
            }
            try {
                when (tabIndex) {
                    0 -> if (isHistoryMode) {
                        val res = apiService.getBrowseComics(limit = 50, offset = offset)
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.browseComics + res.list)
                                .distinctBy { item ->
                                    item.comic?.let { c -> c.pathWord.ifBlank { c.uuid } } ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                browseComics = merged,
                            )
                        }
                    } else {
                        val res = apiService.getCollectedComics(
                            ordering = ordering,
                            limit = 50,
                            offset = offset,
                        )
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.collectComics + res.list)
                                .distinctBy { item ->
                                    item.comic?.let { c -> c.pathWord.ifBlank { c.uuid } } ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                collectComics = merged,
                            )
                        }
                    }
                    1 -> if (isHistoryMode) {
                        val res = apiService.getBrowseBooks(limit = 50, offset = offset)
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.browseBooks + res.list)
                                .distinctBy { item ->
                                    item.book?.let { b -> b.pathWord.ifBlank { b.uuid } } ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                browseBooks = merged,
                            )
                        }
                    } else {
                        val res = apiService.getCollectedBooks(
                            ordering = ordering,
                            limit = 50,
                            offset = offset,
                        )
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.collectBooks + res.list)
                                .distinctBy { item ->
                                    item.book?.let { b -> b.pathWord.ifBlank { b.uuid } } ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                collectBooks = merged,
                            )
                        }
                    }
                    2 -> if (isHistoryMode) {
                        val res = apiService.getBrowseCartoons(limit = 50, offset = offset)
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.browseCartoons + res.list)
                                .distinctBy { item ->
                                    item.cartoon?.let { c -> c.pathWord.ifBlank { c.uuid } } ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                browseCartoons = merged,
                            )
                        }
                    } else {
                        val res = apiService.getCollectedCartoons(
                            ordering = ordering,
                            limit = 50,
                            offset = offset,
                        )
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.collectCartoons + res.list)
                                .distinctBy { item ->
                                    item.cartoon?.let { c -> c.pathWord.ifBlank { c.uuid } } ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                collectCartoons = merged,
                            )
                        }
                    }
                    else -> if (isHistoryMode) {
                        val res = apiService.getBrowsePosts(limit = 50, offset = offset)
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.browsePosts + res.list)
                                .distinctBy { item ->
                                    item.post?.resolvedPathWord() ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                browsePosts = merged,
                            )
                        }
                    } else {
                        val res = apiService.getCollectedPosts(limit = 50, offset = offset)
                        mutableState.update { prev ->
                            val merged = (if (reset) res.list else prev.collectPosts + res.list)
                                .distinctBy { item ->
                                    item.post?.resolvedPathWord() ?: item.hashCode().toString()
                                }
                            val newOffset = offset + res.list.size
                            prev.copy(
                                isLoading = false,
                                isRefreshing = false,
                                total = res.total,
                                nextOffset = newOffset,
                                hasMore = newOffset < res.total && res.list.isNotEmpty(),
                                collectPosts = merged,
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if (reset && prev.currentListSize() == 0) {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = err.message ?: "加载失败",
                        )
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            paginationError = if (reset) (err.message ?: "刷新失败") else (err.message ?: "加载更多失败"),
                        )
                    }
                }
            } finally {
                if (generation == loadGeneration && state.value.isRefreshing) {
                    mutableState.update { it.copy(isRefreshing = false) }
                }
            }
        }
    }

    fun removeComicFromCloud(comicUuid: String, onToast: (String) -> Unit) {
        val snapshot = state.value.collectComics
        val prevTotal = state.value.total
        mutableState.update { prev ->
            prev.copy(
                collectComics = prev.collectComics.filterNot { it.comic?.uuid == comicUuid },
                total = (prev.total - 1).coerceAtLeast(0),
            )
        }
        screenModelScope.launch {
            runCatching { apiService.collectComic(comicUuid, isCollect = false) }
                .onSuccess { onToast("已从云端书架移除") }
                .onFailure { err ->
                    mutableState.update { it.copy(collectComics = snapshot, total = prevTotal) }
                    onToast(err.message ?: "移除失败，请重试")
                }
        }
    }

    fun syncComicsToLocalLibrary(onToast: (String) -> Unit) {
        if (state.value.isSyncing) return
        val loaded = state.value.collectComics.mapNotNull { it.comic }
        if (loaded.isEmpty()) return
        val totalExpected = state.value.total
        val ordering = state.value.ordering
        screenModelScope.launch {
            mutableState.update { it.copy(isSyncing = true) }
            try {
                val (added, failed, totalCloud, pageFetchFailed) = withContext(Dispatchers.IO) {
                    val allComics = loaded.toMutableList()
                    val seen = allComics.mapTo(HashSet()) { it.pathWord }
                    var fetchFailed = false
                    if (totalExpected > allComics.size) {
                        var offset = allComics.size
                        while (offset < totalExpected) {
                            val page = runCatching {
                                apiService.getCollectedComics(ordering = ordering, limit = 50, offset = offset)
                            }.onFailure { fetchFailed = true }.getOrNull() ?: break
                            if (page.list.isEmpty()) break
                            page.list.mapNotNull { it.comic }.forEach { comic ->
                                if (seen.add(comic.pathWord)) allComics += comic
                            }
                            offset += page.list.size
                        }
                    }
                    var addedCount = 0
                    var failedCount = 0
                    allComics.forEach { comic ->
                        runCatching {
                            val existing = bookshelfRepository.getItem(MediaType.COMIC, comic.pathWord)
                            val wasFavorite = existing?.favorite == 1L
                            bookshelfRepository.upsertItem(
                                type = MediaType.COMIC,
                                pathWord = comic.pathWord,
                                uuid = comic.uuid,
                                title = comic.name.ifBlank { comic.pathWord },
                                cover = comic.cover,
                                author = comic.displayAuthor(),
                                favorite = true,
                                lastChapterName = comic.lastChapterName.orEmpty(),
                            )
                            if (!wasFavorite) {
                                addedCount++
                            }
                        }.onFailure {
                            failedCount++
                        }
                    }
                    SyncSummary(addedCount, failedCount, allComics.size, fetchFailed)
                }
                when {
                    failed > 0 || pageFetchFailed -> {
                        val suffix = if (pageFetchFailed) "（部分云端分页拉取失败）" else ""
                        onToast("同步完成：新增 $added 部，失败 $failed 部$suffix")
                    }
                    added > 0 -> onToast("已将 $added 部云端漫画同步到本地书架")
                    else -> onToast("云端共 $totalCloud 部漫画均已在本地书架中")
                }
            } finally {
                mutableState.update { it.copy(isSyncing = false) }
            }
        }
    }

    private data class SyncSummary(
        val added: Int,
        val failed: Int,
        val totalCloud: Int,
        val pageFetchFailed: Boolean,
    )

    data class State(
        val isHistoryMode: Boolean = false,
        val isLoggedIn: Boolean = false,
        val tabIndex: Int = 0,
        val ordering: String = "-datetime_updated",
        val keyword: String = "",
        val total: Int = 0,
        val nextOffset: Int = 0,
        val hasMore: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val isSyncing: Boolean = false,
        val collectComics: List<CollectComicItemDto> = emptyList(),
        val collectBooks: List<CollectBookItemDto> = emptyList(),
        val collectCartoons: List<CollectCartoonItemDto> = emptyList(),
        val collectPosts: List<CollectPostItemDto> = emptyList(),
        val browseComics: List<BrowseComicItemDto> = emptyList(),
        val browseBooks: List<BrowseBookItemDto> = emptyList(),
        val browseCartoons: List<BrowseCartoonItemDto> = emptyList(),
        val browsePosts: List<BrowsePostItemDto> = emptyList(),
        val error: String? = null,
        val paginationError: String? = null,
    ) {
        fun currentListSize(): Int = when (tabIndex) {
            0 -> if (isHistoryMode) browseComics.size else collectComics.size
            1 -> if (isHistoryMode) browseBooks.size else collectBooks.size
            2 -> if (isHistoryMode) browseCartoons.size else collectCartoons.size
            else -> if (isHistoryMode) browsePosts.size else collectPosts.size
        }
    }
}

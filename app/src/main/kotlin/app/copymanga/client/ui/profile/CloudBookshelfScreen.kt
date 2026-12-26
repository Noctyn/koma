package app.copymanga.client.ui.profile

import app.copymanga.client.util.adaptiveCardMinWidth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.asState
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BrowseBookItemDto
import app.copymanga.core.network.dto.BrowseCartoonItemDto
import app.copymanga.core.network.dto.BrowseComicItemDto
import app.copymanga.core.network.dto.BrowsePostItemDto
import app.copymanga.core.network.dto.CollectBookItemDto
import app.copymanga.core.network.dto.CollectCartoonItemDto
import app.copymanga.core.network.dto.CollectComicItemDto
import app.copymanga.core.network.dto.CollectPostItemDto
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLazyGridPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.CopyMangaCoverCard
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.util.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.copymanga.client.util.koinGet

class CloudBookshelfScreen(
    private val isHistoryMode: Boolean = false,
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val copyMangaPrefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by remember { copyMangaPrefs.hideMediaHub().asState(scope) }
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
                            IconButton(onClick = { screenModel.load(reset = true) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                            }
                        }
                        if (!isHistoryMode && state.tabIndex == 0 && state.collectComics.isNotEmpty()) {
                            IconButton(
                                enabled = !state.isSyncing,
                                onClick = {
                                    screenModel.syncComicsToLocalLibrary { msg -> context.toast(msg) }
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
                        modifier = Modifier.padding(horizontal = CmSpace.md, vertical = 6.dp),
                    )
                }

                if (state.isLoggedIn) {
                    OutlinedTextField(
                        value = state.keyword,
                        onValueChange = screenModel::onKeywordChange,
                        placeholder = { Text("过滤书名或作者...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.keyword.isNotEmpty()) {
                                IconButton(onClick = { screenModel.onKeywordChange("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = null)
                                }
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = 6.dp),
                    )
                }

                if (!isHistoryMode && state.tabIndex < 3 && state.isLoggedIn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = 4.dp),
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
                            onAction = { navigator.push(CopyMangaAuthScreen()) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    state.isLoading && state.currentListSize() == 0 -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CmLoading()
                        }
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
                                        CopyMangaEmptyView(if (isHistoryMode) "暂无云端漫画浏览记录" else "云端漫画书架为空")
                                    } else {
                                        LazyVerticalGrid(
                                            state = gridState,
                                            columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            itemsIndexed(
                                                items = list,
                                                key = { _, (comic, _) -> comic.pathWord.ifBlank { comic.uuid } },
                                            ) { _, (comic, progressText) ->
                                                Box {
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
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = Color.Black.copy(alpha = 0.62f),
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(6.dp)
                                                                .size(28.dp),
                                                        ) {
                                                            IconButton(
                                                                onClick = { pendingRemove = comic.uuid to comic.name },
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                                    contentDescription = "移除收藏",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(16.dp),
                                                                )
                                                            }
                                                        }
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
                                        CopyMangaEmptyView(if (isHistoryMode) "暂无轻小说浏览记录" else "轻小说云端书架为空")
                                    } else {
                                        LazyVerticalGrid(
                                            state = gridState,
                                            columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            itemsIndexed(
                                                items = list,
                                                key = { _, (book, _) -> book.pathWord.ifBlank { book.uuid } },
                                            ) { _, (book, progressText) ->
                                                CopyMangaCoverCard(
                                                    title = book.name,
                                                    coverUrl = book.cover,
                                                    subtitle = progressText?.takeIf(String::isNotBlank),
                                                    onClick = {
                                                        navigator.push(NovelDetailScreen(book.pathWord, book.name, book.cover))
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
                                        CopyMangaEmptyView(if (isHistoryMode) "暂无动画观看记录" else "追番云端书架为空")
                                    } else {
                                        LazyVerticalGrid(
                                            state = gridState,
                                            columns = GridCells.Adaptive(adaptiveCardMinWidth()),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            itemsIndexed(
                                                items = list,
                                                key = { _, (cartoon, _) -> cartoon.pathWord.ifBlank { cartoon.uuid } },
                                            ) { _, (cartoon, progressText) ->
                                                CopyMangaCoverCard(
                                                    title = cartoon.name,
                                                    coverUrl = cartoon.cover,
                                                    subtitle = progressText?.takeIf(String::isNotBlank),
                                                    onClick = {
                                                        navigator.push(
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
                                        CopyMangaEmptyView(if (isHistoryMode) "暂无写真浏览记录" else "写真云端书架为空")
                                    } else {
                                        LazyVerticalGrid(
                                            state = gridState,
                                            columns = GridCells.Adaptive(adaptiveCardMinWidth(compact = 120.dp, medium = 160.dp, expanded = 176.dp)),
                                            contentPadding = PaddingValues(16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            itemsIndexed(
                                                items = list,
                                                key = { _, post -> post.resolvedPathWord() },
                                            ) { _, post ->
                                                CopyMangaCoverCard(
                                                    title = post.name,
                                                    coverUrl = post.cover,
                                                    onClick = {
                                                        navigator.push(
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

        pendingRemove?.let { (uuid, name) ->
            AlertDialog(
                onDismissRequest = { pendingRemove = null },
                title = { Text("移出云端书架", fontWeight = FontWeight.Bold) },
                text = { Text("确定要将《$name》从拷贝漫画云端书架移除吗？") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingRemove = null
                            screenModel.removeComicFromCloud(uuid) { msg -> context.toast(msg) }
                        },
                    ) {
                        Text("移除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRemove = null }) {
                        Text("取消")
                    }
                },
            )
        }
    }
}

class CloudBookshelfScreenModel(
    private val isHistoryMode: Boolean,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val bookshelfRepository: BookshelfRepository = koinGet(),
) : StateScreenModel<CloudBookshelfScreenModel.State>(State(isLoggedIn = preferences.isLoggedIn())) {

    private var loadJob: Job? = null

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
        mutableState.update {
            it.copy(
                tabIndex = idx,
                total = 0,
                nextOffset = 0,
                hasMore = false,
                error = null,
                paginationError = null,
            )
        }
        if (preferences.isLoggedIn()) load(reset = true)
    }

    fun setOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        loadJob?.cancel()
        mutableState.update {
            it.copy(
                ordering = ordering,
                nextOffset = 0,
                error = null,
                paginationError = null,
            )
        }
        if (preferences.isLoggedIn()) load(reset = true)
    }

    fun load(reset: Boolean) {
        val loggedIn = preferences.isLoggedIn()
        mutableState.update { it.copy(isLoggedIn = loggedIn) }
        if (!loggedIn) return
        if (reset) {
            loadJob?.cancel()
        } else if (loadJob?.isActive == true) {
            return
        }
        val tabIndex = state.value.tabIndex
        val ordering = state.value.ordering
        val offset = if (reset) 0 else state.value.nextOffset
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = true,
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
                        prev.copy(isLoading = false, error = err.message ?: "加载失败")
                    } else {
                        prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
                    }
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
        val isLoggedIn: Boolean = false,
        val tabIndex: Int = 0,
        val ordering: String = "-datetime_updated",
        val keyword: String = "",
        val total: Int = 0,
        val nextOffset: Int = 0,
        val hasMore: Boolean = false,
        val isLoading: Boolean = false,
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
            0 -> collectComics.size.takeIf { it > 0 } ?: browseComics.size
            1 -> collectBooks.size.takeIf { it > 0 } ?: browseBooks.size
            2 -> collectCartoons.size.takeIf { it > 0 } ?: browseCartoons.size
            else -> collectPosts.size.takeIf { it > 0 } ?: browsePosts.size
        }
    }
}

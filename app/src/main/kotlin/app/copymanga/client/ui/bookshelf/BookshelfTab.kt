package app.copymanga.client.ui.bookshelf

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface

import app.copymanga.core.design.cmPressable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import app.copymanga.core.data.repository.BookshelfTagStore
import app.copymanga.core.data.repository.CloudSyncProgress
import app.copymanga.core.data.repository.CloudSyncService
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import app.copymanga.core.network.api.CopyMangaApiService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.detail.resolveHistoryResumeStartPage
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.ui.profile.CloudBookshelfScreen
import app.copymanga.client.util.CmTab
import app.copymanga.client.util.CmTabScrollBus
import app.copymanga.client.util.pushOnce
import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmCoverGridCells
import app.copymanga.core.design.CmGlassTopBar
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmImmersiveTab
import app.copymanga.core.design.CmOptionPickerSheet
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSheetOption
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.CmAdaptiveFormSheet
import app.copymanga.core.design.CmFormSection
import app.copymanga.core.design.CopyMangaCoverCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaListItemCard
import app.copymanga.core.design.CopyMangaViewModeToggleButton
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.feature.reader.ReaderEntry
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.collectAsState as prefCollectAsState
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

data object BookshelfTab : CmTab, CmImmersiveTab {
    @Suppress("unused")
    private fun readResolve(): Any = BookshelfTab

    private var savedListIndex = 0
    private var savedListOffset = 0
    private var savedGridIndex = 0
    private var savedGridOffset = 0

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            return TabOptions(
                index = 2u,
                title = "书架",
                icon = rememberVectorPainter(
                    if (isSelected) Icons.Rounded.CollectionsBookmark else Icons.Outlined.CollectionsBookmark,
                ),
            )
        }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val bookshelfRepo: BookshelfRepository = remember { koinGet() }
        val bookshelfTagStore: BookshelfTagStore = remember { koinGet() }
        val cloudSyncService: CloudSyncService = remember { koinGet() }
        val historyRepo: HistoryRepository = remember { koinGet() }
        val apiService: CopyMangaApiService = remember { koinGet() }
        val prefs: CopyMangaPreferences = remember { koinGet() }
        var isCloudSyncing by remember { mutableStateOf(false) }
        var cloudSyncProgress by remember { mutableStateOf<CloudSyncProgress?>(null) }
        val hideMediaHub by prefs.hideMediaHub().prefCollectAsState()
        val hideNovel by prefs.hideNovel().prefCollectAsState()
        val hideCartoon by prefs.hideCartoon().prefCollectAsState()
        val hidePortrait by prefs.hidePortrait().prefCollectAsState()
        val allMediaHidden = hideMediaHub || (hideNovel && hideCartoon && hidePortrait)

        val allItems by remember { bookshelfRepo.observeAllFavorites() }.collectAsState(initial = emptyList())
        val categories by remember { bookshelfRepo.observeCategories() }.collectAsState(initial = emptyList())
        val unreadCounts by remember { bookshelfRepo.observeUnreadCounts() }.collectAsState(initial = emptyMap())
        val recentHistory by remember { historyRepo.observeRecent(limit = 500L) }.collectAsState(initial = emptyList())
        val lastReadAtByKey = remember(recentHistory) {
            recentHistory.associate { BookshelfTagStore.itemKey(it.media_type, it.path_word) to it.updated_at }
        }
        val tagsByItemKey by remember { bookshelfTagStore.observeAllTags() }.collectAsState(
            initial = remember { bookshelfTagStore.getAllTags() },
        )
        var isCheckingUpdates by remember { mutableStateOf(false) }
        var updatedPathWords by remember { mutableStateOf<Set<String>>(emptySet()) }
        var statusFilter by rememberSaveable { mutableStateOf(BookshelfStatusFilter.ALL) }
        var selectedTags by remember { mutableStateOf<Set<String>>(emptySet()) }
        var showFilterSheet by remember { mutableStateOf(false) }

        var selectedFilter by rememberSaveable { mutableIntStateOf(0) }
        var selectedCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
        var sortMode by rememberSaveable { mutableStateOf(BookshelfSortMode.UPDATED) }
        var sortMenuOpen by remember { mutableStateOf(false) }
        var searchExpanded by rememberSaveable { mutableStateOf(false) }
        var query by rememberSaveable { mutableStateOf("") }
        var isGrid by rememberSaveable { mutableStateOf(true) }

        var actionItem by remember { mutableStateOf<Bookshelf_item?>(null) }
        var moveCategoryItem by remember { mutableStateOf<Bookshelf_item?>(null) }
        var showCategoryManager by remember { mutableStateOf(false) }

        val listState = rememberLazyListState(savedListIndex, savedListOffset)
        val gridState = rememberLazyGridState(savedGridIndex, savedGridOffset)
        val currentIsGrid by rememberUpdatedState(isGrid)

        DisposableEffect(listState, gridState) {
            onDispose {
                savedListIndex = listState.firstVisibleItemIndex
                savedListOffset = listState.firstVisibleItemScrollOffset
                savedGridIndex = gridState.firstVisibleItemIndex
                savedGridOffset = gridState.firstVisibleItemScrollOffset
            }
        }

        val tabHazeState = remember { HazeState() }
        var topBarHeight by remember { mutableStateOf(150.dp) }
        val bottomPadding = LocalCmBottomBarPadding.current
        val windowLayout = LocalCmWindowLayout.current
        val isTablet = windowLayout.isTablet

        val filters: List<Pair<String, MediaType?>> = remember(hideMediaHub, hideNovel, hideCartoon, hidePortrait, allMediaHidden) {
            if (allMediaHidden) {
                listOf("全部" to null)
            } else {
                buildList<Pair<String, MediaType?>> {
                    add("全部" to null)
                    add("漫画" to MediaType.COMIC)
                    if (!hideMediaHub && !hideNovel) add("轻小说" to MediaType.NOVEL)
                    if (!hideMediaHub && !hideCartoon) add("动画" to MediaType.CARTOON)
                    if (!hideMediaHub && !hidePortrait) add("写真" to MediaType.PORTRAIT)
                }
            }
        }
        val activeFilterIndex = selectedFilter.coerceIn(0, filters.lastIndex)
        val activeType = filters[activeFilterIndex].second

        LaunchedEffect(categories) {
            val cid = selectedCategoryId
            if (cid != null && cid != 0L && categories.none { it.id == cid }) {
                selectedCategoryId = null
            }
        }

        // Unified tab reselect: collapse extra filter bars and smoothly return list to top.
        LaunchedEffect(key, reducedMotion) {
            CmTabScrollBus.events.collect { eventKey ->
                if (eventKey == key) {
                    searchExpanded = false
                    query = ""
                    selectedCategoryId = null
                    if (currentIsGrid) {
                        if (reducedMotion) gridState.scrollToItem(0) else gridState.animateScrollToItem(0)
                    } else {
                        if (reducedMotion) listState.scrollToItem(0) else listState.animateScrollToItem(0)
                    }
                }
            }
        }

        val availableTags = remember(allItems, tagsByItemKey) {
            collectBookshelfTagCounts(allItems, tagsByItemKey)
        }
        val activeAdvancedFilterCount = (if (statusFilter != BookshelfStatusFilter.ALL) 1 else 0) + selectedTags.size

        val visibleItems = remember(
            allItems,
            activeType,
            selectedCategoryId,
            query,
            hideMediaHub,
            hideNovel,
            hideCartoon,
            hidePortrait,
            statusFilter,
            selectedTags,
            tagsByItemKey,
            sortMode,
            updatedPathWords,
            unreadCounts,
            lastReadAtByKey,
        ) {
            sortBookshelfItems(
                items = filterBookshelfItems(
                    items = allItems,
                    mediaType = activeType,
                    hideMediaHub = hideMediaHub,
                    categoryId = selectedCategoryId,
                    query = query,
                    hideNovel = hideNovel,
                    hideCartoon = hideCartoon,
                    hidePortrait = hidePortrait,
                    statusFilter = statusFilter,
                    selectedTags = selectedTags,
                    tagsByItemKey = tagsByItemKey,
                    unreadCounts = unreadCounts,
                ),
                mode = sortMode,
                updatedPathWords = updatedPathWords,
                unreadCounts = unreadCounts,
                lastReadAtByKey = lastReadAtByKey,
            )
        }
        val isFiltering = selectedCategoryId != null ||
            query.isNotBlank() ||
            activeFilterIndex != 0 ||
            statusFilter != BookshelfStatusFilter.ALL ||
            selectedTags.isNotEmpty()

        fun openDetail(item: Bookshelf_item) {
            when (MediaType.fromValue(item.media_type)) {
                MediaType.COMIC -> {
                    val sharedKey = "bookshelf:${item.media_type}:${item.path_word}"
                    scope.launch {
                        CopyMangaNavigator.openComic(
                            navigator = navigator,
                            pathWord = item.path_word,
                            title = item.title,
                            cover = item.cover,
                            author = item.author,
                            coverTransitionKey = sharedKey,
                        )
                    }
                }
                MediaType.NOVEL -> navigator.pushOnce(NovelDetailScreen(item.path_word, item.title, item.cover))
                MediaType.CARTOON -> navigator.pushOnce(CartoonDetailScreen(item.path_word, item.title, item.cover))
                MediaType.PORTRAIT -> navigator.pushOnce(PortraitDetailScreen(item.path_word, item.title, item.cover))
            }
        }

        fun removeWithUndo(item: Bookshelf_item) {
            val type = MediaType.fromValue(item.media_type)
            val pw = item.path_word
            scope.launch {
                bookshelfRepo.setFavorite(type = type, pathWord = pw, favorite = false)
                feedback.show(
                    message = "已将《${item.title}》移出书架",
                    actionLabel = "撤销",
                    onAction = {
                        scope.launch {
                            bookshelfRepo.setFavorite(type = type, pathWord = pw, favorite = true)
                        }
                    },
                )
            }
        }

        fun checkShelfUpdates() {
            if (isCheckingUpdates) return
            val comics = allItems.filter { it.media_type == MediaType.COMIC.value }
            if (comics.isEmpty()) {
                feedback.show("书架中暂无可检查更新的漫画")
                return
            }
            isCheckingUpdates = true
            scope.launch {
                val semaphore = Semaphore(4)
                val newlyUpdated = mutableSetOf<String>()
                val collectedTags = mutableMapOf<String, List<String>>()
                var failedCount = 0

                // Batch-fetch cloud bookshelf once when logged in to avoid per-item requests & rate limits.
                val cloudSummaryByPathWord = if (prefs.isLoggedIn()) {
                    runCatching {
                        apiService.getCollectedComics(
                            ordering = "-datetime_updated",
                            limit = 200,
                            offset = 0,
                        ).list.mapNotNull { it.comic }.associateBy { it.pathWord }
                    }.getOrDefault(emptyMap())
                } else {
                    emptyMap()
                }

                val remainingComics = mutableListOf<Bookshelf_item>()
                for (item in comics) {
                    val cloudComic = cloudSummaryByPathWord[item.path_word]
                    if (cloudComic != null) {
                        val themeNames = cloudComic.theme
                            .mapNotNull { it.name.trim().takeIf(String::isNotBlank) }
                        if (themeNames.isNotEmpty()) {
                            collectedTags[BookshelfTagStore.itemKey(MediaType.COMIC, item.path_word)] = themeNames
                        }
                        val latestName = cloudComic.lastChapterName.orEmpty().trim()
                        val localName = item.last_chapter_name.trim()
                        val remoteUpdatedMs = parseRemoteUpdateTimeMillis(cloudComic.datetimeUpdated)
                        val hasNewChapter = latestName.isNotBlank() && latestName != localName
                        if (hasNewChapter || (remoteUpdatedMs != null && remoteUpdatedMs != item.updated_at)) {
                            if (hasNewChapter) newlyUpdated += item.path_word
                            val resolvedUpdatedAt = when {
                                hasNewChapter -> maxOf(remoteUpdatedMs ?: 0L, System.currentTimeMillis())
                                remoteUpdatedMs != null -> remoteUpdatedMs
                                else -> item.updated_at
                            }
                            bookshelfRepo.upsertItem(
                                type = MediaType.COMIC,
                                pathWord = item.path_word,
                                uuid = cloudComic.uuid.ifBlank { item.uuid },
                                title = cloudComic.name.ifBlank { item.title },
                                cover = cloudComic.cover.ifBlank { item.cover },
                                author = cloudComic.displayAuthor().ifBlank { item.author },
                                status = cloudComic.status?.value?.toLong() ?: item.status,
                                favorite = true,
                                categoryId = item.category_id,
                                lastChapterName = latestName.ifBlank { item.last_chapter_name },
                                now = resolvedUpdatedAt,
                            )
                        }
                    } else {
                        remainingComics += item
                    }
                }

                coroutineScope {
                    remainingComics.map { item ->
                        async {
                            semaphore.withPermit {
                                val detail = runCatching { apiService.getComicDetail(item.path_word) }.getOrNull()
                                if (detail == null) {
                                    failedCount++
                                    return@withPermit
                                }
                                val themeNames = detail.comic.theme
                                    .mapNotNull { it.name.trim().takeIf(String::isNotBlank) }
                                if (themeNames.isNotEmpty()) {
                                    synchronized(collectedTags) {
                                        collectedTags[BookshelfTagStore.itemKey(MediaType.COMIC, item.path_word)] = themeNames
                                    }
                                }
                                val latestName = detail.comic.lastChapter?.name.orEmpty().trim()
                                val localName = item.last_chapter_name.trim()
                                val remoteUpdatedMs = parseRemoteUpdateTimeMillis(detail.comic.datetimeUpdated)
                                val hasNewChapter = latestName.isNotBlank() && latestName != localName
                                if (hasNewChapter || (remoteUpdatedMs != null && remoteUpdatedMs != item.updated_at)) {
                                    if (hasNewChapter) {
                                        newlyUpdated += item.path_word
                                    }
                                    val resolvedUpdatedAt = when {
                                        hasNewChapter -> maxOf(remoteUpdatedMs ?: 0L, System.currentTimeMillis())
                                        remoteUpdatedMs != null -> remoteUpdatedMs
                                        else -> item.updated_at
                                    }
                                    bookshelfRepo.upsertItem(
                                        type = MediaType.COMIC,
                                        pathWord = item.path_word,
                                        uuid = detail.comic.uuid.ifBlank { item.uuid },
                                        title = detail.comic.name.ifBlank { item.title },
                                        cover = detail.comic.cover.ifBlank { item.cover },
                                        author = detail.comic.author.joinToString(" / ") { it.name }.ifBlank { item.author },
                                        status = detail.comic.status?.value?.toLong() ?: item.status,
                                        favorite = true,
                                        categoryId = item.category_id,
                                        lastChapterName = latestName.ifBlank { item.last_chapter_name },
                                        now = resolvedUpdatedAt,
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
                if (collectedTags.isNotEmpty()) {
                    bookshelfTagStore.setTagsBatch(collectedTags)
                }
                if (newlyUpdated.isNotEmpty()) {
                    updatedPathWords = updatedPathWords + newlyUpdated
                }
                isCheckingUpdates = false
                val msg = when {
                    newlyUpdated.isNotEmpty() -> "检查完成，发现 ${newlyUpdated.size} 部漫画更新"
                    failedCount == comics.size -> "检查更新失败，请检查网络或切换线路"
                    else -> "检查完成，书架漫画均为最新"
                }
                feedback.show(msg)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            PullToRefreshBox(
                isRefreshing = isCheckingUpdates,
                onRefresh = { checkShelfUpdates() },
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = tabHazeState),
            ) {
                if (visibleItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarHeight, bottom = bottomPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        CopyMangaEmptyView(
                            message = if (isFiltering) {
                                "当前分组或搜索条件下没有作品"
                            } else {
                                "本地书架空空如也\n在详情页点击「加入书架」，或点右上角云朵查看云书架"
                            },
                            actionLabel = if (isFiltering) "清除筛选" else null,
                            onAction = if (isFiltering) {
                                {
                                    query = ""
                                    searchExpanded = false
                                    selectedCategoryId = null
                                    selectedFilter = 0
                                    statusFilter = BookshelfStatusFilter.ALL
                                    selectedTags = emptySet()
                                }
                            } else {
                                null
                            },
                        )
                    }
                } else if (isGrid) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = CmCoverGridCells(),
                        contentPadding = PaddingValues(
                            start = windowLayout.horizontalPadding,
                            end = windowLayout.horizontalPadding,
                            top = topBarHeight + CmSpace.sm,
                            bottom = bottomPadding + CmSpace.lg,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = visibleItems,
                            key = { _, item -> "${item.media_type}:${item.path_word}" },
                            contentType = { _, _ -> "shelf_grid_card" },
                        ) { _, item ->
                            val badge = formatBookshelfBadge(
                                mediaType = MediaType.fromValue(item.media_type),
                                showMediaLabel = activeType == null && !allMediaHidden,
                                unreadCount = if (item.media_type == MediaType.COMIC.value) {
                                    unreadCounts[item.path_word] ?: 0
                                } else {
                                    0
                                },
                                hasUpdate = item.path_word in updatedPathWords,
                            )
                            val sharedKey = if (item.media_type == MediaType.COMIC.value) {
                                "bookshelf:${item.media_type}:${item.path_word}"
                            } else {
                                null
                            }
                            CopyMangaCoverCard(
                                title = item.title,
                                coverUrl = item.cover,
                                subtitle = item.last_chapter_name.ifBlank { item.author },
                                badge = badge,
                                coverSharedElementKey = sharedKey,
                                onClick = { openDetail(item) },
                                onLongClick = { actionItem = item },
                                modifier = Modifier.animateItem(
                                    cmItemFadeSpec(reducedMotion),
                                    cmItemPlacementSpec(reducedMotion),
                                    cmItemFadeSpec(reducedMotion),
                                ),
                            )
                        }
                    }
                } else {
                    // Tablet wide list uses multi-column list cards via adaptive grid when tablet.
                    if (isTablet) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 320.dp),
                            contentPadding = PaddingValues(
                                start = windowLayout.horizontalPadding,
                                end = windowLayout.horizontalPadding,
                                top = topBarHeight + CmSpace.sm,
                                bottom = bottomPadding + CmSpace.lg,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = visibleItems,
                                key = { _, item -> "${item.media_type}:${item.path_word}" },
                                contentType = { _, _ -> "shelf_tablet_row" },
                            ) { _, item ->
                                CopyMangaListItemCard(
                                    title = item.title,
                                    coverUrl = item.cover,
                                    subtitle = item.author,
                                    meta = item.last_chapter_name.takeIf { it.isNotBlank() },
                                    badge = MediaType.fromValue(item.media_type).label,
                                    onClick = { openDetail(item) },
                                    onLongClick = { actionItem = item },
                                    modifier = Modifier.animateItem(
                                        cmItemFadeSpec(reducedMotion),
                                        cmItemPlacementSpec(reducedMotion),
                                        cmItemFadeSpec(reducedMotion),
                                    ),
                                    trailingContent = {
                                        CmIconButton(
                                            icon = Icons.Rounded.MoreVert,
                                            contentDescription = "作品操作",
                                            onClick = { actionItem = item },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = windowLayout.horizontalPadding,
                                end = windowLayout.horizontalPadding,
                                top = topBarHeight + CmSpace.sm,
                                bottom = bottomPadding + CmSpace.lg,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = visibleItems,
                                key = { _, item -> "${item.media_type}:${item.path_word}" },
                                contentType = { _, _ -> "shelf_list_row" },
                            ) { _, item ->
                                CopyMangaListItemCard(
                                    title = item.title,
                                    coverUrl = item.cover,
                                    subtitle = item.author,
                                    meta = item.last_chapter_name.takeIf { it.isNotBlank() },
                                    badge = MediaType.fromValue(item.media_type).label,
                                    onClick = { openDetail(item) },
                                    onLongClick = { actionItem = item },
                                    modifier = Modifier.animateItem(
                                        cmItemFadeSpec(reducedMotion),
                                        cmItemPlacementSpec(reducedMotion),
                                        cmItemFadeSpec(reducedMotion),
                                    ),
                                    trailingContent = {
                                        CmIconButton(
                                            icon = Icons.Rounded.MoreVert,
                                            contentDescription = "作品操作",
                                            onClick = { actionItem = item },
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            CmGlassTopBar(
                hazeState = tabHazeState,
                onHeightChanged = { if (it > 0.dp) topBarHeight = it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                var moreMenuOpen by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "书架",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (allItems.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                ) {
                                    Text(
                                        text = if (visibleItems.size == allItems.size) {
                                            "${allItems.size}"
                                        } else {
                                            "${visibleItems.size}/${allItems.size}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        CmIconButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = if (searchExpanded) "收起书架搜索" else "搜索书架",
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) {
                                    query = ""
                                    keyboardController?.hide()
                                }
                            },
                            tint = if (searchExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        CmIconButton(
                            icon = Icons.Rounded.FilterList,
                            contentDescription = if (activeAdvancedFilterCount > 0) {
                                "筛选书架（已选 $activeAdvancedFilterCount 项）"
                            } else {
                                "按状态或标签筛选书架"
                            },
                            onClick = { showFilterSheet = true },
                            tint = if (activeAdvancedFilterCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            containerColor = if (activeAdvancedFilterCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            },
                        )
                        Box {
                            CmIconButton(
                                icon = Icons.Rounded.Sort,
                                contentDescription = "书架排序：${sortMode.label}",
                                onClick = { sortMenuOpen = true },
                            )
                            DropdownMenu(
                                expanded = sortMenuOpen,
                                onDismissRequest = { sortMenuOpen = false },
                            ) {
                                BookshelfSortMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.label) },
                                        onClick = {
                                            sortMode = mode
                                            sortMenuOpen = false
                                        },
                                        trailingIcon = if (sortMode == mode) {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }
                        if (isTablet) {
                            CmIconButton(
                                icon = Icons.Rounded.Refresh,
                                contentDescription = "检查书架漫画更新",
                                enabled = !isCheckingUpdates,
                                onClick = { checkShelfUpdates() },
                            )
                            CmIconButton(
                                icon = Icons.Rounded.FolderOpen,
                                contentDescription = "分组管理",
                                onClick = { showCategoryManager = true },
                            )
                            CopyMangaViewModeToggleButton(
                                isListMode = !isGrid,
                                onToggle = { isGrid = !isGrid },
                            )
                            CmIconButton(
                                icon = Icons.Rounded.CloudDone,
                                contentDescription = "云端书架",
                                onClick = { navigator.pushOnce(CloudBookshelfScreen(isHistoryMode = false)) },
                            )
                        } else {
                            Box {
                                CmIconButton(
                                    icon = Icons.Rounded.MoreVert,
                                    contentDescription = "更多书架操作",
                                    onClick = { moreMenuOpen = true },
                                )
                                DropdownMenu(
                                    expanded = moreMenuOpen,
                                    onDismissRequest = { moreMenuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isCheckingUpdates) "正在检查更新…" else "检查漫画更新") },
                                        enabled = !isCheckingUpdates,
                                        onClick = {
                                            moreMenuOpen = false
                                            checkShelfUpdates()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isCloudSyncing) "正在双向同步…" else "双向同步云端") },
                                        enabled = !isCloudSyncing,
                                        onClick = {
                                            moreMenuOpen = false
                                            if (!prefs.isLoggedIn()) {
                                                feedback.show("请先登录拷贝漫画账号")
                                                return@DropdownMenuItem
                                            }
                                            isCloudSyncing = true
                                            cloudSyncProgress = CloudSyncProgress("准备连接云端…", 0.05f)
                                            scope.launch {
                                                runCatching {
                                                    cloudSyncService.syncAll { prog ->
                                                        cloudSyncProgress = prog
                                                    }
                                                }
                                                    .onSuccess { res ->
                                                        feedback.show(
                                                            "同步完成：拉取 ${res.pulledToLocal} 本、上传 ${res.pushedToCloud} 本、合并 ${res.historyMerged} 条历史",
                                                        )
                                                    }
                                                    .onFailure { err ->
                                                        feedback.show("同步失败：${err.message ?: "请检查网络"}")
                                                    }
                                                isCloudSyncing = false
                                                cloudSyncProgress = null
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isGrid) "切换列表视图" else "切换网格视图") },
                                        onClick = {
                                            moreMenuOpen = false
                                            isGrid = !isGrid
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("分组管理") },
                                        onClick = {
                                            moreMenuOpen = false
                                            showCategoryManager = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("云端书架") },
                                        onClick = {
                                            moreMenuOpen = false
                                            navigator.pushOnce(CloudBookshelfScreen(isHistoryMode = false))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isCloudSyncing && cloudSyncProgress != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        val prog = cloudSyncProgress ?: CloudSyncProgress("正在双向同步…", 0.1f)
                        Surface(
                            shape = RoundedCornerShape(CmRadius.md),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = prog.stage,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${(prog.fraction * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { prog.fraction.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = searchExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("筛选书架标题、作者或标签…") },
                            singleLine = true,
                            shape = RoundedCornerShape(CmRadius.md),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    CmIconButton(
                                        icon = Icons.Rounded.Clear,
                                        contentDescription = "清空筛选词",
                                        onClick = { query = "" },
                                        visualSize = 34.dp,
                                        iconSize = 18.dp,
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        )
                    }

                    if (filters.size > 1) {
                        CmSegmentedTabs(
                            tabs = filters.map { it.first },
                            selectedIndex = activeFilterIndex,
                            onSelect = { selectedFilter = it },
                            scrollable = true,
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 52.dp),
                    ) {
                        if (statusFilter != BookshelfStatusFilter.ALL) {
                            item(key = "active_status_filter") {
                                CmChip(
                                    label = "${statusFilter.label} ×",
                                    selected = true,
                                    onClick = { statusFilter = BookshelfStatusFilter.ALL },
                                )
                            }
                        }
                        items(selectedTags.toList(), key = { "active_tag_$it" }) { tag ->
                            CmChip(
                                label = "#$tag ×",
                                selected = true,
                                onClick = { selectedTags = selectedTags - tag },
                            )
                        }
                        item(key = "cat_all") {
                            CmChip(
                                label = "全部分组",
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                            )
                        }
                        item(key = "cat_uncategorized") {
                            CmChip(
                                label = "未分组",
                                selected = selectedCategoryId == 0L,
                                onClick = { selectedCategoryId = 0L },
                            )
                        }
                        itemsIndexed(categories, key = { _, cat -> cat.id }, contentType = { _, _ -> "cat_chip" }) { _, cat ->
                            CmChip(
                                label = cat.name,
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                            )
                        }
                    }
                }
            }
        }

        // Item action sheet (long press OR overflow More button)
        val currentActionItem = actionItem
        if (currentActionItem != null) {
            BookshelfItemActionSheet(
                item = currentActionItem,
                historyRepo = historyRepo,
                onDismiss = { actionItem = null },
                onOpenDetail = { openDetail(it) },
                onContinueHistory = { entry ->
                    ReaderEntry.launch(
                        context,
                        ReaderEntry.LaunchParams(
                            comicPathWord = entry.path_word,
                            comicTitle = entry.title.ifBlank { entry.path_word },
                            comicCover = entry.cover,
                            chapterUuid = entry.item_id,
                            chapterName = entry.item_name,
                            startPage = resolveHistoryResumeStartPage(entry.position_value, entry.total_value),
                        ),
                    )
                },
                onMoveCategory = { item ->
                    moveCategoryItem = item
                },
                onRemove = { removeWithUndo(it) },
            )
        }

        val itemToMove = moveCategoryItem
        if (itemToMove != null) {
            val type = MediaType.fromValue(itemToMove.media_type)
            val moveOptions = listOf(
                CmSheetOption(value = 0L, label = "未分组", description = "移出所有自定义分组"),
            ) + categories.map { CmSheetOption(value = it.id, label = it.name) }
            CmOptionPickerSheet(
                title = "移动到分组",
                subtitle = itemToMove.title,
                options = moveOptions,
                selected = itemToMove.category_id,
                onSelect = { targetId ->
                    scope.launch {
                        bookshelfRepo.setCategory(type = type, pathWord = itemToMove.path_word, categoryId = targetId)
                        feedback.show("已移动到目标分组")
                    }
                },
                onDismiss = { moveCategoryItem = null },
            )
        }

        if (showFilterSheet) {
            BookshelfFilterSheet(
                statusFilter = statusFilter,
                selectedTags = selectedTags,
                availableTags = availableTags,
                isSyncingTags = isCheckingUpdates,
                onSelectStatus = { statusFilter = it },
                onToggleTag = { tag ->
                    selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                },
                onSyncTags = { checkShelfUpdates() },
                onReset = {
                    statusFilter = BookshelfStatusFilter.ALL
                    selectedTags = emptySet()
                },
                onDismiss = { showFilterSheet = false },
            )
        }

        if (showCategoryManager) {
            BookshelfCategoryManagerSheet(
                categories = categories,
                shelfItems = allItems,
                bookshelfRepo = bookshelfRepo,
                onDismiss = { showCategoryManager = false },
            )
        }

    }
}

@Composable
private fun BookshelfItemActionSheet(
    item: Bookshelf_item,
    historyRepo: HistoryRepository,
    onDismiss: () -> Unit,
    onOpenDetail: (Bookshelf_item) -> Unit,
    onContinueHistory: (Media_history) -> Unit,
    onMoveCategory: (Bookshelf_item) -> Unit,
    onRemove: (Bookshelf_item) -> Unit,
) {
    val isComic = item.media_type == MediaType.COMIC.value
    var history by remember(item.media_type, item.path_word) {
        mutableStateOf<Media_history?>(null)
    }
    LaunchedEffect(item.media_type, item.path_word) {
        if (isComic) {
            history = runCatching {
                historyRepo.getItem(MediaType.COMIC, item.path_word)
            }.getOrNull()
        }
    }

    CmAdaptiveSheet(onDismissRequest = onDismiss) {
        val closeSheet = LocalCmSheetClose.current
        val typeLabel = MediaType.fromValue(item.media_type).label

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CmSpace.lg, vertical = CmSpace.md),
            verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
        ) {
            Text(
                text = item.title.ifBlank { item.path_word },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(typeLabel, item.author.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(CmSpace.xs))

            ActionSheetRow(
                label = "查看作品详情",
                icon = { Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    closeSheet()
                    onOpenDetail(item)
                },
            )
            if (isComic && history != null && history!!.item_id.isNotBlank()) {
                val h = history!!
                ActionSheetRow(
                    label = "继续阅读 · ${h.item_name.ifBlank { "上次进度" }}",
                    icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        closeSheet()
                        onContinueHistory(h)
                    },
                )
            }
            ActionSheetRow(
                label = "移动到分组",
                subtitle = null,
                icon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary) },
                onClick = {
                    closeSheet()
                    onMoveCategory(item)
                },
            )
            ActionSheetRow(
                label = "移出书架（可撤销）",
                subtitle = "保留分组与历史记录，可通过撤销恢复收藏",
                icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error) },
                labelColor = MaterialTheme.colorScheme.error,
                onClick = {
                    closeSheet()
                    onRemove(item)
                },
            )
        }
    }
}

@Composable
private fun ActionSheetRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    subtitle: String? = null,
    labelColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(CmRadius.md))
            .cmPressable(onClick = onClick)
            .padding(horizontal = CmSpace.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmSpace.md),
    ) {
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = labelColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BookshelfCategoryManagerSheet(
    categories: List<app.copymanga.core.data.db.Bookshelf_category>,
    shelfItems: List<Bookshelf_item>,
    bookshelfRepo: BookshelfRepository,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val feedback = LocalCmFeedback.current
    var newName by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<Long?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var renameError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf<Pair<Long, String>?>(null) }

    val existingNames = remember(categories) { categories.map { it.name } }

    CmAdaptiveSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CmSpace.lg),
            verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
        ) {
            Text(
                text = "书架分组管理",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "共 ${categories.size} 个分组；删除分组不会移除作品收藏。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = {
                        newName = it
                        errorMsg = null
                    },
                    placeholder = { Text("新分组名称（最多 12 字）") },
                    singleLine = true,
                    isError = errorMsg != null,
                    shape = RoundedCornerShape(CmRadius.md),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (categories.size >= MAX_CATEGORY_COUNT) {
                                errorMsg = "分组数量已达上限（$MAX_CATEGORY_COUNT 个）"
                            } else {
                                errorMsg = validateCategoryName(newName, existingNames)
                            }
                            if (errorMsg == null) {
                                val clean = newName.trim()
                                newName = ""
                                scope.launch {
                                    bookshelfRepo.createCategory(clean, sortOrder = (categories.size + 1).toLong())
                                    feedback.show("已新建分组「$clean」")
                                }
                            }
                        },
                    ),
                    modifier = Modifier.weight(1f),
                )
                CmIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "新建分组",
                    onClick = {
                        if (categories.size >= MAX_CATEGORY_COUNT) {
                            errorMsg = "分组数量已达上限（$MAX_CATEGORY_COUNT 个）"
                            return@CmIconButton
                        }
                        errorMsg = validateCategoryName(newName, existingNames)
                        if (errorMsg == null) {
                            val clean = newName.trim()
                            newName = ""
                            scope.launch {
                                bookshelfRepo.createCategory(clean, sortOrder = (categories.size + 1).toLong())
                                feedback.show("已新建分组「$clean」")
                            }
                        }
                    },
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            AnimatedVisibility(visible = errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = CmSpace.lg),
            ) {
                itemsIndexed(categories, key = { _, cat -> cat.id }, contentType = { _, _ -> "category_manage_item" }) { _, cat ->
                    val count = shelfItems.count { it.category_id == cat.id }
                    CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = CmSpace.md, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$count 部作品",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            CmIconButton(
                                icon = Icons.Rounded.Edit,
                                contentDescription = "重命名分组 ${cat.name}",
                                onClick = {
                                    renameTarget = cat.id
                                    renameValue = cat.name
                                    renameError = null
                                },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            CmIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "删除分组 ${cat.name}",
                                onClick = { confirmDelete = cat.id to cat.name },
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    val renamingId = renameTarget
    if (renamingId != null) {
        val cat = categories.firstOrNull { it.id == renamingId }
        CmAdaptiveFormSheet(
            title = "重命名分组",
            subtitle = cat?.name,
            confirmText = "保存",
            confirmEnabled = validateCategoryName(renameValue, existingNames, cat?.name) == null,
            onConfirm = {
                val err = validateCategoryName(renameValue, existingNames, cat?.name)
                if (err != null) {
                    renameError = err
                } else {
                    val clean = renameValue.trim()
                    scope.launch {
                        bookshelfRepo.renameCategory(renamingId, clean)
                        feedback.show("分组已改名为「$clean」")
                    }
                }
            },
            onDismiss = { renameTarget = null },
        ) {
            CmFormSection(title = "分组名称") {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = {
                        renameValue = it
                        renameError = null
                    },
                    singleLine = true,
                    isError = renameError != null,
                    supportingText = if (renameError != null) ({ Text(renameError.orEmpty()) }) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    val delPair = confirmDelete
    if (delPair != null) {
        CmConfirmDialog(
            title = "删除分组「${delPair.second}」",
            text = "作品会保留在「全部分组」书架中并移回「未分组」，不会移除收藏。",
            confirmText = "删除分组",
            destructive = true,
            onConfirm = {
                scope.launch {
                    bookshelfRepo.deleteCategory(delPair.first)
                    feedback.show("已删除分组「${delPair.second}」")
                }
                confirmDelete = null
            },
            onDismiss = { confirmDelete = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookshelfFilterSheet(
    statusFilter: BookshelfStatusFilter,
    selectedTags: Set<String>,
    availableTags: List<Pair<String, Int>>,
    isSyncingTags: Boolean,
    onSelectStatus: (BookshelfStatusFilter) -> Unit,
    onToggleTag: (String) -> Unit,
    onSyncTags: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    CmAdaptiveSheet(onDismissRequest = onDismiss) {
        val closeSheet = LocalCmSheetClose.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(CmSpace.lg),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "筛选书架",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (statusFilter != BookshelfStatusFilter.ALL || selectedTags.isNotEmpty()) {
                    TextButton(onClick = onReset) {
                        Text("重置")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "连载与阅读状态",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BookshelfStatusFilter.entries.forEach { option ->
                        CmChip(
                            label = option.label,
                            selected = statusFilter == option,
                            onClick = { onSelectStatus(option) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (availableTags.isEmpty()) "题材标签（Tag）" else "题材标签（${availableTags.size}）",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        enabled = !isSyncingTags,
                        onClick = onSyncTags,
                    ) {
                        Text(if (isSyncingTags) "同步中…" else "同步标签")
                    }
                }
                if (availableTags.isEmpty()) {
                    Text(
                        text = "暂无本地标签缓存。点击右上角「同步标签」或打开作品详情页即可自动采集题材标签。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableTags.forEach { (tag, count) ->
                            val isSelected = tag in selectedTags
                            CmChip(
                                label = "#$tag ($count)",
                                selected = isSelected,
                                onClick = { onToggleTag(tag) },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onReset,
                    enabled = statusFilter != BookshelfStatusFilter.ALL || selectedTags.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("清空条件")
                }
                Button(
                    onClick = closeSheet,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("完成")
                }
            }
        }
    }
}

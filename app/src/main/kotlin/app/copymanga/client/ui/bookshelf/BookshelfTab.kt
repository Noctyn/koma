package app.copymanga.client.ui.bookshelf

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmGlassTopBar
import app.copymanga.client.ui.components.CmImmersiveTab
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.CopyMangaCoverCard
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaListItemCard
import app.copymanga.client.ui.components.CopyMangaViewModeToggleButton
import app.copymanga.client.ui.components.LocalCmBottomBarPadding
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.ui.profile.CloudBookshelfScreen
import app.copymanga.client.util.CmTab
import app.copymanga.client.util.asState
import app.copymanga.client.ui.design.LocalCmWindowLayout
import app.copymanga.client.util.adaptiveCardMinWidth
import app.copymanga.client.util.isTabletUi
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

data object BookshelfTab : CmTab, CmImmersiveTab {
    @Suppress("unused")
    private fun readResolve(): Any = BookshelfTab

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

    override suspend fun onReselect(navigator: Navigator) {
        navigator.push(CloudBookshelfScreen(isHistoryMode = false))
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val bookshelfRepo: BookshelfRepository = remember { koinGet() }
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by remember { prefs.hideMediaHub().asState(scope) }

        val allItems by remember { bookshelfRepo.observeAllFavorites() }.collectAsState(initial = emptyList())
        var selectedFilter by rememberSaveable { mutableIntStateOf(0) }
        var searchExpanded by rememberSaveable { mutableStateOf(false) }
        var query by rememberSaveable { mutableStateOf("") }
        var isGrid by rememberSaveable { mutableStateOf(true) }
        var pendingRemove by remember { mutableStateOf<Bookshelf_item?>(null) }

        val tabHazeState = remember { HazeState() }
        var topBarHeight by remember { mutableStateOf(108.dp) }
        val bottomPadding = LocalCmBottomBarPadding.current
        val windowLayout = LocalCmWindowLayout.current
        val isTablet = windowLayout.isTablet

        val filters = if (hideMediaHub) {
            listOf("全部" to null)
        } else {
            listOf(
                "全部" to null,
                "漫画" to MediaType.COMIC,
                "轻小说" to MediaType.NOVEL,
                "动画" to MediaType.CARTOON,
                "写真" to MediaType.PORTRAIT,
            )
        }
        val activeFilterIndex = selectedFilter.coerceIn(0, filters.lastIndex)
        val activeType = filters[activeFilterIndex].second

        val visibleItems = remember(allItems, activeType, query, hideMediaHub) {
            val q = query.trim().lowercase()
            allItems.filter { item ->
                val mediaOk = if (hideMediaHub) {
                    item.media_type == MediaType.COMIC.value
                } else {
                    activeType == null || item.media_type == activeType.value
                }
                val queryOk = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.author.lowercase().contains(q)
                mediaOk && queryOk
            }
        }

        fun openItem(item: Bookshelf_item) {
            when (MediaType.fromValue(item.media_type)) {
                MediaType.COMIC -> scope.launch {
                    CopyMangaNavigator.openComic(
                        navigator = navigator,
                        pathWord = item.path_word,
                        title = item.title,
                        cover = item.cover,
                        author = item.author,
                    )
                }
                MediaType.NOVEL -> navigator.push(NovelDetailScreen(item.path_word, item.title, item.cover))
                MediaType.CARTOON -> navigator.push(CartoonDetailScreen(item.path_word, item.title, item.cover))
                MediaType.PORTRAIT -> navigator.push(PortraitDetailScreen(item.path_word, item.title, item.cover))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Box(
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
                            message = if (query.isNotBlank()) {
                                "未找到匹配作品，换个关键词试试"
                            } else {
                                "本地书架空空如也\n在详情页点击「加入书架」，或点右上角云朵从拷贝云书架同步"
                            },
                        )
                    }
                } else if (isGrid) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(adaptiveCardMinWidth(compact = 108.dp, medium = 140.dp, expanded = 156.dp, large = 168.dp)),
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
                        items(visibleItems, key = { "${it.media_type}:${it.path_word}" }) { item ->
                            val badge = if (activeType == null && !hideMediaHub) {
                                MediaType.fromValue(item.media_type).label
                            } else {
                                null
                            }
                            CopyMangaCoverCard(
                                title = item.title,
                                coverUrl = item.cover,
                                subtitle = item.last_chapter_name.ifBlank { item.author },
                                badge = badge,
                                onClick = { openItem(item) },
                                onLongClick = { pendingRemove = item },
                            )
                        }
                    }
                } else if (isTablet) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 320.dp),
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
                        items(visibleItems, key = { "${it.media_type}:${it.path_word}" }) { item ->
                            CopyMangaListItemCard(
                                title = item.title,
                                coverUrl = item.cover,
                                subtitle = item.author,
                                meta = item.last_chapter_name.takeIf { it.isNotBlank() },
                                badge = MediaType.fromValue(item.media_type).label,
                                onClick = { openItem(item) },
                                onLongClick = { pendingRemove = item },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = CmSpace.md,
                            end = CmSpace.md,
                            top = topBarHeight + CmSpace.sm,
                            bottom = bottomPadding + CmSpace.lg,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(visibleItems, key = { "${it.media_type}:${it.path_word}" }) { item ->
                            CopyMangaListItemCard(
                                title = item.title,
                                coverUrl = item.cover,
                                subtitle = item.author,
                                meta = item.last_chapter_name.takeIf { it.isNotBlank() },
                                badge = MediaType.fromValue(item.media_type).label,
                                onClick = { openItem(item) },
                                onLongClick = { pendingRemove = item },
                            )
                        }
                    }
                }
            }

            CmGlassTopBar(
                hazeState = tabHazeState,
                onHeightChanged = { topBarHeight = it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CmSpace.md, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (visibleItems.isNotEmpty()) "书架 (${visibleItems.size})" else "书架",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CmGlassIconButton(
                                onClick = {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded) query = ""
                                },
                                hazeState = tabHazeState,
                                size = 36.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "搜索书架",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            CmGlassIconButton(
                                onClick = { isGrid = !isGrid },
                                hazeState = tabHazeState,
                                size = 36.dp,
                            ) {
                                Icon(
                                    imageVector = if (!isGrid) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                    contentDescription = if (!isGrid) "切换网格视图" else "切换列表视图",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            CmGlassIconButton(
                                onClick = { navigator.push(CloudBookshelfScreen(isHistoryMode = false)) },
                                hazeState = tabHazeState,
                                size = 36.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = "云端书架",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    if (searchExpanded) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("筛选本地书架标题或作者...") },
                            singleLine = true,
                            shape = CircleShape,
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "清空")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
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
                }
            }
        }

        val itemToRemove = pendingRemove
        if (itemToRemove != null) {
            AlertDialog(
                onDismissRequest = { pendingRemove = null },
                title = { Text("移出书架", fontWeight = FontWeight.Bold) },
                text = { Text("确定将《${itemToRemove.title}》从本地书架移除吗？") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                bookshelfRepo.setFavorite(
                                    type = MediaType.fromValue(itemToRemove.media_type),
                                    pathWord = itemToRemove.path_word,
                                    favorite = false,
                                )
                                context.toast("已移出书架")
                            }
                            pendingRemove = null
                        },
                    ) {
                        Text("移除")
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

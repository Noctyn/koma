package app.copymanga.client.ui.detail

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.CopyMangaShimmerBlock
import app.copymanga.client.ui.components.ReaderQualityQuickDialog
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmMotion
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmGlass
import app.copymanga.client.ui.design.cmIsDark
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.ui.discover.CopyMangaAuthorScreen
import app.copymanga.client.ui.discover.CopyMangaFilterScreen
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.copyToClipboard
import app.copymanga.client.ui.design.LocalCmWindowLayout
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.db.Comic_chapter
import app.copymanga.core.data.download.DownloadManager
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.ChapterSummaryDto
import app.copymanga.core.network.dto.ComicDetailDto
import app.copymanga.core.network.dto.GroupMetaDto
import app.copymanga.feature.reader.ReaderEntry
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ComicDetailScreen(
    val pathWord: String,
    val initialTitle: String = "",
    val initialCover: String = "",
    val initialAuthor: String = "",
) : CmScreen() {

    @OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val screenModel = rememberScreenModel(tag = "comic-detail-$pathWord") {
            ComicDetailScreenModel(
                pathWord = pathWord,
                initialTitle = initialTitle,
                initialCover = initialCover,
                initialAuthor = initialAuthor,
            )
        }
        val state by screenModel.state.collectAsState()
        val cm = MaterialTheme.cm
        val isDark = MaterialTheme.cmIsDark

        val listState = rememberLazyListState()
        val hazeState = remember { HazeState() }

        var selectedGroupKey by rememberSaveable(pathWord) { mutableStateOf("default") }
        var selectedType by rememberSaveable(pathWord) { mutableIntStateOf(0) }
        var sortDescending by rememberSaveable(pathWord) { mutableStateOf(true) }
        var isGridMode by rememberSaveable(pathWord) { mutableStateOf(false) }
        var descExpanded by rememberSaveable(pathWord) { mutableStateOf(false) }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showCoverLightbox by remember { mutableStateOf(false) }

        val scrolledPastHero by remember {
            derivedStateOf {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 300
            }
        }
        val showFloatingContinue by remember(useTwoPane) {
            derivedStateOf {
                !useTwoPane && listState.firstVisibleItemIndex >= 2
            }
        }

        val groupKeys = remember(state.groups, state.chaptersByGroup) {
            val fromGroups = state.groups.keys.toList()
            val fromChapters = state.chaptersByGroup.keys.toList()
            (fromGroups + fromChapters).distinct().sortedWith(
                compareBy { key ->
                    when (key) {
                        "default" -> 0
                        "tankobon" -> 1
                        else -> 2
                    }
                },
            )
        }

        val resolvedGroupKey = if (selectedGroupKey in groupKeys || selectedGroupKey == GROUP_ALL) {
            selectedGroupKey
        } else {
            groupKeys.firstOrNull() ?: "default"
        }

        val groupChapters = remember(state.chaptersByGroup, resolvedGroupKey) {
            if (resolvedGroupKey == GROUP_ALL) {
                state.chaptersByGroup.values.flatten()
            } else {
                state.chaptersByGroup[resolvedGroupKey].orEmpty()
            }
        }

        val filteredChapters = remember(groupChapters, selectedType, sortDescending) {
            val typed = if (selectedType == 0) {
                groupChapters
            } else {
                groupChapters.filter { it.type == selectedType }
            }
            if (sortDescending) typed.reversed() else typed
        }

        val comic = state.comic
        val displayTitle = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord }
        val displayCover = comic?.cover?.ifBlank { initialCover } ?: initialCover

        val resumeChapter = remember(state.lastReadChapterUuid, state.chaptersByGroup) {
            val all = state.chaptersByGroup.values.flatten()
            all.firstOrNull { it.uuid == state.lastReadChapterUuid }
                ?: state.chaptersByGroup["default"]?.firstOrNull()
                ?: all.firstOrNull()
        }

        fun openChapter(chapter: ChapterSummaryDto) {
            scope.launch {
                val startPage = state.chapterLastPageByUuid[chapter.uuid] ?: 0
                ReaderEntry.launch(
                    context = context,
                    params = ReaderEntry.LaunchParams(
                        comicPathWord = pathWord,
                        comicTitle = displayTitle,
                        comicCover = displayCover,
                        chapterUuid = chapter.uuid,
                        chapterName = chapter.name,
                        startPage = startPage,
                    ),
                )
            }
        }

        fun shareComic() {
            val shareUrl = "${CopyMangaConstants.SHARE_BASE_URL.trimEnd('/')}/comic/$pathWord"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "推荐漫画《$displayTitle》\n$shareUrl")
            }
            context.startActivity(Intent.createChooser(intent, "分享漫画"))
        }

        val heroSection: @Composable () -> Unit = {
            CmDetailHero(
                title = displayTitle,
                coverUrl = displayCover,
                topPadding = 68.dp,
                coverWidth = 124.dp,
                onCoverClick = {
                    if (displayCover.isNotBlank()) showCoverLightbox = true
                },
                metaContent = {
                    val authors = comic?.author.orEmpty()
                    if (authors.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            authors.forEach { author ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            onClick = {
                                                if (author.pathWord.isNotBlank()) {
                                                    navigator.push(
                                                        CopyMangaAuthorScreen(
                                                            authorPathWord = author.pathWord,
                                                            authorName = author.name,
                                                        ),
                                                    )
                                                }
                                            },
                                            onLongClick = { context.copyToClipboard("作者", author.name) },
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = author.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    } else if (initialAuthor.isNotBlank()) {
                        Text(
                            text = initialAuthor,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        val statusText = comic?.status?.display.orEmpty()
                        if (statusText.isNotBlank()) {
                            val isOngoing = comic?.status?.value == 0 || statusText.contains("连载") || statusText.contains("連載")
                            Surface(
                                shape = CircleShape,
                                color = if (isOngoing) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOngoing) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        val regionText = comic?.region?.display.orEmpty()
                        if (regionText.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = regionText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        val pop = comic?.popular ?: state.popular
                        if (pop > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = cm.flame,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = formatPopularCount(pop),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cm.flame,
                                )
                            }
                        }
                    }

                    val updated = comic?.datetimeUpdated.orEmpty()
                    val latestName = comic?.lastChapter?.name.orEmpty()
                    val metaLine = buildList {
                        if (updated.isNotBlank()) add("更新于 $updated")
                        if (latestName.isNotBlank()) add("最新 $latestName")
                    }.joinToString(" · ")
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        }

        val actionDockSection: @Composable () -> Unit = {
            DetailActionDock(
                hasChapters = resumeChapter != null,
                lastReadChapterName = state.lastReadChapterName,
                isLocalFavorite = state.isLocalFavorite,
                isCloudCollected = state.isCloudCollected,
                showComments = comic != null && comic.uuid.isNotBlank() && !comic.closeComment,
                onReadClick = {
                    if (resumeChapter != null) {
                        openChapter(resumeChapter)
                    } else {
                        context.toast("暂无可阅读章节")
                    }
                },
                onToggleFavorite = {
                    screenModel.toggleLocalFavorite { msg -> context.toast(msg) }
                },
                onToggleCloud = {
                    screenModel.toggleCloudCollect { msg -> context.toast(msg) }
                },
                onCommentsClick = {
                    if (comic != null && comic.uuid.isNotBlank()) {
                        navigator.push(
                            CopyMangaCommentsScreen(
                                targetType = CommentTargetType.COMIC,
                                targetId = comic.uuid,
                                title = displayTitle,
                                pathWordForLookup = pathWord,
                            ),
                        )
                    }
                },
                onDownloadBatch = { count ->
                    val targets = groupChapters
                        .filter { state.downloadStatusByUuid[it.uuid] != DownloadStatus.DONE }
                        .let { list -> if (count > 0) list.take(count) else list }
                    if (targets.isEmpty()) {
                        context.toast("当前分组章节均已离线")
                    } else {
                        targets.forEach { screenModel.enqueueChapterDownload(it) }
                        context.toast("已将 ${targets.size} 话加入离线下载队列")
                    }
                },
                onShareClick = ::shareComic,
            )
        }

        val synopsisSection: @Composable () -> Unit = {
            if (comic != null) {
                DetailSynopsisAndTags(
                    comic = comic,
                    expanded = descExpanded,
                    onToggleExpand = { descExpanded = !descExpanded },
                    onCopyAlias = { alias -> context.copyToClipboard("别名", alias) },
                    onTagClick = { tag ->
                        if (tag.pathWord.isNotBlank()) {
                            navigator.push(
                                CopyMangaFilterScreen(
                                    initialTheme = tag.pathWord,
                                    initialThemeName = tag.name,
                                ),
                            )
                        }
                    },
                )
            }
        }

        fun LazyListScope.chapterSectionItems() {
            item(key = "chapter_header") {
                ChapterDirectoryHeader(
                    totalCount = filteredChapters.size,
                    groupKeys = groupKeys,
                    groups = state.groups,
                    chaptersByGroup = state.chaptersByGroup,
                    resolvedGroupKey = resolvedGroupKey,
                    groupChapters = groupChapters,
                    selectedType = selectedType,
                    sortDescending = sortDescending,
                    isGridMode = isGridMode,
                    onSelectGroup = {
                        selectedGroupKey = it
                        selectedType = 0
                    },
                    onSelectType = { selectedType = it },
                    onToggleSort = { sortDescending = !sortDescending },
                    onToggleGrid = { isGridMode = !isGridMode },
                )
            }

            if (state.isChaptersLoading && filteredChapters.isEmpty()) {
                items(6, key = { "shimmer_$it" }) {
                    CopyMangaShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = 5.dp)
                            .height(58.dp),
                        shape = RoundedCornerShape(CmRadius.sm),
                    )
                }
            } else if (filteredChapters.isEmpty()) {
                item(key = "chapters_empty") {
                    CopyMangaEmptyView(message = "当前分组下暂无可显示的章节")
                }
            } else if (isGridMode) {
                val columns = when {
                    windowLayout.isLarge -> 6
                    useTwoPane -> 4
                    windowLayout.isTablet -> 5
                    else -> 4
                }
                val chunked = filteredChapters.chunked(columns)
                items(chunked, key = { row -> "grid_${row.first().uuid}" }) { rowChapters ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowChapters.forEach { chapter ->
                            ChapterGridCell(
                                chapter = chapter,
                                isRead = chapter.uuid in state.readChapterUuids,
                                isLastRead = chapter.uuid == state.lastReadChapterUuid,
                                isDownloaded = state.downloadStatusByUuid[chapter.uuid] == DownloadStatus.DONE,
                                onClick = { openChapter(chapter) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        val missing = columns - rowChapters.size
                        repeat(missing.coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else if (windowLayout.isLarge) {
                val chunked = filteredChapters.chunked(2)
                items(chunked, key = { row -> "list2_${row.first().uuid}" }) { rowChapters ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.xs),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowChapters.forEach { chapter ->
                            val isRead = chapter.uuid in state.readChapterUuids
                            val isLastRead = chapter.uuid == state.lastReadChapterUuid
                            val dlStatus = state.downloadStatusByUuid[chapter.uuid]
                            Box(modifier = Modifier.weight(1f)) {
                                ChapterListRow(
                                    chapter = chapter,
                                    isRead = isRead,
                                    isLastRead = isLastRead,
                                    downloadStatus = dlStatus,
                                    onClick = { openChapter(chapter) },
                                    onDownloadClick = {
                                        when (dlStatus) {
                                            DownloadStatus.DONE -> {
                                                screenModel.deleteChapterDownload(chapter.uuid)
                                                context.toast("已删除离线缓存：${chapter.name}")
                                            }
                                            DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                                                context.toast("正在下载中...")
                                            }
                                            else -> {
                                                screenModel.enqueueChapterDownload(chapter)
                                                context.toast("已加入离线下载：${chapter.name}")
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        if (rowChapters.size < 2) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredChapters, key = { it.uuid }) { chapter ->
                    val isRead = chapter.uuid in state.readChapterUuids
                    val isLastRead = chapter.uuid == state.lastReadChapterUuid
                    val dlStatus = state.downloadStatusByUuid[chapter.uuid]
                    ChapterListRow(
                        chapter = chapter,
                        isRead = isRead,
                        isLastRead = isLastRead,
                        downloadStatus = dlStatus,
                        onClick = { openChapter(chapter) },
                        onDownloadClick = {
                            when (dlStatus) {
                                DownloadStatus.DONE -> {
                                    screenModel.deleteChapterDownload(chapter.uuid)
                                    context.toast("已删除离线缓存：${chapter.name}")
                                }
                                DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                                    context.toast("正在下载中...")
                                }
                                else -> {
                                    screenModel.enqueueChapterDownload(chapter)
                                    context.toast("已加入离线下载：${chapter.name}")
                                }
                            }
                        },
                    )
                }
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                AnimatedVisibility(
                    visible = showFloatingContinue && resumeChapter != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(targetScale = 0.85f),
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { resumeChapter?.let(::openChapter) },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        text = {
                            Text(
                                text = if (state.lastReadChapterName.isNotBlank()) "继续阅读" else "开始阅读",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                if (state.isLoading && comic == null) {
                    DetailLoadingSkeleton()
                } else if (state.error != null && comic == null) {
                    CopyMangaErrorView(
                        message = state.error ?: "加载漫画详情失败",
                        onRetry = { screenModel.load(refresh = true) },
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else if (useTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(detailSidePaneWidth())
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 28.dp),
                        ) {
                            heroSection()
                            actionDockSection()
                            synopsisSection()
                        }
                        if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                            Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                        } else {
                            VerticalDivider(
                                thickness = 0.5.dp,
                                color = cm.cardBorder,
                            )
                        }
                        PullToRefreshBox(
                            isRefreshing = state.isRefreshing,
                            onRefresh = { screenModel.load(refresh = true) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 84.dp, bottom = 36.dp),
                            ) {
                                chapterSectionItems()
                            }
                        }
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { screenModel.load(refresh = true) },
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            item(key = "hero") { heroSection() }
                            item(key = "actions") { actionDockSection() }
                            item(key = "synopsis") { synopsisSection() }
                            chapterSectionItems()
                        }
                    }
                }

                // Scroll-aware dynamic frosted glass top bar
                val showSolidBar = scrolledPastHero || useTwoPane
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .then(
                            if (showSolidBar) {
                                Modifier.cmGlass(
                                    shape = RectangleShape,
                                    state = hazeState,
                                    blurRadius = 24.dp,
                                    tintAlpha = if (isDark) 0.72f else 0.80f,
                                    fallbackAlpha = 0.96f,
                                    showBorder = false,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = CmSpace.md, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CmGlassIconButton(
                                onClick = { navigator.pop() },
                                hazeState = hazeState,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "返回",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showSolidBar,
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                ) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            CmGlassIconButton(
                                onClick = { showQualityDialog = true },
                                hazeState = hazeState,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = "画质与线路",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            CmGlassIconButton(
                                onClick = { screenModel.load(refresh = true) },
                                hazeState = hazeState,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "刷新",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (showSolidBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.5.dp)
                                    .background(cm.cardBorder),
                            )
                        }
                    }
                }
            }
        }

        if (showQualityDialog) {
            ReaderQualityQuickDialog(
                onDismiss = { showQualityDialog = false },
                onApplied = { context.toast("画质与线路设置已更新") },
            )
        }

        if (showCoverLightbox && displayCover.isNotBlank()) {
            CoverLightboxDialog(
                coverUrl = displayCover,
                title = displayTitle,
                onDismiss = { showCoverLightbox = false },
            )
        }
    }

    companion object {
        private const val GROUP_ALL = "__all__"
    }
}

@Composable
private fun DetailActionDock(
    hasChapters: Boolean,
    lastReadChapterName: String,
    isLocalFavorite: Boolean,
    isCloudCollected: Boolean,
    showComments: Boolean,
    onReadClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleCloud: () -> Unit,
    onCommentsClick: () -> Unit,
    onDownloadBatch: (count: Int) -> Unit,
    onShareClick: () -> Unit,
) {
    var downloadMenuExpanded by remember { mutableStateOf(false) }
    val favScale by animateFloatAsState(
        targetValue = if (isLocalFavorite) 1.04f else 1f,
        animationSpec = CmMotion.bouncy,
        label = "detailFavScale",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmSpace.md, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Full-width Expressive Pill CTA
        Button(
            onClick = onReadClick,
            enabled = hasChapters,
            shape = CircleShape,
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = when {
                    !hasChapters -> "暂无章节"
                    lastReadChapterName.isNotBlank() -> "继续 · $lastReadChapterName"
                    else -> "开始阅读"
                },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Balanced 4-tile Action Dock
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ActionTile(
                icon = if (isLocalFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = if (isLocalFavorite) "已在书架" else "书架",
                highlighted = isLocalFavorite,
                onClick = onToggleFavorite,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = favScale
                        scaleY = favScale
                    },
            )
            ActionTile(
                icon = if (isCloudCollected) Icons.Outlined.CloudDone else Icons.Outlined.CloudQueue,
                label = if (isCloudCollected) "云端已藏" else "云收藏",
                highlighted = isCloudCollected,
                onClick = onToggleCloud,
                modifier = Modifier.weight(1f),
            )
            if (showComments) {
                ActionTile(
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    label = "评论",
                    highlighted = false,
                    onClick = onCommentsClick,
                    modifier = Modifier.weight(1f),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                ActionTile(
                    icon = Icons.Outlined.Download,
                    label = "离线",
                    highlighted = false,
                    onClick = { downloadMenuExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(
                    expanded = downloadMenuExpanded,
                    onDismissRequest = { downloadMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("下载未离线前 5 话") },
                        onClick = {
                            downloadMenuExpanded = false
                            onDownloadBatch(5)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("下载当前分组全部") },
                        onClick = {
                            downloadMenuExpanded = false
                            onDownloadBatch(-1)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("分享漫画链接") },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            downloadMenuExpanded = false
                            onShareClick()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    val shape = RoundedCornerShape(CmRadius.md)
    val bgColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "actionTileBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "actionTileContent",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(
                width = 0.5.dp,
                color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else cm.cardBorder,
                shape = shape,
            )
            .cmPressable(pressedScale = 0.95f, onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSynopsisAndTags(
    comic: ComicDetailDto,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyAlias: (String) -> Unit,
    onTagClick: (app.copymanga.core.network.dto.NamedPathDto) -> Unit,
) {
    val cm = MaterialTheme.cm
    val cardBg = MaterialTheme.colorScheme.surfaceContainerLow
    val parsed = remember(comic.brief) { parseCopyMangaDescription(comic.brief) }
    val briefText = parsed.brief.ifBlank { comic.brief }.trim()
    val cleanThemes = remember(comic.theme) {
        val allowed = filterCopyMangaTags(comic.theme.map { it.name }).toSet()
        comic.theme.filter { it.name.trim() in allowed }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmSpace.md, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val alias = comic.alias?.trim().orEmpty()
        if (alias.isNotBlank() && alias != comic.name.trim()) {
            Text(
                text = "别名：$alias",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) 4 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onCopyAlias(alias) }
                    .padding(vertical = 2.dp),
            )
        }

        if (briefText.isNotBlank()) {
            val shape = RoundedCornerShape(CmRadius.md)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(cardBg)
                    .border(0.5.dp, cm.cardBorder, shape)
                    .clickable(onClick = onToggleExpand)
                    .padding(CmSpace.md)
                    .animateContentSize(),
            ) {
                Box {
                    Text(
                        text = briefText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        maxLines = if (expanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!expanded && briefText.length > 65) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, cardBg),
                                    ),
                                ),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (expanded) "收起简介" else "展开全文",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (cleanThemes.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cleanThemes.forEach { tag ->
                    CmChip(
                        label = "# ${tag.name}",
                        selected = false,
                        onClick = { onTagClick(tag) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterDirectoryHeader(
    totalCount: Int,
    groupKeys: List<String>,
    groups: Map<String, GroupMetaDto>,
    chaptersByGroup: Map<String, List<ChapterSummaryDto>>,
    resolvedGroupKey: String,
    groupChapters: List<ChapterSummaryDto>,
    selectedType: Int,
    sortDescending: Boolean,
    isGridMode: Boolean,
    onSelectGroup: (String) -> Unit,
    onSelectType: (Int) -> Unit,
    onToggleSort: () -> Unit,
    onToggleGrid: () -> Unit,
) {
    val cm = MaterialTheme.cm
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = CmSpace.md, end = CmSpace.md, top = 14.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "章节目录",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(0.5.dp, cm.cardBorder, CircleShape)
                        .cmPressable(onClick = onToggleSort),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (sortDescending) "倒序" else "正序",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(0.5.dp, cm.cardBorder, CircleShape)
                        .cmPressable(onClick = onToggleGrid),
                ) {
                    Icon(
                        imageVector = if (isGridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = if (isGridMode) "切换列表视图" else "切换网格视图",
                        modifier = Modifier
                            .padding(7.dp)
                            .size(17.dp),
                    )
                }
            }
        }

        if (groupKeys.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groupKeys.forEach { key ->
                    val groupLabel = groups[key]?.name?.ifBlank { key } ?: key
                    val count = chaptersByGroup[key]?.size ?: 0
                    CmChip(
                        label = "$groupLabel ($count)",
                        selected = resolvedGroupKey == key,
                        onClick = { onSelectGroup(key) },
                    )
                }
                CmChip(
                    label = "全部 (${chaptersByGroup.values.sumOf { it.size }})",
                    selected = resolvedGroupKey == "__all__",
                    onClick = { onSelectGroup("__all__") },
                )
            }
        }

        val typeCounts = remember(groupChapters) {
            mapOf(
                1 to groupChapters.count { it.type == 1 },
                2 to groupChapters.count { it.type == 2 },
                3 to groupChapters.count { it.type == 3 },
            )
        }
        val activeTypes = typeCounts.count { it.value > 0 }
        if (activeTypes > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CmChip(label = "全部", selected = selectedType == 0, onClick = { onSelectType(0) })
                if ((typeCounts[1] ?: 0) > 0) {
                    CmChip(label = "话 (${typeCounts[1]})", selected = selectedType == 1, onClick = { onSelectType(1) })
                }
                if ((typeCounts[2] ?: 0) > 0) {
                    CmChip(label = "卷 (${typeCounts[2]})", selected = selectedType == 2, onClick = { onSelectType(2) })
                }
                if ((typeCounts[3] ?: 0) > 0) {
                    CmChip(label = "番外 (${typeCounts[3]})", selected = selectedType == 3, onClick = { onSelectType(3) })
                }
            }
        }
    }
}

@Composable
private fun ChapterGridCell(
    chapter: ChapterSummaryDto,
    isRead: Boolean,
    isLastRead: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    val shape = RoundedCornerShape(CmRadius.sm)
    val bgColor = when {
        isLastRead -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        isLastRead -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> cm.cardBorder
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bgColor)
            .border(0.75.dp, borderColor, shape)
            .cmPressable(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 6.dp),
    ) {
        Text(
            text = chapter.name.ifBlank { "${chapter.index + 1}" },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
            ),
            color = when {
                isLastRead -> MaterialTheme.colorScheme.onPrimaryContainer
                isRead -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (isDownloaded) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun ChapterListRow(
    chapter: ChapterSummaryDto,
    isRead: Boolean,
    isLastRead: Boolean,
    downloadStatus: DownloadStatus?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
) {
    val cm = MaterialTheme.cm
    val shape = RoundedCornerShape(CmRadius.md)
    val bgColor = when {
        isLastRead -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isLastRead) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        cm.cardBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmSpace.md, vertical = 4.dp)
            .clip(shape)
            .background(bgColor)
            .border(0.6.dp, borderColor, shape)
            .cmPressable(pressedScale = 0.985f, onClick = onClick)
            .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isLastRead) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = "续读",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isRead && !isLastRead) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val meta = buildList {
                if (chapter.datetimeCreated.isNotBlank()) add(chapter.datetimeCreated)
                if (chapter.size > 0) add("${chapter.size} 页")
                if (downloadStatus == DownloadStatus.DONE) add("已离线")
            }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isRead) {
                Icon(
                    imageVector = Icons.Rounded.Done,
                    contentDescription = "已读",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onDownloadClick) {
                when (downloadStatus) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        CmLoading(size = 18.dp)
                    }
                    DownloadStatus.DONE -> {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "已离线（点击删除）",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "离线下载本话",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverLightboxDialog(
    coverUrl: String,
    title: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.90f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = coverUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(CmRadius.lg))
                    .shadow(16.dp, RoundedCornerShape(CmRadius.lg)),
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun DetailLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 68.dp, start = CmSpace.md, end = CmSpace.md),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CopyMangaShimmerBlock(
                modifier = Modifier
                    .width(124.dp)
                    .aspectRatio(0.72f),
                shape = RoundedCornerShape(CmRadius.md),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.85f).height(26.dp), shape = RoundedCornerShape(8.dp))
                CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.55f).height(22.dp), shape = CircleShape)
                CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.70f).height(20.dp), shape = CircleShape)
            }
        }
        CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth().height(50.dp), shape = CircleShape)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(4) {
                CopyMangaShimmerBlock(
                    modifier = Modifier.weight(1f).height(62.dp),
                    shape = RoundedCornerShape(CmRadius.md),
                )
            }
        }
        CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth().height(92.dp), shape = RoundedCornerShape(CmRadius.md))
        repeat(4) {
            CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(CmRadius.md))
        }
    }
}

class ComicDetailScreenModel(
    private val pathWord: String,
    private val initialTitle: String,
    private val initialCover: String,
    private val initialAuthor: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val bookshelfRepository: BookshelfRepository = koinGet(),
    private val historyRepository: HistoryRepository = koinGet(),
    private val downloadRepository: DownloadRepository = koinGet(),
    private val downloadManager: DownloadManager = koinGet(),
) : StateScreenModel<ComicDetailScreenModel.State>(State()) {

    init {
        screenModelScope.launch {
            bookshelfRepository.observeItem(MediaType.COMIC, pathWord).collect { item ->
                mutableState.update { it.copy(isLocalFavorite = item?.favorite == 1L) }
            }
        }
        screenModelScope.launch {
            bookshelfRepository.observeChapters(pathWord).collect { rows ->
                val readSet = rows.filter { it.read == 1L }.mapTo(HashSet()) { it.chapter_uuid }
                val pageMap = rows.associate { it.chapter_uuid to it.last_page_read.toInt() }
                mutableState.update {
                    it.copy(
                        readChapterUuids = readSet,
                        chapterLastPageByUuid = pageMap,
                    )
                }
            }
        }
        screenModelScope.launch {
            downloadRepository.observeForMedia(MediaType.COMIC, pathWord).collect { tasks ->
                val map = tasks.associate { it.item_id to DownloadStatus.fromValue(it.status.toInt()) }
                mutableState.update { it.copy(downloadStatusByUuid = map) }
            }
        }
        screenModelScope.launch {
            historyRepository.observeItem(MediaType.COMIC, pathWord).collect { row ->
                if (row != null) {
                    mutableState.update {
                        it.copy(
                            lastReadChapterUuid = row.item_id,
                            lastReadChapterName = row.item_name,
                        )
                    }
                }
            }
        }
        load(refresh = false)
    }

    private var loadJob: kotlinx.coroutines.Job? = null

    fun load(refresh: Boolean) {
        loadJob?.cancel()
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refresh && it.comic == null,
                    isRefreshing = refresh,
                    isChaptersLoading = true,
                    error = null,
                )
            }
            val detailResult = runCatching { apiService.getComicDetail(pathWord) }
            val detail = detailResult.getOrNull()
            if (detail == null) {
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isChaptersLoading = false,
                        error = detailResult.exceptionOrNull()?.message ?: "加载漫画详情失败",
                    )
                }
                return@launch
            }

            val groupEntries = detail.groups.ifEmpty {
                mapOf("default" to GroupMetaDto(pathWord = "default", name = "默认"))
            }
            mutableState.update {
                it.copy(
                    isLoading = false,
                    comic = detail.comic,
                    groups = groupEntries,
                    popular = detail.popular,
                    isCloudCollected = (detail.collect ?: 0) > 0,
                )
            }

            coroutineScope {
                val cloudDeferred = if (preferences.isLoggedIn()) {
                    async { runCatching { apiService.getComicCloudQuery(pathWord) }.getOrNull() }
                } else {
                    null
                }
                val groupDeferreds = groupEntries.entries.map { (groupKey, meta) ->
                    async {
                        val key = meta.pathWord.ifBlank { groupKey }
                        key to fetchAllGroupChapters(key)
                    }
                }

                val cloud = cloudDeferred?.await()
                val chaptersMap = groupDeferreds.awaitAll().toMap()

                val rowsToCache = chaptersMap.flatMap { (groupKey, list) ->
                    val groupName = groupEntries[groupKey]?.name?.ifBlank { groupKey } ?: "默认"
                    list.map { ch ->
                        Comic_chapter(
                            comic_path_word = pathWord,
                            chapter_uuid = ch.uuid,
                            group_path_word = groupKey,
                            group_name = groupName,
                            chapter_type = ch.type.toLong(),
                            name = ch.name,
                            ordered = ch.ordered,
                            chapter_index = ch.index.toLong(),
                            upload_date = 0L,
                            read = 0L,
                            bookmark = 0L,
                            last_page_read = 0L,
                            total_pages = ch.size.toLong(),
                        )
                    }
                }
                if (rowsToCache.isNotEmpty()) {
                    runCatching { bookshelfRepository.upsertChapters(rowsToCache) }
                }

                mutableState.update { prev ->
                    prev.copy(
                        isRefreshing = false,
                        isChaptersLoading = false,
                        chaptersByGroup = chaptersMap,
                        isCloudCollected = cloud?.collect?.let { it > 0 } ?: prev.isCloudCollected,
                        lastReadChapterUuid = prev.lastReadChapterUuid.ifBlank {
                            cloud?.browse?.chapterUuid.orEmpty()
                        },
                        lastReadChapterName = prev.lastReadChapterName.ifBlank {
                            cloud?.browse?.chapterName.orEmpty()
                        },
                    )
                }
            }
        }
    }

    private suspend fun fetchAllGroupChapters(groupPathWord: String): List<ChapterSummaryDto> {
        val result = mutableListOf<ChapterSummaryDto>()
        var offset = 0
        val pageSize = 200
        while (offset < 4000) {
            val page = runCatching {
                apiService.getComicChapters(
                    pathWord = pathWord,
                    groupPathWord = groupPathWord,
                    limit = pageSize,
                    offset = offset,
                )
            }.getOrNull() ?: break
            if (page.list.isEmpty()) break
            result.addAll(page.list)
            offset += page.list.size
            if (result.size >= page.total || page.list.size < pageSize) break
        }
        return result
    }

    fun toggleLocalFavorite(onToast: (String) -> Unit) {
        screenModelScope.launch {
            val comic = state.value.comic
            val nextFav = !state.value.isLocalFavorite
            bookshelfRepository.upsertItem(
                type = MediaType.COMIC,
                pathWord = pathWord,
                uuid = comic?.uuid.orEmpty(),
                title = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord },
                cover = comic?.cover?.ifBlank { initialCover } ?: initialCover,
                author = comic?.author?.joinToString(" / ") { it.name }?.ifBlank { initialAuthor } ?: initialAuthor,
                status = comic?.status?.value?.toLong() ?: 0L,
                favorite = nextFav,
                lastChapterName = comic?.lastChapter?.name.orEmpty(),
            )
            onToast(if (nextFav) "已加入本地书架" else "已移出本地书架")
        }
    }

    fun toggleCloudCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝账号")
            return
        }
        val comicUuid = state.value.comic?.uuid.orEmpty()
        if (comicUuid.isBlank()) {
            onToast("漫画信息尚未加载完成")
            return
        }
        val target = !state.value.isCloudCollected
        screenModelScope.launch {
            runCatching { apiService.collectComic(comicId = comicUuid, isCollect = target) }
                .onSuccess {
                    mutableState.update { it.copy(isCloudCollected = target) }
                    onToast(if (target) "已加入云端书架" else "已取消云端收藏")
                }
                .onFailure { err ->
                    onToast(err.message ?: "操作失败")
                }
        }
    }

    fun enqueueChapterDownload(chapter: ChapterSummaryDto) {
        downloadManager.enqueueComicChapter(
            comicPathWord = pathWord,
            chapterUuid = chapter.uuid,
            chapterName = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
        )
    }

    fun deleteChapterDownload(chapterUuid: String) {
        downloadManager.deleteDownload(pathWord, chapterUuid)
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val isChaptersLoading: Boolean = true,
        val comic: ComicDetailDto? = null,
        val popular: Long = 0L,
        val groups: Map<String, GroupMetaDto> = emptyMap(),
        val chaptersByGroup: Map<String, List<ChapterSummaryDto>> = emptyMap(),
        val isLocalFavorite: Boolean = false,
        val isCloudCollected: Boolean = false,
        val lastReadChapterUuid: String = "",
        val lastReadChapterName: String = "",
        val readChapterUuids: Set<String> = emptySet(),
        val chapterLastPageByUuid: Map<String, Int> = emptyMap(),
        val downloadStatusByUuid: Map<String, DownloadStatus> = emptyMap(),
        val error: String? = null,
    )
}

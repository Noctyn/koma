package app.copymanga.client.ui.detail

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.ReaderQualityQuickDialog
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.ui.discover.CopyMangaAuthorScreen
import app.copymanga.client.ui.discover.CopyMangaFilterScreen
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.copyToClipboard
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

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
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

        var selectedGroupKey by rememberSaveable(pathWord) { mutableStateOf("default") }
        var selectedType by rememberSaveable(pathWord) { mutableIntStateOf(0) } // 0=全部 1=话 2=卷 3=番外
        var sortDescending by rememberSaveable(pathWord) { mutableStateOf(true) }
        var descExpanded by rememberSaveable(pathWord) { mutableStateOf(false) }
        var showQualityDialog by remember { mutableStateOf(false) }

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

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                if (state.isLoading && comic == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                } else if (state.error != null && comic == null) {
                    CopyMangaErrorView(
                        message = state.error ?: "加载漫画详情失败",
                        onRetry = { screenModel.load(refresh = true) },
                    )
                } else {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { screenModel.load(refresh = true) },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 32.dp),
                        ) {
                            item(key = "hero") {
                                CmDetailHero(
                                    title = displayTitle,
                                    coverUrl = displayCover,
                                    topPadding = 68.dp,
                                    metaContent = {
                                        val authors = comic?.author.orEmpty()
                                        if (authors.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                authors.forEach { author ->
                                                    Text(
                                                        text = author.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.Medium,
                                                        ),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.clickable {
                                                            if (author.pathWord.isNotBlank()) {
                                                                navigator.push(
                                                                    CopyMangaAuthorScreen(
                                                                        authorPathWord = author.pathWord,
                                                                        authorName = author.name,
                                                                    ),
                                                                )
                                                            }
                                                        },
                                                    )
                                                }
                                            }
                                        } else if (initialAuthor.isNotBlank()) {
                                            Text(
                                                text = initialAuthor,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            val statusText = comic?.status?.display.orEmpty()
                                            if (statusText.isNotBlank()) {
                                                MetaBadge(text = statusText)
                                            }
                                            val regionText = comic?.region?.display.orEmpty()
                                            if (regionText.isNotBlank()) {
                                                MetaBadge(text = regionText)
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
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                        val updated = comic?.datetimeUpdated.orEmpty()
                                        if (updated.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "更新于 $updated",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    footerContent = {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            // Primary action: continue or start reading
                                            val resumeChapter = remember(
                                                state.lastReadChapterUuid,
                                                state.chaptersByGroup,
                                            ) {
                                                val all = state.chaptersByGroup.values.flatten()
                                                all.firstOrNull { it.uuid == state.lastReadChapterUuid }
                                                    ?: state.chaptersByGroup["default"]?.firstOrNull()
                                                    ?: all.firstOrNull()
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Button(
                                                    onClick = {
                                                        if (resumeChapter != null) {
                                                            openChapter(resumeChapter)
                                                        } else {
                                                            context.toast("暂无可阅读章节")
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1.25f),
                                                    shape = RoundedCornerShape(CmRadius.md),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (state.lastReadChapterName.isNotBlank()) {
                                                            "继续 · ${state.lastReadChapterName}"
                                                        } else {
                                                            "开始阅读"
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        screenModel.toggleLocalFavorite { msg ->
                                                            context.toast(msg)
                                                        }
                                                    },
                                                    modifier = Modifier.weight(0.9f),
                                                    shape = RoundedCornerShape(CmRadius.md),
                                                ) {
                                                    Icon(
                                                        imageVector = if (state.isLocalFavorite) {
                                                            Icons.Rounded.Bookmark
                                                        } else {
                                                            Icons.Rounded.BookmarkBorder
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (state.isLocalFavorite) "已在书架" else "加入书架")
                                                }
                                            }

                                            // Secondary quick actions
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                CmChip(
                                                    label = if (state.isCloudCollected) "云端已收藏" else "云端收藏",
                                                    selected = state.isCloudCollected,
                                                    onClick = {
                                                        screenModel.toggleCloudCollect { msg ->
                                                            context.toast(msg)
                                                        }
                                                    },
                                                )
                                                if (comic != null && comic.uuid.isNotBlank() && !comic.closeComment) {
                                                    CmChip(
                                                        label = "漫画评论",
                                                        selected = false,
                                                        onClick = {
                                                            navigator.push(
                                                                CopyMangaCommentsScreen(
                                                                    targetType = CommentTargetType.COMIC,
                                                                    targetId = comic.uuid,
                                                                    title = displayTitle,
                                                                    pathWordForLookup = pathWord,
                                                                ),
                                                            )
                                                        },
                                                    )
                                                }
                                                CmChip(
                                                    label = "画质/线路",
                                                    selected = false,
                                                    onClick = { showQualityDialog = true },
                                                )
                                            }
                                        }
                                    },
                                )
                            }

                            // Description & Themes
                            if (comic != null) {
                                item(key = "desc") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CmSpace.md, vertical = CmSpace.sm),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (!comic.alias.isNullOrBlank()) {
                                            Text(
                                                text = "别名：${comic.alias}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.clickable {
                                                    context.copyToClipboard("别名", comic.alias.orEmpty())
                                                },
                                            )
                                        }
                                        val parsed = remember(comic.brief) {
                                            parseCopyMangaDescription(comic.brief)
                                        }
                                        val briefText = parsed.brief.ifBlank { comic.brief }
                                        if (briefText.isNotBlank()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(CmRadius.md))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                    .border(0.5.dp, cm.cardBorder, RoundedCornerShape(CmRadius.md))
                                                    .clickable { descExpanded = !descExpanded }
                                                    .padding(CmSpace.md)
                                                    .animateContentSize(),
                                            ) {
                                                Text(
                                                    text = briefText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                                    maxLines = if (descExpanded) Int.MAX_VALUE else 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 4.dp),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = if (descExpanded) "收起简介" else "展开简介",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    Icon(
                                                        imageVector = if (descExpanded) {
                                                            Icons.Rounded.ExpandLess
                                                        } else {
                                                            Icons.Rounded.ExpandMore
                                                        },
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (comic.theme.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                comic.theme.forEach { tag ->
                                                    CmChip(
                                                        label = tag.name,
                                                        selected = false,
                                                        onClick = {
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
                                        }
                                    }
                                }
                            }

                            // Chapter header + Group/Type filter bar
                            item(key = "chapter_header") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CmSpace.md, vertical = CmSpace.sm),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "章节目录 (${filteredChapters.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .cmPressable { sortDescending = !sortDescending },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                                    }

                                    if (groupKeys.size > 1) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            groupKeys.forEach { key ->
                                                val groupLabel = state.groups[key]?.name?.ifBlank { key } ?: key
                                                val count = state.chaptersByGroup[key]?.size ?: 0
                                                CmChip(
                                                    label = "$groupLabel ($count)",
                                                    selected = resolvedGroupKey == key,
                                                    onClick = { selectedGroupKey = key },
                                                )
                                            }
                                            CmChip(
                                                label = "全部 (${state.chaptersByGroup.values.sumOf { it.size }})",
                                                selected = resolvedGroupKey == GROUP_ALL,
                                                onClick = { selectedGroupKey = GROUP_ALL },
                                            )
                                        }
                                    }

                                    val hasMultipleTypes = remember(groupChapters) {
                                        groupChapters.map { it.type }.distinct().size > 1
                                    }
                                    if (hasMultipleTypes) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf(0 to "全部", 1 to "话", 2 to "卷", 3 to "番外").forEach { (typeId, label) ->
                                                CmChip(
                                                    label = label,
                                                    selected = selectedType == typeId,
                                                    onClick = { selectedType = typeId },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (state.isChaptersLoading && filteredChapters.isEmpty()) {
                                item(key = "chapters_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 32.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CmLoading(size = 32.dp)
                                    }
                                }
                            } else if (filteredChapters.isEmpty()) {
                                item(key = "chapters_empty") {
                                    CopyMangaEmptyView(
                                        message = "当前分组下暂无可显示的章节",
                                    )
                                }
                            } else {
                                items(filteredChapters, key = { it.uuid }) { chapter ->
                                    val isRead = chapter.uuid in state.readChapterUuids
                                    val isLastRead = chapter.uuid == state.lastReadChapterUuid
                                    val dlStatus = state.downloadStatusByUuid[chapter.uuid]
                                    ChapterRow(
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
                    }
                }

                // Floating glass back & refresh buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = CmSpace.md, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CmGlassIconButton(onClick = { navigator.pop() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CmGlassIconButton(onClick = { showQualityDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.HighQuality,
                                contentDescription = "画质与线路",
                            )
                        }
                        CmGlassIconButton(onClick = { screenModel.load(refresh = true) }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新",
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
    }

    companion object {
        private const val GROUP_ALL = "__all__"
    }
}

@Composable
private fun MetaBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun ChapterRow(
    chapter: ChapterSummaryDto,
    isRead: Boolean,
    isLastRead: Boolean,
    downloadStatus: DownloadStatus?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
) {
    val cm = MaterialTheme.cm
    val shape = RoundedCornerShape(CmRadius.sm)
    val bgColor = when {
        isLastRead -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmSpace.md, vertical = 4.dp)
            .clip(shape)
            .background(bgColor)
            .border(0.5.dp, cm.cardBorder, shape)
            .cmPressable(pressedScale = 0.985f, onClick = onClick)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isLastRead) {
                    Text(
                        text = "上次阅读",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isRead && !isLastRead) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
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
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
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

    fun load(refresh: Boolean) {
        screenModelScope.launch {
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

            // Load cloud status (if logged in) & all group chapters concurrently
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

                // Cache chapters in SQLDelight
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

    suspend fun recordChapterOpen(chapter: ChapterSummaryDto) {
        val comic = state.value.comic
        historyRepository.recordProgress(
            type = MediaType.COMIC,
            pathWord = pathWord,
            title = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord },
            cover = comic?.cover?.ifBlank { initialCover } ?: initialCover,
            itemId = chapter.uuid,
            itemName = chapter.name,
            positionValue = 0L,
            totalValue = chapter.size.toLong(),
        )
        runCatching {
            bookshelfRepository.markChapterRead(pathWord, chapter.uuid, true)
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

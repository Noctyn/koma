package app.copymanga.client.ui.download

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.koinGet
import app.copymanga.core.data.db.Download_task
import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.download.DownloadManager
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.cmPressable
import app.copymanga.feature.reader.ReaderEntry
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object DownloadQueueScreen : CmScreen() {

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val downloadRepo: DownloadRepository = remember { koinGet() }
        val downloadManager: DownloadManager = remember { koinGet() }
        val bookshelfRepo: BookshelfRepository = remember { koinGet() }
        val historyRepo: HistoryRepository = remember { koinGet() }
        val storage = remember { ChapterStorage(context.applicationContext) }

        val tasks by remember { downloadRepo.observeAll() }.collectAsState(initial = emptyList())
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        var selectedFilter by rememberSaveable { mutableStateOf(DownloadQueueFilter.ALL) }
        var metaByPath by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
        var chapterProgress by remember { mutableStateOf<Map<String, Pair<Int, Boolean>>>(emptyMap()) }
        var storageSummary by remember { mutableStateOf<Pair<Int, Long>>(0 to 0L) }

        var confirmDialog by remember { mutableStateOf<DownloadActionConfirm?>(null) }

        LaunchedEffect(tasks) {
            val pathWords = tasks.map { it.path_word }.distinct()
            val missing = pathWords.filter { !metaByPath.containsKey(it) }
            if (missing.isNotEmpty()) {
                val resolved = metaByPath.toMutableMap()
                for (pw in missing) {
                    val shelf = runCatching { bookshelfRepo.getItem(MediaType.COMIC, pw) }.getOrNull()
                    val hist = if (shelf == null) runCatching { historyRepo.getItem(MediaType.COMIC, pw) }.getOrNull() else null
                    val title = shelf?.title?.takeIf(String::isNotBlank) ?: hist?.title.orEmpty()
                    val cover = shelf?.cover?.takeIf(String::isNotBlank) ?: hist?.cover.orEmpty()
                    resolved[pw] = title to cover
                }
                metaByPath = resolved
            }
            // Load local chapter progress for offline continue-reading resume pages
            val progressMap = mutableMapOf<String, Pair<Int, Boolean>>()
            for (pw in pathWords) {
                val rows = runCatching { bookshelfRepo.getChapters(pw) }.getOrDefault(emptyList())
                rows.forEach { row ->
                    progressMap[row.chapter_uuid] = Pair(row.last_page_read.toInt(), row.read == 1L)
                }
            }
            chapterProgress = progressMap
            storageSummary = withContext(Dispatchers.IO) { storage.getOfflineStorageSummary() }
        }

        val titlesMap = remember(metaByPath) { metaByPath.mapValues { it.value.first } }
        val coversMap = remember(metaByPath) { metaByPath.mapValues { it.value.second } }
        val groups = remember(tasks, selectedFilter, titlesMap, coversMap) {
            groupDownloadTasks(tasks, selectedFilter, titlesMap, coversMap)
        }
        val failedTasks = remember(tasks) { resolveFailedRetryTasks(tasks) }
        val doneTaskCount = remember(tasks) { tasks.count { it.status == DownloadStatus.DONE.value.toLong() } }

        fun retryTasks(list: List<Download_task>) {
            list.forEach { t ->
                downloadManager.enqueueComicChapter(
                    comicPathWord = t.path_word,
                    chapterUuid = t.item_id,
                    chapterName = t.item_name.ifBlank { t.item_id },
                )
            }
            if (list.isNotEmpty()) feedback.show("已重新加入 ${list.size} 个下载任务")
        }

        fun removeTaskFiles(task: Download_task) {
            if (task.media_type == MediaType.COMIC.value) {
                downloadManager.deleteDownload(task.path_word, task.item_id)
            } else {
                scope.launch {
                    downloadRepo.deleteTask(MediaType.fromValue(task.media_type), task.path_word, task.item_id)
                }
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "离线下载",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    contentMaxWidth = 900.dp,
                    actions = {
                        if (doneTaskCount > 0) {
                            IconButton(onClick = {
                                confirmDialog = DownloadActionConfirm(
                                    title = "清除完成记录？",
                                    text = "仅清除队列中已完成任务的记录，不会删除已下载到本地的图片文件，已下载章节仍可正常离线阅读。",
                                    confirmText = "清除记录",
                                    destructive = false,
                                    action = { scope.launch { downloadRepo.clearCompleted() } },
                                )
                            }) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = "清除完成记录（不删除文件）")
                            }
                        }
                    },
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 900.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.heightIn(min = 54.dp),
                    ) {
                        items(DownloadQueueFilter.entries, key = { it.name }) { filter ->
                            val label = if (filter == DownloadQueueFilter.ERROR && failedTasks.isNotEmpty()) {
                                "${filter.label} (${failedTasks.size})"
                            } else {
                                filter.label
                            }
                            CmChip(
                                label = label,
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                            )
                        }
                    }

                    if (tasks.isEmpty()) {
                        CopyMangaEmptyView(
                            message = "暂无离线下载任务\n在漫画详情页点击章节右侧下载按钮即可离线缓存",
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(CmSpace.md),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "download_summary_card", contentType = "download_summary") {
                                CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(CmSpace.md),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "离线缓存 ${formatStorageSize(storageSummary.second)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = "已离线 ${storageSummary.first} 章 · 队列完成 $doneTaskCount/${tasks.size}" +
                                                    if (failedTasks.isNotEmpty()) " · 失败 ${failedTasks.size} 项" else "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (failedTasks.isNotEmpty()) {
                                            TextButton(
                                                onClick = { retryTasks(failedTasks) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("全部重试", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }

                            if (groups.isEmpty()) {
                                item(key = "filter_empty", contentType = "empty") {
                                    CopyMangaEmptyView(
                                        message = "当前状态下暂无下载任务",
                                        actionLabel = "查看全部",
                                        onAction = { selectedFilter = DownloadQueueFilter.ALL },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = CmSpace.lg),
                                    )
                                }
                            } else {
                                itemsIndexed(groups, key = { _, group -> group.pathWord }, contentType = { _, _ -> "download_work_group" }) { _, group ->
                                    CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = CmSpace.md, end = CmSpace.md, top = CmSpace.md, bottom = CmSpace.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            AsyncImage(
                                                model = group.cover,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(44.dp)
                                                    .aspectRatio(0.72f)
                                                    .clip(RoundedCornerShape(CmRadius.sm))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = group.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "本列表 ${group.doneCount}/${group.tasks.size} 完成" +
                                                        (if (group.activeCount > 0) " · 进行/等待 ${group.activeCount}" else "") +
                                                        (if (group.failedCount > 0) " · 失败 ${group.failedCount}" else ""),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (group.failedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (group.failedCount > 0) {
                                                TextButton(
                                                    onClick = { retryTasks(group.tasks.filter { it.status == DownloadStatus.ERROR.value.toLong() }) },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                ) {
                                                    Text("重试失败", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }

                                        group.tasks.forEachIndexed { index, task ->
                                            if (index > 0) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(horizontal = CmSpace.md),
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                )
                                            }
                                            DownloadTaskRow(
                                                task = task,
                                                groupTitle = group.title,
                                                groupCover = group.cover,
                                                savedProgress = chapterProgress[task.item_id],
                                                reducedMotion = reducedMotion,
                                                onOpenOffline = { startPage ->
                                                    ReaderEntry.launch(
                                                        context,
                                                        ReaderEntry.LaunchParams(
                                                            comicPathWord = task.path_word,
                                                            comicTitle = group.title,
                                                            comicCover = group.cover,
                                                            chapterUuid = task.item_id,
                                                            chapterName = task.item_name,
                                                            startPage = startPage,
                                                        ),
                                                    )
                                                },
                                                onOpenWorkDetail = {
                                                    scope.launch {
                                                        CopyMangaNavigator.openComic(
                                                            navigator = navigator,
                                                            pathWord = task.path_word,
                                                            title = group.title,
                                                            cover = group.cover,
                                                        )
                                                    }
                                                },
                                                onRetry = {
                                                    retryTasks(listOf(task))
                                                },
                                                onConfirmCancel = {
                                                    confirmDialog = DownloadActionConfirm(
                                                        title = "取消下载？",
                                                        text = "将取消下载并清理「${task.item_name}」未完成的任务与临时文件。",
                                                        confirmText = "取消下载",
                                                        destructive = true,
                                                        action = { removeTaskFiles(task) },
                                                    )
                                                },
                                                onConfirmDeleteFiles = {
                                                    confirmDialog = DownloadActionConfirm(
                                                        title = "删除离线文件？",
                                                        text = "将从本机移除《${group.title}》的「${task.item_name}」图片文件。",
                                                        confirmText = "删除文件",
                                                        destructive = true,
                                                        action = { removeTaskFiles(task) },
                                                    )
                                                },
                                                onRemoveFailedRecord = { removeTaskFiles(task) },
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

        val dialogData = confirmDialog
        if (dialogData != null) {
            CmConfirmDialog(
                title = dialogData.title,
                text = dialogData.text,
                confirmText = dialogData.confirmText,
                destructive = dialogData.destructive,
                onConfirm = {
                    dialogData.action()
                    confirmDialog = null
                },
                onDismiss = { confirmDialog = null },
            )
        }
    }
}

private data class DownloadActionConfirm(
    val title: String,
    val text: String,
    val confirmText: String,
    val destructive: Boolean,
    val action: () -> Unit,
)

@Composable
private fun DownloadTaskRow(
    task: Download_task,
    groupTitle: String,
    groupCover: String,
    savedProgress: Pair<Int, Boolean>?,
    reducedMotion: Boolean,
    onOpenOffline: (startPage: Int) -> Unit,
    onOpenWorkDetail: () -> Unit,
    onRetry: () -> Unit,
    onConfirmCancel: () -> Unit,
    onConfirmDeleteFiles: () -> Unit,
    onRemoveFailedRecord: () -> Unit,
) {
    val status = DownloadStatus.fromValue(task.status.toInt())
    val isActive = status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED
    val ratio = if (task.total_count > 0L) {
        (task.downloaded_count.toFloat() / task.total_count.toFloat()).coerceIn(0f, 1f)
    } else {
        if (status == DownloadStatus.DONE) 1f else 0f
    }
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.snap() else tween(220),
        label = "taskProgress",
    )

    val statusLabel = when (status) {
        DownloadStatus.QUEUED -> "排队等待中"
        DownloadStatus.DOWNLOADING -> "下载中 ${task.downloaded_count}/${task.total_count}"
        DownloadStatus.DONE -> "已完成 · 点击离线阅读"
        DownloadStatus.ERROR -> "下载失败 · 可重试"
    }
    val statusColor = when (status) {
        DownloadStatus.DONE -> MaterialTheme.colorScheme.primary
        DownloadStatus.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .cmPressable(onClick = {
                when (status) {
                    DownloadStatus.DONE -> {
                        val sp = savedProgress
                        val startPage = if (sp != null && !sp.second && sp.first > 0) sp.first else 0
                        onOpenOffline(startPage)
                    }
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> onOpenWorkDetail()
                    DownloadStatus.ERROR -> onRetry()
                }
            })
            .padding(horizontal = CmSpace.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.item_name.ifBlank { task.item_id },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
            )
            when (status) {
                DownloadStatus.DOWNLOADING -> {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { animatedRatio },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                    )
                }
                DownloadStatus.QUEUED -> {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                    )
                }
                else -> Unit
            }
        }

        when (status) {
            DownloadStatus.DONE -> {
                CmIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除该话离线文件（需确认）",
                    onClick = onConfirmDeleteFiles,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                CmIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "取消下载任务",
                    onClick = onConfirmCancel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DownloadStatus.ERROR -> {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("重试", style = MaterialTheme.typography.labelLarge)
                }
                CmIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "清理失败任务",
                    onClick = onRemoveFailedRecord,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

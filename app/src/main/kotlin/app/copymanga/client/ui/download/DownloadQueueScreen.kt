package app.copymanga.client.ui.download

import app.copymanga.client.util.CmCenteredPane

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.koinGet
import app.copymanga.core.data.download.DownloadManager
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.MediaType
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch

object DownloadQueueScreen : CmScreen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val downloadRepo: DownloadRepository = remember { koinGet() }
        val downloadManager: DownloadManager = remember { koinGet() }
        val tasks by remember { downloadRepo.observeAll() }.collectAsState(initial = emptyList())
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "离线下载队列",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        if (tasks.any { it.status == DownloadStatus.DONE.value.toLong() }) {
                            IconButton(onClick = { scope.launch { downloadRepo.clearCompleted() } }) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = "清除已完成")
                            }
                        }
                    },
                )
            },
        ) { padding ->
            if (tasks.isEmpty()) {
                CopyMangaEmptyView(
                    message = "暂无离线下载任务\n在漫画详情页点击章节右侧下载按钮即可离线缓存",
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            } else {
                CmCenteredPane(
                    maxWidth = 840.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(CmSpace.md),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(tasks, key = { it.id }) { task ->
                        val cm = MaterialTheme.cm
                        val shape = RoundedCornerShape(CmRadius.md)
                        val statusText = when (DownloadStatus.fromValue(task.status.toInt())) {
                            DownloadStatus.QUEUED -> "等待中"
                            DownloadStatus.DOWNLOADING -> "下载中 (${task.downloaded_count}/${task.total_count})"
                            DownloadStatus.DONE -> "已完成"
                            DownloadStatus.ERROR -> "下载失败"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(0.5.dp, cm.cardBorder, shape)
                                .padding(CmSpace.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.item_name.ifBlank { task.item_id },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${MediaType.fromValue(task.media_type).label} · $statusText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (task.media_type == MediaType.COMIC.value) {
                                            downloadManager.deleteDownload(task.path_word, task.item_id)
                                        } else {
                                            scope.launch {
                                                downloadRepo.deleteTask(
                                                    MediaType.fromValue(task.media_type),
                                                    task.path_word,
                                                    task.item_id,
                                                )
                                            }
                                        }
                                    },
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除")
                                }
                            }
                            if (task.total_count > 0L) {
                                LinearProgressIndicator(
                                    progress = {
                                        (task.downloaded_count.toFloat() / task.total_count.toFloat()).coerceIn(0f, 1f)
                                    },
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
                }
            }
        }
    }
}

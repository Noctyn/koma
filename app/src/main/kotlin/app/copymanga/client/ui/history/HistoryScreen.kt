package app.copymanga.client.ui.history

import app.copymanga.client.util.CmCenteredPane

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryScreen : CmScreen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val historyRepo: HistoryRepository = remember { koinGet() }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        val allHistory by remember { historyRepo.observeRecent(limit = 200) }.collectAsState(initial = emptyList())
        var selectedFilter by rememberSaveable { mutableIntStateOf(0) }
        var confirmClear by remember { mutableStateOf(false) }

        val filters = listOf(
            "全部" to null,
            "漫画" to MediaType.COMIC,
            "轻小说" to MediaType.NOVEL,
            "动画" to MediaType.CARTOON,
            "写真" to MediaType.PORTRAIT,
        )
        val activeType = filters[selectedFilter.coerceIn(0, filters.lastIndex)].second
        val items = remember(allHistory, activeType) {
            if (activeType == null) allHistory else allHistory.filter { it.media_type == activeType.value }
        }
        val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

        fun openEntry(entry: Media_history) {
            when (MediaType.fromValue(entry.media_type)) {
                MediaType.COMIC -> scope.launch {
                    CopyMangaNavigator.openComic(
                        navigator = navigator,
                        pathWord = entry.path_word,
                        title = entry.title,
                        cover = entry.cover,
                    )
                }
                MediaType.NOVEL -> navigator.push(NovelDetailScreen(entry.path_word, entry.title, entry.cover))
                MediaType.CARTOON -> navigator.push(CartoonDetailScreen(entry.path_word, entry.title, entry.cover))
                MediaType.PORTRAIT -> navigator.push(PortraitDetailScreen(entry.path_word, entry.title, entry.cover))
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "阅读历史",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        if (allHistory.isNotEmpty()) {
                            IconButton(onClick = { confirmClear = true }) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空历史")
                            }
                        }
                    },
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 840.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                CmSegmentedTabs(
                    tabs = filters.map { it.first },
                    selectedIndex = selectedFilter,
                    onSelect = { selectedFilter = it },
                    scrollable = true,
                    modifier = Modifier.padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
                )

                if (items.isEmpty()) {
                    CopyMangaEmptyView(
                        message = "暂无阅读记录\n浏览漫画、轻小说、动画或写真后会自动记录进度",
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(CmSpace.md),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items, key = { "${it.media_type}:${it.path_word}" }) { entry ->
                            val cm = MaterialTheme.cm
                            val shape = RoundedCornerShape(CmRadius.md)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .border(0.5.dp, cm.cardBorder, shape)
                                    .cmPressable(pressedScale = 0.985f) { openEntry(entry) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(
                                    model = entry.cover,
                                    contentDescription = entry.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(56.dp)
                                        .aspectRatio(0.72f)
                                        .clip(RoundedCornerShape(CmRadius.sm))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = entry.title.ifBlank { entry.path_word },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (entry.item_name.isNotBlank()) {
                                        Text(
                                            text = entry.item_name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    val typeLabel = MediaType.fromValue(entry.media_type).label
                                    val timeLabel = if (entry.updated_at > 0L) {
                                        dateFormat.format(Date(entry.updated_at))
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = listOf(typeLabel, timeLabel).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            historyRepo.deleteItem(
                                                type = MediaType.fromValue(entry.media_type),
                                                pathWord = entry.path_word,
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除记录",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text("清空阅读历史", fontWeight = FontWeight.Bold) },
                text = { Text("确定清除全部本地阅读与观看记录吗？") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                historyRepo.clearAll()
                                context.toast("已清空阅读历史")
                            }
                            confirmClear = false
                        },
                    ) {
                        Text("清空")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) { Text("取消") }
                },
            )
        }
    }
}

package app.copymanga.client.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.CopyMangaNavigator
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.detail.resolveHistoryResumeStartPage
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.client.util.collectAsState as prefCollectAsState
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaListItemCard
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.feature.reader.ReaderEntry
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import java.time.ZoneId

private sealed interface HistoryListItem {
    val stableKey: String

    data class Header(
        val dayEpochDay: Long,
        val label: String,
        val count: Int,
    ) : HistoryListItem {
        override val stableKey: String get() = "h_day_$dayEpochDay"
    }

    data class Entry(val entry: Media_history) : HistoryListItem {
        override val stableKey: String get() = "h_${entry.media_type}_${entry.path_word}"
    }
}

class HistoryScreen : CmScreen() {

    @OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val historyRepo: HistoryRepository = remember { koinGet() }
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by prefs.hideMediaHub().prefCollectAsState()
        val hideNovel by prefs.hideNovel().prefCollectAsState()
        val hideCartoon by prefs.hideCartoon().prefCollectAsState()
        val hidePortrait by prefs.hidePortrait().prefCollectAsState()
        val allMediaHidden = hideMediaHub || (hideNovel && hideCartoon && hidePortrait)
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        val allHistory by remember { historyRepo.observeRecent(limit = 200) }.collectAsState(initial = emptyList())
        var selectedFilter by rememberSaveable { mutableIntStateOf(0) }
        var confirmClear by remember { mutableStateOf(false) }

        val filters: List<Pair<String, MediaType?>> = remember(hideMediaHub, hideNovel, hideCartoon, hidePortrait, allMediaHidden) {
            if (allMediaHidden) {
                listOf("漫画" to MediaType.COMIC)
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
        val activeIndex = selectedFilter.coerceIn(0, filters.lastIndex)
        val activeType = filters[activeIndex].second
        val activeLabel = filters[activeIndex].first

        val filteredHistory = remember(allHistory, activeType, hideMediaHub, hideNovel, hideCartoon, hidePortrait) {
            allHistory.filter { row ->
                val hidden = when (row.media_type) {
                    MediaType.NOVEL.value -> hideMediaHub || hideNovel
                    MediaType.CARTOON.value -> hideMediaHub || hideCartoon
                    MediaType.PORTRAIT.value -> hideMediaHub || hidePortrait
                    else -> false
                }
                !hidden && (activeType == null || row.media_type == activeType.value)
            }
        }
        val zoneId = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val listRows = remember(filteredHistory) {
            val grouped = LinkedHashMap<Long, MutableList<Media_history>>()
            for (entry in filteredHistory) {
                val day = historyDayEpochDay(entry.updated_at, zoneId)
                grouped.getOrPut(day) { mutableListOf() }.add(entry)
            }
            val out = ArrayList<HistoryListItem>()
            grouped.forEach { (day, dayItems) ->
                val sample = dayItems.first().updated_at
                out.add(
                    HistoryListItem.Header(
                        dayEpochDay = day,
                        label = formatHistoryDayHeader(sample, nowMs, zoneId),
                        count = dayItems.size,
                    ),
                )
                dayItems.forEach { out.add(HistoryListItem.Entry(it)) }
            }
            out
        }

        fun openDetail(entry: Media_history) {
            when (MediaType.fromValue(entry.media_type)) {
                MediaType.COMIC -> scope.launch {
                    CopyMangaNavigator.openComic(
                        navigator = navigator,
                        pathWord = entry.path_word,
                        title = entry.title,
                        cover = entry.cover,
                    )
                }
                MediaType.NOVEL -> navigator.pushOnce(NovelDetailScreen(entry.path_word, entry.title, entry.cover))
                MediaType.CARTOON -> navigator.pushOnce(CartoonDetailScreen(entry.path_word, entry.title, entry.cover))
                MediaType.PORTRAIT -> navigator.pushOnce(PortraitDetailScreen(entry.path_word, entry.title, entry.cover))
            }
        }

        fun openPrimary(entry: Media_history) {
            if (MediaType.fromValue(entry.media_type) == MediaType.COMIC && entry.item_id.isNotBlank()) {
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
            } else {
                openDetail(entry)
            }
        }

        suspend fun restoreHistoryRows(rows: Collection<Media_history>) {
            rows.forEach { e ->
                historyRepo.recordProgress(
                    type = MediaType.fromValue(e.media_type),
                    pathWord = e.path_word,
                    title = e.title,
                    cover = e.cover,
                    itemId = e.item_id,
                    itemName = e.item_name,
                    positionValue = e.position_value,
                    totalValue = e.total_value,
                    now = e.updated_at,
                )
            }
        }

        fun deleteWithUndo(entry: Media_history) {
            val snapshot = listOf(entry)
            scope.launch {
                historyRepo.deleteItem(
                    type = MediaType.fromValue(entry.media_type),
                    pathWord = entry.path_word,
                )
                feedback.show(
                    message = "已删除这条记录",
                    actionLabel = "撤销",
                    onAction = {
                        scope.launch { restoreHistoryRows(snapshot) }
                    },
                )
            }
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "阅读历史",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    contentMaxWidth = 840.dp,
                    actions = {
                        if (filteredHistory.isNotEmpty()) {
                            IconButton(onClick = { confirmClear = true }) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = if (activeType != null) "清空${activeLabel}历史" else "清空全部历史",
                                )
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
                Column(modifier = Modifier.fillMaxSize()) {
                    if (filters.size > 1) {
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(min = 56.dp),
                        ) {
                            items(filters, key = { it.first }) { (label, type) ->
                                CmChip(
                                    label = label,
                                    selected = activeIndex == filters.indexOfFirst { it.first == label && it.second == type },
                                    onClick = {
                                        val idx = filters.indexOfFirst { it.first == label && it.second == type }
                                        if (idx >= 0) selectedFilter = idx
                                    },
                                )
                            }
                        }
                    }

                    if (listRows.isEmpty()) {
                        CopyMangaEmptyView(
                            message = if (activeType != null) {
                                "暂无${activeLabel}阅读记录"
                            } else {
                                "暂无阅读记录\n阅读漫画、小说或观看动画、写真后会自动记录进度"
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = CmSpace.md,
                                end = CmSpace.md,
                                top = CmSpace.sm,
                                bottom = CmSpace.lg,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = listRows,
                                key = { _, row -> row.stableKey },
                                contentType = { _, row -> if (row is HistoryListItem.Header) "history_header" else "history_row" },
                            ) { _, row ->
                                when (row) {
                                    is HistoryListItem.Header -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp, bottom = 2.dp, start = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = row.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${row.count} 条",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    is HistoryListItem.Entry -> {
                                        val entry = row.entry
                                        val type = MediaType.fromValue(entry.media_type)
                                        val isComic = type == MediaType.COMIC
                                        val hasProgress = entry.total_value > 0L &&
                                            entry.position_value > 0L &&
                                            entry.position_value < entry.total_value
                                        val progress = if (hasProgress) {
                                            (entry.position_value.toFloat() / entry.total_value.toFloat()).coerceIn(0f, 1f)
                                        } else {
                                            null
                                        }
                                        val dismissState = rememberSwipeToDismissBoxState(
                                            confirmValueChange = { value ->
                                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                                    deleteWithUndo(entry)
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                        )

                                        SwipeToDismissBox(
                                            state = dismissState,
                                            enableDismissFromStartToEnd = false,
                                            enableDismissFromEndToStart = true,
                                            backgroundContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(CmRadius.lg))
                                                        .background(MaterialTheme.colorScheme.errorContainer)
                                                        .padding(end = 24.dp),
                                                    contentAlignment = Alignment.CenterEnd,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    )
                                                }
                                            },
                                            modifier = Modifier.animateItem(
                                                cmItemFadeSpec(reducedMotion),
                                                cmItemPlacementSpec(reducedMotion),
                                                cmItemFadeSpec(reducedMotion),
                                            ),
                                        ) {
                                            val subtitleText = entry.item_name.ifBlank { null }
                                            val metaText = buildString {
                                                append(MediaType.fromValue(entry.media_type).label)
                                                append(" · ")
                                                append(formatHistoryTimeHm(entry.updated_at, zoneId))
                                                if (hasProgress) {
                                                    append(" · 已读 ")
                                                    append(((entry.position_value * 100L) / entry.total_value).coerceIn(0L, 99L))
                                                    append("%")
                                                }
                                            }
                                            CopyMangaListItemCard(
                                                title = entry.title.ifBlank { entry.path_word },
                                                coverUrl = entry.cover,
                                                subtitle = subtitleText,
                                                badge = null,
                                                meta = metaText,
                                                onClick = { openPrimary(entry) },
                                                modifier = Modifier.fillMaxWidth(),
                                                trailingContent = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (isComic) {
                                                            CmIconButton(
                                                                icon = Icons.Rounded.Info,
                                                                contentDescription = "作品详情",
                                                                onClick = { openDetail(entry) },
                                                                visualSize = 36.dp,
                                                                iconSize = 19.dp,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                        CmIconButton(
                                                            icon = Icons.Rounded.DeleteOutline,
                                                            contentDescription = "删除记录",
                                                            onClick = { deleteWithUndo(entry) },
                                                            visualSize = 36.dp,
                                                            iconSize = 19.dp,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                }
            }
        }

        if (confirmClear) {
            val scopeTitle = if (activeType != null) "清空「$activeLabel」历史" else "清空全部历史"
            val scopeText = if (activeType != null) {
                "确定清除全部${activeLabel}阅读与观看记录吗？仅影响当前分类，其它类型不受影响。"
            } else {
                "确定清除全部本地阅读与观看记录吗？此操作可通过撤销恢复。"
            }
            val snapshot = filteredHistory
            CmConfirmDialog(
                title = scopeTitle,
                text = scopeText,
                confirmText = "清空",
                destructive = true,
                onConfirm = {
                    scope.launch {
                        if (activeType != null) {
                            historyRepo.clearByType(activeType)
                        } else {
                            historyRepo.clearAll()
                        }
                        feedback.show(
                            message = "已清空${activeLabel}历史",
                            actionLabel = if (snapshot.isNotEmpty()) "撤销" else null,
                            onAction = if (snapshot.isNotEmpty()) {
                                { scope.launch { restoreHistoryRows(snapshot) } }
                            } else {
                                null
                            },
                        )
                    }
                    confirmClear = false
                },
                onDismiss = { confirmClear = false },
            )
        }
    }
}

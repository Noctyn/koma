package app.copymanga.client.ui.detail

import androidx.compose.material.icons.rounded.SwapVert
import app.copymanga.core.design.CmSize

import androidx.compose.ui.unit.Dp
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
import app.copymanga.client.ui.components.ReaderQualityQuickDialog
import app.copymanga.client.ui.discover.CopyMangaAuthorScreen
import app.copymanga.client.ui.discover.CopyMangaFilterScreen
import app.copymanga.client.ui.download.DownloadQueueScreen
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.copyToClipboard
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.core.data.db.Comic_chapter
import app.copymanga.core.data.download.DownloadManager
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmDetailGlassTopBar
import app.copymanga.core.design.CmDetailHero
import app.copymanga.core.design.CmDetailSynopsisCard
import app.copymanga.core.design.CmCoverLightboxDialog
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmWidthTier
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.ChapterSummaryDto
import app.copymanga.core.network.dto.ComicDetailDto
import app.copymanga.core.network.dto.GroupMetaDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.feature.reader.ReaderEntry
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.core.design.CmComicDetailSkeleton
import app.copymanga.core.design.cmChapterSkeletonItems

@Composable
internal fun ChapterSheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(CmRadius.sm)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .cmPressable(pressedScale = 0.99f, onClick = onClick)
            .padding(horizontal = CmSpace.sm, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmSpace.sm),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ComicSynopsisAliasAndTags(
    comic: ComicDetailDto,
    onCopyAlias: (String) -> Unit,
    onTagClick: (NamedPathDto) -> Unit,
) {
    val parsed = remember(comic.brief) { parseCopyMangaDescription(comic.brief) }
    val briefText = parsed.brief.ifBlank { comic.brief }.trim()
    val cleanThemes = remember(comic.theme) {
        val allowed = filterCopyMangaTags(comic.theme.map { it.name }).toSet()
        comic.theme.filter { it.name.trim() in allowed }
    }
    val alias = comic.alias?.trim().orEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LocalCmWindowLayout.current.horizontalPadding, vertical = CmSpace.xs),
        verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
    ) {
        if (alias.isNotBlank() && alias != comic.name.trim()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(CmRadius.xs))
                    .cmPressable(pressedScale = 0.99f) { onCopyAlias(alias) }
                    .padding(horizontal = CmSpace.xs, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "别名：$alias",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "复制别名",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        if (briefText.isNotBlank()) {
            CmDetailSynopsisCard(text = briefText)
        }

        DetailTagFlow(
            tags = cleanThemes.map { it.name to it.pathWord },
            onTagClick = { name, path ->
                if (path.isNotBlank()) {
                    onTagClick(NamedPathDto(name = name, pathWord = path))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChapterDirectoryHeader(
    totalCount: Int,
    groupKeys: List<String>,
    groups: Map<String, GroupMetaDto>,
    chaptersByGroup: Map<String, List<ChapterSummaryDto>>,
    resolvedGroupKey: String,
    selectedType: Int,
    typeCounts: Map<Int, Int>,
    sortDescending: Boolean,
    isGridMode: Boolean,
    searchExpanded: Boolean,
    showSearchToggle: Boolean,
    chapterSearchQuery: String,
    batchMenuExpanded: Boolean,
    onSelectGroup: (String) -> Unit,
    onSelectType: (Int) -> Unit,
    onToggleSort: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onBatchMenuChange: (Boolean) -> Unit,
    onRequestBatchRead: (Boolean) -> Unit,
    segments: List<ChapterSegment>,
    activeSegmentStart: Int,
    onSelectSegment: (Int) -> Unit,
) {
    val reducedMotion = LocalCmReducedMotion.current
    val horizontalPadding = LocalCmWindowLayout.current.horizontalPadding

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = CmSpace.md, bottom = CmSpace.xs),
        verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "章节目录",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmIconButton(
                    icon = Icons.Rounded.SwapVert,
                    contentDescription = if (sortDescending) "当前倒序，点击切换正序" else "当前正序，点击切换倒序",
                    onClick = onToggleSort,
                    visualSize = 36.dp,
                    iconSize = 19.dp,
                    tint = if (sortDescending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = if (sortDescending) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else Color.Transparent,
                )
                CmIconButton(
                    icon = if (isGridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = if (isGridMode) "切换列表视图" else "切换网格视图",
                    onClick = onToggleGrid,
                    visualSize = 36.dp,
                    iconSize = 19.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (showSearchToggle) {
                    CmIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = if (searchExpanded) "收起章节搜索" else "搜索章节",
                        onClick = onToggleSearch,
                        visualSize = 36.dp,
                        iconSize = 19.dp,
                        containerColor = if (searchExpanded) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    )
                }
                Box {
                    CmIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "批量管理章节已读状态",
                        onClick = { onBatchMenuChange(true) },
                        visualSize = 36.dp,
                        iconSize = 19.dp,
                        containerColor = Color.Transparent,
                    )
                    DropdownMenu(
                        expanded = batchMenuExpanded,
                        onDismissRequest = { onBatchMenuChange(false) },
                    ) {
                        DropdownMenuItem(
                            text = { Text("当前筛选标为已读") },
                            onClick = { onRequestBatchRead(true) },
                        )
                        DropdownMenuItem(
                            text = { Text("当前筛选标为未读") },
                            onClick = { onRequestBatchRead(false) },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = searchExpanded || chapterSearchQuery.isNotBlank()) {
            OutlinedTextField(
                value = chapterSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("搜索章节名称或序号…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (chapterSearchQuery.isNotEmpty()) {
                        CmIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "清空章节搜索",
                            onClick = { onSearchQueryChange("") },
                            visualSize = 36.dp,
                            iconSize = 18.dp,
                            containerColor = Color.Transparent,
                        )
                    }
                },
                shape = RoundedCornerShape(CmRadius.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            )
        }

        if (groupKeys.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                groupKeys.forEach { key ->
                    val rawName = groups[key]?.name?.ifBlank { key } ?: key
                    val groupLabel = if (key == "default") "默认" else rawName
                    val count = chaptersByGroup[key]?.size ?: 0
                    CmChip(
                        label = "$groupLabel ($count)",
                        selected = resolvedGroupKey == key,
                        onClick = { onSelectGroup(key) },
                    )
                }
            }
        }

        val activeTypes = typeCounts.count { it.value > 0 }
        if (activeTypes > 1 || segments.size > 1) {
            var segMenuExpanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChapterTypeTabItem(label = "全部", isSelected = selectedType == 0, onClick = { onSelectType(0) })
                    if ((typeCounts[1] ?: 0) > 0) {
                        ChapterTypeTabItem(label = "话", isSelected = selectedType == 1, onClick = { onSelectType(1) })
                    }
                    if ((typeCounts[2] ?: 0) > 0) {
                        ChapterTypeTabItem(label = "卷", isSelected = selectedType == 2, onClick = { onSelectType(2) })
                    }
                    if ((typeCounts[3] ?: 0) > 0) {
                        ChapterTypeTabItem(label = "番外", isSelected = selectedType == 3, onClick = { onSelectType(3) })
                    }
                }
                if (segments.size > 1) {
                    val currentLabel = segments.lastOrNull { it.startChapterIndex <= activeSegmentStart }?.label ?: segments.first().label
                    Box(
                        modifier = Modifier
                            .heightIn(min = CmSize.TouchTarget)
                            .cmPressable(pressedScale = 0.97f, onClick = { segMenuExpanded = true })
                            .semantics(mergeDescendants = true) { contentDescription = "分段跳转章节区间，当前 $currentLabel" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = currentLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = segMenuExpanded,
                            onDismissRequest = { segMenuExpanded = false },
                        ) {
                            segments.forEach { seg ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = seg.label,
                                            fontWeight = if (seg.startChapterIndex == activeSegmentStart) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        segMenuExpanded = false
                                        onSelectSegment(seg.startChapterIndex)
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

@Composable
internal fun ChapterTypeTabItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val reducedMotion = LocalCmReducedMotion.current
    val indicatorColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(if (reducedMotion) 0 else 150),
        label = "chapterTypeIndicator",
    )
    Column(
        modifier = Modifier
            .heightIn(min = CmSize.TouchTarget)
            .clip(RoundedCornerShape(CmRadius.xs))
            .cmPressable(pressedScale = 0.97f, onClick = onClick)
            .semantics(mergeDescendants = true) { selected = isSelected }
            .padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .background(indicatorColor, CircleShape),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChapterGridCell(
    chapter: ChapterSummaryDto,
    isRead: Boolean,
    isLastRead: Boolean,
    isBookmarked: Boolean,
    downloadStatus: DownloadStatus?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CmRadius.sm)
    val isDownloaded = downloadStatus == DownloadStatus.DONE
    val bgColor = when {
        isLastRead -> MaterialTheme.colorScheme.primaryContainer
        else -> cardContainerColor()
    }
    val borderColor = when {
        isLastRead -> MaterialTheme.colorScheme.primary
        else -> cardBorderColor()
    }
    val desc = buildList {
        add(if (isRead) "已读" else "未读")
        if (isLastRead) add("最近阅读")
        if (isDownloaded) add("已离线")
        if (isBookmarked) add("有书签")
        if (downloadStatus == DownloadStatus.DOWNLOADING || downloadStatus == DownloadStatus.QUEUED) add("下载中")
    }.joinToString("，")

    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .semantics(mergeDescendants = true) { stateDescription = desc }
            .clip(shape)
            .background(bgColor)
            .border(0.8.dp, borderColor, shape)
            .cmPressable(pressedScale = 0.96f, onLongClick = onLongClick, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = chapter.name.ifBlank { "${chapter.index + 1}" },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
            ),
            color = when {
                isLastRead -> MaterialTheme.colorScheme.onPrimaryContainer
                isRead -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (isRead || isBookmarked) {
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(top = 4.dp, start = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (isBookmarked) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(11.dp),
                    )
                } else if (isRead) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        if (isDownloaded) {
            Icon(
                imageVector = Icons.Rounded.DownloadDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(13.dp),
            )
        }
    }
}

@Composable
internal fun ChapterListRow(
    chapter: ChapterSummaryDto,
    isRead: Boolean,
    isLastRead: Boolean,
    isBookmarked: Boolean,
    downloadStatus: DownloadStatus?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    trailingSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CmRadius.md)
    val bgColor = when {
        isLastRead -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else -> cardContainerColor()
    }
    val borderColor = if (isLastRead) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        cardBorderColor()
    }
    val desc = buildList {
        add(if (isRead) "已读" else "未读")
        if (isLastRead) add("最近阅读")
        if (isBookmarked) add("已加书签")
        if (downloadStatus == DownloadStatus.DONE) add("已离线")
    }.joinToString("，")

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(0.6.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(shape)
            .cmPressable(pressedScale = 0.988f, onLongClick = onLongClick, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = CmSpace.sm, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { stateDescription = desc },
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isLastRead) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = "续读",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (isBookmarked) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "已加书签",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isLastRead) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isRead && !isLastRead) {
                            MaterialTheme.colorScheme.onSurfaceVariant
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
                    if (isRead) add("已读")
                }.joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailingSlot()
        }
    }
}

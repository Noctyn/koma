package app.copymanga.client.ui.detail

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

data class ComicDetailScreen(
    val pathWord: String,
    val initialTitle: String = "",
    val initialCover: String = "",
    val initialAuthor: String = "",
    val coverTransitionKey: String? = null,
) : CmScreen() {

    @OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val density = LocalDensity.current
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val screenModel = rememberScreenModel(tag = "comic-detail-$pathWord") {
            ComicDetailScreenModel(
                pathWord = pathWord,
                initialTitle = initialTitle,
                initialCover = initialCover,
                initialAuthor = initialAuthor,
            )
        }
        val state by screenModel.state.collectAsState()

        val listState = rememberLazyListState()
        val leftPaneScrollState = rememberScrollState()
        val hazeState = remember { HazeState() }

        var selectedGroupKey by rememberSaveable(pathWord) { mutableStateOf("default") }
        var selectedType by rememberSaveable(pathWord) { mutableIntStateOf(0) }
        var sortDescending by rememberSaveable(pathWord) { mutableStateOf(true) }
        var isGridMode by rememberSaveable(pathWord) { mutableStateOf(false) }
        var chapterSearchExpanded by rememberSaveable(pathWord) { mutableStateOf(false) }
        var chapterSearchQuery by rememberSaveable(pathWord) { mutableStateOf("") }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showCoverLightbox by remember { mutableStateOf(false) }
        var showDownloadSheet by remember { mutableStateOf(false) }
        var moreMenuExpanded by remember { mutableStateOf(false) }
        var batchManageMenuExpanded by remember { mutableStateOf(false) }
        var batchReadTarget by remember { mutableStateOf<Boolean?>(null) }
        var actionSheetChapter by remember { mutableStateOf<ChapterSummaryDto?>(null) }
        var confirmDeleteChapter by remember { mutableStateOf<ChapterSummaryDto?>(null) }
        var confirmCancelChapter by remember { mutableStateOf<ChapterSummaryDto?>(null) }
        var topBarHeightPx by remember { mutableIntStateOf(0) }

        val collapseProgress by remember {
            derivedStateOf {
                computeTopBarCollapseProgress(
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                )
            }
        }
        val showFloatingContinue by remember {
            derivedStateOf {
                listState.firstVisibleItemIndex >= 3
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
        LaunchedEffect(groupKeys, selectedGroupKey) {
            if (selectedGroupKey !in groupKeys && selectedGroupKey != GROUP_ALL && resolvedGroupKey != selectedGroupKey) {
                selectedGroupKey = resolvedGroupKey
            }
        }

        val groupChapters = remember(state.chaptersByGroup, resolvedGroupKey) {
            if (resolvedGroupKey == GROUP_ALL) {
                state.chaptersByGroup.values.flatten()
            } else {
                state.chaptersByGroup[resolvedGroupKey].orEmpty()
            }
        }

        val typeCounts = remember(groupChapters) {
            mapOf(
                1 to groupChapters.count { it.type == 1 },
                2 to groupChapters.count { it.type == 2 },
                3 to groupChapters.count { it.type == 3 },
            )
        }
        LaunchedEffect(typeCounts, selectedType) {
            if (selectedType != 0 && (typeCounts[selectedType] ?: 0) == 0) {
                selectedType = 0
            }
        }

        val filteredChapters = remember(groupChapters, selectedType, sortDescending, chapterSearchQuery) {
            val typed = if (selectedType == 0) groupChapters else groupChapters.filter { it.type == selectedType }
            val ordered = if (sortDescending) typed.asReversed() else typed
            if (chapterSearchQuery.isBlank()) {
                ordered
            } else {
                ordered.filter { chapterMatchesQuery(it.name, it.index, chapterSearchQuery) }
            }
        }

        val comic = state.comic
        val displayTitle = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord }
        val displayCover = comic?.cover?.ifBlank { initialCover } ?: initialCover

        // Smart resume target independent of UI group/type/sort/grid filters
        val resumeChaptersAscending = remember(state.chaptersByGroup, state.lastReadChapterUuid, state.readChapterUuids, state.chapterLastPageByUuid) {
            val chaptersMap = state.chaptersByGroup
            val lastUuid = state.lastReadChapterUuid
            val groupForResume = chaptersMap.entries.firstOrNull { (_, list) -> list.any { it.uuid == lastUuid } }?.key
                ?: "default".takeIf { !chaptersMap["default"].isNullOrEmpty() }
                ?: groupKeys.firstOrNull() ?: "default"
            groupForResume to chaptersMap[groupForResume].orEmpty()
                .sortedBy { it.index }
                .map { ch ->
                    ResumeChapterInfo(
                        uuid = ch.uuid,
                        name = ch.name.ifBlank { "第 ${ch.index + 1} 话" },
                        groupPathWord = groupForResume,
                        lastPageRead = (state.chapterLastPageByUuid[ch.uuid] ?: 0).coerceAtLeast(0),
                        isRead = ch.uuid in state.readChapterUuids,
                    )
                }
        }
        val resumeTarget = remember(resumeChaptersAscending, state.lastReadChapterUuid, state.readChapterUuids, state.lastReadPositionValue, state.lastReadTotalValue) {
            val lastUuid = state.lastReadChapterUuid.takeIf { it.isNotBlank() }
            val lastFinished = lastUuid != null && (
                lastUuid in state.readChapterUuids ||
                    (state.lastReadTotalValue > 0L && state.lastReadPositionValue >= state.lastReadTotalValue)
                )
            resolveResumeTarget(resumeChaptersAscending.second, lastUuid, lastFinished)
        }

        fun openChapterAt(chapterUuid: String, chapterName: String, startPage: Int) {
            ReaderEntry.launch(
                context = context,
                params = ReaderEntry.LaunchParams(
                    comicPathWord = pathWord,
                    comicTitle = displayTitle,
                    comicCover = displayCover,
                    chapterUuid = chapterUuid,
                    chapterName = chapterName,
                    startPage = startPage.coerceAtLeast(0),
                ),
            )
        }

        fun openChapter(chapter: ChapterSummaryDto, startPageOverride: Int? = null) {
            val startPage = startPageOverride ?: resolveChapterStartPage(
                chapterUuid = chapter.uuid,
                readUuids = state.readChapterUuids,
                lastPageByUuid = state.chapterLastPageByUuid,
            )
            openChapterAt(chapter.uuid, chapter.name.ifBlank { "第 ${chapter.index + 1} 话" }, startPage)
        }

        val statusBarDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val measuredTopBarDp = with(density) { topBarHeightPx.toDp() }
        val rightListTopPadding = if (topBarHeightPx > 0) measuredTopBarDp + 8.dp else 108.dp
        val heroTopPaddingInTwoPane = (measuredTopBarDp - statusBarDp + 12.dp).coerceAtLeast(60.dp)
        val chapterHeaderSlotIndex = if (useTwoPane) 0 else 3

        fun scrollToDirectoryAnchor() {
            scope.launch {
                if (reducedMotion) listState.scrollToItem(chapterHeaderSlotIndex)
                else listState.animateScrollToItem(chapterHeaderSlotIndex)
            }
        }

        fun handleDownloadAction(chapter: ChapterSummaryDto) {
            when (state.downloadStatusByUuid[chapter.uuid]) {
                DownloadStatus.DONE -> {
                    confirmDeleteChapter = chapter
                }
                DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                    confirmCancelChapter = chapter
                }
                DownloadStatus.ERROR -> {
                    screenModel.enqueueChapterDownload(chapter)
                    feedback.show("正在重试下载：${chapter.name.ifBlank { "本话" }}")
                }
                else -> {
                    screenModel.enqueueChapterDownload(chapter)
                    feedback.show("已加入离线下载：${chapter.name.ifBlank { "本话" }}")
                }
            }
        }

        fun shareComic() {
            runCatching {
                val shareUrl = "${CopyMangaConstants.SHARE_BASE_URL.trimEnd('/')}/comic/$pathWord"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "推荐漫画《$displayTitle》\n$shareUrl")
                }
                context.startActivity(Intent.createChooser(intent, "分享漫画"))
            }.onFailure { feedback.show("未找到可分享的应用") }
        }

        val heroSection: @Composable (Dp) -> Unit = { topPad ->
            CmDetailHero(
                title = displayTitle,
                coverUrl = displayCover,
                coverSharedElementKey = coverTransitionKey,
                topPadding = topPad,
                coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp,
                onCoverClick = if (displayCover.isNotBlank()) ({ showCoverLightbox = true }) else null,
                metaContent = {
                    val authors = comic?.author.orEmpty()
                    if (authors.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            authors.forEach { author ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.heightIn(min = 32.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 32.dp)
                                            .clip(CircleShape)
                                            .cmPressable(
                                                onLongClick = {
                                                    context.copyToClipboard("作者", author.name, showToast = false)
                                                    feedback.show("已复制作者名：${author.name}")
                                                },
                                            ) {
                                                if (author.pathWord.isNotBlank()) {
                                                    navigator.pushOnce(
                                                        CopyMangaAuthorScreen(
                                                            authorPathWord = author.pathWord,
                                                            authorName = author.name,
                                                        ),
                                                    )
                                                } else {
                                                    context.copyToClipboard("作者", author.name, showToast = false)
                                                    feedback.show("已复制作者名：${author.name}")
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = author.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isOngoing) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        val regionText = comic?.region?.display.orEmpty()
                        if (regionText.isNotBlank()) {
                            Text(
                                text = regionText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                                    tint = MaterialTheme.cm.flame,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = formatPopularCount(pop),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.cm.flame,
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
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        }

        val actionDockSection: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.xs),
                verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
            ) {
                DetailPrimaryCtaButton(
                    label = resumeTarget?.ctaLabel ?: if (state.isChaptersLoading) "目录加载中…" else "暂无章节",
                    onClick = {
                        val target = resumeTarget
                        if (target != null) {
                            openChapterAt(target.chapterUuid, target.chapterName, target.startPage)
                        } else {
                            feedback.show("暂无可阅读章节")
                        }
                    },
                    enabled = resumeTarget != null,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DetailActionTile(
                        label = if (state.isLocalFavorite) "已在书架" else "书架",
                        highlighted = state.isLocalFavorite,
                        onClick = {
                            val wasFav = state.isLocalFavorite
                            screenModel.toggleLocalFavorite { msg ->
                                feedback.show(
                                    message = msg,
                                    actionLabel = if (wasFav) "撤销" else null,
                                    onAction = if (wasFav) ({
                                        screenModel.toggleLocalFavorite { undoMsg -> feedback.show(undoMsg) }
                                    }) else null,
                                )
                            }
                        },
                        iconContent = { tint ->
                            DetailBouncyToggleIcon(
                                active = state.isLocalFavorite,
                                activeIcon = Icons.Rounded.Favorite,
                                inactiveIcon = Icons.Outlined.FavoriteBorder,
                                tint = tint,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    DetailActionTile(
                        label = if (state.isCloudCollected) "已云藏" else "云收藏",
                        highlighted = state.isCloudCollected,
                        isLoading = state.isCloudSyncing,
                        onClick = {
                            if (!prefs.isLoggedIn()) {
                                feedback.show(
                                    message = "登录后可同步云端书架",
                                    actionLabel = "去登录",
                                    onAction = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                )
                            } else {
                                screenModel.toggleCloudCollect { msg -> feedback.show(msg) }
                            }
                        },
                        iconContent = { tint ->
                            AnimatedContent(
                                targetState = state.isCloudCollected,
                                transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(120)) },
                                label = "cloudCollectIcon",
                            ) { isCloud ->
                                Icon(
                                    imageVector = if (isCloud) Icons.Outlined.CloudDone else Icons.Outlined.CloudQueue,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (comic != null && comic.uuid.isNotBlank() && !comic.closeComment) {
                        DetailActionTile(
                            label = "评论",
                            icon = Icons.AutoMirrored.Outlined.Chat,
                            highlighted = false,
                            onClick = {
                                navigator.pushOnce(
                                    CopyMangaCommentsScreen(
                                        targetType = CommentTargetType.COMIC,
                                        targetId = comic.uuid,
                                        title = displayTitle,
                                        pathWordForLookup = pathWord,
                                    ),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DetailActionTile(
                        label = "离线下载",
                        icon = Icons.Outlined.Download,
                        highlighted = false,
                        onClick = { showDownloadSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        val synopsisSection: @Composable () -> Unit = {
            if (comic != null) {
                ComicSynopsisAliasAndTags(
                    comic = comic,
                    onCopyAlias = { alias ->
                        context.copyToClipboard("别名", alias, showToast = false)
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            feedback.show("已复制别名：$alias")
                        }
                    },
                    onTagClick = { tag ->
                        if (tag.pathWord.isNotBlank()) {
                            navigator.pushOnce(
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

        fun chapterDownloadSlot(chapter: ChapterSummaryDto): @Composable () -> Unit = {
            val status = state.downloadStatusByUuid[chapter.uuid]
            when (status) {
                DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                    IconButton(
                        onClick = { confirmCancelChapter = chapter },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        CmLoading(size = 20.dp)
                    }
                }
                DownloadStatus.DONE -> {
                    IconButton(
                        onClick = { confirmDeleteChapter = chapter },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "已离线，点击删除离线文件",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                DownloadStatus.ERROR -> {
                    IconButton(
                        onClick = {
                            screenModel.enqueueChapterDownload(chapter)
                            feedback.show("正在重试下载：${chapter.name.ifBlank { "本话" }}")
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "下载失败，点击重试",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                else -> {
                    IconButton(
                        onClick = {
                            screenModel.enqueueChapterDownload(chapter)
                            feedback.show("已加入离线下载：${chapter.name.ifBlank { "本话" }}")
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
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

        fun LazyListScope.chapterSectionItems() {
            val chapterSegments = buildChapterSegments(filteredChapters.size)
            val chapterGridColumns = when {
                windowLayout.isLarge -> 6
                useTwoPane -> 3
                windowLayout.isTablet -> 5
                else -> 4
            }
            val isTwoColumnChapterList = windowLayout.isLarge && !useTwoPane
            item(key = "chapter_header", contentType = "chapter_header") {
                val firstChapterRowIndex = resolveSegmentScrollIndex(
                    startChapterIndex = 0,
                    hasSegmentRow = false,
                    isGridMode = isGridMode,
                    gridColumns = chapterGridColumns,
                    twoColumnList = isTwoColumnChapterList,
                    useTwoPane = useTwoPane,
                )
                val perRow = when {
                    isGridMode -> chapterGridColumns
                    isTwoColumnChapterList -> 2
                    else -> 1
                }
                val currentChapterPos = (listState.firstVisibleItemIndex - firstChapterRowIndex).coerceAtLeast(0) * perRow
                val activeSegStart = chapterSegments.lastOrNull { it.startChapterIndex <= currentChapterPos }?.startChapterIndex ?: 0
                ChapterDirectoryHeader(
                    totalCount = filteredChapters.size,
                    groupKeys = groupKeys,
                    groups = state.groups,
                    chaptersByGroup = state.chaptersByGroup,
                    resolvedGroupKey = resolvedGroupKey,
                    selectedType = selectedType,
                    typeCounts = typeCounts,
                    sortDescending = sortDescending,
                    isGridMode = isGridMode,
                    searchExpanded = chapterSearchExpanded || groupChapters.size > 30 && chapterSearchExpanded,
                    showSearchToggle = groupChapters.size > 30,
                    chapterSearchQuery = chapterSearchQuery,
                    batchMenuExpanded = batchManageMenuExpanded,
                    segments = chapterSegments,
                    activeSegmentStart = activeSegStart,
                    onSelectSegment = { segStart ->
                        val targetItem = resolveSegmentScrollIndex(
                            startChapterIndex = segStart,
                            hasSegmentRow = false,
                            isGridMode = isGridMode,
                            gridColumns = chapterGridColumns,
                            twoColumnList = isTwoColumnChapterList,
                            useTwoPane = useTwoPane,
                        )
                        scope.launch {
                            if (reducedMotion) listState.scrollToItem(targetItem)
                            else listState.animateScrollToItem(targetItem)
                        }
                    },
                    onSelectGroup = { key ->
                        selectedGroupKey = key
                        selectedType = 0
                        scrollToDirectoryAnchor()
                    },
                    onSelectType = { type ->
                        selectedType = type
                        scrollToDirectoryAnchor()
                    },
                    onToggleSort = {
                        sortDescending = !sortDescending
                        scrollToDirectoryAnchor()
                    },
                    onToggleGrid = { isGridMode = !isGridMode },
                    onToggleSearch = {
                        chapterSearchExpanded = !chapterSearchExpanded
                        if (!chapterSearchExpanded) chapterSearchQuery = ""
                    },
                    onSearchQueryChange = { chapterSearchQuery = it },
                    onBatchMenuChange = { batchManageMenuExpanded = it },
                    onRequestBatchRead = { targetRead ->
                        batchManageMenuExpanded = false
                        batchReadTarget = targetRead
                    },
                )
            }

            if (state.isChaptersLoading && filteredChapters.isEmpty()) {
                cmChapterSkeletonItems(
                    isGridMode = isGridMode,
                    horizontalPadding = windowLayout.horizontalPadding,
                    useTwoPane = useTwoPane,
                    rows = 6,
                )
            } else if (filteredChapters.isEmpty()) {
                item(key = "chapters_empty", contentType = "empty") {
                    CopyMangaEmptyView(
                        message = if (chapterSearchQuery.isNotBlank()) "没有匹配「${chapterSearchQuery.trim()}」的章节" else "当前筛选下暂无可显示的章节",
                        actionLabel = if (chapterSearchQuery.isNotBlank()) "清除章节搜索" else null,
                        onAction = if (chapterSearchQuery.isNotBlank()) ({ chapterSearchQuery = "" }) else null,
                    )
                }
            } else if (isGridMode) {
                val columns = when {
                    windowLayout.isLarge -> 6
                    useTwoPane -> 3
                    windowLayout.isTablet -> 5
                    else -> 4
                }
                val chunked = filteredChapters.chunked(columns)
                itemsIndexed(
                    items = chunked,
                    key = { _, row -> "grid_${row.first().uuid}" },
                    contentType = { _, _ -> "chapter_grid_row" },
                ) { _, rowChapters ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 4.dp)
                            .animateItem(
                                cmItemFadeSpec(reducedMotion),
                                cmItemPlacementSpec(reducedMotion),
                                cmItemFadeSpec(reducedMotion),
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowChapters.forEach { chapter ->
                            ChapterGridCell(
                                chapter = chapter,
                                isRead = chapter.uuid in state.readChapterUuids,
                                isLastRead = chapter.uuid == state.lastReadChapterUuid,
                                isBookmarked = chapter.uuid in state.bookmarkedChapterUuids,
                                downloadStatus = state.downloadStatusByUuid[chapter.uuid],
                                onClick = { openChapter(chapter) },
                                onLongClick = { actionSheetChapter = chapter },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat((columns - rowChapters.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else if (windowLayout.isLarge && !useTwoPane) {
                val chunked = filteredChapters.chunked(2)
                itemsIndexed(
                    items = chunked,
                    key = { _, row -> "list2_${row.first().uuid}" },
                    contentType = { _, _ -> "chapter_list_pair" },
                ) { _, rowChapters ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding)
                            .animateItem(
                                cmItemFadeSpec(reducedMotion),
                                cmItemPlacementSpec(reducedMotion),
                                cmItemFadeSpec(reducedMotion),
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowChapters.forEach { chapter ->
                            Box(modifier = Modifier.weight(1f)) {
                                ChapterListRow(
                                    chapter = chapter,
                                    isRead = chapter.uuid in state.readChapterUuids,
                                    isLastRead = chapter.uuid == state.lastReadChapterUuid,
                                    isBookmarked = chapter.uuid in state.bookmarkedChapterUuids,
                                    downloadStatus = state.downloadStatusByUuid[chapter.uuid],
                                    onClick = { openChapter(chapter) },
                                    onLongClick = { actionSheetChapter = chapter },
                                    trailingSlot = chapterDownloadSlot(chapter),
                                )
                            }
                        }
                        if (rowChapters.size < 2) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredChapters,
                    key = { _, ch -> ch.uuid },
                    contentType = { _, _ -> "chapter_row" },
                ) { _, chapter ->
                    ChapterListRow(
                        chapter = chapter,
                        isRead = chapter.uuid in state.readChapterUuids,
                        isLastRead = chapter.uuid == state.lastReadChapterUuid,
                        isBookmarked = chapter.uuid in state.bookmarkedChapterUuids,
                        downloadStatus = state.downloadStatusByUuid[chapter.uuid],
                        onClick = { openChapter(chapter) },
                        onLongClick = { actionSheetChapter = chapter },
                        trailingSlot = chapterDownloadSlot(chapter),
                        modifier = Modifier
                            .padding(horizontal = windowLayout.horizontalPadding)
                            .animateItem(
                                cmItemFadeSpec(reducedMotion),
                                cmItemPlacementSpec(reducedMotion),
                                cmItemFadeSpec(reducedMotion),
                            ),
                    )
                }
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                AnimatedVisibility(
                    visible = !useTwoPane &&
                        windowLayout.widthTier == CmWidthTier.COMPACT &&
                        showFloatingContinue &&
                        resumeTarget != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(end = 12.dp, bottom = 8.dp),
                ) {
                    val target = resumeTarget
                    ExtendedFloatingActionButton(
                        onClick = { target?.let { openChapterAt(it.chapterUuid, it.chapterName, it.startPage) } },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        text = {
                            Text(
                                text = if (state.lastReadChapterUuid.isNotBlank()) "续读" else "开始",
                                fontWeight = FontWeight.SemiBold,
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
                when {
                    state.isLoading && comic == null -> CmComicDetailSkeleton(
                        isGridMode = isGridMode,
                        useTwoPane = useTwoPane,
                        leftPaneWidth = detailSidePaneWidth(),
                        rightTopPadding = rightListTopPadding,
                    )
                    state.error != null && comic == null -> CopyMangaErrorView(
                        message = state.error ?: "加载漫画详情失败",
                        onRetry = { screenModel.load(refresh = true) },
                        modifier = Modifier.align(Alignment.Center),
                    )
                    useTwoPane -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState),
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(detailSidePaneWidth())
                                    .fillMaxHeight()
                                    .verticalScroll(leftPaneScrollState)
                                    .padding(bottom = 32.dp),
                            ) {
                                heroSection(heroTopPaddingInTwoPane)
                                actionDockSection()
                                synopsisSection()
                            }
                            if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                                Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                            } else {
                                VerticalDivider(thickness = 0.5.dp, color = cardBorderColor())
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
                                    contentPadding = PaddingValues(
                                        start = 0.dp,
                                        end = 0.dp,
                                        top = rightListTopPadding,
                                        bottom = 96.dp,
                                    ),
                                ) {
                                    chapterSectionItems()
                                }
                            }
                        }
                    }
                    else -> {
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
                                item(key = "hero", contentType = "hero") { heroSection(58.dp) }
                                item(key = "actions", contentType = "actions") { actionDockSection() }
                                item(key = "synopsis", contentType = "synopsis") { synopsisSection() }
                                chapterSectionItems()
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height },
                ) {
                    CmDetailGlassTopBar(
                        title = displayTitle,
                        scrolledPastHero = useTwoPane || collapseProgress > 0.01f,
                        collapseProgress = if (useTwoPane) 1f else collapseProgress,
                        hazeState = hazeState,
                        onBack = { navigator.pop() },
                        actions = {
                            CmGlassIconButton(
                                onClick = ::shareComic,
                                hazeState = null,
                                size = 38.dp,
                            ) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = "分享漫画",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            CmGlassIconButton(
                                onClick = { showQualityDialog = true },
                                hazeState = null,
                                size = 38.dp,
                            ) {
                                Icon(
                                    Icons.Rounded.HighQuality,
                                    contentDescription = "画质与图片线路",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box {
                                CmGlassIconButton(
                                    onClick = { moreMenuExpanded = true },
                                    hazeState = null,
                                    size = 38.dp,
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "更多选项",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = moreMenuExpanded,
                                    onDismissRequest = { moreMenuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("刷新作品与目录") },
                                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                        onClick = {
                                            moreMenuExpanded = false
                                            screenModel.load(refresh = true)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("查看离线下载队列") },
                                        leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                        onClick = {
                                            moreMenuExpanded = false
                                            navigator.pushOnce(DownloadQueueScreen)
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        if (showQualityDialog) {
            ReaderQualityQuickDialog(
                onDismiss = { showQualityDialog = false },
                onApplied = { feedback.show("画质设置已更新，对新加载图片生效") },
            )
        }

        if (showCoverLightbox && displayCover.isNotBlank()) {
            CmCoverLightboxDialog(
                coverUrl = displayCover,
                title = displayTitle,
                onDismiss = { showCoverLightbox = false },
            )
        }

        if (showDownloadSheet) {
            val chapterByUuid = remember(filteredChapters) { filteredChapters.associateBy { it.uuid } }
            val offlineOrActiveIds = remember(state.downloadStatusByUuid) {
                state.downloadStatusByUuid
                    .filterValues {
                        it == DownloadStatus.DONE || it == DownloadStatus.DOWNLOADING || it == DownloadStatus.QUEUED
                    }
                    .keys
            }
            val visibleUuids = filteredChapters.map { it.uuid }
            val firstFive = selectBatchDownloadUuids(visibleUuids, offlineOrActiveIds, limit = 5)
            val allUnseen = selectBatchDownloadUuids(visibleUuids, offlineOrActiveIds, limit = null)
            val doneCount = filteredChapters.count { state.downloadStatusByUuid[it.uuid] == DownloadStatus.DONE }

            CmAdaptiveSheet(onDismissRequest = { showDownloadSheet = false }) {
                val closeSheet = LocalCmSheetClose.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CmSpace.lg)
                        .padding(bottom = CmSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                ) {
                    Text(
                        text = "离线下载",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "下载目标取当前界面可见列表（含当前分组、话/卷筛选与排序后的顺序，共 ${filteredChapters.size} 话）；其中已离线/排队 ${visibleUuids.size - allUnseen.size} 话会自动跳过。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "当前列表已离线 $doneCount 话",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Button(
                        enabled = firstFive.isNotEmpty(),
                        shape = CircleShape,
                        onClick = {
                            val count = firstFive.size
                            firstFive.forEach { uuid -> chapterByUuid[uuid]?.let { screenModel.enqueueChapterDownload(it) } }
                            closeSheet()
                            feedback.show("已将 $count 话加入离线下载队列")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = CmSpace.xs)
                            .heightIn(min = 52.dp),
                    ) {
                        Text(
                            text = if (firstFive.isEmpty()) "前 5 话均已离线或排队中" else "下载当前列表前 5 话（未离线，共 ${firstFive.size} 话）",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    FilledTonalButton(
                        enabled = allUnseen.isNotEmpty(),
                        shape = CircleShape,
                        onClick = {
                            val count = allUnseen.size
                            allUnseen.forEach { uuid -> chapterByUuid[uuid]?.let { screenModel.enqueueChapterDownload(it) } }
                            closeSheet()
                            feedback.show("已将 $count 话加入离线下载队列")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                    ) {
                        Text(
                            text = if (allUnseen.isEmpty()) "当前列表已全部离线或排队中" else "下载当前列表全部未离线章节（${allUnseen.size} 话）",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        actionSheetChapter?.let { chapter ->
            val isRead = chapter.uuid in state.readChapterUuids
            val isBookmarked = chapter.uuid in state.bookmarkedChapterUuids
            val lastPage = state.chapterLastPageByUuid[chapter.uuid] ?: 0
            val dlStatus = state.downloadStatusByUuid[chapter.uuid]
            CmAdaptiveSheet(onDismissRequest = { actionSheetChapter = null }) {
                val closeSheet = LocalCmSheetClose.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CmSpace.md)
                        .padding(bottom = CmSpace.md),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = CmSpace.sm, vertical = CmSpace.xs),
                    )
                    ChapterSheetActionRow(icon = Icons.Rounded.PlayArrow, label = "从头阅读（第 1 页）") {
                        closeSheet()
                        openChapter(chapter, startPageOverride = 0)
                    }
                    if (lastPage > 0) {
                        ChapterSheetActionRow(icon = Icons.Rounded.Refresh, label = "从上次页继续（第 ${lastPage + 1} 页）") {
                            closeSheet()
                            openChapter(chapter, startPageOverride = lastPage)
                        }
                    }
                    ChapterSheetActionRow(
                        icon = Icons.Rounded.Done,
                        label = if (isRead) "标记为未读" else "标记为已读",
                    ) {
                        closeSheet()
                        scope.launch {
                            screenModel.applyBatchRead(
                                toMarkRead = if (isRead) emptyList() else listOf(chapter.uuid),
                                toMarkUnread = if (isRead) listOf(chapter.uuid) else emptyList(),
                            )
                        }
                        feedback.show(if (isRead) "已标为未读" else "已标为已读")
                    }
                    ChapterSheetActionRow(
                        icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = if (isBookmarked) "移除本书签" else "添加书签",
                    ) {
                        closeSheet()
                        screenModel.toggleChapterBookmark(chapter, !isBookmarked) { msg -> feedback.show(msg) }
                    }
                    when (dlStatus) {
                        DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                            ChapterSheetActionRow(icon = Icons.Rounded.Close, label = "取消本话下载并清理临时文件") {
                                closeSheet()
                                confirmCancelChapter = chapter
                            }
                        }
                        DownloadStatus.DONE -> {
                            ChapterSheetActionRow(icon = Icons.Outlined.DeleteOutline, label = "删除本话离线缓存文件") {
                                closeSheet()
                                confirmDeleteChapter = chapter
                            }
                        }
                        else -> {
                            ChapterSheetActionRow(icon = Icons.Outlined.Download, label = "离线下载本话") {
                                closeSheet()
                                handleDownloadAction(chapter)
                            }
                        }
                    }
                }
            }
        }

        batchReadTarget?.let { targetRead ->
            val plan = planBatchMarkRead(
                chapterUuids = filteredChapters.map { it.uuid },
                currentReadUuids = state.readChapterUuids,
                targetRead = targetRead,
            )
            CmConfirmDialog(
                title = if (targetRead) "当前筛选章节标为已读？" else "当前筛选章节标为未读？",
                text = if (plan.changedCount == 0) {
                    "当前筛选的 ${filteredChapters.size} 话均已是指定状态，无需修改。"
                } else {
                    "将把当前筛选的 ${filteredChapters.size} 话中需要变更的 ${plan.changedCount} 话标为${if (targetRead) "已读" else "未读"}（不影响其他未筛选章节）。操作后可在提示条中撤销。"
                },
                confirmText = if (plan.changedCount == 0) "知道了" else "确认修改",
                destructive = !targetRead && plan.changedCount > 0,
                onConfirm = {
                    val capturedPlan = plan
                    batchReadTarget = null
                    if (capturedPlan.changedCount > 0) {
                        scope.launch {
                            screenModel.applyBatchRead(capturedPlan.toMarkRead, capturedPlan.toMarkUnread)
                        }
                        val undoPlan = capturedPlan.invert()
                        feedback.show(
                            message = "已更新 ${capturedPlan.changedCount} 话的已读状态",
                            actionLabel = "撤销",
                            onAction = {
                                scope.launch {
                                    screenModel.applyBatchRead(undoPlan.toMarkRead, undoPlan.toMarkUnread)
                                }
                                feedback.show("已恢复原来的已读状态")
                            },
                        )
                    }
                },
                onDismiss = { batchReadTarget = null },
            )
        }

        confirmDeleteChapter?.let { chapter ->
            CmConfirmDialog(
                title = "删除离线缓存？",
                text = "将从本机移除「${chapter.name.ifBlank { "本话" }}」已下载的图片文件（保留已读与书签记录）。",
                confirmText = "删除离线文件",
                onConfirm = {
                    confirmDeleteChapter = null
                    screenModel.deleteChapterDownload(chapter.uuid)
                    feedback.show("已删除离线缓存：${chapter.name.ifBlank { "本话" }}")
                },
                onDismiss = { confirmDeleteChapter = null },
            )
        }

        confirmCancelChapter?.let { chapter ->
            CmConfirmDialog(
                title = "取消下载？",
                text = "将停止下载「${chapter.name.ifBlank { "本话" }}」并清理未完成的临时文件。",
                confirmText = "取消下载",
                onConfirm = {
                    confirmCancelChapter = null
                    screenModel.deleteChapterDownload(chapter.uuid)
                    feedback.show("已取消下载任务")
                },
                onDismiss = { confirmCancelChapter = null },
            )
        }
    }

    companion object {
        private const val GROUP_ALL = "__all__"
    }
}

@Composable
private fun ChapterSheetActionRow(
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
private fun ComicSynopsisAliasAndTags(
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
private fun ChapterDirectoryHeader(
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
                horizontalArrangement = Arrangement.spacedBy(CmSpace.xs),
            ) {
                Text(
                    text = "章节目录",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DetailSortToggle(
                    descending = sortDescending,
                    onToggle = onToggleSort,
                    showLabel = false,
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .cmPressable(pressedScale = 0.95f, onClick = onToggleGrid)
                        .semantics(mergeDescendants = true) {
                            contentDescription = if (isGridMode) "切换列表视图" else "切换网格视图"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = isGridMode,
                        transitionSpec = { fadeIn(tween(if (reducedMotion) 60 else 150)) togetherWith fadeOut(tween(120)) },
                        label = "viewModeIcon",
                    ) { grid ->
                        Icon(
                            imageVector = if (grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (showSearchToggle) {
                    CmIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = if (searchExpanded) "收起章节搜索" else "搜索章节",
                        onClick = onToggleSearch,
                        visualSize = 40.dp,
                        iconSize = 20.dp,
                        containerColor = if (searchExpanded) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    )
                }
                Box {
                    CmIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "批量管理章节已读状态",
                        onClick = { onBatchMenuChange(true) },
                        visualSize = 40.dp,
                        iconSize = 20.dp,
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
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(CmRadius.sm))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .cmPressable(pressedScale = 0.97f, onClick = { segMenuExpanded = true })
                                .semantics(mergeDescendants = true) { contentDescription = "分段跳转章节区间，当前 $currentLabel" }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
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
private fun ChapterTypeTabItem(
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
            .clip(RoundedCornerShape(CmRadius.xs))
            .cmPressable(pressedScale = 0.97f, onClick = onClick)
            .semantics(mergeDescendants = true) { selected = isSelected }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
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
private fun ChapterGridCell(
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
private fun ChapterListRow(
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
                val bookmarkSet = rows.filter { it.bookmark == 1L }.mapTo(HashSet()) { it.chapter_uuid }
                val pageMap = rows.associate { it.chapter_uuid to it.last_page_read.toInt() }
                mutableState.update {
                    it.copy(
                        readChapterUuids = readSet,
                        bookmarkedChapterUuids = bookmarkSet,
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
                            lastReadPositionValue = row.position_value,
                            lastReadTotalValue = row.total_value,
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
                    list.map { ch -> buildChapterCacheRow(groupKey, groupName, ch) }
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
        return apiService.getAllComicChapters(pathWord = pathWord, groupPathWord = groupPathWord)
    }

    private fun buildChapterCacheRow(groupKey: String, groupName: String, ch: ChapterSummaryDto): Comic_chapter {
        return Comic_chapter(
            comic_path_word = pathWord,
            chapter_uuid = ch.uuid,
            group_path_word = ch.groupPathWord.ifBlank { groupKey },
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

    /** Ensures chapter rows exist locally before bookmark / batch-read updates without touching read flags. */
    private suspend fun ensureChaptersCached(chapters: List<ChapterSummaryDto>) {
        if (chapters.isEmpty()) return
        val existing = runCatching { bookshelfRepository.getChapters(pathWord).map { it.chapter_uuid }.toSet() }
            .getOrDefault(emptySet())
        val missing = chapters.filter { it.uuid !in existing }
        if (missing.isEmpty()) return
        val groupMap = state.value.groups
        val rows = missing.map { ch ->
            val gk = ch.groupPathWord.ifBlank { "default" }
            val gname = groupMap[gk]?.name?.ifBlank { gk } ?: "默认"
            buildChapterCacheRow(gk, gname, ch)
        }
        runCatching { bookshelfRepository.upsertChapters(rows) }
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
        if (state.value.isCloudSyncing) return
        val comicUuid = state.value.comic?.uuid.orEmpty()
        if (comicUuid.isBlank()) {
            onToast("漫画信息尚未加载完成")
            return
        }
        val target = !state.value.isCloudCollected
        screenModelScope.launch {
            mutableState.update { it.copy(isCloudSyncing = true) }
            runCatching { apiService.collectComic(comicId = comicUuid, isCollect = target) }
                .onSuccess {
                    mutableState.update { it.copy(isCloudCollected = target, isCloudSyncing = false) }
                    onToast(if (target) "已加入云端书架" else "已取消云端收藏")
                }
                .onFailure { err ->
                    mutableState.update { it.copy(isCloudSyncing = false) }
                    onToast(err.message ?: "云收藏操作失败")
                }
        }
    }

    fun toggleChapterBookmark(chapter: ChapterSummaryDto, bookmark: Boolean, onMessage: (String) -> Unit) {
        screenModelScope.launch {
            runCatching {
                ensureChaptersCached(listOf(chapter))
                bookshelfRepository.setChapterBookmark(pathWord, chapter.uuid, bookmark)
            }.onSuccess {
                onMessage(if (bookmark) "已添加书签" else "已移除书签")
            }.onFailure { err ->
                onMessage(err.message ?: "书签操作失败")
            }
        }
    }

    suspend fun applyBatchRead(toMarkRead: List<String>, toMarkUnread: List<String>) {
        val allAffectedIds = (toMarkRead + toMarkUnread).toSet()
        val allChapters = state.value.chaptersByGroup.values.flatten().filter { it.uuid in allAffectedIds }
        ensureChaptersCached(allChapters)
        if (toMarkRead.isNotEmpty()) {
            bookshelfRepository.markChaptersRead(pathWord, toMarkRead, true)
        }
        if (toMarkUnread.isNotEmpty()) {
            bookshelfRepository.markChaptersRead(pathWord, toMarkUnread, false)
        }
    }

    fun enqueueChapterDownload(chapter: ChapterSummaryDto) {
        downloadManager.enqueueComicChapter(
            comicPathWord = pathWord,
            chapterUuid = chapter.uuid,
            chapterName = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
        )
        // Cache work metadata into bookshelf_item with favorite=false ONLY when no row exists yet,
        // never overwriting an existing favorite flag or custom category_id.
        screenModelScope.launch {
            runCatching {
                val existing = bookshelfRepository.getItem(MediaType.COMIC, pathWord)
                if (existing == null) {
                    val comic = state.value.comic
                    bookshelfRepository.upsertItem(
                        type = MediaType.COMIC,
                        pathWord = pathWord,
                        uuid = comic?.uuid.orEmpty(),
                        title = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord },
                        cover = comic?.cover?.ifBlank { initialCover } ?: initialCover,
                        author = comic?.author?.joinToString(" / ") { it.name }?.ifBlank { initialAuthor } ?: initialAuthor,
                        status = comic?.status?.value?.toLong() ?: 0L,
                        favorite = false,
                        categoryId = 0L,
                        lastChapterName = chapter.name.ifBlank { initialTitle },
                    )
                }
            }
        }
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
        val isCloudSyncing: Boolean = false,
        val lastReadChapterUuid: String = "",
        val lastReadChapterName: String = "",
        val lastReadPositionValue: Long = 0L,
        val lastReadTotalValue: Long = 0L,
        val readChapterUuids: Set<String> = emptySet(),
        val bookmarkedChapterUuids: Set<String> = emptySet(),
        val chapterLastPageByUuid: Map<String, Int> = emptyMap(),
        val downloadStatusByUuid: Map<String, DownloadStatus> = emptyMap(),
        val error: String? = null,
    )
}

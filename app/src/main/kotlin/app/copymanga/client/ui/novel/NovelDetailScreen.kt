package app.copymanga.client.ui.novel

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
import app.copymanga.client.ui.detail.DetailActionTile
import app.copymanga.client.ui.detail.DetailBouncyToggleIcon
import app.copymanga.client.ui.detail.DetailPrimaryCtaButton
import app.copymanga.client.ui.detail.DetailSortToggle
import app.copymanga.client.ui.detail.DetailTagFlow
import app.copymanga.client.ui.detail.computeTopBarCollapseProgress
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.core.data.repository.CopyMangaMediaProgress
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.design.CmCoverLightboxDialog
import app.copymanga.core.design.CmDetailGlassTopBar
import app.copymanga.core.design.CmDetailHero
import app.copymanga.core.design.CmDetailSynopsisCard
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BookDetailDto
import app.copymanga.core.network.dto.BookVolumeDto
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.core.design.CmNovelDetailSkeleton

class NovelDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "",
    private val fallbackCover: String = "",
) : Screen() {

    @OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val scope = rememberCoroutineScope()
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val screenModel = rememberScreenModel(tag = pathWord) { NovelDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val lifecycleOwner = LocalLifecycleOwner.current
        val detailHazeState = remember { HazeState() }
        val listState = rememberLazyListState()
        val leftPaneScrollState = rememberScrollState()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val density = LocalDensity.current

        var reverseOrder by remember { mutableStateOf(false) }
        var showCoverLightbox by remember { mutableStateOf(false) }
        var moreMenuExpanded by remember { mutableStateOf(false) }
        var topBarHeightPx by remember { mutableIntStateOf(0) }

        val collapseProgress by remember {
            derivedStateOf {
                computeTopBarCollapseProgress(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            }
        }

        DisposableEffect(lifecycleOwner, screenModel) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    screenModel.refreshProgress()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val book = state.book
        val coverUrl = book?.cover?.ifBlank { fallbackCover } ?: fallbackCover
        val title = book?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
        val resumeVol = state.lastProgress?.let { p -> state.volumes.firstOrNull { it.id == p.itemId } }
            ?: state.volumes.firstOrNull()

        fun openVolume(vol: BookVolumeDto) {
            navigator.pushOnce(
                NovelReaderScreen(
                    bookPathWord = pathWord,
                    bookTitle = title,
                    bookCover = coverUrl,
                    volumeId = vol.id,
                    volumeName = vol.name,
                    allVolumeIds = state.volumes.map { it.id },
                    allVolumeNames = state.volumes.map { it.name },
                ),
            )
        }

        val statusBarDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
        val measuredTopBarDp = with(density) { topBarHeightPx.toDp() }
        val rightListTopPadding = if (topBarHeightPx > 0) measuredTopBarDp + 8.dp else 108.dp
        val heroTopPaddingInTwoPane = (measuredTopBarDp - statusBarDp + 12.dp).coerceAtLeast(60.dp)

        if (state.isLoading && book == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CmNovelDetailSkeleton(
                    useTwoPane = useTwoPane,
                    leftPaneWidth = detailSidePaneWidth(),
                    rightTopPadding = rightListTopPadding,
                )
                CmDetailGlassTopBar(
                    title = title,
                    scrolledPastHero = false,
                    collapseProgress = 0f,
                    hazeState = detailHazeState,
                    onBack = { navigator.pop() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        } else if (state.error != null && book == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load() },
                    modifier = Modifier.fillMaxSize(),
                )
                CmDetailGlassTopBar(
                    title = title,
                    scrolledPastHero = false,
                    collapseProgress = 0f,
                    hazeState = detailHazeState,
                    onBack = { navigator.pop() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        } else {
            val orderedVolumes = remember(state.volumes, reverseOrder) {
                if (reverseOrder) state.volumes.asReversed() else state.volumes
            }

            val heroContent: @Composable (Dp) -> Unit = { topPad ->
                CmDetailHero(
                    title = title.ifBlank { pathWord },
                    coverUrl = coverUrl,
                    topPadding = topPad,
                    coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp,
                    onCoverClick = if (coverUrl.isNotBlank()) ({ showCoverLightbox = true }) else null,
                    metaContent = {
                        val authors = book?.author?.joinToString(" / ") { it.name }.orEmpty()
                        if (authors.isNotBlank()) {
                            Text(
                                text = authors,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val statusText = listOfNotNull(
                                book?.status?.display?.takeIf(String::isNotBlank),
                                book?.region?.display?.takeIf(String::isNotBlank),
                            ).joinToString(" · ")
                            if (statusText.isNotBlank()) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val pop = book?.popular ?: 0
                            if (pop > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = cm.flame,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = formatPopularCount(pop.toLong()),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cm.flame,
                                    )
                                }
                            }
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
                        label = when {
                            resumeVol == null -> "暂无分卷"
                            state.lastProgress != null -> "继续阅读 · ${resumeVol.name}"
                            else -> "开始阅读 · ${resumeVol.name}"
                        },
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        enabled = resumeVol != null,
                        onClick = { resumeVol?.let(::openVolume) },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DetailActionTile(
                            label = if (state.isCollected) "已收藏" else "收藏",
                            highlighted = state.isCollected,
                            onClick = {
                                if (!prefs.isLoggedIn()) {
                                    feedback.show(
                                        message = "登录后可加入轻小说云书架",
                                        actionLabel = "去登录",
                                        onAction = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                    )
                                } else {
                                    screenModel.toggleCollect { msg -> feedback.show(msg) }
                                }
                            },
                            iconContent = { tint ->
                                DetailBouncyToggleIcon(
                                    active = state.isCollected,
                                    activeIcon = Icons.Rounded.Bookmark,
                                    inactiveIcon = Icons.Outlined.BookmarkBorder,
                                    tint = tint,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (book != null) {
                            DetailActionTile(
                                label = "书评",
                                icon = Icons.AutoMirrored.Outlined.Chat,
                                highlighted = false,
                                onClick = {
                                    navigator.pushOnce(
                                        CopyMangaCommentsScreen(
                                            targetType = CommentTargetType.BOOK,
                                            targetId = book.uuid,
                                            title = "${book.name} · 书评",
                                            pathWordForLookup = pathWord,
                                        ),
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            val synopsisAndTags: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
                ) {
                    if (!book?.brief.isNullOrBlank()) {
                        CmDetailSynopsisCard(text = book.brief)
                    }
                    if (!book?.theme.isNullOrEmpty()) {
                        DetailTagFlow(tags = book.theme.map { it.name to it.pathWord }, onTagClick = null)
                    }
                }
            }

            val volumeItems: LazyListScope.() -> Unit = {
                item(key = "vol_header", contentType = "list_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "分卷目录",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${state.volumes.size} 卷",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (state.volumes.size > 1) {
                            DetailSortToggle(
                                descending = reverseOrder,
                                onToggle = {
                                    reverseOrder = !reverseOrder
                                    scope.launch {
                                        if (reducedMotion) listState.scrollToItem(0) else listState.animateScrollToItem(0)
                                    }
                                },
                            )
                        }
                    }
                }

                if (orderedVolumes.isEmpty()) {
                    item(key = "empty_vols", contentType = "empty") {
                        CopyMangaEmptyView("暂无可阅读分卷")
                    }
                } else {
                    itemsIndexed(
                        items = orderedVolumes,
                        key = { _, v -> v.id },
                        contentType = { _, _ -> "novel_volume_row" },
                    ) { idx, volume ->
                        val displayNum = if (reverseOrder) state.volumes.size - idx else idx + 1
                        val isLastRead = state.lastProgress?.itemId == volume.id
                        val shape = androidx.compose.foundation.shape.RoundedCornerShape(CmRadius.md)
                        Surface(
                            shape = shape,
                            color = if (isLastRead) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                cardContainerColor()
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isLastRead) 1.dp else 0.5.dp,
                                color = if (isLastRead) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                } else {
                                    cardBorderColor()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = windowLayout.horizontalPadding, vertical = 3.dp)
                                .animateItem(
                                    cmItemFadeSpec(reducedMotion),
                                    cmItemPlacementSpec(reducedMotion),
                                    cmItemFadeSpec(reducedMotion),
                                )
                                .semantics(mergeDescendants = true) {
                                    stateDescription = if (isLastRead) "最近阅读的分卷" else ""
                                }
                                .cmPressable(pressedScale = 0.985f) { openVolume(volume) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "$displayNum. ${volume.name}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isLastRead) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (isLastRead) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isLastRead) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = "续读",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                if (useTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = detailHazeState),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(detailSidePaneWidth())
                                .fillMaxHeight()
                                .verticalScroll(leftPaneScrollState)
                                .padding(bottom = 32.dp),
                        ) {
                            heroContent(heroTopPaddingInTwoPane)
                            actionDockSection()
                            synopsisAndTags()
                        }
                        if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                            Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                        } else {
                            VerticalDivider(thickness = 0.5.dp, color = cardBorderColor())
                        }
                        PullToRefreshBox(
                            isRefreshing = state.isRefreshing,
                            onRefresh = { screenModel.load(refreshing = true) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(top = rightListTopPadding, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                volumeItems()
                            }
                        }
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { screenModel.load(refreshing = true) },
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = detailHazeState),
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(key = "header", contentType = "hero") { heroContent(58.dp) }
                            item(key = "actions", contentType = "actions") { actionDockSection() }
                            item(key = "brief_tags", contentType = "synopsis") { synopsisAndTags() }
                            volumeItems()
                        }
                    }
                }

                CmDetailGlassTopBar(
                    title = title.ifBlank { pathWord },
                    scrolledPastHero = useTwoPane || collapseProgress > 0.01f,
                    collapseProgress = if (useTwoPane) 1f else collapseProgress,
                    hazeState = detailHazeState,
                    onBack = { navigator.pop() },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height },
                    actions = {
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
                                    text = { Text("刷新作品与分卷") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        screenModel.load(refreshing = true)
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }

        if (showCoverLightbox && coverUrl.isNotBlank()) {
            CmCoverLightboxDialog(
                coverUrl = coverUrl,
                title = title,
                onDismiss = { showCoverLightbox = false },
            )
        }
    }
}

class NovelDetailScreenModel(
    private val pathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val progressStore: CopyMangaProgressStore = koinGet(),
) : StateScreenModel<NovelDetailScreenModel.State>(State()) {

    init {
        load()
    }

    fun load(refreshing: Boolean = false) {
        if (state.value.isLoading && refreshing) return
        screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing || it.book == null,
                    isRefreshing = refreshing && it.book != null,
                    error = if (it.book == null) null else it.error,
                )
            }
            val (detailRes, volumesRes, progress) = coroutineScope {
                val detailDeferred = async { runCatching { apiService.getBookDetail(pathWord) } }
                val volumesDeferred = async { runCatching { apiService.getBookVolumes(pathWord) } }
                val progressDeferred = async {
                    runCatching { progressStore.get(CopyMangaProgressStore.TYPE_NOVEL, pathWord) }.getOrNull()
                }
                Triple(detailDeferred.await(), volumesDeferred.await(), progressDeferred.await())
            }

            mutableState.update { prev ->
                prev.copy(
                    isLoading = false,
                    isRefreshing = false,
                    book = detailRes.getOrNull()?.book ?: prev.book,
                    isCollected = if (detailRes.isSuccess) ((detailRes.getOrNull()?.collect ?: 0) > 0) else prev.isCollected,
                    volumes = volumesRes.getOrNull()?.list?.takeIf { it.isNotEmpty() || prev.volumes.isEmpty() } ?: prev.volumes,
                    lastProgress = progress,
                    error = if (detailRes.isFailure && prev.book == null) detailRes.exceptionOrNull()?.message else null,
                )
            }
        }
    }

    fun refreshProgress() {
        screenModelScope.launch {
            val progress = runCatching {
                progressStore.get(CopyMangaProgressStore.TYPE_NOVEL, pathWord)
            }.getOrNull()
            mutableState.update { it.copy(lastProgress = progress) }
        }
    }

    fun toggleCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        val bookUuid = state.value.book?.uuid ?: return
        val target = !state.value.isCollected
        screenModelScope.launch {
            runCatching { apiService.collectBook(bookUuid, target) }
                .onSuccess {
                    mutableState.update { it.copy(isCollected = target) }
                    onToast(if (target) "已加入轻小说云书架" else "已取消收藏")
                }
                .onFailure { onToast(it.message ?: "操作失败") }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val book: BookDetailDto? = null,
        val volumes: List<BookVolumeDto> = emptyList(),
        val isCollected: Boolean = false,
        val lastProgress: CopyMangaMediaProgress? = null,
        val error: String? = null,
    )
}

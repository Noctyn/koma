package app.copymanga.client.ui.discover

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.res.painterResource
import app.copymanga.client.R

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import app.copymanga.client.util.collectAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import app.copymanga.core.design.cmIsDark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import java.util.Locale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberNavigatorScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.client.util.isTabletUi
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BannerDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.HomeIndexResultsDto
import app.copymanga.core.network.dto.RankItemDto
import app.copymanga.core.network.dto.TopicItemDto
import app.copymanga.client.ui.CopyMangaNavigator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cardBorderColor
import app.copymanga.client.ui.detail.resolveHistoryResumeStartPage
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmGlassTopBar
import app.copymanga.core.design.CmImmersiveTab
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CopyMangaRankBadge
import app.copymanga.core.design.CopyMangaSectionHeader
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmPressable
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.history.HistoryScreen
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.ui.profile.LineSettingsScreen
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.feature.reader.ReaderEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet
import kotlin.math.absoluteValue
import app.copymanga.client.util.CmTab as VoyagerTab
import app.copymanga.client.util.CmTabScrollBus
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmDiscoverHomeSkeleton

data object CopyMangaDiscoverTab : VoyagerTab, CmImmersiveTab {
    @Suppress("unused")
    private fun readResolve(): Any = CopyMangaDiscoverTab

    private var savedSubTabPage = 0
    private var savedHomeIndex = 0
    private var savedHomeOffset = 0
    private var savedNewestIndex = 0
    private var savedNewestOffset = 0
    private var savedFilterIndex = 0
    private var savedFilterOffset = 0
    private var savedRankIndex = 0
    private var savedRankOffset = 0

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            return TabOptions(
                index = 0u,
                title = "精选",
                icon = rememberVectorPainter(if (isSelected) Icons.Rounded.Explore else Icons.Outlined.Explore),
            )
        }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val screenModel = navigator.rememberNavigatorScreenModel { CopyMangaDiscoverScreenModel() }
        val newestScreenModel = navigator.rememberNavigatorScreenModel { FeaturedNewestScreenModel() }
        val filterScreenModel = navigator.rememberNavigatorScreenModel { FeaturedFilterScreenModel() }
        val rankScreenModel = navigator.rememberNavigatorScreenModel { FeaturedRankScreenModel() }
        val state by screenModel.state.collectAsState()

        val subTabs = remember { listOf("首页", "全新上架", "发现", "排行榜") }
        val pagerState = rememberPagerState(
            initialPage = savedSubTabPage.coerceIn(0, subTabs.lastIndex),
            pageCount = { subTabs.size },
        )
        val homeListState = rememberLazyListState(savedHomeIndex, savedHomeOffset)
        val newestGridState = rememberLazyGridState(savedNewestIndex, savedNewestOffset)
        val filterGridState = rememberLazyGridState(savedFilterIndex, savedFilterOffset)
        val rankGridState = rememberLazyGridState(savedRankIndex, savedRankOffset)
        val reducedMotion = app.copymanga.core.design.LocalCmReducedMotion.current

        DisposableEffect(pagerState, homeListState, newestGridState, filterGridState, rankGridState) {
            onDispose {
                savedSubTabPage = pagerState.currentPage
                savedHomeIndex = homeListState.firstVisibleItemIndex
                savedHomeOffset = homeListState.firstVisibleItemScrollOffset
                savedNewestIndex = newestGridState.firstVisibleItemIndex
                savedNewestOffset = newestGridState.firstVisibleItemScrollOffset
                savedFilterIndex = filterGridState.firstVisibleItemIndex
                savedFilterOffset = filterGridState.firstVisibleItemScrollOffset
                savedRankIndex = rankGridState.firstVisibleItemIndex
                savedRankOffset = rankGridState.firstVisibleItemScrollOffset
            }
        }

        LaunchedEffect(key, pagerState, reducedMotion) {
            CmTabScrollBus.events.collect { eventTabKey ->
                if (eventTabKey == key) {
                    if (reducedMotion) {
                        when (pagerState.currentPage) {
                            0 -> homeListState.scrollToItem(0)
                            1 -> newestGridState.scrollToItem(0)
                            2 -> filterGridState.scrollToItem(0)
                            else -> rankGridState.scrollToItem(0)
                        }
                    } else {
                        when (pagerState.currentPage) {
                            0 -> homeListState.animateScrollToItem(0)
                            1 -> newestGridState.animateScrollToItem(0)
                            2 -> filterGridState.animateScrollToItem(0)
                            else -> rankGridState.animateScrollToItem(0)
                        }
                    }
                }
            }
        }
        var pendingFilterTop by remember { mutableStateOf<String?>(null) }
        val tabHazeState = remember { HazeState() }
        val windowLayout = LocalCmWindowLayout.current
        val isTablet = windowLayout.isTablet
        var topBarHeight by remember { mutableStateOf(if (isTablet) 72.dp else 108.dp) }
        val bottomBarPadding = LocalCmBottomBarPadding.current
        val copyMangaPrefs = remember { koinGet<CopyMangaPreferences>() }
        val hideMediaHub by copyMangaPrefs.hideMediaHub().collectAsState()
        val hideNovel by copyMangaPrefs.hideNovel().collectAsState()
        val hideNovelBanner = hideMediaHub || hideNovel
        val cm = MaterialTheme.cm

        LaunchedEffect(pagerState.currentPage) {
            when (pagerState.currentPage) {
                1 -> newestScreenModel.ensureLoaded()
                2 -> filterScreenModel.ensureLoaded()
                3 -> rankScreenModel.ensureLoaded()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 0,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = tabHazeState),
            ) { page ->
                when (page) {
                    0 -> FeaturedHomeSubTab(
                        state = state,
                        hideMediaHub = hideNovelBanner,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        listState = homeListState,
                        onRefresh = { screenModel.load(refresh = true) },
                        onShuffleRecs = { screenModel.shuffleRecommendations() },
                        onSelectHomeRankTab = screenModel::selectHomeRankDateType,
                        onOpenLineSettings = { navigator.pushOnce(LineSettingsScreen()) },
                        onOpenComic = { comic, sectionId ->
                            val coverKey = if (sectionId.isBlank()) null else "discover:$sectionId:${comic.pathWord}"
                            scope.launch {
                                CopyMangaNavigator.openComic(
                                    navigator = navigator,
                                    comic = comic,
                                    coverTransitionKey = coverKey,
                                )
                            }
                        },
                        onOpenBanner = { banner ->
                            val comic = banner.comic
                            when {
                                comic != null && comic.pathWord.isNotBlank() -> {
                                    scope.launch { CopyMangaNavigator.openComic(navigator, comic) }
                                }
                                banner.type == 2 && banner.outUuid.isNotBlank() -> {
                                    navigator.pushOnce(PortraitDetailScreen(banner.outUuid, banner.brief, banner.cover))
                                }
                                banner.outUuid.isNotBlank() &&
                                    !banner.outUuid.startsWith("http") &&
                                    !banner.outUuid.startsWith("/") -> {
                                    navigator.pushOnce(CopyMangaTopicDetailScreen(banner.outUuid, banner.brief))
                                }
                            }
                        },
                        onOpenAllHistory = { navigator.pushOnce(HistoryScreen()) },
                        onOpenHistoryDetail = { entry ->
                            when (MediaType.fromValue(entry.media_type)) {
                                MediaType.COMIC -> scope.launch {
                                    CopyMangaNavigator.openComic(
                                        navigator = navigator,
                                        pathWord = entry.path_word,
                                        title = entry.title,
                                        cover = entry.cover,
                                    )
                                }
                                MediaType.NOVEL -> navigator.pushOnce(
                                    NovelDetailScreen(entry.path_word, entry.title, entry.cover),
                                )
                                MediaType.CARTOON -> navigator.pushOnce(
                                    CartoonDetailScreen(entry.path_word, entry.title, entry.cover),
                                )
                                MediaType.PORTRAIT -> navigator.pushOnce(
                                    PortraitDetailScreen(entry.path_word, entry.title, entry.cover),
                                )
                            }
                        },
                        onResumeHistory = { entry ->
                            when (MediaType.fromValue(entry.media_type)) {
                                MediaType.COMIC -> if (entry.item_id.isNotBlank()) {
                                    ReaderEntry.launch(
                                        context = context,
                                        params = ReaderEntry.LaunchParams(
                                            comicPathWord = entry.path_word,
                                            comicTitle = entry.title,
                                            comicCover = entry.cover,
                                            chapterUuid = entry.item_id,
                                            chapterName = entry.item_name,
                                            startPage = resolveHistoryResumeStartPage(entry.position_value, entry.total_value),
                                        ),
                                    )
                                } else {
                                    scope.launch {
                                        CopyMangaNavigator.openComic(
                                            navigator = navigator,
                                            pathWord = entry.path_word,
                                            title = entry.title,
                                            cover = entry.cover,
                                        )
                                    }
                                }
                                MediaType.NOVEL -> navigator.pushOnce(
                                    NovelDetailScreen(entry.path_word, entry.title, entry.cover),
                                )
                                MediaType.CARTOON -> navigator.pushOnce(
                                    CartoonDetailScreen(entry.path_word, entry.title, entry.cover),
                                )
                                MediaType.PORTRAIT -> navigator.pushOnce(
                                    PortraitDetailScreen(entry.path_word, entry.title, entry.cover),
                                )
                            }
                        },
                        onOpenMoreRecs = {
                            navigator.pushOnce(CopyMangaCollectionScreen(CopyMangaCollectionType.RECOMMEND))
                        },
                        onOpenTopics = { navigator.pushOnce(CopyMangaTopicListScreen()) },
                        onOpenTopicDetail = { topic ->
                            navigator.pushOnce(CopyMangaTopicDetailScreen(topic.pathWord, topic.title))
                        },
                        onSwitchToNewest = { scope.launch { pagerState.animateScrollToPage(1) } },
                        onSwitchToFilterFinished = {
                            pendingFilterTop = "finish"
                            scope.launch { pagerState.animateScrollToPage(2) }
                        },
                        onSwitchToRank = { scope.launch { pagerState.animateScrollToPage(3) } },
                    )
                    1 -> FeaturedNewestSubTab(
                        navigator = navigator,
                        screenModel = newestScreenModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        externalGridState = newestGridState,
                    )
                    2 -> FeaturedFilterSubTab(
                        navigator = navigator,
                        screenModel = filterScreenModel,
                        externalTopRequest = pendingFilterTop,
                        onExternalTopConsumed = { pendingFilterTop = null },
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        externalGridState = filterGridState,
                    )
                    else -> FeaturedRankSubTab(
                        navigator = navigator,
                        screenModel = rankScreenModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        externalGridState = rankGridState,
                    )
                }
            }

            // Floating Glass Top Bar: compact single-row on tablet, stacked on phone
            var lastSubTabTapIdx by remember { mutableStateOf(-1) }
            var lastSubTabTapAtMs by remember { mutableStateOf(0L) }
            val onTopSubTabClick: (Int) -> Unit = { index ->
                if (index != pagerState.currentPage) {
                    lastSubTabTapIdx = -1
                    lastSubTabTapAtMs = 0L
                    scope.launch { pagerState.animateScrollToPage(index) }
                } else {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (lastSubTabTapIdx == index && now - lastSubTabTapAtMs <= 400L) {
                        lastSubTabTapIdx = -1
                        lastSubTabTapAtMs = 0L
                        scope.launch {
                            when (index) {
                                0 -> homeListState.animateScrollToItem(0)
                                1 -> newestGridState.animateScrollToItem(0)
                                2 -> filterGridState.animateScrollToItem(0)
                                else -> rankGridState.animateScrollToItem(0)
                            }
                        }
                    } else {
                        lastSubTabTapIdx = index
                        lastSubTabTapAtMs = now
                    }
                }
            }
            CmGlassTopBar(
                hazeState = tabHazeState,
                onHeightChanged = { if (it > 0.dp) topBarHeight = it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                val searchHintText = "搜索漫画、作者…" 
                if (isTablet) {
                    val isExpanded = windowLayout.isExpanded
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CmSegmentedTabs(
                            tabs = subTabs,
                            pagerState = pagerState,
                            onTabClick = onTopSubTabClick,
                            modifier = Modifier.width(if (isExpanded) 380.dp else 320.dp),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(
                                if (MaterialTheme.cmIsDark) {
                                    R.drawable.ic_koma_wordmark_dark
                                } else {
                                    R.drawable.ic_koma_wordmark_light
                                },
                            ),
                            contentDescription = "格间 Koma",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(22.dp)
                                .padding(end = 2.dp),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .cmPressable(pressedScale = 0.985f, onClickLabel = "打开搜索") {
                                    navigator.pushOnce(CopyMangaSearchScreen())
                                },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(0.5.dp, cm.cardBorder, CircleShape)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = searchHintText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        CmGlassIconButton(
                            onClick = { navigator.pushOnce(HistoryScreen()) },
                            hazeState = null,
                            size = 40.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "阅读历史",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    CmSegmentedTabs(
                        tabs = subTabs,
                        pagerState = pagerState,
                        onTabClick = onTopSubTabClick,
                        modifier = Modifier.padding(start = CmSpace.md, end = CmSpace.md, bottom = 2.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeaturedHomeSubTab(
    state: CopyMangaDiscoverScreenModel.State,
    hideMediaHub: Boolean,
    topPadding: Dp,
    bottomPadding: Dp,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onShuffleRecs: () -> Unit,
    onSelectHomeRankTab: (String) -> Unit,
    onOpenLineSettings: () -> Unit,
    onOpenComic: (ComicSummaryDto, String) -> Unit,
    onOpenBanner: (BannerDto) -> Unit,
    onOpenAllHistory: () -> Unit,
    onOpenHistoryDetail: (Media_history) -> Unit,
    onResumeHistory: (Media_history) -> Unit,
    onOpenMoreRecs: () -> Unit,
    onOpenTopics: () -> Unit,
    onOpenTopicDetail: (TopicItemDto) -> Unit,
    onSwitchToNewest: () -> Unit,
    onSwitchToFilterFinished: () -> Unit,
    onSwitchToRank: () -> Unit,
) {
    val pullState = rememberPullToRefreshState()

    PullToRefreshBox(
        state = pullState,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = state.isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPadding),
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.isLoading && state.home == null -> {
                CmDiscoverHomeSkeleton(
                    topPadding = topPadding,
                    continueReadingCount = state.recentHistory.size.coerceAtMost(2),
                )
            }
            state.error != null && state.home == null -> {
                CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = onRefresh,
                    secondaryActionLabel = "切换线路",
                    onSecondaryAction = onOpenLineSettings,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
            }
            else -> {
                val home = state.home
                // Filter out ad / external-download promo banners (type 3 & 6) for ad-free experience
                val banners = remember(home?.banners, hideMediaHub) {
                    home?.banners.orEmpty().filter { banner ->
                        banner.type != 6 &&
                            banner.type != 3 &&
                            !(hideMediaHub && banner.type == 2 && banner.comic == null) &&
                            !banner.outUuid.startsWith("http") &&
                            !banner.outUuid.startsWith("/") &&
                            (banner.comic != null || banner.outUuid.isNotBlank())
                    }
                }
                val recs = state.shuffledRecs.ifEmpty {
                    home?.recComics?.list?.mapNotNull { it.resolveComic() }.orEmpty()
                }
                val topics = home?.topics?.list.orEmpty().ifEmpty { home?.topicsList?.list.orEmpty() }
                val hotUpdates = home?.hotComics?.mapNotNull { it.resolveComic() }.orEmpty()
                val newest = home?.newComics?.mapNotNull { it.resolveComic() }.orEmpty()
                    .ifEmpty { state.newestComics }
                val finished = home?.finishComics?.list.orEmpty()
                val homeRanks = when (state.homeRankDateType) {
                    "week" -> home?.rankWeekComics?.list.orEmpty()
                    "month" -> home?.rankMonthComics?.list.orEmpty()
                    else -> home?.rankDayComics?.list.orEmpty()
                }.ifEmpty { state.fallbackRanks }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        top = topPadding + 12.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // 1. Hero Banner Carousel (ad-free, expressive scale + progress pills)
                    if (banners.isNotEmpty()) {
                        item(key = "hero_banner") {
                            HeroBannerCarousel(
                                banners = banners,
                                onBannerClick = onOpenBanner,
                            )
                        }
                    }

                    // 2. Continue Reading Horizontal Glass Cards
                    if (state.recentHistory.isNotEmpty()) {
                        item(key = "continue_reading") {
                            ContinueReadingDock(
                                entries = state.recentHistory,
                                onAllHistoryClick = onOpenAllHistory,
                                onDetailClick = onOpenHistoryDetail,
                                onResumeClick = onResumeHistory,
                            )
                        }
                    }

                    // 3. 漫画推荐 (adaptive grid + paired capsule ButtonRow)
                    if (recs.isNotEmpty()) {
                        item(key = "recs") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CopyMangaSectionHeader(
                                    title = "漫画推荐",
                                    onMoreClick = onOpenMoreRecs,
                                    trailingContent = {
                                        val isShuffling = state.isShufflingRecs
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .cmPressable(
                                                    enabled = !isShuffling,
                                                    pressedScale = 0.96f,
                                                    onClick = onShuffleRecs,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (isShuffling) {
                                                    CmLoading(size = 13.dp)
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                }
                                                Text(
                                                    text = "换一批",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    },
                                )
                                HomeThreeColumnGrid(
                                    comics = recs,
                                    maxRows = 1,
                                    phoneMaxRows = 2,
                                    showChapterBadge = false,
                                    onComicClick = onOpenComic,
                                    sectionId = "recs",
                                )
                            }
                        }
                    }

                    // 4. 专题系列 (280dp wide cards with 24dp radius)
                    if (topics.isNotEmpty()) {
                        item(key = "topics") {
                            TopicHorizontalRail(
                                topics = topics,
                                onMoreClick = onOpenTopics,
                                onTopicClick = onOpenTopicDetail,
                            )
                        }
                    }

                    // 5. 热门更新 (12 items 3-column grid)
                    if (hotUpdates.isNotEmpty()) {
                        item(key = "hot_updates") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CopyMangaSectionHeader(
                                    title = "热门更新",
                                    subtitle = "高人气作品最新同步更新",
                                )
                                HomeThreeColumnGrid(
                                    comics = hotUpdates,
                                    maxRows = 2,
                                    phoneMaxRows = 4,
                                    showChapterBadge = true,
                                    onComicClick = onOpenComic,
                                    sectionId = "hot",
                                )
                            }
                        }
                    }

                    // 6. 全新上架 (6 items 3-column grid + tonal pill 「更多」)
                    if (newest.isNotEmpty()) {
                        item(key = "newest") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CopyMangaSectionHeader(
                                    title = "全新上架",
                                    onMoreClick = onSwitchToNewest,
                                )
                                HomeThreeColumnGrid(
                                    comics = newest,
                                    maxRows = 1,
                                    phoneMaxRows = 2,
                                    showChapterBadge = true,
                                    onComicClick = onOpenComic,
                                    sectionId = "newest",
                                )
                            }
                        }
                    }

                    // 7. 已完结 (6 items 3-column grid + tonal pill 「更多」)
                    if (finished.isNotEmpty()) {
                        item(key = "finished") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CopyMangaSectionHeader(
                                    title = "已完结",
                                    subtitle = "一口气畅爽看完",
                                    onMoreClick = onSwitchToFilterFinished,
                                )
                                HomeThreeColumnGrid(
                                    comics = finished,
                                    maxRows = 1,
                                    phoneMaxRows = 2,
                                    showChapterBadge = false,
                                    onComicClick = onOpenComic,
                                    sectionId = "finished",
                                )
                            }
                        }
                    }

                    // 8. 排行榜(男频) (2-1-3 领奖台 + 4-10 紧凑行)
                    if (homeRanks.isNotEmpty()) {
                        item(key = "home_ranks") {
                            HomeRankPodiumSection(
                                selectedDateType = state.homeRankDateType,
                                items = homeRanks.take(10),
                                onSelectDateType = onSelectHomeRankTab,
                                onAllRankClick = onSwitchToRank,
                                onComicClick = onOpenComic,
                            )
                        }
                    }
                }
            }
        }
    }
}


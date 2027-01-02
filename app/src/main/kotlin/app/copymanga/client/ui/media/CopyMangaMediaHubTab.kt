package app.copymanga.client.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.rememberNavigatorScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import app.copymanga.client.ui.cartoon.CartoonFilterRow
import app.copymanga.client.ui.cartoon.CartoonHomeContent
import app.copymanga.client.ui.cartoon.CartoonHomeScreenModel
import app.copymanga.client.ui.discover.CopyMangaSearchCategory
import app.copymanga.client.ui.discover.CopyMangaSearchScreen
import app.copymanga.client.ui.novel.NovelFilterRow
import app.copymanga.client.ui.novel.NovelHomeContent
import app.copymanga.client.ui.novel.NovelHomeScreenModel
import app.copymanga.client.ui.portrait.PortraitFilterRow
import app.copymanga.client.ui.portrait.PortraitHomeContent
import app.copymanga.client.ui.portrait.PortraitHomeScreenModel
import app.copymanga.client.util.CmTab as Tab
import app.copymanga.client.util.CmTabScrollBus
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmGlassTopBar
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.HazeState
import app.copymanga.core.design.CmImmersiveTab
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSpace
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import app.copymanga.client.util.collectAsState
import app.copymanga.client.util.koinGet
import app.copymanga.core.network.core.CopyMangaPreferences
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.ui.graphics.vector.ImageVector
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import kotlinx.coroutines.launch

data object CopyMangaMediaHubTab : Tab, CmImmersiveTab {
    @Suppress("unused")
    private fun readResolve(): Any = CopyMangaMediaHubTab

    fun resolveNavPresentation(
        hideMediaHub: Boolean,
        hideNovel: Boolean,
        hideCartoon: Boolean,
        hidePortrait: Boolean,
    ): Triple<String, ImageVector, ImageVector> {
        val visible = buildList {
            if (!hideMediaHub && !hideNovel) add(MediaHubChannel.NOVEL)
            if (!hideMediaHub && !hideCartoon) add(MediaHubChannel.CARTOON)
            if (!hideMediaHub && !hidePortrait) add(MediaHubChannel.PORTRAIT)
        }
        return when (visible.singleOrNull()) {
            MediaHubChannel.NOVEL -> Triple(
                "小说",
                Icons.AutoMirrored.Outlined.MenuBook,
                Icons.AutoMirrored.Rounded.MenuBook,
            )
            MediaHubChannel.CARTOON -> Triple(
                "动画",
                Icons.Outlined.PlayCircle,
                Icons.Rounded.PlayCircle,
            )
            MediaHubChannel.PORTRAIT -> Triple(
                "写真",
                Icons.Outlined.PhotoLibrary,
                Icons.Rounded.PhotoLibrary,
            )
            null -> Triple(
                "频道",
                Icons.Outlined.GridView,
                Icons.Rounded.GridView,
            )
        }
    }

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val prefs: CopyMangaPreferences = remember { koinGet() }
            val hideMediaHub by prefs.hideMediaHub().collectAsState()
            val hideNovel by prefs.hideNovel().collectAsState()
            val hideCartoon by prefs.hideCartoon().collectAsState()
            val hidePortrait by prefs.hidePortrait().collectAsState()
            val (title, outlinedIcon, selectedIcon) = resolveNavPresentation(
                hideMediaHub = hideMediaHub,
                hideNovel = hideNovel,
                hideCartoon = hideCartoon,
                hidePortrait = hidePortrait,
            )
            return TabOptions(
                index = 1u,
                title = title,
                icon = rememberVectorPainter(if (isSelected) selectedIcon else outlinedIcon),
            )
        }

    @Volatile
    private var activeSegmentIndex: Int = 0
    private var savedNovelIndex = 0
    private var savedNovelOffset = 0
    private var savedCartoonIndex = 0
    private var savedCartoonOffset = 0
    private var savedPortraitIndex = 0
    private var savedPortraitOffset = 0

    private enum class MediaHubChannel(
        val title: String,
        val searchCategory: CopyMangaSearchCategory,
    ) {
        NOVEL("轻小说", CopyMangaSearchCategory.NOVEL),
        CARTOON("动画番剧", CopyMangaSearchCategory.CARTOON),
        PORTRAIT("写真画集", CopyMangaSearchCategory.PORTRAIT),
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val hideMediaHub by prefs.hideMediaHub().collectAsState()
        val hideNovel by prefs.hideNovel().collectAsState()
        val hideCartoon by prefs.hideCartoon().collectAsState()
        val hidePortrait by prefs.hidePortrait().collectAsState()

        val visibleChannels = remember(hideMediaHub, hideNovel, hideCartoon, hidePortrait) {
            buildList {
                if (!hideMediaHub && !hideNovel) add(MediaHubChannel.NOVEL)
                if (!hideMediaHub && !hideCartoon) add(MediaHubChannel.CARTOON)
                if (!hideMediaHub && !hidePortrait) add(MediaHubChannel.PORTRAIT)
            }.ifEmpty { listOf(MediaHubChannel.NOVEL) }
        }
        val segments = remember(visibleChannels) { visibleChannels.map { it.title } }
        val tabHazeState = remember { HazeState() }
        var topBarHeight by remember { mutableStateOf(78.dp) }
        val bottomBarPadding = LocalCmBottomBarPadding.current

        val novelModel = navigator.rememberNavigatorScreenModel { NovelHomeScreenModel() }
        val cartoonModel = navigator.rememberNavigatorScreenModel { CartoonHomeScreenModel() }
        val portraitModel = navigator.rememberNavigatorScreenModel { PortraitHomeScreenModel() }

        val novelGridState = rememberLazyGridState(savedNovelIndex, savedNovelOffset)
        val cartoonGridState = rememberLazyGridState(savedCartoonIndex, savedCartoonOffset)
        val portraitStaggeredState = rememberLazyStaggeredGridState(savedPortraitIndex, savedPortraitOffset)

        DisposableEffect(novelGridState, cartoonGridState, portraitStaggeredState) {
            onDispose {
                savedNovelIndex = novelGridState.firstVisibleItemIndex
                savedNovelOffset = novelGridState.firstVisibleItemScrollOffset
                savedCartoonIndex = cartoonGridState.firstVisibleItemIndex
                savedCartoonOffset = cartoonGridState.firstVisibleItemScrollOffset
                savedPortraitIndex = portraitStaggeredState.firstVisibleItemIndex
                savedPortraitOffset = portraitStaggeredState.firstVisibleItemScrollOffset
            }
        }

        key(visibleChannels) {
            val pagerState = rememberPagerState(
                initialPage = activeSegmentIndex.coerceIn(0, visibleChannels.lastIndex),
                pageCount = { visibleChannels.size },
            )

            LaunchedEffect(pagerState.currentPage, visibleChannels) {
                activeSegmentIndex = pagerState.currentPage
                when (visibleChannels.getOrNull(pagerState.currentPage)) {
                    MediaHubChannel.NOVEL -> novelModel.ensureLoaded()
                    MediaHubChannel.CARTOON -> cartoonModel.ensureLoaded()
                    MediaHubChannel.PORTRAIT -> portraitModel.ensureLoaded()
                    null -> Unit
                }
            }

            LaunchedEffect(key, pagerState, reducedMotion, visibleChannels) {
                CmTabScrollBus.events.collect { eventKey ->
                    if (eventKey == key) {
                        when (visibleChannels.getOrNull(pagerState.currentPage)) {
                            MediaHubChannel.NOVEL -> if (reducedMotion) novelGridState.scrollToItem(0) else novelGridState.animateScrollToItem(0)
                            MediaHubChannel.CARTOON -> if (reducedMotion) cartoonGridState.scrollToItem(0) else cartoonGridState.animateScrollToItem(0)
                            MediaHubChannel.PORTRAIT -> if (reducedMotion) portraitStaggeredState.scrollToItem(0) else portraitStaggeredState.animateScrollToItem(0)
                            null -> Unit
                        }
                    }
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
                    when (visibleChannels.getOrNull(page)) {
                        MediaHubChannel.NOVEL -> NovelHomeContent(
                            screenModel = novelModel,
                            topPadding = topBarHeight,
                            bottomPadding = bottomBarPadding,
                            externalGridState = novelGridState,
                        )
                        MediaHubChannel.CARTOON -> CartoonHomeContent(
                            screenModel = cartoonModel,
                            topPadding = topBarHeight,
                            bottomPadding = bottomBarPadding,
                            externalGridState = cartoonGridState,
                        )
                        MediaHubChannel.PORTRAIT -> PortraitHomeContent(
                            screenModel = portraitModel,
                            topPadding = topBarHeight,
                            bottomPadding = bottomBarPadding,
                            externalStaggeredState = portraitStaggeredState,
                        )
                        null -> Unit
                    }
                }

                CmGlassTopBar(
                    hazeState = tabHazeState,
                    onHeightChanged = { if (it > 0.dp) topBarHeight = it },
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    val isTablet = windowLayout.isTablet
                    var lastTabTapIdx by remember { mutableStateOf(-1) }
                    var lastTabTapAtMs by remember { mutableStateOf(0L) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = windowLayout.horizontalPadding,
                                vertical = 6.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CmSegmentedTabs(
                            tabs = segments,
                            pagerState = pagerState,
                            onTabClick = { idx ->
                                if (idx != pagerState.currentPage) {
                                    lastTabTapIdx = -1
                                    lastTabTapAtMs = 0L
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                } else {
                                    val now = android.os.SystemClock.uptimeMillis()
                                    if (lastTabTapIdx == idx && now - lastTabTapAtMs <= 400L) {
                                        lastTabTapIdx = -1
                                        lastTabTapAtMs = 0L
                                        scope.launch {
                                            when (visibleChannels.getOrNull(idx)) {
                                                MediaHubChannel.NOVEL -> novelGridState.animateScrollToItem(0)
                                                MediaHubChannel.CARTOON -> cartoonGridState.animateScrollToItem(0)
                                                MediaHubChannel.PORTRAIT -> portraitStaggeredState.animateScrollToItem(0)
                                                null -> Unit
                                            }
                                        }
                                    } else {
                                        lastTabTapIdx = idx
                                        lastTabTapAtMs = now
                                    }
                                }
                            },
                            modifier = if (isTablet) Modifier.widthIn(max = 420.dp) else Modifier.weight(1f),
                        )
                        if (isTablet) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            CmGlassIconButton(
                                onClick = {
                                    val cat = visibleChannels.getOrNull(pagerState.currentPage)?.searchCategory
                                        ?: CopyMangaSearchCategory.NOVEL
                                    navigator.pushOnce(CopyMangaSearchScreen(initialCategory = cat))
                                },
                                hazeState = null,
                                size = 38.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "搜索当前分类",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    when (visibleChannels.getOrNull(pagerState.currentPage)) {
                        MediaHubChannel.NOVEL -> NovelFilterRow(
                            screenModel = novelModel,
                            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                        )
                        MediaHubChannel.CARTOON -> CartoonFilterRow(
                            screenModel = cartoonModel,
                            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                        )
                        MediaHubChannel.PORTRAIT -> PortraitFilterRow(
                            screenModel = portraitModel,
                            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                        )
                        null -> Unit
                    }
                }
            }
        }
    }
}

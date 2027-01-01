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
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import kotlinx.coroutines.launch

data object CopyMangaMediaHubTab : Tab, CmImmersiveTab {
    @Suppress("unused")
    private fun readResolve(): Any = CopyMangaMediaHubTab

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            return TabOptions(
                index = 1u,
                title = "影音",
                icon = rememberVectorPainter(
                    if (isSelected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary,
                ),
            )
        }

    @Volatile
    private var activeSegmentIndex: Int = 0

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
        val segments = remember { listOf("轻小说", "动画番剧", "写真画集") }
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { segments.size })
        val tabHazeState = remember { HazeState() }
        var topBarHeight by remember { mutableStateOf(78.dp) }
        val bottomBarPadding = LocalCmBottomBarPadding.current

        val novelModel = rememberScreenModel { NovelHomeScreenModel() }
        val cartoonModel = rememberScreenModel { CartoonHomeScreenModel() }
        val portraitModel = rememberScreenModel { PortraitHomeScreenModel() }

        val novelGridState = rememberLazyGridState()
        val cartoonGridState = rememberLazyGridState()
        val portraitStaggeredState = rememberLazyStaggeredGridState()

        LaunchedEffect(pagerState.currentPage) {
            activeSegmentIndex = pagerState.currentPage
            when (pagerState.currentPage) {
                0 -> novelModel.ensureLoaded()
                1 -> cartoonModel.ensureLoaded()
                else -> portraitModel.ensureLoaded()
            }
        }

        LaunchedEffect(key, pagerState, reducedMotion) {
            CmTabScrollBus.events.collect { eventKey ->
                if (eventKey == key) {
                    when (pagerState.currentPage) {
                        0 -> if (reducedMotion) novelGridState.scrollToItem(0) else novelGridState.animateScrollToItem(0)
                        1 -> if (reducedMotion) cartoonGridState.scrollToItem(0) else cartoonGridState.animateScrollToItem(0)
                        else -> if (reducedMotion) portraitStaggeredState.scrollToItem(0) else portraitStaggeredState.animateScrollToItem(0)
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
                when (page) {
                    0 -> NovelHomeContent(
                        screenModel = novelModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        externalGridState = novelGridState,
                    )
                    1 -> CartoonHomeContent(
                        screenModel = cartoonModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        externalGridState = cartoonGridState,
                    )
                    else -> PortraitHomeContent(
                        screenModel = portraitModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                        externalStaggeredState = portraitStaggeredState,
                    )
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
                                        when (idx) {
                                            0 -> novelGridState.animateScrollToItem(0)
                                            1 -> cartoonGridState.animateScrollToItem(0)
                                            else -> portraitStaggeredState.animateScrollToItem(0)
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
                                val cat = when (pagerState.currentPage) {
                                    0 -> CopyMangaSearchCategory.NOVEL
                                    1 -> CopyMangaSearchCategory.CARTOON
                                    else -> CopyMangaSearchCategory.PORTRAIT
                                }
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
                when (pagerState.currentPage) {
                    0 -> NovelFilterRow(
                        screenModel = novelModel,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                    )
                    1 -> CartoonFilterRow(
                        screenModel = cartoonModel,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                    )
                    else -> PortraitFilterRow(
                        screenModel = portraitModel,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }
}

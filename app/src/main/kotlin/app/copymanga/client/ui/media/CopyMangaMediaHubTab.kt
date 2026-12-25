package app.copymanga.client.ui.media

import androidx.compose.foundation.background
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
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import app.copymanga.client.util.CmTab as Tab
import app.copymanga.client.util.isTabletUi
import app.copymanga.client.ui.cartoon.CartoonHomeContent
import app.copymanga.client.ui.cartoon.CartoonHomeScreenModel
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmGlassTopBar
import app.copymanga.client.ui.components.CmImmersiveTab
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.LocalCmBottomBarPadding
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.discover.CopyMangaSearchCategory
import app.copymanga.client.ui.discover.CopyMangaSearchScreen
import app.copymanga.client.ui.novel.NovelHomeContent
import app.copymanga.client.ui.novel.NovelHomeScreenModel
import app.copymanga.client.ui.portrait.PortraitHomeContent
import app.copymanga.client.ui.portrait.PortraitHomeScreenModel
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

    override suspend fun onReselect(navigator: Navigator) {
        val cat = when (activeSegmentIndex) {
            1 -> CopyMangaSearchCategory.CARTOON
            2 -> CopyMangaSearchCategory.PORTRAIT
            else -> CopyMangaSearchCategory.NOVEL
        }
        navigator.push(CopyMangaSearchScreen(initialCategory = cat))
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val segments = remember { listOf("轻小说", "动画番剧", "写真画集") }
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { segments.size })
        val tabHazeState = remember { HazeState() }
        var topBarHeight by remember { mutableStateOf(88.dp) }
        val bottomBarPadding = LocalCmBottomBarPadding.current

        val novelModel = rememberScreenModel { NovelHomeScreenModel() }
        val cartoonModel = rememberScreenModel { CartoonHomeScreenModel() }
        val portraitModel = rememberScreenModel { PortraitHomeScreenModel() }

        LaunchedEffect(pagerState.currentPage) {
            activeSegmentIndex = pagerState.currentPage
            when (pagerState.currentPage) {
                0 -> novelModel.ensureLoaded()
                1 -> cartoonModel.ensureLoaded()
                else -> portraitModel.ensureLoaded()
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
                    )
                    1 -> CartoonHomeContent(
                        screenModel = cartoonModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                    )
                    else -> PortraitHomeContent(
                        screenModel = portraitModel,
                        topPadding = topBarHeight,
                        bottomPadding = bottomBarPadding,
                    )
                }
            }

            CmGlassTopBar(
                hazeState = tabHazeState,
                onHeightChanged = { if (it > 0.dp) topBarHeight = it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                val isTablet = isTabletUi()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTablet) CmSpace.lg else CmSpace.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CmSegmentedTabs(
                        tabs = segments,
                        pagerState = pagerState,
                        onTabClick = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
                        modifier = if (isTablet) Modifier.widthIn(max = 420.dp) else Modifier.weight(1f),
                    )
                    if (isTablet) {
                        Spacer(Modifier.weight(1f))
                    }
                    CmGlassIconButton(
                        onClick = {
                            val cat = when (pagerState.currentPage) {
                                0 -> CopyMangaSearchCategory.NOVEL
                                1 -> CopyMangaSearchCategory.CARTOON
                                else -> CopyMangaSearchCategory.PORTRAIT
                            }
                            navigator.push(CopyMangaSearchScreen(initialCategory = cat))
                        },
                        hazeState = tabHazeState,
                        size = 40.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "搜索",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

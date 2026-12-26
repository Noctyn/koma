package app.copymanga.client.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.bookshelf.BookshelfTab
import app.copymanga.client.ui.components.CmAdaptiveNavigationRail
import app.copymanga.client.ui.components.CmFloatingNavBar
import app.copymanga.client.ui.components.CmNavItem
import app.copymanga.client.ui.components.LocalCmBottomBarPadding
import app.copymanga.client.ui.design.CmNavigationType
import app.copymanga.client.ui.design.LocalCmHazeState
import app.copymanga.client.ui.design.LocalCmWindowLayout
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.discover.CopyMangaDiscoverTab
import app.copymanga.client.ui.discover.CopyMangaSearchScreen
import app.copymanga.client.ui.media.CopyMangaMediaHubTab
import app.copymanga.client.ui.profile.CopyMangaProfileTab
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.CmTab
import app.copymanga.client.util.collectAsState
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.CurrentTab
import cafe.adriel.voyager.navigator.tab.TabNavigator
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

object HomeScreen : CmScreen() {

    @Composable
    override fun Content() {
        val rootNavigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val prefs = koinInject<CopyMangaPreferences>()
        val hideMediaHub by prefs.hideMediaHub().collectAsState()
        val windowLayout = LocalCmWindowLayout.current
        val navType = windowLayout.navigationType
        val useRail = navType != CmNavigationType.BOTTOM_BAR

        // Remember user rail preference; default expanded on Large (>=1200dp) tablets
        var userExpandedRail by rememberSaveable { mutableStateOf<Boolean?>(null) }
        val railExpanded = userExpandedRail ?: windowLayout.defaultExpandedRail

        val tabs: List<CmTab> = remember(hideMediaHub) {
            buildList {
                add(CopyMangaDiscoverTab)
                if (!hideMediaHub) {
                    add(CopyMangaMediaHubTab)
                }
                add(BookshelfTab)
                add(CopyMangaProfileTab)
            }
        }

        val hazeState = remember { HazeState() }
        var navBarVisible by remember { mutableStateOf(true) }
        val density = LocalDensity.current
        val hideThresholdPx = with(density) { 10.dp.toPx() }
        val showThresholdPx = with(density) { 6.dp.toPx() }

        val nestedScrollConnection = remember(hideThresholdPx, showThresholdPx) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    val dy = consumed.y
                    if (dy < -hideThresholdPx) {
                        navBarVisible = false
                    } else if (dy > showThresholdPx) {
                        navBarVisible = true
                    }
                    return Offset.Zero
                }
            }
        }

        TabNavigator(CopyMangaDiscoverTab) { tabNavigator ->
            LaunchedEffect(tabs) {
                if (tabs.none { it.key == tabNavigator.current.key }) {
                    tabNavigator.current = CopyMangaDiscoverTab
                }
            }

            val currentIndex = tabs.indexOfFirst { it.key == tabNavigator.current.key }.coerceAtLeast(0)

            val navItems = tabs.map { tab ->
                val opts = tab.options
                CmNavItem(
                    key = tab.key,
                    title = opts.title,
                    icon = {
                        opts.icon?.let { painter ->
                            Icon(
                                painter = painter,
                                contentDescription = opts.title,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                )
            }

            fun selectTab(index: Int) {
                val target = tabs.getOrNull(index) ?: return
                if (tabNavigator.current.key == target.key) {
                    scope.launch { target.onReselect(rootNavigator) }
                } else {
                    tabNavigator.current = target
                    navBarVisible = true
                }
            }

            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            // Single-slot movable content preserves active tab scroll & UI state across
            // split-screen / foldable / rotation transitions across the 600dp breakpoint.
            val tabContentSlot = remember(rootNavigator, hazeState) {
                movableContentOf {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    ) {
                        CompositionLocalProvider(LocalNavigator provides rootNavigator) {
                            CurrentTab()
                        }
                    }
                }
            }

            CompositionLocalProvider(
                LocalCmHazeState provides hazeState,
                LocalCmBottomBarPadding provides if (useRail) navBarBottom + 24.dp else navBarBottom + 94.dp,
            ) {
                if (useRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        CmAdaptiveNavigationRail(
                            items = navItems,
                            selectedIndex = currentIndex,
                            onSelect = ::selectTab,
                            expanded = railExpanded,
                            canExpand = navType == CmNavigationType.EXPANDABLE_NAV_RAIL,
                            onToggleExpand = { userExpandedRail = !railExpanded },
                            onSearchClick = { rootNavigator.push(CopyMangaSearchScreen()) },
                        )
                        VerticalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.cm.cardBorder,
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            tabContentSlot()
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .nestedScroll(nestedScrollConnection),
                    ) {
                        tabContentSlot()

                        CmFloatingNavBar(
                            items = navItems,
                            selectedIndex = currentIndex,
                            onSelect = ::selectTab,
                            visible = navBarVisible,
                            showLabels = true,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

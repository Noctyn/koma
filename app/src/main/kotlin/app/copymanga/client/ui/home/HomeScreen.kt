package app.copymanga.client.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import app.copymanga.client.ui.components.CmFloatingNavBar
import app.copymanga.client.ui.components.CmNavItem
import app.copymanga.client.ui.components.LocalCmBottomBarPadding
import app.copymanga.client.ui.design.LocalCmHazeState
import app.copymanga.client.ui.discover.CopyMangaDiscoverTab
import app.copymanga.client.ui.media.CopyMangaMediaHubTab
import app.copymanga.client.ui.profile.CopyMangaProfileTab
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.CmTab
import app.copymanga.client.util.collectAsState
import app.copymanga.client.util.isTabletUi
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
        val isTablet = isTabletUi()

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

            CompositionLocalProvider(
                LocalCmHazeState provides hazeState,
                LocalCmBottomBarPadding provides if (isTablet) navBarBottom + 24.dp else navBarBottom + 94.dp,
            ) {
                if (isTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Spacer(Modifier.height(16.dp))
                            tabs.forEachIndexed { index, tab ->
                                val opts = tab.options
                                NavigationRailItem(
                                    selected = index == currentIndex,
                                    onClick = { selectTab(index) },
                                    icon = {
                                        opts.icon?.let { painter ->
                                            Icon(painter = painter, contentDescription = opts.title)
                                        }
                                    },
                                    label = { Text(opts.title) },
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .hazeSource(state = hazeState),
                        ) {
                            // Provide rootNavigator inside tabs so nested navigator.push(...) works across the app
                            CompositionLocalProvider(LocalNavigator provides rootNavigator) {
                                CurrentTab()
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .nestedScroll(nestedScrollConnection),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState),
                        ) {
                            CompositionLocalProvider(LocalNavigator provides rootNavigator) {
                                CurrentTab()
                            }
                        }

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

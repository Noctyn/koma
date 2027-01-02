package app.copymanga.client.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.bookshelf.BookshelfTab
import app.copymanga.client.ui.discover.CopyMangaDiscoverTab
import app.copymanga.client.ui.discover.CopyMangaSearchScreen
import app.copymanga.client.ui.media.CopyMangaMediaHubTab
import app.copymanga.client.ui.profile.CopyMangaProfileTab
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.CmTab
import app.copymanga.client.util.collectAsState
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmAdaptiveNavigationRail
import app.copymanga.core.design.CmFloatingNavBar
import app.copymanga.core.design.CmNavItem
import app.copymanga.core.design.CmNavigationType
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmHazeState
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cm
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.TabNavigator
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

object HomeScreen : CmScreen() {
    private val sessionRailExpanded = mutableStateOf<Boolean?>(null)
    @Volatile
    private var lastSelectedTabKey: String = CopyMangaDiscoverTab.key

    @Composable
    override fun Content() {
        val rootNavigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val prefs = koinInject<CopyMangaPreferences>()
        val hideMediaHub by prefs.hideMediaHub().collectAsState()
        val hideNovel by prefs.hideNovel().collectAsState()
        val hideCartoon by prefs.hideCartoon().collectAsState()
        val hidePortrait by prefs.hidePortrait().collectAsState()
        val allMediaHidden = hideMediaHub || (hideNovel && hideCartoon && hidePortrait)
        val autoHideBottomBar by prefs.autoHideBottomBar().collectAsState()
        val windowLayout = LocalCmWindowLayout.current
        val navType = windowLayout.navigationType
        val useRail = navType != CmNavigationType.BOTTOM_BAR

        var userExpandedRail by sessionRailExpanded
        val railExpanded = userExpandedRail ?: windowLayout.defaultExpandedRail

        val tabs: List<CmTab> = remember(allMediaHidden) {
            buildList {
                add(CopyMangaDiscoverTab)
                if (!allMediaHidden) {
                    add(CopyMangaMediaHubTab)
                }
                add(BookshelfTab)
                add(CopyMangaProfileTab)
            }
        }

        val hazeState = remember { HazeState() }
        var navBarVisible by remember { mutableStateOf(true) }
        val density = LocalDensity.current
        val hideThresholdPx = with(density) { 48.dp.toPx() }
        val showThresholdPx = with(density) { 24.dp.toPx() }
        val accumulator = remember { floatArrayOf(0f) }
        val currentVisibleState = rememberUpdatedState(navBarVisible)

        val nestedScrollConnection = remember(autoHideBottomBar, hideThresholdPx, showThresholdPx) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    val next = reduceBottomBarVisibility(
                        current = BottomBarVisibilityState(
                            visible = currentVisibleState.value,
                            accumulatedY = accumulator[0],
                        ),
                        autoHideEnabled = autoHideBottomBar,
                        dy = consumed.y,
                        hideThresholdPx = hideThresholdPx,
                        showThresholdPx = showThresholdPx,
                        isAtTop = available.y > 0f,
                    )
                    accumulator[0] = next.accumulatedY
                    if (next.visible != currentVisibleState.value) {
                        navBarVisible = next.visible
                    }
                    return Offset.Zero
                }
            }
        }

        val feedback = LocalCmFeedback.current

        val initialTab = remember(tabs) {
            tabs.firstOrNull { it.key == lastSelectedTabKey } ?: CopyMangaDiscoverTab
        }

        TabNavigator(
            tab = initialTab,
            disposeNestedNavigators = false,
        ) { tabNavigator ->
            LaunchedEffect(tabNavigator.current.key) {
                lastSelectedTabKey = tabNavigator.current.key
            }
            LaunchedEffect(tabs) {
                if (tabs.none { it.key == tabNavigator.current.key }) {
                    tabNavigator.current = CopyMangaDiscoverTab
                }
            }

            val currentIndex = tabs.indexOfFirst { it.key == tabNavigator.current.key }.coerceAtLeast(0)

            LaunchedEffect(currentIndex, autoHideBottomBar, useRail) {
                navBarVisible = true
                accumulator[0] = 0f
            }

            LaunchedEffect(useRail, navBarVisible, autoHideBottomBar) {
                feedback.bottomInset = if (!useRail && navBarVisible) 92.dp else 12.dp
            }
            DisposableEffect(feedback) {
                onDispose {
                    feedback.bottomInset = 0.dp
                }
            }

            val mediaPresentation = CopyMangaMediaHubTab.resolveNavPresentation(
                hideMediaHub = hideMediaHub,
                hideNovel = hideNovel,
                hideCartoon = hideCartoon,
                hidePortrait = hidePortrait,
            )
            val navItems = tabs.map { tab ->
                val opts = tab.options
                val iconPair: Pair<ImageVector, ImageVector>? = when (tab.key) {
                    CopyMangaDiscoverTab.key -> Icons.Outlined.AutoAwesome to Icons.Rounded.AutoAwesome
                    CopyMangaMediaHubTab.key -> mediaPresentation.second to mediaPresentation.third
                    BookshelfTab.key -> Icons.Outlined.AutoStories to Icons.Rounded.AutoStories
                    CopyMangaProfileTab.key -> Icons.Outlined.AccountCircle to Icons.Rounded.AccountCircle
                    else -> null
                }
                CmNavItem(
                    key = tab.key,
                    title = opts.title,
                    icon = {
                        if (iconPair != null) {
                            Icon(
                                imageVector = iconPair.first,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            opts.icon?.let { painter ->
                                Icon(painter = painter, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        }
                    },
                    selectedIcon = {
                        if (iconPair != null) {
                            Icon(
                                imageVector = iconPair.second,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            opts.icon?.let { painter ->
                                Icon(painter = painter, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        }
                    },
                )
            }

            fun selectTab(index: Int) {
                val target = tabs.getOrNull(index) ?: return
                if (tabNavigator.current.key == target.key) {
                    navBarVisible = true
                    scope.launch { target.onReselect(rootNavigator) }
                } else {
                    tabNavigator.current = target
                    navBarVisible = true
                    accumulator[0] = 0f
                }
            }

            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val reservedBottomPadding = if (useRail) {
                navBarBottom + 24.dp
            } else {
                navBarBottom + 94.dp
            }

            // Single-slot movable content preserves active tab scroll & UI state across
            // split-screen / foldable / rotation transitions across the 600dp breakpoint.
            // Tab switching uses explicit targetTab.Content() inside saveableState (never bare CurrentTab()).
            val tabContentSlot = remember(rootNavigator, tabNavigator, hazeState) {
                movableContentOf {
                    val reducedMotion = LocalCmReducedMotion.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    ) {
                        AnimatedContent(
                            targetState = tabNavigator.current,
                            contentKey = { tab -> tab.key },
                            transitionSpec = {
                                ContentTransform(
                                    targetContentEnter = fadeIn(tween(if (reducedMotion) 90 else 180)),
                                    initialContentExit = fadeOut(tween(if (reducedMotion) 90 else 140)),
                                    targetContentZIndex = 0f,
                                    sizeTransform = SizeTransform(clip = false),
                                )
                            },
                            label = "cmMainTabCrossfade",
                            modifier = Modifier.fillMaxSize(),
                        ) { targetTab ->
                            tabNavigator.saveableState("animatedTab", targetTab) {
                                CompositionLocalProvider(LocalNavigator provides rootNavigator) {
                                    targetTab.Content()
                                }
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(
                LocalCmHazeState provides hazeState,
                LocalCmBottomBarPadding provides reservedBottomPadding,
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
                            onSearchClick = { rootNavigator.pushOnce(CopyMangaSearchScreen()) },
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

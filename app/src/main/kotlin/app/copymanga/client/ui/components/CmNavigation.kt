package app.copymanga.client.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.copymanga.client.ui.design.CmMotion
import app.copymanga.client.ui.design.LocalCmHazeState
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmGlass
import app.copymanga.client.ui.design.cmIsDark
import app.copymanga.client.ui.design.cmPressable
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/** Marker interface for home tabs whose content extends underneath the floating navigation pill. */
interface CmImmersiveTab

/** Bottom padding (in Dp) reserved for the floating navigation pill inside immersive tabs. */
val LocalCmBottomBarPadding = compositionLocalOf { 0.dp }

data class CmNavItem(
    val key: String,
    val title: String,
    val icon: @Composable () -> Unit,
)

@Composable
fun CmFloatingNavBar(
    items: List<CmNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    visible: Boolean,
    showLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.cmIsDark
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    AnimatedVisibility(
        visible = visible && items.isNotEmpty(),
        enter = slideInVertically(initialOffsetY = { it }) +
            fadeIn() +
            scaleIn(initialScale = 0.92f),
        exit = slideOutVertically(targetOffsetY = { it }) +
            fadeOut() +
            scaleOut(targetScale = 0.92f),
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (isDark) 14.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f),
                )
                .cmGlass(
                    shape = CircleShape,
                    blurRadius = 26.dp,
                    tintAlpha = if (isDark) 0.64f else 0.72f,
                    fallbackAlpha = 0.95f,
                )
                .padding(5.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slotWidth = maxWidth / items.size
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * safeIndex,
                    animationSpec = CmMotion.indicator,
                    label = "cmNavIndicator",
                )
                val indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = if (isDark) 0.88f else 0.95f,
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(indicatorColor)
                        .border(
                            width = 0.5.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                            shape = CircleShape,
                        ),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { index, item ->
                        val selected = index == safeIndex
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "cmNavTint",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.06f else 1f,
                            animationSpec = CmMotion.bouncy,
                            label = "cmNavScale",
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelect(index) },
                                ),
                        ) {
                            CompositionLocalProvider(LocalContentColor provides contentColor) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                ) {
                                    item.icon()
                                }
                                if (showLabels || selected) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CmSegmentedTabs(
    tabs: List<String>,
    pagerState: PagerState,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    if (tabs.isEmpty()) return
    if (scrollable) {
        CmScrollableSegmentedTabs(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            onSelect = onTabClick,
            modifier = modifier,
        )
        return
    }
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = if (isDark) 0.72f else 0.78f,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.5.dp, cm.cardBorder, CircleShape)
            .padding(3.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val slotWidthPx = with(density) { (maxWidth / tabs.size).toPx() }
            val maxIndexFloat = (tabs.size - 1).toFloat()

            Box(
                modifier = Modifier
                    .offset {
                        val fractionalPage = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                            .coerceIn(0f, maxIndexFloat)
                        IntOffset((fractionalPage * slotWidthPx).roundToInt(), 0)
                    }
                    .width(maxWidth / tabs.size)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, label ->
                    val selected = pagerState.currentPage == index
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "cmSegTabColor",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTabClick(index) },
                            ),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CmSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    if (tabs.isEmpty()) return
    if (scrollable) {
        CmScrollableSegmentedTabs(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = modifier,
        )
        return
    }
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = if (isDark) 0.72f else 0.78f,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.5.dp, cm.cardBorder, CircleShape)
            .padding(3.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val slotWidth = maxWidth / tabs.size
            val offset by animateDpAsState(
                targetValue = slotWidth * safeIndex,
                animationSpec = CmMotion.indicator,
                label = "cmSegOffset",
            )
            Box(
                modifier = Modifier
                    .offset(x = offset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, label ->
                    val selected = index == safeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "cmSegTabText",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(index) },
                            ),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CmScrollableSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tabs.forEachIndexed { index, label ->
            CmChip(
                label = label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
fun CmGlassTopBar(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalCmHazeState.current,
    onHeightChanged: ((Dp) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val isDark = MaterialTheme.cmIsDark
    val cm = MaterialTheme.cm

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                onHeightChanged?.invoke(with(density) { size.height.toDp() })
            }
            .cmGlass(
                shape = RectangleShape,
                state = hazeState,
                blurRadius = 24.dp,
                tintAlpha = if (isDark) 0.66f else 0.76f,
                fallbackAlpha = 0.96f,
                showBorder = false,
            )
            .statusBarsPadding(),
    ) {
        content()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(cm.cardBorder),
        )
    }
}

@Composable
fun CmGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    size: Dp = 40.dp,
    tintColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.cmIsDark
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .cmGlass(
                shape = CircleShape,
                state = hazeState,
                blurRadius = 18.dp,
                tintAlpha = if (isDark) 0.56f else 0.68f,
                tintColor = tintColor,
            )
            .cmPressable(pressedScale = 0.92f, onClick = onClick),
    ) {
        content()
    }
}

/**
 * Modern Material 3 Expressive expandable Navigation Rail for Medium / Expanded / Large tablets.
 * - Compact mode (80.dp): stacked icon + short label with pill indicator.
 * - Expanded mode (216.dp): horizontal icon + label capsule with brand header & quick-search pill.
 */
@Composable
fun CmAdaptiveNavigationRail(
    items: List<CmNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    expanded: Boolean,
    canExpand: Boolean,
    onToggleExpand: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val effectiveExpanded = expanded && canExpand
    val railWidth by animateDpAsState(
        targetValue = if (effectiveExpanded) 216.dp else 80.dp,
        animationSpec = CmMotion.indicator,
        label = "cmRailWidth",
    )
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    Column(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = if (effectiveExpanded) 12.dp else 8.dp, vertical = 12.dp),
        horizontalAlignment = if (effectiveExpanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Header: Expand/collapse toggle + App brand title when expanded
        if (canExpand) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (effectiveExpanded) 4.dp else 0.dp),
            ) {
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = if (effectiveExpanded) {
                            Icons.AutoMirrored.Rounded.MenuOpen
                        } else {
                            Icons.Rounded.Menu
                        },
                        contentDescription = if (effectiveExpanded) "收起导航栏" else "展开导航栏",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (effectiveExpanded) {
                    Text(
                        text = "格间 Koma",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Quick Search action pill (high-frequency tablet shortcut)
        Surface(
            onClick = onSearchClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.72f else 0.85f),
            modifier = if (effectiveExpanded) {
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            } else {
                Modifier.size(48.dp)
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (effectiveExpanded) 14.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (effectiveExpanded) Arrangement.Start else Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "搜索",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
                if (effectiveExpanded) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "搜索作品",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Destination items
        items.forEachIndexed { index, item ->
            val selected = index == safeIndex
            val containerColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.88f else 0.95f)
                } else {
                    Color.Transparent
                },
                label = "cmRailItemBg",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "cmRailItemFg",
            )
            val borderColor = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            } else {
                Color.Transparent
            }

            if (effectiveExpanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(containerColor)
                        .border(0.6.dp, borderColor, CircleShape)
                        .clickable { onSelect(index) }
                        .padding(horizontal = 16.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        item.icon()
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(index) },
                        )
                        .padding(vertical = 4.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(56.dp)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(containerColor)
                            .border(0.6.dp, borderColor, CircleShape),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides contentColor) {
                            item.icon()
                        }
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun CmLargeTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    containerColor: Color = MaterialTheme.colorScheme.background,
    actions: @Composable RowScope.() -> Unit = {},
) {
    LargeTopAppBar(
        title = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold,
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                    )
                }
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
        ),
    )
}

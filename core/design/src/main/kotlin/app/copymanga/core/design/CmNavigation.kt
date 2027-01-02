package app.copymanga.core.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth

interface CmImmersiveTab

val LocalCmBottomBarPadding = compositionLocalOf { 0.dp }

data class CmNavItem(
    val key: String,
    val title: String,
    val selectedIcon: (@Composable () -> Unit)? = null,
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
    val reducedMotion = LocalCmReducedMotion.current
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    AnimatedVisibility(
        visible = visible && items.isNotEmpty(),
        enter = if (reducedMotion) {
            fadeIn(tween(120))
        } else {
            slideInVertically(tween(240, easing = CmMotion.EmphasizedEasing), initialOffsetY = { it }) +
                fadeIn(tween(180)) +
                scaleIn(tween(240), initialScale = 0.94f)
        },
        exit = if (reducedMotion) {
            fadeOut(tween(120))
        } else {
            slideOutVertically(tween(200), targetOffsetY = { it }) +
                fadeOut(tween(160)) +
                scaleOut(tween(200), targetScale = 0.94f)
        },
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (isDark) 10.dp else 8.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.14f),
                )
                .cmGlass(
                    shape = CircleShape,
                    blurRadius = 26.dp,
                    tintAlpha = if (isDark) 0.88f else 0.74f,
                    fallbackAlpha = 1f,
                    tintColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else null,
                )
                .padding(5.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slotWidth = maxWidth / items.size
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * safeIndex,
                    animationSpec = if (reducedMotion) snap() else CmMotion.indicator,
                    label = "cmNavIndicator",
                )
                val indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = if (isDark) 0.9f else 0.96f,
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
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            shape = CircleShape,
                        ),
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                ) {
                    items.forEachIndexed { index, item ->
                        val selected = index == safeIndex
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(180),
                            label = "cmNavTint",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) 1.06f else 1f,
                            animationSpec = if (reducedMotion) tween(0) else CmMotion.bouncy,
                            label = "cmNavScale",
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(index) },
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = item.title
                                },
                        ) {
                            CompositionLocalProvider(LocalContentColor provides contentColor) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedContent(
                                        targetState = selected,
                                        transitionSpec = {
                                            if (reducedMotion) {
                                                ContentTransform(
                                                    targetContentEnter = fadeIn(tween(110)),
                                                    initialContentExit = fadeOut(tween(110)),
                                                    sizeTransform = SizeTransform(clip = false),
                                                )
                                            } else {
                                                ContentTransform(
                                                    targetContentEnter = fadeIn(tween(210, delayMillis = 35)) +
                                                        scaleIn(initialScale = 0.52f, animationSpec = CmMotion.iconPop) +
                                                        slideInVertically(animationSpec = tween(210)) { it / 3 },
                                                    initialContentExit = fadeOut(tween(130)) +
                                                        scaleOut(targetScale = 0.52f, animationSpec = tween(130)) +
                                                        slideOutVertically(animationSpec = tween(130)) { -it / 3 },
                                                    targetContentZIndex = 1f,
                                                    sizeTransform = SizeTransform(clip = false),
                                                )
                                            }
                                        },
                                        label = "cmNavIconSwitch",
                                    ) { isSelected ->
                                        Box(
                                            modifier = Modifier.size(24.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isSelected) {
                                                (item.selectedIcon ?: item.icon)()
                                            } else {
                                                item.icon()
                                            }
                                        }
                                    }
                                }
                                if (showLabels || selected) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
    CmSegmentedTrack(
        tabs = tabs,
        selectedIndex = pagerState.currentPage,
        indicatorFraction = {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (tabs.size - 1).toFloat())
        },
        usePagerOffset = true,
        onSelect = onTabClick,
        modifier = modifier,
    )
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
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    CmSegmentedTrack(
        tabs = tabs,
        selectedIndex = safeIndex,
        indicatorFraction = { safeIndex.toFloat() },
        usePagerOffset = false,
        onSelect = onSelect,
        modifier = modifier,
    )
}

@Composable
private fun CmSegmentedTrack(
    tabs: List<String>,
    selectedIndex: Int,
    indicatorFraction: () -> Float,
    usePagerOffset: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val reducedMotion = LocalCmReducedMotion.current
    val trackColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val activePillColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val activePillBorder = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    } else {
        cm.cardBorder
    }

    Box(modifier = modifier.fillMaxWidth().height(48.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(40.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(0.5.dp, cm.cardBorder, CircleShape)
                .padding(3.dp),
        ) {
            val innerMaxWidth = maxWidth
            val innerMaxHeight = maxHeight
            val animatedOffsetDp by animateDpAsState(
                targetValue = innerMaxWidth / tabs.size * indicatorFraction(),
                animationSpec = if (reducedMotion) snap() else CmMotion.indicator,
                label = "cmSegTrackOffset",
            )
            Box(
                modifier = Modifier
                    .then(
                        if (usePagerOffset && !reducedMotion) {
                            Modifier.offset {
                                val widthPx = innerMaxWidth.toPx() / tabs.size
                                IntOffset((indicatorFraction() * widthPx).roundToInt(), 0)
                            }
                        } else {
                            Modifier.offset(x = animatedOffsetDp)
                        },
                    )
                    .width(innerMaxWidth / tabs.size)
                    .height(innerMaxHeight)
                    .then(
                        if (!isDark) {
                            Modifier.shadow(
                                elevation = 1.5.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = 0.08f),
                                spotColor = Color.Black.copy(alpha = 0.10f),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(CircleShape)
                    .background(activePillColor)
                    .border(0.5.dp, activePillBorder, CircleShape),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup(),
        ) {
            tabs.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(180),
                    label = "cmSegTabText",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        )
                        .semantics(mergeDescendants = true) {},
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                onHeightChanged?.invoke(with(density) { size.height.toDp() })
            }
            .cmGlass(
                shape = RectangleShape,
                state = hazeState,
                blurRadius = 20.dp,
                tintAlpha = if (isDark) 0.72f else 0.62f,
                fallbackAlpha = 1f,
                tintColor = if (isDark) MaterialTheme.colorScheme.surfaceContainer else null,
                showBorder = false,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            content()
            if (!isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(cm.cardBorder.copy(alpha = if (rememberGlassEnabled()) 0.5f else 1f)),
                )
            }
        }
    }
}

@Composable
fun CmGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    size: Dp = 40.dp,
    tintColor: Color? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.cmIsDark
    val glassEnabled = rememberGlassEnabled()
    val visualSize = size.coerceIn(34.dp, 46.dp)
    val touchSize = maxOf(CmSize.TouchTarget, size)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(touchSize)
            .cmPressable(enabled = enabled, pressedScale = 0.92f, onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        val visualMod = Modifier
            .size(visualSize)
            .clip(CircleShape)
            .then(
                if (hazeState != null && glassEnabled) {
                    Modifier.cmGlass(
                        shape = CircleShape,
                        state = hazeState,
                        blurRadius = 18.dp,
                        tintAlpha = if (isDark) 0.56f else 0.68f,
                        tintColor = tintColor,
                    )
                } else {
                    Modifier
                        .background(
                            color = (tintColor ?: MaterialTheme.colorScheme.surfaceContainerHigh)
                                .copy(alpha = if (isDark) 0.78f else 0.92f),
                        )
                        .border(0.5.dp, MaterialTheme.cm.cardBorder, CircleShape)
                },
            )

        Box(
            modifier = visualMod,
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(
                LocalContentColor provides if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
                content = content,
            )
        }
    }
}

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
            .background(if (isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = if (effectiveExpanded) 12.dp else 8.dp, vertical = 12.dp),
        horizontalAlignment = if (effectiveExpanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (canExpand) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = if (effectiveExpanded) 4.dp else 0.dp),
            ) {
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (effectiveExpanded) Icons.AutoMirrored.Rounded.MenuOpen else Icons.Rounded.Menu,
                        contentDescription = if (effectiveExpanded) "收起导航栏" else "展开导航栏",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (effectiveExpanded) {
                    Text(
                        text = "Koma",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Surface(
            onClick = onSearchClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.85f else 0.92f),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.cm.cardBorder),
            modifier = if (effectiveExpanded) {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            } else {
                Modifier.size(48.dp)
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = if (effectiveExpanded) 14.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (effectiveExpanded) Arrangement.Start else Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = if (effectiveExpanded) null else "搜索",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                if (effectiveExpanded) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "搜索作品",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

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
                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            } else {
                Color.Transparent
            }

            if (effectiveExpanded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(containerColor)
                        .border(0.6.dp, borderColor, CircleShape)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 16.dp),
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        if (selected) (item.selectedIcon ?: item.icon)() else item.icon()
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .semantics(mergeDescendants = true) {
                            contentDescription = item.title
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(56.dp)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(containerColor)
                            .border(0.6.dp, borderColor, CircleShape),
                    ) {
                        CompositionLocalProvider(LocalContentColor provides contentColor) {
                            if (selected) (item.selectedIcon ?: item.icon)() else item.icon()
                        }
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
    containerColor: Color = Color.Unspecified,
    contentMaxWidth: Dp? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val resolvedContainerColor = when {
        containerColor != Color.Unspecified -> containerColor
        MaterialTheme.cmIsDark -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.background
    }
    // 兼容沿用 exitUntilCollapsedScrollBehavior 的调用方：
    // 将 heightOffsetLimit 锁定为 0f，避免 nestedScrollConnection 在未绑定可折叠顶栏时吞掉列表的垂直滑动手势，
    // 同时保留 contentOffset 统计以驱动滚动后的顶栏背景色过渡。
    androidx.compose.runtime.SideEffect {
        scrollBehavior?.state?.let { state ->
            if (state.heightOffsetLimit != 0f) {
                state.heightOffsetLimit = 0f
            }
            if (state.heightOffset != 0f) {
                state.heightOffset = 0f
            }
        }
    }
    val isScrolled = (scrollBehavior?.state?.contentOffset ?: 0f) < -1f
    val animatedContainerColor by animateColorAsState(
        targetValue = if (isScrolled && containerColor == Color.Unspecified) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            resolvedContainerColor
        },
        label = "cmTopBarContainerColor",
    )
    @Composable
    fun CompactTopBarContent(barContainerColor: Color) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = barContainerColor,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
    }

    if (contentMaxWidth != null) {
        Surface(color = animatedContainerColor, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = contentMaxWidth),
            ) {
                CompactTopBarContent(barContainerColor = Color.Transparent)
            }
        }
    } else {
        CompactTopBarContent(barContainerColor = animatedContainerColor)
    }
}

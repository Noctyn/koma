package app.copymanga.core.design

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Modern Material 3 Adaptive width tiers (WindowSizeClass v2):
 * - COMPACT:  < 600dp  (Phones in portrait, narrow split-screen)
 * - MEDIUM:   600–839dp (Small tablets in portrait, foldable inner portrait, 50/50 split-screen)
 * - EXPANDED: 840–1199dp (Tablets in landscape, large foldables unfolded)
 * - LARGE:    >= 1200dp (11"+ landscape tablets, DeX, ChromeOS, desktop windows)
 */
enum class CmWidthTier {
    COMPACT,
    MEDIUM,
    EXPANDED,
    LARGE,
}

enum class CmHeightTier {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

enum class CmNavigationType {
    BOTTOM_BAR,
    NAV_RAIL,
    EXPANDABLE_NAV_RAIL,
}

@Immutable
data class CmWindowLayout(
    val widthDp: Dp,
    val heightDp: Dp,
    val widthTier: CmWidthTier,
    val heightTier: CmHeightTier,
    val isBookPosture: Boolean = false,
    val isTabletopPosture: Boolean = false,
    val verticalHingeLeftDp: Dp? = null,
    val verticalHingeWidthDp: Dp = 0.dp,
) {
    /** True on phones rotated to landscape (wide but < 480dp tall). */
    val isCompactHeight: Boolean
        get() = heightTier == CmHeightTier.COMPACT

    /** True for Medium+ width windows (tablets, foldables, wide split-screen). */
    val isTablet: Boolean
        get() = widthTier != CmWidthTier.COMPACT

    /** True for Expanded/Large width windows (>= 840dp). */
    val isExpanded: Boolean
        get() = widthTier == CmWidthTier.EXPANDED || widthTier == CmWidthTier.LARGE

    /** True for Large desktop/11"+ landscape tablet windows (>= 1200dp). */
    val isLarge: Boolean
        get() = widthTier == CmWidthTier.LARGE

    /** True when the window has enough width AND height for comfortable two-pane detail layouts. */
    val useTwoPaneDetail: Boolean
        get() = (isExpanded && !isCompactHeight) || isBookPosture

    /** True when modals/panels should appear as right-anchored Side Sheets instead of Bottom Sheets. */
    val useSideSheet: Boolean
        get() = isTablet && !isCompactHeight

    /** True when the navigation rail should default to expanded (icon + horizontal label). */
    val defaultExpandedRail: Boolean
        get() = isLarge && !isCompactHeight

    val navigationType: CmNavigationType
        get() = when {
            widthTier == CmWidthTier.COMPACT -> CmNavigationType.BOTTOM_BAR
            isExpanded && !isCompactHeight -> CmNavigationType.EXPANDABLE_NAV_RAIL
            else -> CmNavigationType.NAV_RAIL
        }

    /** Responsive horizontal content margin following Material 3 canonical spacing. */
    val horizontalPadding: Dp
        get() = when (widthTier) {
            CmWidthTier.COMPACT -> 16.dp
            CmWidthTier.MEDIUM -> 22.dp
            CmWidthTier.EXPANDED -> 28.dp
            CmWidthTier.LARGE -> 32.dp
        }

    /** Responsive grid gutter spacing. */
    val gridSpacing: Dp
        get() = when (widthTier) {
            CmWidthTier.COMPACT -> 10.dp
            CmWidthTier.MEDIUM -> 12.dp
            CmWidthTier.EXPANDED -> 14.dp
            CmWidthTier.LARGE -> 16.dp
        }

    /**
     * Width of the left info pane on two-pane detail screens.
     * Aligns to the vertical folding hinge in Book posture, otherwise scales cleanly across Expanded/Large.
     */
    val detailSidePaneWidth: Dp
        get() {
            if (isBookPosture && verticalHingeLeftDp != null && verticalHingeLeftDp >= 280.dp) {
                return verticalHingeLeftDp
            }
            return when (widthTier) {
                CmWidthTier.LARGE -> 430.dp
                CmWidthTier.EXPANDED -> 372.dp
                else -> 320.dp
            }
        }

    /** Width for left category list on two-pane Settings screen. */
    val settingsListPaneWidth: Dp
        get() {
            if (isBookPosture && verticalHingeLeftDp != null && verticalHingeLeftDp >= 260.dp) {
                return verticalHingeLeftDp
            }
            return if (isLarge) 340.dp else 300.dp
        }

    /** Width for side sheets on tablets. */
    val sideSheetWidth: Dp
        get() = if (isExpanded) 410.dp else 360.dp

    /** Adaptive cover card minimum width for LazyVerticalGrid across all 4 tiers. */
    fun adaptiveCardMinWidth(
        compact: Dp = 100.dp,
        medium: Dp = 144.dp,
        expanded: Dp = 158.dp,
        large: Dp = 172.dp,
    ): Dp = when (widthTier) {
        CmWidthTier.LARGE -> large
        CmWidthTier.EXPANDED -> expanded
        CmWidthTier.MEDIUM -> medium
        CmWidthTier.COMPACT -> compact
    }

    companion object {
        val DefaultCompact = fromMetrics(widthDp = 412.dp, heightDp = 915.dp)

        fun fromMetrics(
            widthDp: Dp,
            heightDp: Dp,
            isBookPosture: Boolean = false,
            isTabletopPosture: Boolean = false,
            verticalHingeLeftDp: Dp? = null,
            verticalHingeWidthDp: Dp = 0.dp,
        ): CmWindowLayout {
            val widthTier = when {
                widthDp >= 1200.dp -> CmWidthTier.LARGE
                widthDp >= 840.dp -> CmWidthTier.EXPANDED
                widthDp >= 600.dp -> CmWidthTier.MEDIUM
                else -> CmWidthTier.COMPACT
            }
            val heightTier = when {
                heightDp >= 900.dp -> CmHeightTier.EXPANDED
                heightDp >= 480.dp -> CmHeightTier.MEDIUM
                else -> CmHeightTier.COMPACT
            }
            return CmWindowLayout(
                widthDp = widthDp,
                heightDp = heightDp,
                widthTier = widthTier,
                heightTier = heightTier,
                isBookPosture = isBookPosture,
                isTabletopPosture = isTabletopPosture,
                verticalHingeLeftDp = verticalHingeLeftDp,
                verticalHingeWidthDp = verticalHingeWidthDp,
            )
        }
    }
}

val LocalCmWindowLayout = compositionLocalOf { CmWindowLayout.DefaultCompact }

/** Shared cover-grid density: 3 columns on >=350dp phones, 2 on narrow split-screen, more on tablets. */
@Composable
fun CmCoverGridCells(): GridCells = GridCells.Adaptive(LocalCmWindowLayout.current.adaptiveCardMinWidth())

@Composable
fun ProvideCmWindowLayout(content: @Composable () -> Unit) {
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current

    val widthDp = with(density) { containerSize.width.toDp() }
    val heightDp = with(density) { containerSize.height.toDp() }

    val verticalHinge = adaptiveInfo.windowPosture.hingeList.firstOrNull { hinge ->
        hinge.isVertical && (hinge.isSeparating || hinge.isOccluding)
    }
    val isBookPosture = verticalHinge != null
    val isTabletopPosture = adaptiveInfo.windowPosture.hingeList.any { hinge ->
        !hinge.isVertical && (hinge.isSeparating || hinge.isOccluding)
    }
    val hingeLeftDp = verticalHinge?.let { with(density) { it.bounds.left.toDp() } }
    val hingeWidthDp = verticalHinge?.let { with(density) { it.bounds.width.toDp() } } ?: 0.dp

    val layout = remember(
        widthDp,
        heightDp,
        isBookPosture,
        isTabletopPosture,
        hingeLeftDp,
        hingeWidthDp,
    ) {
        CmWindowLayout.fromMetrics(
            widthDp = widthDp,
            heightDp = heightDp,
            isBookPosture = isBookPosture,
            isTabletopPosture = isTabletopPosture,
            verticalHingeLeftDp = hingeLeftDp,
            verticalHingeWidthDp = hingeWidthDp,
        )
    }

    CompositionLocalProvider(LocalCmWindowLayout provides layout, content = content)
}

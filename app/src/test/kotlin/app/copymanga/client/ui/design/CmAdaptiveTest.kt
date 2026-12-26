package app.copymanga.client.ui.design

import androidx.compose.ui.unit.dp
import app.copymanga.core.data.prefs.DoublePageMode
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CmAdaptiveTest {

    @Test
    fun `portrait phone resolves to compact single-pane with bottom bar`() {
        val layout = CmWindowLayout.fromMetrics(widthDp = 412.dp, heightDp = 915.dp)

        layout.widthTier shouldBe CmWidthTier.COMPACT
        layout.heightTier shouldBe CmHeightTier.EXPANDED
        layout.isTablet.shouldBeFalse()
        layout.isExpanded.shouldBeFalse()
        layout.isCompactHeight.shouldBeFalse()
        layout.navigationType shouldBe CmNavigationType.BOTTOM_BAR
        layout.useTwoPaneDetail.shouldBeFalse()
        layout.useSideSheet.shouldBeFalse()
    }

    @Test
    fun `landscape phone avoids cramped two-pane detail and side sheet`() {
        val layout = CmWindowLayout.fromMetrics(widthDp = 844.dp, heightDp = 390.dp)

        layout.widthTier shouldBe CmWidthTier.EXPANDED
        layout.isCompactHeight.shouldBeTrue()
        layout.navigationType shouldBe CmNavigationType.NAV_RAIL
        layout.useTwoPaneDetail.shouldBeFalse()
        layout.useSideSheet.shouldBeFalse()
        layout.defaultExpandedRail.shouldBeFalse()
    }

    @Test
    fun `medium portrait tablet uses compact rail, single-pane detail, and side sheets`() {
        val layout = CmWindowLayout.fromMetrics(widthDp = 700.dp, heightDp = 980.dp)

        layout.widthTier shouldBe CmWidthTier.MEDIUM
        layout.isTablet.shouldBeTrue()
        layout.isExpanded.shouldBeFalse()
        layout.navigationType shouldBe CmNavigationType.NAV_RAIL
        layout.useTwoPaneDetail.shouldBeFalse()
        layout.useSideSheet.shouldBeTrue()
    }

    @Test
    fun `expanded landscape tablet uses expandable rail and two-pane detail`() {
        val layout = CmWindowLayout.fromMetrics(widthDp = 1024.dp, heightDp = 768.dp)

        layout.widthTier shouldBe CmWidthTier.EXPANDED
        layout.isExpanded.shouldBeTrue()
        layout.isLarge.shouldBeFalse()
        layout.navigationType shouldBe CmNavigationType.EXPANDABLE_NAV_RAIL
        layout.defaultExpandedRail.shouldBeFalse()
        layout.useTwoPaneDetail.shouldBeTrue()
        layout.useSideSheet.shouldBeTrue()
        layout.detailSidePaneWidth shouldBe 372.dp
    }

    @Test
    fun `large tablet or desktop window defaults to expanded rail and wider side pane`() {
        val layout = CmWindowLayout.fromMetrics(widthDp = 1280.dp, heightDp = 800.dp)

        layout.widthTier shouldBe CmWidthTier.LARGE
        layout.isLarge.shouldBeTrue()
        layout.navigationType shouldBe CmNavigationType.EXPANDABLE_NAV_RAIL
        layout.defaultExpandedRail.shouldBeTrue()
        layout.useTwoPaneDetail.shouldBeTrue()
        layout.detailSidePaneWidth shouldBe 430.dp
        layout.settingsListPaneWidth shouldBe 340.dp
    }

    @Test
    fun `foldable book posture enables two-pane detail aligned to hinge`() {
        val layout = CmWindowLayout.fromMetrics(
            widthDp = 760.dp,
            heightDp = 820.dp,
            isBookPosture = true,
            verticalHingeLeftDp = 372.dp,
            verticalHingeWidthDp = 16.dp,
        )

        layout.widthTier shouldBe CmWidthTier.MEDIUM
        layout.useTwoPaneDetail.shouldBeTrue()
        layout.detailSidePaneWidth shouldBe 372.dp
    }

    @Test
    fun `double page mode resolves accurately for tablet landscape vs portrait`() {
        DoublePageMode.OFF.isEffective(isTabletLandscape = true).shouldBeFalse()
        DoublePageMode.ON.isEffective(isTabletLandscape = false).shouldBeTrue()
        DoublePageMode.AUTO_LANDSCAPE.isEffective(isTabletLandscape = true).shouldBeTrue()
        DoublePageMode.AUTO_LANDSCAPE.isEffective(isTabletLandscape = false).shouldBeFalse()
    }
}

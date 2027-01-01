package app.copymanga.client.ui.home

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeBottomBarPolicyTest {
    private val hideThreshold = 48f
    private val showThreshold = 24f

    @Test
    fun alwaysVisibleWhenAutoHideDisabled() {
        val s = reduceBottomBarVisibility(BottomBarVisibilityState(false, 0f), false, -200f, hideThreshold, showThreshold)
        assertTrue(s.visible)
    }

    @Test
    fun hidesAfterAccumulatedUpwardScrollThreshold() {
        var s = BottomBarVisibilityState(true, 0f)
        // Small chunks below threshold accumulate rather than single-event check
        s = reduceBottomBarVisibility(s, true, -15f, hideThreshold, showThreshold)
        assertTrue(s.visible)
        s = reduceBottomBarVisibility(s, true, -15f, hideThreshold, showThreshold)
        assertTrue(s.visible)
        s = reduceBottomBarVisibility(s, true, -20f, hideThreshold, showThreshold)
        assertFalse(s.visible)
    }

    @Test
    fun directionReversalResetsAccumulator() {
        var s = BottomBarVisibilityState(true, 0f)
        s = reduceBottomBarVisibility(s, true, -30f, hideThreshold, showThreshold)
        s = reduceBottomBarVisibility(s, true, 5f, hideThreshold, showThreshold)
        assertEquals(5f, s.accumulatedY, 0.001f)
        assertTrue(s.visible)
        // After reversal, -20 is not enough to hide because prior -30 was reset
        s = reduceBottomBarVisibility(s, true, -20f, hideThreshold, showThreshold)
        assertTrue(s.visible)
    }

    @Test
    fun showsAfterAccumulatedDownwardScrollWhenHidden() {
        var s = BottomBarVisibilityState(false, 0f)
        s = reduceBottomBarVisibility(s, true, 12f, hideThreshold, showThreshold)
        assertFalse(s.visible)
        s = reduceBottomBarVisibility(s, true, 15f, hideThreshold, showThreshold)
        assertTrue(s.visible)
    }

    @Test
    fun atTopAlwaysShowsBar() {
        val s = reduceBottomBarVisibility(BottomBarVisibilityState(false, 0f), true, -5f, hideThreshold, showThreshold, isAtTop = true)
        assertTrue(s.visible)
    }
}

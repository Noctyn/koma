package app.copymanga.client.ui.main

import cafe.adriel.voyager.core.stack.StackEvent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CmScreenTransitionsTest {
    @Test
    fun push_putsNewPageAbove() {
        val d = resolveCmTransitionDecision(StackEvent.Push, reducedMotion = false)
        assertTrue(d.useSlide)
        assertEquals(0.18f, d.enterOffsetFraction)
        assertEquals(1f, d.targetContentZIndex)
    }

    @Test
    fun pop_setsNegativeZIndexAndOppositeDirections() {
        val d = resolveCmTransitionDecision(StackEvent.Pop, reducedMotion = false)
        assertTrue(d.useSlide)
        assertTrue(d.enterOffsetFraction < 0f)
        assertTrue(d.exitOffsetFraction > 0f)
        assertEquals(-1f, d.targetContentZIndex)
    }

    @Test
    fun replaceAndIdleUseCrossfadeOnly() {
        listOf(StackEvent.Replace, StackEvent.Idle).forEach { e ->
            val d = resolveCmTransitionDecision(e, reducedMotion = false)
            assertFalse(d.useSlide)
            assertEquals(0f, d.targetContentZIndex)
        }
    }

    @Test
    fun reducedMotionDisablesSlideForAllEvents() {
        StackEvent.entries.forEach { e ->
            val d = resolveCmTransitionDecision(e, reducedMotion = true)
            assertFalse(d.useSlide)
            assertTrue(d.enterDurationMs <= 120)
        }
    }
}

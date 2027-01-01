package app.copymanga.core.design

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CmDesignPolicyTest {
    @Test
    fun glassFallback_isOpaque_whenGlassDisabled() {
        assertEquals(1f, resolveGlassFallbackAlpha(false, true, 0.94f, false), 0.0001f)
    }

    @Test
    fun glassFallback_isOpaque_whenHazeStateMissing() {
        assertEquals(1f, resolveGlassFallbackAlpha(true, false, 0.95f, false), 0.0001f)
    }

    @Test
    fun glassFallback_preservesBlurAlpha_whenGlassActive() {
        assertEquals(0.72f, resolveGlassFallbackAlpha(true, true, 0.72f, false), 0.0001f)
    }

    @Test
    fun glassFallback_allowsExplicitTranslucentWhenRequested() {
        assertEquals(0.8f, resolveGlassFallbackAlpha(false, true, 0.8f, true), 0.0001f)
    }

    @Test
    fun motionPolicy_normal_whenUserAndSystemAllowMotion() {
        val policy = resolveCmMotionPolicy(userReduceMotion = false, systemDurationScale = 1f)
        assertFalse(policy.reduceMotion)
        assertTrue(policy.pressScaleEnabled)
        assertTrue(policy.autoplayEnabled)
        assertTrue(policy.sharedElementEnabled)
        assertTrue(policy.shimmerEnabled)
    }

    @Test
    fun motionPolicy_reduces_whenUserPrefEnabled() {
        val policy = resolveCmMotionPolicy(userReduceMotion = true, systemDurationScale = 1f)
        assertTrue(policy.reduceMotion)
        assertFalse(policy.pressScaleEnabled)
        assertFalse(policy.autoplayEnabled)
        assertFalse(policy.sharedElementEnabled)
        assertFalse(policy.shimmerEnabled)
    }

    @Test
    fun motionPolicy_reduces_whenSystemAnimatorScaleZero() {
        val policy = resolveCmMotionPolicy(userReduceMotion = false, systemDurationScale = 0f)
        assertTrue(policy.reduceMotion)
        assertFalse(policy.pressScaleEnabled)
        assertFalse(policy.autoplayEnabled)
        assertFalse(policy.sharedElementEnabled)
        assertFalse(policy.shimmerEnabled)
    }
}

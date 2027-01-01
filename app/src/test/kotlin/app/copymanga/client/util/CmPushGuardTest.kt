package app.copymanga.client.util

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CmPushGuardTest {
    @Test
    fun allowsFirstPush() {
        val d = evaluatePushGuard(null, "A", null, 0L, nowMs = 10_000L)
        assertTrue(d.allow)
        assertTrue(d.nextLastKey == "A")
    }

    @Test
    fun ignoresRapidDoublePushWithinWindow() {
        val first = evaluatePushGuard(null, "A", null, 0L, nowMs = 1_000L)
        val second = evaluatePushGuard(
            topKey = "Other",
            newKey = "A",
            lastPushKey = first.nextLastKey,
            lastPushAtMs = first.nextLastTimeMs,
            nowMs = 1_200L,
        )
        assertFalse(second.allow)
    }

    @Test
    fun allowsSameTargetAfterWindowWhenTopDiffers() {
        val d = evaluatePushGuard("B", "A", lastPushKey = "A", lastPushAtMs = 1_000L, nowMs = 1_800L)
        assertTrue(d.allow)
    }

    @Test
    fun neverStacksIdenticalScreenOnTopOfItself() {
        val d = evaluatePushGuard("A", "A", lastPushKey = null, lastPushAtMs = 0L, nowMs = 50_000L)
        assertFalse(d.allow)
    }

    @Test
    fun differentTargetsDoNotBlockEachOther() {
        val d = evaluatePushGuard("B", "C", lastPushKey = "A", lastPushAtMs = 100L, nowMs = 120L)
        assertTrue(d.allow)
    }
}

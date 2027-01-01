package app.copymanga.client.util

import android.os.Handler
import android.os.Looper
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import java.util.concurrent.atomic.AtomicLong

data class CmPushGuardDecision(
    val allow: Boolean,
    val nextLastKey: String?,
    val nextLastTimeMs: Long,
)

/**
 * Pure duplicate-navigation guard:
 * - Never stack an identical screen on top of itself.
 * - Ignore same target pushed within [windowMs] (rapid double taps), on main thread.
 */
fun evaluatePushGuard(
    topKey: String?,
    newKey: String,
    lastPushKey: String?,
    lastPushAtMs: Long,
    nowMs: Long,
    windowMs: Long = 500L,
): CmPushGuardDecision {
    if (topKey != null && topKey == newKey) {
        return CmPushGuardDecision(false, lastPushKey, lastPushAtMs)
    }
    if (lastPushKey == newKey && nowMs - lastPushAtMs in 0 until windowMs) {
        return CmPushGuardDecision(false, lastPushKey, lastPushAtMs)
    }
    return CmPushGuardDecision(true, newKey, nowMs)
}

private val pushGuardLock = Any()
private var lastGuardPushKey: String? = null
private val lastGuardPushAtMs = AtomicLong(0L)
private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

private fun screenDedupeKey(screen: Screen): String {
    val javaClass = screen::class.java
    val simpleName = javaClass.simpleName.orEmpty()
    val str = screen.toString()
    return if (simpleName.isNotEmpty() && str.startsWith("$simpleName(")) {
        "${javaClass.name}|$str"
    } else {
        javaClass.name
    }
}

/**
 * Debounced push for all screens. Safe to call from click callbacks or coroutines.
 * Executes immediately on main thread; posts to main handler when called off main thread.
 */
fun Navigator.pushOnce(screen: Screen, windowMs: Long = 500L): Boolean {
    var pushed = false
    val action: () -> Unit = {
        val now = System.currentTimeMillis()
        val newKey = screenDedupeKey(screen)
        val decision = synchronized(pushGuardLock) {
            val top = try {
                items.lastOrNull()?.let { screenDedupeKey(it) }
            } catch (_: Throwable) {
                null
            }
            val d = evaluatePushGuard(
                topKey = top,
                newKey = newKey,
                lastPushKey = lastGuardPushKey,
                lastPushAtMs = lastGuardPushAtMs.get(),
                nowMs = now,
                windowMs = windowMs,
            )
            lastGuardPushKey = d.nextLastKey
            lastGuardPushAtMs.set(d.nextLastTimeMs)
            d
        }
        if (decision.allow) {
            try {
                push(screen)
                pushed = true
            } catch (_: Throwable) {
                // Navigator state can be mid-disposal during configuration changes; ignore safely.
            }
        }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) {
        action()
    } else {
        mainHandler.post(action)
        pushed = true
    }
    return pushed
}

package app.copymanga.client.ui.home

data class BottomBarVisibilityState(
    val visible: Boolean,
    val accumulatedY: Float,
)

/**
 * Accumulated nested-scroll reducer for bottom navigation bar:
 * - autoHide=false: always visible.
 * - Scrolling content up (dy < 0) accumulates negative offset; >= hideThreshold hides and resets accumulator.
 * - Scrolling content down (dy > 0) accumulates positive offset; >= showThreshold shows and resets.
 * - Reversing direction resets accumulator to current delta so slow alternating scroll never hides unintentionally.
 * - Reaching top overscroll (isAtTop) always reveals bar.
 */
fun reduceBottomBarVisibility(
    current: BottomBarVisibilityState,
    autoHideEnabled: Boolean,
    dy: Float,
    hideThresholdPx: Float,
    showThresholdPx: Float,
    isAtTop: Boolean = false,
): BottomBarVisibilityState {
    if (!autoHideEnabled || isAtTop) {
        return BottomBarVisibilityState(visible = true, accumulatedY = 0f)
    }
    if (dy == 0f) return current
    val accumulated = if ((current.accumulatedY > 0f && dy < 0f) || (current.accumulatedY < 0f && dy > 0f)) {
        dy
    } else {
        current.accumulatedY + dy
    }
    return when {
        accumulated <= -hideThresholdPx -> BottomBarVisibilityState(false, 0f)
        accumulated >= showThresholdPx -> BottomBarVisibilityState(true, 0f)
        else -> BottomBarVisibilityState(current.visible, accumulated)
    }
}

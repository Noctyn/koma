package app.copymanga.client.ui.main

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.stack.StackEvent
import androidx.compose.animation.AnimatedContentTransitionScope
import kotlin.math.roundToInt

data class CmTransitionDecision(
    val useSlide: Boolean,
    val enterOffsetFraction: Float,
    val exitOffsetFraction: Float,
    val targetContentZIndex: Float,
    val enterDurationMs: Int,
    val exitDurationMs: Int,
)

fun resolveCmTransitionDecision(event: StackEvent, reducedMotion: Boolean): CmTransitionDecision {
    if (reducedMotion) {
        return CmTransitionDecision(
            useSlide = false,
            enterOffsetFraction = 0f,
            exitOffsetFraction = 0f,
            targetContentZIndex = 0f,
            enterDurationMs = 120,
            exitDurationMs = 100,
        )
    }
    return when (event) {
        StackEvent.Push -> CmTransitionDecision(
            useSlide = true,
            enterOffsetFraction = 0.18f,
            exitOffsetFraction = -0.10f,
            targetContentZIndex = 1f,
            enterDurationMs = 280,
            exitDurationMs = 260,
        )
        StackEvent.Pop -> CmTransitionDecision(
            useSlide = true,
            enterOffsetFraction = -0.08f,
            exitOffsetFraction = 0.28f,
            targetContentZIndex = -1f,
            enterDurationMs = 260,
            exitDurationMs = 260,
        )
        else -> CmTransitionDecision(
            useSlide = false,
            enterOffsetFraction = 0f,
            exitOffsetFraction = 0f,
            targetContentZIndex = 0f,
            enterDurationMs = 200,
            exitDurationMs = 160,
        )
    }
}

fun AnimatedContentTransitionScope<Screen>.cmScreenContentTransform(
    decision: CmTransitionDecision,
): ContentTransform {
    val sizeTransform = SizeTransform(clip = false)
    if (!decision.useSlide) {
        return ContentTransform(
            targetContentEnter = fadeIn(tween(durationMillis = decision.enterDurationMs)),
            initialContentExit = fadeOut(tween(durationMillis = decision.exitDurationMs)),
            targetContentZIndex = decision.targetContentZIndex,
            sizeTransform = sizeTransform,
        )
    }
    val enter: EnterTransition = slideInHorizontally(
        animationSpec = tween(durationMillis = decision.enterDurationMs, easing = FastOutSlowInEasing),
    ) { fullWidth ->
        (fullWidth * decision.enterOffsetFraction).roundToInt()
    } + fadeIn(tween(durationMillis = (decision.enterDurationMs - 40).coerceAtLeast(80)))

    val exit: ExitTransition = slideOutHorizontally(
        animationSpec = tween(durationMillis = decision.exitDurationMs, easing = FastOutSlowInEasing),
    ) { fullWidth ->
        (fullWidth * decision.exitOffsetFraction).roundToInt()
    } + fadeOut(tween(durationMillis = decision.exitDurationMs, delayMillis = if (decision.targetContentZIndex < 0f) 110 else 40))

    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = decision.targetContentZIndex,
        sizeTransform = sizeTransform,
    )
}

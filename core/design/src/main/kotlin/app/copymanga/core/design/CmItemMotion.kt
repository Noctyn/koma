package app.copymanga.core.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

fun cmItemFadeSpec(reducedMotion: Boolean): FiniteAnimationSpec<Float> =
    tween(durationMillis = if (reducedMotion) 80 else 140)

fun cmItemPlacementSpec(reducedMotion: Boolean): FiniteAnimationSpec<IntOffset>? =
    if (reducedMotion) {
        null
    } else {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

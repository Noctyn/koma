package app.copymanga.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role

fun Modifier.cmPressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.975f,
    onLongClick: (() -> Unit)? = null,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val reducedMotion = LocalCmReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) snap() else CmMotion.press,
        label = "cmPressScale",
    )
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            },
            onClick = onClick,
        )
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
    }
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(clickModifier)
}

fun Modifier.cmShimmer(): Modifier = composed {
    val reducedMotion = LocalCmReducedMotion.current
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f)
    if (reducedMotion) {
        this.drawBehind { drawRect(color = baseColor) }
    } else {
        val transition = rememberInfiniteTransition(label = "cmShimmer")
        val progress = transition.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "cmShimmerOffset",
        )
        val colors = remember(baseColor, highlightColor) { listOf(baseColor, highlightColor, baseColor) }
        this.drawBehind {
            val width = size.width.coerceAtLeast(300f)
            val startX = progress.value * width
            drawRect(
                brush = Brush.linearGradient(
                    colors = colors,
                    start = Offset(startX, 0f),
                    end = Offset(startX + width * 0.65f, size.height.coerceAtLeast(100f) * 0.35f),
                ),
            )
        }
    }
}

@Composable
fun rememberOneShotScale(
    trigger: Any?,
    peakScale: Float = 1.22f,
    enabled: Boolean = true,
): Float {
    val reducedMotion = LocalCmReducedMotion.current
    val animatable = remember { Animatable(1f) }
    val firstRun = remember { mutableStateOf(true) }
    LaunchedEffect(trigger, enabled) {
        if (firstRun.value) {
            firstRun.value = false
            return@LaunchedEffect
        }
        if (!enabled || reducedMotion) return@LaunchedEffect
        animatable.animateTo(peakScale, tween(110))
        animatable.animateTo(1f, CmMotion.iconPop)
    }
    return if (reducedMotion) 1f else animatable.value
}

package app.copymanga.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

val LocalCmHazeState = compositionLocalOf<HazeState?> { null }
val LocalCmGlassEnabled = compositionLocalOf { true }

@Composable
fun rememberGlassEnabled(): Boolean = LocalCmGlassEnabled.current

fun resolveGlassFallbackAlpha(
    glassEnabled: Boolean,
    hasHazeState: Boolean,
    fallbackAlpha: Float,
    allowTranslucentFallback: Boolean,
): Float = when {
    glassEnabled && hasHazeState -> fallbackAlpha
    allowTranslucentFallback -> fallbackAlpha.coerceIn(0f, 1f)
    else -> 1f
}

fun Modifier.cmGlass(
    shape: Shape,
    state: HazeState? = null,
    blurRadius: Dp = 22.dp,
    tintAlpha: Float = 0.72f,
    fallbackAlpha: Float = 0.96f,
    tintColor: Color? = null,
    showBorder: Boolean = true,
    allowTranslucentFallback: Boolean = false,
): Modifier = composed {
    val cm = MaterialTheme.cm
    val resolvedState = state ?: LocalCmHazeState.current
    val enabled = rememberGlassEnabled()
    val baseTint = tintColor ?: cm.glassTint
    val resolvedFallbackAlpha = resolveGlassFallbackAlpha(
        glassEnabled = enabled,
        hasHazeState = resolvedState != null,
        fallbackAlpha = fallbackAlpha,
        allowTranslucentFallback = allowTranslucentFallback,
    )

    val glassMod = if (enabled && resolvedState != null) {
        Modifier.hazeEffect(state = resolvedState) {
            this.blurRadius = blurRadius
            this.noiseFactor = 0.03f
            this.backgroundColor = baseTint
            this.tints = listOf(HazeTint(baseTint.copy(alpha = tintAlpha)))
            this.fallbackTint = HazeTint(baseTint.copy(alpha = resolvedFallbackAlpha))
        }
    } else {
        Modifier.background(baseTint.copy(alpha = resolvedFallbackAlpha))
    }

    this
        .clip(shape)
        .then(glassMod)
        .then(if (showBorder) Modifier.border(0.5.dp, cm.glassStroke, shape) else Modifier)
}

@Composable
fun CmGlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalCmHazeState.current,
    blurRadius: Dp = 22.dp,
    tintAlpha: Float = 0.72f,
    tintColor: Color? = null,
    showBorder: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.cmGlass(
            shape = shape,
            state = hazeState,
            blurRadius = blurRadius,
            tintAlpha = tintAlpha,
            tintColor = tintColor,
            showBorder = showBorder,
        ),
        content = content,
    )
}

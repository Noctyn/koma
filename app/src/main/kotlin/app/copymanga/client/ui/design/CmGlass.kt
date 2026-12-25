package app.copymanga.client.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.copymanga.client.util.collectAsState
import app.copymanga.core.network.core.CopyMangaPreferences
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import org.koin.compose.koinInject

val LocalCmHazeState = compositionLocalOf<HazeState?> { null }
val LocalCmGlassEnabled = compositionLocalOf<Boolean?> { null }

@Composable
fun rememberGlassEnabled(): Boolean {
    LocalCmGlassEnabled.current?.let { return it }
    val prefs = koinInject<CopyMangaPreferences>()
    val enabled by prefs.glassEffects().collectAsState()
    return enabled
}

fun Modifier.cmGlass(
    shape: Shape,
    state: HazeState? = null,
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.62f,
    fallbackAlpha: Float = 0.94f,
    tintColor: Color? = null,
    showBorder: Boolean = true,
): Modifier = composed {
    val cm = MaterialTheme.cm
    val resolvedState = state ?: LocalCmHazeState.current
    val enabled = rememberGlassEnabled()
    val baseTint = tintColor ?: cm.glassTint

    val glassMod = if (enabled && resolvedState != null) {
        Modifier.hazeEffect(state = resolvedState) {
            this.blurRadius = blurRadius
            this.noiseFactor = 0.06f
            this.backgroundColor = baseTint
            this.tints = listOf(HazeTint(baseTint.copy(alpha = tintAlpha)))
            this.fallbackTint = HazeTint(baseTint.copy(alpha = fallbackAlpha))
        }
    } else {
        Modifier.background(baseTint.copy(alpha = fallbackAlpha))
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
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.62f,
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

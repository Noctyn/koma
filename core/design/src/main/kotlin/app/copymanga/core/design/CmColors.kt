package app.copymanga.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val LocalCmIsDark = compositionLocalOf<Boolean?> { null }
val LocalCmColors = compositionLocalOf<CmColors?> { null }

@Immutable
data class CmColors(
    val flame: Color,
    val gold: Color,
    val silver: Color,
    val bronze: Color,
    val onMedalDark: Color,
    val rise: Color,
    val fall: Color,
    val latencyGood: Color,
    val latencyMedium: Color,
    val latencyBad: Color,
    val glassTint: Color,
    val glassStroke: Brush,
    val coverScrim: Brush,
    val scrimChip: Color,
    val cardBorder: Color,
)

@Composable
fun rememberCmColors(
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    isDark: Boolean = colorScheme.background.luminance() < 0.5f,
): CmColors = remember(colorScheme, isDark) {
    val glassTint = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surfaceContainerLowest
    }
    val strokeTop = if (isDark) {
        Color.White.copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val strokeBottom = if (isDark) {
        Color.White.copy(alpha = 0.04f)
    } else {
        colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    CmColors(
        flame = if (isDark) Color(0xFFFF9A7E) else Color(0xFFF2613F),
        gold = Color(0xFFF5B324),
        silver = Color(0xFFA8B3C2),
        bronze = Color(0xFFD4894A),
        onMedalDark = Color(0xFF1A1408),
        rise = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A),
        fall = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
        latencyGood = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A),
        latencyMedium = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        latencyBad = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626),
        glassTint = glassTint,
        glassStroke = Brush.verticalGradient(listOf(strokeTop, strokeBottom)),
        coverScrim = Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to Color.Black.copy(alpha = 0.32f),
            1f to Color.Black.copy(alpha = 0.78f),
        ),
        scrimChip = Color.Black.copy(alpha = 0.54f),
        cardBorder = if (isDark) {
            Color.White.copy(alpha = 0.08f)
        } else {
            colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
    )
}

val MaterialTheme.cmIsDark: Boolean
    @Composable
    get() = LocalCmIsDark.current ?: (colorScheme.background.luminance() < 0.5f)

val MaterialTheme.cm: CmColors
    @Composable
    get() = LocalCmColors.current ?: rememberCmColors(colorScheme, cmIsDark)

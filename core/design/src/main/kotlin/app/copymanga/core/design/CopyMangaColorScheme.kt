package app.copymanga.core.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class CmAccentPalette(
    val key: String,
    val label: String,
    val subtitle: String,
    val previewLight: Color,
    val previewDark: Color,
) {
    KOMA_LIME(
        key = "koma_lime",
        label = "格间绿",
        subtitle = "Koma 标志性荧光绿与高对比橄榄绿",
        previewLight = Color(0xFF4A6700),
        previewDark = Color(0xFFC9F23D),
    ),
    AZURE(
        key = "azure",
        label = "晴空蓝",
        subtitle = "经典清透湛蓝与柔和浅蓝容器",
        previewLight = Color(0xFF0A6CFF),
        previewDark = Color(0xFF7CC0FF),
    ),
    CORAL(
        key = "coral",
        label = "珊瑚橘",
        subtitle = "温暖活力珊瑚红与柔粉容器",
        previewLight = Color(0xFFC83E2B),
        previewDark = Color(0xFFFF9382),
    ),
    VIOLET(
        key = "violet",
        label = "暮光紫",
        subtitle = "柔和优雅靛紫与薰衣草容器",
        previewLight = Color(0xFF6750A4),
        previewDark = Color(0xFFCBB8FF),
    );

    companion object {
        fun fromKey(key: String?): CmAccentPalette =
            entries.firstOrNull { it.key == key } ?: KOMA_LIME
    }
}

/**
 * CopyManga Glass Expressive Color Scheme
 */
object CopyMangaColorScheme {

    val darkScheme = darkColorScheme(
        primary = Color(0xFF7CC0FF),
        onPrimary = Color(0xFF002F57),
        primaryContainer = Color(0xFF0B3F7A),
        onPrimaryContainer = Color(0xFFDCE8FF),
        inversePrimary = Color(0xFF0A6CFF),
        secondary = Color(0xFF5ED6EA),
        onSecondary = Color(0xFF003640),
        secondaryContainer = Color(0xFF004F5C),
        onSecondaryContainer = Color(0xFFB8F2FC),
        tertiary = Color(0xFFFF9A7E),
        onTertiary = Color(0xFF5A1604),
        tertiaryContainer = Color(0xFF7D2812),
        onTertiaryContainer = Color(0xFFFFDCD2),
        background = Color(0xFF0A0E13),
        onBackground = Color(0xFFE6EDF5),
        surface = Color(0xFF0A0E13),
        onSurface = Color(0xFFE6EDF5),
        surfaceVariant = Color(0xFF212C39),
        onSurfaceVariant = Color(0xFFBAC5D4),
        surfaceTint = Color(0xFF7CC0FF),
        inverseSurface = Color(0xFFE6EDF5),
        inverseOnSurface = Color(0xFF161C24),
        outline = Color(0xFF8390A0),
        outlineVariant = Color(0xFF2D3947),
        surfaceContainerLowest = Color(0xFF0D1218),
        surfaceContainerLow = Color(0xFF131A23),
        surfaceContainer = Color(0xFF18212C),
        surfaceContainerHigh = Color(0xFF212C39),
        surfaceContainerHighest = Color(0xFF2A3644),
    )

    val lightScheme = lightColorScheme(
        primary = Color(0xFF0A6CFF),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCE8FF),
        onPrimaryContainer = Color(0xFF001C42),
        inversePrimary = Color(0xFF7CC0FF),
        secondary = Color(0xFF00829A),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFC2F1FA),
        onSecondaryContainer = Color(0xFF002026),
        tertiary = Color(0xFFF2613F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDCD2),
        onTertiaryContainer = Color(0xFF3F0C00),
        background = Color(0xFFF6F8FB),
        onBackground = Color(0xFF111822),
        surface = Color(0xFFF6F8FB),
        onSurface = Color(0xFF111822),
        surfaceVariant = Color(0xFFE6ECF4),
        onSurfaceVariant = Color(0xFF4A5565),
        surfaceTint = Color(0xFF0A6CFF),
        inverseSurface = Color(0xFF222B36),
        inverseOnSurface = Color(0xFFEEF3F9),
        outline = Color(0xFF727E8E),
        outlineVariant = Color(0xFFD5DDE8),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1F4F9),
        surfaceContainer = Color(0xFFE9EEF6),
        surfaceContainerHigh = Color(0xFFE1E8F2),
        surfaceContainerHighest = Color(0xFFD9E3EF),
    )

    fun schemeFor(palette: CmAccentPalette, darkTheme: Boolean): ColorScheme = when (palette) {
        CmAccentPalette.AZURE -> if (darkTheme) darkScheme else lightScheme
        CmAccentPalette.KOMA_LIME -> if (darkTheme) {
            darkScheme.copy(
                primary = Color(0xFFC9F23D),
                onPrimary = Color(0xFF172200),
                primaryContainer = Color(0xFF354A00),
                onPrimaryContainer = Color(0xFFE6FF8A),
                inversePrimary = Color(0xFF4A6700),
                surfaceTint = Color(0xFFC9F23D),
            )
        } else {
            lightScheme.copy(
                primary = Color(0xFF4A6700),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFDCFC68),
                onPrimaryContainer = Color(0xFF152000),
                inversePrimary = Color(0xFFC9F23D),
                surfaceTint = Color(0xFF4A6700),
            )
        }
        CmAccentPalette.CORAL -> if (darkTheme) {
            darkScheme.copy(
                primary = Color(0xFFFF9382),
                onPrimary = Color(0xFF561209),
                primaryContainer = Color(0xFF7A2215),
                onPrimaryContainer = Color(0xFFFFDAD4),
                inversePrimary = Color(0xFFC83E2B),
                surfaceTint = Color(0xFFFF9382),
            )
        } else {
            lightScheme.copy(
                primary = Color(0xFFC83E2B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFDAD4),
                onPrimaryContainer = Color(0xFF410802),
                inversePrimary = Color(0xFFFF9382),
                surfaceTint = Color(0xFFC83E2B),
            )
        }
        CmAccentPalette.VIOLET -> if (darkTheme) {
            darkScheme.copy(
                primary = Color(0xFFCBB8FF),
                onPrimary = Color(0xFF331D6B),
                primaryContainer = Color(0xFF4A3485),
                onPrimaryContainer = Color(0xFFE8DDFF),
                inversePrimary = Color(0xFF6750A4),
                surfaceTint = Color(0xFFCBB8FF),
            )
        } else {
            lightScheme.copy(
                primary = Color(0xFF6750A4),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFEADDFF),
                onPrimaryContainer = Color(0xFF220B5B),
                inversePrimary = Color(0xFFCBB8FF),
                surfaceTint = Color(0xFF6750A4),
            )
        }
    }
}

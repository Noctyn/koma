package app.copymanga.core.design

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * CopyManga Glass Expressive Color Scheme
 * Translucent CopyManga azure primary paired with vibrant coral accents and layered tonal surfaces.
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
}

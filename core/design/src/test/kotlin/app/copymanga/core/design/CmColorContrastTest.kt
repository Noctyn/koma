package app.copymanga.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CmColorContrastTest {
    private fun contrast(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun assertSchemeContrast(label: String, scheme: androidx.compose.material3.ColorScheme) {
        val pairs = listOf(
            "onBackground/background" to (scheme.onBackground to scheme.background),
            "onSurface/surface" to (scheme.onSurface to scheme.surface),
            "onSurfaceVariant/surfaceContainerLowest" to (scheme.onSurfaceVariant to scheme.surfaceContainerLowest),
            "onSurfaceVariant/surfaceContainerLow" to (scheme.onSurfaceVariant to scheme.surfaceContainerLow),
            "onSurfaceVariant/surfaceContainer" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
            "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
        )
        pairs.forEach { (pairName, pair) ->
            val ratio = contrast(pair.first, pair.second)
            assertTrue(
                ratio >= 4.5f,
                "$label $pairName contrast $ratio should be >= 4.5",
            )
        }
    }

    @Test
    fun lightScheme_meetsWcagAaTextContrast() {
        assertSchemeContrast("Light", CopyMangaColorScheme.lightScheme)
    }

    @Test
    fun darkScheme_meetsWcagAaTextContrast() {
        assertSchemeContrast("Dark", CopyMangaColorScheme.darkScheme)
    }

    @Test
    fun allAccentPalettes_meetWcagAaTextContrast() {
        CmAccentPalette.entries.forEach { palette ->
            assertSchemeContrast("${palette.name} Light", CopyMangaColorScheme.schemeFor(palette, darkTheme = false))
            assertSchemeContrast("${palette.name} Dark", CopyMangaColorScheme.schemeFor(palette, darkTheme = true))
        }
    }
}

package app.copymanga.client.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import app.copymanga.client.ui.design.CmShapes
import app.copymanga.client.ui.design.CmTypography
import app.copymanga.client.ui.design.LocalCmColors
import app.copymanga.client.ui.design.LocalCmGlassEnabled
import app.copymanga.client.ui.design.LocalCmIsDark
import app.copymanga.client.ui.design.ProvideCmWindowLayout
import app.copymanga.client.ui.design.rememberCmColors
import app.copymanga.client.util.collectAsState
import app.copymanga.core.network.core.CopyMangaPreferences
import org.koin.compose.koinInject

@Composable
fun CopyMangaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val prefs = koinInject<CopyMangaPreferences>()
    val glassEnabled by prefs.glassEffects().collectAsState()
    val colorScheme = if (darkTheme) CopyMangaColorScheme.darkScheme else CopyMangaColorScheme.lightScheme
    val cmColors = rememberCmColors(colorScheme = colorScheme, isDark = darkTheme)

    ProvideCmWindowLayout {
        CompositionLocalProvider(
            LocalCmIsDark provides darkTheme,
            LocalCmColors provides cmColors,
            LocalCmGlassEnabled provides glassEnabled,
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = CmTypography,
                shapes = CmShapes,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides colorScheme.onBackground,
                    content = content,
                )
            }
        }
    }
}

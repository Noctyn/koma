package app.copymanga.client.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import app.copymanga.client.util.collectAsState
import app.copymanga.core.design.CmAccentPalette
import app.copymanga.core.design.CmTheme
import app.copymanga.core.design.CopyMangaColorScheme
import app.copymanga.core.design.rememberSystemAnimationsEnabled
import app.copymanga.core.design.resolveCmMotionPolicy
import app.copymanga.core.network.core.CopyMangaPreferences
import org.koin.compose.koinInject

@Composable
fun resolveIsDarkTheme(themeMode: String, isSystemDark: Boolean = isSystemInDarkTheme()): Boolean = when (themeMode) {
    "light" -> false
    "dark" -> true
    else -> isSystemDark
}

@Composable
fun CopyMangaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val prefs = koinInject<CopyMangaPreferences>()
    val glassEnabled by prefs.glassEffects().collectAsState()
    val accentPaletteKey by prefs.accentPalette().collectAsState()
    val dynamicColorEnabled by prefs.dynamicColor().collectAsState()
    val reduceMotionPref by prefs.reduceMotion().collectAsState()
    val systemAnimationsEnabled by rememberSystemAnimationsEnabled()
    val policy = resolveCmMotionPolicy(
        userReduceMotion = reduceMotionPref,
        systemDurationScale = if (systemAnimationsEnabled) 1f else 0f,
    )

    val context = LocalContext.current
    val palette = CmAccentPalette.fromKey(accentPaletteKey)
    val colorScheme = when {
        dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> CopyMangaColorScheme.schemeFor(palette, darkTheme)
    }

    CmTheme(
        darkTheme = darkTheme,
        colorScheme = colorScheme,
        glassEnabled = glassEnabled,
        reducedMotion = policy.reduceMotion,
        content = content,
    )
}

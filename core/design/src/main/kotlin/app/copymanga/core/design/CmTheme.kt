package app.copymanga.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorScheme: ColorScheme? = null,
    glassEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    feedbackBottomInset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val resolvedScheme = colorScheme ?: if (darkTheme) {
        CopyMangaColorScheme.darkScheme
    } else {
        CopyMangaColorScheme.lightScheme
    }
    val cmColors = rememberCmColors(colorScheme = resolvedScheme, isDark = darkTheme)
    val feedbackController = remember { CmFeedbackController() }

    DisposableEffect(feedbackController) {
        onDispose { feedbackController.dispose() }
    }

    LaunchedEffect(feedbackBottomInset) {
        feedbackController.bottomInset = feedbackBottomInset
    }

    ProvideCmWindowLayout {
        CompositionLocalProvider(
            LocalCmIsDark provides darkTheme,
            LocalCmColors provides cmColors,
            LocalCmGlassEnabled provides glassEnabled,
            LocalCmReducedMotion provides reducedMotion,
            LocalCmFeedback provides feedbackController,
            LocalCmFeedbackBottomInset provides feedbackController.bottomInset,
        ) {
            MaterialTheme(
                colorScheme = resolvedScheme,
                typography = CmTypography,
                shapes = CmShapes,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides resolvedScheme.onSurface,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        content()
                        CmFeedbackHost(
                            controller = feedbackController,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

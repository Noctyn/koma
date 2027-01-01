package app.copymanga.client.ui.main

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.copymanga.client.ui.home.HomeScreen
import app.copymanga.client.ui.settings.AutoUpdateCheckHost
import app.copymanga.client.ui.theme.CopyMangaTheme
import app.copymanga.client.ui.theme.resolveIsDarkTheme
import app.copymanga.client.util.collectAsState
import app.copymanga.core.design.LocalCmAnimatedVisibilityScope
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSharedTransitionScope
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.ScreenTransition
import org.koin.compose.koinInject

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
        )

        setContent {
            val prefs = koinInject<CopyMangaPreferences>()
            val themeMode by prefs.themeMode().collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = resolveIsDarkTheme(themeMode = themeMode, isSystemDark = systemDark)

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        lightScrim = Color.TRANSPARENT,
                        darkScrim = Color.TRANSPARENT,
                        detectDarkMode = { isDark },
                    ),
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim = Color.TRANSPARENT,
                        darkScrim = Color.TRANSPARENT,
                        detectDarkMode = { isDark },
                    ),
                )
            }

            CopyMangaTheme(darkTheme = isDark) {
                val reducedMotion = LocalCmReducedMotion.current
                Navigator(HomeScreen) { navigator ->
                    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                        val sharedScope = this
                        ScreenTransition(
                            navigator = navigator,
                            transition = {
                                cmScreenContentTransform(
                                    resolveCmTransitionDecision(
                                        event = navigator.lastEvent,
                                        reducedMotion = reducedMotion,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) { screen ->
                            val avScope = this
                            CompositionLocalProvider(
                                LocalCmSharedTransitionScope provides sharedScope,
                                LocalCmAnimatedVisibilityScope provides avScope,
                            ) {
                                screen.Content()
                            }
                        }
                        AutoUpdateCheckHost(prefs = prefs)
                    }
                }
            }
        }
    }
}

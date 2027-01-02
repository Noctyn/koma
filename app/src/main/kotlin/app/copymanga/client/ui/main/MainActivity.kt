package app.copymanga.client.ui.main

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import app.copymanga.client.ui.home.HomeScreen
import app.copymanga.client.ui.settings.AutoUpdateCheckHost
import app.copymanga.client.ui.theme.CopyMangaTheme
import app.copymanga.client.ui.theme.resolveIsDarkTheme
import app.copymanga.client.util.collectAsState
import app.copymanga.client.util.koinGet
import app.copymanga.core.design.LocalCmAnimatedVisibilityScope
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSharedTransitionScope
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.ScreenTransition
import org.koin.compose.koinInject

class MainActivity : FragmentActivity() {

    private var isAppLocked by mutableStateOf(false)
    private var appLockError by mutableStateOf<String?>(null)
    private var lastBackgroundAtMs: Long = 0L

    override fun onStart() {
        super.onStart()
        val prefs = koinGet<CopyMangaPreferences>()
        if (prefs.appLockEnabled().get() && AppLockAuth.isDeviceAuthAvailable(this)) {
            val awayMs = if (lastBackgroundAtMs > 0L) SystemClock.elapsedRealtime() - lastBackgroundAtMs else Long.MAX_VALUE
            if (awayMs >= APP_LOCK_GRACE_MS) {
                isAppLocked = true
                appLockError = null
            }
        } else {
            isAppLocked = false
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundAtMs = SystemClock.elapsedRealtime()
    }

    private fun triggerAppUnlock() {
        appLockError = null
        AppLockAuth.authenticate(
            activity = this,
            onSuccess = {
                isAppLocked = false
                appLockError = null
            },
            onError = { msg ->
                appLockError = msg
            },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val initialPrefs = koinGet<CopyMangaPreferences>()
        if (initialPrefs.appLockEnabled().get() && AppLockAuth.isDeviceAuthAvailable(this)) {
            isAppLocked = true
        }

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
            val secureScreen by prefs.secureScreenEnabled().collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = resolveIsDarkTheme(themeMode = themeMode, isSystemDark = systemDark)

            LaunchedEffect(secureScreen) {
                if (secureScreen) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(isAppLocked) {
                if (isAppLocked) {
                    triggerAppUnlock()
                }
            }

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
                Box(modifier = Modifier.fillMaxSize()) {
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
                    if (isAppLocked) {
                        AppLockOverlay(
                            errorText = appLockError,
                            onUnlockClick = ::triggerAppUnlock,
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val APP_LOCK_GRACE_MS = 3_000L
    }
}

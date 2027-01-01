package app.copymanga.client.util

import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.ScreenKey
import cafe.adriel.voyager.core.screen.uniqueScreenKey
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.Tab

abstract class CmScreen : Screen {
    override val key: ScreenKey = uniqueScreenKey
}

interface CmTab : Tab {
    suspend fun onReselect(navigator: Navigator) {
        CmTabScrollBus.requestScrollToTop(key)
    }
}

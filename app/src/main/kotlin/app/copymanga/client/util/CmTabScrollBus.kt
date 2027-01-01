package app.copymanga.client.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Cross-layer signal used by bottom-tab reselect to smoothly scroll the active list to top. */
object CmTabScrollBus {
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events

    fun requestScrollToTop(tabKey: String) {
        _events.tryEmit(tabKey)
    }
}

package app.copymanga.client.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import app.copymanga.core.network.prefs.Pref
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

@Composable
fun <T> Pref<T>.collectAsState(): State<T> {
    val flow = remember(this) { changes() }
    val initial = remember(this) { get() }
    return flow.collectAsState(initial = initial)
}

/**
 * Compatibility helper matching Komikku's `Preference.asState(scope)` signature so migrated
 * screens can adopt Koin + Pref<T> seamlessly.
 */
fun <T> Pref<T>.asState(scope: CoroutineScope): State<T> {
    val state = mutableStateOf(get())
    changes()
        .onEach { state.value = it }
        .launchIn(scope)
    return state
}

package app.copymanga.client.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import app.copymanga.core.network.prefs.Pref

/**
 * Lifecycle-safe Compose subscription for [Pref].
 * `changes()` flows in this store emit the current value on subscription, so `initial` and flow stay aligned.
 */
@Composable
fun <T> Pref<T>.collectAsState(): State<T> {
    val flow = remember(this) { changes() }
    val initial = remember(this) { get() }
    return flow.collectAsState(initial = initial)
}

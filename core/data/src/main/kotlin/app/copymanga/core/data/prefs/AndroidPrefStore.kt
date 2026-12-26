package app.copymanga.core.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.copymanga.core.network.prefs.Pref
import app.copymanga.core.network.prefs.PrefStore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * SharedPreferences-backed implementation of [PrefStore].
 */
class AndroidPrefStore(
    context: Context,
    name: String = DEFAULT_PREF_NAME,
) : PrefStore {

    private val sharedPreferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun getString(key: String, defaultValue: String): Pref<String> =
        AndroidPref(
            prefs = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            reader = { getString(key, defaultValue) ?: defaultValue },
            writer = { putString(key, it) },
        )

    override fun getBoolean(key: String, defaultValue: Boolean): Pref<Boolean> =
        AndroidPref(
            prefs = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            reader = { getBoolean(key, defaultValue) },
            writer = { putBoolean(key, it) },
        )

    override fun getInt(key: String, defaultValue: Int): Pref<Int> =
        AndroidPref(
            prefs = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            reader = { getInt(key, defaultValue) },
            writer = { putInt(key, it) },
        )

    override fun getLong(key: String, defaultValue: Long): Pref<Long> =
        AndroidPref(
            prefs = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            reader = { getLong(key, defaultValue) },
            writer = { putLong(key, it) },
        )

    override fun getFloat(key: String, defaultValue: Float): Pref<Float> =
        AndroidPref(
            prefs = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            reader = { getFloat(key, defaultValue) },
            writer = { putFloat(key, it) },
        )

    override fun getStringSet(key: String, defaultValue: Set<String>): Pref<Set<String>> =
        AndroidPref(
            prefs = sharedPreferences,
            key = key,
            defaultValue = defaultValue,
            reader = { getStringSet(key, defaultValue)?.toSet() ?: defaultValue },
            writer = { putStringSet(key, it.toSet()) },
        )

    private class AndroidPref<T>(
        private val prefs: SharedPreferences,
        private val key: String,
        private val defaultValue: T,
        private val reader: SharedPreferences.() -> T,
        private val writer: SharedPreferences.Editor.(T) -> Unit,
    ) : Pref<T> {

        override fun key(): String = key

        override fun get(): T = prefs.reader()

        override fun set(value: T) {
            prefs.edit { writer(value) }
        }

        override fun delete() {
            prefs.edit { remove(key) }
        }

        override fun defaultValue(): T = defaultValue

        override fun changes(): Flow<T> = callbackFlow {
            trySend(get())
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
                if (changedKey == null || changedKey == key) {
                    trySend(get())
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            awaitClose {
                prefs.unregisterOnSharedPreferenceChangeListener(listener)
            }
        }.conflate().distinctUntilChanged()
    }

    companion object {
        const val DEFAULT_PREF_NAME = "copymanga_v2_prefs"
    }
}

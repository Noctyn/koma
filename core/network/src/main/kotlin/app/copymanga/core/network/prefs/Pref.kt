package app.copymanga.core.network.prefs

import kotlinx.coroutines.flow.Flow

/**
 * Lightweight reactive preference abstraction replacing Komikku's Preference/PreferenceStore.
 */
interface Pref<T> {
    fun key(): String
    fun get(): T
    fun set(value: T)
    fun delete()
    fun defaultValue(): T
    fun changes(): Flow<T>
}

interface PrefStore {
    fun getString(key: String, defaultValue: String = ""): Pref<String>
    fun getBoolean(key: String, defaultValue: Boolean = false): Pref<Boolean>
    fun getInt(key: String, defaultValue: Int = 0): Pref<Int>
    fun getLong(key: String, defaultValue: Long = 0L): Pref<Long>
    fun getFloat(key: String, defaultValue: Float = 0f): Pref<Float>
    fun getStringSet(key: String, defaultValue: Set<String> = emptySet()): Pref<Set<String>>
}

package app.copymanga.core.data.repository

import app.copymanga.core.network.core.CopyMangaPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Lightweight persistent store mapping bookshelf items ("<mediaType>:<pathWord>") to their theme tags.
 * Stored as JSON in preferences to stay backward-compatible without altering existing SQLite tables.
 */
class BookshelfTagStore(
    private val preferences: CopyMangaPreferences,
) {
    private val lock = Any()

    fun observeAllTags(): Flow<Map<String, List<String>>> =
        preferences.bookshelfTagsJson().changes().map { decodeMap(it) }

    fun getAllTags(): Map<String, List<String>> =
        decodeMap(preferences.bookshelfTagsJson().get())

    fun setTags(type: MediaType, pathWord: String, tags: List<String>) {
        val cleaned = normalizeTags(tags)
        if (cleaned.isEmpty()) return
        val key = itemKey(type, pathWord)
        synchronized(lock) {
            val current = getAllTags().toMutableMap()
            if (current[key] == cleaned) return
            current[key] = cleaned
            preferences.bookshelfTagsJson().set(encodeMap(current))
        }
    }

    fun setTagsBatch(entries: Map<String, List<String>>) {
        if (entries.isEmpty()) return
        synchronized(lock) {
            val current = getAllTags().toMutableMap()
            var changed = false
            entries.forEach { (key, rawTags) ->
                val cleaned = normalizeTags(rawTags)
                if (cleaned.isNotEmpty() && current[key] != cleaned) {
                    current[key] = cleaned
                    changed = true
                }
            }
            if (changed) {
                preferences.bookshelfTagsJson().set(encodeMap(current))
            }
        }
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
        private val mapSerializer = MapSerializer(
            String.serializer(),
            ListSerializer(String.serializer()),
        )

        fun itemKey(type: MediaType, pathWord: String): String = "${type.value}:$pathWord"

        fun itemKey(mediaTypeValue: String, pathWord: String): String = "$mediaTypeValue:$pathWord"

        fun normalizeTags(tags: List<String>): List<String> =
            tags.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        fun decodeMap(raw: String): Map<String, List<String>> {
            if (raw.isBlank()) return emptyMap()
            return runCatching { json.decodeFromString(mapSerializer, raw) }.getOrDefault(emptyMap())
        }

        fun encodeMap(map: Map<String, List<String>>): String =
            json.encodeToString(mapSerializer, map)
    }
}

package app.copymanga.core.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import app.copymanga.core.data.db.CopyMangaDatabase
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.network.core.CopyMangaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class HistoryRepository(
    private val database: CopyMangaDatabase,
    private val preferences: CopyMangaPreferences? = null,
) {
    private val queries get() = database.copyMangaQueries

    fun observeRecent(limit: Long = 50L): Flow<List<Media_history>> =
        queries.getRecentHistory(limit).asFlow().mapToList(Dispatchers.IO)

    fun observeRecentByType(type: MediaType, limit: Long = 50L): Flow<List<Media_history>> =
        queries.getRecentHistoryByType(type.value, limit).asFlow().mapToList(Dispatchers.IO)

    fun observeItem(type: MediaType, pathWord: String): Flow<Media_history?> =
        queries.getHistoryItem(type.value, pathWord).asFlow().mapToOneOrNull(Dispatchers.IO)

    suspend fun getItem(type: MediaType, pathWord: String): Media_history? = withContext(Dispatchers.IO) {
        queries.getHistoryItem(type.value, pathWord).executeAsOneOrNull()
    }

    suspend fun getRecentByType(type: MediaType, limit: Long = 50L): List<Media_history> = withContext(Dispatchers.IO) {
        queries.getRecentHistoryByType(type.value, limit).executeAsList()
    }

    suspend fun recordProgress(
        type: MediaType,
        pathWord: String,
        title: String = "",
        cover: String = "",
        itemId: String,
        itemName: String,
        positionValue: Long,
        totalValue: Long,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        if (preferences?.incognitoMode()?.get() == true) return@withContext
        queries.upsertHistory(
            media_type = type.value,
            path_word = pathWord,
            title = title,
            cover = cover,
            item_id = itemId,
            item_name = itemName,
            position_value = positionValue,
            total_value = totalValue,
            updated_at = now,
        )
    }

    suspend fun deleteItem(type: MediaType, pathWord: String) = withContext(Dispatchers.IO) {
        queries.deleteHistoryItem(type.value, pathWord)
    }

    suspend fun clearByType(type: MediaType) = withContext(Dispatchers.IO) {
        queries.clearHistoryByType(type.value)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        queries.clearAllHistory()
    }
}

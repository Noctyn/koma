package app.copymanga.core.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.copymanga.core.data.db.CopyMangaDatabase
import app.copymanga.core.data.db.Download_task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DownloadRepository(
    private val database: CopyMangaDatabase,
) {
    private val queries get() = database.copyMangaQueries

    fun observeAll(): Flow<List<Download_task>> =
        queries.getAllDownloadTasks().asFlow().mapToList(Dispatchers.IO)

    fun observeActive(): Flow<List<Download_task>> =
        queries.getActiveDownloadTasks().asFlow().mapToList(Dispatchers.IO)

    fun observeForMedia(type: MediaType, pathWord: String): Flow<List<Download_task>> =
        queries.getDownloadsForMedia(type.value, pathWord).asFlow().mapToList(Dispatchers.IO)

    suspend fun getTask(type: MediaType, pathWord: String, itemId: String): Download_task? =
        withContext(Dispatchers.IO) {
            queries.getDownloadTask(type.value, pathWord, itemId).executeAsOneOrNull()
        }

    suspend fun getActiveTasks(): List<Download_task> = withContext(Dispatchers.IO) {
        queries.getActiveDownloadTasks().executeAsList()
    }

    suspend fun enqueue(
        type: MediaType,
        pathWord: String,
        itemId: String,
        itemName: String,
        localDir: String,
        totalCount: Long = 0L,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        queries.upsertDownloadTask(
            media_type = type.value,
            path_word = pathWord,
            item_id = itemId,
            item_name = itemName,
            status = DownloadStatus.QUEUED.value.toLong(),
            downloaded_count = 0L,
            total_count = totalCount,
            local_dir = localDir,
            updated_at = now,
        )
    }

    suspend fun updateProgress(
        type: MediaType,
        pathWord: String,
        itemId: String,
        status: DownloadStatus,
        downloadedCount: Long,
        totalCount: Long,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        queries.updateDownloadProgress(
            status = status.value.toLong(),
            downloaded_count = downloadedCount,
            total_count = totalCount,
            updated_at = now,
            media_type = type.value,
            path_word = pathWord,
            item_id = itemId,
        )
    }

    suspend fun updateStatus(
        type: MediaType,
        pathWord: String,
        itemId: String,
        status: DownloadStatus,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        queries.updateDownloadStatus(
            status = status.value.toLong(),
            updated_at = now,
            media_type = type.value,
            path_word = pathWord,
            item_id = itemId,
        )
    }

    suspend fun deleteTask(type: MediaType, pathWord: String, itemId: String) =
        withContext(Dispatchers.IO) {
            queries.deleteDownloadTask(type.value, pathWord, itemId)
        }

    suspend fun clearCompleted() = withContext(Dispatchers.IO) {
        queries.clearCompletedDownloads()
    }
}

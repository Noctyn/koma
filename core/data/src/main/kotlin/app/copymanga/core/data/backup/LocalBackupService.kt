package app.copymanga.core.data.backup

import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class KomaBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val categories: List<BackupCategory> = emptyList(),
    val favorites: List<BackupFavorite> = emptyList(),
    val history: List<BackupHistoryItem> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val sortOrder: Long = 0L,
)

@Serializable
data class BackupFavorite(
    val mediaType: String,
    val pathWord: String,
    val uuid: String = "",
    val title: String,
    val cover: String = "",
    val author: String = "",
    val status: Long = 0L,
    val categoryId: Long = 0L,
    val lastChapterName: String = "",
    val updatedAt: Long = 0L,
)

@Serializable
data class BackupHistoryItem(
    val mediaType: String,
    val pathWord: String,
    val title: String = "",
    val cover: String = "",
    val itemId: String,
    val itemName: String = "",
    val positionValue: Long = 0L,
    val totalValue: Long = 0L,
    val updatedAt: Long = 0L,
)

data class BackupRestoreSummary(
    val categoriesRestored: Int,
    val favoritesRestored: Int,
    val historyRestored: Int,
)

class LocalBackupService(
    private val bookshelfRepository: BookshelfRepository,
    private val historyRepository: HistoryRepository,
) {
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val categories = bookshelfRepository.observeCategories().first().map { cat ->
            BackupCategory(
                id = cat.id,
                name = cat.name,
                sortOrder = cat.sort_order,
            )
        }
        val favorites = bookshelfRepository.observeAllFavorites().first().map { item ->
            BackupFavorite(
                mediaType = item.media_type,
                pathWord = item.path_word,
                uuid = item.uuid,
                title = item.title,
                cover = item.cover,
                author = item.author,
                status = item.status,
                categoryId = item.category_id,
                lastChapterName = item.last_chapter_name,
                updatedAt = item.updated_at,
            )
        }
        val history = historyRepository.observeRecent(limit = MAX_HISTORY_EXPORT).first().map { row ->
            BackupHistoryItem(
                mediaType = row.media_type,
                pathWord = row.path_word,
                title = row.title,
                cover = row.cover,
                itemId = row.item_id,
                itemName = row.item_name,
                positionValue = row.position_value,
                totalValue = row.total_value,
                updatedAt = row.updated_at,
            )
        }
        encodePayload(
            KomaBackupPayload(
                schemaVersion = KomaBackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAt = System.currentTimeMillis(),
                categories = categories,
                favorites = favorites,
                history = history,
            ),
        )
    }

    suspend fun restoreFromJson(rawJson: String): BackupRestoreSummary = withContext(Dispatchers.IO) {
        val payload = decodePayload(rawJson)

        val existingByName = bookshelfRepository.observeCategories().first()
            .associateBy { it.name.trim() }
            .toMutableMap()

        var categoriesRestored = 0
        val categoryIdMap = mutableMapOf<Long, Long>()
        for (cat in payload.categories) {
            val cleanName = cat.name.trim()
            if (cleanName.isBlank()) continue
            val existing = existingByName[cleanName]
            if (existing != null) {
                categoryIdMap[cat.id] = existing.id
            } else {
                bookshelfRepository.createCategory(name = cleanName, sortOrder = cat.sortOrder)
                categoriesRestored++
            }
        }
        if (categoriesRestored > 0) {
            val refreshed = bookshelfRepository.observeCategories().first().associateBy { it.name.trim() }
            for (cat in payload.categories) {
                refreshed[cat.name.trim()]?.let { categoryIdMap[cat.id] = it.id }
            }
        }

        var favoritesRestored = 0
        for (fav in payload.favorites) {
            if (fav.pathWord.isBlank()) continue
            val mappedCategoryId = if (fav.categoryId == 0L) 0L else (categoryIdMap[fav.categoryId] ?: 0L)
            bookshelfRepository.upsertItem(
                type = MediaType.fromValue(fav.mediaType),
                pathWord = fav.pathWord,
                uuid = fav.uuid,
                title = fav.title.ifBlank { fav.pathWord },
                cover = fav.cover,
                author = fav.author,
                status = fav.status,
                favorite = true,
                categoryId = mappedCategoryId,
                lastChapterName = fav.lastChapterName,
                now = fav.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
            )
            favoritesRestored++
        }

        var historyRestored = 0
        for (item in payload.history) {
            if (item.pathWord.isBlank() || item.itemId.isBlank()) continue
            historyRepository.recordProgress(
                type = MediaType.fromValue(item.mediaType),
                pathWord = item.pathWord,
                title = item.title,
                cover = item.cover,
                itemId = item.itemId,
                itemName = item.itemName,
                positionValue = item.positionValue,
                totalValue = item.totalValue,
                now = item.updatedAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
            )
            historyRestored++
        }

        BackupRestoreSummary(
            categoriesRestored = categoriesRestored,
            favoritesRestored = favoritesRestored,
            historyRestored = historyRestored,
        )
    }

    companion object {
        private const val MAX_HISTORY_EXPORT = 5_000L

        private val backupJson = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }

        fun encodePayload(payload: KomaBackupPayload): String =
            backupJson.encodeToString(KomaBackupPayload.serializer(), payload)

        fun decodePayload(rawJson: String): KomaBackupPayload {
            val trimmed = rawJson.trim()
            require(trimmed.isNotEmpty()) { "备份文件内容为空" }
            val payload = backupJson.decodeFromString(KomaBackupPayload.serializer(), trimmed)
            require(payload.schemaVersion in 1..KomaBackupPayload.CURRENT_SCHEMA_VERSION) {
                "不支持的备份版本: v${payload.schemaVersion}"
            }
            return payload
        }
    }
}

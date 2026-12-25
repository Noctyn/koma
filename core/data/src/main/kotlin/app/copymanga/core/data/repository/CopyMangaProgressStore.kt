package app.copymanga.core.data.repository

data class CopyMangaMediaProgress(
    val mediaType: String,
    val pathWord: String,
    val title: String,
    val cover: String,
    val itemId: String,
    val itemName: String,
    val positionValue: Long,
    val totalValue: Long,
    val updatedAt: Long,
)

/**
 * Progress store for Novel / Cartoon / Portrait (and Comic), unified directly on top of
 * [HistoryRepository] and the SQLDelight `media_history` table.
 */
class CopyMangaProgressStore(
    private val historyRepository: HistoryRepository,
) {
    suspend fun save(
        mediaType: String,
        pathWord: String,
        title: String,
        cover: String,
        itemId: String,
        itemName: String,
        positionValue: Long,
        totalValue: Long = 0L,
    ) {
        historyRepository.recordProgress(
            type = MediaType.fromValue(mediaType),
            pathWord = pathWord,
            title = title,
            cover = cover,
            itemId = itemId,
            itemName = itemName,
            positionValue = positionValue,
            totalValue = totalValue,
        )
    }

    suspend fun get(mediaType: String, pathWord: String): CopyMangaMediaProgress? {
        val row = historyRepository.getItem(MediaType.fromValue(mediaType), pathWord) ?: return null
        return CopyMangaMediaProgress(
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

    suspend fun getRecent(mediaType: String, limit: Long = 50): List<CopyMangaMediaProgress> {
        return historyRepository.getRecentByType(MediaType.fromValue(mediaType), limit).map { row ->
            CopyMangaMediaProgress(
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
    }

    companion object {
        const val TYPE_COMIC = "comic"
        const val TYPE_NOVEL = "novel"
        const val TYPE_CARTOON = "cartoon"
        const val TYPE_PORTRAIT = "portrait"
    }
}

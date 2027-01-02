package app.copymanga.core.data.repository

import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CloudSyncSummary(
    val pulledToLocal: Int,
    val pushedToCloud: Int,
    val historyMerged: Int,
)

data class CloudSyncProgress(
    val stage: String,
    val fraction: Float,
)

/**
 * Bidirectional sync for CopyManga cloud bookshelf (comics) + cloud-to-local browse history merge.
 * Preserves local custom categories and never overwrites newer local reading progress.
 */
class CloudSyncService internal constructor(
    private val isLoggedIn: () -> Boolean,
    private val fetchCollectedComics: suspend (limit: Int, offset: Int) -> app.copymanga.core.network.dto.PagedResults<app.copymanga.core.network.dto.CollectComicItemDto>,
    private val fetchComicUuid: suspend (pathWord: String) -> String,
    private val pushCollectComic: suspend (comicId: String) -> Unit,
    private val fetchBrowseComics: suspend (limit: Int, offset: Int) -> app.copymanga.core.network.dto.PagedResults<app.copymanga.core.network.dto.BrowseComicItemDto>,
    private val loadLocalComicFavorites: suspend () -> List<app.copymanga.core.data.db.Bookshelf_item>,
    private val saveLocalComicFavorite: suspend (
        pathWord: String,
        uuid: String,
        title: String,
        cover: String,
        author: String,
        status: Long,
        categoryId: Long,
        lastChapterName: String,
        now: Long,
    ) -> Unit,
    private val saveTagsBatch: (Map<String, List<String>>) -> Unit,
    private val getLocalComicHistory: suspend (pathWord: String) -> app.copymanga.core.data.db.Media_history?,
    private val saveLocalComicHistory: suspend (
        pathWord: String,
        title: String,
        cover: String,
        itemId: String,
        itemName: String,
        positionValue: Long,
        totalValue: Long,
        now: Long,
    ) -> Unit,
) {
    constructor(
        apiService: CopyMangaApiService,
        preferences: CopyMangaPreferences,
        bookshelfRepository: BookshelfRepository,
        bookshelfTagStore: BookshelfTagStore,
        historyRepository: HistoryRepository,
    ) : this(
        isLoggedIn = { preferences.isLoggedIn() },
        fetchCollectedComics = { limit, offset ->
            apiService.getCollectedComics(
                ordering = "-datetime_updated",
                limit = limit,
                offset = offset,
            )
        },
        fetchComicUuid = { pathWord -> apiService.getComicDetail(pathWord).comic.uuid },
        pushCollectComic = { comicId -> apiService.collectComic(comicId = comicId, isCollect = true) },
        fetchBrowseComics = { limit, offset -> apiService.getBrowseComics(limit = limit, offset = offset) },
        loadLocalComicFavorites = {
            bookshelfRepository.observeAllFavorites().first()
                .filter { it.media_type == MediaType.COMIC.value }
        },
        saveLocalComicFavorite = { pathWord, uuid, title, cover, author, status, categoryId, lastChapterName, now ->
            bookshelfRepository.upsertItem(
                type = MediaType.COMIC,
                pathWord = pathWord,
                uuid = uuid,
                title = title,
                cover = cover,
                author = author,
                status = status,
                favorite = true,
                categoryId = categoryId,
                lastChapterName = lastChapterName,
                now = now,
            )
        },
        saveTagsBatch = { bookshelfTagStore.setTagsBatch(it) },
        getLocalComicHistory = { pathWord -> historyRepository.getItem(MediaType.COMIC, pathWord) },
        saveLocalComicHistory = { pathWord, title, cover, itemId, itemName, positionValue, totalValue, now ->
            historyRepository.recordProgress(
                type = MediaType.COMIC,
                pathWord = pathWord,
                title = title,
                cover = cover,
                itemId = itemId,
                itemName = itemName,
                positionValue = positionValue,
                totalValue = totalValue,
                now = now,
            )
        },
    )

    suspend fun syncAll(
        onProgress: (CloudSyncProgress) -> Unit = {},
    ): CloudSyncSummary = withContext(Dispatchers.IO) {
        check(isLoggedIn()) { "请先登录拷贝漫画账号" }
        onProgress(CloudSyncProgress("正在拉取云端书架…", 0.10f))

        // 1. Fetch cloud collected comics (up to 500 across pages)
        val cloudComics = mutableListOf<app.copymanga.core.network.dto.CollectComicItemDto>()
        var offset = 0
        val pageSize = 100
        while (offset < MAX_CLOUD_SYNC_ITEMS) {
            val page = fetchCollectedComics(pageSize, offset)
            if (page.list.isEmpty()) break
            cloudComics += page.list
            offset += page.list.size
            val fetchRatio = if (page.total > 0) (offset.toFloat() / page.total.coerceAtMost(MAX_CLOUD_SYNC_ITEMS)).coerceIn(0f, 1f) else 1f
            onProgress(CloudSyncProgress("正在拉取云端书架（${cloudComics.size} 本）…", 0.10f + fetchRatio * 0.25f))
            if (offset >= page.total || page.list.size < pageSize) break
        }

        onProgress(CloudSyncProgress("正在合并云端书架到本地…", 0.40f))
        val localFavorites = loadLocalComicFavorites()
        val localByPath = localFavorites.associateBy { it.path_word }
        val cloudPathSet = mutableSetOf<String>()
        val tagBatch = mutableMapOf<String, List<String>>()

        // 2. Cloud -> Local bookshelf merge (preserve existing local categories)
        var pulledToLocal = 0
        for (entry in cloudComics) {
            val comic = entry.comic ?: continue
            if (comic.pathWord.isBlank()) continue
            cloudPathSet += comic.pathWord

            val themes = comic.theme.mapNotNull { it.name.trim().takeIf(String::isNotBlank) }
            if (themes.isNotEmpty()) {
                tagBatch[BookshelfTagStore.itemKey(MediaType.COMIC, comic.pathWord)] = themes
            }

            val existing = localByPath[comic.pathWord]
            if (existing == null) {
                saveLocalComicFavorite(
                    comic.pathWord,
                    comic.uuid,
                    comic.name.ifBlank { comic.pathWord },
                    comic.cover,
                    comic.displayAuthor(),
                    comic.status?.value?.toLong() ?: 0L,
                    0L,
                    comic.lastChapterName.orEmpty(),
                    parseCloudTimeMillis(comic.datetimeUpdated) ?: System.currentTimeMillis(),
                )
                pulledToLocal++
            } else if (existing.uuid.isBlank() && comic.uuid.isNotBlank()) {
                saveLocalComicFavorite(
                    existing.path_word,
                    comic.uuid,
                    existing.title,
                    existing.cover.ifBlank { comic.cover },
                    existing.author.ifBlank { comic.displayAuthor() },
                    comic.status?.value?.toLong() ?: existing.status,
                    existing.category_id,
                    comic.lastChapterName?.ifBlank { existing.last_chapter_name }
                        ?: existing.last_chapter_name,
                    existing.updated_at,
                )
            }
        }
        if (tagBatch.isNotEmpty()) {
            saveTagsBatch(tagBatch)
        }

        // 3. Local -> Cloud bookshelf push for local-only favorites
        val toPush = localFavorites.filter { it.path_word !in cloudPathSet }
        var pushedToCloud = 0
        toPush.forEachIndexed { idx, local ->
            onProgress(
                CloudSyncProgress(
                    stage = "正在上传本地收藏到云端（${idx + 1}/${toPush.size}）…",
                    fraction = 0.50f + ((idx + 1).toFloat() / toPush.size.coerceAtLeast(1)) * 0.28f,
                ),
            )
            val comicUuid = local.uuid.ifBlank {
                runCatching { fetchComicUuid(local.path_word) }
                    .getOrDefault("")
            }
            if (comicUuid.isBlank()) return@forEachIndexed
            val pushed = runCatching {
                pushCollectComic(comicUuid)
            }.isSuccess
            if (pushed) {
                pushedToCloud++
                if (local.uuid.isBlank()) {
                    saveLocalComicFavorite(
                        local.path_word,
                        comicUuid,
                        local.title,
                        local.cover,
                        local.author,
                        local.status,
                        local.category_id,
                        local.last_chapter_name,
                        local.updated_at,
                    )
                }
            }
        }

        // 4. Cloud -> Local browse history merge (only when cloud record is newer or local is absent)
        onProgress(CloudSyncProgress("正在合并云端阅读历史…", 0.85f))
        var historyMerged = 0
        val cloudBrowse = runCatching {
            fetchBrowseComics(100, 0).list
        }.getOrDefault(emptyList())

        for (browse in cloudBrowse) {
            val comic = browse.comic ?: continue
            if (comic.pathWord.isBlank() || browse.lastChapterId.isBlank()) continue
            val cloudTimeMs = parseCloudTimeMillis(browse.datetimeUpdated) ?: System.currentTimeMillis()
            val localHist = getLocalComicHistory(comic.pathWord)
            if (localHist == null || cloudTimeMs > localHist.updated_at) {
                saveLocalComicHistory(
                    comic.pathWord,
                    comic.name.ifBlank { comic.pathWord },
                    comic.cover,
                    browse.lastChapterId,
                    browse.lastChapterName,
                    if (localHist?.item_id == browse.lastChapterId) localHist.position_value else 0L,
                    if (localHist?.item_id == browse.lastChapterId) localHist.total_value else 0L,
                    cloudTimeMs,
                )
                historyMerged++
            }
        }

        onProgress(CloudSyncProgress("双向同步完成", 1f))
        CloudSyncSummary(
            pulledToLocal = pulledToLocal,
            pushedToCloud = pushedToCloud,
            historyMerged = historyMerged,
        )
    }

    companion object {
        private const val MAX_CLOUD_SYNC_ITEMS = 500
        private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

        internal fun parseCloudTimeMillis(raw: String?, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
            val text = raw?.trim().orEmpty()
            if (text.isBlank()) return null
            return runCatching {
                LocalDateTime.parse(text, dateTimeFormatter).atZone(zoneId).toInstant().toEpochMilli()
            }.getOrElse {
                runCatching {
                    LocalDate.parse(text.take(10)).atStartOfDay(zoneId).toInstant().toEpochMilli()
                }.getOrNull()
            }
        }
    }
}

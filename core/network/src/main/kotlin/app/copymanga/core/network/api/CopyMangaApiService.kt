package app.copymanga.core.network.api

import app.copymanga.core.network.core.CopyMangaAuthInterceptor
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaCrypto
import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.awaitResponse
import app.copymanga.core.network.core.isPreSendConnectionFailure
import app.copymanga.core.network.core.TokenAuthUtils
import app.copymanga.core.network.core.ChapterFetchAllPolicy
import app.copymanga.core.network.core.suspendRunCatching
import app.copymanga.core.network.dto.ApiResponse
import app.copymanga.core.network.dto.AppVersionDto
import app.copymanga.core.network.dto.BookDetailResultsDto
import app.copymanga.core.network.dto.BookSummaryDto
import app.copymanga.core.network.dto.BookVolumeDetailResultsDto
import app.copymanga.core.network.dto.BookVolumeDto
import app.copymanga.core.network.dto.BrowseBookItemDto
import app.copymanga.core.network.dto.BrowseCartoonItemDto
import app.copymanga.core.network.dto.BrowseComicItemDto
import app.copymanga.core.network.dto.BrowsePostItemDto
import app.copymanga.core.network.dto.CartoonChapterDto
import app.copymanga.core.network.dto.CartoonDetailResultsDto
import app.copymanga.core.network.dto.CartoonIndexResultsDto
import app.copymanga.core.network.dto.CartoonPlayResultsDto
import app.copymanga.core.network.dto.CartoonSummaryDto
import app.copymanga.core.network.dto.ChapterContentResultsDto
import app.copymanga.core.network.dto.ChapterSummaryDto
import app.copymanga.core.network.dto.CollectBookItemDto
import app.copymanga.core.network.dto.CollectCartoonItemDto
import app.copymanga.core.network.dto.CollectComicItemDto
import app.copymanga.core.network.dto.CollectPostItemDto
import app.copymanga.core.network.dto.ComicCloudQueryResultsDto
import app.copymanga.core.network.dto.ComicDetailResultsDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.ComicWrapperDto
import app.copymanga.core.network.dto.CommentItemDto
import app.copymanga.core.network.dto.FeedbackItemDto
import app.copymanga.core.network.dto.FilterTagsResultsDto
import app.copymanga.core.network.dto.GameItemDto
import app.copymanga.core.network.dto.GoodsResultsDto
import app.copymanga.core.network.dto.HomeIndexResultsDto
import app.copymanga.core.network.dto.LoginResultsDto
import app.copymanga.core.network.dto.MannequinRewardDto
import app.copymanga.core.network.dto.MemberInfoDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.network.dto.NetworkConfigDto
import app.copymanga.core.network.dto.OrderItemDto
import app.copymanga.core.network.dto.PagedResults
import app.copymanga.core.network.dto.PortraitDetailResultsDto
import app.copymanga.core.network.dto.PortraitIndexResultsDto
import app.copymanga.core.network.dto.PortraitSummaryDto
import app.copymanga.core.network.dto.RankItemDto
import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.core.network.dto.TopicDetailResultsDto
import app.copymanga.core.network.dto.TopicItemDto
import app.copymanga.core.network.dto.UploadImageResultsDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.nio.charset.Charset
import java.util.Collections
import java.util.concurrent.TimeUnit

class CopyMangaApiException(
    val code: Int,
    override val message: String,
) : IOException("CopyManga API Error ($code): $message")

class CopyMangaApiService(
    baseClient: OkHttpClient,
    private val preferences: CopyMangaPreferences,
    val lineManager: CopyMangaLineManager,
    baseJson: Json,
) {
    private val json: Json = Json(baseJson) {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        isLenient = true
    }
    val apiClient: OkHttpClient = baseClient.newBuilder()
        .addInterceptor(CopyMangaAuthInterceptor(preferences))
        .build()

    private val rawClient: OkHttpClient = baseClient.newBuilder()
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun newBoundedCache(maxSize: Int = 2000): MutableMap<String, String> =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, String>(64, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
                    size > maxSize
            },
        )

    private val comicUuidCache = newBoundedCache()
    private val bookUuidCache = newBoundedCache()
    private val authorPathCache = newBoundedCache()
    private val themePathCache = newBoundedCache(512)

    fun getCachedAuthorPathWord(name: String): String? =
        authorPathCache[name.trim().lowercase()]?.takeIf(String::isNotBlank)

    fun getCachedThemePathWord(name: String): String? =
        themePathCache[name.trim().lowercase()]?.takeIf(String::isNotBlank)

    private fun cacheAuthorsAndThemes(authors: List<NamedPathDto>, themes: List<NamedPathDto>) {
        authors.forEach { a ->
            val key = a.name.trim().lowercase()
            if (key.isNotBlank() && a.pathWord.isNotBlank()) authorPathCache[key] = a.pathWord
        }
        themes.forEach { t ->
            val key = t.name.trim().lowercase()
            if (key.isNotBlank() && t.pathWord.isNotBlank()) themePathCache[key] = t.pathWord
        }
    }

    fun getCachedComicUuid(pathWord: String): String? =
        comicUuidCache[pathWord.trim().lowercase()]?.takeIf(String::isNotBlank)

    fun cacheComicUuid(pathWord: String, uuid: String) {
        val key = pathWord.trim().lowercase()
        if (key.isNotBlank() && uuid.isNotBlank()) {
            comicUuidCache[key] = uuid
        }
    }

    fun getCachedBookUuid(pathWord: String): String? =
        bookUuidCache[pathWord.trim().lowercase()]?.takeIf(String::isNotBlank)

    fun cacheBookUuid(pathWord: String, uuid: String) {
        val key = pathWord.trim().lowercase()
        if (key.isNotBlank() && uuid.isNotBlank()) {
            bookUuidCache[key] = uuid
        }
    }

    // ==================== System & Network ====================

    suspend fun getNetworkConfig(): NetworkConfigDto {
        val result = get(
            path = "/api/v3/system/network2",
            query = mapOf("platform" to "3"),
            serializer = NetworkConfigDto.serializer(),
        )
        val discovered = result.api.flatten().filter { it.isNotBlank() }
        if (discovered.isNotEmpty()) {
            lineManager.updateDiscoveredHosts(discovered)
        }
        return result
    }

    suspend fun getLatestAppVersion(): AppVersionDto = get(
        path = "/api/v3/system/appVersion/last",
        query = mapOf("platform" to "3"),
        serializer = AppVersionDto.serializer(),
    )

    // ==================== Home, Discovery & Comics ====================

    suspend fun getHomeIndex(): HomeIndexResultsDto {
        val primary = suspendRunCatching {
            get(
                path = "/api/v3/h5/homeIndex",
                serializer = HomeIndexResultsDto.serializer(),
            )
        }.getOrNull()
        if (primary != null && (primary.banners.isNotEmpty() || primary.recComics.list.isNotEmpty())) {
            cacheHomeUuids(primary)
            return primary
        }
        return get(
            path = "/api/v3/h5/homeIndex2",
            query = mapOf("platform" to "2"),
            extraHeaders = mapOf("platform" to "2"),
            serializer = HomeIndexResultsDto.serializer(),
        ).also(::cacheHomeUuids)
    }

    private fun cacheHomeUuids(home: HomeIndexResultsDto) {
        home.banners.forEach { it.comic?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.recComics.list.forEach { it.resolveComic()?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.rankDayComics.list.forEach { it.comic?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.rankWeekComics.list.forEach { it.comic?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.rankMonthComics.list.forEach { it.comic?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.hotComics.forEach { it.resolveComic()?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.newComics.forEach { it.resolveComic()?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
        home.finishComics.list.forEach { cacheComicUuid(it.pathWord, it.uuid) }
    }

    suspend fun getRecommendations(pos: Int = 3200102, limit: Int = 20, offset: Int = 0): PagedResults<ComicWrapperDto> =
        get(
            path = "/api/v3/recs",
            query = mapOf(
                "pos" to pos.toString(),
                "limit" to limit.toString(),
                "offset" to offset.toString(),
                "platform" to "3",
            ),
            serializer = PagedResults.serializer(ComicWrapperDto.serializer()),
        )

    suspend fun getRanks(
        dateType: String = "day",
        audienceType: String? = "male",
        type: Int = 1,
        limit: Int = 30,
        offset: Int = 0,
    ): PagedResults<RankItemDto> = get(
        path = "/api/v3/ranks",
        query = buildMap {
            put("date_type", dateType)
            if (!audienceType.isNullOrBlank() && type == 1) {
                put("audience_type", audienceType)
            }
            put("type", type.toString())
            put("limit", limit.toString())
            put("offset", offset.toString())
            put("platform", "3")
        },
        serializer = PagedResults.serializer(RankItemDto.serializer()),
    ).also { res ->
        res.list.forEach { item ->
            item.comic?.let { c -> cacheComicUuid(c.pathWord, c.uuid) }
            item.book?.let { b -> cacheBookUuid(b.pathWord, b.uuid) }
        }
    }

    suspend fun getNewestUpdates(limit: Int = 30, offset: Int = 0): PagedResults<ComicWrapperDto> = get(
        path = "/api/v3/update/newest",
        query = mapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "platform" to "3",
        ),
        serializer = PagedResults.serializer(ComicWrapperDto.serializer()),
    ).also { res ->
        res.list.forEach { it.resolveComic()?.let { c -> cacheComicUuid(c.pathWord, c.uuid) } }
    }

    suspend fun getComicFilterTags(type: Int = 1): FilterTagsResultsDto = get(
        path = "/api/v3/h5/filter/comic/tags",
        query = mapOf(
            "type" to type.toString(),
            "platform" to "3",
        ),
        serializer = FilterTagsResultsDto.serializer(),
    ).also { res ->
        cacheAuthorsAndThemes(emptyList(), res.theme)
    }

    suspend fun getComicThemes(limit: Int = 500, offset: Int = 0): PagedResults<NamedPathDto> = get(
        path = "/api/v3/theme/comic/count",
        query = mapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "platform" to "3",
        ),
        serializer = PagedResults.serializer(NamedPathDto.serializer()),
    ).also { res ->
        cacheAuthorsAndThemes(emptyList(), res.list)
    }

    /**
     * Fetches the complete CopyManga comic theme catalog (all ~72+ themes) from `/api/v3/theme/comic/count`,
     * paginating automatically if needed, and falling back to `/api/v3/h5/filter/comic/tags` only on error.
     */
    suspend fun getAllComicThemes(): List<NamedPathDto> {
        val all = mutableListOf<NamedPathDto>()
        val seen = HashSet<String>()
        var offset = 0
        val pageSize = 500
        var pages = 0
        val fetched = suspendRunCatching {
            while (pages < 10) {
                pages++
                val res = getComicThemes(limit = pageSize, offset = offset)
                if (res.list.isEmpty()) break
                var addedAny = false
                res.list.forEach { tag ->
                    val key = tag.pathWord.ifBlank { tag.name }
                    if (seen.add(key)) {
                        all += tag
                        addedAny = true
                    }
                }
                if (!addedAny || all.size >= res.total || res.list.size < pageSize) break
                offset += res.list.size
            }
            all
        }.getOrNull()
        if (!fetched.isNullOrEmpty()) return fetched
        return getComicFilterTags().theme
    }

    suspend fun getComics(
        limit: Int = 30,
        offset: Int = 0,
        ordering: String = "-datetime_updated",
        theme: String? = null,
        top: String? = null,
        author: String? = null,
        company: String? = null,
        parody: String? = null,
        freeType: Int? = null,
    ): PagedResults<ComicSummaryDto> {
        val query = linkedMapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "ordering" to ordering,
            "platform" to "3",
        )
        theme?.takeIf(String::isNotBlank)?.let { query["theme"] = it }
        top?.takeIf(String::isNotBlank)?.let { query["top"] = it }
        author?.takeIf(String::isNotBlank)?.let { query["author"] = it }
        company?.takeIf(String::isNotBlank)?.let { query["company"] = it }
        parody?.takeIf(String::isNotBlank)?.let { query["parody"] = it }
        freeType?.let { query["free_type"] = it.toString() }
        return get(
            path = "/api/v3/comics",
            query = query,
            serializer = PagedResults.serializer(ComicSummaryDto.serializer()),
        ).also { res ->
            res.list.forEach { cacheComicUuid(it.pathWord, it.uuid) }
        }
    }

    suspend fun searchComics(
        keyword: String,
        qType: String = "",
        limit: Int = 30,
        offset: Int = 0,
    ): PagedResults<ComicSummaryDto> {
        val query = linkedMapOf(
            "q" to keyword,
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "platform" to "3",
        )
        if (qType.isNotBlank()) query["q_type"] = qType
        return suspendRunCatching {
            get(
                path = "/api/v3/search/comic",
                query = query,
                serializer = PagedResults.serializer(ComicSummaryDto.serializer()),
            )
        }.getOrElse {
            get(
                path = "/api/kb/web/searchb/comics",
                query = query,
                serializer = PagedResults.serializer(ComicSummaryDto.serializer()),
            )
        }.also { res ->
            res.list.forEach { cacheComicUuid(it.pathWord, it.uuid) }
        }
    }

    suspend fun getTopics(type: Int = 1, limit: Int = 20, offset: Int = 0): PagedResults<TopicItemDto> = get(
        path = "/api/v3/topics",
        query = mapOf(
            "type" to type.toString(),
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "platform" to "3",
        ),
        serializer = PagedResults.serializer(TopicItemDto.serializer()),
    )

    suspend fun getTopicDetail(pathWord: String): TopicDetailResultsDto = get(
        path = "/api/v3/topic/$pathWord",
        query = mapOf("platform" to "3"),
        serializer = TopicDetailResultsDto.serializer(),
    )

    suspend fun getTopicContents(
        pathWord: String,
        limit: Int = 30,
        offset: Int = 0,
    ): PagedResults<ComicSummaryDto> = get(
        path = "/api/v3/topic/$pathWord/contents",
        query = mapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "platform" to "3",
        ),
        serializer = PagedResults.serializer(ComicSummaryDto.serializer()),
    ).also { res ->
        res.list.forEach { cacheComicUuid(it.pathWord, it.uuid) }
    }

    suspend fun getComicCloudQuery(pathWord: String): ComicCloudQueryResultsDto = get(
        path = "/api/v3/comic2/$pathWord/query",
        query = mapOf("platform" to "3"),
        serializer = ComicCloudQueryResultsDto.serializer(),
    )

    suspend fun getComicDetail(pathWord: String): ComicDetailResultsDto {
        val reqId = lineManager.getRequestId()
        val query = linkedMapOf(
            "in_mainland" to "true",
            "platform" to "3",
        )
        if (reqId.isNotBlank()) query["request_id"] = reqId
        return get(
            path = "/api/v3/comic2/$pathWord",
            query = query,
            serializer = ComicDetailResultsDto.serializer(),
        ).also { detail ->
            cacheComicUuid(pathWord, detail.comic.uuid)
            cacheComicUuid(detail.comic.pathWord, detail.comic.uuid)
            cacheAuthorsAndThemes(detail.comic.author, detail.comic.theme)
        }
    }

    suspend fun getComicChapters(
        pathWord: String,
        groupPathWord: String = "default",
        limit: Int = 100,
        offset: Int = 0,
    ): PagedResults<ChapterSummaryDto> {
        val reqId = lineManager.getRequestId()
        return get(
            path = "/api/v3/comic/$pathWord/group/$groupPathWord/chapters",
            query = buildMap {
                put("limit", limit.coerceAtMost(100).toString())
                put("offset", offset.toString())
                put("in_mainland", "true")
                put("platform", "3")
                if (reqId.isNotBlank()) put("request_id", reqId)
            },
            serializer = PagedResults.serializer(ChapterSummaryDto.serializer()),
        )
    }

    /**
     * Fetches every chapter page of a comic group until server `total` is reached.
     * The server caps each page at 100 items, so we page by actual offset rather than requested limit.
     */
    suspend fun getAllComicChapters(
        pathWord: String,
        groupPathWord: String = "default",
    ): List<ChapterSummaryDto> {
        val byUuid = LinkedHashMap<String, ChapterSummaryDto>()
        var offset = 0
        var pageGuard = 0
        while (pageGuard < 120) {
            coroutineContext.ensureActive()
            val page = runCatching {
                getComicChapters(
                    pathWord = pathWord,
                    groupPathWord = groupPathWord,
                    limit = ChapterFetchAllPolicy.PAGE_SIZE,
                    offset = offset,
                )
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                break
            }
            if (page.list.isEmpty()) break
            page.list.forEach { ch -> byUuid[ch.uuid] = ch }
            val next = ChapterFetchAllPolicy.nextOffset(
                accumulatedCount = byUuid.size,
                pageItemCount = page.list.size,
                serverTotal = page.total,
                currentOffset = offset,
            ) ?: break
            if (next <= offset) break
            offset = next
            pageGuard++
            if (page.total > 0 && byUuid.size >= page.total) break
            delay(120)
        }
        return byUuid.values.toList()
    }

    suspend fun getChapterContent(pathWord: String, chapterUuid: String): ChapterContentResultsDto {
        val reqId = lineManager.getRequestId()
        val chapter2Query = buildMap {
            put("in_mainland", "true")
            if (reqId.isNotBlank()) put("request_id", reqId)
            put("platform", "3")
        }
        val chapter2Result = suspendRunCatching {
            get(
                path = "/api/v3/comic/$pathWord/chapter2/$chapterUuid",
                query = chapter2Query,
                serializer = ChapterContentResultsDto.serializer(),
                failoverOnNotFound = false,
            )
        }
        val primary = chapter2Result.getOrNull()
        if (primary != null && primary.chapter.contents.isNotEmpty()) {
            return primary
        }

        // Fallback to /chapter/ which works across all mirror hosts (including api.manga2026.xyz & mapi.hotmangasg.com
        // where /chapter2/ returns 404 HTML when primary copy2026* hosts return 210 rate-limit/cooldown).
        val chapter1Query = buildMap {
            if (reqId.isNotBlank()) put("request_id", reqId)
            put("platform", "3")
        }
        return suspendRunCatching {
            get(
                path = "/api/v3/comic/$pathWord/chapter/$chapterUuid",
                query = chapter1Query,
                serializer = ChapterContentResultsDto.serializer(),
            )
        }.getOrElse { fallbackErr ->
            throw fallbackErr
        }
    }

    // ==================== Comments & Roasts (吐槽) ====================

    suspend fun getComicComments(
        comicId: String,
        replyId: Long? = null,
        ordering: String = "-datetime_created",
        limit: Int = 20,
        offset: Int = 0,
    ): PagedResults<CommentItemDto> {
        val query = linkedMapOf(
            "comic_id" to comicId,
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "ordering" to ordering,
            "_update" to "true",
        )
        if (replyId != null) {
            query["reply_id"] = replyId.toString()
        }
        return get(
            path = "/api/v3/comments",
            query = query,
            serializer = PagedResults.serializer(CommentItemDto.serializer()),
        )
    }

    suspend fun postComicComment(comicId: String, comment: String, replyId: Long? = null) {
        val body = buildMap {
            put("comic_id", comicId)
            put("comment", comment)
            if (replyId != null) put("reply_id", replyId.toString())
        }
        postForm("/api/v3/member/comment", body, JsonElement.serializer())
    }

    suspend fun reportComicComment(commentId: Long, reason: String) {
        postForm(
            "/api/v3/member/comment/report",
            mapOf("comment_id" to commentId.toString(), "reason" to reason),
            JsonElement.serializer(),
        )
    }

    suspend fun getChapterRoasts(chapterId: String, limit: Int = 30, offset: Int = 0): PagedResults<RoastItemDto> =
        get(
            path = "/api/v3/roasts",
            query = mapOf(
                "chapter_id" to chapterId,
                "limit" to limit.toString(),
                "offset" to offset.toString(),
            ),
            serializer = PagedResults.serializer(RoastItemDto.serializer()),
        )

    suspend fun postChapterRoast(chapterId: String, roast: String) {
        postForm(
            "/api/v3/member/roast",
            mapOf("chapter_id" to chapterId, "roast" to roast),
            JsonElement.serializer(),
        )
    }

    suspend fun reportChapterRoast(roastId: Long, reason: String) {
        postForm(
            "/api/v3/member/roast/report",
            mapOf("roast_id" to roastId.toString(), "reason" to reason),
            JsonElement.serializer(),
        )
    }

    // ==================== Light Novels (Books) ====================

    suspend fun getBooks(
        limit: Int = 30,
        offset: Int = 0,
        ordering: String = "-datetime_updated",
        theme: String? = null,
        author: String? = null,
        parody: String? = null,
    ): PagedResults<BookSummaryDto> {
        val query = linkedMapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "ordering" to ordering,
            "platform" to "3",
        )
        theme?.takeIf(String::isNotBlank)?.let { query["theme"] = it }
        author?.takeIf(String::isNotBlank)?.let { query["author"] = it }
        parody?.takeIf(String::isNotBlank)?.let { query["parody"] = it }
        return get(
            path = "/api/v3/books",
            query = query,
            serializer = PagedResults.serializer(BookSummaryDto.serializer()),
        ).also { res ->
            res.list.forEach { cacheBookUuid(it.pathWord, it.uuid) }
        }
    }

    suspend fun getBookThemes(limit: Int = 100, offset: Int = 0): PagedResults<NamedPathDto> = get(
        path = "/api/v3/theme/book/count",
        query = mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(NamedPathDto.serializer()),
    )

    suspend fun searchBooks(keyword: String, limit: Int = 30, offset: Int = 0): PagedResults<BookSummaryDto> = get(
        path = "/api/v3/search/books",
        query = mapOf("q" to keyword, "limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(BookSummaryDto.serializer()),
    )

    suspend fun getBookDetail(pathWord: String): BookDetailResultsDto = get(
        path = "/api/v3/book/$pathWord",
        query = mapOf("platform" to "3"),
        serializer = BookDetailResultsDto.serializer(),
    ).also { detail ->
        cacheBookUuid(pathWord, detail.book.uuid)
        cacheBookUuid(detail.book.pathWord, detail.book.uuid)
    }

    suspend fun getBookVolumes(pathWord: String): PagedResults<BookVolumeDto> = get(
        path = "/api/v3/book/$pathWord/volumes",
        query = mapOf("platform" to "3"),
        serializer = PagedResults.serializer(BookVolumeDto.serializer()),
    )

    suspend fun getBookVolumeDetail(pathWord: String, volumeId: String): BookVolumeDetailResultsDto = get(
        path = "/api/v3/book/$pathWord/volume/$volumeId",
        query = mapOf("platform" to "3"),
        serializer = BookVolumeDetailResultsDto.serializer(),
    )

    suspend fun fetchNovelText(txtUrl: String, preferredEncoding: String = "UTF-8"): String =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(txtUrl)
                .header("User-Agent", "COPY/${CopyMangaConstants.APP_VERSION}")
                .header("referer", "com.copymanga.app-${CopyMangaConstants.APP_VERSION}")
                .get()
                .build()
            rawClient.newCall(req).awaitResponse().use { resp ->
                if (!resp.isSuccessful) {
                    throw CopyMangaApiException(resp.code, "下载轻小说正文失败 (${resp.code})")
                }
                val contentLength = resp.body.contentLength()
                val maxBytes = 32L * 1024L * 1024L
                if (contentLength > maxBytes) {
                    throw CopyMangaApiException(-1, "轻小说文件过大 (${contentLength / (1024 * 1024)}MB)")
                }
                val bytes = resp.body.bytes()
                val charset = runCatching { Charset.forName(preferredEncoding) }.getOrDefault(Charsets.UTF_8)
                val decoded = String(bytes, charset)
                if (decoded.count { it == '\uFFFD' } > decoded.length / 20) {
                    runCatching { String(bytes, Charset.forName("GBK")) }.getOrDefault(decoded)
                } else {
                    decoded
                }
            }
        }

    suspend fun getBookComments(bookId: String, limit: Int = 20, offset: Int = 0): PagedResults<CommentItemDto> = get(
        path = "/api/v3/bookcomments",
        query = mapOf("book_id" to bookId, "limit" to limit.toString(), "offset" to offset.toString()),
        serializer = PagedResults.serializer(CommentItemDto.serializer()),
    )

    suspend fun postBookComment(bookId: String, comment: String, replyId: Long? = null) {
        val body = buildMap {
            put("book_id", bookId)
            put("comment", comment)
            if (replyId != null) put("reply_id", replyId.toString())
        }
        postForm("/api/v3/member/bookcomment", body, JsonElement.serializer())
    }

    // ==================== Cartoons (Anime) ====================

    suspend fun getCartoonIndex(): CartoonIndexResultsDto = get(
        path = "/api/v3/h5/cartoonIndex",
        query = mapOf("platform" to "3"),
        serializer = CartoonIndexResultsDto.serializer(),
    )

    suspend fun getCartoons(
        limit: Int = 30,
        offset: Int = 0,
        ordering: String = "-datetime_updated",
        theme: String? = null,
    ): PagedResults<CartoonSummaryDto> {
        val query = linkedMapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "ordering" to ordering,
            "platform" to "3",
        )
        theme?.takeIf(String::isNotBlank)?.let { query["theme"] = it }
        return get(
            path = "/api/v3/cartoons",
            query = query,
            serializer = PagedResults.serializer(CartoonSummaryDto.serializer()),
        )
    }

    suspend fun getCartoonThemes(limit: Int = 100, offset: Int = 0): PagedResults<NamedPathDto> = get(
        path = "/api/v3/theme/cartoon/count",
        query = mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(NamedPathDto.serializer()),
    )

    suspend fun searchCartoons(keyword: String, limit: Int = 30, offset: Int = 0): PagedResults<CartoonSummaryDto> =
        get(
            path = "/api/v3/search/cartoons",
            query = mapOf("q" to keyword, "limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
            serializer = PagedResults.serializer(CartoonSummaryDto.serializer()),
        )

    suspend fun getCartoonDetail(pathWord: String): CartoonDetailResultsDto = get(
        path = "/api/v3/cartoon/$pathWord",
        query = mapOf("platform" to "3"),
        serializer = CartoonDetailResultsDto.serializer(),
    )

    suspend fun getCartoonChapters(pathWord: String, limit: Int = 200, offset: Int = 0): PagedResults<CartoonChapterDto> =
        get(
            path = "/api/v3/cartoon/$pathWord/chapters",
            query = mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
            serializer = PagedResults.serializer(CartoonChapterDto.serializer()),
        )

    suspend fun getCartoonChapterPlay(pathWord: String, chapterUuid: String, linePathWord: String = ""): CartoonPlayResultsDto {
        val query = linkedMapOf("platform" to "3")
        if (linePathWord.isNotBlank()) query["line"] = linePathWord
        return get(
            path = "/api/v3/cartoon/$pathWord/chapter/$chapterUuid",
            query = query,
            serializer = CartoonPlayResultsDto.serializer(),
        )
    }

    // ==================== Portraits (Posts) & Rewards ====================

    suspend fun getPortraitIndex(): PortraitIndexResultsDto = get(
        path = "/api/v3/h5/postIndex",
        query = mapOf("platform" to "3"),
        serializer = PortraitIndexResultsDto.serializer(),
    )

    suspend fun getPortraits(
        limit: Int = 30,
        offset: Int = 0,
        ordering: String = "-datetime_created",
        tag: String? = null,
        mannequin: String? = null,
    ): PagedResults<PortraitSummaryDto> {
        val query = linkedMapOf(
            "limit" to limit.toString(),
            "offset" to offset.toString(),
            "ordering" to ordering,
            "platform" to "3",
        )
        tag?.takeIf(String::isNotBlank)?.let { query["tag"] = it }
        mannequin?.takeIf(String::isNotBlank)?.let { query["mannequin"] = it }
        return get(
            path = "/api/v3/posts",
            query = query,
            serializer = PagedResults.serializer(PortraitSummaryDto.serializer()),
        )
    }

    suspend fun getNewestPortraits(limit: Int = 30, offset: Int = 0): PagedResults<PortraitSummaryDto> = get(
        path = "/api/v3/update/post/newest",
        query = mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(PortraitSummaryDto.serializer()),
    )

    suspend fun getPortraitTags(limit: Int = 100, offset: Int = 0): PagedResults<NamedPathDto> = get(
        path = "/api/v3/tag/post/count",
        query = mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(NamedPathDto.serializer()),
    )

    suspend fun searchPortraits(keyword: String, limit: Int = 30, offset: Int = 0): PagedResults<PortraitSummaryDto> =
        get(
            path = "/api/v3/search/posts",
            query = mapOf("q" to keyword, "limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
            serializer = PagedResults.serializer(PortraitSummaryDto.serializer()),
        )

    suspend fun getPortraitDetail(pathWord: String): PortraitDetailResultsDto = get(
        path = "/api/v3/post/$pathWord",
        query = mapOf("platform" to "3"),
        serializer = PortraitDetailResultsDto.serializer(),
    )

    suspend fun getMannequinRewards(limit: Int = 30, offset: Int = 0): PagedResults<MannequinRewardDto> = get(
        path = "/api/v3/mannequin/rewards",
        query = mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(MannequinRewardDto.serializer()),
    )

    // ==================== Member Auth, Profile, Cloud Bookshelf & History ====================

    suspend fun login(username: String, password: String): LoginResultsDto {
        val salt = CopyMangaCrypto.generateSalt()
        val encodedPwd = CopyMangaCrypto.encodePassword(password, salt)
        val result = try {
            postForm(
                path = "/api/v3/login",
                form = mapOf(
                    "username" to username,
                    "password" to encodedPwd,
                    "salt" to salt.toString(),
                    "platform" to "3",
                ),
                serializer = LoginResultsDto.serializer(),
                retryOnIoError = true,
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            if (e is CopyMangaApiException && !isCooldownOrRiskControlError(e)) throw e
            // If CopyManga App hosts hit the 210 copyApp IP cooldown or dropped connection,
            // fall back to CopyManga's official web auth endpoints (`source=freeSite`),
            // which issue the exact same CopyManga user token without the copyApp cooldown.
            loginViaWebFallback(username, encodedPwd, salt)
        }
        if (result.token.isNotBlank()) {
            preferences.token().set(result.token)
            preferences.userId().set(result.userId)
            preferences.username().set(result.username.ifBlank { username })
            preferences.nickname().set(result.nickname.ifBlank { result.username.ifBlank { username } })
            preferences.avatar().set(result.avatar)
            preferences.isVip().set(result.isVip)
            preferences.ticketCount().set(result.ticket)
        }
        return result
    }

    /**
     * Login using an existing CopyManga Token.
     *
     * Normalizes pasted input, verifies via `/api/v3/member/info` (interceptor attaches `authorization: Token ...`),
     * persists profile fields on success, and on ANY failure rolls back the previous local session snapshot.
     * NEVER calls `/api/v3/logout` so a valid token belonging to another device/web session is never invalidated.
     */
    suspend fun loginWithToken(rawToken: String): MemberInfoDto {
        val normalized = TokenAuthUtils.normalizeTokenInput(rawToken)
        TokenAuthUtils.validateToken(normalized)?.let { message ->
            throw CopyMangaApiException(-1, message)
        }

        val currentToken = preferences.token().get().trim()
        if (currentToken == normalized && currentToken.isNotEmpty()) {
            try {
                return getMemberInfo()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val code = (e as? CopyMangaApiException)?.code
                throw CopyMangaApiException(code ?: -1, TokenAuthUtils.mapTokenLoginError(code, e.message))
            }
        }

        val oldToken = preferences.token().get()
        val oldUserId = preferences.userId().get()
        val oldUsername = preferences.username().get()
        val oldNickname = preferences.nickname().get()
        val oldAvatar = preferences.avatar().get()
        val oldIsVip = preferences.isVip().get()
        val oldVipInfo = preferences.vipInfo().get()
        val oldTicketCount = preferences.ticketCount().get()

        fun restoreSnapshot() {
            if (oldToken.isBlank()) preferences.token().delete() else preferences.token().set(oldToken)
            if (oldUserId.isBlank()) preferences.userId().delete() else preferences.userId().set(oldUserId)
            if (oldUsername.isBlank()) preferences.username().delete() else preferences.username().set(oldUsername)
            if (oldNickname.isBlank()) preferences.nickname().delete() else preferences.nickname().set(oldNickname)
            if (oldAvatar.isBlank()) preferences.avatar().delete() else preferences.avatar().set(oldAvatar)
            preferences.isVip().set(oldIsVip)
            if (oldVipInfo.isBlank()) preferences.vipInfo().delete() else preferences.vipInfo().set(oldVipInfo)
            if (oldTicketCount.isBlank()) preferences.ticketCount().delete() else preferences.ticketCount().set(oldTicketCount)
        }

        preferences.token().set(normalized)
        var customMessage: String? = null
        try {
            val info = getMemberInfo()
            if (info.userId.isBlank() && info.username.isBlank() && info.nickname.isBlank()) {
                customMessage = "Token 验证未返回有效账号信息，请确认 Token 属于当前 API 线路"
                throw CopyMangaApiException(-1, customMessage)
            }
            return info
        } catch (ce: CancellationException) {
            restoreSnapshot()
            throw ce
        } catch (e: Exception) {
            restoreSnapshot()
            val code = (e as? CopyMangaApiException)?.code
            val message = customMessage ?: TokenAuthUtils.mapTokenLoginError(code, e.message)
            throw CopyMangaApiException(code ?: -1, message)
        }
    }

    private suspend fun loginViaWebFallback(
        username: String,
        encodedPwd: String,
        salt: Int,
    ): LoginResultsDto = withContext(Dispatchers.IO) {
        val webHosts = listOf(
            CopyMangaConstants.WEB_AUTH_HOST,
            "https://api.mangacopy.com",
            "https://mapi.copy20.com",
        )
        var lastError: Throwable? = null
        for (host in webHosts) {
            coroutineContext.ensureActive()
            try {
                val formBody = FormBody.Builder()
                    .add("username", username)
                    .add("password", encodedPwd)
                    .add("salt", salt.toString())
                    .add("platform", "2")
                    .add("source", "freeSite")
                    .add("version", "2026.01.01")
                    .build()
                val req = Request.Builder()
                    .url("$host/api/v3/login")
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36",
                    )
                    .header("Accept", "application/json")
                    .header("platform", "2")
                    .header("source", "freeSite")
                    .header("Referer", "${CopyMangaConstants.WEB_AUTH_HOST}/")
                    .header("Origin", CopyMangaConstants.WEB_AUTH_HOST)
                    .post(formBody)
                    .build()
                apiClient.newCall(req).awaitResponse().use { response ->
                    val rawBody = response.body.string()
                    val trimmed = rawBody.trimStart()
                    if (!response.isSuccessful && (trimmed.isBlank() || trimmed.startsWith("<"))) {
                        lastError = CopyMangaApiException(response.code, "登录失败 (HTTP ${response.code})")
                        return@use
                    }
                    val parsedEnvelope = runCatching {
                        json.decodeFromString(ApiResponse.serializer(LoginResultsDto.serializer()), rawBody)
                    }.getOrNull()
                    if (parsedEnvelope != null) {
                        if (parsedEnvelope.code == 200 && parsedEnvelope.results != null) {
                            return@withContext parsedEnvelope.results
                        }
                        if (parsedEnvelope.code != 200 && parsedEnvelope.message.isNotBlank()) {
                            val apiErr = CopyMangaApiException(parsedEnvelope.code, parsedEnvelope.message)
                            if (!isCooldownOrRiskControlError(apiErr)) throw apiErr
                            lastError = apiErr
                            return@use
                        }
                    }
                    val rootObj = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
                    val detail = rootObj?.get("detail")?.jsonPrimitive?.contentOrNull
                    if (!detail.isNullOrBlank()) {
                        val apiErr = CopyMangaApiException(response.code, detail)
                        if (!isCooldownOrRiskControlError(apiErr)) throw apiErr
                        lastError = apiErr
                        return@use
                    }
                    val flatResult = runCatching {
                        json.decodeFromString(LoginResultsDto.serializer(), rawBody)
                    }.getOrNull()
                    if (flatResult != null && flatResult.token.isNotBlank()) {
                        return@withContext flatResult
                    }
                    lastError = CopyMangaApiException(response.code, "登录失败，请检查账号密码或切换代理节点重试")
                }
            } catch (e: CopyMangaApiException) {
                if (!isCooldownOrRiskControlError(e)) throw e
                lastError = e
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: CopyMangaApiException(-1, "网络连接失败，请切换代理节点重试")
    }

    suspend fun register(username: String, password: String, inviteCode: String = ""): LoginResultsDto {
        val salt = CopyMangaCrypto.generateSalt()
        val encodedPwd = CopyMangaCrypto.encodePassword(password, salt)
        val body = buildMap {
            put("username", username)
            put("password", encodedPwd)
            put("salt", salt.toString())
            put("platform", "3")
            if (inviteCode.isNotBlank()) put("invite", inviteCode)
        }
        return postForm("/api/v3/register", body, LoginResultsDto.serializer())
    }

    suspend fun logout() {
        suspendRunCatching {
            postForm("/api/v3/logout", emptyMap(), JsonElement.serializer(), retryOnIoError = true)
        }
        preferences.clearSession()
    }

    suspend fun getMemberInfo(): MemberInfoDto {
        val info = get("/api/v3/member/info", serializer = MemberInfoDto.serializer())
        preferences.userId().set(info.userId)
        preferences.username().set(info.username)
        preferences.nickname().set(info.nickname.ifBlank { info.username })
        preferences.avatar().set(info.avatar)
        preferences.isVip().set(info.isVip)
        preferences.ticketCount().set(info.ticket)
        val vipSummary = listOfNotNull(
            info.comicVipEnd?.takeIf(String::isNotBlank)?.let { "漫画VIP至 $it" },
            info.cartoonVipEnd?.takeIf(String::isNotBlank)?.let { "动画VIP至 $it" },
            info.postVipEnd?.takeIf(String::isNotBlank)?.let { "写真VIP至 $it" },
        ).joinToString(" · ")
        preferences.vipInfo().set(vipSummary)
        return info
    }

    suspend fun updateProfile(nickname: String, avatarPath: String? = null) {
        val body = buildMap {
            put("nickname", nickname)
            if (!avatarPath.isNullOrBlank()) put("avatar", avatarPath)
        }
        postForm("/api/v3/member/update/infon", body, JsonElement.serializer(), retryOnIoError = true)
        preferences.nickname().set(nickname)
    }

    suspend fun uploadImage(bytes: ByteArray, fileName: String = "avatar.jpg", mimeType: String = "image/jpeg"): UploadImageResultsDto =
        withContext(Dispatchers.IO) {
            var lastError: Throwable? = null
            val candidates = resolveCandidateHosts("/api/v3/upload/image/")
            for (candidate in candidates) {
                coroutineContext.ensureActive()
                val url = "$candidate/api/v3/upload/image/".toHttpUrlOrNull() ?: continue
                try {
                    val multipart = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("file", fileName, bytes.toRequestBody(mimeType.toMediaType()))
                        .build()
                    val req = Request.Builder()
                        .url(url)
                        .post(multipart)
                        .build()
                    return@withContext executeAndParse(req, UploadImageResultsDto.serializer())
                } catch (e: CopyMangaApiException) {
                    if (e.code == 401) throw e
                    if (e.code == 210) {
                        if (!isCooldownOrRiskControlError(e)) throw e
                        preferences.rotateDeviceFingerprint()
                        lastError = e
                        continue
                    }
                    if (isNonRetryableClientError(e.code)) throw e
                    lastError = e
                } catch (e: IOException) {
                    if (!isPreSendConnectionFailure(e)) throw e
                    lastError = e
                }
            }
            throw lastError ?: CopyMangaApiException(-1, "上传图片失败，请切换线路重试")
        }

    // Cloud Collects
    suspend fun collectComic(comicId: String, isCollect: Boolean) {
        postForm(
            "/api/v3/member/collect/comic",
            mapOf("comic_id" to comicId, "is_collect" to if (isCollect) "1" else "0", "is_free" to "1"),
            JsonElement.serializer(),
            retryOnIoError = true,
        )
    }

    suspend fun collectBook(bookId: String, isCollect: Boolean) {
        postForm(
            "/api/v3/member/collect/book",
            mapOf("book_id" to bookId, "is_collect" to if (isCollect) "1" else "0"),
            JsonElement.serializer(),
            retryOnIoError = true,
        )
    }

    suspend fun collectCartoon(cartoonId: String, isCollect: Boolean) {
        postForm(
            "/api/v3/member/collect/cartoon",
            mapOf("cartoon_id" to cartoonId, "is_collect" to if (isCollect) "1" else "0"),
            JsonElement.serializer(),
            retryOnIoError = true,
        )
    }

    suspend fun collectPost(postId: String, isCollect: Boolean) {
        postForm(
            "/api/v3/member/collect/post",
            mapOf("post_id" to postId, "is_collect" to if (isCollect) "1" else "0"),
            JsonElement.serializer(),
            retryOnIoError = true,
        )
    }

    suspend fun getCollectedComics(ordering: String = "-datetime_updated", limit: Int = 50, offset: Int = 0): PagedResults<CollectComicItemDto> =
        get(
            "/api/v3/member/collect/comics",
            mapOf("ordering" to ordering, "limit" to limit.toString(), "offset" to offset.toString(), "free_type" to "1"),
            serializer = PagedResults.serializer(CollectComicItemDto.serializer()),
        )

    suspend fun getCollectedBooks(ordering: String = "-datetime_updated", limit: Int = 50, offset: Int = 0): PagedResults<CollectBookItemDto> =
        get(
            "/api/v3/member/collect/books",
            mapOf("ordering" to ordering, "limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(CollectBookItemDto.serializer()),
        )

    suspend fun getCollectedCartoons(ordering: String = "-datetime_updated", limit: Int = 50, offset: Int = 0): PagedResults<CollectCartoonItemDto> =
        get(
            "/api/v3/member/collect/cartoons",
            mapOf("ordering" to ordering, "limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(CollectCartoonItemDto.serializer()),
        )

    suspend fun getCollectedPosts(limit: Int = 50, offset: Int = 0): PagedResults<CollectPostItemDto> =
        get(
            "/api/v3/member/collect/posts",
            mapOf("limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(CollectPostItemDto.serializer()),
        )

    suspend fun deleteCollects(ids: List<Long>) {
        if (ids.isEmpty()) return
        postForm(
            "/api/v3/member/collects/delete",
            mapOf("ids" to ids.joinToString(",")),
            JsonElement.serializer(),
            retryOnIoError = true,
        )
    }

    // Cloud Browse History
    suspend fun getBrowseComics(limit: Int = 50, offset: Int = 0): PagedResults<BrowseComicItemDto> =
        get(
            "/api/v3/member/browse/comics",
            mapOf("limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(BrowseComicItemDto.serializer()),
        )

    suspend fun getBrowseBooks(limit: Int = 50, offset: Int = 0): PagedResults<BrowseBookItemDto> =
        get(
            "/api/v3/member/browse/books",
            mapOf("limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(BrowseBookItemDto.serializer()),
        )

    suspend fun getBrowseCartoons(limit: Int = 50, offset: Int = 0): PagedResults<BrowseCartoonItemDto> =
        get(
            "/api/v3/member/browse/cartoons",
            mapOf("limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(BrowseCartoonItemDto.serializer()),
        )

    suspend fun getBrowsePosts(limit: Int = 50, offset: Int = 0): PagedResults<BrowsePostItemDto> =
        get(
            "/api/v3/member/browse/posts",
            mapOf("limit" to limit.toString(), "offset" to offset.toString()),
            serializer = PagedResults.serializer(BrowsePostItemDto.serializer()),
        )

    // Feedback, Games, Goods & Orders (Ad-free, read-only / link-out)
    suspend fun getFeedbacks(limit: Int = 30, offset: Int = 0): PagedResults<FeedbackItemDto> = get(
        "/api/v3/member/feedbacks",
        mapOf("limit" to limit.toString(), "offset" to offset.toString()),
        serializer = PagedResults.serializer(FeedbackItemDto.serializer()),
    )

    suspend fun submitFeedback(type: Int, content: String) {
        postForm(
            "/api/v3/member/feedback",
            mapOf("type" to type.toString(), "content" to content),
            JsonElement.serializer(),
        )
    }

    suspend fun getGames(limit: Int = 30, offset: Int = 0): PagedResults<GameItemDto> = get(
        "/api/v3/games",
        mapOf("limit" to limit.toString(), "offset" to offset.toString(), "platform" to "3"),
        serializer = PagedResults.serializer(GameItemDto.serializer()),
    )

    suspend fun getGoods(): GoodsResultsDto = get(
        "/api/v3/goods",
        mapOf("platform" to "3"),
        serializer = GoodsResultsDto.serializer(),
    )

    suspend fun getOrders(limit: Int = 30, offset: Int = 0): PagedResults<OrderItemDto> = get(
        "/api/v3/member/orders",
        mapOf("limit" to limit.toString(), "offset" to offset.toString()),
        serializer = PagedResults.serializer(OrderItemDto.serializer()),
    )

    // ==================== Internal HTTP Execution with Failover ====================

    private fun requiresCopyMangaAccountHost(path: String): Boolean =
        path == "/api/v3/login" ||
            path == "/api/v3/register" ||
            path == "/api/v3/logout" ||
            path.startsWith("/api/v3/member/")

    private fun resolveCandidateHosts(path: String): List<String> {
        val activeHost = lineManager.getActiveApiHost()
        val allHosts = (listOf(activeHost) + lineManager.getAllCandidateHosts()).distinct()
        return if (requiresCopyMangaAccountHost(path)) {
            (allHosts + CopyMangaConstants.COPYMANGA_ACCOUNT_HOSTS)
                .distinct()
                .filterNot { CopyMangaConstants.isHotMangaMirrorHost(it) }
                .take(6)
        } else {
            allHosts.take(7)
        }
    }

    private fun isNonRetryableClientError(code: Int, allowFailoverOn404: Boolean = false): Boolean {
        if (code == 401 || code == 400 || code == 403 || code == 422) return true
        if (code == 404 && !allowFailoverOn404) return true
        return false
    }

    private fun persistHealthyHostIfNeeded(candidate: String, initialHost: String) {
        if (
            !candidate.equals(initialHost, ignoreCase = true) &&
            preferences.customApiHost().get().isBlank() &&
            !CopyMangaConstants.isHotMangaMirrorHost(candidate)
        ) {
            preferences.apiHost().set(candidate)
        }
    }

    private suspend fun <T> get(
        path: String,
        query: Map<String, String> = emptyMap(),
        extraHeaders: Map<String, String> = emptyMap(),
        serializer: KSerializer<T>,
        failoverOnNotFound: Boolean = false,
    ): T = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        val host = lineManager.getActiveApiHost()
        val candidates = resolveCandidateHosts(path)

        for (candidate in candidates) {
            coroutineContext.ensureActive()
            val baseHttpUrl = "$candidate$path".toHttpUrlOrNull() ?: continue
            try {
                val urlBuilder = baseHttpUrl.newBuilder()
                query.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
                val reqBuilder = Request.Builder().url(urlBuilder.build()).get()
                extraHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }
                val result = executeAndParse(reqBuilder.build(), serializer)
                persistHealthyHostIfNeeded(candidate, host)
                return@withContext result
            } catch (e: CopyMangaApiException) {
                if (e.code == 401) throw e
                if (e.code == 210) {
                    if (!isCooldownOrRiskControlError(e)) throw e
                    preferences.rotateDeviceFingerprint()
                    lastError = e
                    continue
                }
                if (isNonRetryableClientError(e.code, allowFailoverOn404 = failoverOnNotFound)) {
                    throw e
                }
                lastError = e
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: CopyMangaApiException(-1, "网络连接失败，请切换线路重试")
    }

    private fun isCooldownOrRiskControlError(e: CopyMangaApiException): Boolean {
        if (e.code != 210) return false
        val msg = e.message
        return msg.contains("正版") ||
            msg.contains("更新") ||
            msg.contains("APP", ignoreCase = true) ||
            msg.contains("破解") ||
            msg.contains("1小時") ||
            msg.contains("1小时") ||
            msg.contains("限制") ||
            msg.contains("频繁") ||
            msg.contains("頻繁") ||
            msg.contains("繁忙")
    }

    private suspend fun <T> postForm(
        path: String,
        form: Map<String, String>,
        serializer: KSerializer<T>,
        retryOnIoError: Boolean = false,
    ): T = withContext(Dispatchers.IO) {
        var lastError: Throwable? = null
        val host = lineManager.getActiveApiHost()
        val candidates = resolveCandidateHosts(path)

        for (candidate in candidates) {
            coroutineContext.ensureActive()
            val targetUrl = "$candidate$path".toHttpUrlOrNull() ?: continue
            try {
                val bodyBuilder = FormBody.Builder()
                form.forEach { (k, v) -> bodyBuilder.add(k, v) }
                val req = Request.Builder()
                    .url(targetUrl)
                    .post(bodyBuilder.build())
                    .build()
                val result = executeAndParse(req, serializer)
                persistHealthyHostIfNeeded(candidate, host)
                return@withContext result
            } catch (e: CopyMangaApiException) {
                if (e.code == 401) throw e
                if (e.code == 210) {
                    if (!isCooldownOrRiskControlError(e)) throw e
                    preferences.rotateDeviceFingerprint()
                    lastError = e
                    continue
                }
                if (isNonRetryableClientError(e.code)) throw e
                lastError = e
            } catch (e: IOException) {
                if (!retryOnIoError && !isPreSendConnectionFailure(e)) {
                    throw e
                }
                if (lastError !is CopyMangaApiException) {
                    lastError = e
                }
            }
        }
        throw lastError ?: CopyMangaApiException(-1, "网络连接失败，请切换线路重试")
    }

    private suspend fun <T> executeAndParse(request: Request, serializer: KSerializer<T>): T {
        apiClient.newCall(request).awaitResponse().use { response ->
            val rawBody = response.body.string()
            if (response.code == 401) {
                throw CopyMangaApiException(401, "请先登录拷贝漫画账号")
            }
            if (!response.isSuccessful && (rawBody.isBlank() || rawBody.trimStart().startsWith("<"))) {
                throw CopyMangaApiException(response.code, "HTTP ${response.code}")
            }
            val envelope = runCatching {
                json.decodeFromString(ApiResponse.serializer(serializer), rawBody)
            }.getOrElse { parseErr ->
                // Check if API returned an error envelope with string/null results
                val errEnvelope = runCatching {
                    json.decodeFromString(ApiResponse.serializer(JsonElement.serializer()), rawBody)
                }.getOrNull()
                if (errEnvelope != null && errEnvelope.code != 200) {
                    throw CopyMangaApiException(errEnvelope.code, errEnvelope.message.ifBlank { "请求失败" })
                }
                throw CopyMangaApiException(response.code, "数据解析失败: ${parseErr.message}")
            }

            if (envelope.code != 200) {
                throw CopyMangaApiException(envelope.code, envelope.message.ifBlank { "请求失败" })
            }
            return envelope.results
                ?: throw CopyMangaApiException(200, "接口返回空数据，请尝试切换线路或稍后重试")
        }
    }
}

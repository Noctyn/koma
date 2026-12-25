package app.copymanga.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HomeIndexResultsDto(
    val banners: List<BannerDto> = emptyList(),
    val topics: PagedResults<TopicItemDto> = PagedResults(),
    val topicsList: PagedResults<TopicItemDto> = PagedResults(),
    val recComics: PagedResults<ComicWrapperDto> = PagedResults(),
    val rankDayComics: PagedResults<RankItemDto> = PagedResults(),
    val rankWeekComics: PagedResults<RankItemDto> = PagedResults(),
    val rankMonthComics: PagedResults<RankItemDto> = PagedResults(),
    val hotComics: List<ComicWrapperDto> = emptyList(),
    val newComics: List<ComicWrapperDto> = emptyList(),
    val finishComics: PagedResults<ComicSummaryDto> = PagedResults(),
)

@Serializable
data class BannerDto(
    val type: Int = 0,
    val cover: String = "",
    val brief: String = "",
    @SerialName("out_uuid") val outUuid: String = "",
    val comic: ComicSummaryDto? = null,
)

@Serializable
data class TopicItemDto(
    val title: String = "",
    val cover: String = "",
    val period: String = "",
    val journal: String = "",
    val type: Int = 1,
    val brief: String = "",
    @SerialName("path_word") val pathWord: String = "",
    @SerialName("datetime_created") val datetimeCreated: String = "",
)

@Serializable
data class TopicDetailResultsDto(
    val title: String = "",
    val cover: String = "",
    val brief: String = "",
    val period: String = "",
    val journal: String = "",
    val intro: String = "",
    val type: Int = 1,
    val series: NamedPathDto? = null,
    @SerialName("path_word") val pathWord: String = "",
    @SerialName("datetime_created") val datetimeCreated: String = "",
    val comics: List<ComicSummaryDto> = emptyList(),
    val list: List<ComicSummaryDto> = emptyList(),
)

@Serializable
data class ComicWrapperDto(
    val type: Int = 0,
    val comic: ComicSummaryDto? = null,
    @SerialName("datetime_created") val datetimeCreated: String = "",
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    @Serializable(with = NamedPathListSerializer::class)
    val author: List<NamedPathDto> = emptyList(),
    val popular: Long = 0,
) {
    fun resolveComic(): ComicSummaryDto? = comic?.let { c ->
        if (c.lastChapterName.isNullOrBlank() && name.isNotBlank() && name != c.name) {
            c.copy(
                lastChapterName = name,
                datetimeUpdated = c.datetimeUpdated ?: datetimeCreated.takeIf(String::isNotBlank),
            )
        } else {
            c
        }
    } ?: if (pathWord.isNotBlank()) {
        ComicSummaryDto(
            name = name,
            pathWord = pathWord,
            cover = cover,
            author = author,
            popular = popular,
            datetimeUpdated = datetimeCreated.takeIf(String::isNotBlank),
        )
    } else {
        null
    }
}

@Serializable
data class RankItemDto(
    val sort: Int = 0,
    @SerialName("sort_last") val sortLast: Int = 0,
    @SerialName("rise_sort") val riseSort: Int = 0,
    @SerialName("rise_num") val riseNum: Long = 0,
    @SerialName("date_type") val dateType: Int = 1,
    val popular: Long = 0,
    val comic: ComicSummaryDto? = null,
    val book: BookSummaryDto? = null,
)

@Serializable
data class ComicSummaryDto(
    val uuid: String = "",
    val name: String = "",
    val alias: String? = null,
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    @Serializable(with = NamedPathListSerializer::class)
    val author: List<NamedPathDto> = emptyList(),
    @SerialName("author_alias") val authorAlias: String? = null,
    @Serializable(with = NamedPathListSerializer::class)
    val theme: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val parodies: List<NamedPathDto> = emptyList(),
    val status: DisplayValueDto? = null,
    val region: DisplayValueDto? = null,
    @SerialName("free_type") val freeType: DisplayValueDto? = null,
    @SerialName("datetime_updated") val datetimeUpdated: String? = null,
    @SerialName("last_chapter_name") val lastChapterName: String? = null,
    @SerialName("last_chapter_id") val lastChapterId: String? = null,
    val popular: Long = 0,
) {
    fun displayAuthor(): String = author
        .map { it.name.trim() }
        .filter { it.isNotBlank() }
        .joinToString(" / ")
        .ifBlank { authorAlias?.trim().orEmpty() }
}

@Serializable
data class ComicCloudBrowseDto(
    @SerialName("comic_uuid") val comicUuid: String = "",
    @SerialName("comic_id") val comicId: String = "",
    @SerialName("path_word") val pathWord: String = "",
    @SerialName("chapter_uuid") val chapterUuid: String = "",
    @SerialName("chapter_id") val chapterId: String = "",
    @SerialName("chapter_name") val chapterName: String = "",
)

@Serializable
data class ComicCloudQueryResultsDto(
    val browse: ComicCloudBrowseDto? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    val collect: Int? = null,
    @SerialName("is_lock") val isLock: Boolean = false,
    @SerialName("is_login") val isLogin: Boolean = false,
    @SerialName("is_vip") val isVip: Boolean = false,
)

@Serializable
data class LastChapterRefDto(
    val uuid: String = "",
    val name: String = "",
)

@Serializable
data class ComicDetailResultsDto(
    @SerialName("is_banned") val isBanned: Boolean = false,
    @SerialName("is_lock") val isLock: Boolean = false,
    @SerialName("is_login") val isLogin: Boolean = false,
    @SerialName("is_vip") val isVip: Boolean = false,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    val collect: Int? = null,
    val popular: Long = 0,
    val comic: ComicDetailDto = ComicDetailDto(),
    val groups: Map<String, GroupMetaDto> = emptyMap(),
)

@Serializable
data class ComicDetailDto(
    val uuid: String = "",
    val name: String = "",
    val alias: String? = null,
    @SerialName("path_word") val pathWord: String = "",
    @SerialName("close_comment") val closeComment: Boolean = false,
    @SerialName("close_roast") val closeRoast: Boolean = false,
    val cover: String = "",
    val brief: String = "",
    val popular: Long = 0,
    @SerialName("datetime_updated") val datetimeUpdated: String? = null,
    val status: DisplayValueDto? = null,
    val region: DisplayValueDto? = null,
    @SerialName("free_type") val freeType: DisplayValueDto? = null,
    val restrict: DisplayValueDto? = null,
    val reclass: DisplayValueDto? = null,
    @Serializable(with = NamedPathListSerializer::class)
    val author: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val theme: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val parodies: List<NamedPathDto> = emptyList(),
    val company: NamedPathDto? = null,
    @SerialName("last_chapter") val lastChapter: LastChapterRefDto? = null,
)

@Serializable
data class GroupMetaDto(
    @SerialName("path_word") val pathWord: String = "default",
    val count: Int = 0,
    val name: String = "默认",
)

@Serializable
data class ChapterSummaryDto(
    val index: Int = 0,
    val uuid: String = "",
    val count: Int = 0,
    val ordered: Double = 0.0,
    val size: Int = 0,
    val name: String = "",
    @SerialName("comic_id") val comicId: String = "",
    @SerialName("comic_path_word") val comicPathWord: String = "",
    @SerialName("group_id") val groupId: String? = null,
    @SerialName("group_path_word") val groupPathWord: String = "default",
    val type: Int = 1,
    @SerialName("img_type") val imgType: Int = 1,
    @SerialName("datetime_created") val datetimeCreated: String = "",
    val prev: String? = null,
    val next: String? = null,
)

@Serializable
data class ChapterContentResultsDto(
    @SerialName("show_app") val showApp: Boolean = false,
    @SerialName("is_lock") val isLock: Boolean = false,
    @SerialName("is_login") val isLogin: Boolean = false,
    @SerialName("is_vip") val isVip: Boolean = false,
    val comic: ComicSummaryDto? = null,
    val chapter: ChapterContentDto = ChapterContentDto(),
)

@Serializable
data class ChapterContentDto(
    val index: Int = 0,
    val uuid: String = "",
    val count: Int = 0,
    val ordered: Double = 0.0,
    val size: Int = 0,
    val name: String = "",
    @SerialName("comic_id") val comicId: String = "",
    @SerialName("comic_path_word") val comicPathWord: String = "",
    @SerialName("group_path_word") val groupPathWord: String = "default",
    @SerialName("img_type") val imgType: Int = 1,
    @SerialName("datetime_created") val datetimeCreated: String = "",
    val prev: String? = null,
    val next: String? = null,
    val contents: List<ChapterImageDto> = emptyList(),
    val words: List<Int> = emptyList(),
    @SerialName("is_long") val isLong: Boolean = false,
)

@Serializable
data class ChapterImageDto(
    val url: String = "",
)

@Serializable
data class CommentItemDto(
    val id: Long = 0,
    @SerialName("create_at") val createAt: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    val comment: String = "",
    val count: Int = 0,
    @SerialName("parent_id") val parentId: Long? = null,
    @SerialName("parent_user_id") val parentUserId: String? = null,
    @SerialName("parent_user_name") val parentUserName: String? = null,
)

@Serializable
data class RoastItemDto(
    val id: Long = 0,
    @SerialName("create_at") val createAt: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    val comment: String = "",
    val count: Int = 0,
)

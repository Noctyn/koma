package app.copymanga.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BookSummaryDto(
    val uuid: String = "",
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    @Serializable(with = NamedPathListSerializer::class)
    val author: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val theme: List<NamedPathDto> = emptyList(),
    val status: DisplayValueDto? = null,
    val region: DisplayValueDto? = null,
    val brief: String = "",
    val popular: Long = 0,
    @SerialName("datetime_updated") val datetimeUpdated: String? = null,
    @SerialName("last_chapter_name") val lastChapterName: String? = null,
)

@Serializable
data class BookDetailResultsDto(
    @SerialName("is_lock") val isLock: Boolean = false,
    @SerialName("is_login") val isLogin: Boolean = false,
    @SerialName("is_vip") val isVip: Boolean = false,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    val collect: Int? = null,
    val popular: Long = 0,
    val book: BookDetailDto = BookDetailDto(),
)

@Serializable
data class BookDetailDto(
    val uuid: String = "",
    val name: String = "",
    val alias: String? = null,
    @SerialName("path_word") val pathWord: String = "",
    @SerialName("close_comment") val closeComment: Boolean = false,
    val cover: String = "",
    val brief: String = "",
    val popular: Long = 0,
    @SerialName("datetime_updated") val datetimeUpdated: String? = null,
    val status: DisplayValueDto? = null,
    val region: DisplayValueDto? = null,
    @Serializable(with = NamedPathListSerializer::class)
    val author: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val theme: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val parodies: List<NamedPathDto> = emptyList(),
    @SerialName("last_chapter") val lastChapter: LastChapterRefDto? = null,
)

@Serializable
data class BookVolumeDto(
    val index: Int = 0,
    val id: String = "",
    val count: Int = 0,
    val sort: Int = 0,
    val name: String = "",
    @SerialName("book_id") val bookId: String = "",
    @SerialName("book_path_word") val bookPathWord: String = "",
    val prev: String? = null,
    val next: String? = null,
    @SerialName("txt_addr") val txtAddr: String = "",
    @SerialName("txt_encoding") val txtEncoding: String = "UTF-8",
    val contents: List<BookVolumeChapterMarkerDto> = emptyList(),
)

@Serializable
data class BookVolumeChapterMarkerDto(
    val name: String = "",
    val id: String = "",
    @SerialName("content_type") val contentType: Int = 1,
    val content: String? = null,
    @SerialName("start_lines") val startLines: Int = 0,
    @SerialName("end_lines") val endLines: Int = 0,
)

@Serializable
data class BookVolumeDetailResultsDto(
    val book: BookSummaryDto? = null,
    val volume: BookVolumeDto = BookVolumeDto(),
)

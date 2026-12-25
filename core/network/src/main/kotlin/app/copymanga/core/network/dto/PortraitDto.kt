package app.copymanga.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PortraitIndexResultsDto(
    val banners: List<BannerDto> = emptyList(),
    val rankWeekPosts: PagedResults<PortraitRankItemDto> = PagedResults(),
    val rankMonthPosts: PagedResults<PortraitRankItemDto> = PagedResults(),
    val newPosts: List<PortraitWrapperDto> = emptyList(),
)

@Serializable
data class PortraitWrapperDto(
    val name: String = "",
    @SerialName("datetime_created") val datetimeCreated: String = "",
    val post: PortraitSummaryDto? = null,
)

@Serializable
data class PortraitRankItemDto(
    val sort: Int = 0,
    val popular: Long = 0,
    val post: PortraitSummaryDto? = null,
)

@Serializable
data class PortraitSummaryDto(
    val uuid: String = "",
    val name: String = "",
    @SerialName("name_en") val nameEn: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    val ticket: String = "0",
    val popular: Long = 0,
    val count: Int = 0,
    @Serializable(with = NamedPathListSerializer::class)
    val tags: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val mannequins: List<NamedPathDto> = emptyList(),
    @SerialName("datetime_created") val datetimeCreated: String? = null,
) {
    fun resolvedPathWord(): String = pathWord.ifBlank { uuid }
}

@Serializable
data class PortraitDetailResultsDto(
    @Serializable(with = FlexibleNullableIntSerializer::class)
    val collect: Int? = null,
    @SerialName("is_buy") val isBuy: Boolean = false,
    @SerialName("is_lock") val isLock: Boolean = false,
    val post: PortraitDetailDto = PortraitDetailDto(),
)

@Serializable
data class PortraitDetailDto(
    val uuid: String = "",
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    val brief: String = "",
    val ticket: String = "0",
    val popular: Long = 0,
    val count: Int = 0,
    @Serializable(with = NamedPathListSerializer::class)
    val tags: List<NamedPathDto> = emptyList(),
    @Serializable(with = NamedPathListSerializer::class)
    val mannequins: List<NamedPathDto> = emptyList(),
    val contents: List<ChapterImageDto> = emptyList(),
    val images: List<ChapterImageDto> = emptyList(),
) {
    fun resolvedImages(): List<String> = (contents + images).mapNotNull { it.url.takeIf(String::isNotBlank) }.distinct()
}

@Serializable
data class MannequinRewardDto(
    val id: Long = 0,
    val sort: Int = 0,
    val name: String = "",
    @SerialName("user_name") val userName: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    val avatar: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    @SerialName("reward_ticket") val rewardTicket: Long = 0,
    val ticket: String = "",
    val popular: Long = 0,
    val mannequin: NamedPathDto? = null,
)

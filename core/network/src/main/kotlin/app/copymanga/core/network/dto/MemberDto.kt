package app.copymanga.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject

@Serializable
data class LoginResultsDto(
    val token: String = "",
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    val nickname: String = "",
    val avatar: String = "",
    @SerialName("is_vip") val isVip: Boolean = false,
    val ticket: String = "0",
)

@Serializable
data class MemberInfoDto(
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    val nickname: String = "",
    val avatar: String = "",
    @SerialName("is_vip") val isVip: Boolean = false,
    @SerialName("comic_vip") val comicVip: Int = 0,
    @SerialName("comic_vip_end") val comicVipEnd: String? = null,
    @SerialName("cartoon_vip") val cartoonVip: Int = 0,
    @SerialName("cartoon_vip_end") val cartoonVipEnd: String? = null,
    @SerialName("post_vip_end") val postVipEnd: String? = null,
    @SerialName("ads_vip_end") val adsVipEnd: String? = null,
    val ticket: String = "0",
    @SerialName("ticket_total") val ticketTotal: String = "0",
    @SerialName("datetime_created") val datetimeCreated: String = "",
)

@Serializable
data class CollectComicItemDto(
    val uuid: Long = 0,
    val name: String? = null,
    val bFolder: Boolean = false,
    @SerialName("last_browse") val lastBrowse: LastBrowseDto? = null,
    val comic: ComicSummaryDto? = null,
)

@Serializable
data class CollectBookItemDto(
    val uuid: Long = 0,
    @SerialName("last_browse") val lastBrowse: LastBrowseDto? = null,
    val book: BookSummaryDto? = null,
)

@Serializable
data class CollectCartoonItemDto(
    val uuid: Long = 0,
    @SerialName("last_browse") val lastBrowse: LastBrowseDto? = null,
    val cartoon: CartoonSummaryDto? = null,
)

@Serializable
data class CollectPostItemDto(
    val uuid: Long = 0,
    val post: PortraitSummaryDto? = null,
)

@Serializable
data class LastBrowseDto(
    @SerialName("last_browse_id") val lastBrowseId: String = "",
    @SerialName("last_browse_name") val lastBrowseName: String = "",
)

@Serializable
data class BrowseComicItemDto(
    val comic: ComicSummaryDto? = null,
    @SerialName("last_chapter_id") val lastChapterId: String = "",
    @SerialName("last_chapter_name") val lastChapterName: String = "",
    @SerialName("datetime_updated") val datetimeUpdated: String = "",
)

@Serializable
data class BrowseBookItemDto(
    val book: BookSummaryDto? = null,
    @SerialName("last_chapter_id") val lastChapterId: String = "",
    @SerialName("last_chapter_name") val lastChapterName: String = "",
    @SerialName("datetime_updated") val datetimeUpdated: String = "",
)

@Serializable
data class BrowseCartoonItemDto(
    val cartoon: CartoonSummaryDto? = null,
    @SerialName("last_chapter_id") val lastChapterId: String = "",
    @SerialName("last_chapter_name") val lastChapterName: String = "",
    @SerialName("datetime_updated") val datetimeUpdated: String = "",
)

@Serializable
data class BrowsePostItemDto(
    val post: PortraitSummaryDto? = null,
    @SerialName("datetime_updated") val datetimeUpdated: String = "",
)

@Serializable
data class FeedbackItemDto(
    val id: Long = 0,
    val type: Int = 0,
    val content: String = "",
    val reply: String? = null,
    @SerialName("datetime_created") val datetimeCreated: String = "",
    @SerialName("datetime_reply") val datetimeReply: String? = null,
)

@Serializable
data class GameItemDto(
    val uuid: String = "",
    val name: String = "",
    val cover: String = "",
    val brief: String = "",
    val intro: String = "",
    val url: String = "",
    @Serializable(with = NamedPathListSerializer::class)
    val tags: List<NamedPathDto> = emptyList(),
)

@Serializable
data class GoodsResultsDto(
    @Serializable(with = GoodsMapSerializer::class)
    val goods: Map<String, List<GoodsItemDto>> = emptyMap(),
    val show: Boolean = false,
) {
    fun allGoods(): List<GoodsItemDto> = goods.entries
        .sortedBy { it.key.toIntOrNull() ?: Int.MAX_VALUE }
        .flatMap { it.value }
}

@Serializable
data class GoodsItemDto(
    val id: Long = 0,
    val uuid: String = "",
    val name: String = "",
    val brief: String? = null,
    @SerialName("ticket_str") val ticketStr: String? = null,
    val num: Int = 0,
    val price: String = "",
    @SerialName("price_orig") val priceOrig: String = "",
    @SerialName("vip_type") val vipType: Int = 0,
)

@Serializable
data class OrderItemDto(
    val id: String = "",
    val name: String = "",
    @SerialName("price_pay") val pricePay: String = "",
    val status: DisplayValueDto? = null,
    @SerialName("datetime_created") val datetimeCreated: String = "",
    @SerialName("datetime_pay") val datetimePay: String? = null,
)

/**
 * Tolerates `goods` returned as `{ "60": [...] }`, `[]`, or `null`.
 */
object GoodsMapSerializer : KSerializer<Map<String, List<GoodsItemDto>>> {
    private val listDelegate = ListSerializer(GoodsItemDto.serializer())
    private val delegate = MapSerializer(String.serializer(), listDelegate)
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun deserialize(decoder: Decoder): Map<String, List<GoodsItemDto>> {
        val jsonDecoder = decoder as? JsonDecoder ?: return delegate.deserialize(decoder)
        val element = jsonDecoder.decodeJsonElement()
        if (element !is JsonObject) return emptyMap()
        return buildMap {
            for ((key, value) in element) {
                if (value is JsonArray) {
                    val items = value.mapNotNull { item ->
                        runCatching { jsonDecoder.json.decodeFromJsonElement(GoodsItemDto.serializer(), item) }.getOrNull()
                    }
                    put(key, items)
                }
            }
        }
    }

    override fun serialize(encoder: Encoder, value: Map<String, List<GoodsItemDto>>) {
        delegate.serialize(encoder, value)
    }
}

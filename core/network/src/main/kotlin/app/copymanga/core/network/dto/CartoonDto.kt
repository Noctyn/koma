package app.copymanga.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class CartoonIndexResultsDto(
    val banners: List<BannerDto> = emptyList(),
    val topics: PagedResults<TopicItemDto> = PagedResults(),
    val recCartoons: PagedResults<CartoonWrapperDto> = PagedResults(),
    val tags: List<NamedPathDto> = emptyList(),
)

@Serializable
data class CartoonWrapperDto(
    val type: Int = 0,
    val cartoon: CartoonSummaryDto? = null,
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
) {
    fun resolveCartoon(): CartoonSummaryDto? = cartoon ?: if (pathWord.isNotBlank()) {
        CartoonSummaryDto(name = name, pathWord = pathWord, cover = cover)
    } else {
        null
    }
}

@Serializable
data class CartoonSummaryDto(
    val uuid: String = "",
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val cover: String = "",
    @SerialName("free_type") val freeType: DisplayValueDto? = null,
    val grade: DisplayValueDto? = null,
    @SerialName("cartoon_type") val cartoonType: DisplayValueDto? = null,
    val category: DisplayValueDto? = null,
    @Serializable(with = NamedPathListSerializer::class)
    val theme: List<NamedPathDto> = emptyList(),
    val years: String = "",
    val brief: String = "",
    val count: Int = 0,
    val popular: Long = 0,
    @SerialName("datetime_updated") val datetimeUpdated: String? = null,
)

@Serializable
data class CartoonDetailResultsDto(
    @Serializable(with = FlexibleNullableIntSerializer::class)
    val collect: Int? = null,
    val popular: Long = 0,
    val cartoon: CartoonSummaryDto = CartoonSummaryDto(),
)

@Serializable
data class CartoonLineDto(
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val config: Boolean = true,
)

@Serializable
data class CartoonChapterDto(
    val name: String = "",
    val uuid: String = "",
    @SerialName("v_cover") val vCover: String = "",
    val lines: List<CartoonLineDto> = emptyList(),
)

@Serializable
data class CartoonPlayResultsDto(
    val video: String = "",
    val m3u8: String = "",
    val url: String = "",
    @Serializable(with = CartoonPlayLinesMapSerializer::class)
    val lines: Map<String, CartoonPlayLineUrlDto> = emptyMap(),
    val chapter: CartoonPlayChapterDto? = null,
) {
    fun resolveStreamUrl(preferredLine: String? = null): String {
        if (preferredLine != null) {
            lines[preferredLine]?.resolveUrl()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        chapter?.video?.takeIf { it.isNotBlank() }?.let { return it }
        chapter?.m3u8?.takeIf { it.isNotBlank() }?.let { return it }
        lines.values.firstNotNullOfOrNull { it.resolveUrl().takeIf(String::isNotBlank) }?.let { return it }
        return listOf(video, m3u8, url).firstOrNull { it.isNotBlank() }.orEmpty()
    }
}

@Serializable
data class CartoonPlayLineUrlDto(
    val url: String = "",
    val video: String = "",
    val m3u8: String = "",
) {
    fun resolveUrl(): String = listOf(url, video, m3u8).firstOrNull { it.isNotBlank() }.orEmpty()
}

@Serializable
data class CartoonPlayChapterDto(
    val uuid: String = "",
    val name: String = "",
    val video: String = "",
    val m3u8: String = "",
)

/**
 * Tolerates `lines` returned as `{ "line": { "url": ... } }`, `{ "line": "https://..." }`, `[]`, or `null`.
 */
object CartoonPlayLinesMapSerializer : KSerializer<Map<String, CartoonPlayLineUrlDto>> {
    private val delegate = MapSerializer(String.serializer(), CartoonPlayLineUrlDto.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun deserialize(decoder: Decoder): Map<String, CartoonPlayLineUrlDto> {
        val jsonDecoder = decoder as? JsonDecoder ?: return delegate.deserialize(decoder)
        val element = jsonDecoder.decodeJsonElement()
        if (element !is JsonObject) return emptyMap()
        return buildMap {
            for ((key, value) in element) {
                when (value) {
                    is JsonNull -> Unit
                    is JsonPrimitive -> {
                        val str = value.contentOrNull?.trim().orEmpty()
                        if (str.isNotBlank()) put(key, CartoonPlayLineUrlDto(url = str))
                    }
                    is JsonObject -> {
                        runCatching {
                            jsonDecoder.json.decodeFromJsonElement(CartoonPlayLineUrlDto.serializer(), value)
                        }.getOrNull()?.let { put(key, it) }
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun serialize(encoder: Encoder, value: Map<String, CartoonPlayLineUrlDto>) {
        delegate.serialize(encoder, value)
    }
}

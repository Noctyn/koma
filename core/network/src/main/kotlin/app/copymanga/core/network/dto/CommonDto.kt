package app.copymanga.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

@Serializable
data class ApiResponse<T>(
    val code: Int = 200,
    val message: String = "",
    val results: T? = null,
)

@Serializable
data class PagedResults<T>(
    val list: List<T> = emptyList(),
    val total: Int = 0,
    val limit: Int = 20,
    val offset: Int = 0,
)

@Serializable(with = DisplayValueSerializer::class)
data class DisplayValueDto(
    val value: Int = 0,
    val display: String = "",
)

object DisplayValueSerializer : KSerializer<DisplayValueDto> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("DisplayValueDto", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): DisplayValueDto {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return DisplayValueDto(display = decoder.decodeString())
        return when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonNull -> DisplayValueDto()
            is JsonObject -> {
                val value = (element["value"] as? JsonPrimitive)?.intOrNull ?: 0
                val display = (element["display"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                DisplayValueDto(value = value, display = display)
            }
            is JsonPrimitive -> {
                val intVal = element.intOrNull
                if (intVal != null) {
                    DisplayValueDto(value = intVal, display = "")
                } else {
                    DisplayValueDto(value = 0, display = element.contentOrNull.orEmpty())
                }
            }
            else -> DisplayValueDto()
        }
    }

    override fun serialize(encoder: Encoder, value: DisplayValueDto) {
        encoder.encodeString(value.display.ifBlank { value.value.toString() })
    }
}

@Serializable
data class NamedPathDto(
    val name: String = "",
    @SerialName("path_word") val pathWord: String = "",
    val count: Int = 0,
    val initials: Int? = null,
    val logo: String? = null,
    val color: Int? = null,
)

/**
 * CopyManga v3 list endpoints (`/api/v3/comics`, `/api/v3/topic/{path}/contents`) sometimes return
 * empty strings (`""` / `" "`) or `null` instead of `[]` for `author`, `theme`, and `parodies`.
 */
object NamedPathListSerializer : KSerializer<List<NamedPathDto>> {
    private val delegate = ListSerializer(NamedPathDto.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<NamedPathDto> {
        val jsonDecoder = decoder as? JsonDecoder ?: return delegate.deserialize(decoder)
        return when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonNull -> emptyList()
            is JsonArray -> element.mapNotNull { item ->
                runCatching { jsonDecoder.json.decodeFromJsonElement(NamedPathDto.serializer(), item) }.getOrNull()
            }
            is JsonPrimitive -> {
                val raw = element.contentOrNull?.trim().orEmpty()
                if (raw.isBlank()) {
                    emptyList()
                } else {
                    raw.split(',', '、', '/')
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .map { NamedPathDto(name = it, pathWord = it) }
                }
            }
            else -> emptyList()
        }
    }

    override fun serialize(encoder: Encoder, value: List<NamedPathDto>) {
        delegate.serialize(encoder, value)
    }
}

@Serializable
data class FilterTagsResultsDto(
    val theme: List<NamedPathDto> = emptyList(),
    val top: List<NamedPathDto> = emptyList(),
    val ordering: List<NamedPathDto> = emptyList(),
)

@Serializable
data class NetworkConfigDto(
    val static: String = "",
    val image: String = "",
    val share: List<String> = emptyList(),
    val api: List<List<String>> = emptyList(),
    @SerialName("host_comic") val hostComic: String = "",
    @SerialName("host_cartoon") val hostCartoon: String = "",
    @SerialName("host_novel") val hostNovel: String = "",
    @SerialName("in_mainland") val inMainland: Boolean = false,
)

@Serializable
data class AppVersionDto(
    val version: String = "",
    @SerialName("version_code") val versionCode: Int = 0,
    val info: String = "",
    val url: String = "",
)

@Serializable
data class UploadImageResultsDto(
    val url: String = "",
    val path: String = "",
)

@Serializable
data class SimpleResultDto(
    val message: String = "",
    val raw: JsonElement? = null,
)

/**
 * Tolerates `Int`, `Boolean` (`true -> 1`, `false -> 0`), numeric `String`, or `null` for `collect` flags.
 */
object FlexibleNullableIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleNullableInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int? {
        val jsonDecoder = decoder as? JsonDecoder ?: return runCatching { decoder.decodeInt() }.getOrNull()
        return when (val element = jsonDecoder.decodeJsonElement()) {
            is JsonNull -> null
            is JsonPrimitive -> {
                element.intOrNull
                    ?: element.booleanOrNull?.let { if (it) 1 else 0 }
                    ?: element.contentOrNull?.trim()?.toIntOrNull()
            }
            else -> null
        }
    }

    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeInt(0) else encoder.encodeInt(value)
    }
}

package app.copymanga.client.ui.detail

data class ParsedCopyMangaDescription(
    val brief: String,
    val alias: String?,
    val popularity: Long?,
)

private val ALIAS_LINE_REGEX = Regex("""^别名\s*[:：]\s*(.+)$""")
private val POPULAR_LINE_REGEX = Regex("""^人气\s*[:：]\s*(\d+)$""")

/**
 * Extracts structured alias & popularity metadata written by CopyMangaSource
 * so the detail page can display popularity in the Hero strip and keep the synopsis clean.
 */
fun parseCopyMangaDescription(raw: String?): ParsedCopyMangaDescription {
    if (raw.isNullOrBlank()) {
        return ParsedCopyMangaDescription(brief = "", alias = null, popularity = null)
    }
    var alias: String? = null
    var popularity: Long? = null
    val bodyLines = mutableListOf<String>()

    raw.lines().forEach { line ->
        val trimmed = line.trim()
        val aliasMatch = ALIAS_LINE_REGEX.matchEntire(trimmed)
        val popMatch = POPULAR_LINE_REGEX.matchEntire(trimmed)
        when {
            aliasMatch != null && alias == null -> {
                alias = aliasMatch.groupValues[1].trim().takeIf { it.isNotEmpty() }
            }
            popMatch != null && popularity == null -> {
                popularity = popMatch.groupValues[1].toLongOrNull()
            }
            else -> bodyLines += line
        }
    }

    return ParsedCopyMangaDescription(
        brief = bodyLines.joinToString("\n").trim(),
        alias = alias,
        popularity = popularity,
    )
}

internal fun filterCopyMangaTags(rawTags: List<String>?): List<String> {
    if (rawTags.isNullOrEmpty()) return emptyList()
    return rawTags.map { it.trim() }
        .filter { it.isNotEmpty() }
        .filterNot { tag ->
            val normalized = tag.lowercase()
            normalized == "漫畫manga" ||
                normalized == "漫画manga" ||
                normalized == "manga" ||
                normalized == "漫畫" ||
                normalized == "漫画"
        }
        .distinct()
}

internal fun splitCopyMangaAuthors(author: String?): List<String> {
    if (author.isNullOrBlank()) return emptyList()
    return author.split(",", "、", "/", "，")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

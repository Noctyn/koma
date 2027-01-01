package app.copymanga.client.ui.discover

import app.copymanga.core.network.dto.NamedPathDto

data class ComicFilterDraft(
    val ordering: String = "-datetime_updated",
    val top: String? = null,
    val theme: String? = null,
    val freeOnly: Boolean = false,
) {
    fun activeFilterCount(): Int = listOfNotNull(
        theme?.takeIf(String::isNotBlank),
        top?.takeIf(String::isNotBlank),
        if (freeOnly) "free" else null,
    ).size

    fun resetConditions(): ComicFilterDraft = copy(
        top = null,
        theme = null,
        freeOnly = false,
    )
}

fun findOptionName(path: String?, options: List<NamedPathDto>): String? {
    if (path.isNullOrBlank()) return null
    return options.firstOrNull { it.pathWord == path }?.name ?: path
}

fun findOrderingLabel(ordering: String, options: List<Pair<String, String>>): String =
    options.firstOrNull { it.first == ordering }?.second
        ?: when (ordering) {
            "-datetime_updated" -> "最新更新"
            "datetime_updated" -> "更新正序"
            "-popular" -> "最高人气"
            "popular" -> "人气正序"
            else -> ordering
        }

fun comicFilterContextLabel(
    author: String?,
    company: String?,
    parody: String?,
): String? {
    val parts = listOfNotNull(
        author?.takeIf(String::isNotBlank)?.let { "作者：$it" },
        company?.takeIf(String::isNotBlank)?.let { "汉化组：$it" },
        parody?.takeIf(String::isNotBlank)?.let { "原作：$it" },
    )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

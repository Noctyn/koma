package app.copymanga.client.ui.bookshelf

import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.repository.MediaType
import java.text.Collator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val MAX_CATEGORY_NAME_LENGTH = 12
const val MAX_CATEGORY_COUNT = 30

enum class BookshelfSortMode(val label: String) {
    RECENT_UPDATE("最近更新"),
    UPDATED("最近收藏"),
    ADDED("最近加入"),
    TITLE("标题排序"),
}

/** Returns an error message when invalid, or null when valid. */
fun validateCategoryName(
    raw: String,
    existingNames: List<String>,
    selfCurrentName: String? = null,
): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "分组名称不能为空"
    if (trimmed.length > MAX_CATEGORY_NAME_LENGTH) return "分组名称不能超过 $MAX_CATEGORY_NAME_LENGTH 个字"
    if (trimmed == "全部" || trimmed == "未分组") return "「$trimmed」是系统分组名，请换个名称"
    val others = if (selfCurrentName == null) {
        existingNames
    } else {
        existingNames.filterNot { it.equals(selfCurrentName, ignoreCase = true) }
    }
    if (others.any { it.equals(trimmed, ignoreCase = true) }) return "分组名称「$trimmed」已存在"
    return null
}

fun filterBookshelfItems(
    items: List<Bookshelf_item>,
    mediaType: MediaType?,
    hideMediaHub: Boolean,
    categoryId: Long?,
    query: String,
    hideNovel: Boolean = false,
    hideCartoon: Boolean = false,
    hidePortrait: Boolean = false,
): List<Bookshelf_item> {
    fun isTypeHidden(typeValue: String): Boolean = when (typeValue) {
        MediaType.NOVEL.value -> hideMediaHub || hideNovel
        MediaType.CARTOON.value -> hideMediaHub || hideCartoon
        MediaType.PORTRAIT.value -> hideMediaHub || hidePortrait
        else -> false
    }
    val effectiveMediaType = mediaType?.takeUnless { isTypeHidden(it.value) }
    val q = query.trim().lowercase()
    return items.filter { item ->
        val mediaOk = !isTypeHidden(item.media_type) &&
            (effectiveMediaType == null || item.media_type == effectiveMediaType.value)
        val categoryOk = categoryId == null || item.category_id == categoryId
        val queryOk = q.isEmpty() ||
            item.title.lowercase().contains(q) ||
            item.author.lowercase().contains(q)
        mediaOk && categoryOk && queryOk
    }
}

fun sortBookshelfItems(
    items: List<Bookshelf_item>,
    mode: BookshelfSortMode,
    updatedPathWords: Set<String> = emptySet(),
    unreadCounts: Map<String, Int> = emptyMap(),
): List<Bookshelf_item> = when (mode) {
    BookshelfSortMode.RECENT_UPDATE -> items.sortedWith(
        compareByDescending<Bookshelf_item> { it.path_word in updatedPathWords }
            .thenByDescending { it.updated_at }
            .thenByDescending { unreadCounts[it.path_word] ?: 0 }
            .thenByDescending { it.added_at },
    )
    BookshelfSortMode.UPDATED -> items.sortedWith(compareByDescending<Bookshelf_item> { it.updated_at }.thenByDescending { it.added_at })
    BookshelfSortMode.ADDED -> items.sortedWith(compareByDescending<Bookshelf_item> { it.added_at }.thenByDescending { it.updated_at })
    BookshelfSortMode.TITLE -> {
        val collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE)
        items.sortedWith(Comparator { a, b -> collator.compare(a.title, b.title) })
    }
}

private val remoteDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

fun parseRemoteUpdateTimeMillis(raw: String?, zoneId: ZoneId = ZoneId.systemDefault()): Long? {
    val text = raw?.trim().orEmpty()
    if (text.isBlank()) return null
    return runCatching {
        LocalDateTime.parse(text, remoteDateTimeFormatter).atZone(zoneId).toInstant().toEpochMilli()
    }.getOrElse {
        runCatching {
            val datePart = text.take(10)
            LocalDate.parse(datePart).atStartOfDay(zoneId).toInstant().toEpochMilli()
        }.getOrNull()
    }
}

fun formatBookshelfBadge(
    mediaType: MediaType,
    showMediaLabel: Boolean,
    unreadCount: Int,
    hasUpdate: Boolean,
): String? {
    val safeUnread = unreadCount.coerceAtLeast(0)
    return when {
        hasUpdate && safeUnread > 0 -> "新 · $safeUnread 未读"
        hasUpdate -> "有更新"
        safeUnread > 0 -> "$safeUnread 未读"
        showMediaLabel -> mediaType.label
        else -> null
    }
}

package app.copymanga.client.ui.bookshelf

import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.repository.BookshelfTagStore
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
    UPDATED("最近更新"),
    RECENT_READ("最近阅读"),
    ADDED("最近加入"),
    TITLE("标题排序"),
}

enum class BookshelfStatusFilter(val label: String) {
    ALL("全部状态"),
    ONGOING("连载中"),
    COMPLETED("已完结"),
    UNREAD("有未读"),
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
    statusFilter: BookshelfStatusFilter = BookshelfStatusFilter.ALL,
    selectedTags: Set<String> = emptySet(),
    tagsByItemKey: Map<String, List<String>> = emptyMap(),
    unreadCounts: Map<String, Int> = emptyMap(),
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
        val statusOk = when (statusFilter) {
            BookshelfStatusFilter.ALL -> true
            BookshelfStatusFilter.ONGOING -> item.status == 0L
            BookshelfStatusFilter.COMPLETED -> item.status == 1L
            BookshelfStatusFilter.UNREAD -> (unreadCounts[item.path_word] ?: 0) > 0
        }
        val itemTags = tagsByItemKey[BookshelfTagStore.itemKey(item.media_type, item.path_word)].orEmpty()
        val tagOk = selectedTags.isEmpty() || selectedTags.all { wanted ->
            itemTags.any { it.equals(wanted, ignoreCase = true) }
        }
        val queryOk = q.isEmpty() ||
            item.title.lowercase().contains(q) ||
            item.author.lowercase().contains(q) ||
            itemTags.any { it.lowercase().contains(q) }
        mediaOk && categoryOk && statusOk && tagOk && queryOk
    }
}

fun collectBookshelfTagCounts(
    items: List<Bookshelf_item>,
    tagsByItemKey: Map<String, List<String>>,
): List<Pair<String, Int>> {
    val counts = LinkedHashMap<String, Int>()
    for (item in items) {
        val tags = tagsByItemKey[BookshelfTagStore.itemKey(item.media_type, item.path_word)].orEmpty()
        for (tag in tags) {
            counts[tag] = (counts[tag] ?: 0) + 1
        }
    }
    return counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key to it.value }
}

fun sortBookshelfItems(
    items: List<Bookshelf_item>,
    mode: BookshelfSortMode,
    updatedPathWords: Set<String> = emptySet(),
    unreadCounts: Map<String, Int> = emptyMap(),
    lastReadAtByKey: Map<String, Long> = emptyMap(),
): List<Bookshelf_item> = when (mode) {
    BookshelfSortMode.UPDATED -> items.sortedWith(
        compareByDescending<Bookshelf_item> { it.path_word in updatedPathWords }
            .thenByDescending { it.updated_at }
            .thenByDescending { unreadCounts[it.path_word] ?: 0 }
            .thenByDescending { it.added_at },
    )
    BookshelfSortMode.RECENT_READ -> items.sortedWith(
        compareByDescending<Bookshelf_item> {
            lastReadAtByKey[BookshelfTagStore.itemKey(it.media_type, it.path_word)] ?: 0L
        }
            .thenByDescending { it.updated_at }
            .thenByDescending { it.added_at },
    )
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

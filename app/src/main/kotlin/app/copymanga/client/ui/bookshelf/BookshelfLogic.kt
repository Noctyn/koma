package app.copymanga.client.ui.bookshelf

import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.repository.MediaType
import java.text.Collator
import java.util.Locale

const val MAX_CATEGORY_NAME_LENGTH = 12
const val MAX_CATEGORY_COUNT = 30

enum class BookshelfSortMode(val label: String) {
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
): List<Bookshelf_item> = when (mode) {
    BookshelfSortMode.UPDATED -> items.sortedWith(compareByDescending<Bookshelf_item> { it.updated_at }.thenByDescending { it.added_at })
    BookshelfSortMode.ADDED -> items.sortedWith(compareByDescending<Bookshelf_item> { it.added_at }.thenByDescending { it.updated_at })
    BookshelfSortMode.TITLE -> {
        val collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE)
        items.sortedWith(Comparator { a, b -> collator.compare(a.title, b.title) })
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

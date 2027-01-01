package app.copymanga.feature.reader.model

import app.copymanga.core.network.dto.RoastItemDto

/**
 * Pure logic for chapter-end comment preview cards (JVM-testable without Android/Compose runtime).
 */
object EndCommentsPolicy {
    const val PREVIEW_LIMIT_WEBTOON = 8
    const val PREVIEW_LIMIT_PAGER = 4
    const val FETCH_PREVIEW_LIMIT = 30

    fun endCommentsStableKey(chapterUuid: String): String = "end_comments:$chapterUuid"

    fun previewComments(comments: List<RoastItemDto>, maxCount: Int): List<RoastItemDto> {
        if (maxCount <= 0 || comments.isEmpty()) return emptyList()
        return comments.take(maxCount)
    }

    fun headerText(total: Int, loadedOnce: Boolean): String {
        return if (loadedOnce) "本话评论 · $total" else "本话评论"
    }

    fun moreButtonLabel(shownCount: Int, total: Int): String {
        return when {
            total <= 0 -> "查看评论"
            total > shownCount -> "查看全部 $total 条"
            else -> "共 $total 条评论"
        }
    }
}

package app.copymanga.client.ui.detail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DetailChapterUxLogicTest {

    @Test
    fun `top bar collapse progress is continuous and clamped`() {
        assertEquals(0f, computeTopBarCollapseProgress(0, 0, 200f))
        assertEquals(0.5f, computeTopBarCollapseProgress(0, 100, 200f))
        assertEquals(1f, computeTopBarCollapseProgress(0, 260, 200f))
        assertEquals(1f, computeTopBarCollapseProgress(1, 0, 200f))
        assertEquals(0f, computeTopBarCollapseProgress(0, -50, 200f))
    }

    @Test
    fun `chapter search matches name and numeric sequence`() {
        assertEquals(true, chapterMatchesQuery("第12话 决战", 11, "决战"))
        assertEquals(true, chapterMatchesQuery("第十二话", 11, "12"))
        assertEquals(true, chapterMatchesQuery("任何标题", 4, "5"))
        assertEquals(true, chapterMatchesQuery("任意章节", 2, "  "))
        assertEquals(false, chapterMatchesQuery(" unrelated ", 9, "abc"))
    }

    @Test
    fun `batch read plan only flips changed items and invert restores exact snapshot`() {
        val readSet = setOf("c", "a")
        val plan = planBatchMarkRead(listOf("a", "b", "c", "d", "b"), readSet, targetRead = true)
        assertEquals(listOf("b", "d"), plan.toMarkRead)
        assertEquals(emptyList<String>(), plan.toMarkUnread)
        assertEquals(2, plan.changedCount)

        val after = (readSet + plan.toMarkRead) - plan.toMarkUnread.toSet()
        val undo = plan.invert()
        val restored = (after - undo.toMarkUnread.toSet()) + undo.toMarkRead
        assertEquals(readSet, restored)

        val unreadPlan = planBatchMarkRead(listOf("a", "b", "c"), readSet, targetRead = false)
        assertEquals(listOf("a", "c"), unreadPlan.toMarkUnread)
        assertEquals(emptyList<String>(), unreadPlan.toMarkRead)
    }

    @Test
    fun `batch download selection preserves visible order skips active and honors limit`() {
        val visible = listOf("v3", "v1", "v2", "v1", "v4")
        val active = setOf("v1")
        assertEquals(listOf("v3", "v2", "v4"), selectBatchDownloadUuids(visible, active, limit = 5))
        assertEquals(listOf("v3", "v2"), selectBatchDownloadUuids(visible, active, limit = 2))
        assertEquals(listOf("v3"), selectBatchDownloadUuids(visible, active, limit = 1))
        assertEquals(listOf("v3", "v2", "v4"), selectBatchDownloadUuids(visible, active, limit = null))
        assertEquals(emptyList<String>(), selectBatchDownloadUuids(visible, active, limit = 0))
        assertEquals(emptyList<String>(), selectBatchDownloadUuids(emptyList(), emptySet(), limit = 5))
    }
}

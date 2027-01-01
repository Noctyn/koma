package app.copymanga.client.ui.detail

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DetailChapterLogicTest {
    @Test
    fun historyResume_unfinishedUsesPreviousPageIndex() {
        assertEquals(11, resolveHistoryResumeStartPage(positionValue = 12L, totalValue = 50L))
        assertEquals(0, resolveHistoryResumeStartPage(positionValue = 1L, totalValue = 50L))
    }

    @Test
    fun historyResume_finishedStartsFromBeginningInsteadOfLastPage() {
        assertEquals(0, resolveHistoryResumeStartPage(positionValue = 50L, totalValue = 50L))
        assertEquals(0, resolveHistoryResumeStartPage(positionValue = 52L, totalValue = 50L))
    }

    @Test
    fun chapterStartPage_unreadPartialProgressResumesLastPage() {
        assertEquals(7, resolveChapterStartPage("c1", readUuids = emptySet(), lastPageByUuid = mapOf("c1" to 7)))
        assertEquals(0, resolveChapterStartPage("c1", readUuids = emptySet(), lastPageByUuid = emptyMap()))
    }

    @Test
    fun chapterStartPage_readChapterStartsFromZeroEvenWithLastPageStored() {
        assertEquals(0, resolveChapterStartPage("c1", readUuids = setOf("c1"), lastPageByUuid = mapOf("c1" to 39)))
    }

    @Test
    fun resumeTarget_noHistoryStartsFirstChapter() {
        val list = listOf(ResumeChapterInfo("a", "第1话"), ResumeChapterInfo("b", "第2话"))
        val target = resolveResumeTarget(list, lastReadUuid = null, lastReadFinished = false)
        assertNotNull(target)
        assertEquals("a", target!!.chapterUuid)
        assertEquals(0, target.startPage)
    }

    @Test
    fun resumeTarget_unfinishedResumesSavedPageIgnoringUiReverseFilter() {
        val ascending = listOf(
            ResumeChapterInfo("a", "第1话", lastPageRead = 5),
            ResumeChapterInfo("b", "第2话", lastPageRead = 12),
            ResumeChapterInfo("c", "第3话", lastPageRead = 0),
        )
        val uiDescending = ascending.reversed()
        assertEquals(3, uiDescending.size)
        val target = resolveResumeTarget(ascending, lastReadUuid = "b", lastReadFinished = false)
        assertEquals("b", target!!.chapterUuid)
        assertEquals(12, target.startPage)
    }

    @Test
    fun resumeTarget_finishedChapterAdvancesToNextInSameGroup() {
        val chapters = listOf(
            ResumeChapterInfo("vol1", "单行本1", groupPathWord = "tank"),
            ResumeChapterInfo("s1", "连载1", groupPathWord = "serial"),
            ResumeChapterInfo("s2", "连载2", groupPathWord = "serial"),
        )
        val target = resolveResumeTarget(chapters, lastReadUuid = "s1", lastReadFinished = true)
        assertEquals("s2", target!!.chapterUuid)
        assertEquals(0, target.startPage)
    }

    @Test
    fun resumeTarget_lastChapterFinishedReturnsRereadLast() {
        val chapters = listOf(ResumeChapterInfo("a", "第1话"), ResumeChapterInfo("b", "第2话"))
        val target = resolveResumeTarget(chapters, lastReadUuid = "b", lastReadFinished = true)
        assertEquals("b", target!!.chapterUuid)
        assertEquals(0, target.startPage)
        assertEquals("重温最后一话", target.ctaLabel)
    }

    @Test
    fun resumeTarget_emptyListReturnsNull() {
        assertNull(resolveResumeTarget(emptyList(), null, false))
    }

    @Test
    fun chapterSegments_onlyShownWhenOver100AndLabelsMatchOfficial() {
        assertEquals(emptyList<ChapterSegment>(), buildChapterSegments(100))
        val segs = buildChapterSegments(235)
        assertEquals(listOf("1-100", "101-200", "201-300"), segs.map { it.label })
        assertEquals(listOf(0, 100, 200), segs.map { it.startChapterIndex })
    }

    @Test
    fun segmentScrollIndex_matchesListGridAndTwoPaneLayouts() {
        // Single-column list, no segment row: header is slot 3, first chapter row is slot 4
        assertEquals(4, resolveSegmentScrollIndex(0, hasSegmentRow = false, isGridMode = false, gridColumns = 4, twoColumnList = false, useTwoPane = false))
        // Single-column list with segment row: header 3, segment row 4, first chapter row 5
        assertEquals(105, resolveSegmentScrollIndex(100, hasSegmentRow = true, isGridMode = false, gridColumns = 4, twoColumnList = false, useTwoPane = false))
        // Two-pane right list: header 0, segment row 1, chapter start 2; chapter 200 at row 2 -> slot 4
        assertEquals(202, resolveSegmentScrollIndex(200, hasSegmentRow = true, isGridMode = false, gridColumns = 4, twoColumnList = false, useTwoPane = true))
        // Grid with 4 columns, segment row present: chapter 100 is row 25 -> firstRowSlot(5) + 25 = 30
        assertEquals(30, resolveSegmentScrollIndex(100, hasSegmentRow = true, isGridMode = true, gridColumns = 4, twoColumnList = false, useTwoPane = false))
        // Two-column list (large landscape): chapter 100 is row 50 -> firstRowSlot(2) + 50 = 52
        assertEquals(52, resolveSegmentScrollIndex(100, hasSegmentRow = true, isGridMode = false, gridColumns = 6, twoColumnList = true, useTwoPane = true))
    }
}

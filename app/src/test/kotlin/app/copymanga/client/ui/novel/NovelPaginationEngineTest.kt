package app.copymanga.client.ui.novel

import app.copymanga.core.network.dto.BookVolumeChapterMarkerDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelPaginationEngineTest {

    private fun fixedCharsPerLine(charsPerLine: Int, lineHeightPx: Float): (String) -> List<NovelMeasuredLine> = { text ->
        if (text.isEmpty()) {
            listOf(NovelMeasuredLine(0, lineHeightPx))
        } else {
            val lines = mutableListOf<NovelMeasuredLine>()
            var pos = 0
            while (pos < text.length) {
                pos = (pos + charsPerLine).coerceAtMost(text.length)
                lines.add(NovelMeasuredLine(pos, lineHeightPx))
            }
            lines
        }
    }

    @Test
    fun `paginate splits long paragraph cleanly across pages without losing text`() {
        val longPara = "一二三四五六七八九十".repeat(6) // 60 chars + 2 indent = 62 chars -> 7 lines @ 10 chars/line
        val pages = NovelPaginationEngine.paginate(
            paragraphs = listOf(longPara),
            firstLineIndent = true,
            pageHeightPx = 100f,
            lineHeightPx = 30f, // 3 lines per page
            paragraphSpacingPx = 10f,
            measureLines = fixedCharsPerLine(10, 30f),
        )

        assertEquals(3, pages.size)
        assertTrue(pages.first().isFirstPage)
        assertTrue(pages.last().isLastPage)
        assertFalse(pages[1].isFirstPage)
        assertFalse(pages[1].isLastPage)

        val reconstructed = pages.flatMap { it.slices }.joinToString("") { it.text }
        assertEquals("\u3000\u3000$longPara", reconstructed)

        assertTrue(pages[0].slices.single().isParagraphStart)
        assertFalse(pages[0].slices.single().isParagraphEnd)
        assertFalse(pages[1].slices.single().isParagraphStart)
        assertFalse(pages[1].slices.single().isParagraphEnd)
        assertFalse(pages[2].slices.single().isParagraphStart)
        assertTrue(pages[2].slices.single().isParagraphEnd)
    }

    @Test
    fun `paginate respects firstPageHeaderReservePx and paragraphSpacingPx`() {
        val paragraphs = List(6) { "短段落$it" }
        val pages = NovelPaginationEngine.paginate(
            paragraphs = paragraphs,
            firstLineIndent = false,
            pageHeightPx = 100f,
            lineHeightPx = 25f,
            paragraphSpacingPx = 10f,
            firstPageHeaderReservePx = 40f, // page 0 has 60px -> 2 lines (25 + 10 + 25 = 60)
            measureLines = fixedCharsPerLine(20, 25f),
        )

        assertEquals(2, pages[0].slices.size)
        assertEquals(3, pages[1].slices.size) // page 1 has 100px -> 25+10+25+10+25 = 95px -> 3 lines
        assertEquals(1, pages[2].slices.size)
    }

    @Test
    fun `findPageForParagraph locates exact page for any paragraph index`() {
        val paragraphs = List(10) { "段落内容$it" }
        val pages = NovelPaginationEngine.paginate(
            paragraphs = paragraphs,
            firstLineIndent = false,
            pageHeightPx = 60f,
            lineHeightPx = 25f,
            paragraphSpacingPx = 5f, // 2 paragraphs per page -> 5 pages
            measureLines = fixedCharsPerLine(20, 25f),
        )

        assertEquals(5, pages.size)
        assertEquals(0, NovelPaginationEngine.findPageForParagraph(pages, 0))
        assertEquals(0, NovelPaginationEngine.findPageForParagraph(pages, 1))
        assertEquals(1, NovelPaginationEngine.findPageForParagraph(pages, 2))
        assertEquals(4, NovelPaginationEngine.findPageForParagraph(pages, 9))
        assertEquals(4, NovelPaginationEngine.findPageForParagraph(pages, 999))
    }

    @Test
    fun `chapter navigation steps between sub-chapters and returns null at boundaries`() {
        val chapters = listOf(
            BookVolumeChapterMarkerDto(name = "序章", startLines = 0),
            BookVolumeChapterMarkerDto(name = "第一章", startLines = 10),
            BookVolumeChapterMarkerDto(name = "第二章", startLines = 25),
        )
        val rawMap = IntArray(40) { it }

        assertEquals(0, NovelPaginationEngine.findActiveChapterIndex(chapters, rawMap, 40, 5))
        assertNull(NovelPaginationEngine.findPrevChapterParagraph(chapters, rawMap, 40, 5))
        assertEquals(10, NovelPaginationEngine.findNextChapterParagraph(chapters, rawMap, 40, 5))

        assertEquals(1, NovelPaginationEngine.findActiveChapterIndex(chapters, rawMap, 40, 15))
        assertEquals(0, NovelPaginationEngine.findPrevChapterParagraph(chapters, rawMap, 40, 15))
        assertEquals(25, NovelPaginationEngine.findNextChapterParagraph(chapters, rawMap, 40, 15))

        assertEquals(2, NovelPaginationEngine.findActiveChapterIndex(chapters, rawMap, 40, 30))
        assertEquals(10, NovelPaginationEngine.findPrevChapterParagraph(chapters, rawMap, 40, 30))
        assertNull(NovelPaginationEngine.findNextChapterParagraph(chapters, rawMap, 40, 30))
    }
}

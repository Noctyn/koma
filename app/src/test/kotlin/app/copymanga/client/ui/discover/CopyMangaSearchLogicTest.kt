package app.copymanga.client.ui.discover

import app.copymanga.core.network.dto.ComicSummaryDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CopyMangaSearchLogicTest {

    private fun comic(path: String) = ComicSummaryDto(
        pathWord = path,
        name = "漫画$path",
    )

    @Test
    fun clearQueryResetsResultsFlagsAndErrorsBackToHistory() {
        val s = CopyMangaSearchScreenModel.State(
            query = "一拳",
            lastSearchedQuery = "一拳",
            isQueryDirty = true,
            hasSearched = true,
            isLoading = true,
            isRefreshing = true,
            total = 120,
            hasMore = true,
            comics = listOf(comic("opm")),
            error = "旧错误",
            paginationError = "分页错误",
            history = listOf("鬼灭", "咒术"),
        )
        val cleared = resolveClearQueryState(s)
        assertEquals("", cleared.query)
        assertEquals("", cleared.lastSearchedQuery)
        assertFalse(cleared.isQueryDirty)
        assertFalse(cleared.hasSearched)
        assertFalse(cleared.isLoading)
        assertFalse(cleared.isRefreshing)
        assertEquals(0, cleared.total)
        assertEquals(0, cleared.currentResultSize())
        assertFalse(cleared.hasMore)
        assertEquals(null, cleared.error)
        assertEquals(null, cleared.paginationError)
        assertEquals(listOf("鬼灭", "咒术"), cleared.history)
    }

    @Test
    fun queryInputMarksDirtyOnlyWhenDiffersFromLastSearchedQuery() {
        val base = CopyMangaSearchScreenModel.State(
            query = "海贼王",
            lastSearchedQuery = "海贼王",
            hasSearched = true,
        )
        val dirty = resolveQueryInputState(base, "鬼灭之刃")
        assertTrue(dirty.isQueryDirty)
        assertEquals("鬼灭之刃", dirty.query)
        assertEquals("海贼王", dirty.lastSearchedQuery)

        val reverted = resolveQueryInputState(dirty, " 海贼王 ")
        assertFalse(reverted.isQueryDirty)
    }

    @Test
    fun clearAndUndoRestoresSameOrderedHistoryList() {
        val original = listOf("蓝色监狱", "排球少年", "火影忍者")
        val state = CopyMangaSearchScreenModel.State(history = original)
        val snapshot = state.history
        val afterClear = state.copy(history = emptyList())
        assertTrue(afterClear.history.isEmpty())

        val restored = resolveRestoreHistoryState(afterClear, snapshot)
        assertEquals(original, restored.history)

        val encoded = encodeHistoryOrder(restored.history)
        val decoded = decodeHistoryOrder(encoded, emptySet())
        assertEquals(original, decoded)
    }

    @Test
    fun decodeHistoryFallsBackToLegacySetOnlyWhenOrderedIsBlank() {
        val legacy = linkedSetOf("a", "b")
        assertEquals(listOf("b", "a"), decodeHistoryOrder("", legacy))
        assertEquals(listOf("x", "y"), decodeHistoryOrder(" x \u001Fy\u001Fx\u001F\u001F", legacy))
    }

    @Test
    fun removeHistoryTerm_removesSingleEntryAndPreservesOrder() {
        val items = listOf("蓝色监狱", "排球少年", "火影忍者", "排球少年")
        assertEquals(listOf("蓝色监狱", "火影忍者"), removeHistoryTerm(items, "排球少年"))
        assertEquals(items, removeHistoryTerm(items, "不存在的词"))
        assertEquals(items, removeHistoryTerm(items, "   "))
        assertEquals(listOf("排球少年", "火影忍者", "排球少年"), removeHistoryTerm(items, " 蓝色监狱 "))
    }
}

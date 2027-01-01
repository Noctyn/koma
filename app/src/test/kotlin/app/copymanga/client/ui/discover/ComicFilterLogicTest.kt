package app.copymanga.client.ui.discover

import app.copymanga.core.network.dto.NamedPathDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ComicFilterLogicTest {
    @Test
    fun activeFilterCountCountsThemeTopAndFreeOnly() {
        assertEquals(0, ComicFilterDraft().activeFilterCount())
        assertEquals(3, ComicFilterDraft(top = "japan", theme = "love", freeOnly = true).activeFilterCount())
        assertEquals(0, ComicFilterDraft(ordering = "-popular").activeFilterCount())
    }

    @Test
    fun resetConditionsClearsDimensionsWithoutTouchingOrdering() {
        val d = ComicFilterDraft(ordering = "-popular", top = "japan", theme = "love", freeOnly = true).resetConditions()
        assertEquals("-popular", d.ordering)
        assertEquals(0, d.activeFilterCount())
    }

    @Test
    fun findOptionNameFallsBackToPathWhenNotLoaded() {
        val opts = listOf(NamedPathDto("日漫", "japan"))
        assertEquals("日漫", findOptionName("japan", opts))
        assertEquals("unknown", findOptionName("unknown", opts))
        assertNull(findOptionName(null, opts))
    }

    @Test
    fun contextLabelBuildsAuthorCompanyParodyLabels() {
        assertEquals("作者：A · 汉化组：B", comicFilterContextLabel("A", "B", null))
        assertNull(comicFilterContextLabel(null, "  ", ""))
    }
}

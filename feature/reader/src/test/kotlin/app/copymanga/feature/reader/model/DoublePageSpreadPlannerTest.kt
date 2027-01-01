package app.copymanga.feature.reader.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DoublePageSpreadPlannerTest {

    @Test
    fun `empty pages return empty list`() {
        assertEquals(emptyList<Pair<Int, Int?>>(), DoublePageSpreadPlanner.plan(emptyList(), emptySet(), shift = false))
        assertEquals(emptyList<Pair<Int, Int?>>(), DoublePageSpreadPlanner.plan(emptyList(), emptySet(), shift = true))
    }

    @Test
    fun `default pairs consecutive pages`() {
        val pairs = DoublePageSpreadPlanner.plan(listOf(0, 1, 2, 3, 4), emptySet(), shift = false)
        assertEquals(listOf(0 to 1, 2 to 3, 4 to null), pairs)
    }

    @Test
    fun `shift moves pairing by one page so 2-3 and 4-5 become spreads`() {
        // User scenario: (0,1), (2,3) was wrong; shifting pairs page 0 solo and (1,2), (3,4) together
        val pairs = DoublePageSpreadPlanner.plan(listOf(0, 1, 2, 3, 4), emptySet(), shift = true)
        assertEquals(listOf(0 to null, 1 to 2, 3 to 4), pairs)
    }

    @Test
    fun `shift on already aligned pages shifts again to allow toggling back`() {
        val unshifted = DoublePageSpreadPlanner.plan(listOf(0, 1, 2, 3), emptySet(), shift = false)
        val shifted = DoublePageSpreadPlanner.plan(listOf(0, 1, 2, 3), emptySet(), shift = true)
        assertEquals(listOf(0 to 1, 2 to 3), unshifted)
        assertEquals(listOf(0 to null, 1 to 2, 3 to null), shifted)
    }

    @Test
    fun `wide cross-page scans stand solo and split normal runs`() {
        val pages = listOf(0, 1, 2, 3, 4, 5)
        val wide = setOf(2)

        val unshifted = DoublePageSpreadPlanner.plan(pages, wide, shift = false)
        assertEquals(listOf(0 to 1, 2 to null, 3 to 4, 5 to null), unshifted)

        val shifted = DoublePageSpreadPlanner.plan(pages, wide, shift = true)
        assertEquals(listOf(0 to null, 1 to null, 2 to null, 3 to null, 4 to 5), shifted)
    }

    @Test
    fun `single page stays solo in both modes`() {
        assertEquals(listOf(7 to null), DoublePageSpreadPlanner.plan(listOf(7), emptySet(), shift = false))
        assertEquals(listOf(7 to null), DoublePageSpreadPlanner.plan(listOf(7), emptySet(), shift = true))
    }
}

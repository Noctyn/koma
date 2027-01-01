package app.copymanga.core.network.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ChapterFetchAllPolicyTest {

    @Test
    fun `continues past first 100 server cap when total is 235`() {
        val pageSizeWanted = 200 // old buggy caller requested 200, server capped at 100
        assertEquals(pageSizeWanted.coerceAtLeast(100), 200)
        // Page 1: 100 items returned, total 235 -> must continue to offset 100
        val next1 = ChapterFetchAllPolicy.nextOffset(
            accumulatedCount = 100,
            pageItemCount = 100,
            serverTotal = 235,
            currentOffset = 0,
        )
        assertEquals(100, next1)
        // Page 2: 100 items returned -> continue to offset 200
        val next2 = ChapterFetchAllPolicy.nextOffset(
            accumulatedCount = 200,
            pageItemCount = 100,
            serverTotal = 235,
            currentOffset = 100,
        )
        assertEquals(200, next2)
        // Page 3: last 35 items -> stop
        val next3 = ChapterFetchAllPolicy.nextOffset(
            accumulatedCount = 235,
            pageItemCount = 35,
            serverTotal = 235,
            currentOffset = 200,
        )
        assertNull(next3)
    }

    @Test
    fun `stops after one page when total fits exactly in page size`() {
        assertNull(
            ChapterFetchAllPolicy.nextOffset(
                accumulatedCount = 100,
                pageItemCount = 100,
                serverTotal = 100,
                currentOffset = 0,
            ),
        )
    }

    @Test
    fun `stops on empty page`() {
        assertNull(
            ChapterFetchAllPolicy.nextOffset(
                accumulatedCount = 300,
                pageItemCount = 0,
                serverTotal = 500,
                currentOffset = 300,
            ),
        )
    }

    @Test
    fun `handles missing server total via short page termination`() {
        assertEquals(
            100,
            ChapterFetchAllPolicy.nextOffset(
                accumulatedCount = 100,
                pageItemCount = 100,
                serverTotal = 0,
                currentOffset = 0,
            ),
        )
        assertNull(
            ChapterFetchAllPolicy.nextOffset(
                accumulatedCount = 145,
                pageItemCount = 45,
                serverTotal = 0,
                currentOffset = 100,
            ),
        )
    }

    @Test
    fun `keeps paging if server claims more items than returned on a page`() {
        // Server returned 50 items on this page but total says 200 -> still continue via offset
        assertEquals(
            150,
            ChapterFetchAllPolicy.nextOffset(
                accumulatedCount = 150,
                pageItemCount = 50,
                serverTotal = 200,
                currentOffset = 100,
            ),
        )
    }
}

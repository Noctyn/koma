package app.copymanga.core.network.core

/**
 * Pure pagination policy for comic chapter endpoints.
 *
 * The server caps a single page to 100 items even when the client requests a larger `limit`.
 * Never stop just because `returned < requestedLimit` (e.g. requested 200, got 100 while total is 235);
 * keep paging by actual offset until server `total` is reached or a short/empty page ends it.
 */
object ChapterFetchAllPolicy {
    const val PAGE_SIZE: Int = 100
    const val MAX_ITEMS: Int = 20000

    /**
     * @return next `offset` to request, or `null` when all chapters have been fetched.
     */
    fun nextOffset(
        accumulatedCount: Int,
        pageItemCount: Int,
        serverTotal: Int,
        currentOffset: Int,
    ): Int? {
        if (pageItemCount <= 0) return null
        if (accumulatedCount >= MAX_ITEMS) return null
        val nextOffset = currentOffset + pageItemCount
        val total = serverTotal.coerceAtLeast(0)
        if (total > 0 && accumulatedCount >= total) return null
        // No reliable total from server: stop only when a short page (below server page cap) arrives.
        if (total <= 0 && pageItemCount < PAGE_SIZE) return null
        return nextOffset
    }
}

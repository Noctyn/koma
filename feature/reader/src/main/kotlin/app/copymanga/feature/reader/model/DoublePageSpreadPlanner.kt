package app.copymanga.feature.reader.model

/**
 * Computes two-page spread pairings for pager reading.
 *
 * Returned pairs are ordered in reading sequence: `first` is read before `second`.
 * Left/right screen placement is handled by the viewer according to LTR/RTL direction.
 *
 * Rules (Komikku-style double page alignment):
 * - Wide (cross-page scan) images always stand solo so they never get paired with a normal page;
 *   each wide page acts as a physical book leaf boundary that resets page parity.
 * - Default (`shift = false`): within each normal-page run, pair consecutively (0,1), (2,3)...
 * - Shift one page over (`shift = true`): insert a leading solo page at the start of each normal-page run
 *   so subsequent pairings shift by one ((p0 solo), (p1,p2), (p3,p4)...). This aligns separated cross-page
 *   halves and moves binding margins into the middle spine gap like a real paper book.
 */
object DoublePageSpreadPlanner {

    fun plan(
        pageIndices: List<Int>,
        wideIndices: Set<Int>,
        shift: Boolean,
    ): List<Pair<Int, Int?>> {
        val result = mutableListOf<Pair<Int, Int?>>()
        val normalRun = ArrayList<Int>()

        fun flushNormalRun() {
            if (normalRun.isEmpty()) return
            val run = normalRun.toList()
            normalRun.clear()
            var i = 0
            if (shift) {
                result.add(run[0] to null)
                i = 1
            }
            while (i < run.size) {
                val first = run[i]
                val second = run.getOrNull(i + 1)
                if (second == null) {
                    result.add(first to null)
                    break
                }
                result.add(first to second)
                i += 2
            }
        }

        for (idx in pageIndices) {
            if (idx in wideIndices) {
                flushNormalRun()
                result.add(idx to null)
            } else {
                normalRun.add(idx)
            }
        }
        flushNormalRun()
        return result
    }
}

package app.copymanga.client.ui.detail

data class ResumeChapterInfo(
    val uuid: String,
    val name: String,
    val groupPathWord: String = "default",
    val lastPageRead: Int = 0,
    val isRead: Boolean = false,
)

data class ResumeChapterTarget(
    val chapterUuid: String,
    val chapterName: String,
    val startPage: Int,
    val ctaLabel: String,
)

/** Chapter directory main click: read chapters restart at page 0; partially read resume from last page. */
fun resolveChapterStartPage(
    chapterUuid: String,
    readUuids: Set<String>,
    lastPageByUuid: Map<String, Int>,
): Int = if (chapterUuid in readUuids) {
    0
} else {
    (lastPageByUuid[chapterUuid] ?: 0).coerceAtLeast(0)
}

/** Home / History dock resume for a media_history row (position_value is 1-based read page). */
fun resolveHistoryResumeStartPage(positionValue: Long, totalValue: Long): Int {
    val finished = totalValue > 0L && positionValue >= totalValue
    return if (finished) {
        0
    } else {
        (positionValue - 1L).coerceAtLeast(0L).toInt()
    }
}

/**
 * Computes primary CTA smart resume target independent of UI sort/group/chapter-type filters.
 * Caller passes the real ascending reading sequence for the preferred group (e.g. default/serial group).
 */
fun resolveResumeTarget(
    chaptersAscending: List<ResumeChapterInfo>,
    lastReadUuid: String?,
    lastReadFinished: Boolean,
): ResumeChapterTarget? {
    if (chaptersAscending.isEmpty()) return null
    val idx = chaptersAscending.indexOfFirst { it.uuid == lastReadUuid }
    if (idx < 0) {
        val first = chaptersAscending.first()
        return ResumeChapterTarget(
            chapterUuid = first.uuid,
            chapterName = first.name,
            startPage = 0,
            ctaLabel = if (first.name.isNotBlank()) "开始阅读 · ${first.name}" else "开始阅读",
        )
    }
    val current = chaptersAscending[idx]
    val finished = lastReadFinished || current.isRead
    if (!finished) {
        return ResumeChapterTarget(
            chapterUuid = current.uuid,
            chapterName = current.name,
            startPage = current.lastPageRead.coerceAtLeast(0),
            ctaLabel = if (current.name.isNotBlank()) "继续 · ${current.name}" else "继续阅读",
        )
    }
    // Current chapter finished -> advance to next chapter in the SAME group.
    val next = ((idx + 1) until chaptersAscending.size)
        .asSequence()
        .map { chaptersAscending[it] }
        .firstOrNull { it.groupPathWord == current.groupPathWord }
    if (next != null) {
        return ResumeChapterTarget(
            chapterUuid = next.uuid,
            chapterName = next.name,
            startPage = 0,
            ctaLabel = if (next.name.isNotBlank()) "继续阅读 · ${next.name}" else "继续阅读下一话",
        )
    }
    // No later chapter in same group: re-read last chapter from beginning.
    return ResumeChapterTarget(
        chapterUuid = current.uuid,
        chapterName = current.name,
        startPage = 0,
        ctaLabel = if (idx == chaptersAscending.lastIndex) "重温最后一话" else "重温本章",
    )
}

/** Continuous 0..1 top bar collapse progress based on LazyList first visible item. */
fun computeTopBarCollapseProgress(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    thresholdPx: Float = 260f,
): Float {
    if (firstVisibleItemIndex > 0) return 1f
    if (thresholdPx <= 0f) return 1f
    return (firstVisibleItemScrollOffset.coerceAtLeast(0) / thresholdPx).coerceIn(0f, 1f)
}

/** Local chapter filter by chapter name substring or 1-based chapter number. */
fun chapterMatchesQuery(chapterName: String, chapterIndex: Int, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    if (chapterName.contains(q, ignoreCase = true)) return true
    val oneBased = (chapterIndex + 1).toString()
    return oneBased == q || oneBased.contains(q)
}

data class BatchReadPlan(
    val toMarkRead: List<String>,
    val toMarkUnread: List<String>,
) {
    val changedCount: Int get() = toMarkRead.size + toMarkUnread.size

    /** Inverse plan restores exact prior read flags for every flipped chapter. */
    fun invert(): BatchReadPlan = BatchReadPlan(
        toMarkRead = toMarkUnread,
        toMarkUnread = toMarkRead,
    )
}

/** Computes minimal set of chapters whose read flag actually flips when applying targetRead. */
fun planBatchMarkRead(
    chapterUuids: List<String>,
    currentReadUuids: Set<String>,
    targetRead: Boolean,
): BatchReadPlan {
    val distinct = chapterUuids.distinct()
    val toMarkRead = if (targetRead) distinct.filter { it !in currentReadUuids } else emptyList()
    val toMarkUnread = if (targetRead) emptyList() else distinct.filter { it in currentReadUuids }
    return BatchReadPlan(toMarkRead = toMarkRead, toMarkUnread = toMarkUnread)
}

/** Picks visible chapter UUIDs not yet offline or queued, preserving visible UI order and optional limit. */
fun selectBatchDownloadUuids(
    visibleChapterUuids: List<String>,
    alreadyOfflineOrActiveUuids: Set<String>,
    limit: Int?,
): List<String> {
    val candidates = visibleChapterUuids
        .asSequence()
        .distinct()
        .filter { it !in alreadyOfflineOrActiveUuids }
    return if (limit == null) candidates.toList() else candidates.take(limit.coerceAtLeast(0)).toList()
}


data class ChapterSegment(
    val startChapterIndex: Int,
    val label: String,
)

/** Splits chapter list into 100-item segments like official "1-100 / 101-200 / ..." quick jump chips. */
fun buildChapterSegments(totalCount: Int, segmentSize: Int = 100): List<ChapterSegment> {
    if (segmentSize <= 0 || totalCount <= segmentSize) return emptyList()
    val result = ArrayList<ChapterSegment>()
    var start = 0
    while (start < totalCount) {
        result.add(ChapterSegment(startChapterIndex = start, label = "${start + 1}-${start + segmentSize}"))
        start += segmentSize
    }
    return result
}

/** Maps a segment's first chapter index to its LazyColumn item index for detail page layouts. */
fun resolveSegmentScrollIndex(
    startChapterIndex: Int,
    hasSegmentRow: Boolean,
    isGridMode: Boolean,
    gridColumns: Int,
    twoColumnList: Boolean,
    useTwoPane: Boolean,
): Int {
    val headerSlot = if (useTwoPane) 0 else 3
    val firstRowSlot = headerSlot + 1 + if (hasSegmentRow) 1 else 0
    val perRow = when {
        isGridMode -> gridColumns.coerceAtLeast(1)
        twoColumnList -> 2
        else -> 1
    }
    val rowOffset = startChapterIndex.coerceAtLeast(0) / perRow
    return firstRowSlot + rowOffset
}

package app.copymanga.client.ui.novel

import app.copymanga.core.network.dto.BookVolumeChapterMarkerDto

enum class NovelPageMode(
    val key: String,
    val label: String,
    val description: String,
) {
    SLIDE("slide", "左右平移", "经典横向平滑翻页"),
    COVER("cover", "覆盖翻页", "纸张层叠滑出"),
    NONE("none", "无动画", "点击瞬切，省电护眼"),
    SCROLL("scroll", "上下滚动", "长文连续滚动阅读"),
    ;

    val isPaged: Boolean get() = this != SCROLL

    companion object {
        fun fromKey(key: String?): NovelPageMode =
            entries.firstOrNull { it.key == key } ?: SLIDE
    }
}

data class NovelMeasuredLine(
    val endOffset: Int,
    val heightPx: Float,
)

data class NovelParagraphSlice(
    val paragraphIndex: Int,
    val text: String,
    val isParagraphStart: Boolean,
    val isParagraphEnd: Boolean,
)

data class NovelPage(
    val pageIndex: Int,
    val slices: List<NovelParagraphSlice>,
    val isFirstPage: Boolean = false,
    val isLastPage: Boolean = false,
) {
    val firstParagraphIndex: Int
        get() = slices.firstOrNull()?.paragraphIndex ?: 0

    val lastParagraphIndex: Int
        get() = slices.lastOrNull()?.paragraphIndex ?: 0
}

object NovelPaginationEngine {

    fun formatParagraph(raw: String, firstLineIndent: Boolean): String {
        return if (firstLineIndent && !raw.startsWith("\u3000")) {
            "\u3000\u3000$raw"
        } else {
            raw
        }
    }

    /**
     * Splits [paragraphs] into screen-fitted [NovelPage]s using [measureLineEndOffsets] so that
     * no line is ever clipped mid-height and long paragraphs split cleanly across pages.
     */
    fun paginate(
        paragraphs: List<String>,
        firstLineIndent: Boolean,
        pageHeightPx: Float,
        lineHeightPx: Float,
        paragraphSpacingPx: Float,
        firstPageHeaderReservePx: Float = 0f,
        measureLines: (String) -> List<NovelMeasuredLine>,
    ): List<NovelPage> {
        if (paragraphs.isEmpty()) {
            return listOf(
                NovelPage(
                    pageIndex = 0,
                    slices = emptyList(),
                    isFirstPage = true,
                    isLastPage = true,
                ),
            )
        }
        val safePageHeight = pageHeightPx.coerceAtLeast(1f)
        val safeLineHeight = lineHeightPx.coerceAtLeast(1f)
        val safeParaSpacing = paragraphSpacingPx.coerceAtLeast(0f)

        val pages = ArrayList<MutableList<NovelParagraphSlice>>(32)
        var currentSlices = mutableListOf<NovelParagraphSlice>()
        var usedHeight = firstPageHeaderReservePx.coerceIn(0f, safePageHeight * 0.45f)

        fun flushPage() {
            pages.add(currentSlices)
            currentSlices = mutableListOf()
            usedHeight = 0f
        }

        for (paraIdx in paragraphs.indices) {
            val displayText = formatParagraph(paragraphs[paraIdx], firstLineIndent)
            val measured = measureLines(displayText)
            val lines = if (measured.isEmpty()) {
                listOf(NovelMeasuredLine(displayText.length, safeLineHeight))
            } else {
                measured
            }

            var lineIdx = 0
            var charStart = 0

            while (lineIdx < lines.size) {
                val gap = if (currentSlices.isEmpty()) 0f else safeParaSpacing
                val remaining = safePageHeight - usedHeight - gap

                var takeLines = 0
                var takenHeight = 0f
                while (lineIdx + takeLines < lines.size) {
                    val h = lines[lineIdx + takeLines].heightPx.coerceAtLeast(1f)
                    if (takenHeight + h <= remaining + 0.5f) {
                        takenHeight += h
                        takeLines++
                    } else {
                        break
                    }
                }

                if (takeLines <= 0) {
                    if (currentSlices.isNotEmpty() || (pages.isEmpty() && usedHeight > 0f)) {
                        flushPage()
                        continue
                    }
                    // Guarantee progress on a fresh page even if a single line exceeds page height
                    takeLines = 1
                    takenHeight = lines[lineIdx].heightPx.coerceAtLeast(1f)
                }

                val endChar = lines[lineIdx + takeLines - 1].endOffset.coerceIn(charStart, displayText.length)
                val sliceText = displayText.substring(charStart, endChar)

                currentSlices.add(
                    NovelParagraphSlice(
                        paragraphIndex = paraIdx,
                        text = sliceText,
                        isParagraphStart = lineIdx == 0,
                        isParagraphEnd = (lineIdx + takeLines) >= lines.size,
                    ),
                )
                usedHeight += gap + takenHeight
                lineIdx += takeLines
                charStart = endChar

                if (lineIdx < lines.size) {
                    flushPage()
                }
            }
        }

        if (currentSlices.isNotEmpty() || pages.isEmpty()) {
            pages.add(currentSlices)
        }

        val lastIdx = pages.lastIndex
        return pages.mapIndexed { idx, slices ->
            NovelPage(
                pageIndex = idx,
                slices = slices,
                isFirstPage = idx == 0,
                isLastPage = idx == lastIdx,
            )
        }
    }

    /**
     * Finds the page index containing [paragraphIndex], preserving position across
     * mode switches, typography changes, and TOC jumps.
     */
    fun findPageForParagraph(pages: List<NovelPage>, paragraphIndex: Int): Int {
        if (pages.isEmpty()) return 0
        val clamped = paragraphIndex.coerceAtLeast(0)
        var best = 0
        for (i in pages.indices) {
            val page = pages[i]
            if (page.slices.isEmpty()) continue
            if (clamped in page.firstParagraphIndex..page.lastParagraphIndex) {
                return i
            }
            if (page.firstParagraphIndex <= clamped) {
                best = i
            } else {
                break
            }
        }
        return best.coerceIn(0, pages.lastIndex)
    }

    fun resolveChapterParagraphIndex(
        marker: BookVolumeChapterMarkerDto,
        rawLineToParagraphIndex: IntArray,
        paragraphCount: Int,
    ): Int {
        val maxPara = (paragraphCount - 1).coerceAtLeast(0)
        return if (rawLineToParagraphIndex.isNotEmpty()) {
            val rawLine = marker.startLines.coerceIn(0, rawLineToParagraphIndex.lastIndex)
            rawLineToParagraphIndex[rawLine].coerceIn(0, maxPara)
        } else {
            marker.startLines.coerceIn(0, maxPara)
        }
    }

    fun findActiveChapterIndex(
        chapters: List<BookVolumeChapterMarkerDto>,
        rawLineToParagraphIndex: IntArray,
        paragraphCount: Int,
        currentParagraphIndex: Int,
    ): Int {
        if (chapters.isEmpty()) return -1
        var active = 0
        for (i in chapters.indices) {
            val para = resolveChapterParagraphIndex(chapters[i], rawLineToParagraphIndex, paragraphCount)
            if (para <= currentParagraphIndex) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    /**
     * Returns the paragraph index of the previous sub-chapter inside the current volume,
     * or null if already at the first sub-chapter (caller can then jump to previous volume).
     */
    fun findPrevChapterParagraph(
        chapters: List<BookVolumeChapterMarkerDto>,
        rawLineToParagraphIndex: IntArray,
        paragraphCount: Int,
        currentParagraphIndex: Int,
    ): Int? {
        if (chapters.size <= 1) return null
        val activeIdx = findActiveChapterIndex(
            chapters = chapters,
            rawLineToParagraphIndex = rawLineToParagraphIndex,
            paragraphCount = paragraphCount,
            currentParagraphIndex = currentParagraphIndex,
        )
        if (activeIdx <= 0) return null
        return resolveChapterParagraphIndex(
            marker = chapters[activeIdx - 1],
            rawLineToParagraphIndex = rawLineToParagraphIndex,
            paragraphCount = paragraphCount,
        )
    }

    /**
     * Returns the paragraph index of the next sub-chapter inside the current volume,
     * or null if already at the last sub-chapter (caller can then jump to next volume).
     */
    fun findNextChapterParagraph(
        chapters: List<BookVolumeChapterMarkerDto>,
        rawLineToParagraphIndex: IntArray,
        paragraphCount: Int,
        currentParagraphIndex: Int,
    ): Int? {
        if (chapters.size <= 1) return null
        val activeIdx = findActiveChapterIndex(
            chapters = chapters,
            rawLineToParagraphIndex = rawLineToParagraphIndex,
            paragraphCount = paragraphCount,
            currentParagraphIndex = currentParagraphIndex,
        )
        if (activeIdx < 0 || activeIdx >= chapters.lastIndex) return null
        return resolveChapterParagraphIndex(
            marker = chapters[activeIdx + 1],
            rawLineToParagraphIndex = rawLineToParagraphIndex,
            paragraphCount = paragraphCount,
        )
    }
}

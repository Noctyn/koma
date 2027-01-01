package app.copymanga.feature.reader

/**
 * Pure same-group-first chapter neighbor resolver.
 * Input `chapters` is an ordered list of `(chapterUuid, groupPathWord)` pairs.
 *
 * Rules:
 * - Prefer the previous/next neighbor inside the current chapter's `groupPathWord` sequence
 *   so serial (default) chapters never spill into tankobon/volume groups (and vice versa).
 * - Only when reaching the group's boundary (or chapter not in list / empty list) fall back to
 *   `apiPrevUuid` / `apiNextUuid`.
 */
object ChapterSequenceResolver {

    fun resolvePrevChapterUuid(
        chapters: List<Pair<String, String>>,
        currentUuid: String,
        sessionGroupPathWord: String,
        apiPrevUuid: String?,
    ): String? = resolveNeighbor(
        chapters = chapters,
        currentUuid = currentUuid,
        sessionGroupPathWord = sessionGroupPathWord,
        apiFallbackUuid = apiPrevUuid,
        forward = false,
    )

    fun resolveNextChapterUuid(
        chapters: List<Pair<String, String>>,
        currentUuid: String,
        sessionGroupPathWord: String,
        apiNextUuid: String?,
    ): String? = resolveNeighbor(
        chapters = chapters,
        currentUuid = currentUuid,
        sessionGroupPathWord = sessionGroupPathWord,
        apiFallbackUuid = apiNextUuid,
        forward = true,
    )

    private fun resolveNeighbor(
        chapters: List<Pair<String, String>>,
        currentUuid: String,
        sessionGroupPathWord: String,
        apiFallbackUuid: String?,
        forward: Boolean,
    ): String? {
        val cleanApiFallback = apiFallbackUuid?.takeIf { it.isNotBlank() && it != currentUuid }
        if (chapters.isEmpty() || currentUuid.isBlank()) return cleanApiFallback

        val fallbackGroup = sessionGroupPathWord.ifBlank { "default" }
        fun groupOf(ref: Pair<String, String>): String = ref.second.ifBlank { fallbackGroup }

        val currentRef = chapters.firstOrNull { it.first == currentUuid } ?: return cleanApiFallback
        val effectiveGroup = groupOf(currentRef)
        val groupSequence = chapters
            .asSequence()
            .filter { groupOf(it) == effectiveGroup }
            .map { it.first }
            .distinct()
            .toList()

        val pos = groupSequence.indexOf(currentUuid)
        if (pos < 0) return cleanApiFallback

        val neighborIdx = if (forward) pos + 1 else pos - 1
        if (neighborIdx !in groupSequence.indices) return cleanApiFallback

        val candidate = groupSequence[neighborIdx]
        return if (candidate.isNotBlank() && candidate != currentUuid) candidate else cleanApiFallback
    }
}

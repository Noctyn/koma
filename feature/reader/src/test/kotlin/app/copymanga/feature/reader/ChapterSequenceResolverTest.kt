package app.copymanga.feature.reader

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChapterSequenceResolverTest {

    private val chapters = listOf(
        "s1" to "default",
        "s2" to "default",
        "s3" to "default",
        "t1" to "tankobon",
        "t2" to "tankobon",
    )

    @Test
    fun `same group moves to immediate neighbors and ignores api uuids`() {
        assertEquals(
            "s2",
            ChapterSequenceResolver.resolveNextChapterUuid(chapters, "s1", "default", apiNextUuid = "api_next"),
        )
        assertEquals(
            "s2",
            ChapterSequenceResolver.resolvePrevChapterUuid(chapters, "s3", "default", apiPrevUuid = "api_prev"),
        )
        assertEquals(
            "t2",
            ChapterSequenceResolver.resolveNextChapterUuid(chapters, "t1", "tankobon", apiNextUuid = "api_t"),
        )
    }

    @Test
    fun `serial group tail never crosses into tankobon head in raw list`() {
        // Even though t1 immediately follows s3 in the raw concatenated list, group tail must fall back to API uuid.
        assertEquals(
            "s3_online_next",
            ChapterSequenceResolver.resolveNextChapterUuid(chapters, "s3", "default", apiNextUuid = "s3_online_next"),
        )
        assertEquals(
            null,
            ChapterSequenceResolver.resolveNextChapterUuid(chapters, "s3", "default", apiNextUuid = null),
        )
    }

    @Test
    fun `group head falls back to apiPrevUuid not preceding group tail`() {
        assertEquals(
            "t1_online_prev",
            ChapterSequenceResolver.resolvePrevChapterUuid(chapters, "t1", "tankobon", apiPrevUuid = "t1_online_prev"),
        )
        assertEquals(
            null,
            ChapterSequenceResolver.resolvePrevChapterUuid(chapters, "t1", "tankobon", apiPrevUuid = null),
        )
    }

    @Test
    fun `not in list or blank group references fall back safely`() {
        assertEquals(
            "api_next_u",
            ChapterSequenceResolver.resolveNextChapterUuid(chapters, "not_in_list", "default", apiNextUuid = "api_next_u"),
        )
        assertEquals(
            "api_prev_u",
            ChapterSequenceResolver.resolvePrevChapterUuid(chapters, "not_in_list", "default", apiPrevUuid = "api_prev_u"),
        )
        val blankGroupList = listOf("a" to "", "b" to "")
        assertEquals(
            "b",
            ChapterSequenceResolver.resolveNextChapterUuid(blankGroupList, "a", "default", apiNextUuid = "api"),
        )
        assertEquals(
            null,
            ChapterSequenceResolver.resolvePrevChapterUuid(chapters, "", "default", apiPrevUuid = null),
        )
    }

    @Test
    fun `empty list never crashes and handles null or blank api fallback`() {
        assertEquals(
            "n1",
            ChapterSequenceResolver.resolveNextChapterUuid(emptyList(), "cur", "default", apiNextUuid = "n1"),
        )
        assertEquals(
            null,
            ChapterSequenceResolver.resolveNextChapterUuid(emptyList(), "cur", "default", apiNextUuid = ""),
        )
        assertEquals(
            null,
            ChapterSequenceResolver.resolvePrevChapterUuid(emptyList(), "cur", "default", apiPrevUuid = null),
        )
    }
}

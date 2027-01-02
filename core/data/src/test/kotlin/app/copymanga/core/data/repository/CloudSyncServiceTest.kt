package app.copymanga.core.data.repository

import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.network.dto.BrowseComicItemDto
import app.copymanga.core.network.dto.CollectComicItemDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.network.dto.PagedResults
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class CloudSyncServiceTest {

    @Test
    fun `syncAll rejects when user is not logged in`() = runBlocking {
        val service = CloudSyncService(
            isLoggedIn = { false },
            fetchCollectedComics = { _, _ -> PagedResults() },
            fetchComicUuid = { "" },
            pushCollectComic = {},
            fetchBrowseComics = { _, _ -> PagedResults() },
            loadLocalComicFavorites = { emptyList() },
            saveLocalComicFavorite = { _, _, _, _, _, _, _, _, _ -> },
            saveTagsBatch = {},
            getLocalComicHistory = { null },
            saveLocalComicHistory = { _, _, _, _, _, _, _, _ -> },
        )
        shouldThrow<IllegalStateException> {
            service.syncAll()
        }
        Unit
    }

    @Test
    fun `syncAll pulls cloud-only comics, pushes local-only comics, and merges newer cloud history`() = runBlocking {
        val pushedIds = mutableListOf<String>()
        val pulledPaths = mutableListOf<String>()
        val savedTags = mutableMapOf<String, List<String>>()
        val mergedHistoryPaths = mutableListOf<String>()

        val localItem = Bookshelf_item(
            media_type = MediaType.COMIC.value,
            path_word = "local-comic",
            uuid = "local-uuid-1",
            title = "本地漫画",
            cover = "",
            author = "",
            status = 0L,
            favorite = 1L,
            category_id = 3L,
            last_chapter_name = "第 2 话",
            added_at = 100L,
            updated_at = 200L,
        )
        val localHistory = mapOf(
            "local-comic" to Media_history(
                media_type = MediaType.COMIC.value,
                path_word = "local-comic",
                title = "本地漫画",
                cover = "",
                item_id = "ch-9",
                item_name = "第 9 话",
                position_value = 10L,
                total_value = 20L,
                updated_at = Long.MAX_VALUE / 2,
            ),
        )

        val service = CloudSyncService(
            isLoggedIn = { true },
            fetchCollectedComics = { _, _ ->
                PagedResults(
                    total = 1,
                    list = listOf(
                        CollectComicItemDto(
                            comic = ComicSummaryDto(
                                uuid = "cloud-uuid-1",
                                name = "云端漫画",
                                pathWord = "cloud-comic",
                                theme = listOf(NamedPathDto(name = "奇幻", pathWord = "qihuan")),
                                lastChapterName = "第 5 话",
                                datetimeUpdated = "2027-01-02",
                            ),
                        ),
                    ),
                )
            },
            fetchComicUuid = { "" },
            pushCollectComic = { comicId -> pushedIds += comicId },
            fetchBrowseComics = { _, _ ->
                PagedResults(
                    total = 2,
                    list = listOf(
                        BrowseComicItemDto(
                            comic = ComicSummaryDto(pathWord = "cloud-comic", name = "云端漫画"),
                            lastChapterId = "ch-5",
                            lastChapterName = "第 5 话",
                            datetimeUpdated = "2027-01-02 12:00:00",
                        ),
                        BrowseComicItemDto(
                            comic = ComicSummaryDto(pathWord = "local-comic", name = "本地漫画"),
                            lastChapterId = "ch-1",
                            lastChapterName = "第 1 话",
                            datetimeUpdated = "2020-01-01 00:00:00",
                        ),
                    ),
                )
            },
            loadLocalComicFavorites = { listOf(localItem) },
            saveLocalComicFavorite = { pathWord, _, _, _, _, _, _, _, _ -> pulledPaths += pathWord },
            saveTagsBatch = { savedTags.putAll(it) },
            getLocalComicHistory = { pathWord -> localHistory[pathWord] },
            saveLocalComicHistory = { pathWord, _, _, _, _, _, _, _ -> mergedHistoryPaths += pathWord },
        )

        val summary = service.syncAll()

        summary.pulledToLocal shouldBe 1
        summary.pushedToCloud shouldBe 1
        summary.historyMerged shouldBe 1
        pulledPaths shouldBe listOf("cloud-comic")
        pushedIds shouldBe listOf("local-uuid-1")
        savedTags["comic:cloud-comic"] shouldBe listOf("奇幻")
        mergedHistoryPaths shouldBe listOf("cloud-comic")
    }
}

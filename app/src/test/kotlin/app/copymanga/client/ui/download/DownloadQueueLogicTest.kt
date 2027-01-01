package app.copymanga.client.ui.download

import app.copymanga.core.data.db.Download_task
import app.copymanga.core.data.repository.DownloadStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadQueueLogicTest {

    private fun task(
        id: Long,
        pathWord: String,
        itemName: String = "第1话",
        status: DownloadStatus,
    ) = Download_task(
        id = id,
        media_type = "comic",
        path_word = pathWord,
        item_id = "ch$id",
        item_name = itemName,
        status = status.value.toLong(),
        downloaded_count = 3L,
        total_count = 10L,
        local_dir = "",
        updated_at = id * 100,
    )

    @Test
    fun groupsByPathWordAndResolvesTitlesWithFallback() {
        val tasks = listOf(
            task(1, "comic-a", "第1话", DownloadStatus.DONE),
            task(2, "comic-a", "第2话", DownloadStatus.DOWNLOADING),
            task(3, "comic-b", "第3话", DownloadStatus.ERROR),
        )
        val groups = groupDownloadTasks(
            tasks = tasks,
            filter = DownloadQueueFilter.ALL,
            titlesByPath = mapOf("comic-a" to "某漫画标题"),
            coversByPath = mapOf("comic-a" to "https://cover/a.jpg"),
        )
        assertEquals(2, groups.size)
        assertEquals("comic-a", groups[0].pathWord)
        assertEquals("某漫画标题", groups[0].title)
        assertEquals(2, groups[0].tasks.size)
        assertEquals(1, groups[0].doneCount)
        assertEquals(1, groups[0].activeCount)
        // Unknown metadata falls back to pathWord, not chapter name
        assertEquals("comic-b", groups[1].title)
        assertEquals(1, groups[1].failedCount)
    }

    @Test
    fun filtersActiveIncludesQueuedAndDownloading() {
        val tasks = listOf(
            task(1, "a", status = DownloadStatus.QUEUED),
            task(2, "b", status = DownloadStatus.DOWNLOADING),
            task(3, "c", status = DownloadStatus.DONE),
            task(4, "d", status = DownloadStatus.ERROR),
        )
        assertEquals(4, filterDownloadTasks(tasks, DownloadQueueFilter.ALL).size)
        assertEquals(2, filterDownloadTasks(tasks, DownloadQueueFilter.ACTIVE).size)
        assertEquals(1, filterDownloadTasks(tasks, DownloadQueueFilter.DONE).size)
        val retry = resolveFailedRetryTasks(tasks)
        assertEquals(1, retry.size)
        assertEquals("d", retry.first().path_word)
        assertTrue(DownloadQueueFilter.ACTIVE.statuses.contains(DownloadStatus.QUEUED))
    }

    @Test
    fun storageSizeFormatsReadableUnits() {
        assertEquals("0 B", formatStorageSize(0L))
        assertEquals("1.0 KB", formatStorageSize(1024L))
        assertEquals("2.5 MB", formatStorageSize(2L * 1024 * 1024 + 512 * 1024))
    }
}

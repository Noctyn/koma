package app.copymanga.core.data.download

import android.content.Context
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ChapterStorageTest {

    @TempDir
    lateinit var tempDir: File

    private fun createStorage(): ChapterStorage {
        val filesDir = File(tempDir, "files").apply { mkdirs() }
        val cacheDir = File(tempDir, "cache").apply { mkdirs() }
        val ctx = mockk<Context>()
        every { ctx.applicationContext } returns ctx
        every { ctx.filesDir } returns filesDir
        every { ctx.cacheDir } returns cacheDir
        return ChapterStorage(ctx)
    }

    @Test
    fun `offline chapter lifecycle tracks completion, page ordering, summary, and deletion`() {
        val storage = createStorage()
        storage.isChapterDownloaded("comic-a", "ch-1").shouldBeFalse()
        storage.getOfflineStorageSummary() shouldBe (0 to 0L)

        val p1 = storage.getOfflinePageFile("comic-a", "ch-1", 1).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(128) { 1 })
        }
        val p0 = storage.getOfflinePageFile("comic-a", "ch-1", 0).apply {
            writeBytes(ByteArray(64) { 2 })
        }
        // Empty 0-byte file should be ignored by page count/listing
        storage.getOfflinePageFile("comic-a", "ch-1", 2).writeBytes(ByteArray(0))

        storage.getOfflinePageCount("comic-a", "ch-1") shouldBe 2
        val files = storage.getOfflinePageFiles("comic-a", "ch-1")
        files shouldHaveSize 2
        files.map { it.name } shouldBe listOf(p0.name, p1.name)

        storage.isChapterDownloaded("comic-a", "ch-1").shouldBeFalse()
        storage.markChapterComplete("comic-a", "ch-1")
        storage.isChapterDownloaded("comic-a", "ch-1").shouldBeTrue()

        val (count, bytes) = storage.getOfflineStorageSummary()
        count shouldBe 1
        (bytes >= 192L).shouldBeTrue()

        storage.deleteOfflineChapter("comic-a", "ch-1").shouldBeTrue()
        storage.isChapterDownloaded("comic-a", "ch-1").shouldBeFalse()
        storage.getOfflineStorageSummary() shouldBe (0 to 0L)
    }

    @Test
    fun `path segments are sanitized against path traversal`() {
        val storage = createStorage()
        val dir = storage.getOfflineChapterDir("../evil/comic", "..")
        val canonicalRoot = File(tempDir, "files/downloads/comic").canonicalPath
        dir.canonicalPath.startsWith(canonicalRoot).shouldBeTrue()
    }

    @Test
    fun `clearChapterCache removes only target chapter cache`() {
        val storage = createStorage()
        val f1 = storage.getCachePageFile("comic-a", "ch-1", "1500", 0).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(32) { 3 })
        }
        val f2 = storage.getCachePageFile("comic-a", "ch-2", "1500", 0).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(32) { 4 })
        }

        storage.clearChapterCache("comic-a", "ch-1")
        f1.exists().shouldBeFalse()
        f2.exists().shouldBeTrue()

        storage.clearAllReaderCache()
        f2.exists().shouldBeFalse()
    }
}

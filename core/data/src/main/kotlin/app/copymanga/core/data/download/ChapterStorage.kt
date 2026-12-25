package app.copymanga.core.data.download

import android.content.Context
import java.io.File

/**
 * Manages persistent offline downloaded comic chapters and bounded disk cache for reader pages.
 */
class ChapterStorage(context: Context) {

    private val appContext = context.applicationContext

    private val offlineRoot: File
        get() = File(appContext.filesDir, "downloads/comic").apply { mkdirs() }

    private val cacheRoot: File
        get() = File(appContext.cacheDir, "reader_pages").apply { mkdirs() }

    private fun sanitize(segment: String): String =
        segment.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "_" }

    fun getOfflineChapterDir(comicPathWord: String, chapterUuid: String): File {
        return File(File(offlineRoot, sanitize(comicPathWord)), sanitize(chapterUuid))
    }

    fun getOfflinePageFile(comicPathWord: String, chapterUuid: String, pageIndex: Int): File {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid)
        return File(dir, "%04d.img".format(pageIndex))
    }

    fun isChapterDownloaded(comicPathWord: String, chapterUuid: String): Boolean {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid)
        return File(dir, COMPLETE_MARKER).exists()
    }

    fun getOfflinePageCount(comicPathWord: String, chapterUuid: String): Int {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid)
        if (!dir.exists()) return 0
        return dir.listFiles()?.count { it.name.endsWith(".img") && it.length() > 0L } ?: 0
    }

    fun getOfflinePageFiles(comicPathWord: String, chapterUuid: String): List<File> {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid)
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.name.endsWith(".img") && it.length() > 0L }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    fun markChapterComplete(comicPathWord: String, chapterUuid: String) {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid).apply { mkdirs() }
        File(dir, COMPLETE_MARKER).writeText(System.currentTimeMillis().toString())
    }

    fun deleteOfflineChapter(comicPathWord: String, chapterUuid: String): Boolean {
        return getOfflineChapterDir(comicPathWord, chapterUuid).deleteRecursively()
    }

    fun getCacheChapterDir(comicPathWord: String, chapterUuid: String, qualityKey: String): File {
        return File(
            File(File(cacheRoot, sanitize(comicPathWord)), sanitize(chapterUuid)),
            sanitize(qualityKey),
        )
    }

    fun getCachePageFile(
        comicPathWord: String,
        chapterUuid: String,
        qualityKey: String,
        pageIndex: Int,
    ): File {
        val dir = getCacheChapterDir(comicPathWord, chapterUuid, qualityKey)
        return File(dir, "%04d.img".format(pageIndex))
    }

    fun clearChapterCache(comicPathWord: String, chapterUuid: String) {
        File(File(cacheRoot, sanitize(comicPathWord)), sanitize(chapterUuid)).deleteRecursively()
    }

    fun clearAllReaderCache() {
        cacheRoot.deleteRecursively()
        cacheRoot.mkdirs()
    }

    /**
     * Keeps reader page cache under [maxBytes] (default 300 MB) by evicting oldest chapter folders.
     */
    fun pruneCacheIfNeeded(maxBytes: Long = DEFAULT_MAX_CACHE_BYTES) {
        val root = cacheRoot
        if (!root.exists()) return
        val chapterDirs = root.listFiles()
            ?.flatMap { comicDir -> comicDir.listFiles()?.toList().orEmpty() }
            .orEmpty()
        var total = 0L
        val sizedDirs = chapterDirs.map { dir ->
            val size = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            total += size
            dir to size
        }.sortedBy { (dir, _) -> dir.lastModified() }

        if (total <= maxBytes) return
        val target = (maxBytes * 0.75).toLong()
        for ((dir, size) in sizedDirs) {
            if (total <= target) break
            if (dir.deleteRecursively()) {
                total -= size
            }
        }
    }

    companion object {
        private const val COMPLETE_MARKER = ".complete"
        private const val DEFAULT_MAX_CACHE_BYTES = 300L * 1024L * 1024L
    }
}

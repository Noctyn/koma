package app.copymanga.core.data.download

import android.content.Context
import java.io.File

/**
 * Manages persistent offline downloaded comic chapters and bounded disk cache for reader pages.
 */
class ChapterStorage(context: Context) {

    private val appContext = context.applicationContext
    private val pruneLock = Any()

    private val offlineRoot: File = File(appContext.filesDir, "downloads/comic")
    private val cacheRoot: File = File(appContext.cacheDir, "reader_pages")
    private val processedRoot: File = File(appContext.cacheDir, "reader_processed")
    private val shareRoot: File = File(appContext.cacheDir, "reader_share")

    private fun sanitize(segment: String): String {
        val cleaned = segment
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trimStart('.')
        return if (cleaned.isBlank() || cleaned == "." || cleaned == "..") "_" else cleaned
    }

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

    /**
         * Returns Pair(completeOfflineChapterCount, totalOfflineBytes) on the calling thread.
         * Call from an IO dispatcher. Never mutates files.
         */
    fun getOfflineStorageSummary(): Pair<Int, Long> {
        val root = offlineRoot
        if (!root.exists()) return 0 to 0L
        var chapterCount = 0
        var totalBytes = 0L
        root.listFiles()?.forEach { comicDir ->
            if (comicDir.isDirectory) {
                comicDir.listFiles()?.forEach { chapterDir ->
                    if (chapterDir.isDirectory) {
                        if (File(chapterDir, COMPLETE_MARKER).exists()) chapterCount++
                        chapterDir.walkTopDown().forEach { f ->
                            if (f.isFile) totalBytes += f.length()
                        }
                    }
                }
            }
        }
        return chapterCount to totalBytes
    }

    fun markChapterComplete(comicPathWord: String, chapterUuid: String) {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid).apply { mkdirs() }
        File(dir, COMPLETE_MARKER).writeText(System.currentTimeMillis().toString())
    }

    fun deleteOfflineChapter(comicPathWord: String, chapterUuid: String): Boolean {
        val dir = getOfflineChapterDir(comicPathWord, chapterUuid)
        val deleted = dir.deleteRecursively()
        pruneEmptyParent(dir.parentFile, offlineRoot)
        return deleted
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
        val dir = File(File(cacheRoot, sanitize(comicPathWord)), sanitize(chapterUuid))
        dir.deleteRecursively()
        pruneEmptyParent(dir.parentFile, cacheRoot)
    }

    fun clearAllReaderCache() {
        synchronized(pruneLock) {
            cacheRoot.deleteRecursively()
            processedRoot.deleteRecursively()
            shareRoot.deleteRecursively()
        }
    }

    /**
     * Keeps reader page cache under [maxBytes] (default 300 MB) by evicting least-recently-updated
     * chapter folders, and caps auxiliary processed/share caches.
     */
    fun pruneCacheIfNeeded(maxBytes: Long = DEFAULT_MAX_CACHE_BYTES) {
        synchronized(pruneLock) {
            pruneDirectoryByLru(processedRoot, MAX_PROCESSED_CACHE_BYTES)
            pruneDirectoryByLru(shareRoot, MAX_SHARE_CACHE_BYTES)

            if (!cacheRoot.exists()) return
            val chapterDirs = cacheRoot.listFiles()
                ?.flatMap { comicDir -> comicDir.listFiles()?.toList().orEmpty() }
                .orEmpty()
            var total = 0L
            data class ChapterStat(val dir: File, val size: Long, val latestModified: Long)
            val sizedDirs = chapterDirs.map { dir ->
                var size = 0L
                var latest = dir.lastModified()
                dir.walkTopDown().forEach { f ->
                    if (f.isFile) {
                        size += f.length()
                        val lm = f.lastModified()
                        if (lm > latest) latest = lm
                    }
                }
                total += size
                ChapterStat(dir, size, latest)
            }.sortedBy { it.latestModified }

            if (total <= maxBytes) return
            val target = (maxBytes * 0.75).toLong()
            for (stat in sizedDirs) {
                if (total <= target) break
                if (stat.dir.deleteRecursively()) {
                    total -= stat.size
                    pruneEmptyParent(stat.dir.parentFile, cacheRoot)
                }
            }
        }
    }

    private fun pruneDirectoryByLru(root: File, maxBytes: Long) {
        if (!root.exists()) return
        val files = root.listFiles()?.filter { it.isFile }.orEmpty()
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return
        val target = (maxBytes * 0.6).toLong()
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= target) break
            val len = file.length()
            if (file.delete()) {
                total -= len
            }
        }
    }

    private fun pruneEmptyParent(parent: File?, stopAt: File) {
        if (parent == null || parent == stopAt) return
        if (parent.isDirectory && parent.listFiles().isNullOrEmpty()) {
            parent.delete()
        }
    }

    companion object {
        private const val COMPLETE_MARKER = ".complete"
        private const val DEFAULT_MAX_CACHE_BYTES = 300L * 1024L * 1024L
        private const val MAX_PROCESSED_CACHE_BYTES = 80L * 1024L * 1024L
        private const val MAX_SHARE_CACHE_BYTES = 20L * 1024L * 1024L
    }
}

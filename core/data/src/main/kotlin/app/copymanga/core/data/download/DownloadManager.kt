package app.copymanga.core.data.download

import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaCdnInterceptor
import app.copymanga.core.network.core.CopyMangaCrypto
import app.copymanga.core.network.core.CopyMangaPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight coroutine-based offline download engine for CopyManga comic chapters.
 * Downloads pages concurrently (up to 3 per chapter), writes atomically into [ChapterStorage],
 * and updates live progress in SQLDelight via [DownloadRepository].
 */
class DownloadManager(
    private val apiService: CopyMangaApiService,
    private val baseClient: OkHttpClient,
    private val preferences: CopyMangaPreferences,
    private val storage: ChapterStorage,
    private val repository: DownloadRepository,
) {
    private data class RequestItem(
        val comicPathWord: String,
        val chapterUuid: String,
        val chapterName: String,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<RequestItem>(Channel.UNLIMITED)
    private val activeKeys = ConcurrentHashMap.newKeySet<String>()
    private val cancelledKeys = ConcurrentHashMap.newKeySet<String>()

    private val imageClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .addInterceptor(CopyMangaCdnInterceptor(preferences))
            .build()
    }

    init {
        scope.launch {
            for (item in queue) {
                val key = keyOf(item.comicPathWord, item.chapterUuid)
                if (cancelledKeys.remove(key)) {
                    activeKeys.remove(key)
                    continue
                }
                try {
                    downloadComicChapter(item)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Timber.w(e, "Failed downloading chapter ${item.comicPathWord}/${item.chapterUuid}")
                    runCatching {
                        repository.updateStatus(
                            type = MediaType.COMIC,
                            pathWord = item.comicPathWord,
                            itemId = item.chapterUuid,
                            status = DownloadStatus.ERROR,
                        )
                    }
                } finally {
                    activeKeys.remove(key)
                }
            }
        }
    }

    fun isChapterDownloaded(comicPathWord: String, chapterUuid: String): Boolean {
        return storage.isChapterDownloaded(comicPathWord, chapterUuid)
    }

    fun enqueueComicChapter(
        comicPathWord: String,
        chapterUuid: String,
        chapterName: String,
    ) {
        if (storage.isChapterDownloaded(comicPathWord, chapterUuid)) return
        val key = keyOf(comicPathWord, chapterUuid)
        cancelledKeys.remove(key)
        if (!activeKeys.add(key)) return

        scope.launch {
            val localDir = storage.getOfflineChapterDir(comicPathWord, chapterUuid).absolutePath
            repository.enqueue(
                type = MediaType.COMIC,
                pathWord = comicPathWord,
                itemId = chapterUuid,
                itemName = chapterName,
                localDir = localDir,
            )
            queue.send(RequestItem(comicPathWord, chapterUuid, chapterName))
        }
    }

    fun deleteDownload(comicPathWord: String, chapterUuid: String) {
        val key = keyOf(comicPathWord, chapterUuid)
        cancelledKeys.add(key)
        scope.launch {
            storage.deleteOfflineChapter(comicPathWord, chapterUuid)
            repository.deleteTask(MediaType.COMIC, comicPathWord, chapterUuid)
        }
    }

    private suspend fun downloadComicChapter(item: RequestItem) {
        val key = keyOf(item.comicPathWord, item.chapterUuid)
        val content = apiService.getChapterContent(item.comicPathWord, item.chapterUuid)
        val ordered = CopyMangaCrypto.reorderByWords(content.chapter.contents, content.chapter.words)
        val total = ordered.size
        if (total == 0) {
            repository.updateStatus(MediaType.COMIC, item.comicPathWord, item.chapterUuid, DownloadStatus.ERROR)
            return
        }

        val chapterDir = storage.getOfflineChapterDir(item.comicPathWord, item.chapterUuid).apply { mkdirs() }
        repository.updateProgress(
            type = MediaType.COMIC,
            pathWord = item.comicPathWord,
            itemId = item.chapterUuid,
            status = DownloadStatus.DOWNLOADING,
            downloadedCount = 0L,
            totalCount = total.toLong(),
        )

        val quality = preferences.imageQuality().get()
        val useWebp = preferences.useWebp().get()
        val customHost = preferences.imageHost().get()

        val doneCounter = AtomicInteger(0)
        val semaphore = Semaphore(3)

        coroutineScope {
            val jobs = ordered.mapIndexed { idx, img ->
                async {
                    if (cancelledKeys.contains(key)) return@async false
                    val targetFile = storage.getOfflinePageFile(item.comicPathWord, item.chapterUuid, idx)
                    if (targetFile.exists() && targetFile.length() > 0L) {
                        val done = doneCounter.incrementAndGet()
                        repository.updateProgress(
                            MediaType.COMIC,
                            item.comicPathWord,
                            item.chapterUuid,
                            DownloadStatus.DOWNLOADING,
                            done.toLong(),
                            total.toLong(),
                        )
                        return@async true
                    }
                    semaphore.withPermit {
                        if (cancelledKeys.contains(key)) return@withPermit false
                        val rewrittenUrl = CopyMangaCrypto.rewriteImageUrl(
                            url = img.url,
                            quality = quality,
                            useWebp = useWebp,
                            customImageHost = customHost,
                        )
                        downloadFileAtomically(rewrittenUrl, targetFile, chapterDir)
                        val done = doneCounter.incrementAndGet()
                        repository.updateProgress(
                            MediaType.COMIC,
                            item.comicPathWord,
                            item.chapterUuid,
                            DownloadStatus.DOWNLOADING,
                            done.toLong(),
                            total.toLong(),
                        )
                        true
                    }
                }
            }
            val results = jobs.awaitAll()
            if (cancelledKeys.contains(key)) {
                storage.deleteOfflineChapter(item.comicPathWord, item.chapterUuid)
                return@coroutineScope
            }
            if (results.all { it }) {
                storage.markChapterComplete(item.comicPathWord, item.chapterUuid)
                repository.updateProgress(
                    type = MediaType.COMIC,
                    pathWord = item.comicPathWord,
                    itemId = item.chapterUuid,
                    status = DownloadStatus.DONE,
                    downloadedCount = total.toLong(),
                    totalCount = total.toLong(),
                )
            } else {
                repository.updateStatus(MediaType.COMIC, item.comicPathWord, item.chapterUuid, DownloadStatus.ERROR)
            }
        }
    }

    private fun downloadFileAtomically(url: String, targetFile: File, parentDir: File) {
        val req = Request.Builder().url(url).get().build()
        imageClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code} downloading page")
            }
            val body = resp.body
            val tmpFile = File(parentDir, "${targetFile.name}.tmp")
            tmpFile.outputStream().use { out ->
                body.byteStream().use { input ->
                    input.copyTo(out)
                }
            }
            if (tmpFile.length() == 0L) {
                tmpFile.delete()
                throw IOException("Empty image response")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
        }
    }

    private fun keyOf(comicPathWord: String, chapterUuid: String) = "$comicPathWord::$chapterUuid"
}

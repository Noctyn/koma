package app.copymanga.core.data.download

import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaCdnInterceptor
import app.copymanga.core.network.core.CopyMangaCrypto
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.awaitResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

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
    private val runningJobs = ConcurrentHashMap<String, Job>()

    private val imageClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .addInterceptor(CopyMangaCdnInterceptor(preferences))
            .build()
    }

    init {
        // Recover any QUEUED/DOWNLOADING tasks left behind from a previous process kill.
        scope.launch {
            runCatching {
                val staleTasks = repository.getActiveTasks()
                for (task in staleTasks) {
                    if (task.media_type == MediaType.COMIC.value) {
                        if (storage.isChapterDownloaded(task.path_word, task.item_id)) {
                            val pageCount = storage.getOfflinePageCount(task.path_word, task.item_id).toLong()
                            repository.updateProgress(
                                type = MediaType.COMIC,
                                pathWord = task.path_word,
                                itemId = task.item_id,
                                status = DownloadStatus.DONE,
                                downloadedCount = pageCount,
                                totalCount = pageCount,
                            )
                        } else {
                            val key = keyOf(task.path_word, task.item_id)
                            if (activeKeys.add(key)) {
                                queue.send(RequestItem(task.path_word, task.item_id, task.item_name))
                            }
                        }
                    }
                }
            }.onFailure { Timber.w(it, "Failed recovering stale download tasks") }
        }

        // Sequential chapter worker loop; each chapter runs in its own cancellable child Job.
        scope.launch {
            for (item in queue) {
                val key = keyOf(item.comicPathWord, item.chapterUuid)
                if (!activeKeys.contains(key)) {
                    continue
                }
                val job = launch {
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
                        runningJobs.remove(key)
                        activeKeys.remove(key)
                    }
                }
                runningJobs[key] = job
                job.join()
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
        val key = keyOf(comicPathWord, chapterUuid)
        if (!activeKeys.add(key)) return

        scope.launch {
            if (storage.isChapterDownloaded(comicPathWord, chapterUuid)) {
                activeKeys.remove(key)
                return@launch
            }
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
        activeKeys.remove(key)
        val existingJob = runningJobs.remove(key)
        scope.launch {
            existingJob?.cancelAndJoin()
            storage.deleteOfflineChapter(comicPathWord, chapterUuid)
            repository.deleteTask(MediaType.COMIC, comicPathWord, chapterUuid)
        }
    }

    private suspend fun downloadComicChapter(item: RequestItem) {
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
        val lastPersistedAt = AtomicLong(0L)
        val semaphore = Semaphore(3)

        suspend fun reportProgress(force: Boolean = false) {
            val now = System.currentTimeMillis()
            val prev = lastPersistedAt.get()
            if (!force && now - prev < PROGRESS_THROTTLE_MS) return
            if (!force && !lastPersistedAt.compareAndSet(prev, now)) return
            val done = doneCounter.get()
            repository.updateProgress(
                type = MediaType.COMIC,
                pathWord = item.comicPathWord,
                itemId = item.chapterUuid,
                status = DownloadStatus.DOWNLOADING,
                downloadedCount = done.toLong(),
                totalCount = total.toLong(),
            )
        }

        coroutineScope {
            val jobs = ordered.mapIndexed { idx, img ->
                async {
                    coroutineContext.ensureActive()
                    val targetFile = storage.getOfflinePageFile(item.comicPathWord, item.chapterUuid, idx)
                    if (targetFile.exists() && targetFile.length() > 0L) {
                        doneCounter.incrementAndGet()
                        reportProgress()
                        return@async true
                    }
                    semaphore.withPermit {
                        coroutineContext.ensureActive()
                        val rewrittenUrl = CopyMangaCrypto.rewriteImageUrl(
                            url = img.url,
                            quality = quality,
                            useWebp = useWebp,
                            customImageHost = customHost,
                        )
                        downloadWithRetry(rewrittenUrl, targetFile, chapterDir)
                        doneCounter.incrementAndGet()
                        reportProgress()
                        true
                    }
                }
            }
            val results = jobs.awaitAll()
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

    private suspend fun downloadWithRetry(url: String, targetFile: File, parentDir: File) {
        var lastErr: IOException? = null
        repeat(MAX_PAGE_RETRIES) { attempt ->
            coroutineContext.ensureActive()
            try {
                downloadFileAtomically(url, targetFile, parentDir)
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: IOException) {
                lastErr = e
                if (attempt < MAX_PAGE_RETRIES - 1) {
                    delay(400L * (attempt + 1))
                }
            }
        }
        throw lastErr ?: IOException("Failed downloading page")
    }

    private suspend fun downloadFileAtomically(url: String, targetFile: File, parentDir: File) {
        val req = Request.Builder().url(url).get().build()
        val tmpFile = File(parentDir, "${targetFile.name}.tmp")
        try {
            imageClient.newCall(req).awaitResponse().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code} downloading page")
                }
                val body = resp.body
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
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        }
    }

    private fun keyOf(comicPathWord: String, chapterUuid: String) = "$comicPathWord::$chapterUuid"

    companion object {
        private const val MAX_PAGE_RETRIES = 3
        private const val PROGRESS_THROTTLE_MS = 250L
    }
}

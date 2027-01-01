package app.copymanga.feature.reader.loader

import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.network.core.CopyMangaCdnInterceptor
import app.copymanga.core.network.core.CopyMangaCrypto
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.awaitResponse
import app.copymanga.feature.reader.model.PageStatus
import app.copymanga.feature.reader.model.ReaderPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.coroutines.coroutineContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * 3-tier comic page image loader:
 * 1. Offline downloaded chapter file (instant, zero network)
 * 2. Bounded local disk cache keyed by (comic, chapter, quality+webp+host)
 * 3. Concurrent CopyManga CDN download (max 3 parallel) + automatic lookahead preloading.
 */
class CopyMangaPageLoader(
    private val comicPathWord: String,
    private val chapterUuid: String,
    rawPageUrls: List<String>,
    private val storage: ChapterStorage,
    private val preferences: CopyMangaPreferences,
    baseClient: OkHttpClient,
    private val preloadCount: Int = 3,
    private val preloadCountProvider: () -> Int = { preloadCount },
    maxConcurrency: Int = 3,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val semaphore = Semaphore(maxConcurrency.coerceIn(1, 6))
    private val inFlight = ConcurrentHashMap<Int, Job>()

    private val quality: String = preferences.imageQuality().get()
    private val useWebp: Boolean = preferences.useWebp().get()
    private val customImageHost: String = preferences.imageHost().get().trim()
    private val qualityKey: String = "${quality}_${if (useWebp) "webp" else "jpg"}_${customImageHost.hashCode()}"

    private val imageClient: OkHttpClient = baseClient.newBuilder()
        .addInterceptor(CopyMangaCdnInterceptor(preferences))
        .build()

    val pages: List<ReaderPage> = if (rawPageUrls.isNotEmpty()) {
        rawPageUrls.mapIndexed { idx, rawUrl ->
            val rewritten = CopyMangaCrypto.rewriteImageUrl(
                url = rawUrl,
                quality = quality,
                useWebp = useWebp,
                customImageHost = customImageHost,
            )
            ReaderPage(index = idx, url = rewritten)
        }
    } else {
        // Offline fallback when opened without network
        storage.getOfflinePageFiles(comicPathWord, chapterUuid).mapIndexed { idx, file ->
            ReaderPage(
                index = idx,
                url = "",
                initialStatus = PageStatus.Ready(file = file, isAnimated = isAnimatedFile(file)),
            )
        }
    }

    fun loadPage(index: Int, preloadFollowing: Boolean = true) {
        if (index !in pages.indices) return
        val effectivePreload = preloadCountProvider().coerceIn(0, 10)
        if (preloadFollowing) {
            // Cancel stale far-away preload jobs so jumping via seekbar immediately frees slots
            // for the target page and its immediate neighborhood.
            val keepStart = (index - 2).coerceAtLeast(0)
            val keepEnd = (index + effectivePreload + 1).coerceAtMost(pages.lastIndex)
            inFlight.entries.forEach { (pageIdx, job) ->
                if (pageIdx < keepStart || pageIdx > keepEnd) {
                    job.cancel()
                }
            }
        }
        // Always enqueue current page first for priority acquisition of download permits
        ensurePageLoaded(index, forceRetry = false)
        if (preloadFollowing && effectivePreload > 0) {
            val end = (index + effectivePreload).coerceAtMost(pages.lastIndex)
            for (next in (index + 1)..end) {
                ensurePageLoaded(next, forceRetry = false)
            }
            if (index > 0) {
                ensurePageLoaded(index - 1, forceRetry = false)
            }
        }
    }

    fun retryPage(index: Int) {
        if (index !in pages.indices) return
        ensurePageLoaded(index, forceRetry = true)
    }

    private fun ensurePageLoaded(index: Int, forceRetry: Boolean) {
        val page = pages[index]
        val current = page.status.value
        if (!forceRetry && (current is PageStatus.Ready || current is PageStatus.Loading)) return
        if (inFlight[index]?.isActive == true) return

        val job = scope.launch {
            try {
                // Tier 1: Persistent offline download (checked off Main thread)
                val offlineFile = storage.getOfflinePageFile(comicPathWord, chapterUuid, index)
                if (offlineFile.exists() && offlineFile.length() > 0L) {
                    page.updateStatus(PageStatus.Ready(offlineFile, isAnimatedFile(offlineFile)))
                    return@launch
                }

                // Tier 2: Bounded disk cache (checked off Main thread)
                val cacheFile = storage.getCachePageFile(comicPathWord, chapterUuid, qualityKey, index)
                if (!forceRetry && cacheFile.exists() && cacheFile.length() > 0L) {
                    page.updateStatus(PageStatus.Ready(cacheFile, isAnimatedFile(cacheFile)))
                    return@launch
                }

                if (page.url.isBlank()) {
                    page.updateStatus(PageStatus.Error("图片地址为空"))
                    return@launch
                }

                // Tier 3: Network download
                page.updateStatus(PageStatus.Loading(0))
                semaphore.withPermit {
                    coroutineContext.ensureActive()
                    if (!forceRetry && cacheFile.exists() && cacheFile.length() > 0L) {
                        page.updateStatus(PageStatus.Ready(cacheFile, isAnimatedFile(cacheFile)))
                        return@withPermit
                    }
                    downloadToFile(page.url, cacheFile) { pct ->
                        page.updateStatus(PageStatus.Loading(pct))
                    }
                    page.updateStatus(PageStatus.Ready(cacheFile, isAnimatedFile(cacheFile)))
                }
            } catch (e: CancellationException) {
                if (page.status.value !is PageStatus.Ready) {
                    page.updateStatus(PageStatus.Queued)
                }
                throw e
            } catch (e: Throwable) {
                page.updateStatus(PageStatus.Error(e.message ?: "图片加载失败"))
            } finally {
                inFlight.remove(index)
            }
        }
        inFlight[index] = job
    }

    private suspend fun downloadToFile(url: String, target: File, onProgress: (Int) -> Unit) {
        val parent = target.parentFile?.apply { mkdirs() } ?: return
        val req = Request.Builder().url(url).get().build()
        val tmp = File(parent, "${target.name}.tmp")
        try {
            imageClient.newCall(req).awaitResponse().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code}")
                }
                val body = resp.body
                val totalBytes = body.contentLength()
                var downloaded = 0L
                var lastReported = -1
                tmp.outputStream().use { out ->
                    body.byteStream().use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct - lastReported >= 5) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
                if (tmp.length() == 0L) {
                    tmp.delete()
                    throw IOException("空图片响应")
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            }
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
    }

    fun recycle() {
        scope.cancel()
        inFlight.clear()
    }

    companion object {
        fun isAnimatedFile(file: File): Boolean {
            return runCatching {
                file.inputStream().use { input ->
                    val header = ByteArray(12)
                    val read = input.read(header)
                    if (read < 6) return@use false
                    // GIF87a / GIF89a
                    header[0] == 'G'.code.toByte() &&
                        header[1] == 'I'.code.toByte() &&
                        header[2] == 'F'.code.toByte()
                }
            }.getOrDefault(false)
        }
    }
}

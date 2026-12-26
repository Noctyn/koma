package app.copymanga.core.network.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class LineLatencyResult(
    val host: String,
    val latencyMs: Long?,
    val reachable: Boolean,
)

class CopyMangaLineManager(
    private val preferences: CopyMangaPreferences,
    private val client: OkHttpClient,
    private val json: Json,
) {
    private val requestIdMutex = Mutex()

    private val probeClient: OkHttpClient by lazy {
        client.newBuilder()
            .cache(null)
            .addInterceptor(CopyMangaAuthInterceptor(preferences))
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    private val requestIdClient: OkHttpClient by lazy {
        client.newBuilder()
            .cache(null)
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedRequestId: String = ""

    @Volatile
    private var requestIdFetchedAtMs: Long = 0L

    @Volatile
    private var requestIdFailedAtMs: Long = 0L

    fun getActiveApiHost(): String {
        val custom = preferences.customApiHost().get().trim()
        if (custom.isNotBlank()) {
            val normalized = normalizeHost(custom)
            if (normalized.toHttpUrlOrNull() != null) {
                return normalized
            }
        }
        val selected = preferences.apiHost().get().trim()
        return if (selected.isNotBlank()) normalizeHost(selected) else CopyMangaConstants.DEFAULT_API_HOSTS.first()
    }

    fun getAllCandidateHosts(): List<String> {
        val custom = preferences.customApiHost().get().trim()
            .takeIf { it.isNotBlank() }
            ?.let(::normalizeHost)
            ?.takeIf { it.toHttpUrlOrNull() != null }
        val cached = preferences.cachedApiHosts().get()
            .map(::normalizeHost)
            .filter { it.toHttpUrlOrNull() != null }
        return buildList {
            if (custom != null) add(custom)
            addAll(CopyMangaConstants.DEFAULT_API_HOSTS)
            addAll(cached)
        }.distinct()
    }

    fun updateDiscoveredHosts(hosts: List<String>) {
        if (hosts.isEmpty()) return
        val normalized = hosts
            .filter { it.isNotBlank() }
            .map(::normalizeHost)
            .filter { it.toHttpUrlOrNull() != null }
        if (normalized.isEmpty()) return
        val merged = (preferences.cachedApiHosts().get() + normalized)
            .distinct()
            .takeLast(MAX_CACHED_HOSTS)
            .toSet()
        preferences.cachedApiHosts().set(merged)
    }

    fun selectNextFallbackHost(failedHost: String): String? {
        val candidates = getAllCandidateHosts().filterNot { it.equals(normalizeHost(failedHost), ignoreCase = true) }
        val next = candidates.firstOrNull() ?: return null
        preferences.apiHost().set(next)
        return next
    }

    suspend fun getRequestId(): String {
        if (preferences.region().get() == "0") return ""
        val now = System.currentTimeMillis()
        if (cachedRequestId.isNotBlank() && now - requestIdFetchedAtMs < REQUEST_ID_TTL_MS) {
            return cachedRequestId
        }
        if (now - requestIdFailedAtMs < REQUEST_ID_FAIL_BACKOFF_MS) {
            return ""
        }
        return requestIdMutex.withLock {
            val recheckNow = System.currentTimeMillis()
            if (cachedRequestId.isNotBlank() && recheckNow - requestIdFetchedAtMs < REQUEST_ID_TTL_MS) {
                return@withLock cachedRequestId
            }
            if (recheckNow - requestIdFailedAtMs < REQUEST_ID_FAIL_BACKOFF_MS) {
                return@withLock ""
            }
            withContext(Dispatchers.IO) {
                val fetched = suspendRunCatching {
                    val req = Request.Builder()
                        .url(CopyMangaConstants.REQUEST_ID_URL)
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .get()
                        .build()
                    requestIdClient.newCall(req).awaitResponse().use { resp ->
                        if (!resp.isSuccessful) return@use ""
                        val body = resp.body.string()
                        val root = json.parseToJsonElement(body).jsonObject
                        root["results"]?.jsonObject?.get("request_id")?.jsonPrimitive?.contentOrNull.orEmpty()
                    }
                }.getOrDefault("")
                if (fetched.isNotBlank()) {
                    cachedRequestId = fetched
                    requestIdFetchedAtMs = System.currentTimeMillis()
                    requestIdFailedAtMs = 0L
                } else {
                    requestIdFailedAtMs = System.currentTimeMillis()
                }
                fetched
            }
        }
    }

    suspend fun measureHostLatency(host: String): LineLatencyResult {
        val normalized = normalizeHost(host)
        val probeUrl = "$normalized/api/v3/system/network2?platform=3".toHttpUrlOrNull()
            ?: return LineLatencyResult(host = normalized, latencyMs = null, reachable = false)

        val req = Request.Builder()
            .url(probeUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .get()
            .build()

        val startNs = System.nanoTime()
        return suspendCancellableCoroutine { cont ->
            val call = probeClient.newCall(req)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resume(LineLatencyResult(host = normalized, latencyMs = null, reachable = false))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    val ok: Boolean
                    val httpRttMs: Long
                    response.use { resp ->
                        ok = resp.isSuccessful
                        httpRttMs = (resp.receivedResponseAtMillis - resp.sentRequestAtMillis)
                            .takeIf { it > 0L }
                            ?: ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    }
                    if (cont.isActive) {
                        cont.resume(
                            LineLatencyResult(
                                host = normalized,
                                latencyMs = if (ok) httpRttMs else null,
                                reachable = ok,
                            ),
                        )
                    }
                }
            })
        }
    }

    companion object {
        private const val REQUEST_ID_TTL_MS = 5 * 60 * 1000L
        private const val REQUEST_ID_FAIL_BACKOFF_MS = 30 * 1000L
        private const val MAX_CACHED_HOSTS = 20

        fun normalizeHost(host: String): String {
            val trimmed = host.trim().trimEnd('/')
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }

        fun isValidHostInput(host: String): Boolean {
            val trimmed = host.trim()
            if (trimmed.isBlank()) return true
            val url = normalizeHost(trimmed).toHttpUrlOrNull() ?: return false
            return url.host.isNotBlank() &&
                !url.host.contains(" ") &&
                url.encodedPath == "/" &&
                url.query == null
        }
    }
}

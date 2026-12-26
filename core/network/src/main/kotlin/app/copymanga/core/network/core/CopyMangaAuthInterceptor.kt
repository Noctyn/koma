package app.copymanga.core.network.core

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class CopyMangaAuthInterceptor(
    private val preferences: CopyMangaPreferences,
) : Interceptor {

    private val dtFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        // Only attach CopyManga v3 API auth & signature headers to API endpoints, not image/media CDNs.
        if (!original.url.encodedPath.startsWith("/api/")) {
            return proceedCdnRequest(chain, original, preferences, rewriteCustomHost = false)
        }
        // Allow explicit web-auth fallback requests (source=freeSite) to keep their browser headers untouched.
        if (original.header("source") == "freeSite") {
            return chain.proceed(original)
        }
        val nowSec = (System.currentTimeMillis() / 1000L).toString()
        val signature = CopyMangaCrypto.signTimestamp(nowSec)
        val dt = LocalDate.now().format(dtFormatter)
        val token = preferences.token().get().trim()
        val authValue = if (token.isNotEmpty()) "Token $token" else "Token"
        val version = CopyMangaConstants.APP_VERSION
        val platform = original.header("platform") ?: CopyMangaConstants.APP_PLATFORM

        val fingerprint = preferences.getDeviceFingerprint()

        val request = original.newBuilder()
            .header("User-Agent", "COPY/$version")
            .header("source", CopyMangaConstants.APP_SOURCE)
            .header("deviceinfo", fingerprint.deviceInfo)
            .header("dt", dt)
            .header("platform", platform)
            .header("referer", "com.copymanga.app-$version")
            .header("version", version)
            .header("device", fingerprint.deviceId)
            .header("pseudoid", fingerprint.pseudoId)
            .header("Accept", "application/json")
            .header("region", preferences.region().get())
            .header("webp", if (preferences.useWebp().get()) "1" else "0")
            .header("authorization", authValue)
            .header("umstring", CopyMangaConstants.UM_STRING)
            .header("x-auth-timestamp", nowSec)
            .header("x-auth-signature", signature)
            .build()

        return chain.proceed(request)
    }

    companion object {
        private val SIZE_REGEX = Regex("\\.([ch])(\\d+)x\\.(jpg|jpeg|png|webp)(?=[?#]|$)", RegexOption.IGNORE_CASE)
        private val HOST_PREFIX_REGEX = Regex("^https?://[^/]+")

        private val COPYMANGA_CDN_HOST_HINTS = listOf(
            "mangafuna",
            "mangafunb",
            "mangacopy",
            "copy20",
            "copy2000",
            "copy2026",
            "copy7000",
            "hotmanga",
            "manga2026",
            "aiacgn",
            "hi77",
        )

        fun isCopyMangaCdnHost(host: String, customImageHost: String = ""): Boolean {
            val lower = host.lowercase()
            if (customImageHost.isNotBlank()) {
                val customClean = customImageHost
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .substringBefore("/")
                    .lowercase()
                if (customClean.isNotBlank() && lower == customClean) return true
            }
            return COPYMANGA_CDN_HOST_HINTS.any { lower.contains(it) }
        }

        internal fun proceedCdnRequest(
            chain: Interceptor.Chain,
            original: Request,
            preferences: CopyMangaPreferences,
            rewriteCustomHost: Boolean,
        ): Response {
            var targetUrl = original.url.toString()
            if (rewriteCustomHost) {
                val customImageHost = preferences.imageHost().get().trim().trimEnd('/')
                if (customImageHost.isNotBlank()) {
                    val normalizedHost = if (customImageHost.startsWith("http://") || customImageHost.startsWith("https://")) {
                        customImageHost
                    } else {
                        "https://$customImageHost"
                    }
                    val rewritten = targetUrl.replaceFirst(HOST_PREFIX_REGEX, normalizedHost)
                    if (rewritten.toHttpUrlOrNull() != null) {
                        targetUrl = rewritten
                    }
                }
            }

            val cdnReq = original.newBuilder()
                .url(targetUrl)
                .header("User-Agent", "COPY/${CopyMangaConstants.APP_VERSION}")
                .header("referer", "com.copymanga.app-${CopyMangaConstants.APP_VERSION}")
                .build()
            val response = chain.proceed(cdnReq)
            // Some CDN nodes don't generate intermediate sizes (e.g. 1200x -> 404); auto-fallback to 1500x.webp.
            if (response.code == 404) {
                val rawUrl = cdnReq.url.toString()
                val match = SIZE_REGEX.find(rawUrl)
                if (match != null && (match.groupValues[2] != "1500" || !match.groupValues[3].equals("webp", ignoreCase = true))) {
                    val prefix = match.groupValues[1].lowercase()
                    val fallbackUrl = rawUrl.replaceRange(match.range, ".${prefix}1500x.webp")
                    response.close()
                    return chain.proceed(cdnReq.newBuilder().url(fallbackUrl).build())
                }
            }
            return response
        }
    }
}

/**
 * Coil OkHttp interceptor that applies CopyManga CDN headers, optional custom CDN host rewriting,
 * and 404 intermediate-size fallback to cover/portrait/avatar image loads without affecting external extensions.
 */
class CopyMangaCdnInterceptor(
    private val preferences: CopyMangaPreferences,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (original.url.encodedPath.startsWith("/api/")) {
            return chain.proceed(original)
        }
        val host = original.url.host
        val customImageHost = preferences.imageHost().get().trim()
        val shouldApply = !preferences.enableExternalExtensions().get() ||
            CopyMangaAuthInterceptor.isCopyMangaCdnHost(host, customImageHost)
        if (!shouldApply) {
            return chain.proceed(original)
        }
        return CopyMangaAuthInterceptor.proceedCdnRequest(
            chain = chain,
            original = original,
            preferences = preferences,
            rewriteCustomHost = true,
        )
    }
}

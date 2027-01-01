package app.copymanga.client.util

import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

const val GITHUB_LATEST_RELEASE_REDIRECT_URL: String =
    "https://github.com/Noctyn/koma/releases/latest"
private const val GITHUB_LATEST_RELEASE_API_URL: String =
    "https://api.github.com/repos/Noctyn/koma/releases/latest"
private const val MAX_HTML_PROBE_CHARS: Int = 300_000

sealed interface AppUpdateCheckResult {
    data class UpToDate(val latestTag: String) : AppUpdateCheckResult
    data class NewVersion(val release: AppReleaseInfo) : AppUpdateCheckResult
    data class Failed(val message: String) : AppUpdateCheckResult
}

/**
 * Primary check resolves the version tag from GitHub's `/releases/latest` HTTP 302 redirect
 * instead of `api.github.com`. GitHub's anonymous REST API is limited to 60 requests/hour per
 * public IP (frequently exhausted on shared mobile/NAT networks, returning HTTP 403), whereas
 * the web redirect is not subject to that quota and costs only a few KB of response headers.
 *
 * Update notes are fetched best-effort afterwards; failures (403 / timeout / offline) never
 * block the version check result and simply fall back to default guidance text.
 */
suspend fun fetchLatestAppRelease(
    redirectUrl: String = GITHUB_LATEST_RELEASE_REDIRECT_URL,
    fetchNotes: Boolean = true,
): AppReleaseInfo = withContext(Dispatchers.IO) {
    val tag = resolveLatestTagViaRedirect(redirectUrl)
    val htmlUrl = buildReleaseHtmlUrlFromTag(tag)
    val notes = if (fetchNotes) fetchReleaseNotesBestEffort(tag) else defaultReleaseNotes(tag)
    AppReleaseInfo(
        tagName = tag,
        name = tag,
        notes = notes,
        htmlUrl = htmlUrl,
    )
}

private fun resolveLatestTagViaRedirect(redirectUrl: String): String {
    val conn = URL(redirectUrl).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = "GET"
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        conn.setRequestProperty("User-Agent", "Koma-Android-AppUpdate")
        conn.setRequestProperty("Accept", "text/html,application/xhtml+xml")
        val code = conn.responseCode
        if (code in listOf(301, 302, 303, 307, 308)) {
            val location = conn.getHeaderField("Location")
            return parseTagFromReleaseLocation(location)
                ?: throw IOException("无法从重定向地址解析最新版本号")
        }
        if (code in 200..299) {
            val snippet = readLimitedText(conn, MAX_HTML_PROBE_CHARS)
            return extractTagFromHtml(snippet)
                ?: throw IOException("未能在页面中识别最新版本号")
        }
        runCatching { conn.errorStream?.close() }
        throw IOException("GitHub 返回 HTTP $code")
    } finally {
        conn.disconnect()
    }
}

private suspend fun fetchReleaseNotesBestEffort(expectedTag: String): String {
    return try {
        withTimeoutOrNull(5_000) {
            withContext(Dispatchers.IO) {
                val conn = URL(GITHUB_LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 4_000
                    conn.readTimeout = 4_000
                    conn.setRequestProperty("Accept", "application/vnd.github+json")
                    conn.setRequestProperty("User-Agent", "Koma-Android-AppUpdate")
                    if (conn.responseCode !in 200..299) {
                        runCatching { conn.errorStream?.close() }
                        return@withContext null
                    }
                    val jsonText = conn.inputStream.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }
                    val parsed = parseLatestReleaseJson(jsonText)
                    if (parsed != null && parsed.tagName == expectedTag) parsed.notes else null
                } finally {
                    conn.disconnect()
                }
            }
        } ?: defaultReleaseNotes(expectedTag)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        defaultReleaseNotes(expectedTag)
    }
}

private fun defaultReleaseNotes(tag: String): String =
    "新版本 $tag 已发布。点击下方「前往 GitHub 下载」可查看完整更新说明，并按设备处理器架构下载对应安装包（现代手机推荐 arm64-v8a，不确定架构可选 universal）。"

private fun readLimitedText(conn: HttpURLConnection, maxChars: Int): String {
    return conn.inputStream.use { stream ->
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val buffer = CharArray(8192)
        val sb = StringBuilder()
        var read: Int
        while (sb.length < maxChars) {
            read = reader.read(buffer, 0, minOf(buffer.size, maxChars - sb.length))
            if (read < 0) break
            sb.append(buffer, 0, read)
        }
        sb.toString()
    }
}

suspend fun checkLatestAppUpdate(
    currentVersionName: String,
): AppUpdateCheckResult {
    return try {
        val release = fetchLatestAppRelease()
        if (isNewerVersion(release.tagName, currentVersionName)) {
            AppUpdateCheckResult.NewVersion(release)
        } else {
            AppUpdateCheckResult.UpToDate(release.tagName)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: UnknownHostException) {
        AppUpdateCheckResult.Failed("无法解析 GitHub 域名，请检查网络连接。")
    } catch (e: SocketTimeoutException) {
        AppUpdateCheckResult.Failed("连接 GitHub 超时，当前网络访问 GitHub 可能较慢。")
    } catch (e: ConnectException) {
        AppUpdateCheckResult.Failed("无法连接到 GitHub 服务器。")
    } catch (e: IOException) {
        AppUpdateCheckResult.Failed(e.message?.takeIf { it.isNotBlank() } ?: "网络请求失败")
    } catch (e: Exception) {
        AppUpdateCheckResult.Failed(e.message?.takeIf { it.isNotBlank() } ?: "发生未知错误")
    }
}

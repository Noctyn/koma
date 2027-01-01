package app.copymanga.client.util

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val KOMA_RELEASES_PAGE_URL: String = "https://github.com/Noctyn/koma/releases"
private const val KOMA_GITHUB_URL_PREFIX: String = "https://github.com/Noctyn/koma/"

@Serializable
private data class GithubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
)

data class AppReleaseInfo(
    val tagName: String,
    val name: String,
    val notes: String,
    val htmlUrl: String,
)

private val releaseJson = Json { ignoreUnknownKeys = true }

/**
 * Parses versions like "v1.2.0", "1.2.0-dev", "1.2" into numeric segments.
 * Ignores pre-release / build suffixes after '-' or '+'.
 */
fun parseVersionNumbers(raw: String): List<Int>? {
    val core = raw
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .trim()
    if (core.isEmpty()) return null
    val segments = core.split('.')
    if (segments.size !in 2..4) return null
    return segments.map { seg ->
        if (seg.isEmpty() || !seg.all { it.isDigit() }) return null
        seg.toIntOrNull() ?: return null
    }
}

/** Returns negative when a < b, 0 when equal, positive when a > b, or null if unparsable. */
fun compareVersions(a: String, b: String): Int? {
    val left = parseVersionNumbers(a) ?: return null
    val right = parseVersionNumbers(b) ?: return null
    val len = maxOf(left.size, right.size)
    for (i in 0 until len) {
        val lv = left.getOrElse(i) { 0 }
        val rv = right.getOrElse(i) { 0 }
        if (lv != rv) return lv.compareTo(rv)
    }
    return 0
}

fun isNewerVersion(latestTag: String, currentVersionName: String): Boolean =
    compareVersions(latestTag, currentVersionName)?.let { it > 0 } ?: false

/**
 * Auto-update checks never pop up on debug builds and respect an explicitly ignored tag.
 */
fun shouldAutoNotifyUpdate(
    latestTag: String,
    currentVersionName: String,
    ignoredTag: String,
    isDebugBuild: Boolean,
): Boolean {
    if (isDebugBuild) return false
    val tag = latestTag.trim()
    if (tag.isEmpty()) return false
    if (tag == ignoredTag.trim()) return false
    return isNewerVersion(tag, currentVersionName)
}

fun cleanReleaseNotes(body: String, maxLength: Int = 1600): String {
    val withoutComments = body.replace(Regex("<!--[\\s\\S]*?-->"), "")
    val withoutImages = withoutComments.replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), "")
    val collapsed = withoutImages
        .lines()
        .map { it.trimEnd() }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
    if (collapsed.isBlank()) {
        return "本次版本未附带详细更新说明，可前往 GitHub Releases 页面查看完整内容。"
    }
    return if (collapsed.length > maxLength) collapsed.take(maxLength).trimEnd() + "\n…" else collapsed
}

/**
 * Extracts a version tag from a GitHub /releases/latest redirect Location header.
 * Handles both absolute URLs ("https://github.com/Noctyn/koma/releases/tag/v1.2.0")
 * and relative paths ("/Noctyn/koma/releases/tag/v1.2.0").
 */
fun parseTagFromReleaseLocation(locationHeader: String?): String? {
    if (locationHeader.isNullOrBlank()) return null
    val marker = "/Noctyn/koma/releases/tag/"
    val idx = locationHeader.indexOf(marker)
    if (idx < 0) return null
    val candidate = locationHeader
        .substring(idx + marker.length)
        .substringBefore('?')
        .substringBefore('#')
        .trim()
    if (candidate.isEmpty() || candidate.contains('/')) return null
    return if (parseVersionNumbers(candidate) != null) candidate else null
}

fun buildReleaseHtmlUrlFromTag(tag: String): String {
    val encoded = java.net.URLEncoder.encode(tag.trim(), "UTF-8").replace("+", "%20")
    return "https://github.com/Noctyn/koma/releases/tag/$encoded"
}

/** Fallback parser if a proxy returns the HTML page directly (HTTP 200) instead of a 302 redirect. */
fun extractTagFromHtml(html: String): String? {
    val match = Regex("/Noctyn/koma/releases/tag/([A-Za-z0-9_.\\-]+)").find(html)
    val candidate = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    if (candidate.isEmpty() || parseVersionNumbers(candidate) == null) return null
    return candidate
}

fun parseLatestReleaseJson(jsonText: String): AppReleaseInfo? {
    val dto = runCatching {
        releaseJson.decodeFromString<GithubReleaseDto>(jsonText)
    }.getOrNull() ?: return null
    if (dto.draft || dto.prerelease) return null
    val tag = dto.tagName.trim()
    if (parseVersionNumbers(tag) == null) return null
    val rawUrl = dto.htmlUrl.trim()
    val safeUrl = if (rawUrl.startsWith(KOMA_GITHUB_URL_PREFIX) || rawUrl == "https://github.com/Noctyn/koma") {
        rawUrl
    } else {
        KOMA_RELEASES_PAGE_URL
    }
    return AppReleaseInfo(
        tagName = tag,
        name = dto.name?.trim().orEmpty().ifBlank { tag },
        notes = cleanReleaseNotes(dto.body.orEmpty()),
        htmlUrl = safeUrl,
    )
}

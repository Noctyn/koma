package app.copymanga.client.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppUpdateLogicTest {

    @Test
    fun compareVersions_handlesPrefixSuffixAndSegmentPadding() {
        assertEquals(0, compareVersions("v1.2.0", "1.2.0"))
        assertEquals(0, compareVersions("1.2", "1.2.0"))
        assertEquals(0, compareVersions("1.2.0", "1.2.0-dev"))
        assertTrue(compareVersions("v1.2.1", "1.2.0-dev")!! > 0)
        assertTrue(compareVersions("v1.2.0", "1.2.0-dev")!! == 0)
    }

    @Test
    fun compareVersions_comparesNumericSegmentsNotLexicographicStrings() {
        assertTrue(isNewerVersion("v1.2.10", "1.2.9"))
        assertTrue(isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(isNewerVersion("v1.2.0", "1.2.0"))
        assertFalse(isNewerVersion("v1.1.9", "1.2.0"))
    }

    @Test
    fun parseVersionNumbers_rejectsGarbageWithoutCrashing() {
        assertNull(parseVersionNumbers(""))
        assertNull(parseVersionNumbers("v"))
        assertNull(parseVersionNumbers("latest"))
        assertNull(parseVersionNumbers("1.a.0"))
        assertNull(parseVersionNumbers("1"))
        assertNull(parseVersionNumbers("1.2.3.4.5"))
        assertEquals(listOf(1, 2, 3), parseVersionNumbers("V1.2.3-beta.1"))
    }

    @Test
    fun isNewerVersion_neverThrowsOnInvalidInput() {
        assertFalse(isNewerVersion("garbage", "1.2.0"))
        assertFalse(isNewerVersion("v1.3.0", ""))
    }

    @Test
    fun shouldAutoNotifyUpdate_skipsDebugAndIgnoredTags() {
        // Debug builds must never auto-popup (signature / package differs from release)
        assertFalse(shouldAutoNotifyUpdate("v1.3.0", "1.2.0-dev", "", isDebugBuild = true))
        // Ignored tag is skipped
        assertFalse(shouldAutoNotifyUpdate("v1.3.0", "1.2.0", "v1.3.0", isDebugBuild = false))
        // Same version is skipped
        assertFalse(shouldAutoNotifyUpdate("v1.2.0", "1.2.0", "", isDebugBuild = false))
        // Real release with a newer non-ignored tag passes
        assertTrue(shouldAutoNotifyUpdate("v1.3.0", "1.2.0", "v1.2.5", isDebugBuild = false))
    }

    @Test
    fun cleanReleaseNotes_stripsHtmlCommentsAndCollapsesBlankLines() {
        val raw = """
            <!-- auto generated comment -->

            - 修复章节分页缺失问题
            - 新增双页位移一页


            ![screenshot](https://example.com/a.png)
        """.trimIndent()
        val cleaned = cleanReleaseNotes(raw)
        assertFalse(cleaned.contains("<!--"))
        assertFalse(cleaned.contains("screenshot"))
        assertTrue(cleaned.contains("修复章节分页缺失问题"))
        assertFalse(cleaned.contains("\n\n\n"))

        assertTrue(cleanReleaseNotes("   ").isNotBlank())
        val longText = "a".repeat(2000)
        assertTrue(cleanReleaseNotes(longText, maxLength = 100).length < 110)
    }

    @Test
    fun parseLatestReleaseJson_parsesRealGithubShapeAndFiltersDrafts() {
        val valid = """
            {
              "url": "https://api.github.com/repos/Noctyn/koma/releases/1",
              "tag_name": "v1.3.0",
              "name": "格间 Koma v1.3.0",
              "draft": false,
              "prerelease": false,
              "html_url": "https://github.com/Noctyn/koma/releases/tag/v1.3.0",
              "body": "- 新功能 A\n- 修复 B",
              "assets": [{"name": "Koma-v1.3.0-arm64-v8a-release.apk"}]
            }
        """.trimIndent()
        val info = parseLatestReleaseJson(valid)
        assertNotNull(info)
        assertEquals("v1.3.0", info!!.tagName)
        assertEquals("https://github.com/Noctyn/koma/releases/tag/v1.3.0", info.htmlUrl)
        assertTrue(info.notes.contains("新功能 A"))

        assertNull(parseLatestReleaseJson(valid.replace("\"draft\": false", "\"draft\": true")))
        assertNull(parseLatestReleaseJson(valid.replace("\"prerelease\": false", "\"prerelease\": true")))
        assertNull(parseLatestReleaseJson("""{"tag_name":"nightly-build"}"""))
        assertNull(parseLatestReleaseJson("not json"))
    }

    @Test
    fun parseLatestReleaseJson_sanitizesUntrustedHtmlUrl() {
        val json = """
            {
              "tag_name": "v1.3.0",
              "html_url": "https://evil.example.com/phish",
              "body": ""
            }
        """.trimIndent()
        val info = parseLatestReleaseJson(json)
        assertNotNull(info)
        assertEquals(KOMA_RELEASES_PAGE_URL, info!!.htmlUrl)
    }

    @Test
    fun parseTagFromReleaseLocation_handlesAbsoluteRelativeAndInvalidUrls() {
        assertEquals(
            "v1.2.0",
            parseTagFromReleaseLocation("https://github.com/Noctyn/koma/releases/tag/v1.2.0"),
        )
        assertEquals(
            "v1.3.0-beta.2",
            parseTagFromReleaseLocation("/Noctyn/koma/releases/tag/v1.3.0-beta.2?foo=bar"),
        )
        assertEquals(
            "v2.0",
            parseTagFromReleaseLocation("https://github.com/Noctyn/koma/releases/tag/v2.0#readme"),
        )
        assertNull(parseTagFromReleaseLocation(null))
        assertNull(parseTagFromReleaseLocation(""))
        assertNull(parseTagFromReleaseLocation("https://github.com/Noctyn/koma/releases/latest"))
        assertNull(parseTagFromReleaseLocation("https://github.com/login?return_to=/tag/v9.9"))
        assertNull(parseTagFromReleaseLocation("https://github.com/Noctyn/koma/releases/tag/latest"))
        assertNull(parseTagFromReleaseLocation("https://github.com/Noctyn/koma/releases/tag/v1.2/sub"))
    }

    @Test
    fun buildReleaseHtmlUrlAndHtmlFallback_matchTag() {
        assertEquals(
            "https://github.com/Noctyn/koma/releases/tag/v1.2.0",
            buildReleaseHtmlUrlFromTag("v1.2.0"),
        )
        val html = """<html><head><link rel="canonical" href="https://github.com/Noctyn/koma/releases/tag/v1.4.0"></head></html>"""
        assertEquals("v1.4.0", extractTagFromHtml(html))
        assertNull(extractTagFromHtml("<html><body>Not found</body></html>"))
    }
}

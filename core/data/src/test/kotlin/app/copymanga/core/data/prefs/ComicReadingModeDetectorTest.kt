package app.copymanga.core.data.prefs

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ComicReadingModeDetectorTest {

    @Test
    fun `webtoon and long-strip themes always override region to WEBTOON`() {
        ComicReadingModeDetector.detect(
            regionValue = 0, // Japan
            regionDisplay = "日本",
            themes = listOf("愛情", "條漫"),
        ) shouldBe ReadingMode.WEBTOON

        ComicReadingModeDetector.detect(
            regionValue = 2,
            regionDisplay = "欧美",
            themes = listOf("长条", "奇幻"),
        ) shouldBe ReadingMode.WEBTOON
    }

    @Test
    fun `region maps Korea to WEBTOON, Japan to RTL, and Western to LTR`() {
        ComicReadingModeDetector.detect(1, "韓國", listOf("奇幻")) shouldBe ReadingMode.WEBTOON
        ComicReadingModeDetector.detect(0, "日本", listOf("校園")) shouldBe ReadingMode.RIGHT_TO_LEFT
        ComicReadingModeDetector.detect(2, "歐美", listOf("科幻")) shouldBe ReadingMode.LEFT_TO_RIGHT
        ComicReadingModeDetector.detect(null, null, emptyList()) shouldBe null
    }

    @Test
    fun `manual override always beats auto-detected mode and global default`() {
        // Manual override wins even when auto-detect is enabled
        ComicReadingModeDetector.resolveEffectiveMode(
            manualOverride = ReadingMode.LEFT_TO_RIGHT.value,
            detectedMode = ReadingMode.RIGHT_TO_LEFT.value,
            autoDetectEnabled = true,
            globalDefault = ReadingMode.WEBTOON.value,
        ) shouldBe ReadingMode.LEFT_TO_RIGHT

        // Auto-detected wins when no manual override exists
        ComicReadingModeDetector.resolveEffectiveMode(
            manualOverride = -1,
            detectedMode = ReadingMode.RIGHT_TO_LEFT.value,
            autoDetectEnabled = true,
            globalDefault = ReadingMode.WEBTOON.value,
        ) shouldBe ReadingMode.RIGHT_TO_LEFT

        // Turning off auto-detect falls back to global default
        ComicReadingModeDetector.resolveEffectiveMode(
            manualOverride = -1,
            detectedMode = ReadingMode.RIGHT_TO_LEFT.value,
            autoDetectEnabled = false,
            globalDefault = ReadingMode.WEBTOON.value,
        ) shouldBe ReadingMode.WEBTOON
    }
}

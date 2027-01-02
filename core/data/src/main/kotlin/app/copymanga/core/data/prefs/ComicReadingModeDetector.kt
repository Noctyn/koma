package app.copymanga.core.data.prefs

/**
 * Infers the most natural reading mode for a comic from its metadata (region & theme tags).
 *
 * Priority:
 * 1. Explicit webtoon / long-strip / manhwa tags -> WEBTOON
 * 2. Korea region (value == 1) -> WEBTOON
 * 3. Japan region (value == 0) -> RIGHT_TO_LEFT
 * 4. Western / Europe & America region (value == 2) -> LEFT_TO_RIGHT
 * 5. Otherwise null (fall back to global default).
 */
object ComicReadingModeDetector {

    private val webtoonThemeKeywords = listOf(
        "条漫",
        "條漫",
        "长条",
        "長條",
        "webtoon",
        "韩漫",
        "韓漫",
        "竖屏",
        "豎屏",
    )

    fun detect(
        regionValue: Int?,
        regionDisplay: String?,
        themes: List<String>,
    ): ReadingMode? {
        val normalizedThemes = themes.map { it.trim().lowercase() }
        if (normalizedThemes.any { theme -> webtoonThemeKeywords.any { kw -> theme.contains(kw) } }) {
            return ReadingMode.WEBTOON
        }

        val display = regionDisplay?.trim().orEmpty()
        if (regionValue == 1 || display.contains("韩") || display.contains("韓") || display.contains("korea", ignoreCase = true)) {
            return ReadingMode.WEBTOON
        }
        if (regionValue == 0 || display.contains("日") || display.contains("japan", ignoreCase = true)) {
            return ReadingMode.RIGHT_TO_LEFT
        }
        if (regionValue == 2 || display.contains("欧美") || display.contains("歐美") || display.contains("美")) {
            return ReadingMode.LEFT_TO_RIGHT
        }
        return null
    }

    fun resolveEffectiveMode(
        manualOverride: Int,
        detectedMode: Int,
        autoDetectEnabled: Boolean,
        globalDefault: Int,
    ): ReadingMode = when {
        manualOverride >= 0 -> ReadingMode.fromValue(manualOverride)
        autoDetectEnabled && detectedMode >= 0 -> ReadingMode.fromValue(detectedMode)
        else -> ReadingMode.fromValue(globalDefault)
    }
}

package app.copymanga.core.data.prefs

import app.copymanga.core.network.prefs.Pref
import app.copymanga.core.network.prefs.PrefStore

enum class ReadingMode(val value: Int, val label: String) {
    WEBTOON(0, "条漫（连续下拉）"),
    LEFT_TO_RIGHT(1, "从左到右翻页"),
    RIGHT_TO_LEFT(2, "从右到左翻页"),
    VERTICAL(3, "垂直翻页"),
    ;

    companion object {
        fun fromValue(value: Int): ReadingMode = entries.firstOrNull { it.value == value } ?: WEBTOON
    }
}

enum class ReaderOrientation(val value: Int, val label: String) {
    FREE(0, "跟随系统"),
    PORTRAIT(1, "锁定竖屏"),
    LANDSCAPE(2, "锁定横屏"),
    ;

    companion object {
        fun fromValue(value: Int): ReaderOrientation = entries.firstOrNull { it.value == value } ?: FREE
    }
}

enum class ReaderBackground(val value: Int, val label: String) {
    BLACK(0, "纯黑"),
    DARK_GRAY(1, "深灰"),
    WHITE(2, "纯白"),
    AUTO(3, "智能自适应"),
    ;

    companion object {
        fun fromValue(value: Int): ReaderBackground = entries.firstOrNull { it.value == value } ?: BLACK
    }
}

enum class TapZoneLayout(val value: Int, val label: String) {
    EDGE(0, "边缘点击"),
    L_SHAPED(1, "L 型热区"),
    KINDLISH(2, "Kindle 风格"),
    RIGHT_AND_LEFT(3, "左右分区"),
    DISABLED(4, "禁用点击翻页"),
    ;

    companion object {
        fun fromValue(value: Int): TapZoneLayout = entries.firstOrNull { it.value == value } ?: EDGE
    }
}

enum class TappingInvertMode(
    val value: Int,
    val label: String,
    val shouldInvertHorizontal: Boolean = false,
    val shouldInvertVertical: Boolean = false,
) {
    NONE(0, "不反转"),
    HORIZONTAL(1, "水平反转", shouldInvertHorizontal = true),
    VERTICAL(2, "垂直反转", shouldInvertVertical = true),
    BOTH(3, "双向反转", shouldInvertHorizontal = true, shouldInvertVertical = true),
    ;

    companion object {
        fun fromValue(value: Int): TappingInvertMode = entries.firstOrNull { it.value == value } ?: NONE
    }
}

enum class ImageScaleType(val value: Int, val label: String) {
    FIT_SCREEN(0, "适应屏幕"),
    FIT_WIDTH(1, "适应宽度"),
    FIT_HEIGHT(2, "适应高度"),
    ORIGINAL(3, "原始尺寸"),
    SMART_FIT(4, "智能填充"),
    ;

    companion object {
        fun fromValue(value: Int): ImageScaleType = entries.firstOrNull { it.value == value } ?: FIT_SCREEN
    }
}

enum class ZoomStartPosition(val value: Int, val label: String) {
    AUTOMATIC(0, "自动（按阅读方向）"),
    LEFT(1, "靠左"),
    CENTER(2, "居中"),
    RIGHT(3, "靠右"),
    ;

    companion object {
        fun fromValue(value: Int): ZoomStartPosition = entries.firstOrNull { it.value == value } ?: AUTOMATIC
    }
}

enum class DoublePageMode(val value: Int, val label: String) {
    OFF(0, "关闭（始终单页）"),
    ON(1, "始终双页"),
    AUTO_LANDSCAPE(2, "平板横屏自动双页"),
    ;

    fun isEffective(isTabletLandscape: Boolean): Boolean = when (this) {
        OFF -> false
        ON -> true
        AUTO_LANDSCAPE -> isTabletLandscape
    }

    companion object {
        fun fromValue(value: Int): DoublePageMode = entries.firstOrNull { it.value == value } ?: AUTO_LANDSCAPE
    }
}

enum class ColorFilterBlendMode(val value: Int, val label: String) {
    DEFAULT(0, "柔和叠加"),
    MULTIPLY(1, "正片叠底"),
    SCREEN(2, "滤色"),
    OVERLAY(3, "叠加"),
    LIGHTEN(4, "变亮"),
    DARKEN(5, "变暗"),
    ;

    companion object {
        fun fromValue(value: Int): ColorFilterBlendMode = entries.firstOrNull { it.value == value } ?: DEFAULT
    }
}

/**
 * Full-featured reader preferences for CopyManga V2 with Komikku-grade reading controls
 * and per-comic reading mode / orientation memory.
 */
class ReaderPreferences(private val store: PrefStore) {

    // Cached global Pref<T> instances so Compose `asState()` / `collectAsState()` observes
    // stable references without re-registering SharedPreferences listeners on recomposition.
    private val defaultReadingModePref = store.getInt("reader_default_mode", ReadingMode.WEBTOON.value)
    private val autoDetectReadingModePref = store.getBoolean("reader_auto_detect_mode", true)
    private val defaultOrientationPref = store.getInt("reader_default_orientation", ReaderOrientation.FREE.value)
    private val imageScaleTypePref = store.getInt("reader_scale_type", ImageScaleType.FIT_SCREEN.value)
    private val zoomStartPositionPref = store.getInt("reader_zoom_start", ZoomStartPosition.AUTOMATIC.value)
    private val landscapeZoomPref = store.getBoolean("reader_landscape_zoom", true)
    private val doubleTapZoomPref = store.getBoolean("reader_double_tap_zoom", true)
    private val dualPageSplitPref = store.getBoolean("reader_dual_page_split", false)
    private val dualPageSplitWebtoonPref = store.getBoolean("reader_dual_page_split_webtoon", false)
    private val dualPageSplitInvertPref = store.getBoolean("reader_dual_page_split_invert", false)
    private val dualPageRotateToFitPref = store.getBoolean("reader_dual_page_rotate", false)
    private val dualPageRotateToFitWebtoonPref = store.getBoolean("reader_dual_page_rotate_webtoon", false)
    private val dualPageRotateInvertPref = store.getBoolean("reader_dual_page_rotate_invert", false)
    private val doublePagesPref = store.getBoolean("reader_double_pages", false)
    // -1 sentinel means unset (migrates seamlessly: legacy true -> ON, legacy false -> AUTO_LANDSCAPE)
    private val doublePageModePref = store.getInt("reader_double_page_mode", -1)
    private val shiftDoublePagePref = store.getBoolean("reader_shift_double_page", false)
    private val webtoonSidePaddingPref = store.getInt("reader_webtoon_side_padding", 0)
    private val webtoonGapsPref = store.getBoolean("reader_webtoon_gaps", false)
    private val webtoonDisableZoomOutPref = store.getBoolean("reader_webtoon_disable_zoom_out", true)
    private val autoScrollSpeedPref = store.getInt("reader_auto_scroll_speed", 0)
    private val tapZoneLayoutPref = store.getInt("reader_tap_zone", TapZoneLayout.EDGE.value)
    private val invertTappingPref = store.getBoolean("reader_invert_tapping", false)
    // -1 sentinel migrates seamlessly from legacy boolean `invertTapping`
    private val tappingInvertModePref = store.getInt("reader_tapping_invert_mode", -1)
    private val navigateToPanPref = store.getBoolean("reader_navigate_to_pan", true)
    private val showTapZoneOverlayOnChangePref = store.getBoolean("reader_show_tap_zone_overlay", true)
    private val volumeKeysEnabledPref = store.getBoolean("reader_volume_keys", false)
    private val volumeKeysInvertedPref = store.getBoolean("reader_volume_keys_inverted", false)
    private val keepScreenOnPref = store.getBoolean("reader_keep_screen_on", true)
    private val cutoutShortEdgesPref = store.getBoolean("reader_cutout_short_edges", true)
    private val showPageNumberPref = store.getBoolean("reader_show_page_number", true)
    private val showChapterEndCommentsPref = store.getBoolean("reader_show_chapter_end_comments", true)
    private val preloadPagesPref = store.getInt("reader_preload_pages", 3)
    private val readerThreadsPref = store.getInt("reader_threads", 3)
    private val cropBordersPref = store.getBoolean("reader_crop_borders", false)
    private val cropBordersWebtoonPref = store.getBoolean("reader_crop_borders_webtoon", false)
    private val backgroundColorPref = store.getInt("reader_bg_color", ReaderBackground.BLACK.value)
    private val customBrightnessPref = store.getBoolean("reader_custom_brightness", false)
    private val customBrightnessValuePref = store.getInt("reader_custom_brightness_value", 0)
    private val colorFilterPref = store.getBoolean("reader_color_filter", false)
    private val colorFilterValuePref = store.getInt("reader_color_filter_value", 0x33FFAE42)
    private val colorFilterBlendModePref = store.getInt("reader_color_filter_mode", ColorFilterBlendMode.DEFAULT.value)
    private val grayscalePref = store.getBoolean("reader_grayscale", false)
    private val invertedColorsPref = store.getBoolean("reader_inverted_colors", false)
    private val readerChromeHintShownPref = store.getBoolean("reader_chrome_hint_shown", false)

    /** One-time immersive entry hint flag (shown once for 2.5s on first reader entry). */
    fun readerChromeHintShown() = readerChromeHintShownPref

    // ---- Core Reading Mode & Orientation ----
    fun defaultReadingMode() = defaultReadingModePref
    fun autoDetectReadingMode() = autoDetectReadingModePref
    fun defaultOrientation() = defaultOrientationPref

    /** Per-comic manual override (-1 = follow auto-detect or global default). */
    fun comicReadingMode(comicPathWord: String): Pref<Int> =
        store.getInt("reader_comic_mode_${sanitizeKey(comicPathWord)}", -1)

    /** Per-comic auto-detected reading mode (-1 = none). Never overrides manual setting. */
    fun comicDetectedReadingMode(comicPathWord: String): Pref<Int> =
        store.getInt("reader_comic_detected_mode_${sanitizeKey(comicPathWord)}", -1)

    fun recordDetectedReadingModeIfNeeded(comicPathWord: String, detected: ReadingMode?) {
        if (detected == null || comicPathWord.isBlank()) return
        if (comicReadingMode(comicPathWord).get() >= 0) return
        val pref = comicDetectedReadingMode(comicPathWord)
        if (pref.get() != detected.value) {
            pref.set(detected.value)
        }
    }

    /** Per-comic override (-1 = inherit global default). */
    fun comicOrientation(comicPathWord: String): Pref<Int> =
        store.getInt("reader_comic_orient_${sanitizeKey(comicPathWord)}", -1)

    // ---- Pager & Zoom Behavior ----
    fun imageScaleType() = imageScaleTypePref
    fun zoomStartPosition() = zoomStartPositionPref
    fun landscapeZoom() = landscapeZoomPref
    fun doubleTapZoom() = doubleTapZoomPref

    // ---- Dual Page & Wide Image Handling ----
    fun dualPageSplit() = dualPageSplitPref
    fun dualPageSplitWebtoon() = dualPageSplitWebtoonPref
    fun dualPageSplitInvert() = dualPageSplitInvertPref
    fun dualPageRotateToFit() = dualPageRotateToFitPref
    fun dualPageRotateToFitWebtoon() = dualPageRotateToFitWebtoonPref
    fun dualPageRotateInvert() = dualPageRotateInvertPref
    fun doublePages() = doublePagesPref
    fun doublePageMode() = doublePageModePref
    fun resolveDoublePageMode(rawMode: Int = doublePageModePref.get(), legacyDoublePages: Boolean = doublePagesPref.get()): DoublePageMode {
        return if (rawMode >= 0) {
            DoublePageMode.fromValue(rawMode)
        } else if (legacyDoublePages) {
            DoublePageMode.ON
        } else {
            DoublePageMode.AUTO_LANDSCAPE
        }
    }
    fun shiftDoublePage() = shiftDoublePagePref

    // ---- Webtoon Behavior ----
    fun webtoonSidePadding() = webtoonSidePaddingPref
    fun webtoonGaps() = webtoonGapsPref
    fun webtoonDisableZoomOut() = webtoonDisableZoomOutPref
    fun autoScrollSpeed() = autoScrollSpeedPref // 0 = off, 1..10

    // ---- Navigation & Hardware ----
    fun tapZoneLayout() = tapZoneLayoutPref
    fun invertTapping() = invertTappingPref
    fun tappingInvertMode() = tappingInvertModePref
    fun resolveTappingInvertMode(
        rawMode: Int = tappingInvertModePref.get(),
        legacyInvert: Boolean = invertTappingPref.get(),
    ): TappingInvertMode {
        return if (rawMode >= 0) {
            TappingInvertMode.fromValue(rawMode)
        } else if (legacyInvert) {
            TappingInvertMode.HORIZONTAL
        } else {
            TappingInvertMode.NONE
        }
    }
    fun navigateToPan() = navigateToPanPref
    fun showTapZoneOverlayOnChange() = showTapZoneOverlayOnChangePref
    fun volumeKeysEnabled() = volumeKeysEnabledPref
    fun volumeKeysInverted() = volumeKeysInvertedPref
    fun keepScreenOn() = keepScreenOnPref
    fun cutoutShortEdges() = cutoutShortEdgesPref
    fun showPageNumber() = showPageNumberPref
    fun showChapterEndComments() = showChapterEndCommentsPref
    fun preloadPages() = preloadPagesPref
    fun readerThreads() = readerThreadsPref

    // ---- Appearance, Brightness & Eye-Care Filters ----
    fun cropBorders() = cropBordersPref
    fun cropBordersWebtoon() = cropBordersWebtoonPref
    fun backgroundColor() = backgroundColorPref
    fun customBrightness() = customBrightnessPref
    /** -75..100: negative values apply a dark dim scrim below system minimum brightness. */
    fun customBrightnessValue() = customBrightnessValuePref
    fun colorFilter() = colorFilterPref
    /** ARGB color int, defaults to warm eye-care amber tint. */
    fun colorFilterValue() = colorFilterValuePref
    fun colorFilterBlendMode() = colorFilterBlendModePref
    fun grayscale() = grayscalePref
    fun invertedColors() = invertedColorsPref

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}

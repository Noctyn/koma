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

    // ---- Core Reading Mode & Orientation ----
    fun defaultReadingMode() = store.getInt("reader_default_mode", ReadingMode.WEBTOON.value)
    fun defaultOrientation() = store.getInt("reader_default_orientation", ReaderOrientation.FREE.value)

    /** Per-comic override (-1 = inherit global default). */
    fun comicReadingMode(comicPathWord: String): Pref<Int> =
        store.getInt("reader_comic_mode_${sanitizeKey(comicPathWord)}", -1)

    /** Per-comic override (-1 = inherit global default). */
    fun comicOrientation(comicPathWord: String): Pref<Int> =
        store.getInt("reader_comic_orient_${sanitizeKey(comicPathWord)}", -1)

    // ---- Pager & Zoom Behavior ----
    fun imageScaleType() = store.getInt("reader_scale_type", ImageScaleType.FIT_SCREEN.value)
    fun zoomStartPosition() = store.getInt("reader_zoom_start", ZoomStartPosition.AUTOMATIC.value)
    fun landscapeZoom() = store.getBoolean("reader_landscape_zoom", true)
    fun doubleTapZoom() = store.getBoolean("reader_double_tap_zoom", true)

    // ---- Dual Page & Wide Image Handling ----
    fun dualPageSplit() = store.getBoolean("reader_dual_page_split", false)
    fun dualPageSplitInvert() = store.getBoolean("reader_dual_page_split_invert", false)
    fun dualPageRotateToFit() = store.getBoolean("reader_dual_page_rotate", false)
    fun dualPageRotateInvert() = store.getBoolean("reader_dual_page_rotate_invert", false)
    fun doublePages() = store.getBoolean("reader_double_pages", false)
    fun shiftDoublePage() = store.getBoolean("reader_shift_double_page", false)

    // ---- Webtoon Behavior ----
    fun webtoonSidePadding() = store.getInt("reader_webtoon_side_padding", 0)
    fun webtoonGaps() = store.getBoolean("reader_webtoon_gaps", false)
    fun webtoonDisableZoomOut() = store.getBoolean("reader_webtoon_disable_zoom_out", true)
    fun autoScrollSpeed() = store.getInt("reader_auto_scroll_speed", 0) // 0 = off, 1..10

    // ---- Navigation & Hardware ----
    fun tapZoneLayout() = store.getInt("reader_tap_zone", TapZoneLayout.EDGE.value)
    fun invertTapping() = store.getBoolean("reader_invert_tapping", false)
    fun showTapZoneOverlayOnChange() = store.getBoolean("reader_show_tap_zone_overlay", true)
    fun volumeKeysEnabled() = store.getBoolean("reader_volume_keys", false)
    fun volumeKeysInverted() = store.getBoolean("reader_volume_keys_inverted", false)
    fun keepScreenOn() = store.getBoolean("reader_keep_screen_on", true)
    fun cutoutShortEdges() = store.getBoolean("reader_cutout_short_edges", true)
    fun showPageNumber() = store.getBoolean("reader_show_page_number", true)
    fun preloadPages() = store.getInt("reader_preload_pages", 3)

    // ---- Appearance, Brightness & Eye-Care Filters ----
    fun cropBorders() = store.getBoolean("reader_crop_borders", false)
    fun backgroundColor() = store.getInt("reader_bg_color", ReaderBackground.BLACK.value)
    fun customBrightness() = store.getBoolean("reader_custom_brightness", false)
    /** -75..100: negative values apply a dark dim scrim below system minimum brightness. */
    fun customBrightnessValue() = store.getInt("reader_custom_brightness_value", 0)
    fun colorFilter() = store.getBoolean("reader_color_filter", false)
    /** ARGB color int, defaults to warm eye-care amber tint. */
    fun colorFilterValue() = store.getInt("reader_color_filter_value", 0x33FFAE42)
    fun colorFilterBlendMode() = store.getInt("reader_color_filter_mode", ColorFilterBlendMode.DEFAULT.value)
    fun grayscale() = store.getBoolean("reader_grayscale", false)
    fun invertedColors() = store.getBoolean("reader_inverted_colors", false)

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}

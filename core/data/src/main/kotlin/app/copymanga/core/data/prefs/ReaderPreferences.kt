package app.copymanga.core.data.prefs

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

/**
 * Lean reader preferences for CopyManga V2 (only actively used settings).
 */
class ReaderPreferences(private val store: PrefStore) {

    fun defaultReadingMode() = store.getInt("reader_default_mode", ReadingMode.WEBTOON.value)

    fun defaultOrientation() = store.getInt("reader_default_orientation", ReaderOrientation.FREE.value)

    fun cropBorders() = store.getBoolean("reader_crop_borders", false)

    fun tapZoneLayout() = store.getInt("reader_tap_zone", TapZoneLayout.EDGE.value)

    fun volumeKeysEnabled() = store.getBoolean("reader_volume_keys", false)

    fun volumeKeysInverted() = store.getBoolean("reader_volume_keys_inverted", false)

    fun keepScreenOn() = store.getBoolean("reader_keep_screen_on", true)

    fun backgroundColor() = store.getInt("reader_bg_color", ReaderBackground.BLACK.value)

    fun showPageNumber() = store.getBoolean("reader_show_page_number", true)

    fun webtoonSidePadding() = store.getInt("reader_webtoon_side_padding", 0)

    fun preloadPages() = store.getInt("reader_preload_pages", 3)

    fun customBrightness() = store.getBoolean("reader_custom_brightness", false)

    fun customBrightnessValue() = store.getInt("reader_custom_brightness_value", 0)
}

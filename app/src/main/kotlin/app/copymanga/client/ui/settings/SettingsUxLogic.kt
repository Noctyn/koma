package app.copymanga.client.ui.settings

import app.copymanga.core.data.prefs.ReaderOrientation
import java.util.Locale

/**
 * Settings categories and pure summary label formatters (JVM-testable, no ImageVector references here
 * so local unit tests never initialize Compose graphics paths).
 */
enum class SettingsCategory(
    val title: String,
    val subtitle: String,
) {
    APPEARANCE("外观与个性化", "主题模式、毛玻璃与动效"),
    READER("漫画阅读器", "阅读模式、章末评论与显示"),
    NETWORK("网络与线路", "API 节点、画质与图片格式"),
    SYNC("账号与同步", "密码 / Token 登录与云端同步"),
    STORAGE("存储与数据", "离线占用、缓存清理与下载"),
    ABOUT("关于 Koma", "版本信息与意见反馈"),
}

fun settingsCategoryFromKey(key: String?): SettingsCategory? {
    if (key.isNullOrBlank()) return null
    return SettingsCategory.entries.firstOrNull { it.name == key }
}

fun themeModeShortLabel(mode: String): String = when (mode) {
    "light" -> "浅色"
    "dark" -> "深色"
    else -> "跟随系统"
}

fun readingModeShortLabel(mode: Int): String = when (mode) {
    0 -> "条漫"
    1 -> "左→右"
    2 -> "右→左"
    3 -> "上下翻页"
    else -> "默认"
}

fun orientationShortLabel(orientation: Int): String = when (orientation) {
    ReaderOrientation.PORTRAIT.value -> "竖屏"
    ReaderOrientation.LANDSCAPE.value -> "横屏"
    else -> "跟随系统"
}

fun imageQualityShortLabel(imageQuality: String, useWebp: Boolean = true): String {
    return when {
        imageQuality == "raw" || imageQuality.isBlank() -> "原图"
        imageQuality.endsWith("px") -> imageQuality
        else -> "${imageQuality}px"
    }
}

fun imageQualityFullLabel(imageQuality: String, useWebp: Boolean): String {
    return "${imageQualityShortLabel(imageQuality)} · ${if (useWebp) "WebP" else "JPG"}"
}

fun formatStorageBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < mb -> trimDecimal(bytes / kb) + " KB"
        bytes < gb -> trimDecimal(bytes / mb) + " MB"
        else -> trimDecimal(bytes / gb) + " GB"
    }
}

private fun trimDecimal(value: Double): String {
    val formatted = String.format(Locale.US, "%.1f", value)
    return if (formatted.endsWith(".0")) formatted.dropLast(2) else formatted
}

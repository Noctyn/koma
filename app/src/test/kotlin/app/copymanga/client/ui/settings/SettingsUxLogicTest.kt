package app.copymanga.client.ui.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsUxLogicTest {

    @Test
    fun `theme short label maps known and unknown values`() {
        assertEquals("跟随系统", themeModeShortLabel("system"))
        assertEquals("浅色", themeModeShortLabel("light"))
        assertEquals("深色", themeModeShortLabel("dark"))
        assertEquals("跟随系统", themeModeShortLabel("weird"))
    }

    @Test
    fun `reading and orientation short labels cover all enum values`() {
        val readingLabels = (0..3).map { readingModeShortLabel(it) }
        assertEquals(listOf("条漫", "左→右", "右→左", "上下翻页"), readingLabels)
        assertEquals("默认", readingModeShortLabel(99))
        assertEquals("跟随系统", orientationShortLabel(0))
        assertEquals("竖屏", orientationShortLabel(1))
        assertEquals("横屏", orientationShortLabel(2))
    }

    @Test
    fun `image quality summary and bytes formatter format clean strings`() {
        assertEquals("原图", imageQualityShortLabel("raw", true))
        assertEquals("1500px", imageQualityShortLabel("1500", false))
        assertEquals("1500px", imageQualityShortLabel("1500px", true))
        assertEquals("1500px · JPG", imageQualityFullLabel("1500", false))
        assertEquals("0 B", formatStorageBytes(0))
        assertEquals("512 B", formatStorageBytes(512))
        assertEquals("1 KB", formatStorageBytes(1024))
        assertEquals("1.5 MB", formatStorageBytes(1572864))
    }

    @Test
    fun `settings categories are complete and safely resolved from key`() {
        assertEquals(6, SettingsCategory.entries.size)
        val names = SettingsCategory.entries.map { it.name }
        assertEquals(names.size, names.toSet().size)
        SettingsCategory.entries.forEach { cat ->
            assertTrue(cat.title.isNotBlank())
            assertTrue(cat.subtitle.isNotBlank())
            assertEquals(cat, settingsCategoryFromKey(cat.name))
        }
        assertNull(settingsCategoryFromKey(null))
        assertNull(settingsCategoryFromKey(""))
        assertNull(settingsCategoryFromKey("UNKNOWN_CAT"))
        assertNotNull(settingsCategoryFromKey("APPEARANCE"))
    }
}

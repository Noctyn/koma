package app.copymanga.feature.reader.viewer

import app.copymanga.core.data.prefs.TapZoneLayout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TapNavigationTest {

    @Test
    fun rightAndLeft_respectsHorizontalInversion() {
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.RIGHT_AND_LEFT, 0.1f, 0.5f))
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.RIGHT_AND_LEFT, 0.9f, 0.5f))
        assertEquals(TapAction.MENU, TapNavigation.resolve(TapZoneLayout.RIGHT_AND_LEFT, 0.5f, 0.5f))

        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.RIGHT_AND_LEFT, 0.1f, 0.5f, invertHorizontal = true))
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.RIGHT_AND_LEFT, 0.9f, 0.5f, invertHorizontal = true))
        assertEquals(TapAction.MENU, TapNavigation.resolve(TapZoneLayout.RIGHT_AND_LEFT, 0.5f, 0.5f, invertHorizontal = true))
    }

    @Test
    fun lShaped_respectsVerticalInversion() {
        // Normal: top-center is PREV, bottom-center is NEXT
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.L_SHAPED, 0.5f, 0.1f))
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.L_SHAPED, 0.5f, 0.9f))

        // Vertically inverted: top-center becomes NEXT, bottom-center becomes PREV
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.L_SHAPED, 0.5f, 0.1f, invertVertical = true))
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.L_SHAPED, 0.5f, 0.9f, invertVertical = true))

        // Horizontal zones stay unchanged under vertical-only inversion
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.L_SHAPED, 0.1f, 0.5f, invertVertical = true))
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.L_SHAPED, 0.9f, 0.5f, invertVertical = true))
    }

    @Test
    fun edge_respectsBothInversions() {
        // Normal: top-center PREV, bottom-center NEXT
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.EDGE, 0.5f, 0.1f))
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.EDGE, 0.5f, 0.9f))

        // Both inverted: top-center NEXT, bottom-center PREV, left-middle NEXT, right-middle PREV
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.EDGE, 0.5f, 0.1f, invertHorizontal = true, invertVertical = true))
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.EDGE, 0.5f, 0.9f, invertHorizontal = true, invertVertical = true))
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.EDGE, 0.1f, 0.5f, invertHorizontal = true, invertVertical = true))
        assertEquals(TapAction.PREV, TapNavigation.resolve(TapZoneLayout.EDGE, 0.9f, 0.5f, invertHorizontal = true, invertVertical = true))
    }

    @Test
    fun kindlish_flipsMenuZoneVertically() {
        assertEquals(TapAction.MENU, TapNavigation.resolve(TapZoneLayout.KINDLISH, 0.5f, 0.1f))
        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.KINDLISH, 0.5f, 0.9f))

        assertEquals(TapAction.NEXT, TapNavigation.resolve(TapZoneLayout.KINDLISH, 0.5f, 0.1f, invertVertical = true))
        assertEquals(TapAction.MENU, TapNavigation.resolve(TapZoneLayout.KINDLISH, 0.5f, 0.9f, invertVertical = true))
    }
}

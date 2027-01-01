package app.copymanga.feature.reader.viewer

import app.copymanga.core.data.prefs.TapZoneLayout

enum class TapAction {
    PREV,
    NEXT,
    MENU,
}

object TapNavigation {

    /**
     * Resolves normalized screen tap coordinates (nx, ny in [0f, 1f]) into a [TapAction].
     */
    fun resolve(
        layout: TapZoneLayout,
        nx: Float,
        ny: Float,
        invertHorizontal: Boolean = false,
        invertVertical: Boolean = false,
    ): TapAction {
        val px = if (invertHorizontal) 1f - nx else nx
        val py = if (invertVertical) 1f - ny else ny
        return when (layout) {
            TapZoneLayout.DISABLED -> TapAction.MENU
            TapZoneLayout.RIGHT_AND_LEFT -> when {
                px < 0.33f -> TapAction.PREV
                px > 0.67f -> TapAction.NEXT
                else -> TapAction.MENU
            }
            TapZoneLayout.EDGE -> when {
                px < 0.33f && py > 0.25f -> TapAction.PREV
                px > 0.67f && py > 0.25f -> TapAction.NEXT
                py < 0.25f -> TapAction.PREV
                py > 0.75f -> TapAction.NEXT
                else -> TapAction.MENU
            }
            TapZoneLayout.L_SHAPED -> when {
                py < 0.33f -> TapAction.PREV
                py > 0.67f -> TapAction.NEXT
                px < 0.33f -> TapAction.PREV
                px > 0.67f -> TapAction.NEXT
                else -> TapAction.MENU
            }
            TapZoneLayout.KINDLISH -> when {
                py < 0.25f -> TapAction.MENU
                px < 0.33f -> TapAction.PREV
                else -> TapAction.NEXT
            }
        }
    }
}

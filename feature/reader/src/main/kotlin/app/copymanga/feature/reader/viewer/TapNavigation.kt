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
    ): TapAction {
        val raw = when (layout) {
            TapZoneLayout.DISABLED -> TapAction.MENU
            TapZoneLayout.RIGHT_AND_LEFT -> when {
                nx < 0.33f -> TapAction.PREV
                nx > 0.67f -> TapAction.NEXT
                else -> TapAction.MENU
            }
            TapZoneLayout.EDGE -> when {
                nx < 0.33f && ny > 0.25f -> TapAction.PREV
                nx > 0.67f && ny > 0.25f -> TapAction.NEXT
                ny < 0.25f -> TapAction.PREV
                ny > 0.75f -> TapAction.NEXT
                else -> TapAction.MENU
            }
            TapZoneLayout.L_SHAPED -> when {
                ny < 0.33f -> TapAction.PREV
                ny > 0.67f -> TapAction.NEXT
                nx < 0.33f -> TapAction.PREV
                nx > 0.67f -> TapAction.NEXT
                else -> TapAction.MENU
            }
            TapZoneLayout.KINDLISH -> when {
                ny < 0.25f -> TapAction.MENU
                nx < 0.33f -> TapAction.PREV
                else -> TapAction.NEXT
            }
        }
        if (!invertHorizontal) return raw
        return when (raw) {
            TapAction.PREV -> TapAction.NEXT
            TapAction.NEXT -> TapAction.PREV
            TapAction.MENU -> TapAction.MENU
        }
    }
}

package app.copymanga.client.util

import android.os.Build
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.copymanga.core.design.LocalCmWindowLayout

fun Context.toast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Context.copyToClipboard(label: String, content: String, showToast: Boolean = true) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, content))
    // Android 13+ already shows a system clipboard confirmation overlay; avoid double prompts.
    if (showToast && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        toast("已复制：$label")
    }
}

/**
 * Official Material 3 WindowSizeClass breakpoint for Medium (>= 600dp) and above.
 * Backed by [LocalCmWindowLayout] so split-screen, freeform windows, and foldables adapt consistently.
 */
@Composable
fun isTabletUi(): Boolean = LocalCmWindowLayout.current.isTablet

/** Material 3 Expanded breakpoint (>= 840dp), suitable for wider grids and two-pane layouts. */
@Composable
fun isExpandedUi(): Boolean = LocalCmWindowLayout.current.isExpanded

/** True when two-pane detail layout should be used (Expanded >= 840dp & non-compact height, or Book posture). */
@Composable
fun useTwoPaneDetailUi(): Boolean = LocalCmWindowLayout.current.useTwoPaneDetail

/** Fixed-range side pane width for two-pane detail screens, hinge-aware on foldables. */
@Composable
fun detailSidePaneWidth(): Dp = LocalCmWindowLayout.current.detailSidePaneWidth

/** Adaptive card minimum width for LazyVerticalGrid across Compact / Medium / Expanded / Large tiers. */
@Composable
fun adaptiveCardMinWidth(
    compact: Dp = 100.dp,
    medium: Dp = 144.dp,
    expanded: Dp = 158.dp,
    large: Dp = 172.dp,
): Dp = LocalCmWindowLayout.current.adaptiveCardMinWidth(
    compact = compact,
    medium = medium,
    expanded = expanded,
    large = large,
)

/**
 * Centers wide-screen single-column content (settings, forms, comments, lists) within [maxWidth]
 * while keeping full-width behavior on phones.
 */
@Composable
fun CmCenteredPane(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 780.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            content = content,
        )
    }
}

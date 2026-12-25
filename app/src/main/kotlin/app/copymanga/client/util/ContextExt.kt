package app.copymanga.client.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

fun Context.toast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun Context.copyToClipboard(label: String, content: String, showToast: Boolean = true) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, content))
    if (showToast) {
        toast("已复制：$label")
    }
}

@Composable
fun isTabletUi(): Boolean {
    return LocalConfiguration.current.smallestScreenWidthDp >= 600
}

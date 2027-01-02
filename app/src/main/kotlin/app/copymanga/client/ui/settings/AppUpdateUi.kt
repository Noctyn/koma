package app.copymanga.client.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.client.BuildConfig
import app.copymanga.client.util.AppReleaseInfo
import app.copymanga.client.util.KOMA_RELEASES_PAGE_URL
import app.copymanga.client.util.collectAsState
import app.copymanga.client.util.fetchLatestAppRelease
import app.copymanga.client.util.shouldAutoNotifyUpdate
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.network.core.CopyMangaPreferences
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay

private val autoUpdateTriggeredInProcess = AtomicBoolean(false)

internal fun openExternalUrl(
    context: Context,
    url: String,
    onFallbackMessage: ((String) -> Unit)? = null,
) {
    val opened = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.isSuccess
    if (!opened) {
        val msg = "无法打开浏览器，请手动访问 $url"
        if (onFallbackMessage != null) {
            onFallbackMessage(msg)
        } else {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
internal fun AppReleaseUpdateDialog(
    release: AppReleaseInfo,
    currentVersion: String,
    isAutoCheck: Boolean,
    onDismiss: () -> Unit,
    onIgnoreVersion: (String) -> Unit,
) {
    val context = LocalContext.current
    val feedback = LocalCmFeedback.current
    CmAdaptiveSheet(onDismissRequest = onDismiss) {
        val closeSheet = LocalCmSheetClose.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CmSpace.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "发现新版本 ${release.tagName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "当前版本：v$currentVersion",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = release.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (isAutoCheck) {
                TextButton(
                    onClick = {
                        onIgnoreVersion(release.tagName)
                        closeSheet()
                    },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "忽略此版本，不再自动提示",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = closeSheet,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("稍后")
                }
                Button(
                    onClick = {
                        openExternalUrl(context, release.htmlUrl, feedback::show)
                        closeSheet()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("前往 GitHub 下载")
                }
            }
        }
    }
}

@Composable
internal fun AppUpdateFailureDialog(
    message: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val feedback = LocalCmFeedback.current
    CmConfirmDialog(
        title = "检查更新失败",
        text = "$message\n\n若当前网络无法访问 GitHub，你也可以直接前往 Releases 页面查看最新版本。",
        confirmText = "打开 Releases 页",
        dismissText = "关闭",
        onConfirm = {
            openExternalUrl(context, KOMA_RELEASES_PAGE_URL, feedback::show)
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

/**
 * Silent startup update check mounted once in MainActivity.
 * Only runs on release builds when enabled in settings, and only shows a dialog when
 * a newer, non-ignored version is found. Never disturbs reading or startup on failure.
 */
@Composable
fun AutoUpdateCheckHost(prefs: CopyMangaPreferences) {
    val autoEnabled by prefs.autoCheckUpdate().collectAsState()
    var autoRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }

    LaunchedEffect(Unit) {
        if (!autoEnabled || BuildConfig.DEBUG) return@LaunchedEffect
        if (!autoUpdateTriggeredInProcess.compareAndSet(false, true)) return@LaunchedEffect
        delay(6_000)
        val release = runCatching { fetchLatestAppRelease() }.getOrNull() ?: return@LaunchedEffect
        if (
            shouldAutoNotifyUpdate(
                latestTag = release.tagName,
                currentVersionName = BuildConfig.VERSION_NAME,
                ignoredTag = prefs.ignoredUpdateTag().get(),
                isDebugBuild = BuildConfig.DEBUG,
            )
        ) {
            autoRelease = release
        }
    }

    autoRelease?.let { release ->
        AppReleaseUpdateDialog(
            release = release,
            currentVersion = BuildConfig.VERSION_NAME,
            isAutoCheck = true,
            onDismiss = { autoRelease = null },
            onIgnoreVersion = { tag -> prefs.ignoredUpdateTag().set(tag) },
        )
    }
}

package app.copymanga.client.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.util.koinGet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderQualityQuickDialog(
    onDismiss: () -> Unit,
    onApplied: () -> Unit,
) {
    val preferences: CopyMangaPreferences = remember { koinGet() }
    var selectedQuality by remember { mutableStateOf(preferences.imageQuality().get()) }
    var useWebp by remember { mutableStateOf(preferences.useWebp().get()) }
    var region by remember { mutableStateOf(preferences.region().get()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CmRadius.lg),
        title = { Text("画质与图片线路", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("图片清晰度", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CopyMangaConstants.IMAGE_QUALITIES.forEach { q ->
                        val label = if (q == "raw") "原图" else "${q}px"
                        CmChip(
                            label = label,
                            selected = selectedQuality == q,
                            onClick = { selectedQuality = q },
                        )
                    }
                }
                Text("图片格式", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CmChip(
                        label = "WebP (省流)",
                        selected = useWebp,
                        onClick = { useWebp = true },
                    )
                    CmChip(
                        label = "JPG",
                        selected = !useWebp,
                        onClick = { useWebp = false },
                    )
                }
                Text("网络区域", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CmChip(
                        label = "海外加速",
                        selected = region == "0",
                        onClick = { region = "0" },
                    )
                    CmChip(
                        label = "大陆直连",
                        selected = region == "1",
                        onClick = { region = "1" },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    preferences.imageQuality().set(selectedQuality)
                    preferences.useWebp().set(useWebp)
                    preferences.region().set(region)
                    onApplied()
                    onDismiss()
                },
            ) {
                Text("应用并生效")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

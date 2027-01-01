package app.copymanga.client.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.copymanga.client.util.koinGet
import app.copymanga.core.design.CmAdaptiveFormSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmFormSection
import app.copymanga.core.design.CmSpace
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences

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

    CmAdaptiveFormSheet(
        title = "画质与图片线路",
        subtitle = "统一调整清晰度、图片格式与加速区域",
        confirmText = "应用",
        onConfirm = {
            preferences.imageQuality().set(selectedQuality)
            preferences.useWebp().set(useWebp)
            preferences.region().set(region)
            onApplied()
        },
        onDismiss = onDismiss,
    ) {
        CmFormSection(title = "图片清晰度") {
            FlowRow(
                modifier = Modifier.padding(horizontal = CmSpace.xs),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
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
        }

        CmFormSection(title = "图片格式") {
            FlowRow(
                modifier = Modifier.padding(horizontal = CmSpace.xs),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CmChip(
                    label = "WebP（省流）",
                    selected = useWebp,
                    onClick = { useWebp = true },
                )
                CmChip(
                    label = "JPG",
                    selected = !useWebp,
                    onClick = { useWebp = false },
                )
            }
        }

        CmFormSection(title = "网络区域") {
            FlowRow(
                modifier = Modifier.padding(horizontal = CmSpace.xs),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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

    }
}

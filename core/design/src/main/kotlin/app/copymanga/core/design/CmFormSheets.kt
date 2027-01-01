package app.copymanga.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun CmAdaptiveFormSheet(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    dismissText: String? = "取消",
    confirmEnabled: Boolean = true,
    confirmLoading: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmAdaptiveSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        imePadding = true,
    ) {
        val closeSheet = LocalCmSheetClose.current
        val windowLayout = LocalCmWindowLayout.current
        val bodyMaxHeight = (windowLayout.heightDp * 0.6f).coerceIn(180.dp, 560.dp)

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = CmSpace.lg, end = CmSpace.sm, top = CmSpace.xs, bottom = CmSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(CmSpace.xs))
                CmIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "关闭",
                    onClick = { closeSheet() },
                    tint = contentColor,
                    visualSize = 36.dp,
                    iconSize = 20.dp,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = bodyMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CmSpace.lg)
                    .padding(bottom = CmSpace.md),
                verticalArrangement = Arrangement.spacedBy(CmSpace.md),
                content = content,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CmSpace.lg, vertical = CmSpace.sm),
                horizontalArrangement = Arrangement.spacedBy(CmSpace.sm),
            ) {
                if (dismissText != null) {
                    OutlinedButton(
                        onClick = { closeSheet() },
                        enabled = !confirmLoading,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = CmSize.TouchTarget),
                    ) {
                        Text(text = dismissText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Button(
                    onClick = {
                        onConfirm()
                        closeSheet()
                    },
                    enabled = confirmEnabled && !confirmLoading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CmSize.TouchTarget),
                ) {
                    if (confirmLoading) {
                        CmLoading(
                            size = 18.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(text = confirmText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

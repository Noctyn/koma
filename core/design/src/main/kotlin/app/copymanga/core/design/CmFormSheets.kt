package app.copymanga.core.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
    autoDismissOnConfirm: Boolean = true,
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
        val isSideSheet = windowLayout.useSideSheet
        val bodyMaxHeight = (windowLayout.heightDp * 0.6f).coerceIn(180.dp, 560.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isSideSheet) Modifier.fillMaxHeight() else Modifier),
        ) {
            CmSheetHeader(
                title = title,
                subtitle = subtitle,
                contentColor = contentColor,
                onClose = closeSheet,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSideSheet) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.heightIn(max = bodyMaxHeight)
                        },
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CmSpace.lg)
                    .padding(bottom = CmSpace.md),
                verticalArrangement = Arrangement.spacedBy(CmSpace.md),
                content = content,
            )

            HorizontalDivider(thickness = 0.5.dp, color = cardBorderColor())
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
                        if (autoDismissOnConfirm) closeSheet()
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

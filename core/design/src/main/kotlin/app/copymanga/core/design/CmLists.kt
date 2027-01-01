package app.copymanga.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

class CmListGroupScope {
    internal val entries = mutableListOf<@Composable (Shape) -> Unit>()

    fun item(
        icon: ImageVector,
        title: String,
        subtitle: String? = null,
        iconTint: Color? = null,
        iconContainerColor: Color? = null,
        enabled: Boolean = true,
        trailing: (@Composable () -> Unit)? = null,
        trailingValue: String? = null,
        onClick: () -> Unit,
    ) {
        entries.add { shape ->
            val resolvedTint = iconTint ?: MaterialTheme.colorScheme.primary
            val resolvedContainer = iconContainerColor ?: resolvedTint.copy(alpha = 0.12f)
            Surface(
                shape = shape,
                color = cardContainerColor(),
                border = BorderStroke(0.5.dp, cardBorderColor()),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .cmPressable(enabled = enabled, pressedScale = 0.99f, onClick = onClick),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(CmRadius.sm))
                            .background(if (enabled) resolvedContainer else resolvedContainer.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) resolvedTint else resolvedTint.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (trailing != null) {
                        trailing()
                    } else {
                        if (!trailingValue.isNullOrBlank()) {
                            Text(
                                text = trailingValue,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    fun switchItem(
        icon: ImageVector,
        title: String,
        subtitle: String? = null,
        checked: Boolean,
        iconTint: Color? = null,
        iconContainerColor: Color? = null,
        enabled: Boolean = true,
        onCheckedChange: (Boolean) -> Unit,
    ) {
        entries.add { shape ->
            Surface(
                shape = shape,
                color = cardContainerColor(),
                border = BorderStroke(0.5.dp, cardBorderColor()),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                CmSwitchRow(
                    title = title,
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    subtitle = subtitle,
                    leadingIcon = icon,
                    iconTint = iconTint ?: MaterialTheme.colorScheme.primary,
                    iconContainerColor = iconContainerColor,
                    enabled = enabled,
                )
            }
        }
    }

    fun customItem(content: @Composable (Shape) -> Unit) {
        entries.add(content)
    }
}

fun cmSegmentedShape(index: Int, count: Int): Shape {
    val outer = CmRadius.lg
    val inner = CmRadius.xs
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner,
        )
        index == count - 1 -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer,
        )
        else -> RoundedCornerShape(inner)
    }
}

@Composable
fun CmListGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: CmListGroupScope.() -> Unit,
) {
    val scope = CmListGroupScope().apply(content)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = CmSpace.xs),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            scope.entries.forEachIndexed { index, render ->
                render(cmSegmentedShape(index, scope.entries.size))
            }
        }
    }
}

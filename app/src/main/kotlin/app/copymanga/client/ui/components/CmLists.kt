package app.copymanga.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable

class CmListGroupScope {
    internal val entries = mutableListOf<@Composable (Shape) -> Unit>()

    fun item(
        icon: ImageVector,
        title: String,
        subtitle: String? = null,
        iconTint: Color? = null,
        iconContainerColor: Color? = null,
        trailing: (@Composable () -> Unit)? = null,
        onClick: () -> Unit,
    ) {
        entries.add { shape ->
            val cm = MaterialTheme.cm
            val resolvedTint = iconTint ?: MaterialTheme.colorScheme.primary
            val resolvedContainer = iconContainerColor ?: resolvedTint.copy(alpha = 0.14f)
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(0.5.dp, cm.cardBorder, shape)
                    .cmPressable(pressedScale = 0.985f, onClick = onClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(CmRadius.sm))
                            .background(resolvedContainer),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = resolvedTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (trailing != null) {
                        trailing()
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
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
        onCheckedChange: (Boolean) -> Unit,
    ) {
        item(
            icon = icon,
            title = title,
            subtitle = subtitle,
            iconTint = iconTint,
            iconContainerColor = iconContainerColor,
            trailing = {
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                )
            },
            onClick = { onCheckedChange(!checked) },
        )
    }

    fun customItem(content: @Composable (Shape) -> Unit) {
        entries.add(content)
    }
}

fun cmSegmentedShape(index: Int, count: Int): Shape {
    val outer = 22.dp
    val inner = 6.dp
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = CmSpace.xs),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            scope.entries.forEachIndexed { index, render ->
                render(cmSegmentedShape(index, scope.entries.size))
            }
        }
    }
}

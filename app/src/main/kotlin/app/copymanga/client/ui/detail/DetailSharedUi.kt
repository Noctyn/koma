package app.copymanga.client.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmMotion
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSize
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cmPressable

/**
 * Unified 52-56dp primary capsule CTA with AnimatedContent crossfade label.
 */
@Composable
fun DetailPrimaryCtaButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.PlayArrow,
) {
    val reducedMotion = LocalCmReducedMotion.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f, fill = false),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        fadeIn(tween(if (reducedMotion) 60 else 180)) togetherWith
                            fadeOut(tween(if (reducedMotion) 60 else 130))
                    },
                    label = "detailCtaLabel",
                ) { target ->
                    Text(
                        text = target,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Unified tonal action tile used by comic/novel/cartoon/portrait detail docks.
 * Outer touch target >= 48dp (actual height ~72dp), merged semantics with selected flag.
 */
@Composable
fun DetailActionTile(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    iconContent: (@Composable (Color) -> Unit)? = null,
) {
    val contentTarget = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bgTarget = when {
        highlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> cardContainerColor()
    }
    val bgColor by androidx.compose.animation.animateColorAsState(bgTarget, tween(180), label = "detailTileBg")
    val contentColor by androidx.compose.animation.animateColorAsState(contentTarget, tween(180), label = "detailTileFg")
    val shape = RoundedCornerShape(CmRadius.md)

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(0.5.dp, if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else cardBorderColor()),
        contentColor = contentColor,
        modifier = modifier
            .semantics(mergeDescendants = true) { selected = highlighted }
            .clip(shape)
            .cmPressable(enabled = enabled, pressedScale = 0.96f, role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 70.dp)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Box(
                modifier = Modifier.size(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CmLoading(size = 18.dp, color = contentColor)
                } else if (iconContent != null) {
                    iconContent(contentColor)
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Single-bounce (1 -> 1.2 -> spring 1) + icon crossfade icon slot for favorite / bookmark actions.
 * Skips animation on first composition; disabled under reducedMotion.
 */
@Composable
fun DetailBouncyToggleIcon(
    active: Boolean,
    activeIcon: ImageVector = Icons.Filled.Favorite,
    inactiveIcon: ImageVector = Icons.Outlined.FavoriteBorder,
    tint: Color,
) {
    val reducedMotion = LocalCmReducedMotion.current
    val scaleAnim = remember { Animatable(1f) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (!hasInitialized) {
            hasInitialized = true
            return@LaunchedEffect
        }
        if (!reducedMotion) {
            scaleAnim.animateTo(1.2f, animationSpec = tween(durationMillis = 105))
            scaleAnim.animateTo(1f, animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    AnimatedContent(
        targetState = active,
        transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(120)) },
        modifier = Modifier.graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value },
        label = "detailToggleIcon",
    ) { isActive ->
        Icon(
            imageVector = if (isActive) activeIcon else inactiveIcon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

/**
 * Rotating sort order toggle with 48dp touch area.
 */
@Composable
fun DetailSortToggle(
    descending: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    positiveText: String = "正序",
    negativeText: String = "倒序",
) {
    val reducedMotion = LocalCmReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (descending) 180f else 0f,
        animationSpec = tween(if (reducedMotion) 60 else 240, easing = CmMotion.StandardEasing),
        label = "detailSortRotation",
    )
    val shape = CircleShape
    Surface(
        shape = shape,
        color = cardContainerColor(),
        border = BorderStroke(0.5.dp, cardBorderColor()),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .heightIn(min = CmSize.TouchTarget)
            .widthIn(min = CmSize.TouchTarget)
            .clip(shape)
            .cmPressable(pressedScale = 0.97f, onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showLabel) 12.dp else 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = if (descending) "当前倒序，切换正序" else "当前正序，切换倒序",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
            if (showLabel) {
                Text(
                    text = if (descending) negativeText else positiveText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Tag chips flow showing first 8 tags + "+N" expand chip with AnimatedVisibility.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailTagFlow(
    tags: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    onTagClick: ((name: String, pathWord: String) -> Unit)? = null,
) {
    if (tags.isEmpty()) return
    val reducedMotion = LocalCmReducedMotion.current
    var expanded by remember(tags) { mutableStateOf(false) }
    val previewCount = 8
    val visiblePreview = if (expanded || tags.size <= previewCount) tags else tags.take(previewCount)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(if (reducedMotion) 60 else 200)),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            visiblePreview.forEach { (name, path) ->
                if (onTagClick != null && path.isNotBlank()) {
                    CmChip(
                        label = "# $name",
                        selected = false,
                        onClick = { onTagClick.invoke(name, path) },
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.5.dp, cardBorderColor()),
                    ) {
                        Text(
                            text = "# $name",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            if (tags.size > previewCount && !expanded) {
                CmChip(
                    label = "+${tags.size - previewCount}",
                    selected = false,
                    onClick = { expanded = true },
                    trailingIcon = Icons.Rounded.ExpandMore,
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(if (reducedMotion) 60 else 180)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                tags.drop(previewCount).forEach { (name, path) ->
                    if (onTagClick != null && path.isNotBlank()) {
                        CmChip(
                            label = "# $name",
                            selected = false,
                            onClick = { onTagClick.invoke(name, path) },
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.5.dp, cardBorderColor()),
                        ) {
                            Text(
                                text = "# $name",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                CmChip(
                    label = "收起标签",
                    selected = true,
                    onClick = { expanded = false },
                    trailingIcon = Icons.Rounded.ExpandLess,
                )
            }
        }
    }
}

package app.copymanga.core.design

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import java.util.Locale

fun formatPopularCount(popular: Long): String = when {
    popular >= 100_000_000L -> String.format(Locale.ROOT, "%.1f亿", popular / 100_000_000.0)
    popular >= 10_000L -> String.format(Locale.ROOT, "%.1f万", popular / 10_000.0)
    else -> popular.toString()
}

@Composable
fun CopyMangaSectionHeader(
    title: String,
    subtitle: String? = null,
    onMoreClick: (() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val horizontalPadding = LocalCmWindowLayout.current.horizontalPadding
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (onMoreClick != null || trailingContent != null) 48.dp else 36.dp)
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingContent != null || onMoreClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
            trailingContent?.invoke(this)
            if (onMoreClick != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = CmSize.TouchTarget)
                    .cmPressable(pressedScale = 0.96f, onClick = onMoreClick),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.5.dp, cardBorderColor(), CircleShape)
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "更多",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            }
            }
        }
    }
}

@Composable
fun CopyMangaCoverCard(
    title: String,
    coverUrl: String,
    subtitle: String? = null,
    badge: String? = null,
    badgeIcon: ImageVector? = null,
    badgeIconTint: Color = Color.Unspecified,
    rankIndex: Int? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = null,
    aspectRatio: Float = 0.72f,
    coverSharedElementKey: String? = null,
    subtitleIcon: ImageVector? = null,
    subtitleIconTint: Color? = null,
    metaContent: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val reducedMotion = LocalCmReducedMotion.current
    val cardShape = RoundedCornerShape(CmRadius.md)
    val context = LocalContext.current

    Column(
        modifier = modifier
            .then(if (cardWidth != null) Modifier.width(cardWidth) else Modifier.fillMaxWidth())
            .semantics(mergeDescendants = true) {}
            .cmPressable(onLongClick = onLongClick, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .then(
                    if (!isDark) {
                        Modifier.shadow(
                            elevation = 3.dp,
                            shape = cardShape,
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.12f),
                        )
                    } else {
                        Modifier
                    },
                )
                .then(if (coverSharedElementKey != null) Modifier.cmSharedCoverElement(coverSharedElementKey) else Modifier)
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(0.5.dp, cm.cardBorder, cardShape),
        ) {
            val model = remember(coverUrl, coverSharedElementKey, reducedMotion, context) {
                if (coverSharedElementKey != null && !reducedMotion) {
                    ImageRequest.Builder(context).data(coverUrl).crossfade(false).build()
                } else {
                    coverUrl
                }
            }
            var coverLoadFailed by remember(coverUrl) { mutableStateOf(false) }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { coverLoadFailed = true },
                onSuccess = { coverLoadFailed = false },
                modifier = Modifier.fillMaxSize(),
            )
            if (coverLoadFailed) {
                Icon(
                    imageVector = Icons.Outlined.BrokenImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(32.dp),
                )
            }
            if (!badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(cm.coverScrim),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .clip(CircleShape)
                        .background(cm.scrimChip)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (badgeIcon != null) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = if (badgeIconTint == Color.Unspecified) cm.flame else badgeIconTint,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (rankIndex != null) {
                CopyMangaRankBadge(
                    rank = rankIndex,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        if (metaContent != null || !subtitle.isNullOrBlank() || subtitleIcon != null) {
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                when {
                    metaContent != null -> metaContent()
                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (subtitleIcon != null) {
                                Icon(
                                    imageVector = subtitleIcon,
                                    contentDescription = null,
                                    tint = subtitleIconTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = subtitle.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CmCoverCard(
    title: String,
    coverUrl: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    subtitleIcon: ImageVector? = null,
    subtitleIconTint: Color? = null,
    sharedElementKey: String? = null,
    onLongClick: (() -> Unit)? = null,
) = CopyMangaCoverCard(
    title = title,
    coverUrl = coverUrl,
    subtitle = subtitle,
    badge = badge,
    onClick = onClick,
    modifier = modifier,
    coverSharedElementKey = sharedElementKey,
    subtitleIcon = subtitleIcon,
    subtitleIconTint = subtitleIconTint,
    onLongClick = onLongClick,
)

@Composable
fun CopyMangaRankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    val shape = CircleShape
    val brush = remember(rank, cm) {
        when (rank) {
            1 -> Brush.linearGradient(listOf(cm.gold, Color(0xFFFFD86B)))
            2 -> Brush.linearGradient(listOf(cm.silver, Color(0xFFD5DCE6)))
            3 -> Brush.linearGradient(listOf(cm.bronze, Color(0xFFE7A972)))
            else -> Brush.linearGradient(
                listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.5f)),
            )
        }
    }
    val textColor = when (rank) {
        1, 2 -> cm.onMedalDark
        else -> Color.White
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .border(0.5.dp, Color.White.copy(alpha = 0.4f), shape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
        )
    }
}

@Composable
fun CopyMangaQuickActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val squircle = RoundedCornerShape(CmRadius.md)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .cmPressable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(50.dp)
                .clip(squircle)
                .background(containerColor)
                .border(0.5.dp, contentColor.copy(alpha = 0.12f), squircle),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(23.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CopyMangaShimmerBlock(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(CmRadius.md),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .cmShimmer(),
    )
}

@Composable
fun CopyMangaErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onSurfaceColor: Color = MaterialTheme.colorScheme.onSurface,
    onSurfaceVariantColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val fontScale = LocalDensity.current.fontScale
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "加载遇到一点问题",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = onSurfaceColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message.ifBlank { "请检查网络连接或尝试切换线路" },
            style = MaterialTheme.typography.bodyMedium,
            color = onSurfaceVariantColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        val retryButton: @Composable (Modifier) -> Unit = { btnMod ->
            Button(
                onClick = onRetry,
                shape = CircleShape,
                modifier = btnMod.heightIn(min = CmSize.TouchTarget),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("重试")
            }
        }
        val secondaryButton: @Composable (Modifier) -> Unit = { btnMod ->
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                FilledTonalButton(
                    onClick = onSecondaryAction,
                    shape = CircleShape,
                    modifier = btnMod.heightIn(min = CmSize.TouchTarget),
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
        if (fontScale > 1.35f) {
            Column(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                retryButton(Modifier.fillMaxWidth())
                secondaryButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                retryButton(Modifier)
                secondaryButton(Modifier)
            }
        }
    }
}

@Composable
fun CopyMangaEmptyView(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                modifier = Modifier.heightIn(min = CmSize.TouchTarget),
                contentPadding = PaddingValues(horizontal = 24.dp),
            ) {
                Text(actionLabel, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun CopyMangaViewModeToggleButton(
    isListMode: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CmIconButton(
        icon = if (isListMode) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
        contentDescription = if (isListMode) "切换网格视图" else "切换列表视图",
        onClick = onToggle,
        modifier = modifier,
    )
}

@Composable
fun CopyMangaRankTrendBadge(
    riseSort: Int,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    val (icon, tint, bg) = when {
        riseSort > 0 -> Triple(Icons.Rounded.ArrowUpward, cm.rise, cm.rise.copy(alpha = 0.14f))
        riseSort < 0 -> Triple(Icons.Rounded.ArrowDownward, cm.fall, cm.fall.copy(alpha = 0.14f))
        else -> Triple(
            Icons.Rounded.Remove,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
    Surface(
        color = bg,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp),
            )
            if (riseSort != 0) {
                Text(
                    text = kotlin.math.abs(riseSort).toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tint,
                )
            }
        }
    }
}

@Composable
fun CopyMangaListItemCard(
    title: String,
    coverUrl: String,
    subtitle: String? = null,
    meta: String? = null,
    badge: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCoverClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val cm = MaterialTheme.cm
    val cardShape = RoundedCornerShape(CmRadius.lg)
    Surface(
        shape = cardShape,
        color = cardContainerColor(),
        border = BorderStroke(0.5.dp, cardBorderColor()),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .semantics(mergeDescendants = trailingContent == null && onCoverClick == null) {}
            .cmPressable(onLongClick = onLongClick, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = coverUrl,
                contentDescription = if (onCoverClick != null) "$title 详情" else null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(64.dp)
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(CmRadius.sm))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(0.5.dp, cm.cardBorder, RoundedCornerShape(CmRadius.sm))
                    .then(
                        if (onCoverClick != null) {
                            Modifier.cmPressable(pressedScale = 0.96f, onClickLabel = "查看作品详情", onClick = onCoverClick)
                        } else {
                            Modifier
                        },
                    ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (!meta.isNullOrBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (trailingContent != null) {
                trailingContent()
            } else {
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

@Composable
fun CmChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    enabled: Boolean = true,
    trailingIcon: ImageVector? = null,
) {
    val cm = MaterialTheme.cm
    val reducedMotion = LocalCmReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 0.96f else 1f,
        animationSpec = tween(120),
        label = "cmChipPressScale",
    )
    val bgTarget = if (selected) selectedContainerColor else MaterialTheme.colorScheme.surfaceContainerHigh
    val fgTarget = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor by animateColorAsState(bgTarget, tween(180), label = "cmChipBg")
    val contentColor by animateColorAsState(fgTarget, tween(180), label = "cmChipFg")
    val borderColor = if (selected) Color.Transparent else cm.cardBorder

    Box(
        modifier = modifier
            .heightIn(min = CmSize.TouchTarget)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(containerColor)
                .border(0.5.dp, borderColor, CircleShape)
                .heightIn(min = 32.dp)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
                maxLines = 1,
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CmLoading(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    LoadingIndicator(
        modifier = modifier.size(size),
        color = color,
    )
}

@Composable
fun CmButtonRow(
    primaryLabel: String,
    primaryIcon: ImageVector?,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    secondaryIcon: ImageVector?,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryEnabled: Boolean = true,
    secondaryLoading: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onPrimaryClick,
            shape = CircleShape,
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 14.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = CmSize.TouchTarget),
        ) {
            if (primaryIcon != null) {
                Icon(primaryIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilledTonalButton(
            onClick = onSecondaryClick,
            enabled = secondaryEnabled,
            shape = CircleShape,
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 14.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = CmSize.TouchTarget),
        ) {
            if (secondaryLoading) {
                CmLoading(size = 18.dp)
                Spacer(Modifier.width(6.dp))
            } else if (secondaryIcon != null) {
                Icon(secondaryIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CmLazyListPaginationEffect(
    listState: LazyListState,
    hasMore: Boolean,
    isLoading: Boolean,
    hasError: Boolean = false,
    buffer: Int = 4,
    onLoadMore: () -> Unit,
) {
    val currentHasMore by rememberUpdatedState(hasMore)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentHasError by rememberUpdatedState(hasError)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)

    LaunchedEffect(listState) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val shouldLoad = total > 0 &&
                lastVisible >= (total - 1 - buffer).coerceAtLeast(0) &&
                currentHasMore &&
                !currentIsLoading &&
                !currentHasError
            shouldLoad to total
        }
            .distinctUntilChanged()
            .filter { it.first }
            .collect { currentOnLoadMore() }
    }
}

@Composable
fun CmLazyGridPaginationEffect(
    gridState: LazyGridState,
    hasMore: Boolean,
    isLoading: Boolean,
    hasError: Boolean = false,
    buffer: Int = 6,
    onLoadMore: () -> Unit,
) {
    val currentHasMore by rememberUpdatedState(hasMore)
    val currentIsLoading by rememberUpdatedState(isLoading)
    val currentHasError by rememberUpdatedState(hasError)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)

    LaunchedEffect(gridState) {
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val shouldLoad = total > 0 &&
                lastVisible >= (total - 1 - buffer).coerceAtLeast(0) &&
                currentHasMore &&
                !currentIsLoading &&
                !currentHasError
            shouldLoad to total
        }
            .distinctUntilChanged()
            .filter { it.first }
            .collect { currentOnLoadMore() }
    }
}

@Composable
fun CmPaginationFooter(
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        isLoading -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                CmLoading(size = 28.dp)
            }
        }
        !error.isNullOrBlank() -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = CmSize.TouchTarget),
                ) {
                    Text("重试")
                }
            }
        }
    }
}

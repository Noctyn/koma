package app.copymanga.core.design

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import dev.chrisbanes.haze.HazeState

@Composable
fun CmDetailHero(
    title: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    topPadding: Dp = 64.dp,
    coverWidth: Dp = 122.dp,
    coverAspectRatio: Float = 0.72f,
    fadeTargetColor: Color = MaterialTheme.colorScheme.background,
    onCoverClick: (() -> Unit)? = null,
    coverSharedElementKey: String? = null,
    metaContent: @Composable ColumnScope.() -> Unit = {},
    footerContent: (@Composable () -> Unit)? = null,
) {
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val background = fadeTargetColor
    val primaryTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.36f else 0.48f)
    val coverShape = RoundedCornerShape(CmRadius.md)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        val context = LocalContext.current
        val supportsRenderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (!coverUrl.isNullOrBlank()) {
            val backdropRequest = remember(coverUrl, context) {
                ImageRequest.Builder(context)
                    .data(coverUrl)
                    .size(120, 160)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .then(if (supportsRenderBlur) Modifier.blur(28.dp) else Modifier)
                    .drawWithCache {
                        val topAlpha = if (supportsRenderBlur) {
                            if (isDark) 0.48f else 0.32f
                        } else {
                            if (isDark) 0.26f else 0.16f
                        }
                        val maskBrush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = topAlpha),
                            0.65f to Color.Black.copy(alpha = if (supportsRenderBlur) 0.18f else 0.08f),
                            1f to Color.Transparent,
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                        }
                    },
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to primaryTint,
                        0.55f to background.copy(alpha = if (isDark) 0.72f else 0.8f),
                        1f to background,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = topPadding, start = CmSpace.md, end = CmSpace.md, bottom = CmSpace.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .width(coverWidth)
                        .aspectRatio(coverAspectRatio)
                        .shadow(
                            elevation = if (isDark) 12.dp else 8.dp,
                            shape = coverShape,
                            ambientColor = Color.Black.copy(alpha = 0.28f),
                            spotColor = Color.Black.copy(alpha = 0.3f),
                        )
                        .then(if (coverSharedElementKey != null) Modifier.cmSharedCoverElement(coverSharedElementKey) else Modifier)
                        .clip(coverShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.75.dp, cm.glassStroke, coverShape)
                        .then(
                            if (onCoverClick != null) {
                                Modifier.cmPressable(role = Role.Button, onClick = onCoverClick)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val coverRequest = remember(coverUrl, context) {
                        if (coverUrl.isNullOrBlank()) {
                            null
                        } else {
                            ImageRequest.Builder(context)
                                .data(coverUrl)
                                .crossfade(false)
                                .build()
                        }
                    }
                    var coverLoadFailed by remember(coverUrl) { mutableStateOf(false) }
                    AsyncImage(
                        model = coverRequest ?: coverUrl,
                        contentDescription = if (onCoverClick != null) "$title 封面，点击查看大图" else null,
                        contentScale = ContentScale.Crop,
                        onError = { coverLoadFailed = true },
                        onSuccess = { coverLoadFailed = false },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (coverLoadFailed || coverUrl.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.BrokenImage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(30.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    metaContent()
                }
            }

            if (footerContent != null) {
                Spacer(Modifier.height(16.dp))
                footerContent()
            }
        }
    }
}

@Composable
fun CmDetailGlassTopBar(
    title: String,
    scrolledPastHero: Boolean,
    hazeState: HazeState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    collapseProgress: Float? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val cm = MaterialTheme.cm
    val reducedMotion = LocalCmReducedMotion.current
    val resolvedProgress = (collapseProgress ?: if (scrolledPastHero) 1f else 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = resolvedProgress,
        animationSpec = tween(durationMillis = if (reducedMotion) 100 else 220, easing = CmMotion.StandardEasing),
        label = "cmDetailTopBarScrim",
    )
    val barProgress = if (collapseProgress != null) resolvedProgress else animatedProgress

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = barProgress }
                .cmGlass(
                    shape = RectangleShape,
                    state = hazeState,
                    blurRadius = 22.dp,
                    tintAlpha = if (MaterialTheme.cmIsDark) 0.88f else 0.82f,
                    tintColor = if (MaterialTheme.cmIsDark) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    fallbackAlpha = 1f,
                    showBorder = false,
                ),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = CmSpace.sm, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CmGlassIconButton(
                    onClick = onBack,
                    hazeState = null,
                    size = 40.dp,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { alpha = barProgress },
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = cm.cardBorder.copy(alpha = cm.cardBorder.alpha * barProgress),
            )
        }
    }
}

@Composable
fun CmDetailSynopsisCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var hasOverflow by remember(text) { mutableStateOf(false) }
    val canToggle = hasOverflow || expanded
    val cardShape = RoundedCornerShape(CmRadius.lg)
    Surface(
        shape = cardShape,
        color = cardContainerColor(),
        border = BorderStroke(0.5.dp, cardBorderColor()),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .cmPressable(enabled = canToggle, pressedScale = 0.995f, onClick = { expanded = !expanded })
            .semantics { stateDescription = if (expanded) "简介已展开" else "简介已折叠" },
    ) {
        Column(
            modifier = Modifier
                .animateContentSize(animationSpec = tween(240, easing = CmMotion.StandardEasing))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = text.trim(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!expanded) hasOverflow = result.hasVisualOverflow
                },
            )
            if (hasOverflow || expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (expanded) "收起简介" else "展开全部",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CmCoverLightboxDialog(
    coverUrl: String,
    title: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        var scale by remember { mutableStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val transformState = rememberTransformableState { zoomChange, panChange, _ ->
            val nextScale = (scale * zoomChange).coerceIn(1f, 3.5f)
            scale = nextScale
            offset = if (nextScale <= 1.02f) Offset.Zero else offset + panChange
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.05f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.2f
                            }
                        },
                        onTap = { onDismiss() },
                    )
                }
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = coverUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .transformable(state = transformState)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .clip(RoundedCornerShape(CmRadius.lg)),
            )
            CmIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "关闭封面预览",
                onClick = onDismiss,
                tint = Color.White,
                containerColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding(),
            )
        }
    }
}

package app.copymanga.client.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import app.copymanga.client.ui.design.cmGlass
import app.copymanga.client.ui.design.cmIsDark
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import dev.chrisbanes.haze.HazeState
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable

@Composable
fun CmDetailHero(
    title: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    topPadding: Dp = 64.dp,
    coverWidth: Dp = 122.dp,
    coverAspectRatio: Float = 0.72f,
    onCoverClick: (() -> Unit)? = null,
    metaContent: @Composable ColumnScope.() -> Unit = {},
    footerContent: (@Composable () -> Unit)? = null,
) {
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val background = MaterialTheme.colorScheme.background
    val primaryTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.40f else 0.55f)
    val coverShape = RoundedCornerShape(CmRadius.md)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        // Atmospheric blurred backdrop (downsampled to avoid decoding full-res cover twice)
        val context = LocalContext.current
        val supportsRenderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (!coverUrl.isNullOrBlank()) {
            val backdropRequest = remember(coverUrl, context) {
                ImageRequest.Builder(context)
                    .data(coverUrl)
                    .size(120, 160)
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
                            if (isDark) 0.52f else 0.36f
                        } else {
                            if (isDark) 0.28f else 0.18f
                        }
                        val maskBrush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = topAlpha),
                            0.65f to Color.Black.copy(alpha = if (supportsRenderBlur) 0.20f else 0.08f),
                            1f to Color.Transparent,
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
                        }
                    },
            )
        }

        // Ambient primary + background fade scrim
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to primaryTint,
                        0.55f to background.copy(alpha = if (isDark) 0.72f else 0.78f),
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
                            elevation = if (isDark) 12.dp else 10.dp,
                            shape = coverShape,
                            ambientColor = Color.Black.copy(alpha = 0.32f),
                            spotColor = Color.Black.copy(alpha = 0.36f),
                        )
                        .clip(coverShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.75.dp, cm.glassStroke, coverShape)
                        .then(
                            if (onCoverClick != null) {
                                Modifier.cmPressable(onClick = onCoverClick)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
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
    actions: @Composable RowScope.() -> Unit = {},
) {
    val cm = MaterialTheme.cm
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (scrolledPastHero) {
                    Modifier.cmGlass(
                        shape = RectangleShape,
                        state = hazeState,
                        blurRadius = 22.dp,
                        tintAlpha = 0.82f,
                        tintColor = MaterialTheme.colorScheme.surface,
                        showBorder = false,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = CmSpace.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CmGlassIconButton(
                onClick = onBack,
                hazeState = hazeState,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = scrolledPastHero,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        if (scrolledPastHero) {
            HorizontalDivider(color = cm.cardBorder)
        }
    }
}

@Composable
fun CmDetailSynopsisCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    val cm = MaterialTheme.cm
    var expanded by remember(text) { mutableStateOf(false) }
    var hasOverflow by remember(text) { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(CmRadius.md)
    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(0.5.dp, cm.cardBorder, cardShape)
            .clickable(enabled = hasOverflow || expanded) { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier
                .animateContentSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (expanded) "收起简介" else "展开全部",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
fun CmDetailLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 68.dp, start = CmSpace.md, end = CmSpace.md),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CopyMangaShimmerBlock(
                modifier = Modifier
                    .width(122.dp)
                    .aspectRatio(0.72f),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.85f).height(26.dp))
                CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.55f).height(18.dp))
                CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.72f).height(16.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CopyMangaShimmerBlock(
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(48.dp),
            )
            CopyMangaShimmerBlock(
                shape = CircleShape,
                modifier = Modifier.width(104.dp).height(48.dp),
            )
        }
        CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth().height(92.dp))
        CopyMangaShimmerBlock(modifier = Modifier.fillMaxWidth(0.4f).height(22.dp))
        repeat(5) {
            CopyMangaShimmerBlock(
                shape = RoundedCornerShape(CmRadius.sm),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            )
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = coverUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(CmRadius.lg)),
            )
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

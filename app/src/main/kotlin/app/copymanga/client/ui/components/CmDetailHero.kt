package app.copymanga.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.copymanga.client.ui.design.cmIsDark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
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
        // Atmospheric blurred backdrop
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .blur(28.dp)
                    .drawWithCache {
                        val maskBrush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = if (isDark) 0.52f else 0.36f),
                            0.65f to Color.Black.copy(alpha = 0.20f),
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

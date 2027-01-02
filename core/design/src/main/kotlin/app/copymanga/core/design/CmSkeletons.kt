package app.copymanga.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun CmSkeletonCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(CmRadius.lg),
    content: @Composable () -> Unit,
) {
    Surface(
        shape = shape,
        color = cardContainerColor(),
        border = BorderStroke(0.5.dp, cardBorderColor()),
        tonalElevation = 0.dp,
        modifier = modifier,
    ) {
        content()
    }
}

/**
 * Mirrors CopyMangaCoverCard:
 * cover (aspectRatio, CmRadius.md) + 6dp + title line (15dp) + 5dp + subtitle line (12dp).
 */
@Composable
internal fun CmCoverCardSkeletonItem(
    aspectRatio: Float = 0.72f,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        CopyMangaShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio),
            shape = RoundedCornerShape(CmRadius.md),
        )
        Spacer(Modifier.height(6.dp))
        CopyMangaShimmerBlock(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .fillMaxWidth(0.88f)
                .height(15.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
        Spacer(Modifier.height(5.dp))
        CopyMangaShimmerBlock(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .fillMaxWidth(0.54f)
                .height(12.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
    }
}

/**
 * Cover grid skeleton matching CmCoverGridCells (GridCells.Adaptive) column count when columns is null.
 */
@Composable
fun CmCoverGridSkeleton(
    modifier: Modifier = Modifier,
    columns: Int? = null,
    rows: Int = 4,
    horizontalPadding: Dp = LocalCmWindowLayout.current.horizontalPadding,
    topPadding: Dp = 0.dp,
    aspectRatio: Float = 0.72f,
    minCellWidth: Dp? = null,
) {
    val windowLayout = LocalCmWindowLayout.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        val spacing = windowLayout.gridSpacing
        val resolvedCols = columns ?: run {
            val available = (maxWidth - horizontalPadding * 2).coerceAtLeast(0.dp)
            val minW = minCellWidth ?: windowLayout.adaptiveCardMinWidth()
            ((available.value + spacing.value) / (minW.value + spacing.value)).toInt().coerceAtLeast(1)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = false)
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = topPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            repeat(rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    repeat(resolvedCols) {
                        CmCoverCardSkeletonItem(
                            aspectRatio = aspectRatio,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * List skeleton mirroring CopyMangaListItemCard (Surface CmRadius.lg, 10dp padding, 64dp cover, 12dp gap).
 */
@Composable
fun CmListSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 8,
    horizontalPadding: Dp = LocalCmWindowLayout.current.horizontalPadding,
    topPadding: Dp = 0.dp,
    coverAspectRatio: Float = 0.72f,
    showCover: Boolean = true,
    showBadge: Boolean = true,
    cardPadding: Dp = 10.dp,
    itemSpacing: Dp = 10.dp,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .verticalScroll(rememberScrollState(), enabled = false)
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = topPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        repeat(itemCount) {
            CmSkeletonCard(shape = RoundedCornerShape(CmRadius.lg)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(cardPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showCover) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier
                                .width(64.dp)
                                .aspectRatio(coverAspectRatio),
                            shape = RoundedCornerShape(CmRadius.sm),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier.fillMaxWidth(if (showCover) 0.85f else 0.72f).height(17.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                        CopyMangaShimmerBlock(
                            modifier = Modifier.fillMaxWidth(0.55f).height(14.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                        if (showBadge) {
                            CopyMangaShimmerBlock(
                                modifier = Modifier.width(86.dp).height(20.dp),
                                shape = CircleShape,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rank list skeleton mirroring FeaturedRankSubTab cards (rank number + cover + 3-line meta: title, author, heat).
 */
@Composable
fun CmRankListSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 8,
    horizontalPadding: Dp = LocalCmWindowLayout.current.horizontalPadding,
    columns: Int = 1,
) {
    val resolvedCols = columns.coerceAtLeast(1)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .verticalScroll(rememberScrollState(), enabled = false)
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(itemCount / resolvedCols) { rowIdx ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(resolvedCols) { colIdx ->
                    val isPodium = (rowIdx * resolvedCols + colIdx) < 3
                    CmSkeletonCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(CmRadius.lg),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = if (isPodium) 12.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CopyMangaShimmerBlock(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(if (isPodium) 28.dp else 24.dp),
                                shape = RoundedCornerShape(CmRadius.xs),
                            )
                            CopyMangaShimmerBlock(
                                modifier = Modifier
                                    .width(if (isPodium) 70.dp else 60.dp)
                                    .aspectRatio(0.72f),
                                shape = RoundedCornerShape(CmRadius.sm),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CopyMangaShimmerBlock(
                                    modifier = Modifier.fillMaxWidth(0.82f).height(16.dp),
                                    shape = RoundedCornerShape(CmRadius.xs),
                                )
                                CopyMangaShimmerBlock(
                                    modifier = Modifier.fillMaxWidth(0.48f).height(13.dp),
                                    shape = RoundedCornerShape(CmRadius.xs),
                                )
                                CopyMangaShimmerBlock(
                                    modifier = Modifier.width(64.dp).height(13.dp),
                                    shape = RoundedCornerShape(CmRadius.xs),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Unified animated comment / roast card skeleton mirroring CommentCardItem.
 */
@Composable
fun CmCommentListSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 6,
    horizontalPadding: Dp = LocalCmWindowLayout.current.horizontalPadding,
    verticalSpacing: Dp = CmSpace.sm,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        repeat(itemCount) {
            CmSkeletonCard(shape = RoundedCornerShape(CmRadius.md)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            CopyMangaShimmerBlock(
                                modifier = Modifier.width(96.dp).height(13.dp),
                                shape = RoundedCornerShape(CmRadius.xs),
                            )
                            CopyMangaShimmerBlock(
                                modifier = Modifier.width(64.dp).height(11.dp),
                                shape = RoundedCornerShape(CmRadius.xs),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        CopyMangaShimmerBlock(
                            modifier = Modifier.size(26.dp),
                            shape = CircleShape,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier.fillMaxWidth(0.94f).height(14.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                        CopyMangaShimmerBlock(
                            modifier = Modifier.fillMaxWidth(0.62f).height(14.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Plain text card list skeleton for feedback / orders / membership goods (title+desc lines with optional trailing pill).
 */
@Composable
fun CmSimpleCardListSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 6,
    horizontalPadding: Dp = LocalCmWindowLayout.current.horizontalPadding,
    itemSpacing: Dp = CmSpace.sm,
    showTrailing: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
    ) {
        repeat(itemCount) {
            CmSkeletonCard(shape = RoundedCornerShape(CmRadius.md)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CmSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier.fillMaxWidth(0.72f).height(16.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                        CopyMangaShimmerBlock(
                            modifier = Modifier.fillMaxWidth(0.48f).height(12.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                    }
                    if (showTrailing) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier
                                .width(76.dp)
                                .height(32.dp),
                            shape = CircleShape,
                        )
                    }
                }
            }
        }
    }
}
/**
 * Topic banner list skeleton mirroring CopyMangaTopicsScreen (16:7.8 wide banner cards with 14dp spacing).
 */
@Composable
fun CmTopicBannerListSkeleton(
    modifier: Modifier = Modifier,
    itemCount: Int = 5,
    horizontalPadding: Dp = LocalCmWindowLayout.current.horizontalPadding,
    topPadding: Dp = horizontalPadding,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = topPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(itemCount) {
            CopyMangaShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.8f),
                shape = RoundedCornerShape(CmRadius.lg),
            )
        }
    }
}

/**
 * Theme index skeleton mirroring CopyMangaThemeIndexScreen (search pill + A-Z strip + grouped pill cloud).
 */
@Composable
fun CmThemeIndexSkeleton(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = CmSpace.md,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Search box placeholder
        CopyMangaShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
        )
        // A-Z horizontal filter strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(72.dp, 36.dp, 36.dp, 36.dp, 36.dp, 36.dp, 36.dp).forEach { w ->
                CopyMangaShimmerBlock(
                    modifier = Modifier
                        .width(w)
                        .height(34.dp),
                    shape = CircleShape,
                )
            }
        }
        // Grouped theme pill cloud sections
        val rowWidths = listOf(
            listOf(76.dp, 62.dp, 88.dp, 68.dp),
            listOf(84.dp, 70.dp, 64.dp, 92.dp),
            listOf(66.dp, 94.dp, 72.dp, 58.dp),
        )
        repeat(3) { sectionIdx ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CopyMangaShimmerBlock(
                    modifier = Modifier
                        .width(56.dp)
                        .height(18.dp),
                    shape = RoundedCornerShape(CmRadius.xs),
                )
                rowWidths.forEachIndexed { rIdx, widths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        widths.forEachIndexed { cIdx, w ->
                            val delta = ((sectionIdx + rIdx + cIdx) % 3) * 6
                            CopyMangaShimmerBlock(
                                modifier = Modifier
                                    .width(w + delta.dp)
                                    .height(36.dp),
                                shape = CircleShape,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Discover (featured) home skeleton mirroring Banner (16:8.5 / 225dp tablet + 5 dots),
 * optional ContinueReading cards, and 漫画推荐 (header with 2 pills + 2 rows on phone / 1 row on tablet).
 */
@Composable
fun CmDiscoverHomeSkeleton(
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    continueReadingCount: Int = 0,
) {
    val windowLayout = LocalCmWindowLayout.current
    val hp = windowLayout.horizontalPadding
    val isTablet = windowLayout.isTablet
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        val cols = when {
            maxWidth >= 880.dp -> 6
            maxWidth >= 600.dp -> 5
            else -> 3
        }
        val recRows = if (cols == 3) 2 else 1
        val rowSpacing = if (cols >= 5) 14.dp else 10.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = false)
                .padding(top = topPadding + 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // 1. Banner + 5 pager dots
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState(), enabled = false)
                            .padding(horizontal = hp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        repeat(2) {
                            CopyMangaShimmerBlock(
                                modifier = Modifier
                                    .width(440.dp)
                                    .height(225.dp),
                                shape = RoundedCornerShape(CmRadius.lg),
                            )
                        }
                    }
                } else {
                    CopyMangaShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hp)
                            .aspectRatio(16f / 8.5f),
                        shape = RoundedCornerShape(CmRadius.lg),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(5) { idx ->
                        CopyMangaShimmerBlock(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (idx == 0) 18.dp else 6.dp, height = 6.dp),
                            shape = CircleShape,
                        )
                    }
                }
            }

            // 2. Optional Continue reading header + exact card count (1 or 2)
            if (continueReadingCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier.width(92.dp).height(26.dp),
                            shape = RoundedCornerShape(CmRadius.xs),
                        )
                        CopyMangaShimmerBlock(
                            modifier = Modifier.width(56.dp).height(26.dp),
                            shape = CircleShape,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState(), enabled = false)
                            .padding(horizontal = hp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(continueReadingCount.coerceIn(1, 2)) {
                            CmSkeletonCard(
                                modifier = Modifier
                                    .width(256.dp)
                                    .height(116.dp),
                                shape = RoundedCornerShape(CmRadius.lg),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CopyMangaShimmerBlock(
                                        modifier = Modifier
                                            .width(70.dp)
                                            .aspectRatio(0.72f),
                                        shape = RoundedCornerShape(CmRadius.sm),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            CopyMangaShimmerBlock(
                                                modifier = Modifier.fillMaxWidth(0.9f).height(15.dp),
                                                shape = RoundedCornerShape(CmRadius.xs),
                                            )
                                            CopyMangaShimmerBlock(
                                                modifier = Modifier.fillMaxWidth(0.55f).height(12.dp),
                                                shape = RoundedCornerShape(CmRadius.xs),
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CopyMangaShimmerBlock(
                                                modifier = Modifier.weight(1f).height(4.dp),
                                                shape = CircleShape,
                                            )
                                            CopyMangaShimmerBlock(
                                                modifier = Modifier.size(32.dp),
                                                shape = CircleShape,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Recommendations header (title + 换一批 + 更多) + cover grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CopyMangaShimmerBlock(
                        modifier = Modifier.width(92.dp).height(26.dp),
                        shape = RoundedCornerShape(CmRadius.xs),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier.width(72.dp).height(28.dp),
                            shape = CircleShape,
                        )
                        CopyMangaShimmerBlock(
                            modifier = Modifier.width(56.dp).height(28.dp),
                            shape = CircleShape,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    repeat(recRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                        ) {
                            repeat(cols) {
                                CmCoverCardSkeletonItem(
                                    aspectRatio = 0.72f,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

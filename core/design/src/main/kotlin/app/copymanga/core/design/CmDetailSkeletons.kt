package app.copymanga.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val HERO_TOP_PADDING_DP = 58f

@Composable
private fun DetailHeroFrameSkeleton(
    coverAspectRatio: Float = 0.72f,
    coverWidth: Dp = 122.dp,
    topPadding: Dp = HERO_TOP_PADDING_DP.dp,
    metaContent: @Composable ColumnScope.() -> Unit,
) {
    val isDark = MaterialTheme.cmIsDark
    val background = MaterialTheme.colorScheme.background
    val primaryTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.3f else 0.42f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    0f to primaryTint,
                    0.55f to background.copy(alpha = if (isDark) 0.72f else 0.8f),
                    1f to background,
                ),
            ),
    ) {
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
                CopyMangaShimmerBlock(
                    modifier = Modifier
                        .width(coverWidth)
                        .aspectRatio(coverAspectRatio),
                    shape = RoundedCornerShape(CmRadius.md),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CopyMangaShimmerBlock(
                        modifier = Modifier.fillMaxWidth(0.88f).height(28.dp),
                        shape = RoundedCornerShape(CmRadius.xs),
                    )
                    metaContent()
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ActionDockSkeleton(
    tileCount: Int,
    horizontalPadding: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = CmSpace.xs),
        verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
    ) {
        CopyMangaShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = CircleShape,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(tileCount) {
                CopyMangaShimmerBlock(
                    modifier = Modifier
                        .weight(1f)
                        .height(70.dp),
                    shape = RoundedCornerShape(CmRadius.md),
                )
            }
        }
    }
}

@Composable
private fun TagFlowSkeleton() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(64.dp, 84.dp, 58.dp, 74.dp).forEach { chipW ->
            CopyMangaShimmerBlock(
                modifier = Modifier
                    .width(chipW)
                    .height(30.dp),
                shape = CircleShape,
            )
        }
    }
}

@Composable
private fun SynopsisAndTagsBlock(horizontalPadding: Dp) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = CmSpace.xs),
        verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
    ) {
        CmSkeletonCard(shape = RoundedCornerShape(CmRadius.lg)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                listOf(1f, 0.95f, 0.9f, 0.56f).forEach { fraction ->
                    CopyMangaShimmerBlock(
                        modifier = Modifier.fillMaxWidth(fraction).height(16.dp),
                        shape = RoundedCornerShape(CmRadius.xs),
                    )
                }
            }
        }
        TagFlowSkeleton()
    }
}

@Composable
private fun ListSectionHeaderSkeleton(horizontalPadding: Dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 96.dp, height = 26.dp),
                shape = RoundedCornerShape(CmRadius.xs),
            )
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 48.dp, height = 22.dp),
                shape = CircleShape,
            )
        }
        CopyMangaShimmerBlock(
            modifier = Modifier.size(width = 68.dp, height = 46.dp),
            shape = CircleShape,
        )
    }
}

@Composable
private fun ChapterDirectoryHeaderSkeleton(horizontalPadding: Dp) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = CmSpace.md, bottom = CmSpace.xs),
        verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 90.dp, height = 26.dp),
                shape = RoundedCornerShape(CmRadius.xs),
            )
            Spacer(Modifier.size(6.dp))
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 34.dp, height = 22.dp),
                shape = CircleShape,
            )
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    CopyMangaShimmerBlock(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(58.dp, 76.dp, 72.dp).forEach { w ->
                CopyMangaShimmerBlock(
                    modifier = Modifier.size(width = w, height = 30.dp),
                    shape = CircleShape,
                )
            }
        }
    }
}

@Composable
private fun ChapterListRowSkeletonLine(horizontalPadding: Dp) {
    CmSkeletonCard(
        shape = RoundedCornerShape(CmRadius.md),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 3.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = CmSpace.sm, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CopyMangaShimmerBlock(
                    modifier = Modifier.fillMaxWidth(0.56f).height(16.dp),
                    shape = RoundedCornerShape(CmRadius.xs),
                )
                CopyMangaShimmerBlock(
                    modifier = Modifier.fillMaxWidth(0.3f).height(12.dp),
                    shape = RoundedCornerShape(CmRadius.xs),
                )
            }
            CopyMangaShimmerBlock(
                modifier = Modifier.size(26.dp),
                shape = RoundedCornerShape(CmRadius.xs),
            )
        }
    }
}

@Composable
private fun chapterSkeletonColumns(useTwoPane: Boolean): Int {
    val windowLayout = LocalCmWindowLayout.current
    return when {
        windowLayout.isLarge -> 6
        useTwoPane -> 3
        windowLayout.isTablet -> 5
        else -> 4
    }
}

@Composable
private fun ChapterGridRowSkeletonLine(horizontalPadding: Dp, columns: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(columns) {
            CopyMangaShimmerBlock(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(CmRadius.sm),
            )
        }
    }
}

fun LazyListScope.cmChapterSkeletonItems(
    isGridMode: Boolean,
    horizontalPadding: Dp,
    useTwoPane: Boolean = false,
    rows: Int = 6,
) {
    if (isGridMode) {
        items(count = rows, key = { "ch_grid_sk_$it" }, contentType = { "ch_grid_sk" }) {
            val columns = chapterSkeletonColumns(useTwoPane)
            ChapterGridRowSkeletonLine(horizontalPadding = horizontalPadding, columns = columns)
        }
    } else {
        items(count = rows, key = { "ch_list_sk_$it" }, contentType = { "ch_list_sk" }) {
            ChapterListRowSkeletonLine(horizontalPadding = horizontalPadding)
        }
    }
}

@Composable
private fun ChapterItemsBlock(
    isGridMode: Boolean,
    horizontalPadding: Dp,
    useTwoPane: Boolean,
    rowCount: Int = 6,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (isGridMode) {
            val columns = chapterSkeletonColumns(useTwoPane)
            repeat(rowCount) {
                ChapterGridRowSkeletonLine(horizontalPadding = horizontalPadding, columns = columns)
            }
        } else {
            repeat(rowCount) {
                ChapterListRowSkeletonLine(horizontalPadding = horizontalPadding)
            }
        }
    }
}

@Composable
private fun DetailTwoPaneFrame(
    leftPaneWidth: Dp,
    rightTopPadding: Dp = 0.dp,
    leftContent: @Composable ColumnScope.() -> Unit,
    rightContent: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .width(leftPaneWidth)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            content = leftContent,
        )
        VerticalDivider(thickness = 0.5.dp, color = cardBorderColor())
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            if (rightTopPadding > 0.dp) {
                Spacer(Modifier.height(rightTopPadding))
            }
            rightContent()
        }
    }
}

// ---------------------------------------------------------------------------
// 1. Comic Detail
// ---------------------------------------------------------------------------

@Composable
fun CmComicDetailSkeleton(
    modifier: Modifier = Modifier,
    isGridMode: Boolean = false,
    useTwoPane: Boolean = false,
    leftPaneWidth: Dp = 360.dp,
    rightTopPadding: Dp = 0.dp,
) {
    val hp = LocalCmWindowLayout.current.horizontalPadding
    if (useTwoPane) {
        DetailTwoPaneFrame(
            leftPaneWidth = leftPaneWidth,
            rightTopPadding = rightTopPadding,
            leftContent = {
                ComicHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
                ActionDockSkeleton(tileCount = 4, horizontalPadding = hp)
                SynopsisAndTagsBlock(hp)
            },
            rightContent = {
                ChapterDirectoryHeaderSkeleton(hp)
                ChapterItemsBlock(isGridMode = isGridMode, horizontalPadding = hp, useTwoPane = true)
            },
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds(),
        ) {
            ComicHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
            ActionDockSkeleton(tileCount = 4, horizontalPadding = hp)
            SynopsisAndTagsBlock(hp)
            ChapterDirectoryHeaderSkeleton(hp)
            ChapterItemsBlock(isGridMode = isGridMode, horizontalPadding = hp, useTwoPane = false, rowCount = 5)
        }
    }
}

@Composable
private fun ComicHeroSkeletonBlock(coverWidth: Dp) {
    DetailHeroFrameSkeleton(coverAspectRatio = 0.72f, coverWidth = coverWidth) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 96.dp, height = 30.dp),
                shape = CircleShape,
            )
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 68.dp, height = 30.dp),
                shape = CircleShape,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 52.dp, height = 22.dp),
                shape = CircleShape,
            )
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 32.dp, height = 13.dp),
                shape = RoundedCornerShape(CmRadius.xs),
            )
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 48.dp, height = 13.dp),
                shape = RoundedCornerShape(CmRadius.xs),
            )
        }
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.78f).height(13.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
    }
}

// ---------------------------------------------------------------------------
// 2. Cartoon (anime) Detail
// ---------------------------------------------------------------------------

@Composable
fun CmCartoonDetailSkeleton(
    modifier: Modifier = Modifier,
    columns: Int = 3,
    useTwoPane: Boolean = false,
    leftPaneWidth: Dp = 360.dp,
    rightTopPadding: Dp = 0.dp,
) {
    val hp = LocalCmWindowLayout.current.horizontalPadding
    val episodeRows: @Composable () -> Unit = {
        ListSectionHeaderSkeleton(hp)
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hp),
        ) {
            repeat(5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(columns) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(CmRadius.sm),
                        )
                    }
                }
            }
        }
    }
    if (useTwoPane) {
        DetailTwoPaneFrame(
            leftPaneWidth = leftPaneWidth,
            rightTopPadding = rightTopPadding,
            leftContent = {
                CartoonHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
                ActionDockSkeleton(tileCount = 1, horizontalPadding = hp)
                SynopsisAndTagsBlock(hp)
            },
            rightContent = { episodeRows() },
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds(),
        ) {
            CartoonHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
            ActionDockSkeleton(tileCount = 1, horizontalPadding = hp)
            SynopsisAndTagsBlock(hp)
            Spacer(Modifier.height(4.dp))
            episodeRows()
        }
    }
}

@Composable
private fun CartoonHeroSkeletonBlock(coverWidth: Dp) {
    DetailHeroFrameSkeleton(coverAspectRatio = 0.72f, coverWidth = coverWidth) {
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.84f).height(14.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.42f).height(14.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
    }
}

// ---------------------------------------------------------------------------
// 3. Novel Detail
// ---------------------------------------------------------------------------

@Composable
fun CmNovelDetailSkeleton(
    modifier: Modifier = Modifier,
    useTwoPane: Boolean = false,
    leftPaneWidth: Dp = 360.dp,
    rightTopPadding: Dp = 0.dp,
) {
    val hp = LocalCmWindowLayout.current.horizontalPadding
    val volumeRows: @Composable () -> Unit = {
        ListSectionHeaderSkeleton(hp)
        Spacer(Modifier.height(4.dp))
        repeat(8) {
            CmSkeletonCard(
                shape = RoundedCornerShape(CmRadius.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hp, vertical = 3.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CopyMangaShimmerBlock(
                        modifier = Modifier.fillMaxWidth(0.62f).height(16.dp),
                        shape = RoundedCornerShape(CmRadius.xs),
                    )
                }
            }
        }
    }
    if (useTwoPane) {
        DetailTwoPaneFrame(
            leftPaneWidth = leftPaneWidth,
            rightTopPadding = rightTopPadding,
            leftContent = {
                NovelHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
                ActionDockSkeleton(tileCount = 2, horizontalPadding = hp)
                SynopsisAndTagsBlock(hp)
            },
            rightContent = { volumeRows() },
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds(),
        ) {
            NovelHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
            ActionDockSkeleton(tileCount = 2, horizontalPadding = hp)
            SynopsisAndTagsBlock(hp)
            Spacer(Modifier.height(4.dp))
            volumeRows()
        }
    }
}

@Composable
private fun NovelHeroSkeletonBlock(coverWidth: Dp) {
    DetailHeroFrameSkeleton(coverAspectRatio = 0.72f, coverWidth = coverWidth) {
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.56f).height(15.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.64f).height(13.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
    }
}

// ---------------------------------------------------------------------------
// 4. Portrait (photobook) Detail
// ---------------------------------------------------------------------------

@Composable
fun CmPortraitDetailSkeleton(
    modifier: Modifier = Modifier,
    columns: Int = 3,
    useTwoPane: Boolean = false,
    leftPaneWidth: Dp = 360.dp,
    rightTopPadding: Dp = 0.dp,
) {
    val hp = LocalCmWindowLayout.current.horizontalPadding
    val galleryRows: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 92.dp, height = 26.dp),
                shape = RoundedCornerShape(CmRadius.xs),
            )
            CopyMangaShimmerBlock(
                modifier = Modifier.size(width = 48.dp, height = 22.dp),
                shape = CircleShape,
            )
        }
        Spacer(Modifier.height(4.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hp),
        ) {
            repeat(4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(columns) {
                        CopyMangaShimmerBlock(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.75f),
                            shape = RoundedCornerShape(CmRadius.sm),
                        )
                    }
                }
            }
        }
    }
    if (useTwoPane) {
        DetailTwoPaneFrame(
            leftPaneWidth = leftPaneWidth,
            rightTopPadding = rightTopPadding,
            leftContent = {
                PortraitHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
                ActionDockSkeleton(tileCount = 1, horizontalPadding = hp)
            },
            rightContent = { galleryRows() },
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds(),
        ) {
            PortraitHeroSkeletonBlock(coverWidth = if (!useTwoPane && LocalCmWindowLayout.current.isTablet) 148.dp else 122.dp)
            ActionDockSkeleton(tileCount = 1, horizontalPadding = hp)
            galleryRows()
        }
    }
}

@Composable
private fun PortraitHeroSkeletonBlock(coverWidth: Dp) {
    DetailHeroFrameSkeleton(coverAspectRatio = 0.75f, coverWidth = coverWidth) {
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.6f).height(15.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
        CopyMangaShimmerBlock(
            modifier = Modifier.fillMaxWidth(0.48f).height(13.dp),
            shape = RoundedCornerShape(CmRadius.xs),
        )
    }
}

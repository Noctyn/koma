package app.copymanga.client.ui.discover

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.res.painterResource
import app.copymanga.client.R

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import app.copymanga.client.util.collectAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import app.copymanga.core.design.cmIsDark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import java.util.Locale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.client.util.isTabletUi
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BannerDto
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.HomeIndexResultsDto
import app.copymanga.core.network.dto.RankItemDto
import app.copymanga.core.network.dto.TopicItemDto
import app.copymanga.client.ui.CopyMangaNavigator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cardBorderColor
import app.copymanga.client.ui.detail.resolveHistoryResumeStartPage
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmGlassTopBar
import app.copymanga.core.design.CmImmersiveTab
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CopyMangaRankBadge
import app.copymanga.core.design.CopyMangaSectionHeader
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmPressable
import app.copymanga.client.ui.cartoon.CartoonDetailScreen
import app.copymanga.client.ui.history.HistoryScreen
import app.copymanga.client.ui.novel.NovelDetailScreen
import app.copymanga.client.ui.portrait.PortraitDetailScreen
import app.copymanga.client.ui.profile.LineSettingsScreen
import app.copymanga.core.data.db.Media_history
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.feature.reader.ReaderEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet
import kotlin.math.absoluteValue
import app.copymanga.client.util.CmTab as VoyagerTab
import app.copymanga.client.util.CmTabScrollBus
import app.copymanga.client.util.pushOnce

@Composable
internal fun HomeThreeColumnGrid(
    comics: List<ComicSummaryDto>,
    showChapterBadge: Boolean,
    onComicClick: (ComicSummaryDto, String) -> Unit,
    maxRows: Int = 2,
    phoneMaxRows: Int = maxRows,
    sectionId: String = "home",
) {
    val reducedMotion = app.copymanga.core.design.LocalCmReducedMotion.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmSpace.md),
    ) {
        val columns = when {
            maxWidth >= 880.dp -> 6
            maxWidth >= 600.dp -> 5
            else -> 3
        }
        val rowsAllowed = if (columns == 3) phoneMaxRows else maxRows
        val displayComics = remember(comics, columns, rowsAllowed) {
            comics.take(columns * rowsAllowed)
        }
        Crossfade(
            targetState = displayComics,
            animationSpec = tween(if (reducedMotion) 80 else 200),
            label = "homeGridCrossfade",
        ) { targetComics ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                targetComics.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (columns >= 5) 14.dp else 10.dp),
                    ) {
                        rowItems.forEach { comic ->
                            val coverKey = if (sectionId.isBlank()) null else "discover:$sectionId:${comic.pathWord}"
                            FeaturedComicGridCard(
                                comic = comic,
                                showPopularity = true,
                                showDate = false,
                                showChapterBadge = showChapterBadge,
                                sharedElementKey = coverKey,
                                onClick = { onComicClick(comic, sectionId) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeRankPodiumSection(
    selectedDateType: String,
    items: List<RankItemDto>,
    onSelectDateType: (String) -> Unit,
    onAllRankClick: () -> Unit,
    onComicClick: (ComicSummaryDto, String) -> Unit,
) {
    val cm = MaterialTheme.cm
    val tabs = listOf("day" to "上升最快", "week" to "周榜", "month" to "月榜")
    val selectedIdx = tabs.indexOfFirst { it.first == selectedDateType }.coerceAtLeast(0)
    val cardShape = RoundedCornerShape(CmRadius.lg)

    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmSpace.md)
            .clip(cardShape)
            .border(0.5.dp, cm.cardBorder, cardShape),
    ) {
        Column {
            // Gradient Header Banner (deep vibrant gradient keeps white text crisp in both Light & Dark modes)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0A6CFF),
                                Color(0xFF6B4BFF),
                                Color(0xFFD94A6A),
                            ),
                        ),
                    )
                    .cmPressable(pressedScale = 0.99f, onClick = onAllRankClick)
                    .padding(horizontal = 18.dp, vertical = 15.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "热度排行榜",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "男频人气风向标",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "全部",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Segmented Date Switch
            CmSegmentedTabs(
                tabs = tabs.map { it.second },
                selectedIndex = selectedIdx,
                onSelect = { onSelectDateType(tabs[it].first) },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )

            // 2 - 1 - 3 Podium Row
            val topThree = items.take(3)
            if (topThree.size >= 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    PodiumColumnItem(
                        rank = 2,
                        item = topThree[1],
                        accent = cm.silver,
                        pedestalHeight = 22.dp,
                        onComicClick = onComicClick,
                        modifier = Modifier.weight(1f),
                    )
                    PodiumColumnItem(
                        rank = 1,
                        item = topThree[0],
                        accent = cm.gold,
                        pedestalHeight = 36.dp,
                        onComicClick = onComicClick,
                        modifier = Modifier.weight(1.18f),
                    )
                    PodiumColumnItem(
                        rank = 3,
                        item = topThree[2],
                        accent = cm.bronze,
                        pedestalHeight = 14.dp,
                        onComicClick = onComicClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    topThree.forEachIndexed { idx, item ->
                        PodiumColumnItem(
                            rank = idx + 1,
                            item = item,
                            accent = when (idx) {
                                0 -> cm.gold
                                1 -> cm.silver
                                else -> cm.bronze
                            },
                            pedestalHeight = 16.dp,
                            onComicClick = onComicClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Compact rows for #4 .. #10
            val rest = items.drop(3)
            if (rest.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rest.forEachIndexed { idx, item ->
                        val comic = item.comic ?: return@forEachIndexed
                        val pop = item.popular.takeIf { it > 0 } ?: comic.popular
                        val rowShape = RoundedCornerShape(CmRadius.sm)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .cmPressable(pressedScale = 0.985f) { onComicClick(comic, "") }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = String.format(Locale.ROOT, "%02d", idx + 4),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.width(28.dp),
                                textAlign = TextAlign.Center,
                            )
                            AsyncImage(
                                model = comic.cover,
                                contentDescription = comic.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(36.dp)
                                    .aspectRatio(0.75f)
                                    .clip(RoundedCornerShape(CmRadius.xs))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            )
                            Text(
                                text = comic.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = cm.flame,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = formatPopularCount(pop),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cm.flame,
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
internal fun PodiumColumnItem(
    rank: Int,
    item: RankItemDto,
    accent: Color,
    pedestalHeight: Dp,
    onComicClick: (ComicSummaryDto, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val comic = item.comic ?: return
    val cm = MaterialTheme.cm
    val pop = item.popular.takeIf { it > 0 } ?: comic.popular
    val coverShape = RoundedCornerShape(CmRadius.md)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(coverShape)
            .cmPressable { onComicClick(comic, "") },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(coverShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.5.dp, accent.copy(alpha = 0.72f), coverShape),
        ) {
            AsyncImage(
                model = comic.cover,
                contentDescription = comic.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            CopyMangaRankBadge(
                rank = rank,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = comic.name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = cm.flame,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = formatPopularCount(pop),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = cm.flame,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        // Metallic gradient podium base
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.38f),
                            accent.copy(alpha = 0.12f),
                        ),
                    ),
                )
                .border(
                    width = 0.5.dp,
                    color = accent.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                ),
        ) {
            if (pedestalHeight >= 20.dp) {
                Text(
                    text = "NO.$rank",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent,
                )
            }
        }
    }
}

@Composable
internal fun ContinueReadingDock(
    entries: List<Media_history>,
    onAllHistoryClick: () -> Unit,
    onDetailClick: (Media_history) -> Unit,
    onResumeClick: (Media_history) -> Unit,
) {
    val cm = MaterialTheme.cm
    val windowLayout = LocalCmWindowLayout.current
    val cardShape = RoundedCornerShape(CmRadius.lg)
    val isSingle = entries.size == 1

    Column(verticalArrangement = Arrangement.spacedBy(CmSpace.sm)) {
        CopyMangaSectionHeader(
            title = "继续阅读",
            onMoreClick = onAllHistoryClick,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = windowLayout.horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(entries, key = { "${it.media_type}:${it.path_word}" }) { entry ->
                val progress = if (entry.total_value > 0L) {
                    (entry.position_value.toFloat() / entry.total_value.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val chapterLabel = buildString {
                    append(entry.item_name.ifBlank { "继续阅读" })
                    if (entry.total_value > 0L && entry.position_value > 0L) {
                        append(" · ${entry.position_value}/${entry.total_value}")
                    }
                }

                Box(
                    modifier = Modifier
                        .then(
                            if (isSingle) {
                                Modifier
                                    .fillParentMaxWidth()
                                    .widthIn(max = 420.dp)
                            } else {
                                Modifier.width(276.dp)
                            },
                        )
                        .heightIn(min = 104.dp)
                        .clip(cardShape)
                        .background(cardContainerColor())
                        .border(0.5.dp, cardBorderColor(), cardShape),
                ) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = entry.cover,
                            contentDescription = "${entry.title} 详情",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(70.dp)
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(CmRadius.sm))
                                .border(0.5.dp, cm.cardBorder, RoundedCornerShape(CmRadius.sm))
                                .cmPressable(pressedScale = 0.96f, onClickLabel = "查看作品详情") {
                                    onDetailClick(entry)
                                },
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 96.dp)
                                .clip(RoundedCornerShape(CmRadius.sm))
                                .cmPressable(pressedScale = 0.985f, onClickLabel = "继续阅读") {
                                    onResumeClick(entry)
                                },
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = entry.title.ifBlank { entry.path_word },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = chapterLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (entry.total_value > 0L) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HeroBannerCarousel(
    banners: List<BannerDto>,
    onBannerClick: (BannerDto) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    val indicatorProgress = remember { Animatable(0f) }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val cm = MaterialTheme.cm
    val isDark = MaterialTheme.cmIsDark
    val isTablet = isTabletUi()
    val bannerShape = RoundedCornerShape(CmRadius.lg)
    val reducedMotion = app.copymanga.core.design.LocalCmReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    val wrapAlpha = remember { Animatable(1f) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isLifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(banners.size, isDragged, isLifecycleResumed, reducedMotion) {
        if (banners.size > 1 && !isDragged && isLifecycleResumed && !reducedMotion) {
            while (true) {
                snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                indicatorProgress.snapTo(0f)
                indicatorProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 4500, easing = LinearEasing),
                )
                val current = pagerState.settledPage
                if (!pagerState.canScrollForward || current >= banners.lastIndex) {
                    // Crossfade through alpha to first page instead of reverse-scrolling intermediate pages.
                    wrapAlpha.animateTo(0f, tween(150))
                    pagerState.scrollToPage(0)
                    wrapAlpha.animateTo(1f, tween(180))
                } else {
                    pagerState.animateScrollToPage(current + 1)
                }
            }
        } else {
            indicatorProgress.snapTo(0f)
        }
    }

    Column {
        HorizontalPager(
            state = pagerState,
            pageSize = if (isTablet) PageSize.Fixed(440.dp) else PageSize.Fill,
            contentPadding = PaddingValues(horizontal = CmSpace.md),
            pageSpacing = if (isTablet) 14.dp else 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = wrapAlpha.value }
                .semantics {
                    stateDescription = "第 ${pagerState.currentPage + 1} / ${banners.size} 张"
                },
        ) { page ->
            val banner = banners[page]

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        if (!isTablet) {
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                .absoluteValue
                                .coerceIn(0f, 1f)
                            val scale = lerp(0.92f, 1f, 1f - pageOffset)
                            scaleX = scale
                            scaleY = scale
                            alpha = lerp(0.76f, 1f, 1f - pageOffset)
                        }
                    }
                    .then(
                        if (isTablet) Modifier.height(225.dp) else Modifier.aspectRatio(16f / 8.5f),
                    )
                    .then(
                        if (!isDark) {
                            Modifier.shadow(
                                elevation = 8.dp,
                                shape = bannerShape,
                                ambientColor = Color.Black.copy(alpha = 0.16f),
                                spotColor = Color.Black.copy(alpha = 0.18f),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(bannerShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(0.75.dp, cm.glassStroke, bannerShape)
                    .cmPressable(pressedScale = 0.98f) { onBannerClick(banner) },
            ) {
                AsyncImage(
                    model = banner.cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.84f),
                                ),
                            ),
                        ),
                )
                // Glass index badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "精选 · ${String.format(Locale.ROOT, "%02d", page + 1)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }

                val title = banner.comic?.name?.ifBlank { banner.brief } ?: banner.brief
                val subtitle = banner.brief.takeIf { it.isNotBlank() && it != title }
                    ?: banner.comic?.displayAuthor()?.takeIf { it.isNotBlank() }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (banners.size > 1) {
            HeroBannerIndicatorRow(
                count = banners.size,
                currentPage = pagerState.currentPage,
                progressProvider = { indicatorProgress.value },
            )
        }
    }
}

@Composable
internal fun HeroBannerIndicatorRow(
    count: Int,
    currentPage: Int,
    progressProvider: () -> Float,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val activeColor = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { idx ->
            val active = currentPage == idx
            if (active) {
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(26.dp)
                        .clip(CircleShape)
                        .background(trackColor)
                        .drawBehind {
                            val fraction = progressProvider().coerceIn(0.15f, 1f)
                            val radius = size.height / 2f
                            drawRoundRect(
                                color = activeColor,
                                size = Size(size.width * fraction, size.height),
                                cornerRadius = CornerRadius(radius, radius),
                            )
                        },
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(trackColor),
                )
            }
        }
    }
}

@Composable
internal fun TopicHorizontalRail(
    topics: List<TopicItemDto>,
    onMoreClick: () -> Unit,
    onTopicClick: (TopicItemDto) -> Unit,
) {
    val cm = MaterialTheme.cm
    val topicShape = RoundedCornerShape(CmRadius.lg)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CopyMangaSectionHeader(
            title = "专题系列",
            subtitle = "编辑部特别策划合集",
            onMoreClick = onMoreClick,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = CmSpace.md),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(topics, key = { it.pathWord.ifBlank { it.title } }) { topic ->
                Box(
                    modifier = Modifier
                        .width(280.dp)
                        .aspectRatio(16f / 8.2f)
                        .clip(topicShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.5.dp, cm.glassStroke, topicShape)
                        .cmPressable(pressedScale = 0.97f) { onTopicClick(topic) },
                ) {
                    AsyncImage(
                        model = topic.cover,
                        contentDescription = topic.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (topic.period.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.88f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = topic.period,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}


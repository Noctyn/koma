package app.copymanga.client.ui.cartoon

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmCoverGridSkeleton
import app.copymanga.core.design.CmLazyGridPaginationEffect
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmWidthTier
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.CartoonSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CartoonHomeContent(
    screenModel: CartoonHomeScreenModel,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    externalGridState: LazyGridState? = null,
) {
    val navigator = LocalNavigator.currentOrThrow
    val feedback = LocalCmFeedback.current
    val reducedMotion = LocalCmReducedMotion.current
    val windowLayout = LocalCmWindowLayout.current
    val state by screenModel.state.collectAsState()
    val cm = MaterialTheme.cm
    val orderings = listOf("-datetime_updated" to "最新更新", "-popular" to "最高人气")

    LaunchedEffect(state.error) {
        val err = state.error
        if (err != null && state.cartoons.isNotEmpty()) feedback.show("刷新失败：$err")
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        val pullRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            state = pullRefreshState,
            isRefreshing = state.isRefreshing,
            onRefresh = { screenModel.load(reset = true, refreshing = true) },
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topPadding + 12.dp),
                )
            },
            modifier = Modifier.weight(1f),
        ) {
            when {
                state.isLoading && state.cartoons.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(top = topPadding + 12.dp)) {
                        CmCoverGridSkeleton(
                            horizontalPadding = windowLayout.horizontalPadding,
                            columns = when (windowLayout.widthTier) {
                                CmWidthTier.COMPACT -> 2
                                CmWidthTier.MEDIUM -> 3
                                else -> 4
                            },
                            aspectRatio = 16f / 10f,
                            topPadding = 0.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                state.error != null && state.cartoons.isEmpty() -> CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load(reset = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
                state.cartoons.isEmpty() -> CopyMangaEmptyView(
                    message = "暂无动画番剧",
                    actionLabel = "刷新",
                    onAction = { screenModel.load(reset = true, refreshing = true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding, bottom = bottomPadding),
                )
                else -> {
                    val gridState = externalGridState ?: rememberLazyGridState()
                    val columns = when (windowLayout.widthTier) {
                        CmWidthTier.COMPACT -> 2
                        CmWidthTier.MEDIUM -> 3
                        else -> 4
                    }
                    CmLazyGridPaginationEffect(
                        gridState = gridState,
                        hasMore = state.hasMore,
                        isLoading = state.isLoading,
                        hasError = state.paginationError != null,
                        onLoadMore = { screenModel.load(reset = false) },
                    )
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(
                            start = windowLayout.horizontalPadding,
                            end = windowLayout.horizontalPadding,
                            top = 0.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(windowLayout.gridSpacing),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "top_spacer", span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height((topPadding - 2.dp).coerceAtLeast(0.dp)))
                        }
                        itemsIndexed(
                            state.cartoons,
                            key = { _, item -> item.pathWord },
                            contentType = { _, _ -> "cartoon_cover" },
                        ) { _, cartoon ->
                            val cardShape = RoundedCornerShape(CmRadius.md)
                            val badge = cartoon.count.takeIf { it > 0 }?.let { "共${it}集" }
                                ?: cartoon.freeType?.display
                            val subtitle = listOfNotNull(
                                cartoon.category?.display,
                                cartoon.years.takeIf(String::isNotBlank),
                            ).joinToString(" · ")

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .semantics(mergeDescendants = true) {}
                                    .cmPressable {
                                        navigator.pushOnce(
                                            CartoonDetailScreen(cartoon.pathWord, cartoon.name, cartoon.cover),
                                        )
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 10f)
                                        .clip(cardShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(0.5.dp, cm.cardBorder, cardShape),
                                ) {
                                    AsyncImage(
                                        model = cartoon.cover,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(cm.coverScrim),
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.45f)),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    if (!badge.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp),
                                        ) {
                                            Text(
                                                text = badge,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    text = cartoon.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    minLines = 2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    minLines = 1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                )
                            }
                        }

                        if (state.isLoading || state.paginationError != null) {
                            item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                                CmPaginationFooter(
                                    isLoading = state.isLoading,
                                    error = state.paginationError,
                                    onRetry = { screenModel.load(reset = false) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class CartoonHomeScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CartoonHomeScreenModel.State>(State()) {

    private var loadJob: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        screenModelScope.launch {
            runCatching { apiService.getCartoonThemes(limit = 50) }
                .onSuccess { res -> mutableState.update { it.copy(themes = res.list) } }
        }
        load(reset = true)
    }

    fun setOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        mutableState.update { it.copy(ordering = ordering) }
        load(reset = true)
    }

    fun setTheme(theme: String?) {
        if (state.value.selectedTheme == theme) return
        mutableState.update { it.copy(selectedTheme = theme) }
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (reset) {
            loadJob?.cancel()
        } else if (loadJob?.isActive == true) {
            return
        }
        val offset = if (reset) 0 else state.value.nextOffset
        val ordering = state.value.ordering
        val theme = state.value.selectedTheme
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing,
                    isRefreshing = refreshing,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    cartoons = if (reset && !refreshing) emptyList() else it.cartoons,
                    nextOffset = if (reset && !refreshing) 0 else it.nextOffset,
                )
            }
            try {
                val res = apiService.getCartoons(
                    limit = 30,
                    offset = offset,
                    ordering = ordering,
                    theme = theme,
                )
                mutableState.update { prev ->
                    val merged = (if (reset) res.list else prev.cartoons + res.list)
                        .distinctBy { it.pathWord }
                    val newOffset = offset + res.list.size
                    prev.copy(
                        isLoading = false,
                        isRefreshing = false,
                        cartoons = merged,
                        nextOffset = newOffset,
                        hasMore = newOffset < res.total && res.list.isNotEmpty(),
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if ((reset && !refreshing) || prev.cartoons.isEmpty()) {
                        prev.copy(isLoading = false, isRefreshing = false, error = err.message ?: "加载失败")
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (refreshing) (err.message ?: "刷新失败") else prev.error,
                            paginationError = if (refreshing) prev.paginationError else (err.message ?: "加载更多失败"),
                        )
                    }
                }
            }
        }
    }

    data class State(
        val ordering: String = "-datetime_updated",
        val selectedTheme: String? = null,
        val themes: List<NamedPathDto> = emptyList(),
        val cartoons: List<CartoonSummaryDto> = emptyList(),
        val nextOffset: Int = 0,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

@Composable
internal fun CartoonFilterRow(
    screenModel: CartoonHomeScreenModel,
    modifier: Modifier = Modifier,
) {
    val state by screenModel.state.collectAsState()
    val windowLayout = LocalCmWindowLayout.current
    val orderings = listOf("-datetime_updated" to "最新更新", "-popular" to "最高人气")
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = windowLayout.horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(orderings, key = { it.first }) { (key, label) ->
            CmChip(
                label = label,
                selected = state.ordering == key,
                onClick = { screenModel.setOrdering(key) },
            )
        }
        if (state.themes.isNotEmpty()) {
            item(key = "all_themes") {
                CmChip(
                    label = "全部分类",
                    selected = state.selectedTheme == null,
                    onClick = { screenModel.setTheme(null) },
                )
            }
            items(state.themes, key = { it.pathWord }) { theme ->
                CmChip(
                    label = theme.name,
                    selected = state.selectedTheme == theme.pathWord,
                    onClick = { screenModel.setTheme(theme.pathWord) },
                )
            }
        }
    }
}

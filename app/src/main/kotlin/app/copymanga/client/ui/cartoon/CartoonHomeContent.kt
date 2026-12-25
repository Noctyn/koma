package app.copymanga.client.ui.cartoon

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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import app.copymanga.client.util.isTabletUi
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.CartoonSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLazyGridPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

@Composable
fun CartoonHomeContent(
    screenModel: CartoonHomeScreenModel,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
) {
    val navigator = LocalNavigator.currentOrThrow
    val state by screenModel.state.collectAsState()
    val cm = MaterialTheme.cm
    val orderings = listOf("-datetime_updated" to "最新更新", "-popular" to "最高人气")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(orderings) { (key, label) ->
                CmChip(
                    label = label,
                    selected = state.ordering == key,
                    onClick = { screenModel.setOrdering(key) },
                )
            }
            if (state.themes.isNotEmpty()) {
                item {
                    CmChip(
                        label = "全部分类",
                        selected = state.selectedTheme == null,
                        onClick = { screenModel.setTheme(null) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                items(state.themes, key = { it.pathWord }) { theme ->
                    CmChip(
                        label = theme.name,
                        selected = state.selectedTheme == theme.pathWord,
                        onClick = { screenModel.setTheme(theme.pathWord) },
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }

        when {
            state.isLoading && state.cartoons.isEmpty() -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CmLoading()
                }
            }
            state.error != null && state.cartoons.isEmpty() -> {
                CopyMangaErrorView(
                    message = state.error.orEmpty(),
                    onRetry = { screenModel.load(reset = true) },
                    modifier = Modifier.padding(bottom = bottomPadding),
                )
            }
            state.cartoons.isEmpty() -> {
                CopyMangaEmptyView(
                    "暂无动画番剧",
                    modifier = Modifier.padding(bottom = bottomPadding),
                )
            }
            else -> {
                val isTablet = isTabletUi()
                val gridState = rememberLazyGridState()
                CmLazyGridPaginationEffect(
                    gridState = gridState,
                    hasMore = state.hasMore,
                    isLoading = state.isLoading,
                    hasError = state.paginationError != null,
                    onLoadMore = { screenModel.load(reset = false) },
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = if (isTablet) GridCells.Adaptive(210.dp) else GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = CmSpace.md,
                        end = CmSpace.md,
                        top = 6.dp,
                        bottom = bottomPadding + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(state.cartoons, key = { _, item -> item.pathWord }) { _, cartoon ->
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
                                .cmPressable {
                                    navigator.push(CartoonDetailScreen(cartoon.pathWord, cartoon.name, cartoon.cover))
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
                                    contentDescription = cartoon.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(cm.coverScrim),
                                )
                                // Play glyph pill
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.48f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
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
                                            .padding(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = cartoon.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            if (subtitle.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                )
                            }
                        }
                    }

                    item(key = "pagination_footer", span = { GridItemSpan(maxLineSpan) }) {
                        CmPaginationFooter(
                            isLoading = state.isLoading && state.cartoons.isNotEmpty(),
                            error = state.paginationError,
                            onRetry = { screenModel.load(reset = false) },
                        )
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

    fun load(reset: Boolean) {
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
                    isLoading = true,
                    error = if (reset) null else it.error,
                    paginationError = null,
                    cartoons = if (reset) emptyList() else it.cartoons,
                    nextOffset = if (reset) 0 else it.nextOffset,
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
                        cartoons = merged,
                        nextOffset = newOffset,
                        hasMore = newOffset < res.total && res.list.isNotEmpty(),
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if (reset || prev.cartoons.isEmpty()) {
                        prev.copy(isLoading = false, error = err.message ?: "加载失败")
                    } else {
                        prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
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
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

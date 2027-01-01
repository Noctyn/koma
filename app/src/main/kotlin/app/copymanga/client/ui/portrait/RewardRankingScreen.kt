package app.copymanga.client.ui.portrait

import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.MannequinRewardDto
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RewardRankingScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { RewardRankingScreenModel() }
        val state by screenModel.state.collectAsState()
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val reducedMotion = LocalCmReducedMotion.current

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "模特打赏榜",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    contentMaxWidth = 720.dp,
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 720.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { screenModel.load(refreshing = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        state.isLoading && state.items.isEmpty() -> {
                            LazyColumn(
                                contentPadding = PaddingValues(windowLayout.horizontalPadding),
                                verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                userScrollEnabled = false,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(6) {
                                    Surface(
                                        shape = RoundedCornerShape(CmRadius.md),
                                        color = cardContainerColor(),
                                        border = BorderStroke(0.5.dp, cardBorderColor()),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                Modifier
                                                    .width(28.dp)
                                                    .height(18.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                            )
                                            Box(
                                                Modifier
                                                    .size(50.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    Modifier
                                                        .width(120.dp)
                                                        .height(14.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                                )
                                                Box(
                                                    Modifier
                                                        .width(80.dp)
                                                        .height(12.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        state.error != null && state.items.isEmpty() -> {
                            CopyMangaErrorView(
                                message = state.error.orEmpty(),
                                onRetry = { screenModel.load() },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        state.items.isEmpty() -> {
                            CopyMangaEmptyView("暂无打赏排行数据", modifier = Modifier.fillMaxSize())
                        }
                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(windowLayout.horizontalPadding),
                                verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(
                                    items = state.items,
                                    key = { _, item -> if (item.id != 0L) "r_${item.id}" else "${item.pathWord}_${item.name}_${item.ticket}" },
                                    contentType = { _, _ -> "reward_rank_row" },
                                ) { idx, item ->
                                    val rank = idx + 1
                                    val isPodium = rank <= 3
                                    val accent = when (rank) {
                                        1 -> cm.gold
                                        2 -> cm.silver
                                        3 -> cm.bronze
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    val displayName = item.userName.ifBlank { item.name }.ifBlank { item.mannequin?.name.orEmpty() }
                                    val imageUrl = item.userAvatar.ifBlank { item.avatar }.ifBlank { item.cover }
                                    val ticketLabel = when {
                                        item.ticket.isNotBlank() -> "打赏礼券 ${item.ticket}"
                                        item.rewardTicket > 0 -> "打赏礼券 ${item.rewardTicket}"
                                        else -> "热度 ${item.popular}"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(CmRadius.md),
                                        color = cardContainerColor(),
                                        border = BorderStroke(
                                            width = if (isPodium) 1.dp else 0.5.dp,
                                            color = if (isPodium) accent.copy(alpha = 0.55f) else cardBorderColor(),
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(
                                                cmItemFadeSpec(reducedMotion),
                                                cmItemPlacementSpec(reducedMotion),
                                                cmItemFadeSpec(reducedMotion),
                                            )
                                            .semantics { stateDescription = "第 $rank 名，$ticketLabel" },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 72.dp)
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .width(36.dp)
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(CmRadius.xs))
                                                    .background(
                                                        if (isPodium) accent.copy(alpha = 0.16f)
                                                        else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                                                    ),
                                            ) {
                                                Text(
                                                    text = "$rank",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = if (isPodium) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            AsyncImage(
                                                model = imageUrl,
                                                contentDescription = displayName.ifBlank { "匿名用户" },
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(50.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                    .border(
                                                        width = if (isPodium) 1.5.dp else 0.5.dp,
                                                        color = if (isPodium) accent else cardBorderColor(),
                                                        shape = CircleShape,
                                                    ),
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Text(
                                                    text = displayName.ifBlank { "匿名用户" },
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = ticketLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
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
        }
    }
}

class RewardRankingScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<RewardRankingScreenModel.State>(State()) {

    init {
        load()
    }

    fun load(refreshing: Boolean = false) {
        if (state.value.isLoading && refreshing) return
        screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing || it.items.isEmpty(),
                    isRefreshing = refreshing && it.items.isNotEmpty(),
                    error = if (it.items.isEmpty()) null else it.error,
                )
            }
            runCatching { apiService.getMannequinRewards(limit = 50, offset = 0) }
                .onSuccess { res ->
                    mutableState.update { it.copy(isLoading = false, isRefreshing = false, items = res.list, error = null) }
                }
                .onFailure { err ->
                    mutableState.update {
                        if (it.items.isEmpty()) {
                            it.copy(isLoading = false, isRefreshing = false, error = err.message ?: "加载失败")
                        } else {
                            it.copy(isLoading = false, isRefreshing = false)
                        }
                    }
                }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val items: List<MannequinRewardDto> = emptyList(),
        val error: String? = null,
    )
}

package app.copymanga.client.ui.portrait

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.MannequinRewardDto
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.cm
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

class RewardRankingScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { RewardRankingScreenModel() }
        val state by screenModel.state.collectAsState()
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val cm = MaterialTheme.cm

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "模特打赏榜",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                }
                state.error != null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.padding(padding),
                    )
                }
                state.items.isEmpty() -> {
                    CopyMangaEmptyView("暂无打赏排行数据", modifier = Modifier.padding(padding))
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize().padding(padding),
                    ) {
                        itemsIndexed(state.items) { idx, item ->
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
                                color = if (rank == 1) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isPodium) 1.dp else 0.5.dp,
                                    color = if (isPodium) accent.copy(alpha = 0.55f) else cm.cardBorder,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (rank < 10) "0$rank" else "$rank",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = if (isPodium) 24.sp else 18.sp,
                                            fontWeight = FontWeight.Black,
                                            fontStyle = FontStyle.Italic,
                                        ),
                                        color = if (isPodium) accent else accent.copy(alpha = 0.55f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(34.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                width = if (isPodium) 1.5.dp else 0.5.dp,
                                                color = if (isPodium) accent else cm.cardBorder,
                                                shape = CircleShape,
                                            ),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName.ifBlank { "匿名用户" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = ticketLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cm.flame,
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

class RewardRankingScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<RewardRankingScreenModel.State>(State()) {

    init {
        load()
    }

    fun load() {
        screenModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            runCatching { apiService.getMannequinRewards(limit = 50, offset = 0) }
                .onSuccess { res -> mutableState.update { it.copy(isLoading = false, items = res.list) } }
                .onFailure { err -> mutableState.update { it.copy(isLoading = false, error = err.message) } }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val items: List<MannequinRewardDto> = emptyList(),
        val error: String? = null,
    )
}

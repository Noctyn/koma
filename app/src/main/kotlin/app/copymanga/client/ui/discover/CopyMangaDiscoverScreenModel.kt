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

class CopyMangaDiscoverScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
    private val historyRepository: HistoryRepository = koinGet(),
) : StateScreenModel<CopyMangaDiscoverScreenModel.State>(State()) {

    init {
        screenModelScope.launch {
            historyRepository.observeRecent(limit = 5L)
                .catch { /* Non-critical local history dock */ }
                .collect { list ->
                    mutableState.update { it.copy(recentHistory = list) }
                }
        }
        load(refresh = false)
    }

    fun selectHomeRankDateType(dateType: String) {
        if (state.value.homeRankDateType == dateType) return
        mutableState.update { it.copy(homeRankDateType = dateType) }
    }

    fun shuffleRecommendations() {
        if (state.value.isShufflingRecs) return
        val nextOffset = state.value.recOffset + 6
        screenModelScope.launch {
            mutableState.update { it.copy(isShufflingRecs = true) }
            runCatching {
                apiService.getRecommendations(pos = 3200102, limit = 6, offset = nextOffset)
            }.onSuccess { res ->
                val items = res.list.mapNotNull { it.resolveComic() }
                if (items.isNotEmpty()) {
                    val wrappedOffset = if (nextOffset + items.size >= res.total) 0 else nextOffset
                    mutableState.update {
                        it.copy(
                            isShufflingRecs = false,
                            shuffledRecs = items,
                            recOffset = wrappedOffset,
                        )
                    }
                } else {
                    val first = runCatching {
                        apiService.getRecommendations(pos = 3200102, limit = 6, offset = 0)
                    }.getOrNull()?.list?.mapNotNull { it.resolveComic() }.orEmpty()
                    mutableState.update {
                        it.copy(
                            isShufflingRecs = false,
                            shuffledRecs = first.ifEmpty { it.shuffledRecs },
                            recOffset = 0,
                        )
                    }
                }
            }.onFailure {
                mutableState.update { it.copy(isShufflingRecs = false) }
            }
        }
    }

    private var loadJob: Job? = null

    fun load(refresh: Boolean) {
        loadJob?.cancel()
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refresh && it.home == null,
                    isRefreshing = refresh,
                    error = null,
                )
            }
            val (homeRes, recsRes) = coroutineScope {
                val homeDeferred = async { runCatching { apiService.getHomeIndex() } }
                val recsDeferred = async {
                    runCatching { apiService.getRecommendations(pos = 3200102, limit = 6, offset = 0) }
                }
                homeDeferred.await() to recsDeferred.await()
            }
            val loadedHome = homeRes.getOrNull() ?: state.value.home
            val needNewestFallback = loadedHome == null || loadedHome.newComics.isEmpty()
            val needRankFallback = loadedHome == null || loadedHome.rankDayComics.list.isEmpty()
            val (newestRes, rankRes) = coroutineScope {
                val newestDeferred = if (needNewestFallback) {
                    async { runCatching { apiService.getNewestUpdates(limit = 6, offset = 0) } }
                } else {
                    null
                }
                val rankDeferred = if (needRankFallback) {
                    async { runCatching { apiService.getRanks(dateType = "day", audienceType = "male", limit = 10) } }
                } else {
                    null
                }
                newestDeferred?.await() to rankDeferred?.await()
            }

            mutableState.update { prev ->
                val home = homeRes.getOrNull() ?: prev.home
                val initialRecs = recsRes.getOrNull()?.list?.mapNotNull { it.resolveComic() }.orEmpty()
                val newest = newestRes?.getOrNull()?.list?.mapNotNull { it.resolveComic() }.orEmpty()
                val ranks = rankRes?.getOrNull()?.list.orEmpty()
                val err = if (home == null && newest.isEmpty() && ranks.isEmpty()) {
                    homeRes.exceptionOrNull()?.message ?: "无法连接拷贝漫画服务器"
                } else {
                    null
                }
                prev.copy(
                    isLoading = false,
                    isRefreshing = false,
                    home = home,
                    shuffledRecs = when {
                        initialRecs.size >= 6 -> initialRecs
                        refresh -> emptyList()
                        else -> prev.shuffledRecs
                    },
                    recOffset = if (refresh) 0 else prev.recOffset,
                    newestComics = newest.ifEmpty { prev.newestComics },
                    fallbackRanks = ranks.ifEmpty { prev.fallbackRanks },
                    error = err,
                )
            }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val isShufflingRecs: Boolean = false,
        val recOffset: Int = 0,
        val shuffledRecs: List<ComicSummaryDto> = emptyList(),
        val homeRankDateType: String = "day",
        val home: HomeIndexResultsDto? = null,
        val newestComics: List<ComicSummaryDto> = emptyList(),
        val fallbackRanks: List<RankItemDto> = emptyList(),
        val recentHistory: List<Media_history> = emptyList(),
        val error: String? = null,
    )
}

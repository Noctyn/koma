package app.copymanga.client.ui.cartoon

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.data.repository.CopyMangaMediaProgress
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.network.dto.CartoonChapterDto
import app.copymanga.core.network.dto.CartoonSummaryDto
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.util.toast
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

class CartoonDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "",
    private val fallbackCover: String = "",
) : Screen() {

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val screenModel = rememberScreenModel(tag = pathWord) { CartoonDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val lifecycleOwner = LocalLifecycleOwner.current
        val detailHazeState = remember { HazeState() }
        val cm = MaterialTheme.cm

        DisposableEffect(lifecycleOwner, screenModel) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    screenModel.refreshProgress()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                state.isLoading && state.cartoon == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                }
                state.error != null && state.cartoon == null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val cartoon = state.cartoon
                    val title = cartoon?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
                    val cover = cartoon?.cover?.ifBlank { fallbackCover } ?: fallbackCover

                    fun launchEpisode(ep: CartoonChapterDto) {
                        val intent = CartoonPlayerActivity.newIntent(
                            context = context,
                            cartoonPathWord = pathWord,
                            cartoonTitle = title,
                            cartoonCover = cover,
                            chapterUuid = ep.uuid,
                            chapterName = ep.name,
                            linePathWords = ArrayList(ep.lines.map { it.pathWord }),
                            lineNames = ArrayList(ep.lines.map { it.name }),
                            allChapterUuids = ArrayList(state.chapters.map { it.uuid }),
                            allChapterNames = ArrayList(state.chapters.map { it.name }),
                        )
                        context.startActivity(intent)
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .hazeSource(state = detailHazeState),
                    ) {
                        item(key = "header") {
                            CmDetailHero(
                                title = title,
                                coverUrl = cover,
                                metaContent = {
                                    val meta = listOfNotNull(
                                        cartoon?.category?.display,
                                        cartoon?.cartoonType?.display,
                                        cartoon?.grade?.display,
                                        cartoon?.years?.takeIf(String::isNotBlank),
                                        state.popular.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (!cartoon?.theme.isNullOrEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            cartoon!!.theme.take(5).forEach { tag ->
                                                CmChip(label = tag.name, selected = false, onClick = {})
                                            }
                                        }
                                    }
                                },
                                footerContent = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        val resumeEp = state.lastProgress?.let { p ->
                                            state.chapters.firstOrNull { it.uuid == p.itemId }
                                        } ?: state.chapters.firstOrNull()
                                        Button(
                                            onClick = { resumeEp?.let(::launchEpisode) },
                                            enabled = resumeEp != null,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (state.lastProgress != null) "续播 ${state.lastProgress!!.itemName}" else "立即播放",
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { screenModel.toggleCollect { msg -> context.toast(msg) } },
                                            shape = CircleShape,
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (state.isCollected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(19.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (state.isCollected) "已追番" else "追番")
                                        }
                                    }
                                },
                            )
                        }

                        if (!cartoon?.brief.isNullOrBlank()) {
                            item(key = "brief") {
                                val cardShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = cardShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CmSpace.md)
                                        .border(0.5.dp, cm.cardBorder, cardShape),
                                ) {
                                    Text(
                                        text = cartoon!!.brief,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        }

                        item(key = "episodes") {
                            Column(
                                modifier = Modifier.padding(horizontal = CmSpace.md),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "选集 (${state.chapters.size})",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    state.chapters.forEach { ep ->
                                        val isWatched = state.lastProgress?.itemId == ep.uuid
                                        val epShape = RoundedCornerShape(CmRadius.sm)
                                        Surface(
                                            shape = epShape,
                                            color = if (isWatched) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            modifier = Modifier
                                                .clip(epShape)
                                                .border(0.5.dp, cm.cardBorder, epShape)
                                                .cmPressable(pressedScale = 0.94f) { launchEpisode(ep) },
                                        ) {
                                            Text(
                                                text = ep.name,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (isWatched) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (isWatched) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Glass Back Button
            CmGlassIconButton(
                onClick = { navigator.pop() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(horizontal = CmSpace.md, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

class CartoonDetailScreenModel(
    private val pathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val progressStore: CopyMangaProgressStore = koinGet(),
) : StateScreenModel<CartoonDetailScreenModel.State>(State()) {

    init {
        load()
    }

    fun load() {
        screenModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            val (detailRes, chaptersRes, progress) = coroutineScope {
                val detailDeferred = async { runCatching { apiService.getCartoonDetail(pathWord) } }
                val chaptersDeferred = async { runCatching { apiService.getCartoonChapters(pathWord) } }
                val progressDeferred = async {
                    runCatching { progressStore.get(CopyMangaProgressStore.TYPE_CARTOON, pathWord) }.getOrNull()
                }
                Triple(detailDeferred.await(), chaptersDeferred.await(), progressDeferred.await())
            }

            mutableState.update { prev ->
                prev.copy(
                    isLoading = false,
                    cartoon = detailRes.getOrNull()?.cartoon ?: prev.cartoon,
                    popular = detailRes.getOrNull()?.popular ?: prev.popular,
                    isCollected = (detailRes.getOrNull()?.collect ?: 0) > 0,
                    chapters = chaptersRes.getOrNull()?.list.orEmpty(),
                    lastProgress = progress,
                    error = if (detailRes.isFailure && prev.cartoon == null) detailRes.exceptionOrNull()?.message else null,
                )
            }
        }
    }

    fun refreshProgress() {
        screenModelScope.launch {
            val progress = runCatching {
                progressStore.get(CopyMangaProgressStore.TYPE_CARTOON, pathWord)
            }.getOrNull()
            mutableState.update { it.copy(lastProgress = progress) }
        }
    }

    fun toggleCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        val uuid = state.value.cartoon?.uuid ?: return
        val target = !state.value.isCollected
        screenModelScope.launch {
            runCatching { apiService.collectCartoon(uuid, target) }
                .onSuccess {
                    mutableState.update { it.copy(isCollected = target) }
                    onToast(if (target) "已加入追番云书架" else "已取消追番")
                }
                .onFailure { onToast(it.message ?: "操作失败") }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val cartoon: CartoonSummaryDto? = null,
        val popular: Long = 0,
        val isCollected: Boolean = false,
        val chapters: List<CartoonChapterDto> = emptyList(),
        val lastProgress: CopyMangaMediaProgress? = null,
        val error: String? = null,
    )
}

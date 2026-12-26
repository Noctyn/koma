package app.copymanga.client.ui.cartoon

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.copymanga.client.ui.components.CmCoverLightboxDialog
import app.copymanga.client.ui.components.CmDetailGlassTopBar
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmDetailLoadingSkeleton
import app.copymanga.client.ui.components.CmDetailSynopsisCard
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.ui.design.LocalCmWindowLayout
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.isExpandedUi
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.repository.CopyMangaMediaProgress
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.CartoonChapterDto
import app.copymanga.core.network.dto.CartoonSummaryDto
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
        val listState = rememberLazyListState()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()
        val isTablet = windowLayout.isTablet
        val isExpanded = isExpandedUi()

        var reverseOrder by remember { mutableStateOf(false) }
        var showCoverLightbox by remember { mutableStateOf(false) }

        val scrolledPastHero by remember(isTablet) {
            derivedStateOf {
                if (isTablet) {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
                } else {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 280
                }
            }
        }

        DisposableEffect(lifecycleOwner, screenModel) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    screenModel.refreshProgress()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val cartoon = state.cartoon
        val title = cartoon?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
        val cover = cartoon?.cover?.ifBlank { fallbackCover } ?: fallbackCover

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                state.isLoading && cartoon == null -> {
                    CmDetailLoadingSkeleton()
                }
                state.error != null && cartoon == null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val orderedEpisodes = remember(state.chapters, reverseOrder) {
                        if (reverseOrder) state.chapters.reversed() else state.chapters
                    }
                    val episodeCols = if (isExpanded) 4 else 3
                    val episodeRows = remember(orderedEpisodes, episodeCols) { orderedEpisodes.chunked(episodeCols) }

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

                    val heroContent: @Composable () -> Unit = {
                        CmDetailHero(
                            title = title,
                            coverUrl = cover,
                            onCoverClick = if (cover.isNotBlank()) ({ showCoverLightbox = true }) else null,
                            metaContent = {
                                val meta = listOfNotNull(
                                    cartoon?.category?.display?.takeIf(String::isNotBlank),
                                    cartoon?.cartoonType?.display?.takeIf(String::isNotBlank),
                                    cartoon?.grade?.display?.takeIf(String::isNotBlank),
                                    cartoon?.years?.takeIf(String::isNotBlank),
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (state.popular > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = cm.flame,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "人气 ${formatPopularCount(state.popular)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = cm.flame,
                                        )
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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

                    val synopsisAndTags: @Composable () -> Unit = {
                        if (!cartoon?.brief.isNullOrBlank()) {
                            CmDetailSynopsisCard(
                                text = cartoon!!.brief,
                                modifier = Modifier.padding(horizontal = CmSpace.md),
                            )
                        }
                        if (!cartoon?.theme.isNullOrEmpty()) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CmSpace.md),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                cartoon!!.theme.forEach { tag ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.border(0.5.dp, cm.cardBorder, CircleShape),
                                    ) {
                                        Text(
                                            text = tag.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val episodeItems: LazyListScope.() -> Unit = {
                        item(key = "ep_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CmSpace.md, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "选集列表",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    ) {
                                        Text(
                                            text = "${state.chapters.size} 集",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                if (state.chapters.size > 1) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(0.5.dp, cm.cardBorder, CircleShape)
                                            .clickable { reverseOrder = !reverseOrder },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapVert,
                                                contentDescription = "切换正倒序",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = if (reverseOrder) "倒序" else "正序",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (episodeRows.isEmpty()) {
                            item(key = "empty_eps") {
                                CopyMangaEmptyView("暂无可播放剧集")
                            }
                        } else {
                            itemsIndexed(episodeRows, key = { rowIdx, row -> "ep_row_${rowIdx}_${row.first().uuid}" }) { _, row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CmSpace.md),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    row.forEach { ep ->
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
                                                .weight(1f)
                                                .clip(epShape)
                                                .border(
                                                    width = if (isWatched) 1.dp else 0.5.dp,
                                                    color = if (isWatched) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else cm.cardBorder,
                                                    shape = epShape,
                                                )
                                                .cmPressable(pressedScale = 0.95f) { launchEpisode(ep) },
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
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                            )
                                        }
                                    }
                                    repeat((episodeCols - row.size).coerceAtLeast(0)) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (useTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .hazeSource(state = detailHazeState),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .width(detailSidePaneWidth())
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 32.dp),
                            ) {
                                heroContent()
                                synopsisAndTags()
                            }
                            if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                                Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                            } else {
                                VerticalDivider(
                                    thickness = 0.5.dp,
                                    color = cm.cardBorder,
                                )
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(top = 68.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .statusBarsPadding(),
                            ) {
                                episodeItems()
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding()
                                .hazeSource(state = detailHazeState),
                        ) {
                            item(key = "header") { heroContent() }
                            if (!cartoon?.brief.isNullOrBlank()) {
                                item(key = "brief") {
                                    CmDetailSynopsisCard(
                                        text = cartoon!!.brief,
                                        modifier = Modifier.padding(horizontal = CmSpace.md),
                                    )
                                }
                            }
                            if (!cartoon?.theme.isNullOrEmpty()) {
                                item(key = "tags") {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CmSpace.md),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        cartoon!!.theme.forEach { tag ->
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.border(0.5.dp, cm.cardBorder, CircleShape),
                                            ) {
                                                Text(
                                                    text = tag.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            episodeItems()
                        }
                    }
                }
            }

            // Scroll-aware Haze Glass Top Bar
            CmDetailGlassTopBar(
                title = title,
                scrolledPastHero = scrolledPastHero,
                hazeState = detailHazeState,
                onBack = { navigator.pop() },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                CmGlassIconButton(
                    onClick = { screenModel.load() },
                    hazeState = detailHazeState,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "刷新",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        if (showCoverLightbox && cover.isNotBlank()) {
            CmCoverLightboxDialog(
                coverUrl = cover,
                title = title,
                onDismiss = { showCoverLightbox = false },
            )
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

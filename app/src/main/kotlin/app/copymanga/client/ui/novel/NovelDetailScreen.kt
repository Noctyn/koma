package app.copymanga.client.ui.novel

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
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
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
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.repository.CopyMangaMediaProgress
import app.copymanga.core.data.repository.CopyMangaProgressStore
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.BookDetailDto
import app.copymanga.core.network.dto.BookVolumeDto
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

class NovelDetailScreen(
    private val pathWord: String,
    private val fallbackTitle: String = "",
    private val fallbackCover: String = "",
) : Screen() {

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val screenModel = rememberScreenModel(tag = pathWord) { NovelDetailScreenModel(pathWord) }
        val state by screenModel.state.collectAsState()
        val lifecycleOwner = LocalLifecycleOwner.current
        val detailHazeState = remember { HazeState() }
        val listState = rememberLazyListState()
        val cm = MaterialTheme.cm
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = useTwoPaneDetailUi()

        var reverseOrder by remember { mutableStateOf(false) }
        var showCoverLightbox by remember { mutableStateOf(false) }

        val scrolledPastHero by remember(useTwoPane) {
            derivedStateOf {
                if (useTwoPane) {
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

        val book = state.book
        val coverUrl = book?.cover?.ifBlank { fallbackCover } ?: fallbackCover
        val title = book?.name?.ifBlank { fallbackTitle } ?: fallbackTitle

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                state.isLoading && book == null -> {
                    CmDetailLoadingSkeleton()
                }
                state.error != null && book == null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val orderedVolumes = remember(state.volumes, reverseOrder) {
                        if (reverseOrder) state.volumes.reversed() else state.volumes
                    }

                    fun openVolume(vol: BookVolumeDto) {
                        navigator.push(
                            NovelReaderScreen(
                                bookPathWord = pathWord,
                                bookTitle = title,
                                bookCover = coverUrl,
                                volumeId = vol.id,
                                volumeName = vol.name,
                                allVolumeIds = state.volumes.map { it.id },
                                allVolumeNames = state.volumes.map { it.name },
                            ),
                        )
                    }

                    val heroContent: @Composable () -> Unit = {
                        CmDetailHero(
                            title = title,
                            coverUrl = coverUrl,
                            onCoverClick = if (coverUrl.isNotBlank()) ({ showCoverLightbox = true }) else null,
                            metaContent = {
                                val authors = book?.author?.joinToString(" / ") { it.name }.orEmpty()
                                if (authors.isNotBlank()) {
                                    Text(
                                        text = authors,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val statusText = listOfNotNull(
                                        book?.status?.display?.takeIf(String::isNotBlank),
                                        book?.region?.display?.takeIf(String::isNotBlank),
                                    ).joinToString(" · ")
                                    if (statusText.isNotBlank()) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    val pop = book?.popular ?: 0
                                    if (pop > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = cm.flame,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = formatPopularCount(pop),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = cm.flame,
                                            )
                                        }
                                    }
                                }
                            },
                            footerContent = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val resumeVol = state.lastProgress?.let { p ->
                                        state.volumes.firstOrNull { it.id == p.itemId }
                                    } ?: state.volumes.firstOrNull()
                                    Button(
                                        onClick = { resumeVol?.let(::openVolume) },
                                        enabled = resumeVol != null,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (state.lastProgress != null) "继续阅读" else "开始阅读",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            screenModel.toggleCollect { msg -> context.toast(msg) }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (state.isCollected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (state.isCollected) "已收藏" else "收藏")
                                    }
                                }
                            },
                        )
                    }

                    val volumeItems: LazyListScope.() -> Unit = {
                        item(key = "vol_header") {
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
                                        text = "分卷目录",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    ) {
                                        Text(
                                            text = "${state.volumes.size} 卷",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                if (state.volumes.size > 1) {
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

                        if (orderedVolumes.isEmpty()) {
                            item(key = "empty_vols") {
                                CopyMangaEmptyView("暂无可阅读分卷")
                            }
                        } else {
                            itemsIndexed(orderedVolumes, key = { _, v -> v.id }) { idx, volume ->
                                val displayNum = if (reverseOrder) state.volumes.size - idx else idx + 1
                                val isLastRead = state.lastProgress?.itemId == volume.id
                                val volShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = volShape,
                                    color = if (isLastRead) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = CmSpace.md)
                                        .clip(volShape)
                                        .border(
                                            width = if (isLastRead) 1.dp else 0.5.dp,
                                            color = if (isLastRead) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else cm.cardBorder,
                                            shape = volShape,
                                        )
                                        .cmPressable(pressedScale = 0.985f) { openVolume(volume) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "$displayNum. ${volume.name}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (isLastRead) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isLastRead) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                            ) {
                                                Text(
                                                    text = "续读",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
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
                                if (!book?.brief.isNullOrBlank()) {
                                    CmDetailSynopsisCard(
                                        text = book!!.brief,
                                        modifier = Modifier.padding(horizontal = CmSpace.md),
                                    )
                                }
                                if (!book?.theme.isNullOrEmpty()) {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CmSpace.md),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        book!!.theme.forEach { tag ->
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
                                volumeItems()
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
                            if (!book?.brief.isNullOrBlank()) {
                                item(key = "brief") {
                                    CmDetailSynopsisCard(
                                        text = book!!.brief,
                                        modifier = Modifier.padding(horizontal = CmSpace.md),
                                    )
                                }
                            }
                            if (!book?.theme.isNullOrEmpty()) {
                                item(key = "tags") {
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CmSpace.md),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        book!!.theme.forEach { tag ->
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
                            volumeItems()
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
                if (book != null) {
                    CmGlassIconButton(
                        onClick = {
                            navigator.push(
                                CopyMangaCommentsScreen(
                                    targetType = CommentTargetType.BOOK,
                                    targetId = book.uuid,
                                    title = "${book.name} · 书评",
                                    pathWordForLookup = pathWord,
                                ),
                            )
                        },
                        hazeState = detailHazeState,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Comment,
                            contentDescription = "书评",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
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

        if (showCoverLightbox && coverUrl.isNotBlank()) {
            CmCoverLightboxDialog(
                coverUrl = coverUrl,
                title = title,
                onDismiss = { showCoverLightbox = false },
            )
        }
    }
}

class NovelDetailScreenModel(
    private val pathWord: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val progressStore: CopyMangaProgressStore = koinGet(),
) : StateScreenModel<NovelDetailScreenModel.State>(State()) {

    init {
        load()
    }

    fun load() {
        screenModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            val (detailRes, volumesRes, progress) = coroutineScope {
                val detailDeferred = async { runCatching { apiService.getBookDetail(pathWord) } }
                val volumesDeferred = async { runCatching { apiService.getBookVolumes(pathWord) } }
                val progressDeferred = async {
                    runCatching { progressStore.get(CopyMangaProgressStore.TYPE_NOVEL, pathWord) }.getOrNull()
                }
                Triple(detailDeferred.await(), volumesDeferred.await(), progressDeferred.await())
            }

            mutableState.update { prev ->
                prev.copy(
                    isLoading = false,
                    book = detailRes.getOrNull()?.book ?: prev.book,
                    isCollected = (detailRes.getOrNull()?.collect ?: 0) > 0,
                    volumes = volumesRes.getOrNull()?.list.orEmpty(),
                    lastProgress = progress,
                    error = if (detailRes.isFailure && prev.book == null) detailRes.exceptionOrNull()?.message else null,
                )
            }
        }
    }

    fun refreshProgress() {
        screenModelScope.launch {
            val progress = runCatching {
                progressStore.get(CopyMangaProgressStore.TYPE_NOVEL, pathWord)
            }.getOrNull()
            mutableState.update { it.copy(lastProgress = progress) }
        }
    }

    fun toggleCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        val bookUuid = state.value.book?.uuid ?: return
        val target = !state.value.isCollected
        screenModelScope.launch {
            runCatching { apiService.collectBook(bookUuid, target) }
                .onSuccess {
                    mutableState.update { it.copy(isCollected = target) }
                    onToast(if (target) "已加入轻小说云书架" else "已取消收藏")
                }
                .onFailure { onToast(it.message ?: "操作失败") }
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val book: BookDetailDto? = null,
        val volumes: List<BookVolumeDto> = emptyList(),
        val isCollected: Boolean = false,
        val lastProgress: CopyMangaMediaProgress? = null,
        val error: String? = null,
    )
}

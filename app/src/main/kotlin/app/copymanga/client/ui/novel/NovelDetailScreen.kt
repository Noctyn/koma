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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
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
import androidx.compose.ui.text.style.TextOverflow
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
import app.copymanga.core.network.dto.BookDetailDto
import app.copymanga.core.network.dto.BookVolumeDto
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmDetailHero
import app.copymanga.client.ui.components.CmGlassIconButton
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.components.formatPopularCount
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.util.toast
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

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
                state.isLoading && state.book == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CmLoading()
                    }
                }
                state.error != null && state.book == null -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> {
                    val book = state.book
                    val coverUrl = book?.cover?.ifBlank { fallbackCover } ?: fallbackCover
                    val title = book?.name?.ifBlank { fallbackTitle } ?: fallbackTitle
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
                                coverUrl = coverUrl,
                                metaContent = {
                                    val authors = book?.author?.joinToString(" / ") { it.name }.orEmpty()
                                    if (authors.isNotBlank()) {
                                        Text(
                                            text = authors,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    val meta = listOfNotNull(
                                        book?.status?.display,
                                        book?.region?.display,
                                        book?.popular?.takeIf { it > 0 }?.let { "人气 ${formatPopularCount(it)}" },
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (!book?.theme.isNullOrEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            book!!.theme.take(5).forEach { tag ->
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
                                        val resumeVol = state.lastProgress?.let { p ->
                                            state.volumes.firstOrNull { it.id == p.itemId }
                                        } ?: state.volumes.firstOrNull()
                                        Button(
                                            onClick = {
                                                if (resumeVol != null) {
                                                    navigator.push(
                                                        NovelReaderScreen(
                                                            bookPathWord = pathWord,
                                                            bookTitle = title,
                                                            bookCover = coverUrl,
                                                            volumeId = resumeVol.id,
                                                            volumeName = resumeVol.name,
                                                            allVolumeIds = state.volumes.map { it.id },
                                                            allVolumeNames = state.volumes.map { it.name },
                                                        ),
                                                    )
                                                }
                                            },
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

                        if (!book?.brief.isNullOrBlank()) {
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
                                        text = book!!.brief,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        }

                        item(key = "vol_header") {
                            Text(
                                text = "分卷目录 (${state.volumes.size})",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = CmSpace.md),
                            )
                        }

                        itemsIndexed(state.volumes, key = { _, v -> v.id }) { idx, volume ->
                            val isLastRead = state.lastProgress?.itemId == volume.id
                            val volShape = RoundedCornerShape(CmRadius.sm)
                            Surface(
                                shape = volShape,
                                color = if (isLastRead) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CmSpace.md)
                                    .clip(volShape)
                                    .border(0.5.dp, cm.cardBorder, volShape)
                                    .clickable {
                                        navigator.push(
                                            NovelReaderScreen(
                                                bookPathWord = pathWord,
                                                bookTitle = title,
                                                bookCover = coverUrl,
                                                volumeId = volume.id,
                                                volumeName = volume.name,
                                                allVolumeIds = state.volumes.map { it.id },
                                                allVolumeNames = state.volumes.map { it.name },
                                            ),
                                        )
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${volume.name}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isLastRead) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isLastRead) {
                                        Text(
                                            text = "上次读到",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Glass Top Bar Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = CmSpace.md, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmGlassIconButton(onClick = { navigator.pop() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                val book = state.book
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
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Comment,
                            contentDescription = "书评",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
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

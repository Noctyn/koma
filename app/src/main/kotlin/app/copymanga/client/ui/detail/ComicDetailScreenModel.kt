package app.copymanga.client.ui.detail

import androidx.compose.material.icons.rounded.SwapVert
import app.copymanga.core.design.CmSize

import androidx.compose.ui.unit.Dp
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.comment.CommentTargetType
import app.copymanga.client.ui.comment.CopyMangaCommentsScreen
import app.copymanga.client.ui.components.ReaderQualityQuickDialog
import app.copymanga.client.ui.discover.CopyMangaAuthorScreen
import app.copymanga.client.ui.discover.CopyMangaFilterScreen
import app.copymanga.client.ui.download.DownloadQueueScreen
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.copyToClipboard
import app.copymanga.client.util.detailSidePaneWidth
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.client.util.useTwoPaneDetailUi
import app.copymanga.core.data.db.Comic_chapter
import app.copymanga.core.data.download.DownloadManager
import app.copymanga.core.data.prefs.ComicReadingModeDetector
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.BookshelfTagStore
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.DownloadStatus
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmConfirmDialog
import app.copymanga.core.design.CmDetailGlassTopBar
import app.copymanga.core.design.CmDetailHero
import app.copymanga.core.design.CmDetailSynopsisCard
import app.copymanga.core.design.CmCoverLightboxDialog
import app.copymanga.core.design.CmGlassIconButton
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmWidthTier
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.design.formatPopularCount
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.ChapterSummaryDto
import app.copymanga.core.network.dto.ComicDetailDto
import app.copymanga.core.network.dto.GroupMetaDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.feature.reader.ReaderEntry
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.core.design.CmComicDetailSkeleton
import app.copymanga.core.design.cmChapterSkeletonItems

class ComicDetailScreenModel(
    private val pathWord: String,
    private val initialTitle: String,
    private val initialCover: String,
    private val initialAuthor: String,
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
    private val bookshelfRepository: BookshelfRepository = koinGet(),
    private val bookshelfTagStore: BookshelfTagStore = koinGet(),
    private val historyRepository: HistoryRepository = koinGet(),
    private val downloadRepository: DownloadRepository = koinGet(),
    private val downloadManager: DownloadManager = koinGet(),
    private val readerPreferences: ReaderPreferences = koinGet(),
) : StateScreenModel<ComicDetailScreenModel.State>(State()) {

    init {
        screenModelScope.launch {
            bookshelfRepository.observeItem(MediaType.COMIC, pathWord).collect { item ->
                mutableState.update { it.copy(isLocalFavorite = item?.favorite == 1L) }
            }
        }
        screenModelScope.launch {
            bookshelfRepository.observeChapters(pathWord).collect { rows ->
                val readSet = rows.filter { it.read == 1L }.mapTo(HashSet()) { it.chapter_uuid }
                val bookmarkSet = rows.filter { it.bookmark == 1L }.mapTo(HashSet()) { it.chapter_uuid }
                val pageMap = rows.associate { it.chapter_uuid to it.last_page_read.toInt() }
                mutableState.update {
                    it.copy(
                        readChapterUuids = readSet,
                        bookmarkedChapterUuids = bookmarkSet,
                        chapterLastPageByUuid = pageMap,
                    )
                }
            }
        }
        screenModelScope.launch {
            downloadRepository.observeForMedia(MediaType.COMIC, pathWord).collect { tasks ->
                val map = tasks.associate { it.item_id to DownloadStatus.fromValue(it.status.toInt()) }
                mutableState.update { it.copy(downloadStatusByUuid = map) }
            }
        }
        screenModelScope.launch {
            historyRepository.observeItem(MediaType.COMIC, pathWord).collect { row ->
                if (row != null) {
                    mutableState.update {
                        it.copy(
                            lastReadChapterUuid = row.item_id,
                            lastReadChapterName = row.item_name,
                            lastReadPositionValue = row.position_value,
                            lastReadTotalValue = row.total_value,
                        )
                    }
                }
            }
        }
        load(refresh = false)
    }

    private var loadJob: kotlinx.coroutines.Job? = null

    fun load(refresh: Boolean) {
        loadJob?.cancel()
        loadJob = screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refresh && it.comic == null,
                    isRefreshing = refresh,
                    isChaptersLoading = true,
                    error = null,
                )
            }
            val detailResult = runCatching { apiService.getComicDetail(pathWord) }
            val detail = detailResult.getOrNull()
            if (detail == null) {
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isChaptersLoading = false,
                        error = detailResult.exceptionOrNull()?.message ?: "加载漫画详情失败",
                    )
                }
                return@launch
            }

            val themeNames = detail.comic.theme.mapNotNull { it.name.trim().takeIf(String::isNotBlank) }
            if (themeNames.isNotEmpty()) {
                runCatching { bookshelfTagStore.setTags(MediaType.COMIC, pathWord, themeNames) }
            }
            if (readerPreferences.autoDetectReadingMode().get()) {
                val detected = ComicReadingModeDetector.detect(
                    regionValue = detail.comic.region?.value,
                    regionDisplay = detail.comic.region?.display,
                    themes = themeNames,
                )
                readerPreferences.recordDetectedReadingModeIfNeeded(pathWord, detected)
            }
            val groupEntries = detail.groups.ifEmpty {
                mapOf("default" to GroupMetaDto(pathWord = "default", name = "默认"))
            }
            mutableState.update {
                it.copy(
                    isLoading = false,
                    comic = detail.comic,
                    groups = groupEntries,
                    popular = detail.popular,
                    isCloudCollected = (detail.collect ?: 0) > 0,
                )
            }

            coroutineScope {
                val cloudDeferred = if (preferences.isLoggedIn()) {
                    async { runCatching { apiService.getComicCloudQuery(pathWord) }.getOrNull() }
                } else {
                    null
                }
                val groupDeferreds = groupEntries.entries.map { (groupKey, meta) ->
                    async {
                        val key = meta.pathWord.ifBlank { groupKey }
                        key to fetchAllGroupChapters(key)
                    }
                }

                val cloud = cloudDeferred?.await()
                val chaptersMap = groupDeferreds.awaitAll().toMap()

                val rowsToCache = chaptersMap.flatMap { (groupKey, list) ->
                    val groupName = groupEntries[groupKey]?.name?.ifBlank { groupKey } ?: "默认"
                    list.map { ch -> buildChapterCacheRow(groupKey, groupName, ch) }
                }
                if (rowsToCache.isNotEmpty()) {
                    runCatching { bookshelfRepository.upsertChapters(rowsToCache) }
                }

                mutableState.update { prev ->
                    prev.copy(
                        isRefreshing = false,
                        isChaptersLoading = false,
                        chaptersByGroup = chaptersMap,
                        isCloudCollected = cloud?.collect?.let { it > 0 } ?: prev.isCloudCollected,
                        lastReadChapterUuid = prev.lastReadChapterUuid.ifBlank {
                            cloud?.browse?.chapterUuid.orEmpty()
                        },
                        lastReadChapterName = prev.lastReadChapterName.ifBlank {
                            cloud?.browse?.chapterName.orEmpty()
                        },
                    )
                }
            }
        }
    }

    private suspend fun fetchAllGroupChapters(groupPathWord: String): List<ChapterSummaryDto> {
        return apiService.getAllComicChapters(pathWord = pathWord, groupPathWord = groupPathWord)
    }

    private fun buildChapterCacheRow(groupKey: String, groupName: String, ch: ChapterSummaryDto): Comic_chapter {
        return Comic_chapter(
            comic_path_word = pathWord,
            chapter_uuid = ch.uuid,
            group_path_word = ch.groupPathWord.ifBlank { groupKey },
            group_name = groupName,
            chapter_type = ch.type.toLong(),
            name = ch.name,
            ordered = ch.ordered,
            chapter_index = ch.index.toLong(),
            upload_date = 0L,
            read = 0L,
            bookmark = 0L,
            last_page_read = 0L,
            total_pages = ch.size.toLong(),
        )
    }

    /** Ensures chapter rows exist locally before bookmark / batch-read updates without touching read flags. */
    private suspend fun ensureChaptersCached(chapters: List<ChapterSummaryDto>) {
        if (chapters.isEmpty()) return
        val existing = runCatching { bookshelfRepository.getChapters(pathWord).map { it.chapter_uuid }.toSet() }
            .getOrDefault(emptySet())
        val missing = chapters.filter { it.uuid !in existing }
        if (missing.isEmpty()) return
        val groupMap = state.value.groups
        val rows = missing.map { ch ->
            val gk = ch.groupPathWord.ifBlank { "default" }
            val gname = groupMap[gk]?.name?.ifBlank { gk } ?: "默认"
            buildChapterCacheRow(gk, gname, ch)
        }
        runCatching { bookshelfRepository.upsertChapters(rows) }
    }

    fun toggleLocalFavorite(onToast: (String) -> Unit) {
        screenModelScope.launch {
            val comic = state.value.comic
            val nextFav = !state.value.isLocalFavorite
            bookshelfRepository.upsertItem(
                type = MediaType.COMIC,
                pathWord = pathWord,
                uuid = comic?.uuid.orEmpty(),
                title = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord },
                cover = comic?.cover?.ifBlank { initialCover } ?: initialCover,
                author = comic?.author?.joinToString(" / ") { it.name }?.ifBlank { initialAuthor } ?: initialAuthor,
                status = comic?.status?.value?.toLong() ?: 0L,
                favorite = nextFav,
                lastChapterName = comic?.lastChapter?.name.orEmpty(),
            )
            if (nextFav && comic != null) {
                val themeNames = comic.theme.mapNotNull { it.name.trim().takeIf(String::isNotBlank) }
                if (themeNames.isNotEmpty()) {
                    runCatching { bookshelfTagStore.setTags(MediaType.COMIC, pathWord, themeNames) }
                }
            }
            val shouldAutoSyncCloud = preferences.isLoggedIn() &&
                preferences.autoSyncCloudBookshelf().get() &&
                !comic?.uuid.isNullOrBlank()
            if (shouldAutoSyncCloud) {
                val synced = runCatching {
                    apiService.collectComic(comicId = comic.uuid, isCollect = nextFav)
                }.isSuccess
                if (synced) {
                    mutableState.update { it.copy(isCloudCollected = nextFav) }
                }
                onToast(
                    when {
                        nextFav && synced -> "已加入书架并同步云端"
                        !nextFav && synced -> "已移出书架并同步云端"
                        nextFav -> "已加入本地书架（云端同步稍后重试）"
                        else -> "已移出本地书架（云端同步稍后重试）"
                    },
                )
            } else {
                onToast(if (nextFav) "已加入本地书架" else "已移出本地书架")
            }
        }
    }

    fun toggleCloudCollect(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝账号")
            return
        }
        if (state.value.isCloudSyncing) return
        val comicUuid = state.value.comic?.uuid.orEmpty()
        if (comicUuid.isBlank()) {
            onToast("漫画信息尚未加载完成")
            return
        }
        val target = !state.value.isCloudCollected
        screenModelScope.launch {
            mutableState.update { it.copy(isCloudSyncing = true) }
            runCatching { apiService.collectComic(comicId = comicUuid, isCollect = target) }
                .onSuccess {
                    mutableState.update { it.copy(isCloudCollected = target, isCloudSyncing = false) }
                    onToast(if (target) "已加入云端书架" else "已取消云端收藏")
                }
                .onFailure { err ->
                    mutableState.update { it.copy(isCloudSyncing = false) }
                    onToast(err.message ?: "云收藏操作失败")
                }
        }
    }

    fun toggleChapterBookmark(chapter: ChapterSummaryDto, bookmark: Boolean, onMessage: (String) -> Unit) {
        screenModelScope.launch {
            runCatching {
                ensureChaptersCached(listOf(chapter))
                bookshelfRepository.setChapterBookmark(pathWord, chapter.uuid, bookmark)
            }.onSuccess {
                onMessage(if (bookmark) "已添加书签" else "已移除书签")
            }.onFailure { err ->
                onMessage(err.message ?: "书签操作失败")
            }
        }
    }

    suspend fun applyBatchRead(toMarkRead: List<String>, toMarkUnread: List<String>) {
        val allAffectedIds = (toMarkRead + toMarkUnread).toSet()
        val allChapters = state.value.chaptersByGroup.values.flatten().filter { it.uuid in allAffectedIds }
        ensureChaptersCached(allChapters)
        if (toMarkRead.isNotEmpty()) {
            bookshelfRepository.markChaptersRead(pathWord, toMarkRead, true)
        }
        if (toMarkUnread.isNotEmpty()) {
            bookshelfRepository.markChaptersRead(pathWord, toMarkUnread, false)
        }
    }

    fun enqueueChapterDownload(chapter: ChapterSummaryDto) {
        downloadManager.enqueueComicChapter(
            comicPathWord = pathWord,
            chapterUuid = chapter.uuid,
            chapterName = chapter.name.ifBlank { "第 ${chapter.index + 1} 话" },
        )
        // Cache work metadata into bookshelf_item with favorite=false ONLY when no row exists yet,
        // never overwriting an existing favorite flag or custom category_id.
        screenModelScope.launch {
            runCatching {
                val existing = bookshelfRepository.getItem(MediaType.COMIC, pathWord)
                if (existing == null) {
                    val comic = state.value.comic
                    bookshelfRepository.upsertItem(
                        type = MediaType.COMIC,
                        pathWord = pathWord,
                        uuid = comic?.uuid.orEmpty(),
                        title = comic?.name?.ifBlank { initialTitle } ?: initialTitle.ifBlank { pathWord },
                        cover = comic?.cover?.ifBlank { initialCover } ?: initialCover,
                        author = comic?.author?.joinToString(" / ") { it.name }?.ifBlank { initialAuthor } ?: initialAuthor,
                        status = comic?.status?.value?.toLong() ?: 0L,
                        favorite = false,
                        categoryId = 0L,
                        lastChapterName = chapter.name.ifBlank { initialTitle },
                    )
                }
            }
        }
    }

    fun deleteChapterDownload(chapterUuid: String) {
        downloadManager.deleteDownload(pathWord, chapterUuid)
    }

    data class State(
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val isChaptersLoading: Boolean = true,
        val comic: ComicDetailDto? = null,
        val popular: Long = 0L,
        val groups: Map<String, GroupMetaDto> = emptyMap(),
        val chaptersByGroup: Map<String, List<ChapterSummaryDto>> = emptyMap(),
        val isLocalFavorite: Boolean = false,
        val isCloudCollected: Boolean = false,
        val isCloudSyncing: Boolean = false,
        val lastReadChapterUuid: String = "",
        val lastReadChapterName: String = "",
        val lastReadPositionValue: Long = 0L,
        val lastReadTotalValue: Long = 0L,
        val readChapterUuids: Set<String> = emptySet(),
        val bookmarkedChapterUuids: Set<String> = emptySet(),
        val chapterLastPageByUuid: Map<String, Int> = emptyMap(),
        val downloadStatusByUuid: Map<String, DownloadStatus> = emptyMap(),
        val error: String? = null,
    )
}

package app.copymanga.feature.reader

import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.data.repository.MediaType
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaCrypto
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.feature.reader.loader.CopyMangaPageLoader
import app.copymanga.feature.reader.model.ReaderChapterItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import timber.log.Timber

class ReaderViewModel(
    val comicPathWord: String,
    val comicTitle: String,
    val comicCover: String,
    initialChapterUuid: String,
    initialChapterName: String,
    initialStartPage: Int,
    private val apiService: CopyMangaApiService,
    private val baseClient: OkHttpClient,
    private val copyMangaPreferences: CopyMangaPreferences,
    private val readerPreferences: ReaderPreferences,
    private val storage: ChapterStorage,
    private val bookshelfRepository: BookshelfRepository,
    private val historyRepository: HistoryRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(
        State(
            comicTitle = comicTitle.ifBlank { comicPathWord },
            chapterUuid = initialChapterUuid,
            chapterName = initialChapterName,
            currentPage = initialStartPage.coerceAtLeast(0),
        ),
    )
    val state: StateFlow<State> = _state.asStateFlow()

    private var loadChapterJob: Job? = null
    private var roastJob: Job? = null
    private var lastSavedPage: Int = -1
    private var lastSavedAtMs: Long = 0L

    init {
        scope.launch {
            loadChapterList()
        }
        loadChapter(
            chapterUuid = initialChapterUuid,
            chapterNameHint = initialChapterName,
            startPage = initialStartPage,
        )
        scope.launch(Dispatchers.IO) {
            runCatching { storage.pruneCacheIfNeeded() }
        }
    }

    private suspend fun loadChapterList() {
        val cached = runCatching { bookshelfRepository.getChapters(comicPathWord) }.getOrDefault(emptyList())
        if (cached.isNotEmpty()) {
            val items = cached.map { ch ->
                ReaderChapterItem(
                    uuid = ch.chapter_uuid,
                    name = ch.name,
                    groupPathWord = ch.group_path_word,
                    groupName = ch.group_name,
                    index = ch.chapter_index.toInt(),
                    pageCount = ch.total_pages.toInt(),
                    isRead = ch.read == 1L,
                )
            }
            _state.update { it.copy(chapters = items) }
            updateAdjacentChapterLabels()
            return
        }
        // Fallback: fetch chapter list from network if not cached yet
        runCatching {
            val page = apiService.getComicChapters(comicPathWord, groupPathWord = "default", limit = 200, offset = 0)
            val items = page.list.map { ch ->
                ReaderChapterItem(
                    uuid = ch.uuid,
                    name = ch.name,
                    groupPathWord = ch.groupPathWord,
                    groupName = "默认",
                    index = ch.index,
                    pageCount = ch.size,
                )
            }
            _state.update { it.copy(chapters = items) }
            updateAdjacentChapterLabels()
        }
    }

    fun loadChapter(
        chapterUuid: String,
        chapterNameHint: String = "",
        startPage: Int = 0,
    ) {
        if (chapterUuid.isBlank()) return
        loadChapterJob?.cancel()
        loadChapterJob = scope.launch {
            val oldLoader = _state.value.pageLoader
            _state.update {
                it.copy(
                    chapterUuid = chapterUuid,
                    chapterName = chapterNameHint.ifBlank {
                        it.chapters.firstOrNull { c -> c.uuid == chapterUuid }?.name ?: it.chapterName
                    },
                    isLoading = true,
                    error = null,
                    pageLoader = null,
                    totalPages = 0,
                    currentPage = startPage.coerceAtLeast(0),
                    roasts = emptyList(),
                )
            }
            oldLoader?.recycle()
            updateAdjacentChapterLabels()

            // Try network first; if offline and downloaded, fall back cleanly to local files
            val isDownloaded = storage.isChapterDownloaded(comicPathWord, chapterUuid)
            val contentResult = runCatching {
                apiService.getChapterContent(comicPathWord, chapterUuid)
            }
            val dto = contentResult.getOrNull()

            if (dto == null && !isDownloaded) {
                val err = contentResult.exceptionOrNull()
                if (err is CancellationException) throw err
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = err?.message ?: "加载章节内容失败",
                    )
                }
                return@launch
            }

            val orderedUrls = if (dto != null) {
                val ordered = CopyMangaCrypto.reorderByWords(dto.chapter.contents, dto.chapter.words)
                ordered.map { it.url }
            } else {
                emptyList()
            }

            val resolvedName = dto?.chapter?.name?.ifBlank { chapterNameHint }
                ?: chapterNameHint.ifBlank { _state.value.chapterName }
            val resolvedPrev = dto?.chapter?.prev?.takeIf { it.isNotBlank() }
            val resolvedNext = dto?.chapter?.next?.takeIf { it.isNotBlank() }

            val newLoader = CopyMangaPageLoader(
                comicPathWord = comicPathWord,
                chapterUuid = chapterUuid,
                rawPageUrls = orderedUrls,
                storage = storage,
                preferences = copyMangaPreferences,
                baseClient = baseClient,
                preloadCount = readerPreferences.preloadPages().get().coerceIn(1, 6),
            )

            if (newLoader.pages.isEmpty()) {
                newLoader.recycle()
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "本话暂无可显示图片",
                    )
                }
                return@launch
            }

            val safeStart = startPage.coerceIn(0, newLoader.pages.lastIndex)
            _state.update { prev ->
                prev.copy(
                    isLoading = false,
                    error = null,
                    chapterUuid = chapterUuid,
                    chapterName = resolvedName,
                    pageLoader = newLoader,
                    loaderRevision = prev.loaderRevision + 1,
                    totalPages = newLoader.pages.size,
                    currentPage = safeStart,
                    apiPrevChapterUuid = resolvedPrev,
                    apiNextChapterUuid = resolvedNext,
                    isOfflineChapter = isDownloaded,
                )
            }
            updateAdjacentChapterLabels()
            persistProgress(safeStart, force = true)
        }
    }

    /**
     * Immediately clears cached images for the current chapter and reloads at the exact same page
     * so image quality / WebP / region / CDN changes take effect instantly without leaving reader.
     */
    fun hotReloadCurrentChapter() {
        val current = _state.value
        val keepPage = current.currentPage
        scope.launch(Dispatchers.IO) {
            storage.clearChapterCache(comicPathWord, current.chapterUuid)
        }
        loadChapter(
            chapterUuid = current.chapterUuid,
            chapterNameHint = current.chapterName,
            startPage = keepPage,
        )
    }

    fun onPageChanged(pageIndex: Int) {
        val total = _state.value.totalPages
        if (total <= 0) return
        val clamped = pageIndex.coerceIn(0, total - 1)
        if (_state.value.currentPage != clamped) {
            _state.update { it.copy(currentPage = clamped) }
        }
        persistProgress(clamped, force = clamped >= total - 1)
    }

    private fun persistProgress(pageIndex: Int, force: Boolean) {
        val st = _state.value
        val now = System.currentTimeMillis()
        if (!force && pageIndex == lastSavedPage && now - lastSavedAtMs < 1500L) return
        lastSavedPage = pageIndex
        lastSavedAtMs = now
        val isFinished = st.totalPages > 0 && pageIndex >= st.totalPages - 1

        scope.launch(Dispatchers.IO) {
            runCatching {
                historyRepository.recordProgress(
                    type = MediaType.COMIC,
                    pathWord = comicPathWord,
                    title = st.comicTitle,
                    cover = comicCover,
                    itemId = st.chapterUuid,
                    itemName = st.chapterName,
                    positionValue = (pageIndex + 1).toLong(),
                    totalValue = st.totalPages.toLong(),
                )
                bookshelfRepository.updateChapterProgress(
                    comicPathWord = comicPathWord,
                    chapterUuid = st.chapterUuid,
                    lastPageRead = pageIndex.toLong(),
                    totalPages = st.totalPages.toLong(),
                    read = isFinished,
                )
            }.onFailure { Timber.w(it, "Failed to persist reader progress") }
        }
    }

    fun openPrevChapter(): Boolean {
        val target = resolvePrevChapterUuid() ?: return false
        val name = _state.value.chapters.firstOrNull { it.uuid == target }?.name.orEmpty()
        loadChapter(target, name, startPage = 0)
        return true
    }

    fun openNextChapter(): Boolean {
        val target = resolveNextChapterUuid() ?: return false
        val name = _state.value.chapters.firstOrNull { it.uuid == target }?.name.orEmpty()
        loadChapter(target, name, startPage = 0)
        return true
    }

    private fun resolvePrevChapterUuid(): String? {
        val st = _state.value
        val idx = st.chapters.indexOfFirst { it.uuid == st.chapterUuid }
        if (idx > 0) return st.chapters[idx - 1].uuid
        return st.apiPrevChapterUuid
    }

    private fun resolveNextChapterUuid(): String? {
        val st = _state.value
        val idx = st.chapters.indexOfFirst { it.uuid == st.chapterUuid }
        if (idx >= 0 && idx < st.chapters.lastIndex) return st.chapters[idx + 1].uuid
        return st.apiNextChapterUuid
    }

    private fun updateAdjacentChapterLabels() {
        val st = _state.value
        val prevUuid = resolvePrevChapterUuid()
        val nextUuid = resolveNextChapterUuid()
        val nextName = nextUuid?.let { uuid ->
            st.chapters.firstOrNull { it.uuid == uuid }?.name?.ifBlank { "下一话" } ?: "下一话"
        }
        _state.update {
            it.copy(
                hasPrevChapter = prevUuid != null,
                hasNextChapter = nextUuid != null,
                nextChapterName = nextName,
            )
        }
    }

    // ---- Chapter Roasts (吐槽) ----

    fun loadRoasts() {
        val chapterUuid = _state.value.chapterUuid
        if (chapterUuid.isBlank()) return
        roastJob?.cancel()
        roastJob = scope.launch {
            _state.update { it.copy(isRoastsLoading = true, roastError = null) }
            runCatching { apiService.getChapterRoasts(chapterId = chapterUuid, limit = 50, offset = 0) }
                .onSuccess { res ->
                    _state.update {
                        it.copy(
                            isRoastsLoading = false,
                            roasts = res.list,
                            roastTotal = res.total,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isRoastsLoading = false,
                            roastError = err.message ?: "加载吐槽失败",
                        )
                    }
                }
        }
    }

    fun submitRoast(text: String, onResult: (Boolean, String) -> Unit) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (!copyMangaPreferences.isLoggedIn()) {
            onResult(false, "请先登录拷贝账号后再发表吐槽")
            return
        }
        val chapterUuid = _state.value.chapterUuid
        scope.launch {
            runCatching { apiService.postChapterRoast(chapterId = chapterUuid, roast = trimmed) }
                .onSuccess {
                    onResult(true, "吐槽发送成功")
                    loadRoasts()
                }
                .onFailure { err ->
                    onResult(false, err.message ?: "发送吐槽失败")
                }
        }
    }

    fun destroy() {
        persistProgress(_state.value.currentPage, force = true)
        _state.value.pageLoader?.recycle()
        scope.cancel()
    }

    data class State(
        val comicTitle: String = "",
        val chapterUuid: String = "",
        val chapterName: String = "",
        val isLoading: Boolean = true,
        val error: String? = null,
        val pageLoader: CopyMangaPageLoader? = null,
        val loaderRevision: Int = 0,
        val currentPage: Int = 0,
        val totalPages: Int = 0,
        val chapters: List<ReaderChapterItem> = emptyList(),
        val apiPrevChapterUuid: String? = null,
        val apiNextChapterUuid: String? = null,
        val hasPrevChapter: Boolean = false,
        val hasNextChapter: Boolean = false,
        val nextChapterName: String? = null,
        val isOfflineChapter: Boolean = false,
        val isRoastsLoading: Boolean = false,
        val roasts: List<RoastItemDto> = emptyList(),
        val roastTotal: Int = 0,
        val roastError: String? = null,
    )
}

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
import app.copymanga.feature.reader.model.ReaderChapterSession
import app.copymanga.feature.reader.model.ReaderDisplayItem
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
import kotlinx.coroutines.withContext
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
    private var preloadNextJob: Job? = null
    private var preloadPrevJob: Job? = null
    private var roastJob: Job? = null
    private var lastSavedKey: String = ""
    private var lastSavedAtMs: Long = 0L

    private var doublePagesEnabled: Boolean = false
    private var shiftDoublePageEnabled: Boolean = false
    private var pagerDualSplitEnabled: Boolean = false

    /** Page keys ("chapterUuid:pageIndex") detected as wide double-page scans. */
    private val widePageKeys = HashSet<String>()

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

    fun updateLayoutFlags(
        doublePages: Boolean,
        shiftDoublePage: Boolean,
        pagerDualSplit: Boolean,
    ) {
        if (
            doublePagesEnabled == doublePages &&
            shiftDoublePageEnabled == shiftDoublePage &&
            pagerDualSplitEnabled == pagerDualSplit
        ) {
            return
        }
        doublePagesEnabled = doublePages
        shiftDoublePageEnabled = shiftDoublePage
        pagerDualSplitEnabled = pagerDualSplit
        _state.update { it.copy(initialTargetPage = it.currentPage) }
        rebuildDisplayItems(bumpResetRevision = true)
    }

    /**
     * Called when a decoded page is detected as a wide double-page scan.
     * - In Pager + `dualPageSplit`, dynamically splits it into 2 virtual half-pages (`splitHalf = 0 / 1`).
     * - In Pager + `doublePages`, makes the wide page stand solo so it is never paired with another page.
     */
    fun onWidePageDetected(chapterUuid: String, pageIndex: Int) {
        val key = "$chapterUuid:$pageIndex"
        if (!widePageKeys.add(key)) return
        if (pagerDualSplitEnabled || doublePagesEnabled) {
            rebuildDisplayItems(bumpResetRevision = false)
        }
    }

    fun retryPage(chapterUuid: String, pageIndex: Int) {
        _state.value.loadedSessions
            .firstOrNull { it.uuid == chapterUuid }
            ?.loader
            ?.retryPage(pageIndex)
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
            rebuildDisplayItems(bumpResetRevision = false)
            return
        }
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
            rebuildDisplayItems(bumpResetRevision = false)
        }
    }

    private suspend fun fetchChapterSession(
        chapterUuid: String,
        chapterNameHint: String,
    ): Result<ReaderChapterSession> {
        val isDownloaded = withContext(Dispatchers.IO) {
            storage.isChapterDownloaded(comicPathWord, chapterUuid)
        }
        // Offline-first: if the chapter is already downloaded, open immediately without blocking on network.
        val dto = if (isDownloaded) {
            null
        } else {
            val contentResult = runCatching {
                apiService.getChapterContent(comicPathWord, chapterUuid)
            }
            val fetched = contentResult.getOrNull()
            if (fetched == null) {
                val err = contentResult.exceptionOrNull()
                if (err is CancellationException) throw err
                return Result.failure(err ?: IllegalStateException("加载章节内容失败"))
            }
            fetched
        }

        val orderedUrls = if (dto != null) {
            CopyMangaCrypto.reorderByWords(dto.chapter.contents, dto.chapter.words).map { it.url }
        } else {
            emptyList()
        }
        val resolvedName = dto?.chapter?.name?.ifBlank { chapterNameHint }
            ?: chapterNameHint.ifBlank {
                _state.value.chapters.firstOrNull { it.uuid == chapterUuid }?.name ?: chapterUuid
            }
        val loader = withContext(Dispatchers.IO) {
            CopyMangaPageLoader(
                comicPathWord = comicPathWord,
                chapterUuid = chapterUuid,
                rawPageUrls = orderedUrls,
                storage = storage,
                preferences = copyMangaPreferences,
                baseClient = baseClient,
                preloadCount = readerPreferences.preloadPages().get().coerceIn(1, 6),
            )
        }
        if (loader.pages.isEmpty()) {
            loader.recycle()
            return Result.failure(IllegalStateException("本话暂无可显示图片"))
        }
        return Result.success(
            ReaderChapterSession(
                uuid = chapterUuid,
                name = resolvedName,
                loader = loader,
                isOffline = isDownloaded,
                apiPrevUuid = dto?.chapter?.prev?.takeIf { it.isNotBlank() },
                apiNextUuid = dto?.chapter?.next?.takeIf { it.isNotBlank() },
            ),
        )
    }

    fun loadChapter(
        chapterUuid: String,
        chapterNameHint: String = "",
        startPage: Int = 0,
        clearCacheFirst: Boolean = false,
    ) {
        if (chapterUuid.isBlank()) return
        loadChapterJob?.cancel()
        preloadNextJob?.cancel()
        preloadPrevJob?.cancel()
        loadChapterJob = scope.launch {
            val oldSessions = _state.value.loadedSessions
            widePageKeys.clear()
            _state.update {
                it.copy(
                    chapterUuid = chapterUuid,
                    chapterName = chapterNameHint.ifBlank {
                        it.chapters.firstOrNull { c -> c.uuid == chapterUuid }?.name ?: it.chapterName
                    },
                    isLoading = true,
                    isPreloadingNext = false,
                    isPreloadingPrev = false,
                    error = null,
                    loadedSessions = emptyList(),
                    displayItems = emptyList(),
                    totalPages = 0,
                    currentPage = startPage.coerceAtLeast(0),
                    roasts = emptyList(),
                )
            }
            oldSessions.forEach { it.loader.recycle() }
            if (clearCacheFirst) {
                withContext(Dispatchers.IO) {
                    storage.clearChapterCache(comicPathWord, chapterUuid)
                }
            }

            val result = fetchChapterSession(chapterUuid, chapterNameHint)
            val session = result.getOrNull()
            if (session == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = result.exceptionOrNull()?.message ?: "加载章节失败",
                    )
                }
                return@launch
            }

            val safeStart = startPage.coerceIn(0, session.pages.lastIndex)
            session.loader.loadPage(safeStart, preloadFollowing = true)
            _state.update { prev ->
                prev.copy(
                    isLoading = false,
                    error = null,
                    chapterUuid = session.uuid,
                    chapterName = session.name,
                    loadedSessions = listOf(session),
                    totalPages = session.pages.size,
                    currentPage = safeStart,
                    isOfflineChapter = session.isOffline,
                    initialTargetPage = safeStart,
                )
            }
            rebuildDisplayItems(bumpResetRevision = true)
            persistProgress(session, safeStart, force = true)
            if (safeStart >= session.pages.lastIndex - 3) {
                preloadNextChapterIfNeeded()
            }
        }
    }

    fun preloadNextChapterIfNeeded() {
        val st = _state.value
        val tailSession = st.loadedSessions.lastOrNull() ?: return
        val nextUuid = resolveNextChapterUuid(tailSession) ?: return
        if (st.loadedSessions.any { it.uuid == nextUuid }) return
        if (preloadNextJob?.isActive == true) return

        preloadNextJob = scope.launch {
            _state.update { it.copy(isPreloadingNext = true) }
            rebuildDisplayItems(bumpResetRevision = false)
            val hintName = _state.value.chapters.firstOrNull { it.uuid == nextUuid }?.name.orEmpty()
            val result = fetchChapterSession(nextUuid, hintName)
            val nextSession = result.getOrNull()
            if (nextSession != null) {
                var added = false
                _state.update { prev ->
                    if (prev.loadedSessions.any { it.uuid == nextSession.uuid }) {
                        added = false
                        prev.copy(isPreloadingNext = false)
                    } else {
                        added = true
                        prev.copy(
                            loadedSessions = prev.loadedSessions + nextSession,
                            isPreloadingNext = false,
                        )
                    }
                }
                if (added) {
                    nextSession.loader.loadPage(0, preloadFollowing = true)
                } else {
                    nextSession.loader.recycle()
                }
            } else {
                _state.update { it.copy(isPreloadingNext = false) }
            }
            rebuildDisplayItems(bumpResetRevision = false)
        }
    }

    fun preloadPrevChapterIfNeeded() {
        val st = _state.value
        val headSession = st.loadedSessions.firstOrNull() ?: return
        val prevUuid = resolvePrevChapterUuid(headSession) ?: return
        if (st.loadedSessions.any { it.uuid == prevUuid }) return
        if (preloadPrevJob?.isActive == true) return

        preloadPrevJob = scope.launch {
            _state.update { it.copy(isPreloadingPrev = true) }
            rebuildDisplayItems(bumpResetRevision = false)
            val hintName = _state.value.chapters.firstOrNull { it.uuid == prevUuid }?.name.orEmpty()
            val result = fetchChapterSession(prevUuid, hintName)
            val prevSession = result.getOrNull()
            if (prevSession != null) {
                var added = false
                _state.update { prev ->
                    if (prev.loadedSessions.any { it.uuid == prevSession.uuid }) {
                        added = false
                        prev.copy(isPreloadingPrev = false)
                    } else {
                        added = true
                        prev.copy(
                            loadedSessions = listOf(prevSession) + prev.loadedSessions,
                            isPreloadingPrev = false,
                        )
                    }
                }
                if (added) {
                    prevSession.loader.loadPage(prevSession.pages.lastIndex, preloadFollowing = false)
                } else {
                    prevSession.loader.recycle()
                }
            } else {
                _state.update { it.copy(isPreloadingPrev = false) }
            }
            rebuildDisplayItems(bumpResetRevision = false)
        }
    }

    /**
     * Trims chapters more than 1 step away from [activeUuid] so binge-reading 50+ chapters
     * continuously uses constant O(1) memory and never leaks [CopyMangaPageLoader] scopes.
     */
    private fun trimDistantSessions(activeUuid: String) {
        val sessions = _state.value.loadedSessions
        if (sessions.size <= 3) return
        val activeIdx = sessions.indexOfFirst { it.uuid == activeUuid }
        if (activeIdx < 0) return

        val keepStart = (activeIdx - 1).coerceAtLeast(0)
        val keepEnd = (activeIdx + 1).coerceAtMost(sessions.lastIndex)
        if (keepStart == 0 && keepEnd == sessions.lastIndex) return

        val kept = sessions.subList(keepStart, keepEnd + 1)
        val evicted = sessions.filter { s -> kept.none { it.uuid == s.uuid } }
        if (evicted.isEmpty()) return

        evicted.forEach { s ->
            s.loader.recycle()
            widePageKeys.removeAll { it.startsWith("${s.uuid}:") }
        }
        _state.update { it.copy(loadedSessions = kept) }
        rebuildDisplayItems(bumpResetRevision = false)
    }

    fun onDisplayItemVisible(item: ReaderDisplayItem) {
        when (item) {
            is ReaderDisplayItem.SinglePage -> onSessionPageVisible(item.session, item.page.index)
            is ReaderDisplayItem.DoublePage -> onSessionPageVisible(item.session, item.firstPage.index)
            is ReaderDisplayItem.Transition -> {
                if (item.isNext && !item.isLoaded && item.toChapterUuid != null) {
                    preloadNextChapterIfNeeded()
                } else if (!item.isNext && !item.isLoaded && item.toChapterUuid != null) {
                    preloadPrevChapterIfNeeded()
                }
            }
        }
    }

    private fun onSessionPageVisible(session: ReaderChapterSession, pageIndex: Int) {
        val total = session.pages.size
        if (total <= 0) return
        val clamped = pageIndex.coerceIn(0, total - 1)
        val switchedChapter = _state.value.chapterUuid != session.uuid

        if (switchedChapter || _state.value.currentPage != clamped) {
            _state.update { prev ->
                prev.copy(
                    chapterUuid = session.uuid,
                    chapterName = session.name,
                    currentPage = clamped,
                    totalPages = total,
                    isOfflineChapter = session.isOffline,
                    hasPrevChapter = resolvePrevChapterUuid(session) != null,
                    hasNextChapter = resolveNextChapterUuid(session) != null,
                )
            }
        }
        persistProgress(session, clamped, force = switchedChapter || clamped >= total - 1)

        if (switchedChapter) {
            trimDistantSessions(session.uuid)
        }

        val sessions = _state.value.loadedSessions
        val tail = sessions.lastOrNull()
        if (tail != null && tail.uuid == session.uuid && clamped >= (total - 3).coerceAtLeast(0)) {
            preloadNextChapterIfNeeded()
        }
        val head = sessions.firstOrNull()
        if (head != null && head.uuid == session.uuid && clamped <= 1 && switchedChapter) {
            preloadPrevChapterIfNeeded()
        }
    }

    private fun rebuildDisplayItems(bumpResetRevision: Boolean) {
        val st = _state.value
        val sessions = st.loadedSessions
        val items = mutableListOf<ReaderDisplayItem>()

        sessions.forEachIndexed { sIdx, session ->
            if (sIdx == 0) {
                val prevUuid = resolvePrevChapterUuid(session)
                val prevName = prevUuid?.let { id -> st.chapters.firstOrNull { it.uuid == id }?.name ?: "上一话" }
                if (prevUuid != null) {
                    items += ReaderDisplayItem.Transition(
                        fromChapterName = session.name,
                        toChapterUuid = prevUuid,
                        toChapterName = prevName,
                        isNext = false,
                        isPreloading = st.isPreloadingPrev,
                        isLoaded = false,
                    )
                }
            }

            if (doublePagesEnabled) {
                var i = 0
                while (i < session.pages.size) {
                    val p1 = session.pages[i]
                    val p1Wide = "${session.uuid}:${p1.index}" in widePageKeys
                    if ((shiftDoublePageEnabled && i == 0) || p1Wide) {
                        items += ReaderDisplayItem.DoublePage(session, p1, null)
                        i += 1
                    } else {
                        val p2 = session.pages.getOrNull(i + 1)
                        val p2Wide = p2 != null && "${session.uuid}:${p2.index}" in widePageKeys
                        if (p2 == null || p2Wide) {
                            items += ReaderDisplayItem.DoublePage(session, p1, null)
                            i += 1
                        } else {
                            items += ReaderDisplayItem.DoublePage(session, p1, p2)
                            i += 2
                        }
                    }
                }
            } else {
                session.pages.forEach { page ->
                    val isSplit = pagerDualSplitEnabled && "${session.uuid}:${page.index}" in widePageKeys
                    if (isSplit) {
                        items += ReaderDisplayItem.SinglePage(session, page, splitHalf = 0)
                        items += ReaderDisplayItem.SinglePage(session, page, splitHalf = 1)
                    } else {
                        items += ReaderDisplayItem.SinglePage(session, page, splitHalf = -1)
                    }
                }
            }

            val nextLoaded = sessions.getOrNull(sIdx + 1)
            val nextUuid = nextLoaded?.uuid ?: resolveNextChapterUuid(session)
            val nextName = nextLoaded?.name ?: nextUuid?.let { id ->
                st.chapters.firstOrNull { it.uuid == id }?.name ?: "下一话"
            }
            items += ReaderDisplayItem.Transition(
                fromChapterName = session.name,
                toChapterUuid = nextUuid,
                toChapterName = nextName,
                isNext = true,
                isPreloading = nextLoaded == null && st.isPreloadingNext && sIdx == sessions.lastIndex,
                isLoaded = nextLoaded != null,
            )
        }

        val currentSession = sessions.firstOrNull { it.uuid == st.chapterUuid } ?: sessions.firstOrNull()
        _state.update { prev ->
            prev.copy(
                displayItems = items,
                resetRevision = if (bumpResetRevision) prev.resetRevision + 1 else prev.resetRevision,
                listRevision = prev.listRevision + 1,
                hasPrevChapter = currentSession?.let { resolvePrevChapterUuid(it) != null } ?: false,
                hasNextChapter = currentSession?.let { resolveNextChapterUuid(it) != null } ?: false,
            )
        }
    }

    fun findDisplayIndexForPage(chapterUuid: String, pageIndex: Int): Int {
        val items = _state.value.displayItems
        val direct = items.indexOfFirst { item ->
            when (item) {
                is ReaderDisplayItem.SinglePage -> item.session.uuid == chapterUuid && item.page.index == pageIndex
                is ReaderDisplayItem.DoublePage -> item.session.uuid == chapterUuid &&
                    (item.firstPage.index == pageIndex || item.secondPage?.index == pageIndex)
                else -> false
            }
        }
        if (direct >= 0) return direct
        return items.indexOfFirst { item ->
            (item is ReaderDisplayItem.SinglePage && item.session.uuid == chapterUuid) ||
                (item is ReaderDisplayItem.DoublePage && item.session.uuid == chapterUuid)
        }.coerceAtLeast(0)
    }

    fun hotReloadCurrentChapter() {
        val current = _state.value
        val keepPage = current.currentPage
        loadChapter(
            chapterUuid = current.chapterUuid,
            chapterNameHint = current.chapterName,
            startPage = keepPage,
            clearCacheFirst = true,
        )
    }

    fun flushProgress() {
        val cur = _state.value.loadedSessions.firstOrNull { it.uuid == _state.value.chapterUuid }
        if (cur != null) {
            persistProgress(cur, _state.value.currentPage, force = true)
        }
    }

    private fun persistProgress(session: ReaderChapterSession, pageIndex: Int, force: Boolean) {
        val total = session.pages.size
        val key = "${session.uuid}:$pageIndex"
        val now = System.currentTimeMillis()
        if (!force && key == lastSavedKey && now - lastSavedAtMs < 1500L) return
        lastSavedKey = key
        lastSavedAtMs = now
        val isFinished = total > 0 && pageIndex >= total - 1
        val titleSnapshot = _state.value.comicTitle

        // Use process-lived IO scope so final persistence on exit is never cancelled by scope.cancel().
        persistScope.launch {
            runCatching {
                historyRepository.recordProgress(
                    type = MediaType.COMIC,
                    pathWord = comicPathWord,
                    title = titleSnapshot,
                    cover = comicCover,
                    itemId = session.uuid,
                    itemName = session.name,
                    positionValue = (pageIndex + 1).toLong(),
                    totalValue = total.toLong(),
                )
                bookshelfRepository.updateChapterProgress(
                    comicPathWord = comicPathWord,
                    chapterUuid = session.uuid,
                    lastPageRead = pageIndex.toLong(),
                    totalPages = total.toLong(),
                    read = isFinished,
                )
            }.onFailure { Timber.w(it, "Failed to persist reader progress") }
        }
    }

    fun openPrevChapter(): Boolean {
        val cur = _state.value.loadedSessions.firstOrNull { it.uuid == _state.value.chapterUuid }
            ?: _state.value.loadedSessions.firstOrNull()
            ?: return false
        val target = resolvePrevChapterUuid(cur) ?: return false
        val name = _state.value.chapters.firstOrNull { it.uuid == target }?.name.orEmpty()
        loadChapter(target, name, startPage = 0)
        return true
    }

    fun openNextChapter(): Boolean {
        val cur = _state.value.loadedSessions.firstOrNull { it.uuid == _state.value.chapterUuid }
            ?: _state.value.loadedSessions.lastOrNull()
            ?: return false
        val target = resolveNextChapterUuid(cur) ?: return false
        val name = _state.value.chapters.firstOrNull { it.uuid == target }?.name.orEmpty()
        loadChapter(target, name, startPage = 0)
        return true
    }

    private fun resolvePrevChapterUuid(session: ReaderChapterSession): String? {
        val chapters = _state.value.chapters
        val idx = chapters.indexOfFirst { it.uuid == session.uuid }
        if (idx > 0) return chapters[idx - 1].uuid
        return session.apiPrevUuid
    }

    private fun resolveNextChapterUuid(session: ReaderChapterSession): String? {
        val chapters = _state.value.chapters
        val idx = chapters.indexOfFirst { it.uuid == session.uuid }
        if (idx >= 0 && idx < chapters.lastIndex) return chapters[idx + 1].uuid
        return session.apiNextUuid
    }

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
        val cur = _state.value.loadedSessions.firstOrNull { it.uuid == _state.value.chapterUuid }
        if (cur != null) {
            persistProgress(cur, _state.value.currentPage, force = true)
        }
        _state.value.loadedSessions.forEach { it.loader.recycle() }
        scope.cancel()
    }

    data class State(
        val comicTitle: String = "",
        val chapterUuid: String = "",
        val chapterName: String = "",
        val isLoading: Boolean = true,
        val isPreloadingNext: Boolean = false,
        val isPreloadingPrev: Boolean = false,
        val error: String? = null,
        val loadedSessions: List<ReaderChapterSession> = emptyList(),
        val displayItems: List<ReaderDisplayItem> = emptyList(),
        val resetRevision: Int = 0,
        val listRevision: Int = 0,
        val initialTargetPage: Int = 0,
        val currentPage: Int = 0,
        val totalPages: Int = 0,
        val chapters: List<ReaderChapterItem> = emptyList(),
        val hasPrevChapter: Boolean = false,
        val hasNextChapter: Boolean = false,
        val isOfflineChapter: Boolean = false,
        val isRoastsLoading: Boolean = false,
        val roasts: List<RoastItemDto> = emptyList(),
        val roastTotal: Int = 0,
        val roastError: String? = null,
    )

    companion object {
        private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

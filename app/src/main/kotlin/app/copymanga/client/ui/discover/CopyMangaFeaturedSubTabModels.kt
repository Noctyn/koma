package app.copymanga.client.ui.discover

import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.ComicSummaryDto
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.network.dto.RankItemDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

internal class FeaturedNewestScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<FeaturedNewestScreenModel.State>(State()) {

    private var loadJob: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val offset = if (reset) 0 else state.value.comics.size
        mutableState.update {
            it.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                error = if (reset) null else it.error,
                paginationError = null,
            )
        }
        loadJob = screenModelScope.launch {
            try {
                val res = apiService.getNewestUpdates(limit = 30, offset = offset)
                val items = res.list.mapNotNull { it.resolveComic() }
                mutableState.update { prev ->
                    val merged = (if (reset) items else prev.comics + items)
                        .distinctBy { it.pathWord.ifBlank { it.name } }
                    prev.copy(
                        comics = merged,
                        hasMore = merged.size < res.total && items.isNotEmpty(),
                        isLoading = false,
                        isRefreshing = false,
                        paginationError = null,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if ((reset && !refreshing) || prev.comics.isEmpty()) {
                        prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (refreshing) err.message else prev.error,
                            paginationError = err.message ?: "加载更多失败",
                        )
                    }
                }
            }
        }
    }

    data class State(
        val comics: List<ComicSummaryDto> = emptyList(),
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

internal class FeaturedFilterScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<FeaturedFilterScreenModel.State>(State()) {

    private var loadJob: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        screenModelScope.launch {
            coroutineScope {
                val tagsDef = async { runCatching { apiService.getComicFilterTags(type = 1) }.getOrNull() }
                val themesDef = async { runCatching { apiService.getAllComicThemes() }.getOrNull() }
                val tagsRes = tagsDef.await()
                val allThemes = themesDef.await()
                mutableState.update { prev ->
                    prev.copy(
                        topOptions = tagsRes?.top?.takeIf { it.isNotEmpty() } ?: prev.topOptions,
                        themes = allThemes?.takeIf { it.isNotEmpty() }
                            ?: tagsRes?.theme?.takeIf { it.isNotEmpty() }
                            ?: prev.themes,
                    )
                }
            }
        }
        load(reset = true)
    }

    fun applyExternalTop(top: String?) {
        val nextTop = top?.ifBlank { null }
        initialized = true
        mutableState.update { it.copy(selectedTop = nextTop, selectedTheme = null) }
        load(reset = true)
    }

    fun applyFilterDraft(draft: ComicFilterDraft) {
        val current = state.value
        if (current.selectedTheme == draft.theme &&
            current.selectedTop == draft.top &&
            current.ordering == draft.ordering &&
            current.freeOnly == draft.freeOnly
        ) {
            return
        }
        mutableState.update {
            it.copy(
                selectedTheme = draft.theme,
                selectedTop = draft.top,
                ordering = draft.ordering,
                freeOnly = draft.freeOnly,
            )
        }
        load(reset = true)
    }

    fun selectTheme(theme: String?) {
        if (state.value.selectedTheme == theme) return
        mutableState.update { it.copy(selectedTheme = theme) }
        load(reset = true)
    }

    fun selectTop(top: String?) {
        if (state.value.selectedTop == top) return
        mutableState.update { it.copy(selectedTop = top) }
        load(reset = true)
    }

    fun selectOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        mutableState.update { it.copy(ordering = ordering) }
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val current = state.value
        val offset = if (reset) 0 else current.comics.size
        val targetOrdering = current.ordering
        val targetTheme = current.selectedTheme
        val targetTop = current.selectedTop
        val freeType = if (current.freeOnly) 1 else null
        mutableState.update {
            it.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                error = if (reset) null else it.error,
                paginationError = null,
                comics = if (reset && !refreshing) emptyList() else it.comics,
            )
        }
        loadJob = screenModelScope.launch {
            try {
                val res = apiService.getComics(
                    limit = 30,
                    offset = offset,
                    ordering = targetOrdering,
                    theme = targetTheme,
                    top = targetTop,
                    freeType = freeType,
                )
                mutableState.update { prev ->
                    val merged = (if (reset) res.list else prev.comics + res.list)
                        .distinctBy { it.pathWord.ifBlank { it.name } }
                    prev.copy(
                        comics = merged,
                        hasMore = merged.size < res.total && res.list.isNotEmpty(),
                        isLoading = false,
                        isRefreshing = false,
                        paginationError = null,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if ((reset && !refreshing) || prev.comics.isEmpty()) {
                        prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (refreshing) err.message else prev.error,
                            paginationError = err.message ?: "加载更多失败",
                        )
                    }
                }
            }
        }
    }

    data class State(
        val themes: List<NamedPathDto> = emptyList(),
        val topOptions: List<NamedPathDto> = listOf(
            NamedPathDto("日漫", "japan"),
            NamedPathDto("韩漫", "korea"),
            NamedPathDto("美漫", "west"),
            NamedPathDto("已完结", "finish"),
        ),
        val selectedTheme: String? = null,
        val selectedTop: String? = null,
        val ordering: String = "-datetime_updated",
        val freeOnly: Boolean = false,
        val comics: List<ComicSummaryDto> = emptyList(),
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

internal class FeaturedRankScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<FeaturedRankScreenModel.State>(State()) {

    private var loadJob: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        load(reset = true)
    }

    fun selectCategory(category: RankBoardCategory) {
        if (state.value.category == category) return
        mutableState.update { it.copy(category = category) }
        load(reset = true)
    }

    fun selectDateType(dateType: String) {
        if (state.value.dateType == dateType) return
        mutableState.update { it.copy(dateType = dateType) }
        load(reset = true)
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        val current = state.value
        val offset = if (reset) 0 else current.items.size
        val targetDateType = current.dateType
        val targetCategory = current.category
        mutableState.update {
            it.copy(
                isLoading = !refreshing,
                isRefreshing = refreshing,
                error = if (reset) null else it.error,
                paginationError = null,
                items = if (reset && !refreshing) emptyList() else it.items,
            )
        }
        loadJob = screenModelScope.launch {
            try {
                val res = apiService.getRanks(
                    dateType = targetDateType,
                    audienceType = targetCategory.audienceType,
                    type = targetCategory.apiType,
                    limit = 30,
                    offset = offset,
                )
                mutableState.update { prev ->
                    val merged = (if (reset) res.list else prev.items + res.list)
                        .distinctBy { it.comic?.pathWord ?: it.book?.pathWord ?: "${it.sort}_${it.popular}" }
                    prev.copy(
                        items = merged,
                        hasMore = merged.size < res.total && res.list.isNotEmpty(),
                        isLoading = false,
                        isRefreshing = false,
                        paginationError = null,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                mutableState.update { prev ->
                    if ((reset && !refreshing) || prev.items.isEmpty()) {
                        prev.copy(isLoading = false, isRefreshing = false, error = err.message)
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (refreshing) err.message else prev.error,
                            paginationError = err.message ?: "加载更多失败",
                        )
                    }
                }
            }
        }
    }

    data class State(
        val category: RankBoardCategory = RankBoardCategory.MALE,
        val dateType: String = "day",
        val items: List<RankItemDto> = emptyList(),
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val hasMore: Boolean = true,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

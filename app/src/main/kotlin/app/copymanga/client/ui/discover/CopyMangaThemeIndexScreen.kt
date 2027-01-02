package app.copymanga.client.ui.discover

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.pushOnce
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.LaunchedEffect
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.dto.NamedPathDto
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmPressable
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

enum class ThemeSortMode(val label: String) {
    POPULAR("按热度"),
    ALPHA("A-Z"),
}

/**
 * Full comic theme classification page matching official CopyManga's 「漫画全部题材」 (all 72+ themes),
 * backed by App v3 `/api/v3/theme/comic/count?limit=500&offset=0&platform=3`.
 */
class CopyMangaThemeIndexScreen : Screen() {

    @OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = rememberScreenModel { CopyMangaThemeIndexScreenModel() }
        val state by screenModel.state.collectAsState()
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.allThemes.isNotEmpty()) {
                        "全部题材 (${state.allThemes.size})"
                    } else {
                        "漫画全部题材"
                    },
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        Row(
                            modifier = Modifier.padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ThemeSortMode.entries.forEach { mode ->
                                CmChip(
                                    label = mode.label,
                                    selected = state.sortMode == mode,
                                    onClick = { screenModel.setSortMode(mode) },
                                )
                            }
                        }
                    },
                )
            },
        ) { padding ->
            val feedback = LocalCmFeedback.current
            LaunchedEffect(state.error) {
                val err = state.error
                if (err != null && state.allThemes.isNotEmpty()) feedback.show("刷新失败：$err")
            }
            when {
                state.isLoading && state.allThemes.isEmpty() -> {
                    CmCenteredPane(
                        maxWidth = 960.dp,
                        modifier = Modifier.fillMaxSize().padding(padding),
                    ) {
                        app.copymanga.core.design.CmThemeIndexSkeleton(
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                state.error != null && state.allThemes.isEmpty() -> {
                    CopyMangaErrorView(
                        message = state.error.orEmpty(),
                        onRetry = { screenModel.load() },
                        modifier = Modifier.fillMaxSize().padding(padding),
                    )
                }
                else -> {
                    val visibleThemes = remember(state.allThemes, state.query, state.selectedLetter, state.sortMode) {
                        state.filteredThemes()
                    }
                    val hotPathWords = remember(state.allThemes) {
                        state.allThemes
                            .asSequence()
                            .filter { it.count > 0 }
                            .sortedByDescending { it.count }
                            .take(10)
                            .map { it.pathWord.ifBlank { it.name } }
                            .toHashSet()
                    }
                    val groupedThemes = remember(visibleThemes, state.sortMode, state.selectedLetter, state.query) {
                        if (state.sortMode == ThemeSortMode.ALPHA && state.selectedLetter == null && state.query.isBlank()) {
                            visibleThemes.groupBy {
                                CopyMangaThemeIndexScreenModel.resolveLetter(it) ?: "#"
                            }.toSortedMap()
                        } else {
                            null
                        }
                    }
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { screenModel.load(refreshing = true) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    ) {
                        CmCenteredPane(maxWidth = 960.dp, modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Keyword filter box
                            OutlinedTextField(
                                value = state.query,
                                onValueChange = screenModel::onQueryChange,
                                placeholder = { Text("搜索题材名称或拼音...") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                trailingIcon = {
                                    if (state.query.isNotEmpty()) {
                                        IconButton(onClick = { screenModel.onQueryChange("") }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "清空题材搜索")
                                        }
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CmSpace.md, vertical = 6.dp),
                            )

                            // A-Z letter quick filter strip
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = CmSpace.md, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                item(key = "ALL") {
                                    CmChip(
                                        label = "全部 (${state.allThemes.size})",
                                        selected = state.selectedLetter == null,
                                        onClick = { screenModel.selectLetter(null) },
                                    )
                                }
                                items(state.availableLetters, key = { it }) { letter ->
                                    CmChip(
                                        label = letter,
                                        selected = state.selectedLetter == letter,
                                        onClick = { screenModel.selectLetter(letter) },
                                    )
                                }
                            }

                            if (visibleThemes.isEmpty()) {
                                CopyMangaEmptyView("没有匹配的题材标签", modifier = Modifier.fillMaxSize())
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    if (groupedThemes != null) {
                                        groupedThemes.forEach { (letter, tags) ->
                                            item(key = "group-$letter") {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        text = "$letter (${tags.size})",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    ThemePillCloud(
                                                        tags = tags,
                                                        hotPathWords = hotPathWords,
                                                        onSelect = { tag ->
                                                            navigator.pushOnce(
                                                                CopyMangaFilterScreen(
                                                                    title = "题材 · ${tag.name}",
                                                                    initialTheme = tag.pathWord,
                                                                    initialThemeName = tag.name,
                                                                ),
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        item(key = "all-cloud") {
                                            ThemePillCloud(
                                                tags = visibleThemes,
                                                hotPathWords = hotPathWords,
                                                onSelect = { tag ->
                                                    navigator.pushOnce(
                                                        CopyMangaFilterScreen(
                                                            title = "题材 · ${tag.name}",
                                                            initialTheme = tag.pathWord,
                                                            initialThemeName = tag.name,
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    item(key = "bottom-spacer") {
                                        Spacer(Modifier.height(16.dp))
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePillCloud(
    tags: List<NamedPathDto>,
    hotPathWords: Set<String>,
    onSelect: (NamedPathDto) -> Unit,
) {
    val cm = MaterialTheme.cm
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        tags.forEach { tag ->
            val isEmpty = tag.count <= 0
            val key = tag.pathWord.ifBlank { tag.name }
            val isHot = tag.count > 0 && key in hotPathWords
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .cmPressable(enabled = !isEmpty, pressedScale = 0.96f) { onSelect(tag) },
                contentAlignment = Alignment.Center,
            ) {
            Surface(
                shape = CircleShape,
                color = if (isEmpty) {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(width = 0.5.dp, color = cm.cardBorder),
                modifier = Modifier.alpha(if (isEmpty) 0.55f else 1f),
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isHot) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = cm.flame,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = tag.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tag.count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            }
        }
    }
}

class CopyMangaThemeIndexScreenModel(
    private val apiService: CopyMangaApiService = koinGet(),
) : StateScreenModel<CopyMangaThemeIndexScreenModel.State>(State()) {

    init {
        load()
    }

    fun onQueryChange(q: String) {
        mutableState.update { it.copy(query = q) }
    }

    fun selectLetter(letter: String?) {
        mutableState.update { it.copy(selectedLetter = letter, query = "") }
    }

    fun setSortMode(mode: ThemeSortMode) {
        mutableState.update { it.copy(sortMode = mode) }
    }

    fun load(refreshing: Boolean = false) {
        screenModelScope.launch {
            mutableState.update {
                it.copy(
                    isLoading = !refreshing,
                    isRefreshing = refreshing,
                    error = null,
                )
            }
            runCatching {
                val full = runCatching { apiService.getAllComicThemes() }.getOrDefault(emptyList())
                if (full.isNotEmpty()) {
                    full
                } else {
                    apiService.getComicFilterTags(type = 1).theme
                }
            }.onSuccess { list ->
                val letters = list.mapNotNull(::resolveLetter).distinct().sorted()
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        allThemes = list,
                        availableLetters = letters,
                    )
                }
            }.onFailure { err ->
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = err.message,
                    )
                }
            }
        }
    }

    data class State(
        val allThemes: List<NamedPathDto> = emptyList(),
        val availableLetters: List<String> = emptyList(),
        val selectedLetter: String? = null,
        val sortMode: ThemeSortMode = ThemeSortMode.POPULAR,
        val query: String = "",
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: String? = null,
    ) {
        fun filteredThemes(): List<NamedPathDto> {
            val base = if (selectedLetter == null) {
                allThemes
            } else {
                allThemes.filter { resolveLetter(it) == selectedLetter }
            }
            val q = query.trim().lowercase()
            val matched = if (q.isBlank()) {
                base
            } else {
                base.filter {
                    it.name.lowercase().contains(q) || it.pathWord.lowercase().contains(q)
                }
            }
            return when (sortMode) {
                ThemeSortMode.POPULAR -> matched.sortedByDescending { it.count }
                ThemeSortMode.ALPHA -> matched.sortedWith(
                    compareBy<NamedPathDto>({ resolveLetter(it) ?: "~" }, { it.pathWord.lowercase() }),
                )
            }
        }
    }

    companion object {
        fun resolveLetter(tag: NamedPathDto): String? {
            val idx = tag.initials
            if (idx != null && idx in 0..25) {
                return ('A' + idx).toString()
            }
            val first = tag.pathWord.trim().firstOrNull()?.uppercaseChar() ?: return null
            return if (first in 'A'..'Z') first.toString() else "#"
        }
    }
}

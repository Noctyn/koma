package app.copymanga.client.ui.discover

import app.copymanga.core.design.CmRadius
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.core.design.CmAdaptiveFormSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmFormSection
import app.copymanga.core.design.CmSize
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSwitchRow
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.network.dto.NamedPathDto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComicFilterSummaryBar(
    draft: ComicFilterDraft,
    orderings: List<Pair<String, String>>,
    topOptions: List<NamedPathDto>,
    themes: List<NamedPathDto>,
    onApplyDraft: (ComicFilterDraft) -> Unit,
    onOpenFilterSheet: () -> Unit,
    modifier: Modifier = Modifier,
    contextLabel: String? = null,
    allowRegionTheme: Boolean = true,
    allowFreeOnly: Boolean = true,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val sortLabel = findOrderingLabel(draft.ordering, orderings)
    val defaultOrdering = orderings.firstOrNull()?.first ?: "-datetime_updated"
    val isNonDefaultSort = draft.ordering != defaultOrdering

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = CmSpace.md, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(contentAlignment = Alignment.CenterStart) {
            CmChip(
                label = sortLabel,
                selected = isNonDefaultSort,
                leadingIcon = Icons.Rounded.SwapVert,
                onClick = { sortMenuExpanded = true },
            )
            DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
            ) {
                orderings.forEach { (key, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            sortMenuExpanded = false
                            if (key != draft.ordering) onApplyDraft(draft.copy(ordering = key))
                        },
                        trailingIcon = if (draft.ordering == key) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!contextLabel.isNullOrBlank()) {
                item(key = "context_label") {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = contextLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            if (allowRegionTheme) {
                val topName = findOptionName(draft.top, topOptions)
                if (topName != null) {
                    item(key = "active_top") {
                        CmChip(
                            label = topName,
                            selected = true,
                            trailingIcon = Icons.Rounded.Close,
                            onClick = { onApplyDraft(draft.copy(top = null)) },
                        )
                    }
                }
                val themeName = findOptionName(draft.theme, themes)
                if (themeName != null) {
                    item(key = "active_theme") {
                        CmChip(
                            label = themeName,
                            selected = true,
                            trailingIcon = Icons.Rounded.Close,
                            onClick = { onApplyDraft(draft.copy(theme = null)) },
                        )
                    }
                }
            }
            if (allowFreeOnly && draft.freeOnly) {
                item(key = "active_free") {
                    CmChip(
                        label = "仅看免费",
                        selected = true,
                        trailingIcon = Icons.Rounded.Close,
                        onClick = { onApplyDraft(draft.copy(freeOnly = false)) },
                    )
                }
            }
            if (draft.activeFilterCount() == 0 && contextLabel.isNullOrBlank()) {
                item(key = "filter_hint") {
                    Text(
                        text = if (allowRegionTheme) "全部地区 · 全部题材" else "全部",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }

        CmChip(
            label = if (draft.activeFilterCount() > 0) "筛选 (${draft.activeFilterCount()})" else "筛选",
            selected = draft.activeFilterCount() > 0,
            leadingIcon = Icons.Rounded.Tune,
            onClick = onOpenFilterSheet,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComicFilterFormSheet(
    initialDraft: ComicFilterDraft,
    orderings: List<Pair<String, String>>,
    topOptions: List<NamedPathDto>,
    themes: List<NamedPathDto>,
    onApply: (ComicFilterDraft) -> Unit,
    onDismiss: () -> Unit,
    contextLabel: String? = null,
    allowRegionTheme: Boolean = true,
    allowFreeOnly: Boolean = true,
) {
    var ordering by remember { mutableStateOf(initialDraft.ordering) }
    var top by remember { mutableStateOf(initialDraft.top) }
    var theme by remember { mutableStateOf(initialDraft.theme) }
    var freeOnly by remember { mutableStateOf(initialDraft.freeOnly) }
    var themeQuery by remember { mutableStateOf("") }
    var showAllThemes by remember { mutableStateOf(false) }

    val displayThemes = remember(themes, themeQuery, showAllThemes) {
        val base = if (themeQuery.isBlank()) {
            themes
        } else {
            themes.filter {
                it.name.contains(themeQuery.trim(), ignoreCase = true) ||
                    it.pathWord.contains(themeQuery.trim(), ignoreCase = true)
            }
        }
        if (showAllThemes || themeQuery.isNotBlank()) base else base.take(24)
    }

    CmAdaptiveFormSheet(
        title = "筛选条件",
        subtitle = contextLabel,
        confirmText = "应用筛选",
        onConfirm = {
            onApply(
                ComicFilterDraft(
                    ordering = ordering,
                    top = if (allowRegionTheme) top else null,
                    theme = if (allowRegionTheme) theme else null,
                    freeOnly = if (allowFreeOnly) freeOnly else false,
                ),
            )
        },
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "已选 ${ComicFilterDraft(ordering, top, theme, freeOnly).activeFilterCount()} 个筛选条件",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = {
                    ordering = "-datetime_updated"
                    top = null
                    theme = null
                    freeOnly = false
                },
                modifier = Modifier.heightIn(min = CmSize.TouchTarget),
            ) {
                Text("重置草稿")
            }
        }

        CmFormSection(title = "排序方式") {
            FlowRow(
                modifier = Modifier.padding(horizontal = CmSpace.xs),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                orderings.forEach { (key, label) ->
                    CmChip(
                        label = label,
                        selected = ordering == key,
                        onClick = { ordering = key },
                    )
                }
            }
        }

        if (allowRegionTheme) {
            CmFormSection(title = "地区与状态") {
                FlowRow(
                    modifier = Modifier.padding(horizontal = CmSpace.xs),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CmChip(label = "全部", selected = top == null, onClick = { top = null })
                    topOptions.forEach { opt ->
                        CmChip(
                            label = opt.name,
                            selected = top == opt.pathWord,
                            onClick = { top = if (top == opt.pathWord) null else opt.pathWord },
                        )
                    }
                }
            }

            if (themes.isNotEmpty()) {
                CmFormSection(title = "题材分类") {
                    Column(
                        modifier = Modifier.padding(horizontal = CmSpace.xs, vertical = CmSpace.xs),
                        verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
                    ) {
                        OutlinedTextField(
                            value = themeQuery,
                            onValueChange = { themeQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("搜索题材名称…") },
                            shape = RoundedCornerShape(CmRadius.md),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CmChip(label = "全部题材", selected = theme == null, onClick = { theme = null })
                            displayThemes.forEach { item ->
                                CmChip(
                                    label = item.name,
                                    selected = theme == item.pathWord,
                                    onClick = { theme = if (theme == item.pathWord) null else item.pathWord },
                                )
                            }
                        }
                        val totalMatches = remember(themes, themeQuery) {
                            if (themeQuery.isBlank()) {
                                themes.size
                            } else {
                                themes.count {
                                    it.name.contains(themeQuery.trim(), ignoreCase = true) ||
                                        it.pathWord.contains(themeQuery.trim(), ignoreCase = true)
                                }
                            }
                        }
                        if (themeQuery.isBlank() && themes.size > 24) {
                            TextButton(
                                onClick = { showAllThemes = !showAllThemes },
                                modifier = Modifier.heightIn(min = CmSize.TouchTarget),
                            ) {
                                Text(if (showAllThemes) "收起题材" else "展开全部 $totalMatches 个题材")
                            }
                        }
                    }
                }
            }
        }

        if (allowFreeOnly) {
            CmFormSection(title = "付费与免费") {
                CmSwitchRow(
                    title = "仅看免费",
                    subtitle = "只展示可免费阅读的漫画",
                    checked = freeOnly,
                    onCheckedChange = { freeOnly = it },
                )
            }
        }
    }
}

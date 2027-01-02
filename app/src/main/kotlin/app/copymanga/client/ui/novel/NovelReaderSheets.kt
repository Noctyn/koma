package app.copymanga.client.ui.novel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmSwitchRow
import app.copymanga.core.design.LocalCmColors
import app.copymanga.core.design.LocalCmIsDark
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.rememberCmColors
import app.copymanga.core.network.dto.BookVolumeChapterMarkerDto
import kotlinx.coroutines.launch

internal data class NovelPaperTheme(
    val name: String,
    val background: Color,
    val text: Color,
    val bar: Color,
    val card: Color,
    val accent: Color,
)

internal val NOVEL_THEMES = listOf(
    NovelPaperTheme(
        name = "纯白",
        background = Color(0xFFFAFAFA),
        text = Color(0xFF1F2329),
        bar = Color(0xF0F2F4F8),
        card = Color(0xFFFFFFFF),
        accent = Color(0xFF0A6CFF),
    ),
    NovelPaperTheme(
        name = "羊皮纸",
        background = Color(0xFFF5ECD8),
        text = Color(0xFF3E3122),
        bar = Color(0xF0EAE0C8),
        card = Color(0xFFFAF3E4),
        accent = Color(0xFF9E5A1E),
    ),
    NovelPaperTheme(
        name = "护眼绿",
        background = Color(0xFFE4EFE2),
        text = Color(0xFF213325),
        bar = Color(0xF0D6E5D3),
        card = Color(0xFFEDF6EC),
        accent = Color(0xFF2E7D4F),
    ),
    NovelPaperTheme(
        name = "暗夜灰",
        background = Color(0xFF161B22),
        text = Color(0xFFD5DCE4),
        bar = Color(0xF01C232D),
        card = Color(0xFF222B36),
        accent = Color(0xFF7CC0FF),
    ),
    NovelPaperTheme(
        name = "AMOLED黑",
        background = Color(0xFF000000),
        text = Color(0xFFC8CDD4),
        bar = Color(0xF011161D),
        card = Color(0xFF18212C),
        accent = Color(0xFF7CC0FF),
    ),
)

@Composable
internal fun NovelPageModeSheet(
    paperTheme: NovelPaperTheme,
    pageMode: NovelPageMode,
    volumeKeyPaging: Boolean,
    onSelectPageMode: (NovelPageMode) -> Unit,
    onVolumeKeyPagingChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetMaxHeight = (LocalCmWindowLayout.current.heightDp * 0.72f).coerceIn(280.dp, 620.dp)
    NovelThemedBottomSheet(
        paperTheme = paperTheme,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "翻页方式与操控",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = paperTheme.text,
            )

            NovelSettingsCard(paperTheme = paperTheme, title = "翻页模式") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelPageMode.entries.forEach { mode ->
                        val selected = mode == pageMode
                        val icon = when (mode) {
                            NovelPageMode.SLIDE -> Icons.Rounded.AutoStories
                            NovelPageMode.COVER -> Icons.Rounded.Layers
                            NovelPageMode.NONE -> Icons.Rounded.FlashOn
                            NovelPageMode.SCROLL -> Icons.Rounded.ViewAgenda
                        }
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(
                                    if (selected) paperTheme.accent.copy(alpha = 0.14f)
                                    else paperTheme.background.copy(alpha = 0.45f),
                                )
                                .border(
                                    width = if (selected) 1.2.dp else 0.6.dp,
                                    color = if (selected) paperTheme.accent else paperTheme.text.copy(alpha = 0.10f),
                                    shape = shape,
                                )
                                .clickable { onSelectPageMode(mode) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) paperTheme.accent else paperTheme.text.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) paperTheme.accent else paperTheme.text,
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = paperTheme.text.copy(alpha = 0.64f),
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = paperTheme.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            NovelSettingsCard(paperTheme = paperTheme, title = "实体键与触控区") {
                CmSwitchRow(
                    title = "音量键翻页",
                    subtitle = "音量减下一页，音量加上一页",
                    checked = volumeKeyPaging,
                    onCheckedChange = onVolumeKeyPagingChange,
                    contentColor = paperTheme.text,
                    secondaryTextColor = paperTheme.text.copy(alpha = 0.68f),
                )
                HorizontalDivider(color = paperTheme.text.copy(alpha = 0.08f))
                Text(
                    text = if (pageMode.isPaged) {
                        "点击屏幕左侧 30% 上一页 · 中间 40% 唤出菜单 · 右侧 30% 下一页，也支持左右滑动翻页。"
                    } else {
                        "上下滚动模式：上下滑动连续阅读，点击屏幕左右边缘可快速翻屏，点击中间唤出菜单。"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = paperTheme.text.copy(alpha = 0.66f),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun NovelTypographySheet(
    paperTheme: NovelPaperTheme,
    themeIndex: Int,
    fontFamilyKey: String,
    fontWeightKey: String,
    textAlignKey: String,
    fontSize: Int,
    lineHeight: Float,
    letterSpacing: Float,
    paragraphSpacing: Int,
    horizontalPadding: Int,
    firstLineIndent: Boolean,
    keepScreenOn: Boolean,
    brightness: Float,
    onSelectTheme: (Int) -> Unit,
    onSelectFontFamily: (String) -> Unit,
    onSelectFontWeight: (String) -> Unit,
    onSelectTextAlign: (String) -> Unit,
    onFontSizeChange: (Int, Boolean) -> Unit,
    onLineHeightChange: (Float, Boolean) -> Unit,
    onLetterSpacingChange: (Float, Boolean) -> Unit,
    onParagraphSpacingChange: (Int, Boolean) -> Unit,
    onHorizontalPaddingChange: (Int, Boolean) -> Unit,
    onFirstLineIndentChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onBrightnessChange: (Float, Boolean) -> Unit,
    onResetTypography: () -> Unit,
    onDismiss: () -> Unit,
) {
    val novelSheetMaxHeight = (LocalCmWindowLayout.current.heightDp * 0.80f).coerceIn(300.dp, 700.dp)
    NovelThemedBottomSheet(
        paperTheme = paperTheme,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = novelSheetMaxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "轻小说排版与显示",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = paperTheme.text,
                )
                TextButton(
                    onClick = onResetTypography,
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = paperTheme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "恢复默认",
                        style = MaterialTheme.typography.labelMedium,
                        color = paperTheme.accent,
                    )
                }
            }

            // Paper Theme Card
            NovelSettingsCard(paperTheme = paperTheme, title = "纸张背景主题") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    NOVEL_THEMES.forEachIndexed { idx, t ->
                        val selected = themeIndex == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .heightIn(min = 74.dp)
                                .widthIn(min = 48.dp)
                                .semantics(mergeDescendants = true) { this.selected = selected }
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTheme(idx) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(t.background)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) paperTheme.accent else paperTheme.text.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    ),
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = t.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = t.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) paperTheme.accent else paperTheme.text.copy(alpha = 0.78f),
                            )
                        }
                    }
                }
            }

            // Brightness Card
            NovelSettingsCard(paperTheme = paperTheme, title = "屏幕亮度") {
                val followSystem = brightness < 0f
                CmSwitchRow(
                    title = "跟随系统亮度",
                    checked = followSystem,
                    onCheckedChange = { follow ->
                        onBrightnessChange(if (follow) -1f else 0.5f, true)
                    },
                    contentColor = paperTheme.text,
                    secondaryTextColor = paperTheme.text.copy(alpha = 0.68f),
                )
                if (!followSystem) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Brightness6,
                            contentDescription = null,
                            tint = paperTheme.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Slider(
                            value = brightness.coerceIn(0.05f, 1f),
                            onValueChange = { onBrightnessChange(it, false) },
                            onValueChangeFinished = { onBrightnessChange(brightness.coerceIn(0.05f, 1f), true) },
                            valueRange = 0.05f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = paperTheme.accent,
                                activeTrackColor = paperTheme.accent,
                                inactiveTrackColor = paperTheme.text.copy(alpha = 0.16f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(brightness.coerceIn(0.05f, 1f) * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = paperTheme.accent,
                        )
                    }
                }
            }

            // Font & Alignment Card
            NovelSettingsCard(paperTheme = paperTheme, title = "字体与对齐") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CmChip(
                        label = "黑体",
                        selected = fontFamilyKey != "serif",
                        onClick = { onSelectFontFamily("sans") },
                    )
                    CmChip(
                        label = "衬线（书宋）",
                        selected = fontFamilyKey == "serif",
                        onClick = { onSelectFontFamily("serif") },
                    )
                    CmChip(
                        label = "常规字重",
                        selected = fontWeightKey != "medium",
                        onClick = { onSelectFontWeight("normal") },
                    )
                    CmChip(
                        label = "微粗",
                        selected = fontWeightKey == "medium",
                        onClick = { onSelectFontWeight("medium") },
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CmChip(
                        label = "两端对齐",
                        selected = textAlignKey != "left",
                        onClick = { onSelectTextAlign("justify") },
                    )
                    CmChip(
                        label = "左对齐",
                        selected = textAlignKey == "left",
                        onClick = { onSelectTextAlign("left") },
                    )
                }
            }

            // Typography Card
            NovelSettingsCard(paperTheme = paperTheme, title = "字号与版面") {
                NovelSliderRow(
                    label = "字号",
                    valueText = "${fontSize}sp",
                    value = fontSize.toFloat(),
                    range = 13f..28f,
                    paperTheme = paperTheme,
                    onValueChange = { onFontSizeChange(it.toInt(), false) },
                    onValueChangeFinished = { onFontSizeChange(fontSize, true) },
                )
                NovelSliderRow(
                    label = "行距",
                    valueText = "${"%.1f".format(lineHeight)}x",
                    value = lineHeight,
                    range = 1.2f..2.4f,
                    paperTheme = paperTheme,
                    onValueChange = { onLineHeightChange(it, false) },
                    onValueChangeFinished = { onLineHeightChange(lineHeight, true) },
                )
                NovelSliderRow(
                    label = "字间距",
                    valueText = "${"%.1f".format(letterSpacing)}sp",
                    value = letterSpacing,
                    range = 0f..2.0f,
                    paperTheme = paperTheme,
                    onValueChange = { onLetterSpacingChange(it, false) },
                    onValueChangeFinished = { onLetterSpacingChange(letterSpacing, true) },
                )
                NovelSliderRow(
                    label = "段落间距",
                    valueText = "${paragraphSpacing}dp",
                    value = paragraphSpacing.toFloat(),
                    range = 4f..26f,
                    paperTheme = paperTheme,
                    onValueChange = { onParagraphSpacingChange(it.toInt(), false) },
                    onValueChangeFinished = { onParagraphSpacingChange(paragraphSpacing, true) },
                )
                NovelSliderRow(
                    label = "左右边距",
                    valueText = "${horizontalPadding}dp",
                    value = horizontalPadding.toFloat(),
                    range = 10f..36f,
                    paperTheme = paperTheme,
                    onValueChange = { onHorizontalPaddingChange(it.toInt(), false) },
                    onValueChangeFinished = { onHorizontalPaddingChange(horizontalPadding, true) },
                )
            }

            // Reading Behavior Card
            NovelSettingsCard(paperTheme = paperTheme, title = "阅读辅助") {
                CmSwitchRow(
                    title = "段落首行缩进（两字）",
                    checked = firstLineIndent,
                    onCheckedChange = onFirstLineIndentChange,
                    contentColor = paperTheme.text,
                    secondaryTextColor = paperTheme.text.copy(alpha = 0.68f),
                )
                CmSwitchRow(
                    title = "阅读时保持屏幕常亮",
                    checked = keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange,
                    contentColor = paperTheme.text,
                    secondaryTextColor = paperTheme.text.copy(alpha = 0.68f),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
internal fun NovelTocSheet(
    paperTheme: NovelPaperTheme,
    chapters: List<BookVolumeChapterMarkerDto>,
    rawLineToParagraphIndex: IntArray,
    paragraphCount: Int,
    currentSubChapterName: String,
    currentVolumeId: String,
    allVolumeIds: List<String>,
    allVolumeNames: List<String>,
    onJumpToParagraph: (Int) -> Unit,
    onSelectVolume: (volumeId: String, volumeName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalCmReducedMotion.current
    var tocTab by remember { mutableIntStateOf(if (chapters.isNotEmpty()) 0 else 1) }
    var searchQuery by remember { mutableStateOf("") }
    var reversed by remember { mutableStateOf(false) }

    val onAccentColor = if (paperTheme.accent.luminance() > 0.5f) Color(0xFF002F57) else Color.White
    val tocSheetMaxHeight = (LocalCmWindowLayout.current.heightDp * 0.80f).coerceIn(300.dp, 700.dp)
    val subChapterListState = rememberLazyListState()
    val volListState = rememberLazyListState()

    val indexedChapters = remember(chapters, searchQuery, reversed) {
        val base = chapters.mapIndexed { idx, marker -> idx to marker }
        val filtered = if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim()
            base.filter { (_, marker) -> marker.name.contains(q, ignoreCase = true) }
        }
        if (reversed) filtered.asReversed() else filtered
    }

    val indexedVolumes = remember(allVolumeIds, allVolumeNames, searchQuery, reversed) {
        val base = allVolumeIds.mapIndexed { idx, vid ->
            Triple(idx, vid, allVolumeNames.getOrElse(idx) { "第 ${idx + 1} 卷" })
        }
        val filtered = if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim()
            base.filter { (_, _, name) -> name.contains(q, ignoreCase = true) }
        }
        if (reversed) filtered.asReversed() else filtered
    }

    NovelThemedBottomSheet(
        paperTheme = paperTheme,
        onDismissRequest = onDismiss,
    ) {
        val closeTocSheet = LocalCmSheetClose.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = tocSheetMaxHeight),
        ) {
            // Dual tab selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .background(paperTheme.card)
                    .border(0.5.dp, paperTheme.text.copy(alpha = 0.10f), CircleShape)
                    .padding(3.dp),
            ) {
                val tabs = listOf(
                    "卷内章节 (${chapters.size})",
                    "全书分卷 (${allVolumeIds.size})",
                )
                tabs.forEachIndexed { idx, label ->
                    val selectedTabItem = tocTab == idx
                    val bg by animateColorAsState(
                        targetValue = if (selectedTabItem) paperTheme.accent else Color.Transparent,
                        animationSpec = tween(if (reducedMotion) 1 else 180),
                        label = "novelTocTabBg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selectedTabItem) onAccentColor else paperTheme.text,
                        animationSpec = tween(if (reducedMotion) 1 else 180),
                        label = "novelTocTabFg",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .selectable(
                                selected = selectedTabItem,
                                role = Role.Tab,
                                onClick = { tocTab = idx },
                            ),
                    ) {
                        Text(
                            text = label,
                            color = fg,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (selectedTabItem) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }

            // Search + Sort + Locate toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(paperTheme.card)
                        .border(0.6.dp, paperTheme.text.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = paperTheme.text.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = if (tocTab == 0) "搜索章节..." else "搜索分卷...",
                                style = MaterialTheme.typography.bodySmall,
                                color = paperTheme.text.copy(alpha = 0.45f),
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = paperTheme.text,
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            ),
                            cursorBrush = SolidColor(paperTheme.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清空",
                            tint = paperTheme.text.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                }
                IconButton(
                    onClick = { reversed = !reversed },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (reversed) paperTheme.accent.copy(alpha = 0.16f) else paperTheme.card),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = if (reversed) "切换正序" else "切换倒序",
                        tint = if (reversed) paperTheme.accent else paperTheme.text.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = {
                        if (tocTab == 0) {
                            val idx = indexedChapters.indexOfFirst { (_, m) -> m.name == currentSubChapterName }
                            if (idx >= 0) {
                                scope.launch { subChapterListState.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
                            }
                        } else {
                            val idx = indexedVolumes.indexOfFirst { (_, vid, _) -> vid == currentVolumeId }
                            if (idx >= 0) {
                                scope.launch { volListState.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(paperTheme.card),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "定位当前位置",
                        tint = paperTheme.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            HorizontalDivider(color = paperTheme.text.copy(alpha = 0.08f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                AnimatedContent(
                    targetState = tocTab,
                    transitionSpec = {
                        fadeIn(tween(if (reducedMotion) 1 else 160)) togetherWith
                            fadeOut(tween(if (reducedMotion) 1 else 140))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "novelTocTabContent",
                ) { tab ->
                    if (tab == 0) {
                        if (indexedChapters.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (chapters.isEmpty()) {
                                        "本卷暂无细分章节标记，请切换至「全书分卷」"
                                    } else {
                                        "没有匹配的章节"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = paperTheme.text.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            val currentIdxInList = remember(indexedChapters, currentSubChapterName) {
                                indexedChapters.indexOfFirst { (_, m) -> m.name == currentSubChapterName }
                            }
                            LaunchedEffect(Unit) {
                                if (currentIdxInList >= 0) {
                                    subChapterListState.scrollToItem((currentIdxInList - 2).coerceAtLeast(0))
                                }
                            }
                            LazyColumn(
                                state = subChapterListState,
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(
                                    items = indexedChapters,
                                    key = { _, (origIdx, marker) -> "${origIdx}_${marker.name}" },
                                    contentType = { _, _ -> "novel_toc_chapter" },
                                ) { _, (_, marker) ->
                                    val isActive = marker.name == currentSubChapterName
                                    val shape = RoundedCornerShape(12.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .semantics(mergeDescendants = true) { selected = isActive }
                                            .clip(shape)
                                            .background(if (isActive) paperTheme.accent.copy(alpha = 0.16f) else paperTheme.card)
                                            .border(
                                                width = if (isActive) 1.dp else 0.5.dp,
                                                color = if (isActive) paperTheme.accent.copy(alpha = 0.6f) else paperTheme.text.copy(alpha = 0.08f),
                                                shape = shape,
                                            )
                                            .clickable {
                                                closeTocSheet()
                                                val paraIdx = NovelPaginationEngine.resolveChapterParagraphIndex(
                                                    marker = marker,
                                                    rawLineToParagraphIndex = rawLineToParagraphIndex,
                                                    paragraphCount = paragraphCount,
                                                )
                                                onJumpToParagraph(paraIdx)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = marker.name,
                                            color = if (isActive) paperTheme.accent else paperTheme.text,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isActive) {
                                            Text(
                                                text = "当前",
                                                color = paperTheme.accent,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val curVolIdx = remember(indexedVolumes, currentVolumeId) {
                            indexedVolumes.indexOfFirst { (_, vid, _) -> vid == currentVolumeId }
                        }
                        LaunchedEffect(curVolIdx) {
                            if (curVolIdx >= 0) {
                                volListState.scrollToItem((curVolIdx - 2).coerceAtLeast(0))
                            }
                        }
                        if (indexedVolumes.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "没有匹配的分卷",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = paperTheme.text.copy(alpha = 0.72f),
                                )
                            }
                        } else {
                            LazyColumn(
                                state = volListState,
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(
                                    items = indexedVolumes,
                                    key = { _, (_, vid, _) -> vid },
                                    contentType = { _, _ -> "novel_toc_volume" },
                                ) { _, (_, vid, vname) ->
                                    val isCurrent = vid == currentVolumeId
                                    val shape = RoundedCornerShape(12.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .semantics(mergeDescendants = true) { selected = isCurrent }
                                            .clip(shape)
                                            .background(if (isCurrent) paperTheme.accent.copy(alpha = 0.16f) else paperTheme.card)
                                            .border(
                                                width = if (isCurrent) 1.dp else 0.5.dp,
                                                color = if (isCurrent) paperTheme.accent.copy(alpha = 0.6f) else paperTheme.text.copy(alpha = 0.08f),
                                                shape = shape,
                                            )
                                            .clickable {
                                                closeTocSheet()
                                                if (!isCurrent) {
                                                    onSelectVolume(vid, vname)
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = vname,
                                            color = if (isCurrent) paperTheme.accent else paperTheme.text,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (isCurrent) {
                                            Surface(shape = CircleShape, color = paperTheme.accent) {
                                                Text(
                                                    text = "当前",
                                                    color = onAccentColor,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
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
}

@Composable
internal fun NovelThemedBottomSheet(
    paperTheme: NovelPaperTheme,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmAdaptiveSheet(
        onDismissRequest = onDismissRequest,
        containerColor = paperTheme.bar.copy(alpha = 1f),
        contentColor = paperTheme.text,
        imePadding = true,
    ) {
        NovelPaperScope(paperTheme = paperTheme) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
internal fun NovelPaperScope(
    paperTheme: NovelPaperTheme,
    content: @Composable () -> Unit,
) {
    val base = MaterialTheme.colorScheme
    val isLight = paperTheme.background.luminance() > 0.5f
    val unselectedChipBg = if (isLight) {
        Color.Black.copy(alpha = 0.055f).compositeOver(paperTheme.card)
    } else {
        Color.White.copy(alpha = 0.09f).compositeOver(paperTheme.card)
    }
    val selectedChipBg = paperTheme.accent
        .copy(alpha = if (isLight) 0.15f else 0.30f)
        .compositeOver(paperTheme.card)
    val selectedChipFg = if (isLight) paperTheme.accent else paperTheme.text
    val paperScheme: ColorScheme = base.copy(
        primary = paperTheme.accent,
        onPrimary = if (paperTheme.accent.luminance() > 0.45f) Color(0xFF002F57) else Color.White,
        primaryContainer = selectedChipBg,
        onPrimaryContainer = selectedChipFg,
        secondaryContainer = selectedChipBg,
        onSecondaryContainer = selectedChipFg,
        surface = paperTheme.card,
        surfaceContainerLowest = paperTheme.card,
        surfaceContainerLow = paperTheme.card,
        surfaceContainer = paperTheme.card,
        surfaceContainerHigh = unselectedChipBg,
        surfaceContainerHighest = unselectedChipBg,
        surfaceVariant = if (isLight) {
            Color.Black.copy(alpha = 0.12f).compositeOver(paperTheme.card)
        } else {
            Color.White.copy(alpha = 0.16f).compositeOver(paperTheme.card)
        },
        onSurface = paperTheme.text,
        onSurfaceVariant = paperTheme.text.copy(alpha = 0.78f),
        background = paperTheme.background,
        onBackground = paperTheme.text,
        outline = paperTheme.text.copy(alpha = 0.3f),
        outlineVariant = paperTheme.text.copy(alpha = 0.14f),
    )
    val paperCmColors = rememberCmColors(paperScheme, !isLight)
    CompositionLocalProvider(
        LocalCmIsDark provides !isLight,
        LocalCmColors provides paperCmColors,
    ) {
        MaterialTheme(colorScheme = paperScheme, content = content)
    }
}

@Composable
internal fun NovelSettingsCard(
    paperTheme: NovelPaperTheme,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(paperTheme.card)
            .border(0.6.dp, paperTheme.text.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = paperTheme.accent,
        )
        content()
    }
}

@Composable
internal fun NovelSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    paperTheme: NovelPaperTheme,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = paperTheme.text)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = paperTheme.accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = paperTheme.accent,
                activeTrackColor = paperTheme.accent,
                inactiveTrackColor = paperTheme.text.copy(alpha = 0.16f),
            ),
        )
    }
}

@Composable
internal fun NovelDockButton(
    icon: ImageVector,
    label: String,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor.copy(alpha = 0.9f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            color = textColor.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

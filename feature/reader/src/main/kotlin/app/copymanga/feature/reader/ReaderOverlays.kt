package app.copymanga.feature.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.core.data.prefs.ColorFilterBlendMode
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.ZoomStartPosition
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.feature.reader.viewer.TapAction
import app.copymanga.feature.reader.viewer.TapNavigation

data class ReaderSettingsSnapshot(
    val comicModeOverride: Int,
    val effectiveMode: ReadingMode,
    val comicOrientOverride: Int,
    val effectiveOrientation: ReaderOrientation,
    val scaleType: ImageScaleType,
    val zoomStart: ZoomStartPosition,
    val landscapeZoom: Boolean,
    val doubleTapZoom: Boolean,
    val dualPageSplit: Boolean,
    val dualPageSplitInvert: Boolean,
    val dualPageRotate: Boolean,
    val dualPageRotateInvert: Boolean,
    val doublePages: Boolean,
    val shiftDoublePage: Boolean,
    val sidePadding: Int,
    val webtoonGaps: Boolean,
    val webtoonDisableZoomOut: Boolean,
    val autoScrollSpeed: Int,
    val tapZone: TapZoneLayout,
    val invertTapping: Boolean,
    val volumeKeys: Boolean,
    val volumeKeysInverted: Boolean,
    val cropBorders: Boolean,
    val keepScreenOn: Boolean,
    val cutoutShortEdges: Boolean,
    val showPageNumber: Boolean,
    val background: ReaderBackground,
    val customBrightness: Boolean,
    val customBrightnessValue: Int,
    val colorFilter: Boolean,
    val colorFilterValue: Int,
    val colorFilterBlendMode: ColorFilterBlendMode,
    val grayscale: Boolean,
    val invertedColors: Boolean,
)

/**
 * Renders the eye-care color filter + below-minimum-brightness dim scrim without intercepting touch.
 */
@Composable
fun ReaderVisualFilterOverlay(
    customBrightness: Boolean,
    customBrightnessValue: Int,
    colorFilter: Boolean,
    colorFilterValue: Int,
    blendMode: ColorFilterBlendMode,
) {
    val dimAlpha = if (customBrightness && customBrightnessValue < 0) {
        (-customBrightnessValue / 100f).coerceIn(0f, 0.78f)
    } else {
        0f
    }

    if (colorFilter) {
        val composeBlend = when (blendMode) {
            ColorFilterBlendMode.DEFAULT -> BlendMode.SrcOver
            ColorFilterBlendMode.MULTIPLY -> BlendMode.Multiply
            ColorFilterBlendMode.SCREEN -> BlendMode.Screen
            ColorFilterBlendMode.OVERLAY -> BlendMode.Overlay
            ColorFilterBlendMode.LIGHTEN -> BlendMode.Lighten
            ColorFilterBlendMode.DARKEN -> BlendMode.Darken
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = Color(colorFilterValue),
                size = size,
                blendMode = composeBlend,
            )
        }
    }

    if (dimAlpha > 0f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha)),
        )
    }
}

/**
 * Komikku-style tap zone visual guide overlay (briefly flashes colored prev/next/menu zones).
 */
@Composable
fun TapZoneGuideOverlay(
    visible: Boolean,
    layout: TapZoneLayout,
    invertHorizontal: Boolean,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 3
                val rows = 4
                val cellW = size.width / cols
                val cellH = size.height / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val nx = (c + 0.5f) / cols
                        val ny = (r + 0.5f) / rows
                        val action = TapNavigation.resolve(layout, nx, ny, invertHorizontal)
                        val fill = when (action) {
                            TapAction.PREV -> Color(0x663B82F6)
                            TapAction.NEXT -> Color(0x6622C55E)
                            TapAction.MENU -> Color(0x5564748B)
                        }
                        drawRect(
                            color = fill,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW, cellH),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCC0A0E13))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "点击热区：${layout.label}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ZoneLegendDot(Color(0xFF3B82F6), "上一页")
                    ZoneLegendDot(Color(0xFF64748B), "菜单")
                    ZoneLegendDot(Color(0xFF22C55E), "下一页")
                }
            }
        }
    }
}

@Composable
private fun ZoneLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * Long-press page action bottom sheet (Save to Gallery / Share Page).
 */
@Composable
fun PageActionSheet(
    chapterName: String,
    pageNumber: Int,
    pageInfo: String,
    onSaveToGallery: () -> Unit,
    onShareImage: () -> Unit,
    onReloadPage: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$chapterName · 第 $pageNumber 页",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (pageInfo.isNotBlank()) {
                    Text(
                        text = pageInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onSaveToGallery()
                    }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("保存到相册", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "保存高清原图至 Pictures/CopyManga",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onShareImage()
                    }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("分享此页图片", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "调用系统分享发送给好友或其他应用",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onReloadPage()
                    }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("重新加载本页", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "强制从当前画质线路重新拉取此页",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Komikku-style 3-tab Reader Settings Bottom Sheet:
 * Tab 0: Reading Mode (per-comic mode/orientation, scale, zoom start, dual-page, webtoon options)
 * Tab 1: General (tap zones, volume keys, crop borders, background incl. Auto, keep screen on)
 * Tab 2: Eye-Care & Filters (custom brightness -75..100, color filter presets, grayscale, invert)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderSettingsSheet(
    snapshot: ReaderSettingsSnapshot,
    onSetComicMode: (Int) -> Unit,
    onSetComicOrientation: (Int) -> Unit,
    onSetScaleType: (ImageScaleType) -> Unit,
    onSetZoomStart: (ZoomStartPosition) -> Unit,
    onToggleLandscapeZoom: (Boolean) -> Unit,
    onToggleDoubleTapZoom: (Boolean) -> Unit,
    onToggleDualPageSplit: (Boolean) -> Unit,
    onToggleDualPageSplitInvert: (Boolean) -> Unit,
    onToggleDualPageRotate: (Boolean) -> Unit,
    onToggleDualPageRotateInvert: (Boolean) -> Unit,
    onToggleDoublePages: (Boolean) -> Unit,
    onToggleShiftDoublePage: (Boolean) -> Unit,
    onSidePaddingChange: (Int) -> Unit,
    onToggleWebtoonGaps: (Boolean) -> Unit,
    onToggleWebtoonDisableZoomOut: (Boolean) -> Unit,
    onAutoScrollSpeedChange: (Int) -> Unit,
    onSelectTapZone: (TapZoneLayout) -> Unit,
    onPreviewTapZones: () -> Unit,
    onToggleInvertTapping: (Boolean) -> Unit,
    onToggleVolumeKeys: (Boolean) -> Unit,
    onToggleVolumeKeysInverted: (Boolean) -> Unit,
    onToggleCropBorders: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleCutoutShortEdges: (Boolean) -> Unit,
    onToggleShowPageNumber: (Boolean) -> Unit,
    onSelectBackground: (ReaderBackground) -> Unit,
    onToggleCustomBrightness: (Boolean) -> Unit,
    onCustomBrightnessChange: (Int) -> Unit,
    onToggleColorFilter: (Boolean) -> Unit,
    onColorFilterValueChange: (Int) -> Unit,
    onColorFilterBlendChange: (ColorFilterBlendMode) -> Unit,
    onToggleGrayscale: (Boolean) -> Unit,
    onToggleInvertedColors: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("阅读模式", "通用交互", "护眼滤镜")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        Text("本漫画阅读模式（独立记忆）", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = snapshot.comicModeOverride < 0,
                                onClick = { onSetComicMode(-1) },
                                label = { Text("跟随默认") },
                            )
                            ReadingMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = snapshot.comicModeOverride == mode.value,
                                    onClick = { onSetComicMode(mode.value) },
                                    label = { Text(mode.label.substringBefore("（")) },
                                )
                            }
                        }

                        Text("本漫画屏幕方向", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = snapshot.comicOrientOverride < 0,
                                onClick = { onSetComicOrientation(-1) },
                                label = { Text("跟随默认") },
                            )
                            ReaderOrientation.entries.forEach { o ->
                                FilterChip(
                                    selected = snapshot.comicOrientOverride == o.value,
                                    onClick = { onSetComicOrientation(o.value) },
                                    label = { Text(o.label) },
                                )
                            }
                        }

                        if (snapshot.effectiveMode == ReadingMode.WEBTOON) {
                            HorizontalDivider()
                            Text("条漫专属选项", style = MaterialTheme.typography.labelLarge)
                            Text("左右留白：${snapshot.sidePadding}%", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = snapshot.sidePadding.toFloat(),
                                onValueChange = { onSidePaddingChange(it.toInt()) },
                                valueRange = 0f..25f,
                                steps = 4,
                            )
                            Text(
                                text = if (snapshot.autoScrollSpeed == 0) "自动匀速滚动：关闭" else "自动匀速滚动：速度 ${snapshot.autoScrollSpeed}/10",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Slider(
                                value = snapshot.autoScrollSpeed.toFloat(),
                                onValueChange = { onAutoScrollSpeedChange(it.toInt()) },
                                valueRange = 0f..10f,
                                steps = 9,
                            )
                            SettingSwitchRow("页面间保留白隙（条漫间隙）", snapshot.webtoonGaps, onToggleWebtoonGaps)
                            SettingSwitchRow("禁止双指缩小至小于屏幕宽", snapshot.webtoonDisableZoomOut, onToggleWebtoonDisableZoomOut)
                            SettingSwitchRow("宽图自动拆分两半（日漫跨页）", snapshot.dualPageSplit, onToggleDualPageSplit)
                            if (snapshot.dualPageSplit) {
                                SettingSwitchRow("反转宽图拆分左右顺序", snapshot.dualPageSplitInvert, onToggleDualPageSplitInvert)
                            }
                        } else {
                            HorizontalDivider()
                            Text("翻页缩放模式", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ImageScaleType.entries.forEach { st ->
                                    FilterChip(
                                        selected = st == snapshot.scaleType,
                                        onClick = { onSetScaleType(st) },
                                        label = { Text(st.label) },
                                    )
                                }
                            }

                            Text("缩放起始对齐位置", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ZoomStartPosition.entries.forEach { zp ->
                                    FilterChip(
                                        selected = zp == snapshot.zoomStart,
                                        onClick = { onSetZoomStart(zp) },
                                        label = { Text(zp.label) },
                                    )
                                }
                            }

                            SettingSwitchRow("横屏/跨页宽图自动放大", snapshot.landscapeZoom, onToggleLandscapeZoom)
                            SettingSwitchRow("双击画面放大/还原", snapshot.doubleTapZoom, onToggleDoubleTapZoom)
                            SettingSwitchRow("双页并排显示（平板/横屏推荐）", snapshot.doublePages, onToggleDoublePages)
                            if (snapshot.doublePages) {
                                SettingSwitchRow("封面单页偏移（对齐日漫双页跨图）", snapshot.shiftDoublePage, onToggleShiftDoublePage)
                            }
                            SettingSwitchRow("宽图自动拆分双页", snapshot.dualPageSplit, onToggleDualPageSplit)
                            if (snapshot.dualPageSplit) {
                                SettingSwitchRow("反转宽图拆分顺序", snapshot.dualPageSplitInvert, onToggleDualPageSplitInvert)
                            }
                            SettingSwitchRow("宽图自动旋转 90° 铺满竖屏", snapshot.dualPageRotate, onToggleDualPageRotate)
                            if (snapshot.dualPageRotate) {
                                SettingSwitchRow("反向旋转 (-90°)", snapshot.dualPageRotateInvert, onToggleDualPageRotateInvert)
                            }
                        }
                    }

                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("点击翻页热区", style = MaterialTheme.typography.labelLarge)
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onPreviewTapZones()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("预览热区", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TapZoneLayout.entries.forEach { tz ->
                                FilterChip(
                                    selected = tz == snapshot.tapZone,
                                    onClick = { onSelectTapZone(tz) },
                                    label = { Text(tz.label) },
                                )
                            }
                        }
                        SettingSwitchRow("反转左右点击翻页方向", snapshot.invertTapping, onToggleInvertTapping)

                        HorizontalDivider()
                        Text("阅读背景色", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReaderBackground.entries.forEach { bg ->
                                FilterChip(
                                    selected = bg == snapshot.background,
                                    onClick = { onSelectBackground(bg) },
                                    label = { Text(bg.label) },
                                )
                            }
                        }

                        HorizontalDivider()
                        SettingSwitchRow("自动裁切页面白边", snapshot.cropBorders, onToggleCropBorders)
                        SettingSwitchRow("音量键翻页", snapshot.volumeKeys, onToggleVolumeKeys)
                        if (snapshot.volumeKeys) {
                            SettingSwitchRow("反转音量键上下方向", snapshot.volumeKeysInverted, onToggleVolumeKeysInverted)
                        }
                        SettingSwitchRow("阅读时保持屏幕常亮", snapshot.keepScreenOn, onToggleKeepScreenOn)
                        SettingSwitchRow("延伸绘制至刘海/挖孔区域", snapshot.cutoutShortEdges, onToggleCutoutShortEdges)
                        SettingSwitchRow("底部常驻页码胶囊", snapshot.showPageNumber, onToggleShowPageNumber)
                    }

                    2 -> {
                        SettingSwitchRow("自定义亮度（负值启用深夜暗色遮罩）", snapshot.customBrightness, onToggleCustomBrightness)
                        if (snapshot.customBrightness) {
                            Text(
                                text = when {
                                    snapshot.customBrightnessValue < 0 -> "极暗遮罩：${snapshot.customBrightnessValue}%（低于系统最低亮度）"
                                    snapshot.customBrightnessValue == 0 -> "系统最低亮度 (0%)"
                                    else -> "屏幕亮度：+${snapshot.customBrightnessValue}%"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Slider(
                                value = snapshot.customBrightnessValue.toFloat(),
                                onValueChange = { onCustomBrightnessChange(it.toInt()) },
                                valueRange = -75f..100f,
                            )
                        }

                        HorizontalDivider()
                        SettingSwitchRow("启用护眼色彩滤镜", snapshot.colorFilter, onToggleColorFilter)
                        if (snapshot.colorFilter) {
                            Text("快捷护眼色板", style = MaterialTheme.typography.labelLarge)
                            val presets = listOf(
                                "暖黄护眼" to 0x33FFAE42,
                                "柔和羊皮" to 0x2EE8D5A7,
                                "夜间暗红" to 0x38C62828,
                                "微蓝清爽" to 0x264FC3F7,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                presets.forEach { (label, argb) ->
                                    FilterChip(
                                        selected = snapshot.colorFilterValue == argb,
                                        onClick = { onColorFilterValueChange(argb) },
                                        label = { Text(label) },
                                    )
                                }
                            }

                            Text("滤镜混合模式", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ColorFilterBlendMode.entries.forEach { bm ->
                                    FilterChip(
                                        selected = bm == snapshot.colorFilterBlendMode,
                                        onClick = { onColorFilterBlendChange(bm) },
                                        label = { Text(bm.label) },
                                    )
                                }
                            }
                        }

                        HorizontalDivider()
                        SettingSwitchRow("灰阶黑白模式（GPU 硬件加速）", snapshot.grayscale, onToggleGrayscale)
                        SettingSwitchRow("反色模式（暗夜阅读彩漫/白底漫）", snapshot.invertedColors, onToggleInvertedColors)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderHotQualityDialog(
    prefs: CopyMangaPreferences,
    onDismiss: () -> Unit,
    onApplied: () -> Unit,
) {
    var selectedQuality by remember { mutableStateOf(prefs.imageQuality().get()) }
    var useWebp by remember { mutableStateOf(prefs.useWebp().get()) }
    var region by remember { mutableStateOf(prefs.region().get()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("画质与线路（即时生效）", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("图片清晰度", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CopyMangaConstants.IMAGE_QUALITIES.forEach { q ->
                        FilterChip(
                            selected = selectedQuality == q,
                            onClick = { selectedQuality = q },
                            label = { Text(if (q == "raw") "原图" else "${q}px") },
                        )
                    }
                }
                Text("图片格式", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = useWebp, onClick = { useWebp = true }, label = { Text("WebP (省流)") })
                    FilterChip(selected = !useWebp, onClick = { useWebp = false }, label = { Text("JPG") })
                }
                Text("网络区域", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = region == "0", onClick = { region = "0" }, label = { Text("海外加速") })
                    FilterChip(selected = region == "1", onClick = { region = "1" }, label = { Text("大陆直连") })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    prefs.imageQuality().set(selectedQuality)
                    prefs.useWebp().set(useWebp)
                    prefs.region().set(region)
                    onApplied()
                    onDismiss()
                },
            ) {
                Text("立即重载本话")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
fun ChapterRoastSheet(
    chapterName: String,
    roasts: List<RoastItemDto>,
    total: Int,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSend: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(480.dp)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "章节吐槽 · $chapterName ($total)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            HorizontalDivider()
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isLoading && roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    error != null && roasts.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(error)
                            TextButton(onClick = onRetry) { Text("重试") }
                        }
                    }
                    roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("还没有吐槽，来抢沙发吧！", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(roasts, key = { it.id }) { item ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = item.userName.ifBlank { "匿名读者" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = item.createAt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = item.comment,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("发一条本话吐槽...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onSend(input) { input = "" } },
                    enabled = input.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "发送")
                }
            }
        }
    }
}

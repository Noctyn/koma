package app.copymanga.feature.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.core.data.prefs.ColorFilterBlendMode
import app.copymanga.core.data.prefs.DoublePageMode
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.TappingInvertMode
import app.copymanga.core.data.prefs.ZoomStartPosition
import app.copymanga.core.design.CmAdaptiveFormSheet
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmCommentComposerBar
import app.copymanga.core.design.CmFormSection
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.CmSwitchRow
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.feature.reader.viewer.TapAction
import app.copymanga.feature.reader.viewer.TapNavigation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun DarkReaderBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmAdaptiveSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        imePadding = true,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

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
    val doublePageMode: DoublePageMode,
    val shiftDoublePage: Boolean,
    val sidePadding: Int,
    val webtoonGaps: Boolean,
    val webtoonDisableZoomOut: Boolean,
    val autoScrollSpeed: Int,
    val tapZone: TapZoneLayout,
    val tappingInvertMode: TappingInvertMode,
    val navigateToPan: Boolean,
    val volumeKeys: Boolean,
    val volumeKeysInverted: Boolean,
    val cropBorders: Boolean,
    val cropBordersWebtoon: Boolean,
    val dualPageSplitWebtoon: Boolean,
    val dualPageRotateWebtoon: Boolean,
    val keepScreenOn: Boolean,
    val cutoutShortEdges: Boolean,
    val showPageNumber: Boolean,
    val showChapterEndComments: Boolean = true,
    val background: ReaderBackground,
    val customBrightness: Boolean,
    val customBrightnessValue: Int,
    val colorFilter: Boolean,
    val colorFilterValue: Int,
    val colorFilterBlendMode: ColorFilterBlendMode,
    val grayscale: Boolean,
    val invertedColors: Boolean,
)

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

@Composable
fun TapZoneGuideOverlay(
    visible: Boolean,
    layout: TapZoneLayout,
    invertHorizontal: Boolean,
    invertVertical: Boolean = false,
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
                        val action = TapNavigation.resolve(layout, nx, ny, invertHorizontal, invertVertical)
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
                    .clip(RoundedCornerShape(CmRadius.lg))
                    .background(Color(0xE610161D))
                    .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(CmRadius.lg))
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "点击热区 · ${layout.label}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ZoneLegendDot(Color(0xFF3B82F6), "上一页")
                    ZoneLegendDot(Color(0xFF94A3B8), "菜单")
                    ZoneLegendDot(Color(0xFF22C55E), "下一页")
                }
            }
        }
    }
}

@Composable
private fun ZoneLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun PageActionSheet(
    chapterName: String,
    pageNumber: Int,
    pageInfo: String,
    onSaveToGallery: () -> Unit,
    onShareImage: () -> Unit,
    onReloadPage: () -> Unit,
    onDismiss: () -> Unit,
    isBusy: Boolean = false,
) {
    CmAdaptiveSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CmSpace.lg)
                .padding(bottom = CmSpace.lg),
            verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
        ) {
            Text(
                text = "$chapterName · 第 $pageNumber 页",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (pageInfo.isNotBlank()) {
                Text(
                    text = pageInfo,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PageActionRow(
                icon = Icons.Rounded.Download,
                title = "保存到相册",
                subtitle = "保存高清原图至 Pictures/CopyManga",
                isLoading = isBusy,
                enabled = !isBusy,
                onClick = {
                    onSaveToGallery()
                    onDismiss()
                },
            )
            PageActionRow(
                icon = Icons.Rounded.Share,
                title = "分享此页图片",
                subtitle = "调用系统分享发送给好友或其他应用",
                isLoading = isBusy,
                enabled = !isBusy,
                onClick = {
                    onShareImage()
                    onDismiss()
                },
            )
            PageActionRow(
                icon = Icons.Rounded.Refresh,
                title = "重新加载本页",
                subtitle = "强制从当前画质线路重新拉取此页",
                isLoading = false,
                enabled = !isBusy,
                onClick = {
                    onReloadPage()
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun PageActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(CmRadius.md)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .cmPressable(enabled = enabled, pressedScale = 0.98f, onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = CmSpace.sm, vertical = CmSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmSpace.sm),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(CmRadius.xs))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        ) {
            if (isLoading) {
                CmLoading(size = 20.dp)
            } else {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderSettingsSheet(
    snapshot: ReaderSettingsSnapshot,
    initialTab: Int = 0,
    onSetComicMode: (Int) -> Unit,
    onSetComicOrientation: (Int) -> Unit,
    onSetScaleType: (ImageScaleType) -> Unit,
    onSetZoomStart: (ZoomStartPosition) -> Unit,
    onToggleLandscapeZoom: (Boolean) -> Unit,
    onToggleDoubleTapZoom: (Boolean) -> Unit,
    onToggleDualPageSplit: (Boolean) -> Unit,
    onToggleDualPageSplitWebtoon: (Boolean) -> Unit,
    onToggleDualPageSplitInvert: (Boolean) -> Unit,
    onToggleDualPageRotate: (Boolean) -> Unit,
    onToggleDualPageRotateWebtoon: (Boolean) -> Unit,
    onToggleDualPageRotateInvert: (Boolean) -> Unit,
    onSelectDoublePageMode: (DoublePageMode) -> Unit,
    onToggleShiftDoublePage: (Boolean) -> Unit,
    onSidePaddingChange: (Int) -> Unit,
    onToggleWebtoonGaps: (Boolean) -> Unit,
    onToggleWebtoonDisableZoomOut: (Boolean) -> Unit,
    onAutoScrollSpeedChange: (Int) -> Unit,
    onSelectTapZone: (TapZoneLayout) -> Unit,
    onPreviewTapZones: () -> Unit,
    onSelectTappingInvertMode: (TappingInvertMode) -> Unit,
    onToggleNavigateToPan: (Boolean) -> Unit,
    onToggleVolumeKeys: (Boolean) -> Unit,
    onToggleVolumeKeysInverted: (Boolean) -> Unit,
    onToggleCropBorders: (Boolean) -> Unit,
    onToggleCropBordersWebtoon: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleCutoutShortEdges: (Boolean) -> Unit,
    onToggleShowPageNumber: (Boolean) -> Unit,
    onToggleChapterEndComments: (Boolean) -> Unit = {},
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
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabTitles = listOf("阅读模式", "通用交互", "护眼滤镜")
    val reducedMotion = LocalCmReducedMotion.current
    val animMs = if (reducedMotion) 1 else 180
    val windowLayout = LocalCmWindowLayout.current
    val maxSheetBody = (windowLayout.heightDp * 0.64f).coerceIn(200.dp, 640.dp)
    val scope = rememberCoroutineScope()

    CmAdaptiveSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        imePadding = true,
    ) {
        val closeSheet = LocalCmSheetClose.current
        val isSideSheet = windowLayout.useSideSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isSideSheet) {
                        Modifier.fillMaxHeight()
                    } else {
                        Modifier.heightIn(max = (windowLayout.heightDp * 0.84f).coerceIn(300.dp, 840.dp))
                    },
                ),
        ) {
            CmSegmentedTabs(
                tabs = tabTitles,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(animMs)) { full -> direction * full / 10 } + fadeIn(tween(animMs))) togetherWith
                        (slideOutHorizontally(tween(animMs)) { full -> -direction * full / 10 } + fadeOut(tween(animMs)))
                },
                label = "readerSettingsTabContent",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = isSideSheet),
            ) { tabIdx ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isSideSheet) {
                                Modifier.fillMaxHeight()
                            } else {
                                Modifier.heightIn(max = maxSheetBody)
                            },
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = CmSpace.md,
                            end = CmSpace.md,
                            top = CmSpace.xs,
                            bottom = CmSpace.md,
                        ),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                ) {
                    when (tabIdx) {
                        0 -> {
                            SettingsSectionCard(title = "本漫画专属（独立记忆）") {
                                Text("阅读模式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    CmChip(
                                        label = "跟随默认",
                                        selected = snapshot.comicModeOverride < 0,
                                        onClick = { onSetComicMode(-1) },
                                    )
                                    ReadingMode.entries.forEach { mode ->
                                        CmChip(
                                            label = mode.label.substringBefore("（"),
                                            selected = snapshot.comicModeOverride == mode.value,
                                            onClick = { onSetComicMode(mode.value) },
                                        )
                                    }
                                }
                                Text("屏幕方向", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    CmChip(
                                        label = "跟随默认",
                                        selected = snapshot.comicOrientOverride < 0,
                                        onClick = { onSetComicOrientation(-1) },
                                    )
                                    ReaderOrientation.entries.forEach { o ->
                                        CmChip(
                                            label = o.label,
                                            selected = snapshot.comicOrientOverride == o.value,
                                            onClick = { onSetComicOrientation(o.value) },
                                        )
                                    }
                                }
                            }

                            if (snapshot.effectiveMode == ReadingMode.WEBTOON) {
                                SettingsSectionCard(title = "条漫版面与滚动") {
                                    SliderLabelRow("左右留白", "${snapshot.sidePadding}%")
                                    Slider(
                                        value = snapshot.sidePadding.toFloat(),
                                        onValueChange = { onSidePaddingChange(it.toInt()) },
                                        valueRange = 0f..25f,
                                        steps = 4,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    )
                                    SliderLabelRow(
                                        "自动匀速滚动",
                                        if (snapshot.autoScrollSpeed == 0) "关闭" else "速度 ${snapshot.autoScrollSpeed}/10",
                                    )
                                    Slider(
                                        value = snapshot.autoScrollSpeed.toFloat(),
                                        onValueChange = { onAutoScrollSpeedChange(it.toInt()) },
                                        valueRange = 0f..10f,
                                        steps = 9,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    )
                                    SettingSwitchRow("页面间保留白隙（条漫间隙）", snapshot.webtoonGaps, onToggleWebtoonGaps)
                                    SettingSwitchRow("禁止双指缩小至小于屏幕宽", snapshot.webtoonDisableZoomOut, onToggleWebtoonDisableZoomOut)
                                }
                                SettingsSectionCard(title = "条漫裁边与宽图处理") {
                                    SettingSwitchRow("自动裁切页面白边（仅条漫）", snapshot.cropBordersWebtoon, onToggleCropBordersWebtoon)
                                    SettingSwitchRow("宽图自动拆分两半（仅条漫）", snapshot.dualPageSplitWebtoon, onToggleDualPageSplitWebtoon)
                                    AnimatedVisibility(visible = snapshot.dualPageSplitWebtoon) {
                                        SettingSwitchRow("反转宽图拆分左右顺序", snapshot.dualPageSplitInvert, onToggleDualPageSplitInvert)
                                    }
                                    SettingSwitchRow("宽图自动旋转 90°（仅条漫）", snapshot.dualPageRotateWebtoon, onToggleDualPageRotateWebtoon)
                                    AnimatedVisibility(visible = snapshot.dualPageRotateWebtoon) {
                                        SettingSwitchRow("反向旋转 (-90°)", snapshot.dualPageRotateInvert, onToggleDualPageRotateInvert)
                                    }
                                }
                            } else {
                                SettingsSectionCard(title = "缩放与对齐") {
                                    Text("适应模式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        ImageScaleType.entries.forEach { st ->
                                            CmChip(
                                                label = st.label,
                                                selected = st == snapshot.scaleType,
                                                onClick = { onSetScaleType(st) },
                                            )
                                        }
                                    }
                                    Text("缩放起始位置", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        ZoomStartPosition.entries.forEach { zp ->
                                            CmChip(
                                                label = zp.label,
                                                selected = zp == snapshot.zoomStart,
                                                onClick = { onSetZoomStart(zp) },
                                            )
                                        }
                                    }
                                    SettingSwitchRow("横屏/跨页宽图自动放大", snapshot.landscapeZoom, onToggleLandscapeZoom)
                                    SettingSwitchRow("双击画面放大/还原", snapshot.doubleTapZoom, onToggleDoubleTapZoom)
                                }
                                SettingsSectionCard(title = "双页与宽图") {
                                    Text(
                                        text = "双页并排显示",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        DoublePageMode.entries.forEach { mode ->
                                            CmChip(
                                                label = mode.label,
                                                selected = mode == snapshot.doublePageMode,
                                                onClick = { onSelectDoublePageMode(mode) },
                                            )
                                        }
                                    }
                                    AnimatedVisibility(visible = snapshot.doublePageMode != DoublePageMode.OFF) {
                                        SettingSwitchRow("位移一页（错开奇偶配对，对齐书页中缝）", snapshot.shiftDoublePage, onToggleShiftDoublePage)
                                    }
                                    SettingSwitchRow("宽图自动拆分双页（动态插页）", snapshot.dualPageSplit, onToggleDualPageSplit)
                                    AnimatedVisibility(visible = snapshot.dualPageSplit) {
                                        SettingSwitchRow("反转宽图拆分顺序", snapshot.dualPageSplitInvert, onToggleDualPageSplitInvert)
                                    }
                                    SettingSwitchRow("宽图自动旋转 90° 铺满竖屏", snapshot.dualPageRotate, onToggleDualPageRotate)
                                    AnimatedVisibility(visible = snapshot.dualPageRotate) {
                                        SettingSwitchRow("反向旋转 (-90°)", snapshot.dualPageRotateInvert, onToggleDualPageRotateInvert)
                                    }
                                }
                            }
                        }

                        1 -> {
                            SettingsSectionCard(
                                title = "点击翻页热区",
                                headerAction = {
                                    TextButton(
                                        onClick = {
                                            closeSheet()
                                            scope.launch {
                                                delay(if (reducedMotion) 90L else 280L)
                                                onPreviewTapZones()
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("预览热区", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                },
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    TapZoneLayout.entries.forEach { tz ->
                                        CmChip(
                                            label = tz.label,
                                            selected = tz == snapshot.tapZone,
                                            onClick = { onSelectTapZone(tz) },
                                        )
                                    }
                                }
                                Text("反转点击热区", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    TappingInvertMode.entries.forEach { inv ->
                                        CmChip(
                                            label = inv.label,
                                            selected = inv == snapshot.tappingInvertMode,
                                            onClick = { onSelectTappingInvertMode(inv) },
                                        )
                                    }
                                }
                                SettingSwitchRow("放大时点击优先平移画面", snapshot.navigateToPan, onToggleNavigateToPan)
                            }

                            SettingsSectionCard(title = "阅读背景色") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ReaderBackground.entries.forEach { bg ->
                                        BackgroundSwatchTile(
                                            background = bg,
                                            selected = bg == snapshot.background,
                                            onClick = { onSelectBackground(bg) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            SettingsSectionCard(title = "显示与硬件按键") {
                                SettingSwitchRow("自动裁切页面白边（翻页模式）", snapshot.cropBorders, onToggleCropBorders)
                                SettingSwitchRow("音量键翻页", snapshot.volumeKeys, onToggleVolumeKeys)
                                AnimatedVisibility(visible = snapshot.volumeKeys) {
                                    SettingSwitchRow("反转音量键上下方向", snapshot.volumeKeysInverted, onToggleVolumeKeysInverted)
                                }
                                SettingSwitchRow("阅读时保持屏幕常亮", snapshot.keepScreenOn, onToggleKeepScreenOn)
                                SettingSwitchRow("延伸绘制至刘海/挖孔区域", snapshot.cutoutShortEdges, onToggleCutoutShortEdges)
                                SettingSwitchRow("底部常驻页码胶囊", snapshot.showPageNumber, onToggleShowPageNumber)
                                SettingSwitchRow("章末显示本话评论", snapshot.showChapterEndComments, onToggleChapterEndComments)
                            }
                        }

                        2 -> {
                            SettingsSectionCard(title = "自定义亮度与极暗遮罩") {
                                SettingSwitchRow("启用自定义亮度", snapshot.customBrightness, onToggleCustomBrightness)
                                AnimatedVisibility(visible = snapshot.customBrightness) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        SliderLabelRow(
                                            label = if (snapshot.customBrightnessValue < 0) "深夜极暗遮罩" else "屏幕亮度",
                                            valueText = when {
                                                snapshot.customBrightnessValue < 0 -> "${snapshot.customBrightnessValue}%"
                                                snapshot.customBrightnessValue == 0 -> "最低"
                                                else -> "+${snapshot.customBrightnessValue}%"
                                            },
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Brightness4,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Slider(
                                                value = snapshot.customBrightnessValue.toFloat(),
                                                onValueChange = { onCustomBrightnessChange(it.toInt()) },
                                                valueRange = -75f..100f,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = MaterialTheme.colorScheme.primary,
                                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                                                ),
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                Icons.Rounded.Brightness7,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            SettingsSectionCard(title = "护眼色彩滤镜") {
                                SettingSwitchRow("启用色彩滤镜", snapshot.colorFilter, onToggleColorFilter)
                                AnimatedVisibility(visible = snapshot.colorFilter) {
                                    Column(verticalArrangement = Arrangement.spacedBy(CmSpace.xs)) {
                                        val presets = listOf(
                                            Triple("暖黄护眼", 0x33FFAE42, Color(0xFFFFAE42)),
                                            Triple("柔和羊皮", 0x2EE8D5A7, Color(0xFFE8D5A7)),
                                            Triple("夜间暗红", 0x38C62828, Color(0xFFE55353)),
                                            Triple("微蓝清爽", 0x264FC3F7, Color(0xFF4FC3F7)),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            presets.forEach { (label, argb, previewColor) ->
                                                ColorFilterSwatch(
                                                    label = label,
                                                    swatchColor = previewColor,
                                                    selected = snapshot.colorFilterValue == argb,
                                                    onClick = { onColorFilterValueChange(argb) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                        Text("混合模式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            ColorFilterBlendMode.entries.forEach { bm ->
                                                CmChip(
                                                    label = bm.label,
                                                    selected = bm == snapshot.colorFilterBlendMode,
                                                    onClick = { onColorFilterBlendChange(bm) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            SettingsSectionCard(title = "GPU 硬件色彩变换") {
                                SettingSwitchRow("灰阶黑白模式", snapshot.grayscale, onToggleGrayscale)
                                SettingSwitchRow("反色模式（暗夜看白底漫）", snapshot.invertedColors, onToggleInvertedColors)
                            }
                        }
                    }
                    Spacer(Modifier.height(CmSpace.sm))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmSurfaceCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(CmRadius.md),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(CmSpace.sm),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
                headerAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun BackgroundSwatchTile(
    background: ReaderBackground,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CmRadius.sm)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else cardBorderColor()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .heightIn(min = 64.dp)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clip(shape)
            .cmPressable(pressedScale = 0.97f, onClick = onClick)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            )
            .border(if (selected) 1.25.dp else 0.5.dp, borderColor, shape)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .then(
                    when (background) {
                        ReaderBackground.BLACK -> Modifier.background(Color.Black)
                        ReaderBackground.DARK_GRAY -> Modifier.background(Color(0xFF202730))
                        ReaderBackground.WHITE -> Modifier.background(Color(0xFFF5F7FA))
                        ReaderBackground.AUTO -> Modifier.background(
                            Brush.sweepGradient(listOf(Color(0xFF0A6CFF), Color(0xFF5ED6EA), Color(0xFFFF9A7E), Color(0xFF0A6CFF))),
                        )
                    },
                )
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        ) {
            if (background == ReaderBackground.AUTO) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            } else if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (background == ReaderBackground.WHITE) Color.Black else Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = background.label.removePrefix("智能"),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun ColorFilterSwatch(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CmRadius.sm)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else cardBorderColor()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .heightIn(min = 64.dp)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .clip(shape)
            .cmPressable(pressedScale = 0.97f, onClick = onClick)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            )
            .border(if (selected) 1.25.dp else 0.5.dp, borderColor, shape)
            .padding(vertical = 9.dp, horizontal = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (swatchColor.luminance() > 0.45f) Color.Black else Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SliderLabelRow(label: String, valueText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    CmSwitchRow(
        title = label,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.fillMaxWidth(),
    )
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

    CmAdaptiveFormSheet(
        title = "画质与线路（即时重载）",
        subtitle = "设置后应用并立即按新画质重新加载本话",
        confirmText = "应用并立即重载本话",
        onConfirm = {
            prefs.imageQuality().set(selectedQuality)
            prefs.useWebp().set(useWebp)
            prefs.region().set(region)
            onApplied()
        },
        onDismiss = onDismiss,
    ) {
        CmFormSection(title = "图片清晰度") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                CopyMangaConstants.IMAGE_QUALITIES.forEach { q ->
                    CmChip(
                        label = if (q == "raw") "原图" else "${q}px",
                        selected = selectedQuality == q,
                        onClick = { selectedQuality = q },
                    )
                }
            }
        }
        CmFormSection(title = "图片格式") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmChip(label = "WebP（省流）", selected = useWebp, onClick = { useWebp = true })
                CmChip(label = "JPG", selected = !useWebp, onClick = { useWebp = false })
            }
        }
        CmFormSection(title = "网络区域") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CmChip(label = "海外加速", selected = region == "0", onClick = { region = "0" })
                CmChip(label = "大陆直连", selected = region == "1", onClick = { region = "1" })
            }
        }
    }
}

@Composable
fun ChapterRoastSheet(
    chapterName: String,
    roasts: List<RoastItemDto>,
    total: Int,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    isSubmitting: Boolean = false,
    isLoggedIn: Boolean = true,
    onSubmit: (String, (Boolean, String) -> Unit) -> Unit,
    hasMore: Boolean = false,
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    autoFocusInput: Boolean = false,
) {
    var input by remember { mutableStateOf("") }
    val composerFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var banner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val reducedMotion = LocalCmReducedMotion.current
    val windowLayout = LocalCmWindowLayout.current
    val maxHeight = (windowLayout.heightDp * 0.84f).coerceIn(300.dp, 820.dp)

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(2800L)
            banner = null
        }
    }

    LaunchedEffect(autoFocusInput, isLoggedIn) {
        if (autoFocusInput && isLoggedIn) {
            delay(280L)
            runCatching { composerFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    CmAdaptiveSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        imePadding = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CmSpace.lg, vertical = CmSpace.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmSpace.xs),
            ) {
                Text(
                    text = "章节吐槽",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "$total",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = chapterName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = CmSpace.lg),
            )
            Spacer(Modifier.height(CmSpace.xs))
            HorizontalDivider(color = cardBorderColor())

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    isLoading && roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CmLoading(size = 36.dp)
                        }
                    }
                    error != null && roasts.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(CmSpace.md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(error, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("重试", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("还没有吐槽，来抢沙发吧！", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(CmSpace.md),
                            verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = roasts,
                                key = { _, item -> item.id },
                                contentType = { _, _ -> "reader_roast_row" },
                            ) { _, item ->
                                CmSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(CmRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            cmItemFadeSpec(reducedMotion),
                                            cmItemPlacementSpec(reducedMotion),
                                            cmItemFadeSpec(reducedMotion),
                                        ),
                                ) {
                                    RoastCommentRow(item = item, modifier = Modifier.padding(CmSpace.sm))
                                }
                            }
                            if (hasMore || isLoadingMore) {
                            item(key = "roast_load_more_footer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = CmSpace.xs),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isLoadingMore) {
                                        CmLoading(size = 24.dp)
                                    } else {
                                        TextButton(
                                            onClick = onLoadMore,
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                text = if (!error.isNullOrBlank()) "加载失败 · 点击重试" else "加载更多（已显示 ${roasts.size} / $total）",
                                                color = MaterialTheme.colorScheme.primary,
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

            AnimatedVisibility(
                visible = banner != null,
                enter = expandVertically(tween(140)) + fadeIn(),
                exit = shrinkVertically(tween(140)) + fadeOut(),
            ) {
                val (ok, msg) = banner ?: (true to "")
                Surface(
                    color = if (ok) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (ok) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CmSpace.md, vertical = 4.dp),
                    shape = RoundedCornerShape(CmRadius.xs),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = CmSpace.sm, vertical = 8.dp),
                    )
                }
            }

            CmCommentComposerBar(
                value = input,
                onValueChange = { if (it.length <= 500) input = it },
                onSubmit = {
                    if (isSubmitting) return@CmCommentComposerBar
                    onSubmit(input) { ok, msg ->
                        banner = ok to msg
                        if (ok) input = ""
                    }
                },
                placeholder = if (isLoggedIn) "发一条本话吐槽…" else "登录后可发表吐槽…",
                enabled = isLoggedIn,
                maxLength = 500,
                maxLines = 3,
                isSubmitting = isSubmitting,
                hintBanner = if (!isLoggedIn) "登录后可发表本话吐槽" else null,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusRequester = composerFocusRequester,
            )
        }
    }
}

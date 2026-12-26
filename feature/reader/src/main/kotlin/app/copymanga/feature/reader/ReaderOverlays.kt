package app.copymanga.feature.reader

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import app.copymanga.core.data.prefs.ColorFilterBlendMode
import app.copymanga.core.data.prefs.DoublePageMode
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

private val ReaderSheetBg = Color(0xFF10161D)
private val ReaderCardBg = Color(0xFF18212C)
private val ReaderChipBg = Color(0xFF212D3B)
private val ReaderCardBorder = Color.White.copy(alpha = 0.08f)

@Composable
internal fun DarkReaderBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val widthDp = with(density) { containerSize.width.toDp() }
    val heightDp = with(density) { containerSize.height.toDp() }
    val useSideSheet = widthDp >= 600.dp && heightDp >= 480.dp

    if (useSideSheet) {
        val panelWidth = if (widthDp >= 840.dp) 412.dp else 360.dp
        val panelShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val view = LocalView.current
            SideEffect {
                val dialogWindow = (view.parent as? DialogWindowProvider)?.window
                if (dialogWindow != null) {
                    @Suppress("DEPRECATION")
                    dialogWindow.navigationBarColor = AndroidColor.TRANSPARENT
                    @Suppress("DEPRECATION")
                    dialogWindow.statusBarColor = AndroidColor.TRANSPARENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        dialogWindow.isNavigationBarContrastEnforced = false
                    }
                    val insetsController = WindowCompat.getInsetsController(dialogWindow, view)
                    insetsController.isAppearanceLightNavigationBars = false
                    insetsController.isAppearanceLightStatusBars = false
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest,
                    ),
            ) {
                Surface(
                    shape = panelShape,
                    color = ReaderSheetBg,
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(panelWidth)
                        .fillMaxHeight()
                        .border(0.75.dp, ReaderCardBorder, panelShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(top = 12.dp),
                        content = content,
                    )
                }
            }
        }
        return
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = ReaderSheetBg,
        contentColor = Color.White,
    ) {
        val view = LocalView.current
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                @Suppress("DEPRECATION")
                dialogWindow.navigationBarColor = AndroidColor.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    dialogWindow.isNavigationBarContrastEnforced = false
                }
                val insetsController = WindowCompat.getInsetsController(dialogWindow, view)
                insetsController.isAppearanceLightNavigationBars = false
                insetsController.isAppearanceLightStatusBars = false
            }
        }
        content()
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
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xDD0B1118))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "点击热区 · ${layout.label}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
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
        Text(label, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.labelMedium)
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
) {
    DarkReaderBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$chapterName · 第 $pageNumber 页",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                if (pageInfo.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = ReaderChipBg,
                    ) {
                        Text(
                            text = pageInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PageActionRow(
                    icon = Icons.Rounded.Download,
                    tint = MaterialTheme.colorScheme.primary,
                    title = "保存到相册",
                    subtitle = "保存高清原图至 Pictures/CopyManga",
                    onClick = {
                        onDismiss()
                        onSaveToGallery()
                    },
                )
                PageActionRow(
                    icon = Icons.Rounded.Share,
                    tint = Color(0xFF5ED6EA),
                    title = "分享此页图片",
                    subtitle = "调用系统分享发送给好友或其他应用",
                    onClick = {
                        onDismiss()
                        onShareImage()
                    },
                )
                PageActionRow(
                    icon = Icons.Rounded.Refresh,
                    tint = Color(0xFFFF9A7E),
                    title = "重新加载本页",
                    subtitle = "强制从当前画质线路重新拉取此页",
                    onClick = {
                        onDismiss()
                        onReloadPage()
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PageActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ReaderCardBg)
            .border(0.5.dp, ReaderCardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.16f)),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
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
    onToggleDualPageSplitInvert: (Boolean) -> Unit,
    onToggleDualPageRotate: (Boolean) -> Unit,
    onToggleDualPageRotateInvert: (Boolean) -> Unit,
    onSelectDoublePageMode: (DoublePageMode) -> Unit,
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
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabTitles = listOf("阅读模式", "通用交互", "护眼滤镜")

    DarkReaderBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Segmented Pill Tab Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .background(ReaderCardBg)
                    .border(0.5.dp, ReaderCardBorder, CircleShape)
                    .padding(4.dp),
            ) {
                tabTitles.forEachIndexed { idx, title ->
                    val selected = selectedTab == idx
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        label = "readerTabBg",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.72f),
                        label = "readerTabFg",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 9.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = fg,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(470.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        SettingsSectionCard(title = "本漫画专属（独立记忆）") {
                            Text("阅读模式", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ReaderPillChip(
                                    label = "跟随默认",
                                    selected = snapshot.comicModeOverride < 0,
                                    onClick = { onSetComicMode(-1) },
                                )
                                ReadingMode.entries.forEach { mode ->
                                    ReaderPillChip(
                                        label = mode.label.substringBefore("（"),
                                        selected = snapshot.comicModeOverride == mode.value,
                                        onClick = { onSetComicMode(mode.value) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("屏幕方向", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReaderPillChip(
                                    label = "跟随默认",
                                    selected = snapshot.comicOrientOverride < 0,
                                    onClick = { onSetComicOrientation(-1) },
                                )
                                ReaderOrientation.entries.forEach { o ->
                                    ReaderPillChip(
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
                                )
                                SettingSwitchRow("页面间保留白隙（条漫间隙）", snapshot.webtoonGaps, onToggleWebtoonGaps)
                                SettingSwitchRow("禁止双指缩小至小于屏幕宽", snapshot.webtoonDisableZoomOut, onToggleWebtoonDisableZoomOut)
                            }
                            SettingsSectionCard(title = "宽图双页处理") {
                                SettingSwitchRow("宽图自动拆分两半（日漫跨页）", snapshot.dualPageSplit, onToggleDualPageSplit)
                                if (snapshot.dualPageSplit) {
                                    SettingSwitchRow("反转宽图拆分左右顺序", snapshot.dualPageSplitInvert, onToggleDualPageSplitInvert)
                                }
                            }
                        } else {
                            SettingsSectionCard(title = "缩放与对齐") {
                                Text("适应模式", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ImageScaleType.entries.forEach { st ->
                                        ReaderPillChip(
                                            label = st.label,
                                            selected = st == snapshot.scaleType,
                                            onClick = { onSetScaleType(st) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("缩放起始位置", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ZoomStartPosition.entries.forEach { zp ->
                                        ReaderPillChip(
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
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    DoublePageMode.entries.forEach { mode ->
                                        ReaderPillChip(
                                            label = mode.label,
                                            selected = mode == snapshot.doublePageMode,
                                            onClick = { onSelectDoublePageMode(mode) },
                                        )
                                    }
                                }
                                if (snapshot.doublePageMode != DoublePageMode.OFF) {
                                    SettingSwitchRow("封面单页偏移（对齐日漫双页跨图）", snapshot.shiftDoublePage, onToggleShiftDoublePage)
                                }
                                SettingSwitchRow("宽图自动拆分双页（动态插页）", snapshot.dualPageSplit, onToggleDualPageSplit)
                                if (snapshot.dualPageSplit) {
                                    SettingSwitchRow("反转宽图拆分顺序", snapshot.dualPageSplitInvert, onToggleDualPageSplitInvert)
                                }
                                SettingSwitchRow("宽图自动旋转 90° 铺满竖屏", snapshot.dualPageRotate, onToggleDualPageRotate)
                                if (snapshot.dualPageRotate) {
                                    SettingSwitchRow("反向旋转 (-90°)", snapshot.dualPageRotateInvert, onToggleDualPageRotateInvert)
                                }
                            }
                        }
                    }

                    1 -> {
                        SettingsSectionCard(
                            title = "点击翻页热区",
                            headerAction = {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            onDismiss()
                                            onPreviewTapZones()
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "预览热区",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            },
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TapZoneLayout.entries.forEach { tz ->
                                    ReaderPillChip(
                                        label = tz.label,
                                        selected = tz == snapshot.tapZone,
                                        onClick = { onSelectTapZone(tz) },
                                    )
                                }
                            }
                            SettingSwitchRow("反转左右点击翻页方向", snapshot.invertTapping, onToggleInvertTapping)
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
                            SettingSwitchRow("自动裁切页面白边", snapshot.cropBorders, onToggleCropBorders)
                            SettingSwitchRow("音量键翻页", snapshot.volumeKeys, onToggleVolumeKeys)
                            if (snapshot.volumeKeys) {
                                SettingSwitchRow("反转音量键上下方向", snapshot.volumeKeysInverted, onToggleVolumeKeysInverted)
                            }
                            SettingSwitchRow("阅读时保持屏幕常亮", snapshot.keepScreenOn, onToggleKeepScreenOn)
                            SettingSwitchRow("延伸绘制至刘海/挖孔区域", snapshot.cutoutShortEdges, onToggleCutoutShortEdges)
                            SettingSwitchRow("底部常驻页码胶囊", snapshot.showPageNumber, onToggleShowPageNumber)
                        }
                    }

                    2 -> {
                        SettingsSectionCard(title = "自定义亮度与极暗遮罩") {
                            SettingSwitchRow("启用自定义亮度", snapshot.customBrightness, onToggleCustomBrightness)
                            if (snapshot.customBrightness) {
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
                                        tint = Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Slider(
                                        value = snapshot.customBrightnessValue.toFloat(),
                                        onValueChange = { onCustomBrightnessChange(it.toInt()) },
                                        valueRange = -75f..100f,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.Rounded.Brightness7,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        SettingsSectionCard(title = "护眼色彩滤镜") {
                            SettingSwitchRow("启用色彩滤镜", snapshot.colorFilter, onToggleColorFilter)
                            if (snapshot.colorFilter) {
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
                                Spacer(Modifier.height(4.dp))
                                Text("混合模式", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ColorFilterBlendMode.entries.forEach { bm ->
                                        ReaderPillChip(
                                            label = bm.label,
                                            selected = bm == snapshot.colorFilterBlendMode,
                                            onClick = { onColorFilterBlendChange(bm) },
                                        )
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
                Spacer(Modifier.height(10.dp))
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
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ReaderCardBg)
            .border(0.5.dp, ReaderCardBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            headerAction?.invoke()
        }
        content()
    }
}

@Composable
private fun ReaderPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else ReaderChipBg
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.85f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.5.dp,
                color = if (selected) Color.Transparent else ReaderCardBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BackgroundSwatchTile(
    background: ReaderBackground,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else ReaderCardBorder
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else ReaderChipBg)
            .border(if (selected) 1.25.dp else 0.5.dp, borderColor, shape)
            .clickable(onClick = onClick)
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
                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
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
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else ReaderCardBorder
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else ReaderChipBg)
            .border(if (selected) 1.25.dp else 0.5.dp, borderColor, shape)
            .clickable(onClick = onClick)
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
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
        Surface(shape = CircleShape, color = ReaderChipBg) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
            )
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
            color = Color.White.copy(alpha = 0.9f),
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
        containerColor = ReaderSheetBg,
        shape = RoundedCornerShape(24.dp),
        title = { Text("画质与线路（即时重载）", fontWeight = FontWeight.Bold, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("图片清晰度", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CopyMangaConstants.IMAGE_QUALITIES.forEach { q ->
                        ReaderPillChip(
                            label = if (q == "raw") "原图" else "${q}px",
                            selected = selectedQuality == q,
                            onClick = { selectedQuality = q },
                        )
                    }
                }
                Text("图片格式", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderPillChip(label = "WebP (省流)", selected = useWebp, onClick = { useWebp = true })
                    ReaderPillChip(label = "JPG", selected = !useWebp, onClick = { useWebp = false })
                }
                Text("网络区域", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderPillChip(label = "海外加速", selected = region == "0", onClick = { region = "0" })
                    ReaderPillChip(label = "大陆直连", selected = region == "1", onClick = { region = "1" })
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
                Text("立即重载本话", fontWeight = FontWeight.Bold)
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
    DarkReaderBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(490.dp)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "章节吐槽 · $chapterName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(shape = CircleShape, color = ReaderChipBg) {
                    Text(
                        text = "$total 条",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            HorizontalDivider(color = ReaderCardBorder)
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
                            Text(error, color = Color.White.copy(alpha = 0.8f))
                            TextButton(onClick = onRetry) { Text("重试") }
                        }
                    }
                    roasts.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("还没有吐槽，来抢沙发吧！", color = Color.White.copy(alpha = 0.6f))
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ReaderCardBg)
                                        .border(0.5.dp, ReaderCardBorder, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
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
                                            color = Color.White.copy(alpha = 0.55f),
                                        )
                                    }
                                    Text(
                                        text = item.comment,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f),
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
                    placeholder = { Text("发一条本话吐槽...", color = Color.White.copy(alpha = 0.45f)) },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ReaderCardBg,
                        unfocusedContainerColor = ReaderCardBg,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ReaderCardBorder,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = if (input.isNotBlank()) MaterialTheme.colorScheme.primary else ReaderChipBg,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = input.isNotBlank()) {
                            onSend(input) { input = "" }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "发送",
                            tint = if (input.isNotBlank()) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

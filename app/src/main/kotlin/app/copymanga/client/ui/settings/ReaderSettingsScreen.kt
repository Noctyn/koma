package app.copymanga.client.ui.settings

import app.copymanga.client.util.CmCenteredPane

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmListGroup
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.asState
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.prefs.ColorFilterBlendMode
import app.copymanga.core.data.prefs.DoublePageMode
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.data.prefs.ZoomStartPosition
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlin.math.roundToInt

private val FILTER_COLOR_PRESETS: List<Pair<String, Int>> = listOf(
    "暖黄护眼" to 0x33FFAE42,
    "羊皮暖棕" to 0x38D4A373,
    "柔和绿纸" to 0x2E7BC67E,
    "暗夜深蓝" to 0x383A6EA5,
    "夜读微红" to 0x33E06C75,
)

class ReaderSettingsScreen : CmScreen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val readerPrefs: ReaderPreferences = remember { koinGet() }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        // General & Display
        val readingModeVal by remember { readerPrefs.defaultReadingMode().asState(scope) }
        val orientationVal by remember { readerPrefs.defaultOrientation().asState(scope) }
        val bgVal by remember { readerPrefs.backgroundColor().asState(scope) }
        val preloadPages by remember { readerPrefs.preloadPages().asState(scope) }
        val cropBorders by remember { readerPrefs.cropBorders().asState(scope) }
        val cutoutShortEdges by remember { readerPrefs.cutoutShortEdges().asState(scope) }
        val showPageNumber by remember { readerPrefs.showPageNumber().asState(scope) }
        val keepScreenOn by remember { readerPrefs.keepScreenOn().asState(scope) }

        // Pager, Zoom & Dual-Page / Wide Image
        val scaleTypeVal by remember { readerPrefs.imageScaleType().asState(scope) }
        val zoomStartVal by remember { readerPrefs.zoomStartPosition().asState(scope) }
        val landscapeZoom by remember { readerPrefs.landscapeZoom().asState(scope) }
        val doubleTapZoom by remember { readerPrefs.doubleTapZoom().asState(scope) }
        val doublePages by remember { readerPrefs.doublePages().asState(scope) }
        val doublePageModeRaw by remember { readerPrefs.doublePageMode().asState(scope) }
        val doublePageMode = remember(doublePageModeRaw, doublePages) {
            readerPrefs.resolveDoublePageMode(doublePageModeRaw, doublePages)
        }
        val shiftDoublePage by remember { readerPrefs.shiftDoublePage().asState(scope) }
        val dualPageSplit by remember { readerPrefs.dualPageSplit().asState(scope) }
        val dualPageSplitInvert by remember { readerPrefs.dualPageSplitInvert().asState(scope) }
        val dualPageRotate by remember { readerPrefs.dualPageRotateToFit().asState(scope) }
        val dualPageRotateInvert by remember { readerPrefs.dualPageRotateInvert().asState(scope) }

        // Webtoon
        val webtoonSidePadding by remember { readerPrefs.webtoonSidePadding().asState(scope) }
        val webtoonGaps by remember { readerPrefs.webtoonGaps().asState(scope) }
        val webtoonDisableZoomOut by remember { readerPrefs.webtoonDisableZoomOut().asState(scope) }

        // Navigation & Hardware
        val tapZoneVal by remember { readerPrefs.tapZoneLayout().asState(scope) }
        val invertTapping by remember { readerPrefs.invertTapping().asState(scope) }
        val volumeKeys by remember { readerPrefs.volumeKeysEnabled().asState(scope) }
        val volumeKeysInverted by remember { readerPrefs.volumeKeysInverted().asState(scope) }

        // Eye-Care & Color Filters
        val customBrightness by remember { readerPrefs.customBrightness().asState(scope) }
        val customBrightnessVal by remember { readerPrefs.customBrightnessValue().asState(scope) }
        val colorFilter by remember { readerPrefs.colorFilter().asState(scope) }
        val colorFilterVal by remember { readerPrefs.colorFilterValue().asState(scope) }
        val colorFilterBlendVal by remember { readerPrefs.colorFilterBlendMode().asState(scope) }
        val grayscale by remember { readerPrefs.grayscale().asState(scope) }
        val invertedColors by remember { readerPrefs.invertedColors().asState(scope) }

        // Active dialogs
        var showDoublePageDialog by remember { mutableStateOf(false) }
        var showModeDialog by remember { mutableStateOf(false) }
        var showOrientationDialog by remember { mutableStateOf(false) }
        var showBgDialog by remember { mutableStateOf(false) }
        var showPreloadDialog by remember { mutableStateOf(false) }
        var showScaleDialog by remember { mutableStateOf(false) }
        var showZoomStartDialog by remember { mutableStateOf(false) }
        var showWebtoonPaddingDialog by remember { mutableStateOf(false) }
        var showTapZoneDialog by remember { mutableStateOf(false) }
        var showBrightnessDialog by remember { mutableStateOf(false) }
        var showFilterColorDialog by remember { mutableStateOf(false) }
        var showBlendModeDialog by remember { mutableStateOf(false) }
        var showResetDialog by remember { mutableStateOf(false) }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "漫画阅读器设置",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        TextButton(onClick = { showResetDialog = true }) {
                            Text("恢复默认")
                        }
                    },
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 760.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CmSpace.md,
                    end = CmSpace.md,
                    top = CmSpace.sm,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // 1. General & Display
                item {
                    CmListGroup(title = "常规与显示") {
                        item(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = "默认阅读模式",
                            subtitle = ReadingMode.fromValue(readingModeVal).label,
                            onClick = { showModeDialog = true },
                        )
                        item(
                            icon = Icons.Rounded.ScreenLockPortrait,
                            title = "默认屏幕方向",
                            subtitle = ReaderOrientation.fromValue(orientationVal).label,
                            onClick = { showOrientationDialog = true },
                        )
                        item(
                            icon = Icons.Rounded.Palette,
                            title = "阅读器背景色",
                            subtitle = ReaderBackground.fromValue(bgVal).label,
                            onClick = { showBgDialog = true },
                        )
                        item(
                            icon = Icons.Rounded.CloudDownload,
                            title = "后台预加载页数",
                            subtitle = "提前缓存后续 ${preloadPages.coerceIn(1, 6)} 页（网络较慢时建议调高）",
                            onClick = { showPreloadDialog = true },
                        )
                        switchItem(
                            icon = Icons.Rounded.Crop,
                            title = "自动裁切白边",
                            subtitle = "智能裁除漫画页面四周空白边缘",
                            checked = cropBorders,
                            onCheckedChange = { readerPrefs.cropBorders().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.CropFree,
                            title = "挖孔 / 刘海屏全屏延伸",
                            subtitle = "沉浸阅读时画面延伸至状态栏挖孔区",
                            checked = cutoutShortEdges,
                            onCheckedChange = { readerPrefs.cutoutShortEdges().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.Numbers,
                            title = "隐藏菜单时显示页码",
                            subtitle = "在屏幕底部显示轻量化页码与细进度条",
                            checked = showPageNumber,
                            onCheckedChange = { readerPrefs.showPageNumber().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.WbSunny,
                            title = "阅读时保持屏幕常亮",
                            checked = keepScreenOn,
                            onCheckedChange = { readerPrefs.keepScreenOn().set(it) },
                        )
                    }
                }

                // 2. Pager, Zoom & Dual-Page / Wide Images
                item {
                    CmListGroup(title = "翻页、缩放与双页宽图") {
                        item(
                            icon = Icons.Rounded.FitScreen,
                            title = "图片缩放适应模式",
                            subtitle = ImageScaleType.fromValue(scaleTypeVal).label,
                            onClick = { showScaleDialog = true },
                        )
                        item(
                            icon = Icons.Rounded.CenterFocusStrong,
                            title = "缩放起始对齐位置",
                            subtitle = ZoomStartPosition.fromValue(zoomStartVal).label,
                            onClick = { showZoomStartDialog = true },
                        )
                        switchItem(
                            icon = Icons.Rounded.AspectRatio,
                            title = "横屏宽图自动放大",
                            subtitle = "翻到跨页宽图时自动放大并定位到起始侧",
                            checked = landscapeZoom,
                            onCheckedChange = { readerPrefs.landscapeZoom().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.ZoomIn,
                            title = "双击缩放画面",
                            subtitle = "支持双击漫画页面在原始与放大比例间切换",
                            checked = doubleTapZoom,
                            onCheckedChange = { readerPrefs.doubleTapZoom().set(it) },
                        )
                        item(
                            icon = Icons.Rounded.ViewColumn,
                            title = "横屏 / 平板双页拼图",
                            subtitle = doublePageMode.label,
                            onClick = { showDoublePageDialog = true },
                        )
                        if (doublePageMode != DoublePageMode.OFF) {
                            switchItem(
                                icon = Icons.Rounded.SwapHoriz,
                                title = "双页封面偏移（错位对齐）",
                                subtitle = "首页单独显示，避免跨页对开错位",
                                checked = shiftDoublePage,
                                onCheckedChange = { readerPrefs.shiftDoublePage().set(it) },
                            )
                        }
                        switchItem(
                            icon = Icons.Rounded.Layers,
                            title = "宽图自动拆分",
                            subtitle = "将横向双页跨图自动拆分为两页依次阅读",
                            checked = dualPageSplit,
                            onCheckedChange = { readerPrefs.dualPageSplit().set(it) },
                        )
                        if (dualPageSplit) {
                            switchItem(
                                icon = Icons.Rounded.SwapHoriz,
                                title = "反转宽图拆分顺序",
                                subtitle = "交换拆分后左半页与右半页的阅读先后",
                                checked = dualPageSplitInvert,
                                onCheckedChange = { readerPrefs.dualPageSplitInvert().set(it) },
                            )
                        }
                        switchItem(
                            icon = Icons.Rounded.ScreenRotation,
                            title = "宽图自动旋转铺满",
                            subtitle = "竖屏遇到跨页宽图时自动旋转 90° 填满屏幕",
                            checked = dualPageRotate,
                            onCheckedChange = { readerPrefs.dualPageRotateToFit().set(it) },
                        )
                        if (dualPageRotate) {
                            switchItem(
                                icon = Icons.Rounded.SwapHoriz,
                                title = "反转宽图旋转方向",
                                subtitle = "在顺时针与逆时针 90° 之间切换",
                                checked = dualPageRotateInvert,
                                onCheckedChange = { readerPrefs.dualPageRotateInvert().set(it) },
                            )
                        }
                    }
                }

                // 3. Webtoon Behavior
                item {
                    CmListGroup(title = "条漫模式") {
                        item(
                            icon = Icons.Rounded.SpaceBar,
                            title = "条漫左右留白边距",
                            subtitle = if (webtoonSidePadding == 0) "无留白（0%）" else "两侧各留白 $webtoonSidePadding%",
                            onClick = { showWebtoonPaddingDialog = true },
                        )
                        switchItem(
                            icon = Icons.Rounded.FormatLineSpacing,
                            title = "条漫页间留隙",
                            subtitle = "在连续下拉的漫画图片之间加入细小分隔间距",
                            checked = webtoonGaps,
                            onCheckedChange = { readerPrefs.webtoonGaps().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.ZoomOutMap,
                            title = "禁止条漫缩小画面",
                            subtitle = "双指缩放时锁定最小比例为铺满宽度",
                            checked = webtoonDisableZoomOut,
                            onCheckedChange = { readerPrefs.webtoonDisableZoomOut().set(it) },
                        )
                    }
                }

                // 4. Tap Zones & Volume Keys
                item {
                    CmListGroup(title = "点击热区与按键导航") {
                        item(
                            icon = Icons.Rounded.TouchApp,
                            title = "点击翻页热区布局",
                            subtitle = TapZoneLayout.fromValue(tapZoneVal).label,
                            onClick = { showTapZoneDialog = true },
                        )
                        switchItem(
                            icon = Icons.Rounded.SwapHoriz,
                            title = "反转点击翻页方向",
                            subtitle = "互换点击上一页与下一页热区",
                            checked = invertTapping,
                            onCheckedChange = { readerPrefs.invertTapping().set(it) },
                        )
                        switchItem(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = "音量键翻页",
                            subtitle = "使用手机音量加减键切换上下页",
                            checked = volumeKeys,
                            onCheckedChange = { readerPrefs.volumeKeysEnabled().set(it) },
                        )
                        if (volumeKeys) {
                            switchItem(
                                icon = Icons.Rounded.SwapHoriz,
                                title = "反转音量键方向",
                                subtitle = "改为音量加键翻下一页、音量减键翻上一页",
                                checked = volumeKeysInverted,
                                onCheckedChange = { readerPrefs.volumeKeysInverted().set(it) },
                            )
                        }
                    }
                }

                // 5. Eye-Care & Visual Filters
                item {
                    val presetName = FILTER_COLOR_PRESETS.firstOrNull { it.second == colorFilterVal }?.first ?: "自定义色调"
                    CmListGroup(title = "护眼与色彩滤镜") {
                        switchItem(
                            icon = Icons.Rounded.Brightness6,
                            title = "启用自定义阅读亮度",
                            subtitle = "独立于系统亮度，负值支持夜间极暗遮罩",
                            checked = customBrightness,
                            onCheckedChange = { readerPrefs.customBrightness().set(it) },
                        )
                        if (customBrightness) {
                            item(
                                icon = Icons.Rounded.Brightness4,
                                title = "阅读亮度与极暗遮罩",
                                subtitle = if (customBrightnessVal < 0) "极暗遮罩 ${customBrightnessVal}%" else "屏幕亮度 ${customBrightnessVal}%",
                                onClick = { showBrightnessDialog = true },
                            )
                        }
                        switchItem(
                            icon = Icons.Rounded.ColorLens,
                            title = "启用护眼色彩滤镜",
                            subtitle = "在阅读画面上方叠加柔和色调滤镜",
                            checked = colorFilter,
                            onCheckedChange = { readerPrefs.colorFilter().set(it) },
                        )
                        if (colorFilter) {
                            item(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "滤镜色调预设",
                                subtitle = presetName,
                                onClick = { showFilterColorDialog = true },
                            )
                            item(
                                icon = Icons.Rounded.Layers,
                                title = "滤镜混合模式",
                                subtitle = ColorFilterBlendMode.fromValue(colorFilterBlendVal).label,
                                onClick = { showBlendModeDialog = true },
                            )
                        }
                        switchItem(
                            icon = Icons.Rounded.Contrast,
                            title = "灰阶黑白模式",
                            subtitle = "通过 GPU 硬件色彩矩阵以黑白墨水感阅读",
                            checked = grayscale,
                            onCheckedChange = { readerPrefs.grayscale().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.InvertColors,
                            title = "反色模式",
                            subtitle = "暗夜阅读白底漫画时反转画面明暗",
                            checked = invertedColors,
                            onCheckedChange = { readerPrefs.invertedColors().set(it) },
                        )
                    }
                }
            }
            }
        }

        // ---- Dialogs ----
        if (showDoublePageDialog) {
            ReaderOptionPickerDialog(
                title = "双页并排显示策略",
                options = DoublePageMode.entries.map { it.value to it.label },
                selected = doublePageMode.value,
                onSelect = {
                    readerPrefs.doublePageMode().set(it)
                    readerPrefs.doublePages().set(it == DoublePageMode.ON.value)
                    showDoublePageDialog = false
                },
                onDismiss = { showDoublePageDialog = false },
            )
        }

        if (showModeDialog) {
            ReaderOptionPickerDialog(
                title = "默认阅读模式",
                options = ReadingMode.entries.map { it.value to it.label },
                selected = readingModeVal,
                onSelect = {
                    readerPrefs.defaultReadingMode().set(it)
                    showModeDialog = false
                },
                onDismiss = { showModeDialog = false },
            )
        }
        if (showOrientationDialog) {
            ReaderOptionPickerDialog(
                title = "默认屏幕方向",
                options = ReaderOrientation.entries.map { it.value to it.label },
                selected = orientationVal,
                onSelect = {
                    readerPrefs.defaultOrientation().set(it)
                    showOrientationDialog = false
                },
                onDismiss = { showOrientationDialog = false },
            )
        }
        if (showBgDialog) {
            ReaderOptionPickerDialog(
                title = "阅读器背景色",
                options = ReaderBackground.entries.map { it.value to it.label },
                selected = bgVal,
                onSelect = {
                    readerPrefs.backgroundColor().set(it)
                    showBgDialog = false
                },
                onDismiss = { showBgDialog = false },
            )
        }
        if (showPreloadDialog) {
            ReaderSliderPickerDialog(
                title = "后台预加载页数",
                initialValue = preloadPages.coerceIn(1, 6),
                valueRange = 1f..6f,
                steps = 4,
                formatLabel = { "预加载 $it 页" },
                onConfirm = {
                    readerPrefs.preloadPages().set(it)
                    showPreloadDialog = false
                },
                onDismiss = { showPreloadDialog = false },
            )
        }
        if (showScaleDialog) {
            ReaderOptionPickerDialog(
                title = "图片缩放适应模式",
                options = ImageScaleType.entries.map { it.value to it.label },
                selected = scaleTypeVal,
                onSelect = {
                    readerPrefs.imageScaleType().set(it)
                    showScaleDialog = false
                },
                onDismiss = { showScaleDialog = false },
            )
        }
        if (showZoomStartDialog) {
            ReaderOptionPickerDialog(
                title = "缩放起始对齐位置",
                options = ZoomStartPosition.entries.map { it.value to it.label },
                selected = zoomStartVal,
                onSelect = {
                    readerPrefs.zoomStartPosition().set(it)
                    showZoomStartDialog = false
                },
                onDismiss = { showZoomStartDialog = false },
            )
        }
        if (showWebtoonPaddingDialog) {
            ReaderSliderPickerDialog(
                title = "条漫左右留白边距",
                initialValue = webtoonSidePadding.coerceIn(0, 25),
                valueRange = 0f..25f,
                steps = 4,
                formatLabel = { if (it == 0) "无留白（0%）" else "两侧各留白 $it%" },
                onConfirm = {
                    readerPrefs.webtoonSidePadding().set(it)
                    showWebtoonPaddingDialog = false
                },
                onDismiss = { showWebtoonPaddingDialog = false },
            )
        }
        if (showTapZoneDialog) {
            ReaderOptionPickerDialog(
                title = "点击翻页热区布局",
                options = TapZoneLayout.entries.map { it.value to it.label },
                selected = tapZoneVal,
                onSelect = {
                    readerPrefs.tapZoneLayout().set(it)
                    showTapZoneDialog = false
                },
                onDismiss = { showTapZoneDialog = false },
            )
        }
        if (showBrightnessDialog) {
            ReaderSliderPickerDialog(
                title = "阅读亮度与极暗遮罩",
                initialValue = customBrightnessVal.coerceIn(-75, 100),
                valueRange = -75f..100f,
                steps = 0,
                formatLabel = { if (it < 0) "极暗遮罩 ${it}%" else "屏幕亮度 ${it}%" },
                onConfirm = {
                    readerPrefs.customBrightnessValue().set(it)
                    showBrightnessDialog = false
                },
                onDismiss = { showBrightnessDialog = false },
            )
        }
        if (showFilterColorDialog) {
            AlertDialog(
                onDismissRequest = { showFilterColorDialog = false },
                shape = RoundedCornerShape(CmRadius.lg),
                title = { Text("护眼滤镜色调预设", fontWeight = FontWeight.Bold) },
                text = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FILTER_COLOR_PRESETS.forEach { (name, argb) ->
                            val selected = colorFilterVal == argb
                            val swatchColor = Color(argb or (0xFF shl 24))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(CmRadius.sm))
                                    .clickable {
                                        readerPrefs.colorFilterValue().set(argb)
                                        showFilterColorDialog = false
                                    }
                                    .padding(6.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        ),
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (swatchColor.luminance() > 0.45f) Color.Black else Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFilterColorDialog = false }) { Text("关闭") }
                },
            )
        }
        if (showBlendModeDialog) {
            ReaderOptionPickerDialog(
                title = "滤镜混合模式",
                options = ColorFilterBlendMode.entries.map { it.value to it.label },
                selected = colorFilterBlendVal,
                onSelect = {
                    readerPrefs.colorFilterBlendMode().set(it)
                    showBlendModeDialog = false
                },
                onDismiss = { showBlendModeDialog = false },
            )
        }
        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                shape = RoundedCornerShape(CmRadius.lg),
                title = { Text("恢复阅读器默认配置", fontWeight = FontWeight.Bold) },
                text = { Text("将重置所有全局漫画阅读器偏好为出厂推荐值（保留单本漫画的独立模式记忆）。") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            resetGlobalReaderPreferences(readerPrefs)
                            showResetDialog = false
                            context.toast("已恢复阅读器默认配置")
                        },
                    ) {
                        Text("确认恢复", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) { Text("取消") }
                },
            )
        }
    }

    private fun resetGlobalReaderPreferences(prefs: ReaderPreferences) {
        prefs.defaultReadingMode().set(ReadingMode.WEBTOON.value)
        prefs.defaultOrientation().set(ReaderOrientation.FREE.value)
        prefs.backgroundColor().set(ReaderBackground.BLACK.value)
        prefs.preloadPages().set(3)
        prefs.cropBorders().set(false)
        prefs.cutoutShortEdges().set(true)
        prefs.showPageNumber().set(true)
        prefs.keepScreenOn().set(true)
        prefs.imageScaleType().set(ImageScaleType.FIT_SCREEN.value)
        prefs.zoomStartPosition().set(ZoomStartPosition.AUTOMATIC.value)
        prefs.landscapeZoom().set(true)
        prefs.doubleTapZoom().set(true)
        prefs.doublePages().set(false)
    prefs.doublePageMode().set(DoublePageMode.AUTO_LANDSCAPE.value)
        prefs.shiftDoublePage().set(false)
        prefs.dualPageSplit().set(false)
        prefs.dualPageSplitInvert().set(false)
        prefs.dualPageRotateToFit().set(false)
        prefs.dualPageRotateInvert().set(false)
        prefs.webtoonSidePadding().set(0)
        prefs.webtoonGaps().set(false)
        prefs.webtoonDisableZoomOut().set(true)
        prefs.autoScrollSpeed().set(0)
        prefs.tapZoneLayout().set(TapZoneLayout.EDGE.value)
        prefs.invertTapping().set(false)
        prefs.volumeKeysEnabled().set(false)
        prefs.volumeKeysInverted().set(false)
        prefs.customBrightness().set(false)
        prefs.customBrightnessValue().set(0)
        prefs.colorFilter().set(false)
        prefs.colorFilterValue().set(0x33FFAE42)
        prefs.colorFilterBlendMode().set(ColorFilterBlendMode.DEFAULT.value)
        prefs.grayscale().set(false)
        prefs.invertedColors().set(false)
    }
}

@Composable
internal fun ReaderOptionPickerDialog(
    title: String,
    options: List<Pair<Int, String>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CmRadius.lg),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { (value, label) ->
                    CmChip(
                        label = label,
                        selected = value == selected,
                        onClick = { onSelect(value) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

@Composable
private fun ReaderSliderPickerDialog(
    title: String,
    initialValue: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    formatLabel: (Int) -> String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableFloatStateOf(initialValue.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CmRadius.lg),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = formatLabel(current.roundToInt()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Slider(
                    value = current,
                    onValueChange = { current = it },
                    valueRange = valueRange,
                    steps = steps,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(current.roundToInt()) }) {
                Text("确定", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

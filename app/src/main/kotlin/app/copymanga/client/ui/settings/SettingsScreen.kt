package app.copymanga.client.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.copymanga.client.BuildConfig
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmListGroup
import app.copymanga.client.ui.components.ReaderQualityQuickDialog
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.profile.LineSettingsScreen
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.asState
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.toast
import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.prefs.ReadingMode
import app.copymanga.core.data.prefs.TapZoneLayout
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsScreen : CmScreen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val readerPrefs: ReaderPreferences = remember { koinGet() }
        val chapterStorage: ChapterStorage = remember { koinGet() }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        val glassEnabled by remember { prefs.glassEffects().asState(scope) }
        val hideMediaHub by remember { prefs.hideMediaHub().asState(scope) }
        val activeHost by remember { prefs.apiHost().asState(scope) }
        val imageQuality by remember { prefs.imageQuality().asState(scope) }

        val readingModeVal by remember { readerPrefs.defaultReadingMode().asState(scope) }
        val orientationVal by remember { readerPrefs.defaultOrientation().asState(scope) }
        val tapZoneVal by remember { readerPrefs.tapZoneLayout().asState(scope) }
        val cropBorders by remember { readerPrefs.cropBorders().asState(scope) }
        val volumeKeys by remember { readerPrefs.volumeKeysEnabled().asState(scope) }
        val keepScreenOn by remember { readerPrefs.keepScreenOn().asState(scope) }

        var showQualityDialog by remember { mutableStateOf(false) }
        var showModeDialog by remember { mutableStateOf(false) }
        var showOrientationDialog by remember { mutableStateOf(false) }
        var showTapZoneDialog by remember { mutableStateOf(false) }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "应用设置",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(CmSpace.md),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    CmListGroup(title = "外观与界面") {
                        switchItem(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "毛玻璃视觉效果",
                            subtitle = "悬浮底栏与顶栏启用 Haze 实时模糊",
                            checked = glassEnabled,
                            onCheckedChange = { prefs.glassEffects().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "隐藏影音中心",
                            subtitle = "专注纯漫画体验，隐藏轻小说/动画/写真入口",
                            checked = hideMediaHub,
                            onCheckedChange = { prefs.hideMediaHub().set(it) },
                        )
                    }
                }

                item {
                    CmListGroup(title = "网络与图片线路") {
                        item(
                            icon = Icons.Rounded.Speed,
                            title = "API 线路与测速",
                            subtitle = activeHost.ifBlank { "默认线路" },
                            onClick = { navigator.push(LineSettingsScreen()) },
                        )
                        item(
                            icon = Icons.Rounded.HighQuality,
                            title = "画质、WebP 与区域",
                            subtitle = "当前清晰度：${if (imageQuality == "raw") "原图" else "${imageQuality}px"}",
                            onClick = { showQualityDialog = true },
                        )
                    }
                }

                item {
                    CmListGroup(title = "漫画阅读器默认项") {
                        item(
                            icon = Icons.Rounded.MenuBook,
                            title = "默认阅读模式",
                            subtitle = ReadingMode.fromValue(readingModeVal).label,
                            onClick = { showModeDialog = true },
                        )
                        item(
                            icon = Icons.Rounded.ScreenLockPortrait,
                            title = "屏幕方向",
                            subtitle = ReaderOrientation.fromValue(orientationVal).label,
                            onClick = { showOrientationDialog = true },
                        )
                        item(
                            icon = Icons.Rounded.TouchApp,
                            title = "点击翻页热区",
                            subtitle = TapZoneLayout.fromValue(tapZoneVal).label,
                            onClick = { showTapZoneDialog = true },
                        )
                        switchItem(
                            icon = Icons.Rounded.Crop,
                            title = "自动裁切白边",
                            subtitle = "阅读时智能裁除漫画页面四周空白边缘",
                            checked = cropBorders,
                            onCheckedChange = { readerPrefs.cropBorders().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.VolumeUp,
                            title = "音量键翻页",
                            subtitle = "使用手机音量加减键切换上下页",
                            checked = volumeKeys,
                            onCheckedChange = { readerPrefs.volumeKeysEnabled().set(it) },
                        )
                        switchItem(
                            icon = Icons.Rounded.WbSunny,
                            title = "阅读时保持屏幕常亮",
                            checked = keepScreenOn,
                            onCheckedChange = { readerPrefs.keepScreenOn().set(it) },
                        )
                    }
                }

                item {
                    CmListGroup(title = "存储与关于") {
                        item(
                            icon = Icons.Rounded.CleaningServices,
                            title = "清理图片缓存",
                            subtitle = "清空 Coil 内存与磁盘图片缓存",
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        val loader = SingletonImageLoader.get(context)
                                        loader.memoryCache?.clear()
                                        loader.diskCache?.clear()
                                        chapterStorage.clearAllReaderCache()
                                    }
                                    context.toast("已清理图片与阅读缓存")
                                }
                            },
                        )
                        item(
                            icon = Icons.Rounded.Info,
                            title = "拷贝漫画 V2",
                            subtitle = "版本 v${BuildConfig.VERSION_NAME} · 独立 4 模块客户端",
                            onClick = { context.toast("CopyManga V2 (${BuildConfig.VERSION_NAME})") },
                        )
                    }
                }
            }
        }

        if (showQualityDialog) {
            ReaderQualityQuickDialog(
                onDismiss = { showQualityDialog = false },
                onApplied = { context.toast("画质与线路设置已更新") },
            )
        }

        if (showModeDialog) {
            OptionPickerDialog(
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
            OptionPickerDialog(
                title = "屏幕方向",
                options = ReaderOrientation.entries.map { it.value to it.label },
                selected = orientationVal,
                onSelect = {
                    readerPrefs.defaultOrientation().set(it)
                    showOrientationDialog = false
                },
                onDismiss = { showOrientationDialog = false },
            )
        }

        if (showTapZoneDialog) {
            OptionPickerDialog(
                title = "点击翻页热区",
                options = TapZoneLayout.entries.map { it.value to it.label },
                selected = tapZoneVal,
                onSelect = {
                    readerPrefs.tapZoneLayout().set(it)
                    showTapZoneDialog = false
                },
                onDismiss = { showTapZoneDialog = false },
            )
        }
    }
}

@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<Pair<Int, String>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

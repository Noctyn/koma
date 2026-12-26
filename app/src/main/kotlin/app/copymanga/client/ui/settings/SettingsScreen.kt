package app.copymanga.client.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import app.copymanga.client.BuildConfig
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
import app.copymanga.core.data.prefs.ImageScaleType
import app.copymanga.core.data.prefs.ReaderBackground
import app.copymanga.core.data.prefs.ReaderOrientation
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.data.prefs.ReadingMode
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
        val scaleTypeVal by remember { readerPrefs.imageScaleType().asState(scope) }
        val bgVal by remember { readerPrefs.backgroundColor().asState(scope) }
        val preloadPages by remember { readerPrefs.preloadPages().asState(scope) }

        var showQualityDialog by remember { mutableStateOf(false) }
        var showModeDialog by remember { mutableStateOf(false) }
        var showOrientationDialog by remember { mutableStateOf(false) }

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
                    val readerSummary = listOf(
                        ImageScaleType.fromValue(scaleTypeVal).label,
                        "${ReaderBackground.fromValue(bgVal).label}背景",
                        "预加载 ${preloadPages.coerceIn(1, 6)} 页",
                    ).joinToString(" · ")
                    CmListGroup(title = "漫画阅读器") {
                        item(
                            icon = Icons.Rounded.MenuBook,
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
                            icon = Icons.Rounded.Tune,
                            title = "阅读器高级设置",
                            subtitle = readerSummary,
                            onClick = { navigator.push(ReaderSettingsScreen()) },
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
    }
}

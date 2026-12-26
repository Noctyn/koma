package app.copymanga.client.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.BuildConfig
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmListGroup
import app.copymanga.client.ui.components.ReaderQualityQuickDialog
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.LocalCmWindowLayout
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.profile.LineSettingsScreen
import app.copymanga.client.util.CmCenteredPane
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

private enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    APPEARANCE("外观与界面", "毛玻璃、影音中心", Icons.Rounded.Palette),
    NETWORK("网络与线路", "API 测速、画质与区域", Icons.Rounded.Speed),
    READER("漫画阅读器", "阅读模式、方向与高级选项", Icons.Rounded.MenuBook),
    STORAGE("存储与关于", "清理缓存、版本信息", Icons.Rounded.Storage),
}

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
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = windowLayout.useTwoPaneDetail

        val glassEnabled by remember { prefs.glassEffects().asState(scope) }
        val hideMediaHub by remember { prefs.hideMediaHub().asState(scope) }
        val activeHost by remember { prefs.apiHost().asState(scope) }
        val imageQuality by remember { prefs.imageQuality().asState(scope) }

        val readingModeVal by remember { readerPrefs.defaultReadingMode().asState(scope) }
        val orientationVal by remember { readerPrefs.defaultOrientation().asState(scope) }
        val scaleTypeVal by remember { readerPrefs.imageScaleType().asState(scope) }
        val bgVal by remember { readerPrefs.backgroundColor().asState(scope) }
        val preloadPages by remember { readerPrefs.preloadPages().asState(scope) }

        var selectedCategoryIdx by rememberSaveable { mutableIntStateOf(0) }
        var showQualityDialog by remember { mutableStateOf(false) }
        var showModeDialog by remember { mutableStateOf(false) }
        var showOrientationDialog by remember { mutableStateOf(false) }

        val readerSummary = listOf(
            ImageScaleType.fromValue(scaleTypeVal).label,
            "${ReaderBackground.fromValue(bgVal).label}背景",
            "预加载 ${preloadPages.coerceIn(1, 6)} 页",
        ).joinToString(" · ")

        val appearanceSection: @Composable () -> Unit = {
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

        val networkSection: @Composable () -> Unit = {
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

        val readerSection: @Composable () -> Unit = {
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

        val storageSection: @Composable () -> Unit = {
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
                    title = "格间 Koma · CopyManga V2",
                    subtitle = "版本 v${BuildConfig.VERSION_NAME} · 独立 4 模块客户端",
                    onClick = { context.toast("格间 Koma (${BuildConfig.VERSION_NAME})") },
                )
            }
        }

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
            if (useTwoPane) {
                val cm = MaterialTheme.cm
                val categories = SettingsCategory.entries
                val activeCategory = categories[selectedCategoryIdx.coerceIn(0, categories.lastIndex)]
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(CmSpace.md),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .width(windowLayout.settingsListPaneWidth)
                            .fillMaxHeight(),
                    ) {
                        items(categories.size) { index ->
                            val category = categories[index]
                            val selected = index == selectedCategoryIdx
                            val shape = RoundedCornerShape(CmRadius.md)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .border(
                                        width = 0.6.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        } else {
                                            Color.Transparent
                                        },
                                        shape = shape,
                                    )
                                    .clickable { selectedCategoryIdx = index }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = category.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    if (windowLayout.isBookPosture && windowLayout.verticalHingeWidthDp > 0.dp) {
                        Spacer(Modifier.width(windowLayout.verticalHingeWidthDp))
                    } else {
                        VerticalDivider(thickness = 0.5.dp, color = cm.cardBorder)
                    }

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                horizontal = windowLayout.horizontalPadding,
                                vertical = CmSpace.md,
                            ),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize(),
                        ) {
                            item(key = activeCategory.name) {
                                when (activeCategory) {
                                    SettingsCategory.APPEARANCE -> appearanceSection()
                                    SettingsCategory.NETWORK -> networkSection()
                                    SettingsCategory.READER -> readerSection()
                                    SettingsCategory.STORAGE -> storageSection()
                                }
                            }
                        }
                    }
                }
            } else {
                CmCenteredPane(
                    maxWidth = 760.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(CmSpace.md),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        item { appearanceSection() }
                        item { networkSection() }
                        item { readerSection() }
                        item { storageSection() }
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

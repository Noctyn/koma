package app.copymanga.client.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import app.copymanga.core.design.CmAccentPalette
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.cmIsDark

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
import app.copymanga.client.ui.main.AppLockAuth
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.BuildConfig
import app.copymanga.client.ui.download.DownloadQueueScreen
import app.copymanga.client.ui.history.HistoryScreen
import app.copymanga.client.ui.profile.CloudBookshelfScreen
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.ui.profile.LineSettingsScreen
import app.copymanga.client.ui.profile.ProfileEditScreen
import app.copymanga.client.util.AppReleaseInfo
import app.copymanga.client.util.AppUpdateCheckResult
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.checkLatestAppUpdate
import app.copymanga.client.util.CmScreen
import app.copymanga.client.util.collectAsState
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import app.copymanga.core.data.backup.LocalBackupService
import app.copymanga.core.data.repository.CloudSyncProgress
import app.copymanga.core.data.repository.CloudSyncService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import app.copymanga.core.data.download.ChapterStorage
import app.copymanga.core.data.prefs.ReaderPreferences
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmListGroup
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmOptionPickerSheet
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSheetOption
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cm
import app.copymanga.core.network.core.CopyMangaPreferences
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun settingsCategoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.APPEARANCE -> Icons.Rounded.Palette
    SettingsCategory.READER -> Icons.Rounded.MenuBook
    SettingsCategory.NETWORK -> Icons.Rounded.Speed
    SettingsCategory.SYNC -> Icons.Rounded.Sync
    SettingsCategory.STORAGE -> Icons.Rounded.Storage
    SettingsCategory.ABOUT -> Icons.Rounded.Info
}

/**
 * Mature two-level settings on phones (category home -> focused category subpage with live value summaries),
 * two-pane settings on tablets / wide windows, plus deep links via [initialCategoryKey].
 */
class SettingsScreen(
    private val initialCategoryKey: String? = null,
) : CmScreen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val prefs: CopyMangaPreferences = remember { koinGet() }
        val readerPrefs: ReaderPreferences = remember { koinGet() }
        val chapterStorage: ChapterStorage = remember { koinGet() }
        val backupService = remember { LocalBackupService(koinGet(), koinGet()) }
        val cloudSyncService: CloudSyncService = remember { koinGet() }
        var isBackupBusy by remember { mutableStateOf(false) }
        var isCloudSyncing by remember { mutableStateOf(false) }
        var cloudSyncProgress by remember { mutableStateOf<CloudSyncProgress?>(null) }

        val exportBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            isBackupBusy = true
            scope.launch {
                runCatching {
                    val jsonText = backupService.exportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(jsonText.toByteArray(Charsets.UTF_8))
                        } ?: error("无法写入目标文件")
                    }
                }.onSuccess {
                    feedback.show("本地备份已导出")
                }.onFailure { err ->
                    feedback.show("导出备份失败：${err.message ?: "未知错误"}")
                }
                isBackupBusy = false
            }
        }

        val restoreBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            isBackupBusy = true
            scope.launch {
                runCatching {
                    val rawJson = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("无法读取备份文件")
                    }
                    backupService.restoreFromJson(rawJson)
                }.onSuccess { summary ->
                    feedback.show(
                        "已恢复 ${summary.favoritesRestored} 本书架、${summary.historyRestored} 条历史" +
                            if (summary.categoriesRestored > 0) "、${summary.categoriesRestored} 个分组" else "",
                    )
                }.onFailure { err ->
                    feedback.show("恢复备份失败：${err.message ?: "文件格式无效"}")
                }
                isBackupBusy = false
            }
        }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val windowLayout = LocalCmWindowLayout.current
        val useTwoPane = windowLayout.useTwoPaneDetail

        val glassEnabled by prefs.glassEffects().collectAsState()
        val themeMode by prefs.themeMode().collectAsState()
        val accentPaletteKey by prefs.accentPalette().collectAsState()
        val activeAccentPalette = CmAccentPalette.fromKey(accentPaletteKey)
        val dynamicColor by prefs.dynamicColor().collectAsState()
        val reduceMotionPref by prefs.reduceMotion().collectAsState()
        val autoHideBottomBar by prefs.autoHideBottomBar().collectAsState()
        val hideMediaHub by prefs.hideMediaHub().collectAsState()
        val hideNovel by prefs.hideNovel().collectAsState()
        val hideCartoon by prefs.hideCartoon().collectAsState()
        val hidePortrait by prefs.hidePortrait().collectAsState()
        val effectiveHideNovel = hideMediaHub || hideNovel
        val effectiveHideCartoon = hideMediaHub || hideCartoon
        val effectiveHidePortrait = hideMediaHub || hidePortrait
        val allMediaHidden = effectiveHideNovel && effectiveHideCartoon && effectiveHidePortrait
        var showMediaVisibilitySheet by remember { mutableStateOf(false) }
        val autoSync by prefs.autoSyncCloudBookshelf().collectAsState()
        val autoCheckUpdate by prefs.autoCheckUpdate().collectAsState()
        val appLockEnabled by prefs.appLockEnabled().collectAsState()
        val secureScreenEnabled by prefs.secureScreenEnabled().collectAsState()
        val incognitoMode by prefs.incognitoMode().collectAsState()
        val activeHost by prefs.apiHost().collectAsState()
        val imageQuality by prefs.imageQuality().collectAsState()
        val useWebp by prefs.useWebp().collectAsState()
        val regionVal by prefs.region().collectAsState()
        val tokenVal by prefs.token().collectAsState()
        val nickname by prefs.nickname().collectAsState()
        val username by prefs.username().collectAsState()

        val readingModeVal by readerPrefs.defaultReadingMode().collectAsState()
        val orientationVal by readerPrefs.defaultOrientation().collectAsState()
        val showChapterEndComments by readerPrefs.showChapterEndComments().collectAsState()

        var selectedCategoryIdx by rememberSaveable {
            mutableIntStateOf(
                settingsCategoryFromKey(initialCategoryKey)?.let { SettingsCategory.entries.indexOf(it) } ?: 0,
            )
        }
        var openCategoryName by rememberSaveable {
            mutableStateOf(settingsCategoryFromKey(initialCategoryKey)?.name)
        }
        var showThemeSheet by remember { mutableStateOf(false) }
        var showAccentSheet by remember { mutableStateOf(false) }
        var showModeDialog by remember { mutableStateOf(false) }
        var showOrientationDialog by remember { mutableStateOf(false) }
        var showPrivacySheet by remember { mutableStateOf(false) }
        var isClearingCache by remember { mutableStateOf(false) }
        var isCheckingUpdate by remember { mutableStateOf(false) }
        var manualUpdateRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
        var manualUpdateError by remember { mutableStateOf<String?>(null) }
        val updateCheckingTrailing: @Composable () -> Unit = { CmLoading(size = 20.dp) }
        var offlineSummary by remember { mutableStateOf<Pair<Int, Long>?>(null) }

        LaunchedEffect(Unit) {
            offlineSummary = withContext(Dispatchers.IO) {
                runCatching { chapterStorage.getOfflineStorageSummary() }.getOrDefault(0 to 0L)
            }
        }

        BackHandler(enabled = !useTwoPane && openCategoryName != null) {
            openCategoryName = null
        }

        val themeShortLabel = themeModeShortLabel(themeMode)
        val themeDialogLabel = when (themeMode) {
            "light" -> "浅色模式"
            "dark" -> "深色模式"
            else -> "跟随系统"
        }
        val hostShort = activeHost.removePrefix("https://").removeSuffix("/").ifBlank { "默认线路" }
        val isLoggedIn = tokenVal.isNotBlank()

        val categoryTrailingValue: (SettingsCategory) -> String? = { cat ->
            when (cat) {
                SettingsCategory.APPEARANCE -> themeShortLabel
                SettingsCategory.READER -> readingModeShortLabel(readingModeVal)
                SettingsCategory.NETWORK -> imageQualityShortLabel(imageQuality, useWebp)
                SettingsCategory.SYNC -> if (isLoggedIn) "已登录" else "未登录"
                SettingsCategory.STORAGE -> offlineSummary?.let { formatStorageBytes(it.second) } ?: "管理"
                SettingsCategory.ABOUT -> "v${BuildConfig.VERSION_NAME}"
            }
        }

        val appearanceSection: @Composable (String?) -> Unit = { groupTitle ->
            CmListGroup(title = groupTitle) {
                item(
                    icon = Icons.Rounded.DarkMode,
                    title = "主题模式",
                    subtitle = "浅色、深色或跟随系统",
                    trailingValue = themeShortLabel,
                    onClick = { showThemeSheet = true },
                )
                item(
                    icon = Icons.Rounded.Palette,
                    title = "主题配色",
                    subtitle = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "当前已开启 Material You 动态取色，点此可切换内置配色"
                    } else {
                        activeAccentPalette.subtitle
                    },
                    trailingValue = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "动态取色"
                    } else {
                        activeAccentPalette.label
                    },
                    onClick = { showAccentSheet = true },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    switchItem(
                        icon = Icons.Rounded.Palette,
                        title = "Material You 动态取色",
                        subtitle = "使用系统壁纸配色",
                        checked = dynamicColor,
                        onCheckedChange = { prefs.dynamicColor().set(it) },
                    )
                }
                switchItem(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "毛玻璃视觉效果",
                    subtitle = "顶栏与底栏背景模糊效果",
                    checked = glassEnabled,
                    onCheckedChange = { prefs.glassEffects().set(it) },
                )
                switchItem(
                    icon = Icons.Rounded.Animation,
                    title = "减弱动态效果",
                    subtitle = "减少动画、轮播与过渡效果",
                    checked = reduceMotionPref,
                    onCheckedChange = { prefs.reduceMotion().set(it) },
                )
                switchItem(
                    icon = Icons.Rounded.Tune,
                    title = "滚动时自动隐藏底栏",
                    subtitle = "向下浏览时收起底部导航",
                    checked = autoHideBottomBar,
                    onCheckedChange = { prefs.autoHideBottomBar().set(it) },
                )
                val hiddenNames = buildList {
                    if (effectiveHideNovel) add("轻小说")
                    if (effectiveHideCartoon) add("动画")
                    if (effectiveHidePortrait) add("写真")
                }
                val mediaVisibilitySummary = when (hiddenNames.size) {
                    0 -> "全部显示"
                    3 -> "已全部隐藏"
                    1 -> "隐藏${hiddenNames.first()}"
                    else -> "已隐藏 ${hiddenNames.size} 项"
                }
                item(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "内容频道显示",
                    subtitle = "可单独隐藏轻小说、动画番剧或写真画集",
                    trailingValue = mediaVisibilitySummary,
                    onClick = { showMediaVisibilitySheet = true },
                )
            }
        }

        val readerSection: @Composable (String?) -> Unit = { groupTitle ->
            CmListGroup(title = groupTitle) {
                item(
                    icon = Icons.Rounded.MenuBook,
                    title = "默认阅读模式",
                    subtitle = "新打开章节时使用的阅读模式",
                    trailingValue = readingModeShortLabel(readingModeVal),
                    onClick = { showModeDialog = true },
                )
                item(
                    icon = Icons.Rounded.ScreenLockPortrait,
                    title = "默认屏幕方向",
                    subtitle = "阅读器的横竖屏锁定方式",
                    trailingValue = orientationShortLabel(orientationVal),
                    onClick = { showOrientationDialog = true },
                )
                switchItem(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    title = "章末显示本话评论",
                    subtitle = "章末展示带头像的本话吐槽",
                    checked = showChapterEndComments,
                    onCheckedChange = { readerPrefs.showChapterEndComments().set(it) },
                )
                item(
                    icon = Icons.Rounded.Tune,
                    title = "阅读器高级设置",
                    subtitle = "双页缩放、留白、热区与护眼滤镜",
                    onClick = { navigator.pushOnce(ReaderSettingsScreen()) },
                )
            }
        }

        val networkSection: @Composable (String?) -> Unit = { groupTitle ->
            CmListGroup(title = groupTitle) {
                item(
                    icon = Icons.Rounded.Speed,
                    title = "线路、画质与 CDN",
                    subtitle = "API 测速与图片格式",
                    trailingValue = imageQualityFullLabel(imageQuality, useWebp),
                    onClick = { navigator.pushOnce(LineSettingsScreen()) },
                )
                item(
                    icon = Icons.Rounded.CloudDone,
                    title = "当前 API 节点",
                    subtitle = hostShort,
                    trailingValue = if (regionVal == "1") "大陆" else "海外",
                    onClick = { navigator.pushOnce(LineSettingsScreen()) },
                )
            }
        }

        val syncSection: @Composable (String?) -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CmListGroup(title = "账号与登录") {
                    item(
                        icon = Icons.Rounded.AccountCircle,
                        title = if (isLoggedIn) {
                            nickname.ifBlank { username }.ifBlank { "已登录账号" }
                        } else {
                            "登录 / 注册账号"
                        },
                        subtitle = if (isLoggedIn) "管理个人资料与登录状态" else "支持账号密码与 Token 登录",
                        trailingValue = if (isLoggedIn) "已登录" else "未登录",
                        onClick = {
                            if (isLoggedIn) {
                                navigator.pushOnce(ProfileEditScreen())
                            } else {
                                navigator.pushOnce(CopyMangaAuthScreen(AUTH_MODE_PASSWORD_ENTRY))
                            }
                        },
                    )
                    item(
                        icon = Icons.Rounded.Lock,
                        title = if (isLoggedIn) "Token 切换账号" else "Token 免密登录",
                        subtitle = "粘贴已有 Token 登录，无需密码",
                        onClick = { navigator.pushOnce(CopyMangaAuthScreen(initialMode = 1)) },
                    )
                }
                CmListGroup(title = "云端同步") {
                    switchItem(
                        icon = Icons.Rounded.CloudDone,
                        title = "自动同步云书架",
                        subtitle = "本地收藏变动自动同步到云端",
                        checked = autoSync,
                        onCheckedChange = { prefs.autoSyncCloudBookshelf().set(it) },
                    )
                    item(
                        icon = Icons.Rounded.Sync,
                        title = if (isCloudSyncing) "正在双向同步…" else "立即双向同步",
                        subtitle = if (isCloudSyncing) {
                            cloudSyncProgress?.stage ?: "正在连接云端…"
                        } else {
                            "双向合并书架收藏，并将云端阅读历史合并到本地"
                        },
                        enabled = !isCloudSyncing,
                        trailingValue = if (isCloudSyncing) {
                            "${((cloudSyncProgress?.fraction ?: 0.05f) * 100).toInt()}%"
                        } else {
                            null
                        },
                        onClick = {
                            if (!isLoggedIn) {
                                feedback.show("请先登录拷贝漫画账号")
                                return@item
                            }
                            isCloudSyncing = true
                            cloudSyncProgress = CloudSyncProgress("准备连接云端…", 0.05f)
                            scope.launch {
                                runCatching {
                                    cloudSyncService.syncAll { prog ->
                                        cloudSyncProgress = prog
                                    }
                                }
                                    .onSuccess { res ->
                                        feedback.show(
                                            "同步完成：拉取 ${res.pulledToLocal} 本、上传 ${res.pushedToCloud} 本、合并 ${res.historyMerged} 条历史",
                                        )
                                    }
                                    .onFailure { err ->
                                        feedback.show("同步失败：${err.message ?: "请检查网络"}")
                                    }
                                isCloudSyncing = false
                                cloudSyncProgress = null
                            }
                        },
                    )
                    item(
                        icon = Icons.Rounded.CloudDone,
                        title = "云端书架",
                        subtitle = "查看与管理云端漫画收藏",
                        onClick = { navigator.pushOnce(CloudBookshelfScreen(isHistoryMode = false)) },
                    )
                    item(
                        icon = Icons.Rounded.History,
                        title = "云端阅读历史",
                        subtitle = "跨设备同步最近阅读进度",
                        onClick = { navigator.pushOnce(CloudBookshelfScreen(isHistoryMode = true)) },
                    )
                }
                if (isCloudSyncing && cloudSyncProgress != null) {
                    val prog = cloudSyncProgress!!
                    Surface(
                        shape = RoundedCornerShape(CmRadius.md),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = prog.stage,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${(prog.fraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { prog.fraction.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }

        val storageSection: @Composable (String?) -> Unit = { groupTitle ->
            CmListGroup(title = groupTitle) {
                item(
                    icon = Icons.Rounded.Storage,
                    title = "离线下载占用",
                    subtitle = offlineSummary?.let { "已离线 ${it.first} 个章节可用" } ?: "正在统计离线章节…",
                    trailingValue = offlineSummary?.let { formatStorageBytes(it.second) },
                    onClick = { navigator.pushOnce(DownloadQueueScreen) },
                )
                item(
                    icon = Icons.Rounded.History,
                    title = "本地阅读历史",
                    subtitle = "浏览与管理本地阅读记录",
                    onClick = { navigator.pushOnce(HistoryScreen()) },
                )
                item(
                    icon = Icons.Rounded.Backup,
                    title = "导出本地备份",
                    subtitle = "导出书架、分组与阅读历史为 JSON 文件",
                    enabled = !isBackupBusy,
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                        exportBackupLauncher.launch("koma-backup-$stamp.json")
                    },
                )
                item(
                    icon = Icons.Rounded.Restore,
                    title = "从备份恢复",
                    subtitle = "导入 Koma 备份文件并合并到本地书架与历史",
                    enabled = !isBackupBusy,
                    trailing = if (isBackupBusy) {
                        { CmLoading(size = 20.dp) }
                    } else {
                        null
                    },
                    onClick = {
                        restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                )
                switchItem(
                    icon = Icons.Rounded.Lock,
                    title = "生物识别应用锁",
                    subtitle = "启动或切回应用时验证指纹、面容或锁屏密码",
                    checked = appLockEnabled,
                    onCheckedChange = { enable ->
                        if (enable && !AppLockAuth.isDeviceAuthAvailable(context)) {
                            feedback.show("请先在系统设置中开启锁屏密码或指纹/面容解锁")
                        } else {
                            prefs.appLockEnabled().set(enable)
                        }
                    },
                )
                switchItem(
                    icon = Icons.Rounded.Security,
                    title = "防截屏与后台防窥",
                    subtitle = "禁止系统截屏并在多任务切换界面隐藏预览",
                    checked = secureScreenEnabled,
                    onCheckedChange = { prefs.secureScreenEnabled().set(it) },
                )
                switchItem(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "无痕阅读模式",
                    subtitle = "开启后浏览漫画、小说或动画不会写入本地历史",
                    checked = incognitoMode,
                    onCheckedChange = {
                        prefs.incognitoMode().set(it)
                        feedback.show(if (it) "已开启无痕阅读模式" else "已关闭无痕阅读模式")
                    },
                )
                item(
                    icon = Icons.Rounded.CleaningServices,
                    title = if (isClearingCache) "正在清理缓存…" else "清理临时图片缓存",
                    subtitle = "不影响书架与已下载章节",
                    enabled = !isClearingCache,
                    trailing = if (isClearingCache) {
                        { CmLoading(size = 20.dp) }
                    } else {
                        null
                    },
                    onClick = {
                        if (isClearingCache) return@item
                        isClearingCache = true
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    val loader = SingletonImageLoader.get(context)
                                    loader.diskCache?.clear()
                                    chapterStorage.clearAllReaderCache()
                                }
                                SingletonImageLoader.get(context).memoryCache?.clear()
                            }
                            isClearingCache = false
                            feedback.show("已清理临时图片与阅读缓存，不影响已下载离线章节")
                        }
                    },
                )
            }
        }

        val aboutSection: @Composable (String?) -> Unit = { groupTitle ->
            CmListGroup(title = groupTitle) {
                item(
                    icon = Icons.Rounded.Info,
                    title = "当前版本",
                    subtitle = "Koma · CopyManga V2",
                    trailingValue = "v${BuildConfig.VERSION_NAME}",
                    onClick = { feedback.show("Koma v${BuildConfig.VERSION_NAME}") },
                )
                item(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "检查更新",
                    subtitle = if (isCheckingUpdate) "正在连接 GitHub 检查新版本…" else "在 GitHub Releases 检查最新正式版",
                    enabled = !isCheckingUpdate,
                    trailing = if (isCheckingUpdate) updateCheckingTrailing else null,
                    onClick = {
                        if (!isCheckingUpdate) {
                            scope.launch {
                                isCheckingUpdate = true
                                val result = checkLatestAppUpdate(BuildConfig.VERSION_NAME)
                                isCheckingUpdate = false
                                when (result) {
                                    is AppUpdateCheckResult.UpToDate -> {
                                        feedback.show("当前已是最新版本（v${BuildConfig.VERSION_NAME}）")
                                    }
                                    is AppUpdateCheckResult.NewVersion -> {
                                        manualUpdateRelease = result.release
                                    }
                                    is AppUpdateCheckResult.Failed -> {
                                        manualUpdateError = result.message
                                    }
                                }
                            }
                        }
                    },
                )
                switchItem(
                    icon = Icons.Rounded.Sync,
                    title = "自动检查更新",
                    subtitle = "启动时静默检查新版本（仅正式版生效，忽略后不再提醒）",
                    checked = autoCheckUpdate,
                    onCheckedChange = { prefs.autoCheckUpdate().set(it) },
                )
                item(
                    icon = Icons.Rounded.OpenInNew,
                    title = "GitHub 仓库",
                    subtitle = "github.com/Noctyn/koma",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://github.com/Noctyn/koma"),
                                ),
                            )
                        }.onFailure {
                            feedback.show("无法打开浏览器，请手动访问 github.com/Noctyn/koma")
                        }
                    },
                )
                item(
                    icon = Icons.Rounded.OpenInNew,
                    title = "意见反馈",
                    subtitle = "在 GitHub Issues 提交问题或建议",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://github.com/Noctyn/koma/issues"),
                                ),
                            )
                        }.onFailure {
                            feedback.show("无法打开浏览器，请访问 github.com/Noctyn/koma/issues")
                        }
                    },
                )
                item(
                    icon = Icons.Rounded.Lock,
                    title = "数据与隐私说明",
                    subtitle = "账号 Token 与本地数据存储说明",
                    onClick = { showPrivacySheet = true },
                )
            }
        }

        @Composable
        fun renderSection(cat: SettingsCategory, groupTitle: String?) {
            when (cat) {
                SettingsCategory.APPEARANCE -> appearanceSection(groupTitle)
                SettingsCategory.READER -> readerSection(groupTitle)
                SettingsCategory.NETWORK -> networkSection(groupTitle)
                SettingsCategory.SYNC -> syncSection(groupTitle)
                SettingsCategory.STORAGE -> storageSection(groupTitle)
                SettingsCategory.ABOUT -> aboutSection(groupTitle)
            }
        }

        if (useTwoPane) {
            Scaffold(
                topBar = {
                    CmLargeTopBar(
                        title = "应用设置",
                        onBack = { navigator.pop() },
                    )
                },
            ) { padding ->
                val cm = MaterialTheme.cm
                val categories = SettingsCategory.entries
                val safeIdx = selectedCategoryIdx.coerceIn(0, categories.lastIndex)
                val activeCategory = categories[safeIdx]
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
                            val selected = index == safeIdx
                            val shape = RoundedCornerShape(CmRadius.md)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .semantics { this.selected = selected }
                                    .clip(shape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    )
                                    .selectable(selected = selected, role = Role.Tab, onClick = { selectedCategoryIdx = index })
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Icon(
                                    imageVector = settingsCategoryIcon(category),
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
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
                                        text = categoryTrailingValue(category).orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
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
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.md),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        AnimatedContent(
                            targetState = activeCategory,
                            transitionSpec = {
                                fadeIn(tween(if (reducedMotion) 1 else 160)) togetherWith
                                    fadeOut(tween(if (reducedMotion) 1 else 120))
                            },
                            label = "settingsTwoPaneContent",
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize(),
                        ) { cat ->
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = CmSpace.lg),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                item(key = "header_${cat.name}") {
                                    Text(
                                        text = cat.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = CmSpace.xs),
                                    )
                                }
                                item(key = cat.name) { renderSection(cat, null) }
                            }
                        }
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = openCategoryName,
                transitionSpec = {
                    val animMs = if (reducedMotion) 1 else 180
                    (fadeIn(tween(animMs)) + slideInHorizontally(tween(if (reducedMotion) 1 else 200)) { w ->
                        if (targetState != null) w / 8 else -w / 8
                    }) togetherWith fadeOut(tween(if (reducedMotion) 1 else 140))
                },
                label = "settingsMobileNav",
            ) { targetOpen ->
                val currentCat = settingsCategoryFromKey(targetOpen)
                Scaffold(
                    modifier = if (currentCat == null) {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    } else {
                        Modifier
                    },
                    topBar = {
                        CmLargeTopBar(
                            title = currentCat?.title ?: "应用设置",
                            onBack = {
                                if (currentCat != null) openCategoryName = null else navigator.pop()
                            },
                            scrollBehavior = if (currentCat == null) scrollBehavior else null,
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
                            contentPadding = PaddingValues(CmSpace.md),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (currentCat == null) {
                                item(key = "settings_group_prefs") {
                                    CmListGroup(title = "偏好与显示") {
                                        val group1 = listOf(
                                            SettingsCategory.APPEARANCE,
                                            SettingsCategory.READER,
                                            SettingsCategory.NETWORK,
                                        )
                                        group1.forEach { cat ->
                                            item(
                                                icon = settingsCategoryIcon(cat),
                                                title = cat.title,
                                                subtitle = cat.subtitle,
                                                trailingValue = categoryTrailingValue(cat),
                                                onClick = { openCategoryName = cat.name },
                                            )
                                        }
                                    }
                                }
                                item(key = "settings_group_account") {
                                    CmListGroup(title = "账号与设备") {
                                        val group2 = listOf(
                                            SettingsCategory.SYNC,
                                            SettingsCategory.STORAGE,
                                            SettingsCategory.ABOUT,
                                        )
                                        group2.forEach { cat ->
                                            item(
                                                icon = settingsCategoryIcon(cat),
                                                title = cat.title,
                                                subtitle = cat.subtitle,
                                                trailingValue = categoryTrailingValue(cat),
                                                onClick = { openCategoryName = cat.name },
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = currentCat.name) {
                                    renderSection(currentCat, null)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAccentSheet) {
            CmOptionPickerSheet(
                title = "主题配色",
                subtitle = "所有内置强调色均针对浅色与深色模式单独调校对比度",
                options = CmAccentPalette.entries.map { palette ->
                    CmSheetOption(
                        value = palette.key,
                        label = palette.label,
                        description = palette.subtitle,
                    )
                },
                selected = activeAccentPalette.key,
                onSelect = { key ->
                    if (dynamicColor) prefs.dynamicColor().set(false)
                    prefs.accentPalette().set(key)
                },
                onDismiss = { showAccentSheet = false },
            )
        }

        if (showThemeSheet) {
            CmOptionPickerSheet(
                title = "主题模式",
                options = listOf(
                    CmSheetOption(value = "system", label = "跟随系统"),
                    CmSheetOption(value = "light", label = "浅色模式"),
                    CmSheetOption(value = "dark", label = "深色模式"),
                ),
                selected = themeMode,
                onSelect = { prefs.themeMode().set(it) },
                onDismiss = { showThemeSheet = false },
            )
        }

        if (showModeDialog) {
            ReaderOptionPickerDialog(
                title = "默认阅读模式",
                options = listOf(
                    0 to "条漫（连续下拉）",
                    1 to "从左到右翻页",
                    2 to "从右到左翻页",
                    3 to "垂直翻页",
                ),
                selected = readingModeVal,
                onSelect = { readerPrefs.defaultReadingMode().set(it) },
                onDismiss = { showModeDialog = false },
            )
        }

        if (showOrientationDialog) {
            ReaderOptionPickerDialog(
                title = "默认屏幕方向",
                options = listOf(
                    0 to "跟随系统",
                    1 to "锁定竖屏",
                    2 to "锁定横屏",
                ),
                selected = orientationVal,
                onSelect = { readerPrefs.defaultOrientation().set(it) },
                onDismiss = { showOrientationDialog = false },
            )
        }

        if (showMediaVisibilitySheet) {
            CmAdaptiveSheet(onDismissRequest = { showMediaVisibilitySheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CmSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "内容频道显示",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "关闭全部频道时，导航栏中的「频道」标签将自动隐藏；仅保留一项时将显示对应名称",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CmListGroup {
                        switchItem(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "隐藏全部扩展频道",
                            subtitle = "仅保留漫画发现、书架与我的",
                            checked = allMediaHidden,
                            onCheckedChange = { hideAll ->
                                prefs.setHideAllMedia(hideAll)
                            },
                        )
                        switchItem(
                            icon = Icons.Rounded.MenuBook,
                            title = "显示轻小说",
                            subtitle = "频道页、排行榜、搜索与书架中的轻小说",
                            checked = !effectiveHideNovel,
                            onCheckedChange = { show ->
                                prefs.setMediaChannelVisibility(
                                    hideNovel = !show,
                                    hideCartoon = effectiveHideCartoon,
                                    hidePortrait = effectiveHidePortrait,
                                )
                            },
                        )
                        switchItem(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "显示动画番剧",
                            subtitle = "频道页、搜索与书架中的动画番剧",
                            checked = !effectiveHideCartoon,
                            onCheckedChange = { show ->
                                prefs.setMediaChannelVisibility(
                                    hideNovel = effectiveHideNovel,
                                    hideCartoon = !show,
                                    hidePortrait = effectiveHidePortrait,
                                )
                            },
                        )
                        switchItem(
                            icon = Icons.Rounded.PhotoLibrary,
                            title = "显示写真画集",
                            subtitle = "频道页、搜索与书架中的写真画集",
                            checked = !effectiveHidePortrait,
                            onCheckedChange = { show ->
                                prefs.setMediaChannelVisibility(
                                    hideNovel = effectiveHideNovel,
                                    hideCartoon = effectiveHideCartoon,
                                    hidePortrait = !show,
                                )
                            },
                        )
                    }
                }
            }
        }
        if (showPrivacySheet) {
            CmAdaptiveSheet(onDismissRequest = { showPrivacySheet = false }) {
                val closeSheet = LocalCmSheetClose.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CmSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "数据与隐私说明",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "• 账号 Token 仅保存在本机私有偏好存储中，用于向拷贝漫画服务器验证登录身份。\n\n" +
                            "• 阅读历史、书架与下载文件保存在本机；开启云同步后仅在登录状态下与官方云端同步。\n\n" +
                            "• Token 登录验证失败会自动恢复此前的本地登录状态，不会注销原账号或顶掉其他设备登录。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = closeSheet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("知道了")
                    }
                }
            }
        }
        manualUpdateRelease?.let { release ->
            AppReleaseUpdateDialog(
                release = release,
                currentVersion = BuildConfig.VERSION_NAME,
                isAutoCheck = false,
                onDismiss = { manualUpdateRelease = null },
                onIgnoreVersion = { tag -> prefs.ignoredUpdateTag().set(tag) },
            )
        }

        manualUpdateError?.let { errMsg ->
            AppUpdateFailureDialog(
                message = errMsg,
                onDismiss = { manualUpdateError = null },
            )
        }
    }

    companion object {
        private const val AUTH_MODE_PASSWORD_ENTRY = 0
    }
}

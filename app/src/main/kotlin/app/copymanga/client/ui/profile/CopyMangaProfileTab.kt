package app.copymanga.client.ui.profile

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.bookshelf.BookshelfTab
import app.copymanga.client.ui.download.DownloadQueueScreen
import app.copymanga.client.ui.history.HistoryScreen
import app.copymanga.client.ui.settings.ReaderSettingsScreen
import app.copymanga.client.ui.settings.SettingsScreen
import app.copymanga.client.util.CmTab as VoyagerTab
import app.copymanga.client.util.CmTabScrollBus
import app.copymanga.client.util.collectAsState as collectPrefAsState
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.data.repository.BookshelfRepository
import app.copymanga.core.data.repository.CloudSyncProgress
import app.copymanga.core.data.repository.CloudSyncService
import app.copymanga.core.data.repository.DownloadRepository
import app.copymanga.core.data.repository.HistoryRepository
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmImmersiveTab
import app.copymanga.core.design.CmListGroup
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaQuickActionPill
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmIsDark
import app.copymanga.core.design.cmPressable
import app.copymanga.core.network.api.CopyMangaApiException
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.suspendRunCatching
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data object CopyMangaProfileTab : VoyagerTab, CmImmersiveTab {
    @Suppress("unused")
    private fun readResolve(): Any = CopyMangaProfileTab

    @Volatile
    private var lastSyncedToken: String = ""

    @Volatile
    private var lastSyncedAtMs: Long = 0L

    private const val MEMBER_SYNC_TTL_MS = 5 * 60 * 1000L

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            return TabOptions(
                index = 3u,
                title = "我的",
                icon = rememberVectorPainter(if (isSelected) Icons.Rounded.Person else Icons.Outlined.Person),
            )
        }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val tabNavigator = LocalTabNavigator.current
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val apiService: CopyMangaApiService = remember { koinGet() }
        val bookshelfRepo: BookshelfRepository = remember { koinGet() }
        val historyRepo: HistoryRepository = remember { koinGet() }
        val downloadRepo: DownloadRepository = remember { koinGet() }
        val cloudSyncService: CloudSyncService = remember { koinGet() }

        val token by preferences.token().collectPrefAsState()
        val nickname by preferences.nickname().collectPrefAsState()
        val username by preferences.username().collectPrefAsState()
        val avatar by preferences.avatar().collectPrefAsState()
        val isVip by preferences.isVip().collectPrefAsState()
        val vipInfo by preferences.vipInfo().collectPrefAsState()
        val ticketCount by preferences.ticketCount().collectPrefAsState()
        val activeHost by preferences.apiHost().collectPrefAsState()
        val region by preferences.region().collectPrefAsState()
        val hideMediaHub by preferences.hideMediaHub().collectPrefAsState()
        val incognitoMode by preferences.incognitoMode().collectPrefAsState()

        val favoriteCount by remember { bookshelfRepo.observeFavoriteCount() }.collectAsState(initial = 0L)
        val recentHistory by remember { historyRepo.observeRecent(limit = 500L) }.collectAsState(initial = emptyList())
        val allDownloads by remember { downloadRepo.observeAll() }.collectAsState(initial = emptyList())
        val activeDownloads by remember { downloadRepo.observeActive() }.collectAsState(initial = emptyList())

        var syncProgress by remember { mutableStateOf<CloudSyncProgress?>(null) }
        val isSyncing = syncProgress != null

        val bottomBarPadding = LocalCmBottomBarPadding.current
        val cm = MaterialTheme.cm
        val isDark = MaterialTheme.cmIsDark
        val windowLayout = LocalCmWindowLayout.current
        val useProfileTwoPane = windowLayout.useTwoPaneDetail
        val profileListState = rememberLazyListState()
        val tabletScrollState = rememberScrollState()

        LaunchedEffect(key, reducedMotion) {
            CmTabScrollBus.events.collect { eventKey ->
                if (eventKey == key) {
                    if (useProfileTwoPane) {
                        if (reducedMotion) tabletScrollState.scrollTo(0) else tabletScrollState.animateScrollTo(0)
                    } else {
                        if (reducedMotion) profileListState.scrollToItem(0) else profileListState.animateScrollToItem(0)
                    }
                }
            }
        }

        LaunchedEffect(token) {
            val now = System.currentTimeMillis()
            if (token.isNotBlank() && (token != lastSyncedToken || now - lastSyncedAtMs >= MEMBER_SYNC_TTL_MS)) {
                suspendRunCatching { apiService.getMemberInfo() }
                    .onSuccess {
                        lastSyncedToken = token
                        lastSyncedAtMs = System.currentTimeMillis()
                    }
                    .onFailure { err ->
                        if (err is CopyMangaApiException && err.code == 401) {
                            lastSyncedToken = ""
                            lastSyncedAtMs = 0L
                            preferences.clearSession()
                            feedback.show("登录状态已过期，请重新登录")
                        }
                    }
            }
        }

        val loggedIn = token.isNotBlank()
        val cleanHost = remember(activeHost) {
            activeHost
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .ifBlank { "默认节点" }
        }

        fun triggerCloudSync() {
            if (!loggedIn) {
                navigator.pushOnce(CopyMangaAuthScreen())
                return
            }
            if (isSyncing) return
            scope.launch {
                syncProgress = CloudSyncProgress("准备同步云端数据…", 0.05f)
                suspendRunCatching {
                    cloudSyncService.syncAll { progress ->
                        syncProgress = progress
                    }
                }.onSuccess { summary ->
                    syncProgress = null
                    val totalChanged = summary.pulledToLocal + summary.pushedToCloud + summary.historyMerged
                    val msg = if (totalChanged == 0) {
                        "云端与本地数据已是最新"
                    } else {
                        "同步完成：拉取 ${summary.pulledToLocal} · 上传 ${summary.pushedToCloud} · 历史 ${summary.historyMerged}"
                    }
                    feedback.show(msg)
                }.onFailure { err ->
                    syncProgress = null
                    feedback.show("同步失败：${err.message ?: "请检查网络"}")
                }
            }
        }

        val headerContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "我的",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                CmIconButton(
                    icon = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDark) "切换浅色模式" else "切换深色模式",
                    onClick = {
                        preferences.themeMode().set(if (isDark) "light" else "dark")
                    },
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                CmIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "应用设置",
                    onClick = { navigator.pushOnce(SettingsScreen()) },
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        val accountHeroContent: @Composable () -> Unit = {
            val heroShape = RoundedCornerShape(CmRadius.lg)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(cardContainerColor())
                    .border(0.5.dp, cardBorderColor(), heroShape)
                    .cmPressable(enabled = loggedIn, pressedScale = 0.99f) {
                        navigator.pushOnce(ProfileEditScreen())
                    },
            ) {
                val supportsRenderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                if (loggedIn && avatar.isNotBlank()) {
                    val avatarBackdropRequest = remember(avatar, isDark) {
                        ImageRequest.Builder(context)
                            .data(avatar)
                            .size(96, 96)
                            .build()
                    }
                    AsyncImage(
                        model = avatarBackdropRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                scaleX = 1.25f
                                scaleY = 1.25f
                                alpha = if (supportsRenderBlur) {
                                    if (isDark) 0.22f else 0.14f
                                } else {
                                    if (isDark) 0.12f else 0.08f
                                }
                            }
                            .then(if (supportsRenderBlur) Modifier.blur(28.dp) else Modifier),
                    )
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.36f else 0.45f),
                                    cardContainerColor().copy(alpha = 0.92f),
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CmSpace.md),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .border(
                                    width = if (loggedIn && isVip) 2.dp else 1.5.dp,
                                    color = if (loggedIn && isVip) cm.gold else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    shape = CircleShape,
                                ),
                        ) {
                            if (loggedIn && avatar.isNotBlank()) {
                                AsyncImage(
                                    model = avatar,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (loggedIn) nickname.ifBlank { username } else "欢迎来到 Koma",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (loggedIn && isVip) {
                                    Surface(
                                        shape = CircleShape,
                                        color = cm.gold,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = cm.onMedalDark,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Text(
                                                text = "VIP",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = cm.onMedalDark,
                                            )
                                        }
                                    }
                                }
                                if (loggedIn && ticketCount.isNotBlank() && ticketCount != "0") {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = "礼券 $ticketCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (loggedIn) {
                                    if (isVip && vipInfo.isNotBlank()) vipInfo
                                    else if (username.isNotBlank()) "@$username · 点击编辑资料"
                                    else "已登录 · 点击编辑个人资料"
                                } else if (hideMediaHub) {
                                    "登录后可双向同步书架、发表评论与吐槽"
                                } else {
                                    "登录后可双向同步书架、历史与跨设备记录"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (loggedIn) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Live Local Stats Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileStatPill(
                            label = "本地书架",
                            value = favoriteCount.toString(),
                            onClick = { tabNavigator.current = BookshelfTab },
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatPill(
                            label = "阅读记录",
                            value = recentHistory.size.toString(),
                            onClick = { navigator.pushOnce(HistoryScreen()) },
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatPill(
                            label = "离线缓存",
                            value = allDownloads.size.toString(),
                            onClick = { navigator.pushOnce(DownloadQueueScreen) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (!loggedIn) {
                        Button(
                            onClick = { navigator.pushOnce(CopyMangaAuthScreen()) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "登录 / 注册拷贝账号",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        }

        val quickGridContent: @Composable () -> Unit = {
            Surface(
                shape = RoundedCornerShape(CmRadius.lg),
                color = cardContainerColor(),
                border = BorderStroke(0.5.dp, cardBorderColor()),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CopyMangaQuickActionPill(
                        label = "云端书架",
                        icon = Icons.Rounded.CloudDone,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { navigator.pushOnce(CloudBookshelfScreen(isHistoryMode = false)) },
                        modifier = Modifier.weight(1f),
                    )
                    CopyMangaQuickActionPill(
                        label = "云端历史",
                        icon = Icons.Rounded.History,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { navigator.pushOnce(CloudBookshelfScreen(isHistoryMode = true)) },
                        modifier = Modifier.weight(1f),
                    )
                    CopyMangaQuickActionPill(
                        label = if (activeDownloads.isNotEmpty()) "下载 (${activeDownloads.size})" else "离线下载",
                        icon = Icons.Rounded.Download,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { navigator.pushOnce(DownloadQueueScreen) },
                        modifier = Modifier.weight(1f),
                    )
                    CopyMangaQuickActionPill(
                        label = "线路测速",
                        icon = Icons.Rounded.Speed,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { navigator.pushOnce(LineSettingsScreen()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        val syncBannerContent: @Composable () -> Unit = {
            AnimatedVisibility(visible = syncProgress != null) {
                val prog = syncProgress ?: return@AnimatedVisibility
                Surface(
                    shape = RoundedCornerShape(CmRadius.lg),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.32f else 0.52f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${(prog.fraction.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { prog.fraction.coerceIn(0f, 1f) },
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )
                    }
                }
            }
        }

        val dataGroupContent: @Composable () -> Unit = {
            CmListGroup(title = "数据与阅读") {
                item(
                    icon = Icons.Rounded.History,
                    title = "本地阅读历史",
                    subtitle = if (hideMediaHub) "本地漫画浏览记录时间轴" else "漫画、轻小说、动画、写真统一时间轴",
                    trailingValue = if (recentHistory.isNotEmpty()) "${recentHistory.size} 条" else null,
                    onClick = { navigator.pushOnce(HistoryScreen()) },
                )
                item(
                    icon = Icons.Rounded.Sync,
                    title = "双向云端同步",
                    subtitle = when {
                        isSyncing -> syncProgress?.stage ?: "正在同步…"
                        loggedIn -> "一键双向合并本地与云端书架及历史"
                        else -> "登录后即可跨设备同步书架与历史"
                    },
                    trailingValue = if (isSyncing) "同步中" else null,
                    enabled = !isSyncing,
                    onClick = { triggerCloudSync() },
                )
                item(
                    icon = Icons.Rounded.Download,
                    title = "离线下载管理",
                    subtitle = if (activeDownloads.isNotEmpty()) {
                        "正在下载 ${activeDownloads.size} 项任务"
                    } else {
                        "查看已缓存章节与下载队列"
                    },
                    trailingValue = if (allDownloads.isNotEmpty()) "${allDownloads.size} 项" else null,
                    onClick = { navigator.pushOnce(DownloadQueueScreen) },
                )
            }
        }

        val preferencesGroupContent: @Composable () -> Unit = {
            CmListGroup(title = "快捷偏好") {
                switchItem(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "无痕阅读模式",
                    subtitle = "开启后不记录本地阅读历史",
                    checked = incognitoMode,
                    onCheckedChange = { enabled ->
                        preferences.incognitoMode().set(enabled)
                        feedback.show(if (enabled) "已开启无痕阅读" else "已关闭无痕阅读")
                    },
                )
                item(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "阅读器设置",
                    subtitle = "翻页方式、智能识别漫种、双页与画质",
                    onClick = { navigator.pushOnce(ReaderSettingsScreen()) },
                )
                item(
                    icon = Icons.Rounded.Dns,
                    title = "线路与网络",
                    subtitle = "当前节点 · $cleanHost",
                    trailingValue = if (region == "1") "大陆线路" else "海外线路",
                    onClick = { navigator.pushOnce(LineSettingsScreen()) },
                )
                item(
                    icon = Icons.Rounded.Settings,
                    title = "更多应用设置",
                    subtitle = "外观配色、频道显示、隐私锁与本地备份",
                    onClick = { navigator.pushOnce(SettingsScreen()) },
                )
            }
        }

        if (useProfileTwoPane) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding(),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxSize()
                        .verticalScroll(tabletScrollState)
                        .padding(horizontal = windowLayout.horizontalPadding, vertical = CmSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    headerContent()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            accountHeroContent()
                            quickGridContent()
                        }
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            syncBannerContent()
                            dataGroupContent()
                            preferencesGroupContent()
                        }
                    }
                    Spacer(Modifier.height(bottomBarPadding))
                }
            }
        } else {
            LazyColumn(
                state = profileListState,
                contentPadding = PaddingValues(
                    start = windowLayout.horizontalPadding,
                    end = windowLayout.horizontalPadding,
                    top = 8.dp,
                    bottom = bottomBarPadding + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding(),
            ) {
                item(key = "profile_page_header") { headerContent() }
                item(key = "account_card") { accountHeroContent() }
                item(key = "quick_grid") { quickGridContent() }
                if (syncProgress != null) {
                    item(key = "sync_banner") { syncBannerContent() }
                }
                item(key = "data_group") { dataGroupContent() }
                item(key = "preferences_group") { preferencesGroupContent() }
            }
        }
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CmRadius.sm)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.86f),
        border = BorderStroke(0.5.dp, cardBorderColor()),
        modifier = modifier
            .clip(shape)
            .cmPressable(pressedScale = 0.97f, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

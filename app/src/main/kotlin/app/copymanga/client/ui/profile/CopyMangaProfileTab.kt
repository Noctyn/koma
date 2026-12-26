package app.copymanga.client.ui.profile

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.copymanga.client.ui.design.cmIsDark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import app.copymanga.client.util.asState
import app.copymanga.client.util.isTabletUi
import app.copymanga.core.network.api.CopyMangaApiException
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.suspendRunCatching
import app.copymanga.client.ui.components.CmImmersiveTab
import app.copymanga.client.ui.components.CmListGroup
import app.copymanga.client.ui.components.CopyMangaQuickActionPill
import app.copymanga.client.ui.components.LocalCmBottomBarPadding
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.ui.download.DownloadQueueScreen
import app.copymanga.client.ui.history.HistoryScreen
import app.copymanga.client.ui.settings.ReaderSettingsScreen
import app.copymanga.client.ui.settings.SettingsScreen
import app.copymanga.client.util.toast
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.CmTab as VoyagerTab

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

    override suspend fun onReselect(navigator: Navigator) {
        navigator.push(SettingsScreen())
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val apiService: CopyMangaApiService = remember { koinGet() }

        val token by remember { preferences.token().asState(scope) }
        val nickname by remember { preferences.nickname().asState(scope) }
        val username by remember { preferences.username().asState(scope) }
        val avatar by remember { preferences.avatar().asState(scope) }
        val isVip by remember { preferences.isVip().asState(scope) }
        val vipInfo by remember { preferences.vipInfo().asState(scope) }
        val ticketCount by remember { preferences.ticketCount().asState(scope) }
        val activeHost by remember { preferences.apiHost().asState(scope) }
        val hideMediaHub by remember { preferences.hideMediaHub().asState(scope) }

        val bottomBarPadding = LocalCmBottomBarPadding.current
        val cm = MaterialTheme.cm
        val isDark = MaterialTheme.cmIsDark
        val isTablet = isTabletUi()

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
                            context.toast("登录状态已过期，请重新登录")
                        }
                    }
            }
        }

        val loggedIn = token.isNotBlank()
        val accountHeroContent: @Composable () -> Unit = {
            val heroShape = RoundedCornerShape(CmRadius.lg)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(0.75.dp, cm.glassStroke, heroShape)
                    .cmPressable(pressedScale = 0.985f) {
                        if (loggedIn) {
                            navigator.push(ProfileEditScreen())
                        } else {
                            navigator.push(CopyMangaAuthScreen())
                        }
                    },
            ) {
                val supportsRenderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                if (loggedIn && avatar.isNotBlank()) {
                    val avatarBackdropRequest = remember(avatar, context) {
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
                                    if (isDark) 0.28f else 0.20f
                                } else {
                                    if (isDark) 0.14f else 0.10f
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
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.65f else 0.80f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.45f else 0.62f),
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                                .border(2.dp, cm.glassStroke, CircleShape),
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
                                    modifier = Modifier.size(54.dp),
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (loggedIn) nickname.ifBlank { username } else "欢迎来到拷贝漫画",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color(0xFF1A1408),
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = "VIP",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color(0xFF1A1408),
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (loggedIn) {
                                    if (isVip && vipInfo.isNotBlank()) vipInfo else "已登录 · 点击编辑资料"
                                } else if (hideMediaHub) {
                                    "同步云端漫画书架、浏览历史、发表评论与吐槽"
                                } else {
                                    "同步云端书架、四类浏览历史、发表评论与吐槽"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (loggedIn) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    if (loggedIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ProfileStatPill(
                                label = "礼券",
                                value = ticketCount.ifBlank { "0" },
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatPill(
                                label = "会员",
                                value = if (isVip) "VIP" else "普通",
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatPill(
                                label = "节点",
                                value = activeHost.removePrefix("https://").substringBefore("."),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Button(
                            onClick = { navigator.push(CopyMangaAuthScreen()) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                        ) {
                            Text(
                                text = "登录 / 注册账号",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        val quickGridContent: @Composable () -> Unit = {
            val gridShape = RoundedCornerShape(CmRadius.lg)
            Surface(
                shape = gridShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, cm.cardBorder, gridShape),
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
                        onClick = { navigator.push(CloudBookshelfScreen(isHistoryMode = false)) },
                        modifier = Modifier.weight(1f),
                    )
                    CopyMangaQuickActionPill(
                        label = "云端历史",
                        icon = Icons.Rounded.History,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { navigator.push(CloudBookshelfScreen(isHistoryMode = true)) },
                        modifier = Modifier.weight(1f),
                    )
                    CopyMangaQuickActionPill(
                        label = "离线下载",
                        icon = Icons.Rounded.Download,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { navigator.push(DownloadQueueScreen) },
                        modifier = Modifier.weight(1f),
                    )
                    CopyMangaQuickActionPill(
                        label = "线路测速",
                        icon = Icons.Rounded.Speed,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        onClick = { navigator.push(LineSettingsScreen()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        val readingGroupContent: @Composable () -> Unit = {
            val cs = MaterialTheme.colorScheme
            CmListGroup(title = "阅读记录") {
                item(
                    icon = Icons.Rounded.History,
                    title = "本地阅读历史",
                    subtitle = if (hideMediaHub) "本地漫画浏览记录时间轴" else "漫画、轻小说、动画、写真统一时间轴",
                    iconTint = cs.tertiary,
                    onClick = { navigator.push(HistoryScreen()) },
                )
            }
        }

        val settingsGroupContent: @Composable () -> Unit = {
            val cs = MaterialTheme.colorScheme
            CmListGroup(title = "应用与偏好") {
                item(
                    icon = Icons.Rounded.Tune,
                    title = "漫画阅读器设置",
                    subtitle = "阅读模式、缩放双页、条漫留白、热区与护眼滤镜",
                    iconTint = cs.secondary,
                    onClick = { navigator.push(ReaderSettingsScreen()) },
                )
                item(
                    icon = Icons.Rounded.Settings,
                    title = "应用设置",
                    subtitle = "外观与毛玻璃、网络画质、清理缓存与关于",
                    iconTint = cs.primary,
                    onClick = { navigator.push(SettingsScreen()) },
                )
            }
        }

        if (isTablet) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CmSpace.xl, vertical = CmSpace.lg),
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        accountHeroContent()
                        quickGridContent()
                    }
                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        readingGroupContent()
                        settingsGroupContent()
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = CmSpace.md,
                    end = CmSpace.md,
                    top = 12.dp,
                    bottom = bottomBarPadding + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding(),
            ) {
                item(key = "account_card") { accountHeroContent() }
                item(key = "quick_grid") { quickGridContent() }
                item(key = "reading_group") { readingGroupContent() }
                item(key = "settings_group") { settingsGroupContent() }
            }
        }
    }
}

@Composable
private fun ProfileStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(CmRadius.sm),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.42f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            )
        }
    }
}

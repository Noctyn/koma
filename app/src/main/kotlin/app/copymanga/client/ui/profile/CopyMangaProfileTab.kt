package app.copymanga.client.ui.profile

import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor

import app.copymanga.client.util.collectAsState
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.copymanga.core.design.cmIsDark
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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import app.copymanga.client.ui.download.DownloadQueueScreen
import app.copymanga.client.ui.history.HistoryScreen
import app.copymanga.client.ui.settings.SettingsScreen
import app.copymanga.client.util.CmTab as VoyagerTab
import app.copymanga.client.util.CmTabScrollBus
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmImmersiveTab
import app.copymanga.core.design.CmListGroup
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaQuickActionPill
import app.copymanga.core.design.LocalCmBottomBarPadding
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmPressable
import app.copymanga.core.network.api.CopyMangaApiException
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.suspendRunCatching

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
        val context = androidx.compose.ui.platform.LocalContext.current
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val apiService: CopyMangaApiService = remember { koinGet() }

        val token by preferences.token().collectAsState()
        val nickname by preferences.nickname().collectAsState()
        val username by preferences.username().collectAsState()
        val avatar by preferences.avatar().collectAsState()
        val isVip by preferences.isVip().collectAsState()
        val vipInfo by preferences.vipInfo().collectAsState()
        val ticketCount by preferences.ticketCount().collectAsState()
        val activeHost by preferences.apiHost().collectAsState()
        val hideMediaHub by preferences.hideMediaHub().collectAsState()

        val bottomBarPadding = LocalCmBottomBarPadding.current
        val cm = MaterialTheme.cm
        val isDark = MaterialTheme.cmIsDark
        val windowLayout = app.copymanga.core.design.LocalCmWindowLayout.current
        val isTablet = windowLayout.isTablet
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
        val headerContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "我的",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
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
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(0.5.dp, cm.cardBorder, heroShape)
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
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.68f else 0.85f),
                                    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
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
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .border(2.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape),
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
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = cm.onMedalDark,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = "VIP",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = cm.onMedalDark,
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (loggedIn) {
                                    if (isVip && vipInfo.isNotBlank()) vipInfo else "已登录 · 点击卡片编辑个人资料"
                                } else if (hideMediaHub) {
                                    "登录后可同步云端漫画书架、发表评论与吐槽"
                                } else {
                                    "登录后可同步云端书架、发表评论与跨设备记录"
                                },
                                style = MaterialTheme.typography.bodyMedium,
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
                                value = activeHost.removePrefix("https://").substringBefore(".").ifBlank { "默认" },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Button(
                            onClick = { navigator.pushOnce(CopyMangaAuthScreen()) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                        ) {
                            Text(
                                text = "登录 / 注册账号",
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
                border = androidx.compose.foundation.BorderStroke(0.5.dp, cardBorderColor()),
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
                        label = "离线下载",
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

        val readingGroupContent: @Composable () -> Unit = {
            CmListGroup(title = "阅读记录") {
                item(
                    icon = Icons.Rounded.History,
                    title = "本地阅读历史",
                    subtitle = if (hideMediaHub) "本地漫画浏览记录时间轴" else "漫画、轻小说、动画、写真统一时间轴",
                    onClick = { navigator.pushOnce(HistoryScreen()) },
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
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    headerContent()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            accountHeroContent()
                        }
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            quickGridContent()
                            readingGroupContent()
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
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding(),
            ) {
                item(key = "profile_page_header") { headerContent() }
                item(key = "account_card") { accountHeroContent() }
                item(key = "quick_grid") { quickGridContent() }
                item(key = "reading_group") { readingGroupContent() }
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
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

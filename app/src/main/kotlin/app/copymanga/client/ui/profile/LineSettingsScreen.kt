package app.copymanga.client.ui.profile

import androidx.compose.material3.ExperimentalMaterial3Api
import app.copymanga.client.util.CmCenteredPane

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.LineLatencyResult
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.CmSwitchRow
import app.copymanga.core.design.cmSegmentedShape
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.cm
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.design.cmPressable
import app.copymanga.client.util.koinGet
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class LineSettingsScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val apiService: CopyMangaApiService = remember { koinGet() }
        val lineManager: CopyMangaLineManager = apiService.lineManager
        val cm = MaterialTheme.cm
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        var activeHost by remember { mutableStateOf(preferences.apiHost().get()) }
        var customHost by remember { mutableStateOf(preferences.customApiHost().get()) }
        var customImageHost by remember { mutableStateOf(preferences.imageHost().get()) }
        var customHostError by remember { mutableStateOf<String?>(null) }
        var customImageHostError by remember { mutableStateOf<String?>(null) }
        var region by remember { mutableStateOf(preferences.region().get()) }
        var useWebp by remember { mutableStateOf(preferences.useWebp().get()) }
        var quality by remember { mutableStateOf(preferences.imageQuality().get()) }
        var hosts by remember { mutableStateOf(lineManager.getAllCandidateHosts()) }
        var latencies by remember { mutableStateOf<Map<String, LineLatencyResult>>(emptyMap()) }
        var testing by remember { mutableStateOf(false) }
        var probeJob by remember { mutableStateOf<Job?>(null) }

        fun runLatencyTest() {
            if (testing) return
            probeJob?.cancel()
            probeJob = scope.launch {
                testing = true
                try {
                    val initialHosts = lineManager.getAllCandidateHosts()
                    hosts = initialHosts
                    val probed = initialHosts.toMutableSet()
                    coroutineScope {
                        initialHosts.forEach { h ->
                            launch {
                                val r = lineManager.measureHostLatency(h)
                                latencies = latencies + (h to r)
                            }
                        }
                        launch {
                            runCatching { apiService.getNetworkConfig() }
                            val refreshed = lineManager.getAllCandidateHosts()
                            hosts = refreshed
                            val newlyDiscovered = refreshed.filter { probed.add(it) }
                            newlyDiscovered.forEach { h ->
                                launch {
                                    val r = lineManager.measureHostLatency(h)
                                    latencies = latencies + (h to r)
                                }
                            }
                        }
                    }
                } finally {
                    testing = false
                }
            }
        }

        LaunchedEffect(Unit) {
            runLatencyTest()
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "线路、画质与 CDN",
                    onBack = if (navigator.canPop) ({ navigator.pop() }) else null,
                    scrollBehavior = scrollBehavior,
                    contentMaxWidth = 760.dp,
                    actions = {
                        IconButton(onClick = ::runLatencyTest, enabled = !testing) {
                            if (testing) {
                                CmLoading(size = 20.dp)
                            } else {
                                Icon(Icons.Rounded.Speed, contentDescription = "重新测速全部线路")
                            }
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
                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = testing,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        LinearProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                        )
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(CmSpace.md),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .imePadding(),
                    ) {
                        item(key = "region_quality") {
                            CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(CmSpace.md),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "网络区域与画质",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )

                                    CmSegmentedTabs(
                                        tabs = listOf("海外加速路线", "大陆直连路线"),
                                        selectedIndex = if (region == "1") 1 else 0,
                                        onSelect = { idx ->
                                            val next = if (idx == 1) "1" else "0"
                                            region = next
                                            preferences.region().set(next)
                                        },
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "漫画图片清晰度",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        CmSegmentedTabs(
                                            tabs = CopyMangaConstants.IMAGE_QUALITIES.map { q ->
                                                if (q == "raw") "原图" else "${q}px"
                                            },
                                            selectedIndex = CopyMangaConstants.IMAGE_QUALITIES.indexOf(quality).coerceAtLeast(0),
                                            onSelect = { idx ->
                                                val q = CopyMangaConstants.IMAGE_QUALITIES[idx]
                                                quality = q
                                                preferences.imageQuality().set(q)
                                            },
                                        )
                                    }
                                }
                                CmSwitchRow(
                                    title = "优先加载 WebP",
                                    subtitle = "更省流量且加载更快",
                                    checked = useWebp,
                                    onCheckedChange = {
                                        useWebp = it
                                        preferences.useWebp().set(it)
                                    },
                                    modifier = Modifier.padding(horizontal = CmSpace.sm, vertical = 2.dp),
                                )
                            }
                        }

                        item(key = "api_hosts_title") {
                            Text(
                                text = "API 服务器线路（点击切换）",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }

                        itemsIndexed(
                            hosts,
                            key = { _, h -> h },
                            contentType = { _, _ -> "api_host_row" },
                        ) { idx, host ->
                            val isSelected = activeHost.equals(host, ignoreCase = true) && customHost.isBlank()
                            val lat = latencies[host]
                            val itemShape = cmSegmentedShape(idx, hosts.size)
                            val (statusText, targetStatusColor) = when {
                                lat == null && testing -> "测速中…" to MaterialTheme.colorScheme.onSurfaceVariant
                                lat == null -> "待测速" to MaterialTheme.colorScheme.onSurfaceVariant
                                lat.reachable && (lat.latencyMs ?: 9999) < 300 -> "${lat.latencyMs} ms" to cm.latencyGood
                                lat.reachable && (lat.latencyMs ?: 9999) < 800 -> "${lat.latencyMs} ms" to cm.latencyMedium
                                lat.reachable -> "${lat.latencyMs} ms" to cm.latencyBad
                                else -> "连接超时" to cm.latencyBad
                            }
                            val animatedStatusColor by animateColorAsState(
                                targetValue = targetStatusColor,
                                animationSpec = tween(if (reducedMotion) 80 else 220),
                                label = "latencyBadgeColor",
                            )
                            val containerColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                animationSpec = tween(if (reducedMotion) 80 else 180),
                                label = "lineItemBg",
                            )

                            Surface(
                                shape = itemShape,
                                color = containerColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        cmItemFadeSpec(reducedMotion),
                                        cmItemPlacementSpec(reducedMotion),
                                        cmItemFadeSpec(reducedMotion),
                                    )
                                    .semantics { selected = isSelected }
                                    .clip(itemShape)
                                    .border(
                                        width = if (isSelected) 1.dp else 0.5.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        } else {
                                            cm.cardBorder
                                        },
                                        shape = itemShape,
                                    )
                                    .cmPressable(pressedScale = 0.99f) {
                                        customHost = ""
                                        customHostError = null
                                        preferences.customApiHost().set("")
                                        activeHost = host
                                        preferences.apiHost().set(host)
                                        feedback.show("已切换线路：${host.removePrefix("https://")}")
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = host.removePrefix("https://"),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = animatedStatusColor.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = animatedStatusColor,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "custom_override") {
                            CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(CmSpace.md),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "自定义域名 / 反代节点（高级）",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    OutlinedTextField(
                                        value = customHost,
                                        onValueChange = { input ->
                                            customHost = input
                                            val trimmed = input.trim()
                                            customHostError = if (trimmed.isEmpty() || CopyMangaLineManager.isValidHostInput(trimmed)) {
                                                null
                                            } else {
                                                "请输入有效的 API 域名或 https:// 地址"
                                            }
                                        },
                                        label = { Text("自定义 API 域名（留空使用上方预设）") },
                                        placeholder = { Text("https://api.example.com") },
                                        isError = customHostError != null,
                                        supportingText = {
                                            AnimatedVisibility(visible = customHostError != null) {
                                                Text(customHostError.orEmpty(), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Uri,
                                            imeAction = ImeAction.Done,
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                                        shape = RoundedCornerShape(CmRadius.md),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = customImageHost,
                                        onValueChange = { input ->
                                            customImageHost = input
                                            val trimmed = input.trim()
                                            customImageHostError = if (trimmed.isEmpty() || CopyMangaLineManager.isValidHostInput(trimmed)) {
                                                null
                                            } else {
                                                "请输入有效的图片 CDN 域名或 https:// 地址"
                                            }
                                        },
                                        label = { Text("自定义图片 CDN 域名（可选）") },
                                        isError = customImageHostError != null,
                                        supportingText = {
                                            AnimatedVisibility(visible = customImageHostError != null) {
                                                Text(customImageHostError.orEmpty(), color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Uri,
                                            imeAction = ImeAction.Done,
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                                        shape = RoundedCornerShape(CmRadius.md),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = {
                                            val trimmedApi = customHost.trim()
                                            val trimmedImage = customImageHost.trim()
                                            val apiValid = CopyMangaLineManager.isValidHostInput(trimmedApi)
                                            val imageValid = CopyMangaLineManager.isValidHostInput(trimmedImage)
                                            customHostError = if (apiValid) null else "请输入有效的 API 域名或 URL"
                                            customImageHostError = if (imageValid) null else "请输入有效的图片 CDN 域名或 URL"
                                            if (!apiValid || !imageValid) {
                                                feedback.show("自定义域名格式不正确，请检查后重试")
                                                return@Button
                                            }
                                            preferences.customApiHost().set(trimmedApi)
                                            preferences.imageHost().set(trimmedImage)
                                            keyboardController?.hide()
                                            feedback.show("自定义域名配置已保存")
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                    ) {
                                        Text("保存自定义节点", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

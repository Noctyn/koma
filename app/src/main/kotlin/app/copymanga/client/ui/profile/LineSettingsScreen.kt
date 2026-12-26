package app.copymanga.client.ui.profile

import app.copymanga.client.util.CmCenteredPane

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaLineManager
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.core.LineLatencyResult
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.cmSegmentedShape
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.util.toast
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

class LineSettingsScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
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
        var autoSync by remember { mutableStateOf(preferences.autoSyncCloudBookshelf().get()) }
        var hosts by remember { mutableStateOf(lineManager.getAllCandidateHosts()) }
        var latencies by remember { mutableStateOf<Map<String, LineLatencyResult>>(emptyMap()) }
        var testing by remember { mutableStateOf(false) }
        var probeJob by remember { mutableStateOf<Job?>(null) }

        fun runLatencyTest() {
            probeJob?.cancel()
            probeJob = scope.launch {
                testing = true
                latencies = emptyMap()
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
                    title = "线路与画质",
                    onBack = if (navigator.canPop) ({ navigator.pop() }) else null,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = ::runLatencyTest) {
                            if (testing) {
                                CmLoading(size = 22.dp)
                            } else {
                                Icon(Icons.Rounded.Speed, contentDescription = "测速")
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
            LazyColumn(
                contentPadding = PaddingValues(CmSpace.md),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "region_quality") {
                    val cardShape = RoundedCornerShape(CmRadius.lg)
                    Surface(
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, cm.cardBorder, cardShape),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = "网络区域与画质",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "漫画图片清晰度",
                                    style = MaterialTheme.typography.labelLarge,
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("优先加载 WebP", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    Text(
                                        "更省流量且加载更快",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = useWebp,
                                    onCheckedChange = {
                                        useWebp = it
                                        preferences.useWebp().set(it)
                                    },
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("收藏时自动同步拷贝云书架", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                    Text(
                                        "登录拷贝账号后双向保持一致",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = autoSync,
                                    onCheckedChange = {
                                        autoSync = it
                                        preferences.autoSyncCloudBookshelf().set(it)
                                    },
                                )
                            }
                        }
                    }
                }

                item(key = "api_hosts_title") {
                    Text(
                        text = "API 服务器线路（点击切换）",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                itemsIndexed(hosts, key = { _, h -> h }) { idx, host ->
                    val isSelected = activeHost.equals(host, ignoreCase = true) && customHost.isBlank()
                    val lat = latencies[host]
                    val itemShape = cmSegmentedShape(idx, hosts.size)
                    val (statusText, statusColor) = when {
                        lat == null && testing -> "测速中…" to MaterialTheme.colorScheme.onSurfaceVariant
                        lat == null -> "待测速" to MaterialTheme.colorScheme.onSurfaceVariant
                        lat.reachable && (lat.latencyMs ?: 9999) < 300 -> "${lat.latencyMs} ms" to cm.latencyGood
                        lat.reachable && (lat.latencyMs ?: 9999) < 800 -> "${lat.latencyMs} ms" to cm.latencyMedium
                        lat.reachable -> "${lat.latencyMs} ms" to cm.latencyBad
                        else -> "连接超时" to cm.latencyBad
                    }

                    Surface(
                        shape = itemShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .border(
                                width = if (isSelected) 1.dp else 0.5.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else cm.cardBorder,
                                shape = itemShape,
                            )
                            .cmPressable(pressedScale = 0.985f) {
                                customHost = ""
                                customHostError = null
                                preferences.customApiHost().set("")
                                activeHost = host
                                preferences.apiHost().set(host)
                                context.toast("已切换线路：$host")
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = host.removePrefix("https://"),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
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
                    val cardShape = RoundedCornerShape(CmRadius.lg)
                    Surface(
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, cm.cardBorder, cardShape),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "自定义域名 / 反代节点（高级）",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            OutlinedTextField(
                                value = customHost,
                                onValueChange = {
                                    customHost = it
                                    customHostError = null
                                },
                                label = { Text("自定义 API 域名（留空使用上方预设）") },
                                placeholder = { Text("https://api.copy202602.com") },
                                isError = customHostError != null,
                                supportingText = customHostError?.let { err -> { Text(err) } },
                                singleLine = true,
                                shape = RoundedCornerShape(CmRadius.md),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = customImageHost,
                                onValueChange = {
                                    customImageHost = it
                                    customImageHostError = null
                                },
                                label = { Text("自定义图片 CDN 域名（可选）") },
                                isError = customImageHostError != null,
                                supportingText = customImageHostError?.let { err -> { Text(err) } },
                                singleLine = true,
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
                                        context.toast("自定义域名格式不正确，请检查后重试")
                                        return@Button
                                    }
                                    preferences.customApiHost().set(trimmedApi)
                                    preferences.imageHost().set(trimmedImage)
                                    context.toast("自定义域名配置已保存")
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Text("保存自定义节点", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

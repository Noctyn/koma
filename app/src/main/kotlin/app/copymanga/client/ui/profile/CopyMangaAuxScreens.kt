package app.copymanga.client.ui.profile

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.FeedbackItemDto
import app.copymanga.core.network.dto.GameItemDto
import app.copymanga.core.network.dto.GoodsItemDto
import app.copymanga.core.network.dto.OrderItemDto
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmSegmentedTabs
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.design.cmPressable
import app.copymanga.client.util.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.copymanga.client.util.koinGet

class FeedbackScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val preferences: CopyMangaPreferences = remember { koinGet() }

        var feedbacks by remember { mutableStateOf<List<FeedbackItemDto>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var input by remember { mutableStateOf("") }
        var submitting by remember { mutableStateOf(false) }

        fun reload() {
            if (!preferences.isLoggedIn()) {
                isLoading = false
                error = null
                return
            }
            scope.launch {
                isLoading = true
                error = null
                runCatching { apiService.getFeedbacks() }
                    .onSuccess {
                        feedbacks = it.list
                        isLoading = false
                    }
                    .onFailure {
                        error = it.message ?: "加载反馈记录失败"
                        isLoading = false
                    }
            }
        }

        LaunchedEffect(Unit) { reload() }

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "留言板与反馈",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(CmSpace.md),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("提交问题反馈或建议") },
                    minLines = 3,
                    shape = RoundedCornerShape(CmRadius.md),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = !submitting && input.isNotBlank(),
                    shape = CircleShape,
                    onClick = {
                        if (!preferences.isLoggedIn()) {
                            context.toast("请先登录拷贝漫画账号")
                            return@Button
                        }
                        scope.launch {
                            submitting = true
                            runCatching { apiService.submitFeedback(type = 1, content = input.trim()) }
                                .onSuccess {
                                    input = ""
                                    submitting = false
                                    context.toast("反馈已提交")
                                    reload()
                                }
                                .onFailure {
                                    submitting = false
                                    context.toast(it.message ?: "提交失败")
                                }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("提交反馈", fontWeight = FontWeight.Bold)
                }

                Text("历史反馈记录", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                when {
                    isLoading -> {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CmLoading()
                        }
                    }
                    error != null -> {
                        CopyMangaErrorView(
                            message = error.orEmpty(),
                            onRetry = { reload() },
                        )
                    }
                    feedbacks.isEmpty() -> {
                        CopyMangaEmptyView("暂无反馈记录")
                    }
                    else -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(feedbacks, key = { it.id }) { fb ->
                                val fbShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = fbShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, MaterialTheme.cm.cardBorder, fbShape),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(fb.content, style = MaterialTheme.typography.bodyMedium)
                                        Text(fb.datetimeCreated, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (!fb.reply.isNullOrBlank()) {
                                            Text(
                                                text = "官方回复：${fb.reply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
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
}

class GamesScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val apiService: CopyMangaApiService = remember { koinGet() }
        var games by remember { mutableStateOf<List<GameItemDto>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var retryTrigger by remember { mutableIntStateOf(0) }

        LaunchedEffect(retryTrigger) {
            isLoading = true
            error = null
            runCatching { apiService.getGames() }
                .onSuccess {
                    games = it.list
                    isLoading = false
                }
                .onFailure {
                    error = it.message ?: "加载游戏列表失败"
                    isLoading = false
                }
        }

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "游戏中心",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            when {
                isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CmLoading()
                }
                error != null -> CopyMangaErrorView(
                    error.orEmpty(),
                    onRetry = { retryTrigger++ },
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
                games.isEmpty() -> CopyMangaEmptyView("暂无游戏列表", modifier = Modifier.fillMaxSize().padding(padding))
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    items(games, key = { it.uuid.ifBlank { it.name } }) { game ->
                        val gameShape = RoundedCornerShape(CmRadius.md)
                        Surface(
                            shape = gameShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(gameShape)
                                .border(0.5.dp, MaterialTheme.cm.cardBorder, gameShape)
                                .cmPressable(pressedScale = 0.985f) {
                                    if (game.url.isNotBlank()) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(game.url)))
                                        }
                                    }
                                },
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = game.cover,
                                    contentDescription = game.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(CmRadius.sm))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(game.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    val gameDesc = game.intro.ifBlank { game.brief }
                                    if (gameDesc.isNotBlank()) {
                                        Text(
                                            text = gameDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                        )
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

class SponsorOrdersScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val apiService: CopyMangaApiService = remember { koinGet() }
        val preferences: CopyMangaPreferences = remember { koinGet() }

        var tabIndex by remember { mutableIntStateOf(0) }
        var goods by remember { mutableStateOf<List<GoodsItemDto>>(emptyList()) }
        var orders by remember { mutableStateOf<List<OrderItemDto>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }
        var retryTrigger by remember { mutableIntStateOf(0) }

        LaunchedEffect(tabIndex, retryTrigger) {
            isLoading = true
            error = null
            if (tabIndex == 0) {
                runCatching { apiService.getGoods().allGoods() }
                    .onSuccess { goods = it }
                    .onFailure { error = it.message ?: "加载赞助方案失败" }
            } else if (preferences.isLoggedIn()) {
                runCatching { apiService.getOrders().list }
                    .onSuccess { orders = it }
                    .onFailure { error = it.message ?: "加载订单记录失败" }
            }
            isLoading = false
        }

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "赞助权益与订单",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                CmSegmentedTabs(
                    tabs = listOf("官方赞助方案", "我的订单"),
                    selectedIndex = tabIndex,
                    onSelect = { tabIndex = it },
                    modifier = Modifier.padding(horizontal = CmSpace.md, vertical = 8.dp),
                )
                if (isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CmLoading() }
                } else if (error != null) {
                    CopyMangaErrorView(
                        message = error.orEmpty(),
                        onRetry = { retryTrigger++ },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (tabIndex == 0) {
                    if (goods.isEmpty()) {
                        CopyMangaEmptyView("当前无可用赞助方案展示", modifier = Modifier.fillMaxSize())
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(goods, key = { it.uuid.ifBlank { "${it.vipType}-${it.name}-${it.price}" } }) { item ->
                                val itemShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = itemShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, MaterialTheme.cm.cardBorder, itemShape),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            val subtitle = item.ticketStr?.takeIf(String::isNotBlank)
                                                ?: item.brief?.takeIf(String::isNotBlank)
                                                ?: ""
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "¥${item.price}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (orders.isEmpty()) {
                        CopyMangaEmptyView(
                            if (preferences.isLoggedIn()) "暂无订单记录" else "登录后可查看历史订单",
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(orders, key = { it.id }) { order ->
                                val orderShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = orderShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, MaterialTheme.cm.cardBorder, orderShape),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(order.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = "实付 ¥${order.pricePay} · ${order.status?.display.orEmpty()} · ${order.datetimeCreated}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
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

@Composable
fun ShareAppQrDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val shareUrl = CopyMangaConstants.SHARE_BASE_URL
    val qrBitmap by produceState<Bitmap?>(initialValue = null, key1 = shareUrl) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                val size = 480
                val matrix = QRCodeWriter().encode(shareUrl, BarcodeFormat.QR_CODE, size, size)
                val pixels = IntArray(size * size) { idx ->
                    val x = idx % size
                    val y = idx / size
                    if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                }
                Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                    setPixels(pixels, 0, size, 0, 0, size, size)
                }
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CmRadius.lg),
        title = { Text("分享拷贝漫画", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val bmp = qrBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "分享二维码",
                        modifier = Modifier
                            .size(200.dp)
                            .clip(RoundedCornerShape(CmRadius.sm)),
                    )
                } else {
                    Box(
                        modifier = Modifier.size(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CmLoading(size = 32.dp)
                    }
                }
                Text(
                    text = shareUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "推荐一款现代化无广告拷贝漫画客户端：$shareUrl")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "分享应用"))
                    onDismiss()
                },
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("系统分享")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

package app.copymanga.client.ui.profile

import androidx.compose.foundation.ExperimentalFoundationApi
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLoading
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSegmentedTabs
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CmSurfaceCard
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmSheetClose
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.FeedbackItemDto
import app.copymanga.core.network.dto.GameItemDto
import app.copymanga.core.network.dto.GoodsItemDto
import app.copymanga.core.network.dto.OrderItemDto
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.copymanga.core.design.CmSimpleCardListSkeleton
import app.copymanga.core.design.CmListSkeleton

class FeedbackScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val feedback = LocalCmFeedback.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val windowLayout = LocalCmWindowLayout.current
        val reducedMotion = LocalCmReducedMotion.current

        var feedbacks by remember { mutableStateOf<List<FeedbackItemDto>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var isRefreshing by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var input by remember { mutableStateOf("") }
        var submitting by remember { mutableStateOf(false) }

        fun reload(refreshing: Boolean = false) {
            if (!preferences.isLoggedIn()) {
                isLoading = false
                isRefreshing = false
                error = null
                return
            }
            scope.launch {
                if (refreshing) isRefreshing = true else isLoading = true
                if (!refreshing) error = null
                runCatching { apiService.getFeedbacks() }
                    .onSuccess {
                        feedbacks = it.list
                        isLoading = false
                        isRefreshing = false
                    }
                    .onFailure {
                        if (feedbacks.isEmpty()) {
                            error = it.message ?: "加载反馈记录失败"
                        } else {
                            feedback.show(it.message ?: "刷新失败")
                        }
                        isLoading = false
                        isRefreshing = false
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
                    contentMaxWidth = 760.dp,
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 760.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { reload(refreshing = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                LazyColumn(
                    contentPadding = PaddingValues(windowLayout.horizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "feedback_form") {
                        CmSurfaceCard(
                            containerColor = cardContainerColor(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(CmSpace.md),
                                verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                            ) {
                                Text(
                                    "提交问题反馈或建议",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { if (it.length <= 500) input = it },
                                    placeholder = { Text("请描述遇到的问题或改进建议…") },
                                    minLines = 3,
                                    maxLines = 6,
                                    enabled = !submitting,
                                    shape = RoundedCornerShape(CmRadius.md),
                                    supportingText = { Text("${input.length}/500") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    enabled = !submitting && input.isNotBlank(),
                                    shape = CircleShape,
                                    onClick = {
                                        if (!preferences.isLoggedIn()) {
                                            feedback.show("请先登录拷贝漫画账号")
                                            return@Button
                                        }
                                        if (submitting) return@Button
                                        scope.launch {
                                            submitting = true
                                            runCatching { apiService.submitFeedback(type = 1, content = input.trim()) }
                                                .onSuccess {
                                                    input = ""
                                                    feedback.show("反馈已提交")
                                                    reload(refreshing = true)
                                                }
                                                .onFailure {
                                                    feedback.show(it.message ?: "提交失败")
                                                }
                                            submitting = false
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                ) {
                                    if (submitting) {
                                        CmLoading(size = 20.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Text("提交反馈", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item(key = "feedback_history_header") {
                        Text(
                            "历史反馈记录",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                    when {
                        isLoading && feedbacks.isEmpty() -> {
                            item(key = "feedback_loading") {
                                CmSimpleCardListSkeleton(
                                    itemCount = 3,
                                    horizontalPadding = 0.dp,
                                    showTrailing = false,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        error != null && feedbacks.isEmpty() -> {
                            item(key = "feedback_error") {
                                CopyMangaErrorView(
                                    message = error.orEmpty(),
                                    onRetry = { reload() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        feedbacks.isEmpty() -> {
                            item(key = "feedback_empty") {
                                CopyMangaEmptyView("暂无反馈记录", modifier = Modifier.fillMaxWidth())
                            }
                        }
                        else -> {
                            itemsIndexed(
                                items = feedbacks,
                                key = { _, fb -> fb.id },
                                contentType = { _, _ -> "feedback_item" },
                            ) { _, fb ->
                                CmSurfaceCard(
                                    containerColor = cardContainerColor(),
                                    shape = RoundedCornerShape(CmRadius.md),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            cmItemFadeSpec(reducedMotion),
                                            cmItemPlacementSpec(reducedMotion),
                                            cmItemFadeSpec(reducedMotion),
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            fb.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            fb.datetimeCreated,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (!fb.reply.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(CmRadius.xs),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = "官方回复：${fb.reply}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(10.dp),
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
    }
}

class GamesScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val feedback = LocalCmFeedback.current
        val scope = rememberCoroutineScope()
        val apiService: CopyMangaApiService = remember { koinGet() }
        val windowLayout = LocalCmWindowLayout.current
        val reducedMotion = LocalCmReducedMotion.current
        var games by remember { mutableStateOf<List<GameItemDto>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var isRefreshing by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var retryTrigger by remember { mutableIntStateOf(0) }

        LaunchedEffect(retryTrigger) {
            if (games.isEmpty()) isLoading = true else isRefreshing = true
            error = null
            runCatching { apiService.getGames() }
                .onSuccess {
                    games = it.list
                    isLoading = false
                    isRefreshing = false
                }
                .onFailure {
                    if (games.isEmpty()) {
                        error = it.message ?: "加载游戏列表失败"
                    } else {
                        feedback.show(it.message ?: "刷新失败")
                    }
                    isLoading = false
                    isRefreshing = false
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
                    contentMaxWidth = 760.dp,
                )
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 760.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { retryTrigger++ },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        isLoading && games.isEmpty() -> CmListSkeleton(
                            itemCount = 7,
                            horizontalPadding = windowLayout.horizontalPadding,
                            coverAspectRatio = 1f,
                            showBadge = false,
                            cardPadding = CmSpace.sm,
                            itemSpacing = CmSpace.sm,
                            modifier = Modifier.fillMaxSize(),
                        )
                        error != null && games.isEmpty() -> CopyMangaErrorView(
                            error.orEmpty(),
                            onRetry = { retryTrigger++ },
                            modifier = Modifier.fillMaxSize(),
                        )
                        games.isEmpty() -> CopyMangaEmptyView("暂无游戏列表", modifier = Modifier.fillMaxSize())
                        else -> LazyColumn(
                            contentPadding = PaddingValues(windowLayout.horizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = games,
                                key = { _, g -> g.uuid.ifBlank { g.name } },
                                contentType = { _, _ -> "game_item" },
                            ) { _, game ->
                                CmSurfaceCard(
                                    onClick = {
                                        if (game.url.isNotBlank()) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(game.url)))
                                            }.onFailure { feedback.show("未找到可打开该链接的应用") }
                                        }
                                    },
                                    shape = RoundedCornerShape(CmRadius.md),
                                    containerColor = cardContainerColor(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            cmItemFadeSpec(reducedMotion),
                                            cmItemPlacementSpec(reducedMotion),
                                            cmItemFadeSpec(reducedMotion),
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(CmSpace.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AsyncImage(
                                            model = game.cover,
                                            contentDescription = game.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(CmRadius.xs))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        )
                                        Spacer(Modifier.width(CmSpace.sm))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                game.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val gameDesc = game.intro.ifBlank { game.brief }
                                            if (gameDesc.isNotBlank()) {
                                                Text(
                                                    text = gameDesc,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(top = 2.dp),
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
}

class SponsorOrdersScreen : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val feedback = LocalCmFeedback.current
        val apiService: CopyMangaApiService = remember { koinGet() }
        val preferences: CopyMangaPreferences = remember { koinGet() }
        val windowLayout = LocalCmWindowLayout.current
        val reducedMotion = LocalCmReducedMotion.current

        var tabIndex by remember { mutableIntStateOf(0) }
        var goods by remember { mutableStateOf<List<GoodsItemDto>>(emptyList()) }
        var orders by remember { mutableStateOf<List<OrderItemDto>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var isRefreshing by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var retryTrigger by remember { mutableIntStateOf(0) }

        LaunchedEffect(tabIndex, retryTrigger) {
            val currentEmpty = if (tabIndex == 0) goods.isEmpty() else orders.isEmpty()
            if (currentEmpty) isLoading = true else isRefreshing = true
            error = null
            if (tabIndex == 0) {
                runCatching { apiService.getGoods().allGoods() }
                    .onSuccess { goods = it }
                    .onFailure {
                        if (goods.isEmpty()) error = it.message ?: "加载赞助方案失败" else feedback.show(it.message ?: "刷新失败")
                    }
            } else if (preferences.isLoggedIn()) {
                runCatching { apiService.getOrders().list }
                    .onSuccess { orders = it }
                    .onFailure {
                        if (orders.isEmpty()) error = it.message ?: "加载订单记录失败" else feedback.show(it.message ?: "刷新失败")
                    }
            }
            isLoading = false
            isRefreshing = false
        }

        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = "赞助权益与订单",
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    contentMaxWidth = 760.dp,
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
                    CmSegmentedTabs(
                        tabs = listOf("官方赞助方案", "我的订单"),
                        selectedIndex = tabIndex,
                        onSelect = { tabIndex = it },
                        modifier = Modifier.padding(horizontal = windowLayout.horizontalPadding, vertical = 8.dp),
                    )
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { retryTrigger++ },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        when {
                            isLoading -> CmSimpleCardListSkeleton(
                                itemCount = 6,
                                horizontalPadding = windowLayout.horizontalPadding,
                                itemSpacing = CmSpace.sm,
                                showTrailing = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                            error != null -> CopyMangaErrorView(
                                message = error.orEmpty(),
                                onRetry = { retryTrigger++ },
                                modifier = Modifier.fillMaxSize(),
                            )
                            tabIndex == 0 -> {
                                if (goods.isEmpty()) {
                                    CopyMangaEmptyView("当前无可用赞助方案展示", modifier = Modifier.fillMaxSize())
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(windowLayout.horizontalPadding),
                                        verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        itemsIndexed(
                                            items = goods,
                                            key = { _, item -> item.uuid.ifBlank { "${item.vipType}-${item.name}-${item.price}" } },
                                            contentType = { _, _ -> "goods_item" },
                                        ) { _, item ->
                                            CmSurfaceCard(
                                                containerColor = cardContainerColor(),
                                                shape = RoundedCornerShape(CmRadius.md),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .animateItem(
                                                        cmItemFadeSpec(reducedMotion),
                                                        cmItemPlacementSpec(reducedMotion),
                                                        cmItemFadeSpec(reducedMotion),
                                                    ),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .padding(CmSpace.md),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Text(
                                                            item.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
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
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFeatureSettings = "tnum",
                                                        ),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                if (orders.isEmpty()) {
                                    CopyMangaEmptyView(
                                        if (preferences.isLoggedIn()) "暂无订单记录" else "登录后可查看历史订单",
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(windowLayout.horizontalPadding),
                                        verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        itemsIndexed(
                                            items = orders,
                                            key = { _, order -> order.id },
                                            contentType = { _, _ -> "order_item" },
                                        ) { _, order ->
                                            CmSurfaceCard(
                                                containerColor = cardContainerColor(),
                                                shape = RoundedCornerShape(CmRadius.md),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .animateItem(
                                                        cmItemFadeSpec(reducedMotion),
                                                        cmItemPlacementSpec(reducedMotion),
                                                        cmItemFadeSpec(reducedMotion),
                                                    ),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(order.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
        }
    }
}

@Composable
fun ShareAppQrDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val feedback = LocalCmFeedback.current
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

    CmAdaptiveSheet(onDismissRequest = onDismiss, showDragHandle = true) {
        val closeSheet = LocalCmSheetClose.current
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CmSpace.md),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CmSpace.xl)
                .padding(bottom = CmSpace.lg),
        ) {
            Text(
                text = "分享拷贝漫画",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            val bmp = qrBitmap
            Surface(
                shape = RoundedCornerShape(CmRadius.md),
                color = Color.White,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.widthIn(max = 240.dp),
            ) {
                Box(
                    modifier = Modifier.padding(16.dp).size(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "分享二维码",
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CmLoading(size = 32.dp)
                    }
                }
            }
            Text(
                text = shareUrl,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Button(
                onClick = {
                    runCatching {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "推荐一款现代化无广告拷贝漫画客户端：$shareUrl")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "分享应用"))
                        closeSheet()
                    }.onFailure { feedback.show("未找到可用的分享应用") }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("系统分享", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

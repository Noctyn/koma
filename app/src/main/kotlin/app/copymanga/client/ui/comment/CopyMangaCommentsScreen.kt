package app.copymanga.client.ui.comment

import app.copymanga.client.util.CmCenteredPane

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import app.copymanga.client.ui.design.cmIsDark
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaConstants
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.CommentItemDto
import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.client.ui.components.CmChip
import app.copymanga.client.ui.components.CmLargeTopBar
import app.copymanga.client.ui.components.CmLazyListPaginationEffect
import app.copymanga.client.ui.components.CmLoading
import app.copymanga.client.ui.components.CmPaginationFooter
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import app.copymanga.client.ui.components.CopyMangaEmptyView
import app.copymanga.client.ui.components.CopyMangaErrorView
import app.copymanga.client.ui.design.CmRadius
import app.copymanga.client.ui.design.CmSpace
import app.copymanga.client.ui.design.cm
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.toast
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.client.util.koinGet

enum class CommentTargetType {
    COMIC,
    BOOK,
}

class CopyMangaCommentsScreen(
    private val targetType: CommentTargetType,
    private val targetId: String,
    private val title: String = "评论区",
    private val pathWordForLookup: String = "",
) : Screen() {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val screenModel = rememberScreenModel(tag = "${targetType.name}-$targetId-$pathWordForLookup") {
            CopyMangaCommentsScreenModel(
                targetType = targetType,
                initialTargetId = targetId,
                pathWordForLookup = pathWordForLookup,
                titleForLookup = title.substringBefore(" · ").trim(),
            )
        }
        val state by screenModel.state.collectAsState()
        var reportTargetId by remember { mutableStateOf<Long?>(null) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        val cm = MaterialTheme.cm

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.total > 0) "$title (${state.total})" else title,
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = { screenModel.load(reset = true) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新评论")
                        }
                    },
                )
            },
            bottomBar = {
                val barShape = RoundedCornerShape(topStart = CmRadius.lg, topEnd = CmRadius.lg)
                Surface(
                    shape = barShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, cm.cardBorder, barShape),
                ) {
                    CmCenteredPane(maxWidth = 840.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        val replyTo = state.replyingTo
                        if (replyTo != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                            ) {
                                Text(
                                    text = "回复 @${replyTo.userName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                IconButton(
                                    onClick = { screenModel.setReplyingTo(null) },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (!state.isLoggedIn) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "登录拷贝漫画账号即可发表评论与回复",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = { navigator.push(CopyMangaAuthScreen()) }) {
                                    Text("去登录", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = state.inputText,
                                    onValueChange = { if (it.length <= 500) screenModel.onInputChange(it) },
                                    placeholder = { Text("发表友善评论… (${state.inputText.length}/500)") },
                                    singleLine = true,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        screenModel.submitComment { msg -> context.toast(msg) }
                                    },
                                    enabled = !state.isSubmitting && state.inputText.isNotBlank(),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "发送",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            },
        ) { padding ->
            CmCenteredPane(
                maxWidth = 840.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                if (targetType == CommentTargetType.COMIC) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CmSpace.md, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CmChip(
                            label = "最新",
                            selected = state.ordering == "-datetime_created",
                            onClick = { screenModel.setOrdering("-datetime_created") },
                        )
                        CmChip(
                            label = "最热",
                            selected = state.ordering == "-count",
                            onClick = { screenModel.setOrdering("-count") },
                        )
                    }
                }
                when {
                    state.isLoading && state.comments.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CmLoading()
                        }
                    }
                    state.error != null && state.comments.isEmpty() -> {
                        CopyMangaErrorView(
                            message = state.error.orEmpty(),
                            onRetry = { screenModel.load(reset = true) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    state.comments.isEmpty() -> {
                        CopyMangaEmptyView("还没有评论，快来抢沙发吧", modifier = Modifier.fillMaxSize())
                    }
                    else -> {
                        val listState = rememberLazyListState()
                        CmLazyListPaginationEffect(
                            listState = listState,
                            hasMore = state.hasMore,
                            isLoading = state.isLoading,
                            hasError = state.paginationError != null,
                            buffer = 3,
                            onLoadMore = { screenModel.load(reset = false) },
                        )
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(CmSpace.md),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(state.comments, key = { _, item -> item.id }) { _, item ->
                                val cardShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = cardShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, cm.cardBorder, cardShape),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AsyncImage(
                                                model = item.userAvatar,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.userName.ifBlank { "匿名读者" },
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                )
                                                Text(
                                                    text = item.createAt,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = { screenModel.setReplyingTo(item) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.Reply,
                                                    contentDescription = "回复",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            if (targetType == CommentTargetType.COMIC) {
                                                IconButton(
                                                    onClick = { reportTargetId = item.id },
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Flag,
                                                        contentDescription = "举报",
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        if (!item.parentUserName.isNullOrBlank()) {
                                            Text(
                                                text = "回复 @${item.parentUserName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = item.comment,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            if (state.isLoading || state.paginationError != null) {
                                item(key = "comments_footer") {
                                    CmPaginationFooter(
                                        isLoading = state.isLoading,
                                        error = state.paginationError,
                                        onRetry = { screenModel.load(reset = false) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        if (reportTargetId != null) {
            ReportReasonDialog(
                onDismiss = { reportTargetId = null },
                onConfirm = { reason ->
                    val id = reportTargetId ?: return@ReportReasonDialog
                    reportTargetId = null
                    screenModel.report(id, reason) { msg -> context.toast(msg) }
                },
            )
        }
    }
}

class CopyMangaCommentsScreenModel(
    private val targetType: CommentTargetType,
    initialTargetId: String,
    private val pathWordForLookup: String,
    private val titleForLookup: String = "",
    private val apiService: CopyMangaApiService = koinGet(),
    private val preferences: CopyMangaPreferences = koinGet(),
) : StateScreenModel<CopyMangaCommentsScreenModel.State>(
    State(
        resolvedId = initialTargetId,
        isLoggedIn = preferences.isLoggedIn(),
    ),
) {

    private var loadJob: Job? = null

    init {
        preferences.token().changes()
            .onEach { token ->
                mutableState.update { it.copy(isLoggedIn = token.isNotBlank()) }
            }
            .launchIn(screenModelScope)
        load(reset = true)
    }

    fun setOrdering(ordering: String) {
        if (state.value.ordering == ordering) return
        mutableState.update { it.copy(ordering = ordering, comments = emptyList(), paginationError = null) }
        load(reset = true)
    }

    fun onInputChange(text: String) {
        mutableState.update { it.copy(inputText = text) }
    }

    fun setReplyingTo(item: CommentItemDto?) {
        mutableState.update { it.copy(replyingTo = item) }
    }

    fun load(reset: Boolean) {
        if (!reset && loadJob?.isActive == true) return
        loadJob?.cancel()
        mutableState.update {
            it.copy(
                isLoading = true,
                error = if (reset) null else it.error,
                paginationError = null,
            )
        }
        loadJob = screenModelScope.launch {
            var id = state.value.resolvedId
            var lookupError: String? = null
            if (id.isBlank() && pathWordForLookup.isNotBlank()) {
                id = when (targetType) {
                    CommentTargetType.COMIC -> apiService.getCachedComicUuid(pathWordForLookup).orEmpty()
                    CommentTargetType.BOOK -> apiService.getCachedBookUuid(pathWordForLookup).orEmpty()
                }
                if (id.isBlank()) {
                    val result = runCatching {
                        when (targetType) {
                            CommentTargetType.COMIC -> apiService.getComicDetail(pathWordForLookup).comic.uuid
                            CommentTargetType.BOOK -> apiService.getBookDetail(pathWordForLookup).book.uuid
                        }
                    }
                    id = result.getOrDefault("")
                    lookupError = result.exceptionOrNull()?.message
                }
                if (id.isBlank() && targetType == CommentTargetType.COMIC) {
                    val query = titleForLookup.ifBlank { pathWordForLookup }
                    id = runCatching {
                        apiService.searchComics(keyword = query, limit = 15)
                            .list
                            .firstOrNull { it.pathWord.equals(pathWordForLookup, ignoreCase = true) }
                            ?.uuid
                            .orEmpty()
                    }.getOrDefault("")
                }
                mutableState.update { it.copy(resolvedId = id) }
            }
            if (id.isBlank()) {
                val msg = lookupError?.takeIf(String::isNotBlank)
                    ?: "无法获取作品 ID，请检查网络或切换线路后重试"
                mutableState.update { it.copy(isLoading = false, error = msg) }
                return@launch
            }
            val offset = if (reset) 0 else state.value.comments.size
            val ordering = state.value.ordering
            runCatching {
                when (targetType) {
                    CommentTargetType.COMIC -> apiService.getComicComments(
                        comicId = id,
                        ordering = ordering,
                        offset = offset,
                    )
                    CommentTargetType.BOOK -> apiService.getBookComments(bookId = id, offset = offset)
                }
            }.onSuccess { res ->
                mutableState.update { prev ->
                    val merged = (if (reset) res.list else prev.comments + res.list).distinctBy { it.id }
                    prev.copy(
                        isLoggedIn = preferences.isLoggedIn(),
                        isLoading = false,
                        comments = merged,
                        total = res.total,
                        hasMore = merged.size < res.total && res.list.isNotEmpty(),
                        paginationError = null,
                    )
                }
            }.onFailure { err ->
                mutableState.update { prev ->
                    if (reset || prev.comments.isEmpty()) {
                        prev.copy(isLoading = false, error = err.message)
                    } else {
                        prev.copy(isLoading = false, paginationError = err.message ?: "加载更多失败")
                    }
                }
            }
        }
    }

    fun submitComment(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先在「我的」中登录拷贝漫画账号")
            return
        }
        val text = state.value.inputText.trim()
        val id = state.value.resolvedId
        if (text.isBlank() || id.isBlank()) return
        screenModelScope.launch {
            mutableState.update { it.copy(isSubmitting = true) }
            runCatching {
                when (targetType) {
                    CommentTargetType.COMIC -> apiService.postComicComment(id, text, state.value.replyingTo?.id)
                    CommentTargetType.BOOK -> apiService.postBookComment(id, text, state.value.replyingTo?.id)
                }
            }.onSuccess {
                mutableState.update { it.copy(isSubmitting = false, inputText = "", replyingTo = null) }
                onToast("评论发表成功")
                load(reset = true)
            }.onFailure { err ->
                mutableState.update { it.copy(isSubmitting = false) }
                onToast(err.message ?: "发送失败")
            }
        }
    }

    fun report(commentId: Long, reason: String, onToast: (String) -> Unit) {
        if (targetType != CommentTargetType.COMIC) {
            onToast("暂不支持举报轻小说评论")
            return
        }
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        screenModelScope.launch {
            runCatching { apiService.reportComicComment(commentId, reason) }
                .onSuccess { onToast("已提交举报") }
                .onFailure { onToast(it.message ?: "举报失败") }
        }
    }

    data class State(
        val resolvedId: String = "",
        val isLoggedIn: Boolean = false,
        val ordering: String = "-datetime_created",
        val isLoading: Boolean = true,
        val isSubmitting: Boolean = false,
        val comments: List<CommentItemDto> = emptyList(),
        val total: Int = 0,
        val hasMore: Boolean = true,
        val inputText: String = "",
        val replyingTo: CommentItemDto? = null,
        val error: String? = null,
        val paginationError: String? = null,
    )
}

@Composable
fun ChapterRoastBottomSheet(
    chapterUuid: String,
    chapterName: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apiService: CopyMangaApiService = remember { koinGet() }
    val preferences: CopyMangaPreferences = remember { koinGet() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var roasts by remember { mutableStateOf<List<RoastItemDto>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            isLoading = true
            error = null
            runCatching { apiService.getChapterRoasts(chapterUuid, limit = 50, offset = 0) }
                .onSuccess {
                    roasts = it.list
                    total = it.total
                    isLoading = false
                }
                .onFailure {
                    error = it.message
                    isLoading = false
                }
        }
    }

    LaunchedEffect(chapterUuid) {
        reload()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = CmRadius.xl, topEnd = CmRadius.xl),
    ) {
        val cm = MaterialTheme.cm
        val isDark = MaterialTheme.cmIsDark
        val view = LocalView.current
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                @Suppress("DEPRECATION")
                dialogWindow.navigationBarColor = AndroidColor.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    dialogWindow.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(dialogWindow, view).isAppearanceLightNavigationBars = !isDark
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "章节吐槽 ($total)",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = chapterName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            HorizontalDivider(color = cm.cardBorder)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isLoading -> CmLoading(modifier = Modifier.align(Alignment.Center))
                    error != null -> CopyMangaErrorView(
                        message = error.orEmpty(),
                        onRetry = ::reload,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    roasts.isEmpty() -> CopyMangaEmptyView(
                        "这一话还没有吐槽，来发第一条吧",
                        modifier = Modifier.align(Alignment.Center),
                    )
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(roasts) { _, roast ->
                                val roastShape = RoundedCornerShape(CmRadius.md)
                                Surface(
                                    shape = roastShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, cm.cardBorder, roastShape),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = roast.userName.ifBlank { "读者" },
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = roast.createAt,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = roast.comment,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = cm.cardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("发一条章节吐槽…") },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    enabled = !submitting && input.isNotBlank(),
                    onClick = {
                        if (!preferences.isLoggedIn()) {
                            context.toast("请先登录拷贝漫画账号")
                            return@IconButton
                        }
                        val content = input.trim()
                        scope.launch {
                            submitting = true
                            runCatching { apiService.postChapterRoast(chapterUuid, content) }
                                .onSuccess {
                                    input = ""
                                    submitting = false
                                    context.toast("吐槽发送成功")
                                    reload()
                                }
                                .onFailure {
                                    submitting = false
                                    context.toast(it.message ?: "发送失败")
                                }
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "发送",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportReasonDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var reason by remember { mutableStateOf("广告或垃圾信息") }
    val presets = listOf("广告或垃圾信息", "剧透/引战内容", "违法违规内容", "人身攻击")
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CmRadius.lg),
        title = { Text("举报原因", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    CmChip(
                        label = preset,
                        selected = reason == preset,
                        onClick = { reason = preset },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }) { Text("提交举报", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

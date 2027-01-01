package app.copymanga.client.ui.comment

import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.copymanga.client.ui.profile.CopyMangaAuthScreen
import app.copymanga.client.util.CmCenteredPane
import app.copymanga.client.util.CmScreen as Screen
import app.copymanga.client.util.koinGet
import app.copymanga.client.util.pushOnce
import app.copymanga.core.design.CmAdaptiveSheet
import app.copymanga.core.design.CmChip
import app.copymanga.core.design.CmCommentComposerBar
import app.copymanga.core.design.CmIconButton
import app.copymanga.core.design.CmLargeTopBar
import app.copymanga.core.design.CmLazyListPaginationEffect
import app.copymanga.core.design.CmOptionPickerSheet
import app.copymanga.core.design.CmPaginationFooter
import app.copymanga.core.design.CmRadius
import app.copymanga.core.design.CmSheetOption
import app.copymanga.core.design.CmSpace
import app.copymanga.core.design.CopyMangaEmptyView
import app.copymanga.core.design.CopyMangaErrorView
import app.copymanga.core.design.LocalCmFeedback
import app.copymanga.core.design.LocalCmReducedMotion
import app.copymanga.core.design.LocalCmWindowLayout
import app.copymanga.core.design.cardBorderColor
import app.copymanga.core.design.cardContainerColor
import app.copymanga.core.design.cmItemFadeSpec
import app.copymanga.core.design.cmItemPlacementSpec
import app.copymanga.core.network.api.CopyMangaApiService
import app.copymanga.core.network.core.CopyMangaPreferences
import app.copymanga.core.network.dto.CommentItemDto
import app.copymanga.core.network.dto.RoastItemDto
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import app.copymanga.core.design.CmCommentListSkeleton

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

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val feedback = LocalCmFeedback.current
        val reducedMotion = LocalCmReducedMotion.current
        val windowLayout = LocalCmWindowLayout.current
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

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CmLargeTopBar(
                    title = if (state.total > 0) "$title (${state.total})" else title,
                    onBack = { navigator.pop() },
                    scrollBehavior = scrollBehavior,
                    contentMaxWidth = 840.dp,
                    actions = {
                        IconButton(onClick = { screenModel.load(reset = true, refreshing = true) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新评论")
                        }
                    },
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    CmCenteredPane(maxWidth = 840.dp) {
                        when {
                            !state.isLoggedIn -> {
                                CmCommentComposerBar(
                                    value = "",
                                    onValueChange = {},
                                    onSubmit = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                    enabled = false,
                                    hintBanner = "登录拷贝漫画账号即可发表评论与回复",
                                    hintActionLabel = "去登录",
                                    onHintAction = { navigator.pushOnce(CopyMangaAuthScreen()) },
                                )
                            }
                            else -> {
                                CmCommentComposerBar(
                                    value = state.inputText,
                                    onValueChange = screenModel::onInputChange,
                                    onSubmit = {
                                        screenModel.submitComment { msg -> feedback.show(msg) }
                                    },
                                    placeholder = "发表友善评论…",
                                    maxLength = 500,
                                    isSubmitting = state.isSubmitting,
                                    hintBanner = state.replyingTo?.let { "回复 @${it.userName.ifBlank { "读者" }}" },
                                    onClearHint = if (state.replyingTo != null) {
                                        { screenModel.setReplyingTo(null) }
                                    } else {
                                        null
                                    },
                                )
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
                                .padding(horizontal = windowLayout.horizontalPadding, vertical = 6.dp),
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
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { screenModel.load(reset = true, refreshing = true) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        when {
                            state.isLoading && state.comments.isEmpty() -> {
                                CmCommentListSkeleton(
                                    horizontalPadding = windowLayout.horizontalPadding,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            state.error != null && state.comments.isEmpty() -> {
                                CopyMangaErrorView(
                                    message = state.error.orEmpty(),
                                    onRetry = { screenModel.load(reset = true) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            state.comments.isEmpty() -> {
                                CopyMangaEmptyView(
                                    "还没有评论，快来抢沙发吧",
                                    actionLabel = null,
                                    modifier = Modifier.fillMaxSize(),
                                )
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
                                    contentPadding = PaddingValues(windowLayout.horizontalPadding),
                                    verticalArrangement = Arrangement.spacedBy(CmSpace.sm),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(
                                        items = state.comments,
                                        key = { _, item -> item.id },
                                        contentType = { _, _ -> "comment_card" },
                                    ) { _, item ->
                                        CommentCardItem(
                                            item = item,
                                            targetType = targetType,
                                            onReply = {
                                                screenModel.setReplyingTo(item)
                                            },
                                            onReport = { reportTargetId = item.id },
                                            modifier = Modifier.animateItem(
                                                cmItemFadeSpec(reducedMotion),
                                                cmItemPlacementSpec(reducedMotion),
                                                cmItemFadeSpec(reducedMotion),
                                            ),
                                        )
                                    }
                                    if (state.isLoading || state.paginationError != null) {
                                        item(key = "comments_footer", contentType = "footer") {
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
        }

        if (reportTargetId != null) {
            ReportReasonPicker(
                onDismiss = { reportTargetId = null },
                onConfirm = { reason ->
                    val id = reportTargetId ?: return@ReportReasonPicker
                    screenModel.report(id, reason) { msg -> feedback.show(msg) }
                },
            )
        }
    }
}

@Composable
private fun CommentCardItem(
    item: CommentItemDto,
    targetType: CommentTargetType,
    onReply: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(CmRadius.md),
        color = cardContainerColor(),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, cardBorderColor()),
        modifier = modifier.fillMaxWidth(),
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
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.createAt,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                CmIconButton(
                    icon = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = "回复 ${item.userName.ifBlank { "读者" }}",
                    onClick = onReply,
                    visualSize = 34.dp,
                    iconSize = 18.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                )
                if (targetType == CommentTargetType.COMIC) {
                    CmIconButton(
                        icon = Icons.Outlined.Flag,
                        contentDescription = "举报该评论",
                        onClick = onReport,
                        visualSize = 34.dp,
                        iconSize = 18.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (!item.parentUserName.isNullOrBlank()) {
                Text(
                    text = "回复 @${item.parentUserName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 2.dp),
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
    private var loadGeneration = 0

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
        val hadComments = state.value.comments.isNotEmpty()
        mutableState.update { it.copy(ordering = ordering, paginationError = null, error = null) }
        load(reset = true, refreshing = hadComments)
    }

    fun onInputChange(text: String) {
        mutableState.update { it.copy(inputText = text) }
    }

    fun setReplyingTo(item: CommentItemDto?) {
        mutableState.update { it.copy(replyingTo = item) }
    }

    fun load(reset: Boolean, refreshing: Boolean = false) {
        if (!reset && loadJob?.isActive == true) return
        if (reset) {
            loadJob?.cancel()
        }
        val generation = if (reset) ++loadGeneration else loadGeneration
        mutableState.update {
            it.copy(
                isLoading = true,
                isRefreshing = if (refreshing && reset) true else it.isRefreshing,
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
                mutableState.update { it.copy(isLoading = false, isRefreshing = false, error = msg) }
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
                        isRefreshing = false,
                        comments = merged,
                        total = res.total,
                        hasMore = merged.size < res.total && res.list.isNotEmpty(),
                        paginationError = null,
                    )
                }
            }.onFailure { err ->
                mutableState.update { prev ->
                    if (reset || prev.comments.isEmpty()) {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = err.message,
                            paginationError = if (prev.comments.isNotEmpty()) (err.message ?: "刷新失败") else null,
                        )
                    } else {
                        prev.copy(
                            isLoading = false,
                            isRefreshing = false,
                            paginationError = err.message ?: "加载更多失败",
                        )
                    }
                }
            }
            if (generation == loadGeneration && state.value.isRefreshing) {
                mutableState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun submitComment(onToast: (String) -> Unit) {
        if (!preferences.isLoggedIn()) {
            onToast("请先登录拷贝漫画账号")
            return
        }
        if (state.value.isSubmitting) return
        val text = state.value.inputText.trim()
        val id = state.value.resolvedId
        if (text.isBlank()) return
        if (id.isBlank()) {
            onToast("正在获取作品信息，请稍后再试")
            return
        }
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
        val isRefreshing: Boolean = false,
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

/**
 * Chapter roast bottom sheet (app-level visual twin; reader uses the shared CmCommentComposerBar too).
 */
@Composable
fun ChapterRoastBottomSheet(
    chapterUuid: String,
    chapterName: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val feedback = LocalCmFeedback.current
    val reducedMotion = LocalCmReducedMotion.current
    val apiService: CopyMangaApiService = remember { koinGet() }
    val preferences: CopyMangaPreferences = remember { koinGet() }

    var roasts by remember { mutableStateOf<List<RoastItemDto>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }
    var isRoastSubmitting by remember { mutableStateOf(false) }

    fun reload(refreshing: Boolean = false) {
        scope.launch {
            if (refreshing) isRefreshing = true else isLoading = true
            error = null
            runCatching { apiService.getChapterRoasts(chapterUuid, limit = 50, offset = 0) }
                .onSuccess {
                    roasts = it.list
                    total = it.total
                    isLoading = false
                    isRefreshing = false
                }
                .onFailure {
                    if (roasts.isEmpty()) error = it.message ?: "加载失败" else feedback.show(it.message ?: "刷新失败")
                    isLoading = false
                    isRefreshing = false
                }
        }
    }

    LaunchedEffect(chapterUuid) {
        reload()
    }

    CmAdaptiveSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        imePadding = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CmSpace.lg, vertical = CmSpace.xs),
            ) {
                Text(
                    text = "章节吐槽 ($total)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = chapterName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { reload(refreshing = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        isLoading -> CmCommentListSkeleton(
                            itemCount = 7,
                            horizontalPadding = CmSpace.md,
                            verticalSpacing = 10.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                        error != null -> CopyMangaErrorView(
                            message = error.orEmpty(),
                            onRetry = { reload() },
                            modifier = Modifier.align(Alignment.Center),
                        )
                        roasts.isEmpty() -> CopyMangaEmptyView(
                            "这一话还没有吐槽，来发第一条吧",
                            modifier = Modifier.align(Alignment.Center),
                        )
                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(CmSpace.md),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(
                                    items = roasts,
                                    key = { _, r -> r.id },
                                    contentType = { _, _ -> "roast_item" },
                                ) { _, roast ->
                                    Surface(
                                        shape = RoundedCornerShape(CmRadius.md),
                                        color = cardContainerColor(),
                                        border = androidx.compose.foundation.BorderStroke(0.5.dp, cardBorderColor()),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(
                                                cmItemFadeSpec(reducedMotion),
                                                cmItemPlacementSpec(reducedMotion),
                                                cmItemFadeSpec(reducedMotion),
                                            ),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = roast.userName.ifBlank { "读者" },
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = roast.createAt,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = roast.comment,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val loggedIn = preferences.isLoggedIn()
            CmCommentComposerBar(
                value = input,
                onValueChange = { if (it.length <= 500) input = it },
                onSubmit = {
                    if (!preferences.isLoggedIn()) {
                        feedback.show("请先登录拷贝漫画账号")
                        return@CmCommentComposerBar
                    }
                    if (isRoastSubmitting) return@CmCommentComposerBar
                    val content = input.trim()
                    if (content.isEmpty()) return@CmCommentComposerBar
                    scope.launch {
                        isRoastSubmitting = true
                        try {
                            runCatching { apiService.postChapterRoast(chapterUuid, content) }
                                .onSuccess {
                                    input = ""
                                    feedback.show("吐槽发送成功")
                                    reload(refreshing = true)
                                }
                                .onFailure { err ->
                                    feedback.show(err.message ?: "发送失败")
                                }
                        } finally {
                            isRoastSubmitting = false
                        }
                    }
                },
                placeholder = if (loggedIn) "发一条章节吐槽…" else "登录后可发表吐槽…",
                maxLength = 500,
                isSubmitting = isRoastSubmitting,
                hintBanner = if (!loggedIn) "登录后可发送章节吐槽" else null,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            )
        }
    }
}

@Composable
private fun ReportReasonPicker(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val presets = listOf("广告或垃圾信息", "剧透/引战内容", "违法违规内容", "人身攻击")
    CmOptionPickerSheet(
        title = "选择举报原因",
        subtitle = "举报将提交至平台审核，请如实选择",
        options = presets.map { CmSheetOption(value = it, label = it) },
        selected = presets.first(),
        onSelect = { reason -> onConfirm(reason) },
        onDismiss = onDismiss,
    )
}

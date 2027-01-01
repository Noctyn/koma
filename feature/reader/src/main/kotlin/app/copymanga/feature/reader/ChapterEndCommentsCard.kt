package app.copymanga.feature.reader

import android.content.Context
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import app.copymanga.core.design.CmSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.copymanga.core.design.CmTheme
import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.feature.reader.model.EndCommentsPolicy
import app.copymanga.feature.reader.model.EndCommentsUiState
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Round user avatar with nickname initial fallback underneath (so blank URL or load failure
 * always shows a clean colored placeholder instead of a blank/broken image).
 */
@Composable
fun RoastAvatar(
    avatarUrl: String,
    userName: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val initial = userName.trim().firstOrNull()?.toString() ?: "漫"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Shared comment row with user avatar, nickname, timestamp and comment text.
 * Used by both [ChapterRoastSheet] and the chapter-end comment preview card.
 */
@Composable
fun RoastCommentRow(
    item: RoastItemDto,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        RoastAvatar(avatarUrl = item.userAvatar, userName = item.userName, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.userName.ifBlank { "匿名读者" },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp),
                )
                Text(
                    text = item.createAt,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = item.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = maxLines,
                overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ChapterEndCommentsCard(
    chapterName: String,
    state: EndCommentsUiState,
    maxPreviewCount: Int,
    onOpenAll: () -> Unit,
    onWrite: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previews = remember(state.comments, maxPreviewCount) {
        EndCommentsPolicy.previewComments(state.comments, maxPreviewCount)
    }
    Surface(
        onClick = onOpenAll,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, Color(0x24FFFFFF)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = EndCommentsPolicy.headerText(state.total, state.loadedOnce),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = chapterName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = 112.dp)
                        .padding(start = 8.dp),
                )
            }

            when {
                state.isLoading && previews.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp)),
                        )
                        repeat(2) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(180.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                    )
                                }
                            }
                        }
                    }
                }
                state.error != null && previews.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "本话评论加载失败",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.heightIn(min = CmSize.TouchTarget),
                        ) {
                            Text("重试加载")
                        }
                    }
                }
                state.loadedOnce && previews.isEmpty() -> {
                    Text(
                        text = "本话还没有人吐槽，来抢个沙发吧～",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                previews.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        previews.forEach { item ->
                            RoastCommentRow(item = item, maxLines = 2)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenAll,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CmSize.TouchTarget),
                ) {
                    Text(
                        text = EndCommentsPolicy.moreButtonLabel(shownCount = previews.size, total = state.total),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onWrite,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = CmSize.TouchTarget),
                ) {
                    Text(
                        text = "写吐槽",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Native container wrapping a [ComposeView] for rendering inside WebtoonRecyclerView / DirectionalViewPager.
 * Uses DisposeOnDetachedFromWindow so compositions dispose cleanly on recycle/remove and recreate on attach.
 */
class ChapterEndCommentsNativeView(
    context: Context,
    initialUuid: String,
    initialName: String,
    private val maxPreviewCount: Int,
    private val endCommentsFlow: StateFlow<Map<String, EndCommentsUiState>>,
    private val onOpenComments: (chapterUuid: String, chapterName: String, autoFocus: Boolean) -> Unit,
    private val onRetry: (chapterUuid: String) -> Unit,
) : FrameLayout(context) {

    private val chapterFlow = MutableStateFlow(initialUuid to initialName)

    init {
        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            setContent {
                CmTheme(darkTheme = true, glassEnabled = false) {
                    val chapter by chapterFlow.collectAsState()
                    val map by endCommentsFlow.collectAsState()
                    val uuid = chapter.first
                    val name = chapter.second
                    val st = map[uuid] ?: EndCommentsUiState()
                    val isPagerCard = maxPreviewCount == EndCommentsPolicy.PREVIEW_LIMIT_PAGER
                    Box(
                        modifier = if (isPagerCard) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                        contentAlignment = if (isPagerCard) Alignment.Center else Alignment.TopCenter,
                    ) {
                        ChapterEndCommentsCard(
                            chapterName = name,
                            state = st,
                            maxPreviewCount = maxPreviewCount,
                            onOpenAll = { onOpenComments(uuid, name, false) },
                            onWrite = { onOpenComments(uuid, name, true) },
                            onRetry = { onRetry(uuid) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = if (isPagerCard) 16.dp else 6.dp),
                        )
                    }
                }
            }
        }
        addView(composeView)
    }

    fun bind(uuid: String, name: String) {
        val cur = chapterFlow.value
        if (cur.first != uuid || cur.second != name) {
            chapterFlow.value = uuid to name
        }
    }
}

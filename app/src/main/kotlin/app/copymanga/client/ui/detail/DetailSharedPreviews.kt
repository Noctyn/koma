package app.copymanga.client.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.copymanga.core.design.CmDetailSynopsisCard
import app.copymanga.core.design.CmTheme
import app.copymanga.core.design.CmSpace

@Preview(name = "详情动作区 · 浅色大字", showBackground = true, backgroundColor = 0xFFF4F7FB, fontScale = 1.3f, widthDp = 400, heightDp = 520)
@Composable
private fun DetailSharedActionsLightPreview() {
    DetailSharedActionsPreviewContent(darkTheme = false)
}

@Preview(name = "详情动作区 · 深色", showBackground = true, backgroundColor = 0xFF0A0E13, widthDp = 400, heightDp = 480)
@Composable
private fun DetailSharedActionsDarkPreview() {
    DetailSharedActionsPreviewContent(darkTheme = true)
}

@Composable
private fun DetailSharedActionsPreviewContent(darkTheme: Boolean) {
    CmTheme(darkTheme = darkTheme, glassEnabled = false) {
        var fav by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(CmSpace.md),
        ) {
            Text(
                text = "详情页共享动作与标签预览",
                style = MaterialTheme.typography.titleMedium,
            )
            DetailPrimaryCtaButton(
                label = "继续阅读第 128 话",
                onClick = {},
                enabled = true,
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailActionTile(
                    label = if (fav) "已在书架" else "加书架",
                    highlighted = fav,
                    onClick = { fav = !fav },
                    icon = Icons.Rounded.Favorite,
                    modifier = Modifier.weight(1f),
                )
                DetailActionTile(
                    label = "评论",
                    highlighted = false,
                    onClick = {},
                    icon = Icons.Rounded.RateReview,
                    modifier = Modifier.weight(1f),
                )
                DetailActionTile(
                    label = "下载",
                    highlighted = false,
                    onClick = {},
                    icon = Icons.Rounded.Download,
                    modifier = Modifier.weight(1f),
                )
            }
            DetailTagFlow(
                tags = listOf(
                    "热血" to "hot", "奇幻冒险" to "fantasy", "少年漫" to "shounen",
                    "魔法" to "magic", "校园" to "school", "轻喜剧" to "comedy",
                    "长篇连载" to "long", "高人气" to "pop", "日漫" to "jp",
                    "周刊连载" to "weekly",
                ),
            )
            CmDetailSynopsisCard(
                text = "统一共享简介卡组件，圆角与色板严格来自 `:core:design`。",
            )
        }
    }
}

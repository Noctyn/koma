package app.copymanga.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Koin-free design-system gallery previews for Android Studio Preview inspection.
 * Covers light, dark and large-font (fontScale = 1.3f) combinations.
 */
@Preview(name = "CM 组件库 · 浅色", showBackground = true, backgroundColor = 0xFFF4F7FB, widthDp = 400, heightDp = 1150)
@Composable
private fun CmDesignComponentsLightPreview() {
    CmDesignComponentsPreviewContent(darkTheme = false)
}

@Preview(name = "CM 组件库 · 深色", showBackground = true, backgroundColor = 0xFF0A0E13, widthDp = 400, heightDp = 1150)
@Composable
private fun CmDesignComponentsDarkPreview() {
    CmDesignComponentsPreviewContent(darkTheme = true)
}

@Preview(name = "CM 组件库 · 深色大字 1.3x", showBackground = true, backgroundColor = 0xFF0A0E13, fontScale = 1.3f, widthDp = 400, heightDp = 1300)
@Composable
private fun CmDesignComponentsLargeFontPreview() {
    CmDesignComponentsPreviewContent(darkTheme = true)
}

@Preview(name = "CM 详情 Hero · 浅色大字", showBackground = true, backgroundColor = 0xFFF4F7FB, fontScale = 1.3f, widthDp = 400, heightDp = 420)
@Composable
private fun CmDesignHeroLightPreview() {
    CmDesignHeroPreviewContent(darkTheme = false)
}

@Preview(name = "CM 详情 Hero · 深色", showBackground = true, backgroundColor = 0xFF0A0E13, widthDp = 400, heightDp = 400)
@Composable
private fun CmDesignHeroDarkPreview() {
    CmDesignHeroPreviewContent(darkTheme = true)
}

@Composable
private fun CmDesignComponentsPreviewContent(darkTheme: Boolean) {
    CmTheme(darkTheme = darkTheme, glassEnabled = false) {
        var tabIndex by remember { mutableIntStateOf(0) }
        var switchOn by remember { mutableStateOf(true) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Koma 设计系统组件预览",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            CmSegmentedTabs(
                tabs = listOf("精选", "排行榜", "题材筛选"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it },
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CmChip(label = "全部", selected = true, onClick = {}, leadingIcon = Icons.Rounded.Check)
                CmChip(label = "热血少年", selected = false, onClick = {})
                CmChip(label = "校园恋爱", selected = false, onClick = {})
            }

            CmListGroup(title = "外观与交互") {
                item(
                    icon = Icons.Rounded.Palette,
                    title = "主题模式",
                    subtitle = "跟随系统（浅色 / 深色）",
                    onClick = {},
                )
                switchItem(
                    icon = Icons.Rounded.Download,
                    title = "减少动态效果",
                    subtitle = "关闭非必要位移与闪烁",
                    checked = switchOn,
                    onCheckedChange = { switchOn = it },
                )
            }

            CmSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {},
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Glass Expressive 表面卡片",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "统一的圆角令牌、柔和描边与按压回弹反馈",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CopyMangaCoverCard(
                    title = "超长两行标题示例：在异世界也要认真追更每一天的精彩故事",
                    coverUrl = "",
                    subtitle = "作者名",
                    badge = "连载",
                    cardWidth = 108.dp,
                    onClick = {},
                )
                CopyMangaCoverCard(
                    title = "单行短标题",
                    coverUrl = "",
                    subtitle = "12.4 万热度",
                    rankIndex = 1,
                    cardWidth = 108.dp,
                    onClick = {},
                )
                CopyMangaCoverCard(
                    title = "完结作品展示",
                    coverUrl = "",
                    subtitle = "共 128 话",
                    badge = "完结",
                    cardWidth = 108.dp,
                    onClick = {},
                )
            }

            CopyMangaListItemCard(
                title = "列表卡片标题与元信息对齐",
                coverUrl = "",
                subtitle = "第 42 话 · 命运的交汇点",
                meta = "读到 68%",
                badge = "已收藏",
                onClick = {},
            )

            CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                CopyMangaErrorView(
                    message = "网络开小差了，请检查当前线路后重试",
                    onRetry = {},
                    secondaryActionLabel = "切换线路",
                    onSecondaryAction = {},
                )
            }

            CmSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                CopyMangaEmptyView(
                    title = "暂无搜索结果",
                    message = "换个关键词或清空筛选条件试试",
                )
            }

            CmFloatingNavBar(
                items = listOf(
                    CmNavItem(key = "home", title = "首页") { Icon(Icons.Rounded.Home, contentDescription = null) },
                    CmNavItem(key = "shelf", title = "书架") { Icon(Icons.Rounded.Bookmarks, contentDescription = null) },
                    CmNavItem(key = "search", title = "发现") { Icon(Icons.Rounded.Search, contentDescription = null) },
                    CmNavItem(key = "me", title = "我的") { Icon(Icons.Rounded.Person, contentDescription = null) },
                ),
                selectedIndex = 0,
                onSelect = {},
                visible = true,
                showLabels = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun CmDesignHeroPreviewContent(darkTheme: Boolean) {
    CmTheme(darkTheme = darkTheme, glassEnabled = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
        ) {
            CmDetailHero(
                title = "在异世界也要认真追更每一天的精彩漫画作品标题",
                coverUrl = null,
                topPadding = 12.dp,
                metaContent = {
                    Text(
                        text = "热血 · 奇幻 · 连载中  ·  更新至 186 话",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
            CmDetailSynopsisCard(
                text = "少年在旧书店偶然推开了一扇通往异世界的大门，从此开启了一段关于勇气、羁绊与成长的漫长旅程。",
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

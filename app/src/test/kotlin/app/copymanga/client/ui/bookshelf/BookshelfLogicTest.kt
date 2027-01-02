package app.copymanga.client.ui.bookshelf

import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.repository.MediaType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BookshelfLogicTest {

    private fun item(
        path: String,
        title: String = path,
        media: MediaType = MediaType.COMIC,
        categoryId: Long = 0L,
        addedAt: Long = 0L,
        updatedAt: Long = 0L,
    ) = Bookshelf_item(
        media_type = media.value,
        path_word = path,
        uuid = "",
        title = title,
        cover = "",
        author = "",
        status = 0L,
        favorite = 1L,
        category_id = categoryId,
        last_chapter_name = "",
        added_at = addedAt,
        updated_at = updatedAt,
    )

    @Test
    fun categoryValidationRejectsBlankTooLongReservedAndDuplicates() {
        assertNotNull(validateCategoryName("   ", emptyList()))
        assertNotNull(validateCategoryName("这是一个超过十二个字长度的分组名字", emptyList()))
        assertNotNull(validateCategoryName("全部", emptyList()))
        assertNotNull(validateCategoryName("未分组", emptyList()))
        assertNotNull(validateCategoryName("追漫", listOf("追漫")))
        assertNull(validateCategoryName("追漫", listOf("追漫组"), selfCurrentName = "追漫组"))
        assertNull(validateCategoryName("热血", listOf("日常", "恋爱")))
        assertNull(validateCategoryName("新名字", listOf("旧名字", "追漫"), selfCurrentName = "旧名字"))
        assertNotNull(validateCategoryName("追漫", listOf("旧名字", "追漫"), selfCurrentName = "旧名字"))
    }

    @Test
    fun filterAppliesCategoryOrthogonallyWithTypeAndQuery() {
        val items = listOf(
            item("a", "海贼王", MediaType.COMIC, categoryId = 1L, addedAt = 10),
            item("b", "孤独摇滚", MediaType.COMIC, categoryId = 2L, addedAt = 20),
            item("c", "物语", MediaType.NOVEL, categoryId = 1L, addedAt = 30),
        )
        val cat1Comics = filterBookshelfItems(items, MediaType.COMIC, false, 1L, "")
        assertEquals(listOf("a"), cat1Comics.map { it.path_word })
        val ungrouped = filterBookshelfItems(items, null, false, 0L, "")
        assertEquals(emptyList<String>(), ungrouped.map { it.path_word })
        val hideHub = filterBookshelfItems(items, MediaType.NOVEL, true, null, "")
        assertEquals(listOf("a", "b"), hideHub.map { it.path_word })
        val search = filterBookshelfItems(items, null, false, null, "海贼")
        assertEquals(listOf("a"), search.map { it.path_word })
    }

    @Test
    fun sortModesOrderByUpdatedAddedAndTitle() {
        val items = listOf(
            item("a", "乙", addedAt = 1L, updatedAt = 30L),
            item("b", "甲", addedAt = 3L, updatedAt = 10L),
            item("c", "丙", addedAt = 2L, updatedAt = 20L),
        )
        assertEquals(listOf("a", "c", "b"), sortBookshelfItems(items, BookshelfSortMode.UPDATED).map { it.path_word })
        assertEquals(listOf("b", "c", "a"), sortBookshelfItems(items, BookshelfSortMode.ADDED).map { it.path_word })
        val byTitle = sortBookshelfItems(items, BookshelfSortMode.TITLE).map { it.title }
        assertEquals(listOf("丙", "甲", "乙").sortedWith(CollatorHolder.chinese), byTitle)
    }

    @Test
    fun bookshelfBadgePrioritizesUpdateAndUnreadCounts() {
        assertEquals("新 · 5 未读", formatBookshelfBadge(MediaType.COMIC, true, unreadCount = 5, hasUpdate = true))
        assertEquals("有更新", formatBookshelfBadge(MediaType.COMIC, true, unreadCount = 0, hasUpdate = true))
        assertEquals("12 未读", formatBookshelfBadge(MediaType.COMIC, true, unreadCount = 12, hasUpdate = false))
        assertEquals("漫画", formatBookshelfBadge(MediaType.COMIC, true, unreadCount = 0, hasUpdate = false))
        assertNull(formatBookshelfBadge(MediaType.COMIC, false, unreadCount = 0, hasUpdate = false))
    }

    @Test
    fun recentUpdateSortPrioritizesNewlyUpdatedThenTimestampAndUnread() {
        val items = listOf(
            item("old", "旧漫", addedAt = 10L, updatedAt = 100L),
            item("fresh", "新更", addedAt = 5L, updatedAt = 50L),
            item("unread", "未读多", addedAt = 1L, updatedAt = 100L),
        )
        val sorted = sortBookshelfItems(
            items = items,
            mode = BookshelfSortMode.UPDATED,
            updatedPathWords = setOf("fresh"),
            unreadCounts = mapOf("unread" to 8, "old" to 1),
        )
        assertEquals(listOf("fresh", "unread", "old"), sorted.map { it.path_word })
        assertNotNull(parseRemoteUpdateTimeMillis("2027-01-02"))
        assertNotNull(parseRemoteUpdateTimeMillis("2027-01-02 14:30:00"))
        assertNull(parseRemoteUpdateTimeMillis(""))
    }

    @Test
    fun filterSupportsStatusUnreadAndTagMatching() {
        val items = listOf(
            item("a", "校园恋爱", MediaType.COMIC, categoryId = 0L).copy(status = 0L),
            item("b", "奇幻冒险", MediaType.COMIC, categoryId = 0L).copy(status = 1L),
        )
        val tags = mapOf(
            "comic:a" to listOf("校园", "恋爱"),
            "comic:b" to listOf("奇幻", "校园"),
        )
        val ongoing = filterBookshelfItems(
            items = items,
            mediaType = null,
            hideMediaHub = false,
            categoryId = null,
            query = "",
            statusFilter = BookshelfStatusFilter.ONGOING,
        )
        assertEquals(listOf("a"), ongoing.map { it.path_word })

        val byTag = filterBookshelfItems(
            items = items,
            mediaType = null,
            hideMediaHub = false,
            categoryId = null,
            query = "",
            selectedTags = setOf("奇幻"),
            tagsByItemKey = tags,
        )
        assertEquals(listOf("b"), byTag.map { it.path_word })

        val byTagQuery = filterBookshelfItems(
            items = items,
            mediaType = null,
            hideMediaHub = false,
            categoryId = null,
            query = "恋爱",
            tagsByItemKey = tags,
        )
        assertEquals(listOf("a"), byTagQuery.map { it.path_word })

        val tagCounts = collectBookshelfTagCounts(items, tags)
        assertEquals("校园" to 2, tagCounts.first())
    }

    @Test
    fun recentReadSortOrdersByLastReadHistoryThenFallback() {
        val items = listOf(
            item("a", "未读A", addedAt = 10L, updatedAt = 500L),
            item("b", "刚读B", addedAt = 5L, updatedAt = 100L),
            item("c", "早读C", addedAt = 1L, updatedAt = 200L),
        )
        val sorted = sortBookshelfItems(
            items = items,
            mode = BookshelfSortMode.RECENT_READ,
            lastReadAtByKey = mapOf("comic:b" to 9000L, "comic:c" to 3000L),
        )
        assertEquals(listOf("b", "c", "a"), sorted.map { it.path_word })
    }

    private object CollatorHolder {
        val chinese: Comparator<String> = Comparator { x, y ->
            java.text.Collator.getInstance(java.util.Locale.SIMPLIFIED_CHINESE).compare(x, y)
        }
    }
}

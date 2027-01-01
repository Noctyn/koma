package app.copymanga.feature.reader.model

import app.copymanga.core.network.dto.RoastItemDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class EndCommentsPolicyTest {

    private fun sample(id: Long) = RoastItemDto(
        id = id,
        createAt = "2027-01-01 12:00",
        userId = "u$id",
        userName = "读者$id",
        userAvatar = "https://cdn.example.com/avatar/$id.jpg",
        comment = "好看 $id",
    )

    @Test
    fun `previewComments slices to requested limit`() {
        val list = (1L..10L).map { sample(it) }
        assertEquals(4, EndCommentsPolicy.previewComments(list, 4).size)
        assertEquals(1L, EndCommentsPolicy.previewComments(list, 4).first().id)
        assertEquals(10, EndCommentsPolicy.previewComments(list, 20).size)
        assertEquals(emptyList<RoastItemDto>(), EndCommentsPolicy.previewComments(list, 0))
        assertEquals(emptyList<RoastItemDto>(), EndCommentsPolicy.previewComments(list, -3))
        assertEquals(emptyList<RoastItemDto>(), EndCommentsPolicy.previewComments(emptyList(), 5))
    }

    @Test
    fun `labels reflect loading and remaining state`() {
        assertEquals("本话评论", EndCommentsPolicy.headerText(0, loadedOnce = false))
        assertEquals("本话评论 · 128", EndCommentsPolicy.headerText(128, loadedOnce = true))
        assertEquals("查看全部 128 条", EndCommentsPolicy.moreButtonLabel(shownCount = 8, total = 128))
        assertEquals("共 3 条评论", EndCommentsPolicy.moreButtonLabel(shownCount = 3, total = 3))
        assertEquals("查看评论", EndCommentsPolicy.moreButtonLabel(shownCount = 0, total = 0))
    }

    @Test
    fun `stable keys are unique per chapter`() {
        val k1 = EndCommentsPolicy.endCommentsStableKey("ch-1")
        val k2 = EndCommentsPolicy.endCommentsStableKey("ch-2")
        assertNotEquals(k1, k2)
        assertEquals("end_comments:ch-1", k1)
    }
}

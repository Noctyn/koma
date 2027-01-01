package app.copymanga.core.data.backup

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LocalBackupServiceTest {

    @Test
    fun `encode and decode round-trips categories, favorites, and history`() {
        val original = KomaBackupPayload(
            schemaVersion = 1,
            exportedAt = 1_700_000_000_000L,
            categories = listOf(BackupCategory(id = 10L, name = "追更", sortOrder = 1L)),
            favorites = listOf(
                BackupFavorite(
                    mediaType = "comic",
                    pathWord = "demo-comic",
                    title = "示例漫画",
                    categoryId = 10L,
                    lastChapterName = "第 10 话",
                ),
            ),
            history = listOf(
                BackupHistoryItem(
                    mediaType = "comic",
                    pathWord = "demo-comic",
                    title = "示例漫画",
                    itemId = "ch-10",
                    itemName = "第 10 话",
                    positionValue = 12L,
                    totalValue = 24L,
                ),
            ),
        )

        val json = LocalBackupService.encodePayload(original)
        val decoded = LocalBackupService.decodePayload(json)
        decoded shouldBe original
    }

    @Test
    fun `decode rejects blank input and unsupported schema versions`() {
        shouldThrow<IllegalArgumentException> {
            LocalBackupService.decodePayload("   ")
        }
        shouldThrow<IllegalArgumentException> {
            LocalBackupService.decodePayload("""{"schemaVersion":99,"favorites":[]}""")
        }
    }
}

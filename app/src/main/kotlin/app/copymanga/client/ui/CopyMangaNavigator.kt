package app.copymanga.client.ui

import app.copymanga.client.ui.detail.ComicDetailScreen
import app.copymanga.core.network.dto.ComicSummaryDto
import cafe.adriel.voyager.navigator.Navigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

object CopyMangaNavigator {

    private val opening = AtomicBoolean(false)

    @Volatile
    private var lastOpenedPathWord: String = ""

    @Volatile
    private var lastOpenedAtMs: Long = 0L

    suspend fun openComic(
        navigator: Navigator,
        comic: ComicSummaryDto,
        coverTransitionKey: String? = null,
    ) {
        openComic(
            navigator = navigator,
            pathWord = comic.pathWord,
            title = comic.name,
            cover = comic.cover,
            author = comic.author.joinToString(", ") { it.name },
            coverTransitionKey = coverTransitionKey,
        )
    }

    suspend fun openComic(
        navigator: Navigator,
        pathWord: String,
        title: String,
        cover: String = "",
        author: String? = null,
        coverTransitionKey: String? = null,
    ) {
        if (pathWord.isBlank()) return
        if (!opening.compareAndSet(false, true)) return
        try {
            withContext(Dispatchers.Main) {
                val now = System.currentTimeMillis()
                val alreadyOnSameComic = navigator.lastItemOrNull is ComicDetailScreen &&
                    lastOpenedPathWord == pathWord &&
                    now - lastOpenedAtMs < 1200L
                if (!alreadyOnSameComic) {
                    lastOpenedPathWord = pathWord
                    lastOpenedAtMs = now
                    navigator.push(
                        ComicDetailScreen(
                            pathWord = pathWord,
                            initialTitle = title.ifBlank { pathWord },
                            initialCover = cover,
                            initialAuthor = author.orEmpty(),
                            coverTransitionKey = coverTransitionKey,
                        ),
                    )
                }
            }
        } finally {
            opening.set(false)
        }
    }
}

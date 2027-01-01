package app.copymanga.feature.reader.model

import app.copymanga.core.network.dto.RoastItemDto
import app.copymanga.feature.reader.loader.CopyMangaPageLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

sealed interface PageStatus {
    data object Queued : PageStatus
    data class Loading(val progress: Int = 0) : PageStatus
    data class Ready(val file: File, val isAnimated: Boolean = false) : PageStatus
    data class Error(val message: String) : PageStatus
}

class ReaderPage(
    val index: Int,
    val url: String,
    initialStatus: PageStatus = PageStatus.Queued,
) {
    private val _status = MutableStateFlow(initialStatus)
    val status: StateFlow<PageStatus> = _status.asStateFlow()

    internal fun updateStatus(newStatus: PageStatus) {
        _status.value = newStatus
    }
}

data class ReaderChapterItem(
    val uuid: String,
    val name: String,
    val groupPathWord: String = "default",
    val groupName: String = "默认",
    val index: Int = 0,
    val pageCount: Int = 0,
    val isRead: Boolean = false,
    val lastPageRead: Int = 0,
    val bookmark: Boolean = false,
)

/**
 * Represents one fully loaded chapter inside the seamless multi-chapter reader sliding window.
 */
data class ReaderChapterSession(
    val uuid: String,
    val name: String,
    val loader: CopyMangaPageLoader,
    val isOffline: Boolean,
    val apiPrevUuid: String?,
    val apiNextUuid: String?,
    val groupPathWord: String = "default",
) {
    val pages: List<ReaderPage> get() = loader.pages
}

/**
 * Unified display item rendered by both [WebtoonViewer] and [PagerViewer]:
 * - [SinglePage]: normal full page (`splitHalf = -1`) or dynamic split half (`splitHalf = 0 / 1`) for pager wide-image split
 * - [DoublePage]: side-by-side two-page spread (with solo support when `secondPage == null` for shifted cover or wide image)
 * - [Transition]: chapter transition card between adjacent chapters
 * - [EndComments]: chapter-end comment preview card after a chapter's last page (non-paginated index)
 */
sealed interface ReaderDisplayItem {
    val stableKey: String

    data class SinglePage(
        val session: ReaderChapterSession,
        val page: ReaderPage,
        val splitHalf: Int = -1,
    ) : ReaderDisplayItem {
        override val stableKey: String = "page:${session.uuid}:${page.index}:$splitHalf"
    }

    data class DoublePage(
        val session: ReaderChapterSession,
        val firstPage: ReaderPage,
        val secondPage: ReaderPage?,
    ) : ReaderDisplayItem {
        override val stableKey: String =
            "pair:${session.uuid}:${firstPage.index}:${secondPage?.index ?: -1}"
    }

    data class Transition(
        val fromChapterName: String,
        val toChapterUuid: String?,
        val toChapterName: String?,
        val isNext: Boolean,
        val isPreloading: Boolean = false,
        val isLoaded: Boolean = false,
    ) : ReaderDisplayItem {
        override val stableKey: String =
            "trans:${if (isNext) "next" else "prev"}:${fromChapterName}:${toChapterUuid.orEmpty()}"
    }

    data class EndComments(
        val session: ReaderChapterSession,
    ) : ReaderDisplayItem {
        override val stableKey: String = EndCommentsPolicy.endCommentsStableKey(session.uuid)
    }
}

data class EndCommentsUiState(
    val comments: List<RoastItemDto> = emptyList(),
    val total: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val loadedOnce: Boolean = false,
)

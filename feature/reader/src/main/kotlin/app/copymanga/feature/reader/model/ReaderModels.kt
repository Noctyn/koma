package app.copymanga.feature.reader.model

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
)

/**
 * Represents one fully loaded chapter inside the seamless multi-chapter reader window.
 */
data class ReaderChapterSession(
    val uuid: String,
    val name: String,
    val loader: CopyMangaPageLoader,
    val isOffline: Boolean,
    val apiPrevUuid: String?,
    val apiNextUuid: String?,
) {
    val pages: List<ReaderPage> get() = loader.pages
}

/**
 * Unified display item rendered by both [WebtoonViewer] and [PagerViewer] for seamless
 * multi-chapter reading and optional side-by-side double-page spreads.
 */
sealed interface ReaderDisplayItem {
    val stableKey: String

    data class SinglePage(
        val session: ReaderChapterSession,
        val page: ReaderPage,
    ) : ReaderDisplayItem {
        override val stableKey: String = "page:${session.uuid}:${page.index}"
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
}

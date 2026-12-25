package app.copymanga.feature.reader.model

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

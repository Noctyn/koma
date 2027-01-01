package app.copymanga.client.ui.download

import app.copymanga.core.data.db.Download_task
import app.copymanga.core.data.repository.DownloadStatus
import java.util.Locale

enum class DownloadQueueFilter(val label: String, val statuses: Set<DownloadStatus>) {
    ALL("全部", emptySet()),
    ACTIVE("下载中", setOf(DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED)),
    DONE("已完成", setOf(DownloadStatus.DONE)),
    ERROR("失败", setOf(DownloadStatus.ERROR)),
}

data class DownloadWorkGroup(
    val pathWord: String,
    val mediaType: String,
    val title: String,
    val cover: String,
    val tasks: List<Download_task>,
) {
    val doneCount: Int get() = tasks.count { it.status == DownloadStatus.DONE.value.toLong() }
    val failedCount: Int get() = tasks.count { it.status == DownloadStatus.ERROR.value.toLong() }
    val activeCount: Int get() = tasks.size - doneCount - failedCount
}

fun filterDownloadTasks(
    tasks: List<Download_task>,
    filter: DownloadQueueFilter,
): List<Download_task> =
    if (filter.statuses.isEmpty()) {
        tasks
    } else {
        tasks.filter { DownloadStatus.fromValue(it.status.toInt()) in filter.statuses }
    }

fun groupDownloadTasks(
    tasks: List<Download_task>,
    filter: DownloadQueueFilter,
    titlesByPath: Map<String, String>,
    coversByPath: Map<String, String>,
): List<DownloadWorkGroup> {
    val filtered = filterDownloadTasks(tasks, filter)
    val grouped = LinkedHashMap<String, MutableList<Download_task>>()
    for (t in filtered) {
        grouped.getOrPut(t.path_word) { mutableListOf() }.add(t)
    }
    return grouped.map { (pathWord, list) ->
        DownloadWorkGroup(
            pathWord = pathWord,
            mediaType = list.first().media_type,
            title = titlesByPath[pathWord]?.takeIf(String::isNotBlank) ?: pathWord,
            cover = coversByPath[pathWord].orEmpty(),
            tasks = list,
        )
    }
}

fun resolveFailedRetryTasks(tasks: List<Download_task>): List<Download_task> =
    tasks.filter { DownloadStatus.fromValue(it.status.toInt()) == DownloadStatus.ERROR }

fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

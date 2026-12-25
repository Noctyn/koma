package app.copymanga.core.data.repository

enum class MediaType(val value: String, val label: String) {
    COMIC("comic", "漫画"),
    NOVEL("novel", "轻小说"),
    CARTOON("cartoon", "动画"),
    PORTRAIT("portrait", "写真"),
    ;

    companion object {
        fun fromValue(value: String): MediaType =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: COMIC
    }
}

enum class DownloadStatus(val value: Int) {
    QUEUED(0),
    DOWNLOADING(1),
    DONE(2),
    ERROR(3),
    ;

    companion object {
        fun fromValue(value: Int): DownloadStatus =
            entries.firstOrNull { it.value == value } ?: QUEUED
    }
}

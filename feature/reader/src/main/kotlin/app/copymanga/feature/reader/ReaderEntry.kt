package app.copymanga.feature.reader

import android.content.Context
import android.widget.Toast

/**
 * Navigation contract for launching the standalone CopyManga comic reader.
 * Full native reader rendering engine (Webtoon + Pager + SubsamplingScaleImageView) will be wired in M4.
 */
object ReaderEntry {

    data class LaunchParams(
        val comicPathWord: String,
        val comicTitle: String,
        val chapterUuid: String,
        val chapterName: String = "",
        val startPage: Int = 0,
    )

    fun launch(context: Context, params: LaunchParams) {
        Toast.makeText(
            context,
            "阅读器内核将于 M4 阶段接入：${params.comicTitle} / ${params.chapterName.ifBlank { params.chapterUuid }}",
            Toast.LENGTH_SHORT,
        ).show()
    }
}

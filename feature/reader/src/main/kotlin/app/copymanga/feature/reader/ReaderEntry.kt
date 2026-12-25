package app.copymanga.feature.reader

import android.content.Context

/**
 * Entry point for launching the standalone CopyManga V2 comic reader.
 */
object ReaderEntry {

    data class LaunchParams(
        val comicPathWord: String,
        val comicTitle: String,
        val comicCover: String = "",
        val chapterUuid: String,
        val chapterName: String = "",
        val startPage: Int = 0,
    )

    fun launch(context: Context, params: LaunchParams) {
        val intent = ReaderActivity.newIntent(context, params)
        context.startActivity(intent)
    }
}

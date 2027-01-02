package app.copymanga.core.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import app.copymanga.core.data.db.Bookshelf_category
import app.copymanga.core.data.db.Bookshelf_item
import app.copymanga.core.data.db.Comic_chapter
import app.copymanga.core.data.db.CopyMangaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BookshelfRepository(
    private val database: CopyMangaDatabase,
) {
    private val queries get() = database.copyMangaQueries

    fun observeAllFavorites(): Flow<List<Bookshelf_item>> =
        queries.getAllFavorites().asFlow().mapToList(Dispatchers.IO)

    fun observeFavoritesByType(type: MediaType): Flow<List<Bookshelf_item>> =
        queries.getFavoritesByType(type.value).asFlow().mapToList(Dispatchers.IO)

    fun observeFavoritesByCategory(categoryId: Long): Flow<List<Bookshelf_item>> =
        queries.getFavoritesByCategory(categoryId).asFlow().mapToList(Dispatchers.IO)

    fun observeItem(type: MediaType, pathWord: String): Flow<Bookshelf_item?> =
        queries.getBookshelfItem(type.value, pathWord).asFlow().mapToOneOrNull(Dispatchers.IO)

    fun observeFavoriteCount(): Flow<Long> =
        queries.countFavorites().asFlow().mapToOne(Dispatchers.IO)

    suspend fun getItem(type: MediaType, pathWord: String): Bookshelf_item? = withContext(Dispatchers.IO) {
        queries.getBookshelfItem(type.value, pathWord).executeAsOneOrNull()
    }

    suspend fun upsertItem(
        type: MediaType,
        pathWord: String,
        uuid: String = "",
        title: String,
        cover: String = "",
        author: String = "",
        status: Long = 0L,
        favorite: Boolean = true,
        categoryId: Long = 0L,
        lastChapterName: String = "",
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        queries.upsertBookshelfItem(
            media_type = type.value,
            path_word = pathWord,
            uuid = uuid,
            title = title,
            cover = cover,
            author = author,
            status = status,
            favorite = if (favorite) 1L else 0L,
            category_id = categoryId,
            last_chapter_name = lastChapterName,
            added_at = now,
            updated_at = now,
        )
    }

    suspend fun setFavorite(
        type: MediaType,
        pathWord: String,
        favorite: Boolean,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        queries.setFavorite(
            favorite = if (favorite) 1L else 0L,
            updated_at = now,
            media_type = type.value,
            path_word = pathWord,
        )
    }

    suspend fun setCategory(
        type: MediaType,
        pathWord: String,
        categoryId: Long,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        queries.setCategory(
            category_id = categoryId,
            updated_at = now,
            media_type = type.value,
            path_word = pathWord,
        )
    }

    suspend fun deleteItem(type: MediaType, pathWord: String) = withContext(Dispatchers.IO) {
        queries.deleteBookshelfItem(type.value, pathWord)
    }

    // ---- Comic chapters ----

    fun observeChapters(comicPathWord: String): Flow<List<Comic_chapter>> =
        queries.getChaptersForComic(comicPathWord).asFlow().mapToList(Dispatchers.IO)

    fun observeUnreadCounts(): Flow<Map<String, Int>> =
        queries.getUnreadCountsByComic().asFlow().mapToList(Dispatchers.IO).map { rows ->
            rows.associate { it.comic_path_word to it.unread_count.toInt() }
        }

    suspend fun getChapters(comicPathWord: String): List<Comic_chapter> = withContext(Dispatchers.IO) {
        queries.getChaptersForComic(comicPathWord).executeAsList()
    }

    suspend fun upsertChapters(chapters: List<Comic_chapter>) = withContext(Dispatchers.IO) {
        queries.transaction {
            chapters.forEach { ch ->
                queries.upsertComicChapter(
                    comic_path_word = ch.comic_path_word,
                    chapter_uuid = ch.chapter_uuid,
                    group_path_word = ch.group_path_word,
                    group_name = ch.group_name,
                    chapter_type = ch.chapter_type,
                    name = ch.name,
                    ordered = ch.ordered,
                    chapter_index = ch.chapter_index,
                    upload_date = ch.upload_date,
                    read = ch.read,
                    bookmark = ch.bookmark,
                    last_page_read = ch.last_page_read,
                    total_pages = ch.total_pages,
                )
            }
        }
    }

    suspend fun updateChapterProgress(
        comicPathWord: String,
        chapterUuid: String,
        lastPageRead: Long,
        totalPages: Long,
        read: Boolean,
    ) = withContext(Dispatchers.IO) {
        queries.updateChapterProgress(
            last_page_read = lastPageRead,
            total_pages = totalPages,
            read = if (read) 1L else 0L,
            comic_path_word = comicPathWord,
            chapter_uuid = chapterUuid,
        )
    }

    suspend fun markChapterRead(comicPathWord: String, chapterUuid: String, read: Boolean) =
        withContext(Dispatchers.IO) {
            queries.markChapterRead(
                read = if (read) 1L else 0L,
                comic_path_word = comicPathWord,
                chapter_uuid = chapterUuid,
            )
        }

    suspend fun setChapterBookmark(comicPathWord: String, chapterUuid: String, bookmark: Boolean) =
        withContext(Dispatchers.IO) {
            queries.setChapterBookmark(
                bookmark = if (bookmark) 1L else 0L,
                comic_path_word = comicPathWord,
                chapter_uuid = chapterUuid,
            )
        }

    suspend fun markChaptersRead(
        comicPathWord: String,
        chapterUuids: Collection<String>,
        read: Boolean,
    ) = withContext(Dispatchers.IO) {
        queries.transaction {
            chapterUuids.forEach { uuid ->
                queries.markChapterRead(
                    read = if (read) 1L else 0L,
                    comic_path_word = comicPathWord,
                    chapter_uuid = uuid,
                )
            }
        }
    }

    // ---- Categories ----

    fun observeCategories(): Flow<List<Bookshelf_category>> =
        queries.getAllCategories().asFlow().mapToList(Dispatchers.IO)

    suspend fun createCategory(name: String, sortOrder: Long = 0L) = withContext(Dispatchers.IO) {
        queries.insertCategory(name = name, sort_order = sortOrder)
    }

    suspend fun renameCategory(id: Long, name: String) = withContext(Dispatchers.IO) {
        queries.renameCategory(name = name, id = id)
    }

    suspend fun deleteCategory(id: Long) = withContext(Dispatchers.IO) {
        queries.transaction {
            queries.clearCategoryFromItems(id)
            queries.deleteCategory(id)
        }
    }
}

package com.rahmanilab.lingodo.data.repository

import androidx.room.withTransaction
import com.rahmanilab.lingodo.data.local.LingoDoDatabase
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity
import com.rahmanilab.lingodo.data.local.entity.ReadingChapterEntity
import com.rahmanilab.lingodo.data.local.projection.ReadingBookSummary
import kotlinx.coroutines.flow.Flow

/** The Reading library: books and their chapters. */
class ReadingRepository(private val db: LingoDoDatabase) {

    private val dao get() = db.readingDao()

    // --- books ---

    fun observeBooks(): Flow<List<ReadingBookSummary>> = dao.observeBookSummaries()

    fun observeBook(id: Long): Flow<ReadingBookEntity?> = dao.observeBook(id)

    suspend fun getBook(id: Long): ReadingBookEntity? = dao.getBook(id)

    suspend fun createBook(title: String, description: String): Long {
        val now = System.currentTimeMillis()
        return dao.insertBook(
            ReadingBookEntity(title = title.trim(), description = description.trim(), createdAt = now, updatedAt = now)
        )
    }

    suspend fun updateBook(book: ReadingBookEntity, title: String, description: String) =
        dao.updateBook(
            book.copy(title = title.trim(), description = description.trim(), updatedAt = System.currentTimeMillis())
        )

    /** Deletes the book and, through the foreign-key cascade, all of its chapters. */
    suspend fun deleteBook(id: Long) = dao.deleteBook(id)

    // --- chapters ---

    fun observeChapters(bookId: Long): Flow<List<ReadingChapterEntity>> = dao.observeChapters(bookId)

    suspend fun getChapter(id: Long): ReadingChapterEntity? = dao.getChapter(id)

    /** Adds a chapter at the end of the book. */
    suspend fun addChapter(bookId: Long, title: String, content: String): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val id = dao.insertChapter(
            ReadingChapterEntity(
                bookId = bookId,
                title = title.trim(),
                orderIndex = dao.maxOrderIndex(bookId) + 1,
                content = content.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
        dao.touchBook(bookId, now)
        id
    }

    suspend fun updateChapter(chapter: ReadingChapterEntity, title: String, content: String) =
        db.withTransaction {
            val now = System.currentTimeMillis()
            dao.updateChapter(chapter.copy(title = title.trim(), content = content.trim(), updatedAt = now))
            dao.touchBook(chapter.bookId, now)
        }

    suspend fun deleteChapter(chapter: ReadingChapterEntity) = db.withTransaction {
        dao.deleteChapter(chapter.id)
        dao.touchBook(chapter.bookId, System.currentTimeMillis())
    }
}

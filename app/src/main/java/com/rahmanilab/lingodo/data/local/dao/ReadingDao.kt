package com.rahmanilab.lingodo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity
import com.rahmanilab.lingodo.data.local.entity.ReadingChapterEntity
import com.rahmanilab.lingodo.data.local.projection.ReadingBookSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDao {

    // --- books ---

    @Query(
        """
        SELECT b.*, (SELECT COUNT(*) FROM reading_chapters c WHERE c.bookId = b.id) AS chapterCount
        FROM reading_books b
        WHERE b.workspaceId = :workspaceId
        ORDER BY b.updatedAt DESC, b.id DESC
        """
    )
    fun observeBookSummaries(workspaceId: Long): Flow<List<ReadingBookSummary>>

    @Query("SELECT * FROM reading_books WHERE id = :id")
    fun observeBook(id: Long): Flow<ReadingBookEntity?>

    @Query("SELECT * FROM reading_books WHERE id = :id")
    suspend fun getBook(id: Long): ReadingBookEntity?

    @Insert
    suspend fun insertBook(book: ReadingBookEntity): Long

    @Update
    suspend fun updateBook(book: ReadingBookEntity)

    /** Chapters are removed by the foreign-key cascade. */
    @Query("DELETE FROM reading_books WHERE id = :id")
    suspend fun deleteBook(id: Long)

    @Query("UPDATE reading_books SET updatedAt = :now WHERE id = :id")
    suspend fun touchBook(id: Long, now: Long)

    /** Removes a workspace's whole Reading library; chapters go with their books (foreign-key cascade). */
    @Query("DELETE FROM reading_books WHERE workspaceId = :workspaceId")
    suspend fun deleteBooksForWorkspace(workspaceId: Long)

    // --- chapters ---

    @Query("SELECT * FROM reading_chapters WHERE bookId = :bookId ORDER BY orderIndex ASC, id ASC")
    fun observeChapters(bookId: Long): Flow<List<ReadingChapterEntity>>

    @Query("SELECT * FROM reading_chapters WHERE bookId = :bookId ORDER BY orderIndex ASC, id ASC")
    suspend fun getChapters(bookId: Long): List<ReadingChapterEntity>

    @Query("SELECT * FROM reading_chapters WHERE id = :id")
    suspend fun getChapter(id: Long): ReadingChapterEntity?

    @Query("SELECT COALESCE(MAX(orderIndex), -1) FROM reading_chapters WHERE bookId = :bookId")
    suspend fun maxOrderIndex(bookId: Long): Int

    @Insert
    suspend fun insertChapter(chapter: ReadingChapterEntity): Long

    @Update
    suspend fun updateChapter(chapter: ReadingChapterEntity)

    @Query("DELETE FROM reading_chapters WHERE id = :id")
    suspend fun deleteChapter(id: Long)

    /** Every deck id linked to a book or chapter (used to group decks in Settings). */
    @Query(
        """
        SELECT deckId FROM reading_books WHERE deckId IS NOT NULL
        UNION
        SELECT deckId FROM reading_chapters WHERE deckId IS NOT NULL
        """
    )
    fun observeLinkedDeckIds(): Flow<List<Long>>

    // --- backup / restore ---

    @Query("SELECT * FROM reading_books")
    suspend fun getAllBooks(): List<ReadingBookEntity>

    @Query("SELECT * FROM reading_chapters")
    suspend fun getAllChapters(): List<ReadingChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBooks(books: List<ReadingBookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllChapters(chapters: List<ReadingChapterEntity>)
}

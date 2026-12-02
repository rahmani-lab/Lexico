package com.rahmanilab.lingodo.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** A chapter of a [ReadingBookEntity]; deleting the book deletes its chapters (cascade). */
@Serializable
@Entity(
    tableName = "reading_chapters",
    foreignKeys = [
        ForeignKey(
            entity = ReadingBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("bookId")]
)
data class ReadingChapterEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val bookId: Long,
    val title: String,
    /** Position inside the book (0-based); chapters are listed by this, then by id. */
    val orderIndex: Int,
    /** The full reading text. */
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    /**
     * The deck auto-created for this chapter (a sub-deck of its book's deck) (null for ones that predate the feature). It is not a
     * foreign key on purpose: the user may delete the deck, and the reader then falls back to its
     * normal default deck instead of failing.
     */
    val deckId: Long? = null
)

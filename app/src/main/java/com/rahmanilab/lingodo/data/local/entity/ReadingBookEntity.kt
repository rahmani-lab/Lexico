package com.rahmanilab.lingodo.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A book in the Reading library. A book only carries a [title] and optional [description]/notes
 * (topic, author, context); the reading text itself lives in its [ReadingChapterEntity] rows.
 */
@Serializable
@Entity(tableName = "reading_books")
data class ReadingBookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    /**
     * The deck auto-created for this book (null for ones that predate the feature). It is not a
     * foreign key on purpose: the user may delete the deck, and the reader then falls back to its
     * normal default deck instead of failing.
     */
    val deckId: Long? = null
)

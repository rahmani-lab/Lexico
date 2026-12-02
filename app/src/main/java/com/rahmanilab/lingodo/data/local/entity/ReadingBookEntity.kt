package com.rahmanilab.lingodo.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A book in the Reading library. A book only carries a [title] and optional [description]/notes
 * (topic, author, context); the reading text itself lives in its [ReadingChapterEntity] rows.
 */
@Serializable
@Entity(tableName = "reading_books", indices = [Index("workspaceId")])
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
    val deckId: Long? = null,
    /**
     * The workspace (language_pairs.id) this book belongs to — each workspace has its own Reading
     * library. Not a database foreign key (adding one to an existing table would mean rebuilding it,
     * which would cascade-delete chapters); deleting a workspace removes its books in
     * [com.rahmanilab.lingodo.data.repository.LanguagePairRepository.deletePair] instead.
     */
    val workspaceId: Long = 1L
)

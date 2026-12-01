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
    val updatedAt: Long
)

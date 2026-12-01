package com.rahmanilab.lingodo.data.local.projection

import androidx.room.Embedded
import com.rahmanilab.lingodo.data.local.entity.ReadingBookEntity

/** A book together with how many chapters it holds, for the library list. */
data class ReadingBookSummary(
    @Embedded val book: ReadingBookEntity,
    val chapterCount: Int
)

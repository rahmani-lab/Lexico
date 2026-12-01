package com.rahmanilab.lingodo.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rahmanilab.lingodo.domain.model.Example

/**
 * A previously fetched word lookup, kept on the device so repeat lookups are instant, work offline
 * and use no dictionary/AI quota. Keyed by the normalised (word, part of speech, source language,
 * target language); [normalizedPos] is the part of speech that was *requested* ("" = unspecified).
 * This is a cache, not user data: it is not part of backups and can be cleared at any time.
 */
@Entity(
    tableName = "dictionary_cache",
    indices = [
        Index(
            value = ["normalizedWord", "normalizedPos", "sourceLanguage", "targetLanguage"],
            unique = true
        )
    ]
)
data class DictionaryCacheEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val normalizedWord: String,
    val normalizedPos: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    /** The word as looked up (original casing). */
    val word: String,
    /** The part of speech the lookup resolved to. */
    val partOfSpeech: String,
    val phonetic: String,
    /** Short meaning in the source (native) language. */
    val meaning: String,
    /** Definition in the target language. */
    val definition: String,
    /** Example sentences (with translations when the AI provided them). */
    val examples: List<Example>,
    val synonyms: List<String>,
    val cachedAt: Long
)

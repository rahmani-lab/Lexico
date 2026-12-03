package com.rahmanilab.yamora.data.backup

import com.rahmanilab.yamora.domain.model.Example
import com.rahmanilab.yamora.domain.model.WordForm
import kotlinx.serialization.Serializable

/**
 * The selective export/import bundle: any subset of Reading books (with chapters) and decks (with
 * their sub-decks and cards). Ids in a bundle are only meaningful *inside* the file — importing
 * re-maps every one of them to fresh local ids.
 *
 * It is distinguished from the full-backup file ([BackupData]) by [format]; the importer accepts both.
 */
@Serializable
data class SelectiveBundle(
    val format: String = FORMAT,
    val version: Int = 1,
    val exportedAt: Long = 0L,
    /** Whether the cards carry their SRS state. When false every imported card starts as New. */
    val includeProgress: Boolean = false,
    val decks: List<BundleDeck> = emptyList(),
    val books: List<BundleBook> = emptyList()
) {
    companion object {
        /**
         * Format id written into every bundle. It is a file-format contract, not branding: it is kept
         * as "lingodo-bundle" so files written before the Yamora rename (and files written now) stay
         * readable by every build.
         */
        const val FORMAT = "lingodo-bundle"
    }
}

@Serializable
data class BundleDeck(
    /** Id inside this file only. */
    val id: Long,
    /** Parent deck's id inside this file, or null for a top-level deck. */
    val parentId: Long? = null,
    val name: String,
    val description: String = "",
    val cards: List<BundleCard> = emptyList()
)

@Serializable
data class BundleCard(
    val cardType: String = "VOCABULARY",
    val word: String,
    val partOfSpeech: String = "",
    val phonetic: String = "",
    val pronunciationHint: String = "",
    val meaning: String = "",
    val englishDefinition: String = "",
    val examples: List<Example> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
    val collocations: List<String> = emptyList(),
    val wordForms: List<WordForm> = emptyList(),
    val notes: String = "",
    val source: String = "",
    val languageCode: String = "en-US",
    val tags: List<String> = emptyList(),
    /** SRS state; present only in bundles exported with progress. */
    val schedule: BundleSchedule? = null
)

@Serializable
data class BundleSchedule(
    val state: String = "NEW",
    val dueAt: Long = 0L,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val learningStepIndex: Int = 0,
    val lastReviewedAt: Long? = null,
    val difficulty: Double? = null,
    val stability: Double? = null
)

@Serializable
data class BundleBook(
    val id: Long,
    val title: String,
    val description: String = "",
    /** The book's own deck (id inside this file), when it was exported with it. */
    val deckId: Long? = null,
    val chapters: List<BundleChapter> = emptyList()
)

@Serializable
data class BundleChapter(
    val title: String,
    val orderIndex: Int = 0,
    val content: String = "",
    /** The chapter's sub-deck (id inside this file), when exported with it. */
    val deckId: Long? = null
)

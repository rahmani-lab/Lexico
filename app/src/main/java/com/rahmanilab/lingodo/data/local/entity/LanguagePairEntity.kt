package com.rahmanilab.lingodo.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A study workspace: a pair of a source (native/explanation) language and a target (study) language,
 * e.g. source "fa" / target "de" for a Persian speaker learning German. Decks belong to a pair, and
 * the app filters everything by the currently active pair. A workspace can instead be a GENERAL
 * (non-language) study area, see [mode].
 */
@Serializable
@Entity(
    tableName = "language_pairs",
    indices = [Index(value = ["sourceCode", "targetCode", "name"], unique = true)]
)
data class LanguagePairEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** ISO code of the native/explanation language. */
    val sourceCode: String,
    /** ISO code of the language being studied. */
    val targetCode: String,
    val createdAt: Long,
    /** Optional display name. Required for GENERAL workspaces ("Biology 101"); blank for language pairs. */
    val name: String = "",
    /** [com.rahmanilab.lingodo.domain.model.WorkspaceMode] name; LANGUAGE for every pre-existing workspace. */
    val mode: String = "LANGUAGE"
)

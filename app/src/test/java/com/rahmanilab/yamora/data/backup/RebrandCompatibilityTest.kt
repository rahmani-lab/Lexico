package com.rahmanilab.yamora.data.backup

import com.rahmanilab.yamora.data.local.YamoraDatabase
import com.rahmanilab.yamora.data.local.entity.DeckEntity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the Yamora rename: new exports use the `yamora` name, while files written by LingoDo /
 * Lexico builds and the on-disk storage contracts keep working unchanged.
 */
class RebrandCompatibilityTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    // ---- new default file names ------------------------------------------------------------

    @Test
    fun suggestedFileNamesUseYamoraPrefix() {
        listOf(
            BackupFileNames.CARDS_JSON,
            BackupFileNames.CARDS_CSV,
            BackupFileNames.FULL_BACKUP,
            BackupFileNames.SELECTION
        ).forEach {
            assertTrue(it, it.startsWith("yamora"))
            assertFalse(it, it.contains("lingodo", ignoreCase = true))
            assertFalse(it, it.contains("lexico", ignoreCase = true))
        }
    }

    @Test
    fun bundleFileName_isNamedAfterTheItemWithYamoraExtension() {
        assertEquals("TOEFL.yamora.json", BackupFileNames.bundleFile("TOEFL"))
        assertEquals("yamora.yamora.json", BackupFileNames.bundleFile("   "))
        assertEquals("a_b_c.yamora.json", BackupFileNames.bundleFile("a/b:c"))
    }

    // ---- legacy files still decode ---------------------------------------------------------

    /** A bundle exactly as a pre-rename build wrote it. */
    private val legacyBundle = """
        {"format":"lingodo-bundle","version":1,"exportedAt":1700000000000,"includeProgress":false,
         "decks":[{"id":1,"parentId":null,"name":"Old deck","description":"",
                   "cards":[{"word":"hello","meaning":"salam"}]},
                  {"id":2,"parentId":1,"name":"Lesson","description":"","cards":[]}],
         "books":[{"id":7,"title":"Old book","description":"","deckId":1,
                   "chapters":[{"title":"Ch 1","orderIndex":0,"content":"Hello world","deckId":2}]}]}
    """.trimIndent()

    @Test
    fun legacyBundle_keepsItsFormatIdAndDecodes() {
        assertEquals("lingodo-bundle", SelectiveBundle.FORMAT)
        val bundle = json.decodeFromString(SelectiveBundle.serializer(), legacyBundle)
        assertEquals(SelectiveBundle.FORMAT, bundle.format)
        assertEquals(listOf("Old deck", "Lesson"), bundle.decks.map { it.name })
        assertEquals(2L, bundle.decks.last().id)
        assertEquals(1L, bundle.decks.last().parentId)
        assertEquals("hello", bundle.decks.first().cards.single().word)
        assertEquals(1L, bundle.books.single().deckId)
        assertEquals(2L, bundle.books.single().chapters.single().deckId)
    }

    @Test
    fun newBundle_writesTheSameFormatIdOlderBuildsRecognise() {
        val text = json.encodeToString(SelectiveBundle.serializer(), SelectiveBundle())
        assertTrue(text.contains("\"format\":\"lingodo-bundle\""))
    }

    @Test
    fun legacyFullBackup_decodesWithoutAnyBrandField() {
        val legacy = """{"version":3,"exportedAt":1,"decks":[{"id":1,"name":"Old","createdAt":1,"languagePairId":1}]}"""
        val backup = json.decodeFromString(BackupData.serializer(), legacy)
        assertEquals(3, backup.version)
        assertEquals("Old", backup.decks.single().name)
        assertEquals(DeckEntity.DEFAULT_PAIR_ID, backup.decks.single().languagePairId)
    }

    // ---- storage contracts must not follow the brand ---------------------------------------

    @Test
    fun databaseFileName_isUnchanged() {
        assertEquals("lingodo.db", YamoraDatabase.DATABASE_NAME)
    }
}

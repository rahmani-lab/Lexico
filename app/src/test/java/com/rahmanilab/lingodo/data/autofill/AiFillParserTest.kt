package com.rahmanilab.lingodo.data.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiFillParserTest {

    @Test
    fun parsesTheDocumentedShape_includingPersianMeaning() {
        val data = AiFillParser.parse(
            """{"definition_meaning":"محکم، استوار","phonetic":"/fɜːm/","partOfSpeech":"adjective",
               "definition":"not soft","examples":[{"text":"a firm grip","translation":"گرفتن محکم"}],
               "synonyms":["solid","hard"],"antonyms":["soft"],"collocations":["firm belief"],
               "word_forms":[{"form":"noun","word":"firmness"}],"tags":["adjective","B2"]}"""
        )!!
        assertEquals("محکم، استوار", data.meaning)
        assertEquals("adjective", data.partOfSpeech)
        assertEquals("a firm grip", data.examples.single().text)
        assertEquals("گرفتن محکم", data.examples.single().translation)
        assertEquals(listOf("solid", "hard"), data.synonyms)
        assertEquals("firmness", data.wordForms.single().form)
    }

    @Test
    fun oneOddFieldNoLongerDiscardsTheWholeAnswer() {
        // examples as plain strings, word_forms as a map, synonyms as a comma string:
        val data = AiFillParser.parse(
            """{"meaning":"سلام","examples":["Hello there"],"word_forms":{"plural":"hellos"},
               "synonyms":"hi, hey","definition":"a greeting"}"""
        )!!
        assertEquals("سلام", data.meaning)
        assertEquals("Hello there", data.examples.single().text)
        assertEquals("hellos", data.wordForms.single().form)
        assertEquals("plural", data.wordForms.single().label)
        assertEquals(listOf("hi", "hey"), data.synonyms)
    }

    @Test
    fun acceptsAlternativeKeyNames() {
        val data = AiFillParser.parse("""{"translation":"کتاب","pos":"noun","ipa":"/bʊk/","english_definition":"a set of pages"}""")!!
        assertEquals("کتاب", data.meaning)
        assertEquals("noun", data.partOfSpeech)
        assertEquals("/bʊk/", data.phonetic)
        assertEquals("a set of pages", data.definition)
    }

    @Test
    fun emptyOrInvalidInputGivesNull() {
        assertNull(AiFillParser.parse("not json"))
        assertNull(AiFillParser.parse("{}"))
        assertNull(AiFillParser.parse("""{"meaning":"","examples":[]}"""))
        assertNotNull(AiFillParser.parse("""{"definition":"x"}"""))
        assertTrue(AiFillParser.parse("[1,2]") == null)
    }
}

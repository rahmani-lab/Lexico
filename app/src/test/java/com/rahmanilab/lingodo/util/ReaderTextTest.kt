package com.rahmanilab.lingodo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTextTest {

    private val text = "The firm said, \"We won't stop.\" It's a well-known dog's bone!\nNew line here."

    private fun at(word: String, nth: Int = 0): WordHit? {
        var idx = -1
        repeat(nth + 1) { idx = text.indexOf(word, idx + 1) }
        return ReaderText.wordAt(text, idx + 1)
    }

    @Test
    fun stripsSurroundingPunctuation() {
        assertEquals("said", at("said")!!.word)
        assertEquals("stop", at("stop")!!.word)
        assertEquals("We", at("We")!!.word)
    }

    @Test
    fun keepsInnerApostropheAndHyphen() {
        assertEquals("won't", at("won't")!!.word)
        assertEquals("well-known", at("well-known")!!.word)
    }

    @Test
    fun dropsTrailingPossessive() {
        assertEquals("dog", at("dog's")!!.word)
    }

    @Test
    fun tapOnWhitespaceOrPunctuationFindsNothing() {
        assertNull(ReaderText.wordAt(text, text.indexOf(", ") + 1)) // the space after the comma
        assertNull(ReaderText.wordAt("", 0))
    }

    @Test
    fun tapJustPastTheEndOfAWordStillHitsIt() {
        val end = text.indexOf("firm") + "firm".length
        assertEquals("firm", ReaderText.wordAt(text, end)!!.word)
    }

    @Test
    fun sentenceIsExtractedAroundTheWord() {
        assertEquals("The firm said, \"We won't stop.", at("said")!!.sentence.substringBefore("\" It"))
        assertEquals("New line here.", at("here")!!.sentence)
    }

    @Test
    fun detectsSentenceStart() {
        assertTrue(at("The")!!.atSentenceStart)
        assertFalse(at("firm")!!.atSentenceStart)
    }

    @Test
    fun rangeCoversExactlyTheWord() {
        val hit = at("firm")!!
        assertEquals("firm", text.substring(hit.start, hit.endExclusive))
    }
}

package com.rahmanilab.lingodo.util

/** A word found in a text: its [word] (punctuation stripped) and its character range. */
data class WordHit(
    val word: String,
    val start: Int,
    val endExclusive: Int,
    /** The sentence containing the word, trimmed. */
    val sentence: String,
    /** True when the word opens its sentence, so its capital letter is just grammar. */
    val atSentenceStart: Boolean
)

/** Helpers behind the interactive reader: which word was tapped, and in which sentence. */
object ReaderText {

    private fun isWordChar(text: CharSequence, i: Int): Boolean {
        val c = text[i]
        if (c.isLetterOrDigit()) return true
        // Apostrophes and hyphens only count *inside* a word ("don't", "well-known").
        if (c == '\'' || c == '’' || c == '-') {
            return i > 0 && i < text.length - 1 &&
                text[i - 1].isLetterOrDigit() && text[i + 1].isLetterOrDigit()
        }
        return false
    }

    private fun isSentenceEnd(c: Char) = c == '.' || c == '!' || c == '?' || c == '…' || c == '\n'

    /**
     * The word at [offset] (the tapped character index), or null when the tap landed on
     * whitespace/punctuation. Surrounding punctuation is excluded, and a trailing possessive
     * ("dog's") is dropped so the lookup is for the base word.
     */
    fun wordAt(text: CharSequence, offset: Int): WordHit? {
        if (text.isEmpty()) return null
        var pos = offset.coerceIn(0, text.length - 1)
        // A tap just past the end of a word reports the next character; step back onto the word.
        if (!isWordChar(text, pos)) {
            if (pos > 0 && isWordChar(text, pos - 1)) pos-- else return null
        }
        var start = pos
        while (start > 0 && isWordChar(text, start - 1)) start--
        var end = pos + 1
        while (end < text.length && isWordChar(text, end)) end++

        var word = text.subSequence(start, end).toString()
        val possessive = listOf("'s", "’s").firstOrNull { word.length > it.length + 1 && word.endsWith(it, ignoreCase = true) }
        if (possessive != null) {
            word = word.dropLast(possessive.length)
            end -= possessive.length
        }
        if (word.isBlank()) return null

        // Sentence = from the previous terminator to the next one.
        var sStart = start
        while (sStart > 0 && !isSentenceEnd(text[sStart - 1])) sStart--
        var sEnd = end
        while (sEnd < text.length && !isSentenceEnd(text[sEnd])) sEnd++
        if (sEnd < text.length && text[sEnd] != '\n') sEnd++ // keep the closing . ! ?
        val sentence = text.subSequence(sStart, sEnd.coerceAtMost(text.length)).toString()
            .replace(Regex("\\s+"), " ").trim()

        val before = text.subSequence(sStart, start).toString()
        val atStart = before.all { !it.isLetterOrDigit() }
        return WordHit(word, start, end, sentence, atStart)
    }
}

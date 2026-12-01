package com.rahmanilab.lingodo.util

/**
 * Pulls the JSON payload out of a model reply. Models routinely wrap JSON in ```json fences, add a
 * sentence before/after it, or (Gemini/OpenRouter) return it fenced inside prose. This finds the
 * first complete top-level object/array by bracket matching (aware of strings and escapes), so
 * trailing commentary or a stray brace in it can't corrupt the result.
 */
object AiJson {

    /** Removes ``` / ```json fence lines and surrounding whitespace. */
    fun stripFences(raw: String): String =
        raw.replace(Regex("(?m)^\\s*```[a-zA-Z]*\\s*$"), "").replace("```", "").trim()

    fun extractObject(raw: String): String? = extract(stripFences(raw), '{', '}')

    fun extractArray(raw: String): String? = extract(stripFences(raw), '[', ']')

    private fun extract(text: String, open: Char, close: Char): String? {
        var start = text.indexOf(open)
        while (start >= 0) {
            val end = matchingEnd(text, start, open, close)
            if (end > start) return text.substring(start, end + 1)
            start = text.indexOf(open, start + 1)
        }
        return null
    }

    /** Index of the bracket closing the one at [start], or -1 when it is never closed. */
    private fun matchingEnd(text: String, start: Int, open: Char, close: Char): Int {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                open -> depth++
                close -> if (--depth == 0) return i
            }
        }
        return -1
    }
}

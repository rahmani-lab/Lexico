package com.rahmanilab.lingodo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiJsonTest {

    @Test
    fun extractsObjectFromMarkdownFence() {
        val raw = "```json\n{\"a\": 1, \"b\": \"x\"}\n```"
        assertEquals("{\"a\": 1, \"b\": \"x\"}", AiJson.extractObject(raw))
    }

    @Test
    fun ignoresProseBeforeAndAfter() {
        val raw = "Sure! Here you go:\n{\"word\":\"firm\"}\nHope that helps {really}."
        assertEquals("{\"word\":\"firm\"}", AiJson.extractObject(raw))
    }

    @Test
    fun bracesInsideStringsDoNotBreakMatching() {
        val raw = "{\"text\": \"use } and { carefully\", \"n\": {\"k\": 2}} trailing"
        assertEquals("{\"text\": \"use } and { carefully\", \"n\": {\"k\": 2}}", AiJson.extractObject(raw))
    }

    @Test
    fun escapedQuotesInsideStrings() {
        val raw = "{\"q\": \"she said \\\"hi}\\\"\"}"
        assertEquals(raw, AiJson.extractObject(raw))
    }

    @Test
    fun keepsPersianText() {
        val raw = "```\n{\"definition_meaning\": \"محکم، استوار\"}\n```"
        assertEquals("{\"definition_meaning\": \"محکم، استوار\"}", AiJson.extractObject(raw))
    }

    @Test
    fun extractsArray() {
        assertEquals("[{\"a\":1},{\"a\":2}]", AiJson.extractArray("here: [{\"a\":1},{\"a\":2}] done"))
    }

    @Test
    fun returnsNullWhenNothingUsable() {
        assertNull(AiJson.extractObject("no json here"))
        assertNull(AiJson.extractObject("{\"unclosed\": 1"))
        assertNull(AiJson.extractArray("{}"))
    }
}

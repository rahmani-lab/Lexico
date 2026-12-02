package com.rahmanilab.lingodo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProviderTest {

    @Test
    fun everyDefaultModelIsAmongItsPresets() {
        AiProvider.entries.forEach { assertTrue(it.name, it.defaultModel in it.presetModels) }
    }

    @Test
    fun openRouterUsesTheFreeRouterAndFreeSuffixPresets() {
        assertEquals("openrouter/free", AiProvider.OPENROUTER.defaultModel)
        AiProvider.OPENROUTER.presetModels
            .filter { it != "openrouter/free" }
            .forEach { assertTrue(it, it.endsWith(":free")) }
    }

    @Test
    fun activeDefaults() {
        assertEquals("llama-3.3-70b-versatile", AiProvider.GROQ.defaultModel)
        assertTrue(AiProvider.GEMINI.defaultModel.startsWith("gemini-2"))
    }

    @Test
    fun fallbackParsing() {
        assertNull(AiProvider.fromNameOrNull(""))
        assertNull(AiProvider.fromNameOrNull("nope"))
        assertEquals(AiProvider.GROQ, AiProvider.fromNameOrNull("GROQ"))
    }
}

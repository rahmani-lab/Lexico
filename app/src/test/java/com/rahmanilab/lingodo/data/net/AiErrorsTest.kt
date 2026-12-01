package com.rahmanilab.lingodo.data.net

import com.rahmanilab.lingodo.domain.model.AiProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class AiErrorsTest {

    private fun wrap(cause: Throwable, provider: AiProvider = AiProvider.GROQ, model: String = "old-model") =
        AiException(provider, model, cause)

    @Test
    fun http429_isRateLimit_andSuggestsSwitching() {
        val msg = AiErrors.friendlyMessage(wrap(HttpJson.HttpException(429, "{\"error\":\"rate_limit_exceeded\"}")))
        assertTrue(msg, msg.startsWith("Rate limit exceeded for Groq"))
        assertTrue(msg, "switch to another model" in msg)
        assertTrue(msg, "old-model" in msg)
    }

    @Test
    fun http404And400_areModelProblems() {
        val m404 = AiErrors.friendlyMessage(wrap(HttpJson.HttpException(404, "model_not_found")))
        val m400 = AiErrors.friendlyMessage(wrap(HttpJson.HttpException(400, "model_decommissioned")))
        assertTrue(m404, "rejected the model" in m404 && "HTTP 404" in m404)
        assertTrue(m400, "deprecated" in m400 && "HTTP 400" in m400)
    }

    @Test
    fun http401_isInvalidKey() {
        val msg = AiErrors.friendlyMessage(wrap(HttpJson.HttpException(401, "unauthorized"), AiProvider.OPENROUTER))
        assertEquals(AiErrors.invalidKey("OpenRouter"), msg)
    }

    @Test
    fun geminiBadKeyComesBackAs400_butIsReportedAsKeyProblem() {
        val msg = AiErrors.friendlyMessage(
            wrap(HttpJson.HttpException(400, "{\"error\":{\"message\":\"API key not valid. Please pass a valid API key.\"}}"), AiProvider.GEMINI)
        )
        assertTrue(msg, msg.startsWith("Invalid API key for Google Gemini"))
    }

    @Test
    fun timeoutAndOffline() {
        assertTrue(AiErrors.friendlyMessage(wrap(SocketTimeoutException("read timed out"))).contains("timed out"))
        assertEquals(AiErrors.NO_INTERNET, AiErrors.friendlyMessage(wrap(UnknownHostException("host"))))
    }

    @Test
    fun serverErrors() {
        val msg = AiErrors.friendlyMessage(wrap(HttpJson.HttpException(503, "overloaded")))
        assertTrue(msg, "HTTP 503" in msg)
    }

    @Test
    fun appMessagesPassThrough_andUnknownFallsBackToGeneral() {
        assertEquals("Add an AI key", AiErrors.friendlyMessage(IllegalStateException("Add an AI key")))
        assertEquals(AiErrors.GENERAL, AiErrors.friendlyMessage(RuntimeException("boom")))
        assertEquals(AiErrors.GENERAL, AiErrors.friendlyMessage(null))
    }
}

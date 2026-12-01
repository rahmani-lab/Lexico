package com.rahmanilab.lingodo.data.autofill

import com.rahmanilab.lingodo.data.net.AiException
import com.rahmanilab.lingodo.data.repository.AiConfigRepository
import com.rahmanilab.lingodo.domain.model.AiProvider
import kotlinx.coroutines.CancellationException

/**
 * The single entry point for every AI request in the app. It resolves the selected provider, its
 * (editable) model id and key, and — when the user configured a fallback provider — automatically
 * retries there if the primary one is rate-limited (HTTP 429) or otherwise fails. Failures are
 * rethrown as [AiException] so the UI can say which provider/model needs attention.
 */
class AiChatService(
    private val aiConfig: AiConfigRepository,
    private val llm: LlmClient
) {

    /** True when the selected provider has an API key. */
    suspend fun isConfigured(): Boolean = aiConfig.hasKeyForCurrent()

    /**
     * @param jsonMode the reply must be a JSON document (lets Gemini return bare JSON).
     * @throws IllegalStateException when no key is configured.
     * @throws AiException when the request (and the fallback, if any) failed; carries the *primary*
     *   provider's failure, since that is the one the user can act on.
     */
    suspend fun chat(system: String, user: String, jsonMode: Boolean = false): String {
        val primary = aiConfig.currentProvider()
        val key = aiConfig.getKey(primary)?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Add an AI key in Settings → AI Auto-fill.")
        val primaryError = try {
            return call(primary, key, system, user, jsonMode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            e
        }

        val fallback = aiConfig.currentFallback()
        val fallbackKey = fallback?.takeIf { it != primary }?.let { aiConfig.getKey(it) }?.takeIf { it.isNotBlank() }
        if (fallback != null && fallbackKey != null) {
            try {
                return call(fallback, fallbackKey, system, user, jsonMode)
            } catch (e: CancellationException) {
                throw e
            } catch (_: AiException) {
                // Both failed: report the primary provider's problem.
            }
        }
        throw primaryError
    }

    private suspend fun call(
        provider: AiProvider,
        key: String,
        system: String,
        user: String,
        jsonMode: Boolean
    ): String {
        val model = aiConfig.currentModel(provider)
        return try {
            llm.chat(provider, model, key, system, user, jsonMode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw AiException(provider, model, e)
        }
    }
}

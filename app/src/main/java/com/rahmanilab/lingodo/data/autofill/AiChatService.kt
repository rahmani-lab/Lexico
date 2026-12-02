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

    /** OpenRouter's currently free model ids (public endpoint). */
    suspend fun openRouterFreeModels(): List<String> = llm.openRouterFreeModels()

    /** True when AI is switched on in Settings **and** the selected provider has an API key. */
    suspend fun isConfigured(): Boolean = aiConfig.isEnabled() && aiConfig.hasKeyForCurrent()

    /** Why [isConfigured] is false, as a user-facing sentence. */
    suspend fun unavailableReason(): String =
        if (!aiConfig.isEnabled()) "AI features are turned off in Settings → AI."
        else "Add an AI key in Settings → AI Auto-fill."

    /**
     * @param jsonMode the reply must be a JSON document (lets Gemini return bare JSON).
     * @throws IllegalStateException when no key is configured.
     * @throws AiException when the request (and the fallback, if any) failed; carries the *primary*
     *   provider's failure, since that is the one the user can act on.
     */
    suspend fun chat(system: String, user: String, jsonMode: Boolean = false): String {
        if (!aiConfig.isEnabled()) throw IllegalStateException(unavailableReason())
        val primary = aiConfig.currentProvider()
        val key = aiConfig.getKey(primary)?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(unavailableReason())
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

    /**
     * One request to [provider]. When the configured model is one of the provider's own presets and
     * the provider answers "no such model" (HTTP 404, or 400 mentioning the model — presets go
     * stale as free tiers rotate), the other presets are tried in turn and the first one that works
     * becomes the stored choice. A model the user typed in themselves is never swapped silently.
     */
    private suspend fun call(
        provider: AiProvider,
        key: String,
        system: String,
        user: String,
        jsonMode: Boolean
    ): String {
        val model = aiConfig.currentModel(provider)
        try {
            return llm.chat(provider, model, key, system, user, jsonMode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isModelNotFound(e) && model in provider.presetModels) {
                for (alt in provider.presetModels.filter { it != model }.take(MAX_MODEL_RETRIES)) {
                    try {
                        val reply = llm.chat(provider, alt, key, system, user, jsonMode)
                        aiConfig.setModel(provider, alt)
                        return reply
                    } catch (c: CancellationException) {
                        throw c
                    } catch (_: Exception) {
                        // try the next preset
                    }
                }
            }
            throw AiException(provider, model, e)
        }
    }

    private companion object {
        const val MAX_MODEL_RETRIES = 2

        fun isModelNotFound(e: Exception): Boolean {
            val http = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<com.rahmanilab.lingodo.data.net.HttpJson.HttpException>().firstOrNull()
                ?: return false
            val body = http.bodySnippet.lowercase()
            return http.code == 404 ||
                (http.code == 400 && ("model" in body)) ||
                "no endpoints found" in body || "model_not_found" in body
        }
    }
}

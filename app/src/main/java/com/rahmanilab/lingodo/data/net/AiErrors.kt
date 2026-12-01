package com.rahmanilab.lingodo.data.net

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Maps raw network/API failures into short, actionable, user-facing messages so technical payloads
 * (HTTP bodies, stack traces…) never reach the UI. Each message says what went wrong and what to
 * do about it: wait, change the model, fix the key, or check the connection.
 */
object AiErrors {

    fun friendlyMessage(error: Throwable?): String {
        if (error == null) return GENERAL
        val chain = error.causes().toList()
        val ai = chain.filterIsInstance<AiException>().firstOrNull()
        val who = ai?.provider?.displayName?.substringBefore(" (") ?: "The AI provider"
        val model = ai?.model.orEmpty()

        // Raw HTTP failures carry the provider's status + payload — never show them directly.
        val http = chain.filterIsInstance<HttpJson.HttpException>().firstOrNull()
        if (http != null) {
            val body = http.bodySnippet.lowercase()
            return when {
                // Gemini reports a bad key as HTTP 400 ("API key not valid"), not 401.
                http.code == 401 || http.code == 403 || "api key not valid" in body ||
                    "api_key_invalid" in body || "invalid api key" in body || "invalid_api_key" in body ->
                    invalidKey(who)
                http.code == 402 || "credit_balance" in body || "insufficient balance" in body ||
                    "insufficient_balance" in body -> unavailable(who)
                http.code == 429 || "rate limit" in body || "rate_limit" in body ||
                    "resource_exhausted" in body || "insufficient_quota" in body -> rateLimited(who, model)
                http.code == 400 || http.code == 404 || http.code == 410 ||
                    "model_not_found" in body || "decommissioned" in body -> invalidModel(who, model, http.code)
                http.code in 500..599 -> serverError(who, http.code)
                else -> GENERAL
            }
        }

        if (chain.any { it is SocketTimeoutException }) return timedOut(who)
        if (chain.any { it is UnknownHostException || it is ConnectException }) return NO_INTERNET
        // No HTTP error left, so any remaining IO failure is a connectivity problem.
        if (chain.any { it is IOException }) return NO_INTERNET

        // Preserve the app's own intentional, already-friendly signals (e.g. "Add an AI key…");
        // anything else (parsing errors, etc.) falls back to the generic message.
        val appMessage = chain.firstOrNull { it is IllegalStateException }?.message
        return appMessage?.takeIf { it.isNotBlank() } ?: GENERAL
    }

    private fun Throwable.causes(): Sequence<Throwable> = generateSequence(this) { it.cause }

    fun rateLimited(who: String, model: String) =
        "Rate limit exceeded for $who${model.modelSuffix()}. Wait a minute, or switch to another model " +
            "or provider in Settings → AI."

    fun invalidModel(who: String, model: String, code: Int) =
        "$who rejected the model${model.modelSuffix()} (HTTP $code). It may be deprecated or the ID is wrong — " +
            "pick another model or enter a current model ID in Settings → AI."

    fun invalidKey(who: String) =
        "Invalid API key for $who. Check or replace the key in Settings → AI."

    fun timedOut(who: String) =
        "The request to $who timed out. Check your connection, or try a faster model or another provider."

    fun serverError(who: String, code: Int) =
        "$who is having problems right now (HTTP $code). Try again later or switch provider in Settings → AI."

    private fun unavailable(who: String) =
        "$who reports no remaining credit or billing problem. Add credit, or switch provider/model in Settings → AI."

    private fun String.modelSuffix() = if (isBlank()) "" else " (“$this”)"

    const val NO_INTERNET = "No internet connection. Please check your network and try again."
    const val GENERAL = "Something went wrong while fetching data. Please try again."
}

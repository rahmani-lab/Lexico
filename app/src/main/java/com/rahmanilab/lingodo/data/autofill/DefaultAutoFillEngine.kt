package com.rahmanilab.lingodo.data.autofill

import com.rahmanilab.lingodo.data.net.AiErrors
import com.rahmanilab.lingodo.data.repository.AiConfigRepository
import com.rahmanilab.lingodo.data.repository.DictionaryCacheRepository
import com.rahmanilab.lingodo.data.repository.DictionaryConfigRepository
import com.rahmanilab.lingodo.data.translate.OfflineTranslator
import com.rahmanilab.lingodo.domain.autofill.AutoFillData
import com.rahmanilab.lingodo.domain.autofill.AutoFillEngine
import com.rahmanilab.lingodo.domain.autofill.AutoFillOutcome
import com.rahmanilab.lingodo.domain.model.DictionarySource
import com.rahmanilab.lingodo.domain.model.Language

/**
 * Live 3-tier auto-fill orchestrator:
 *  1. keyless [DictionaryClient] (English targets) for phonetics, audio, POS, examples, synonyms;
 *  2. and 3. the BYOK [AiEnricher] for the source-language meaning, translated examples,
 *     collocations, and the auto-detected grammatical class + word forms/inflections.
 *
 * Results are merged (the dictionary is authoritative for phonetics; the AI for meaning/forms).
 */
class DefaultAutoFillEngine(
    private val aiConfig: AiConfigRepository,
    private val dictionaryClient: DictionaryClient,
    private val merriamWebsterClient: MerriamWebsterClient,
    private val dictionaryConfig: DictionaryConfigRepository,
    private val aiEnricher: AiEnricher,
    private val cache: DictionaryCacheRepository,
    private val offlineTranslator: OfflineTranslator
) : AutoFillEngine {

    /**
     * Tier 1 lookup through the dictionary the user selected in Settings. A configured publisher
     * dictionary (Merriam-Webster / Oxford) is tried first and falls back to the keyless one, so a
     * missing key or a miss never blocks auto-fill.
     */
    private suspend fun lookUpDictionary(word: String, targetCode: String, pos: String): AutoFillData? {
        if (targetCode != "en") return null
        val source = dictionaryConfig.currentSource()
        val preferred = when (source) {
            DictionarySource.MERRIAM_WEBSTER_LEARNERS ->
                dictionaryConfig.getKey(source)?.takeIf { it.isNotBlank() }?.let { key ->
                    runCatching { merriamWebsterClient.lookup(word, key, pos) }.getOrNull()
                }
            // Oxford requires paid credentials; until a key is present we simply use the free tier.
            else -> null
        }
        return preferred ?: runCatching { dictionaryClient.lookup(word, pos) }.getOrNull()
    }

    override suspend fun enrich(
        word: String,
        sourceCode: String,
        targetCode: String,
        partOfSpeech: String,
        context: String,
        refresh: Boolean
    ): AutoFillOutcome {
        val trimmed = word.trim()
        if (trimmed.isBlank()) return AutoFillOutcome.Unavailable("Type a word first, then tap auto-fill.")

        val sourceName = cleanName(sourceCode)
        val targetName = cleanName(targetCode)
        val pos = partOfSpeech.trim()

        // 1. Local cache: instant, offline, no API usage. Skipped when the user asks to refresh.
        if (!refresh) {
            runCatching { cache.get(trimmed, pos, sourceCode, targetCode) }.getOrNull()?.let {
                return AutoFillOutcome.Success(it)
            }
        }

        val dictionary = lookUpDictionary(trimmed, targetCode, pos)

        // Master switch off → no cloud call at all: Free Dictionary + on-device ML Kit only.
        val aiOn = aiConfig.isEnabled()
        val aiResult = runCatching { aiEnricher.enrich(trimmed, sourceName, targetName, pos, context.trim()) }
        val aiData = aiResult.getOrNull()

        // No translation from the cloud (no key, or the AI failed / returned nothing): fall back to
        // on-device ML Kit so the meaning is still filled. It never downloads by itself, so when a
        // language model is missing the user is told how to get it instead.
        val needsMeaning = (aiData?.meaning ?: "").isBlank()
        var offlineMeaning: String? = null
        var offlineHint = ""
        if (needsMeaning) {
            when (runCatching { offlineTranslator.availability(targetCode, sourceCode) }.getOrNull()) {
                OfflineTranslator.Availability.Ready ->
                    offlineMeaning = offlineTranslator.translateIfReady(trimmed, targetCode, sourceCode)
                is OfflineTranslator.Availability.NeedsDownload ->
                    offlineHint = "Offline translation needs a one-time model download — open Settings → Offline translation."
                else -> Unit
            }
        }

        if (dictionary == null && aiData == null) {
            val failure = aiResult.exceptionOrNull()
            if (offlineMeaning != null) {
                // Nothing from the dictionary or the AI, but the on-device translation still helps.
                val warning = failure?.let { AiErrors.friendlyMessage(it) }.orEmpty()
                return AutoFillOutcome.Success(AutoFillData(meaning = offlineMeaning, warning = warning))
            }
            val message = when {
                !aiOn -> "No dictionary or offline result for this word."
                !aiConfig.hasKeyForCurrent() ->
                    "No dictionary result. Add an AI provider key in Settings → AI Auto-fill for full auto-fill."
                failure != null -> AiErrors.friendlyMessage(failure)
                else -> "Auto-fill couldn't find data for this word."
            }
            val full = listOf(message, offlineHint).filter { it.isNotBlank() }.joinToString(" ")
            return if (!aiOn || !aiConfig.hasKeyForCurrent()) AutoFillOutcome.Unavailable(full) else AutoFillOutcome.Error(full)
        }

        var merged = merge(dictionary, aiData, pos, contextual = context.isNotBlank() && aiData != null)
        if (merged.meaning.isBlank() && offlineMeaning != null) merged = merged.copy(meaning = offlineMeaning)

        // The AI was configured but failed (rate limit, bad model…): show what we have plus the
        // reason, and don't cache the incomplete result.
        val aiFailure = aiResult.exceptionOrNull()
        if (aiFailure != null) {
            val warning = listOf(AiErrors.friendlyMessage(aiFailure), offlineHint).filter { it.isNotBlank() }.joinToString(" ")
            return AutoFillOutcome.Success(merged.copy(warning = warning))
        }
        if (offlineHint.isNotBlank()) return AutoFillOutcome.Success(merged.copy(warning = offlineHint))

        // 2. Remember the successful lookup for next time — but not a dictionary-only result when an
        // AI key is configured yet the AI gave nothing usable (it would hide the AI data later).
        if (aiData != null || !aiOn || !aiConfig.hasKeyForCurrent()) {
            runCatching { cache.put(trimmed, pos, sourceCode, targetCode, merged) }
        }
        return AutoFillOutcome.Success(merged)
    }

    private fun merge(
        dictionary: AutoFillData?,
        ai: AutoFillData?,
        pinnedPos: String,
        contextual: Boolean
    ): AutoFillData {
        val d = dictionary ?: AutoFillData()
        val a = ai ?: AutoFillData()
        return AutoFillData(
            phonetic = d.phonetic.ifBlank { a.phonetic },
            // A part of speech the user pinned always wins over whatever the sources report.
            // With a sentence for context the AI picks the fitting sense, so it outranks the
            // dictionary's most-common-sense guess.
            partOfSpeech = pinnedPos.ifBlank {
                if (contextual) a.partOfSpeech.ifBlank { d.partOfSpeech }
                else d.partOfSpeech.ifBlank { a.partOfSpeech }
            },
            meaning = a.meaning.ifBlank { d.meaning },
            definition = if (contextual) a.definition.ifBlank { d.definition } else d.definition.ifBlank { a.definition },
            // Prefer AI examples (they carry translations); fall back to dictionary examples.
            examples = a.examples.ifEmpty { d.examples },
            synonyms = (d.synonyms + a.synonyms).distinct().take(8),
            antonyms = (d.antonyms + a.antonyms).distinct().take(8),
            collocations = a.collocations.ifEmpty { d.collocations },
            wordForms = a.wordForms.ifEmpty { d.wordForms },
            tags = (a.tags + d.tags).distinct().take(6),
            audioUrl = d.audioUrl ?: a.audioUrl
        )
    }

    /** "German — Deutsch" -> "German", for a clean prompt. */
    private fun cleanName(code: String): String =
        Language.fromCode(code).displayName.substringBefore(" —").trim()
}

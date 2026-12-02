package com.rahmanilab.lingodo.data.autofill

import com.rahmanilab.lingodo.domain.autofill.AutoFillData
import com.rahmanilab.lingodo.util.AiJson

/**
 * Tiers 2–3 of the auto-fill engine: asks the user's BYOK LLM for structured card data, including a
 * translation/definition in the native (source) language and the word's full family — verb tenses
 * *and* the related noun / adjective / adverb derivatives. Returns null when no key is configured or
 * the model doesn't return usable JSON.
 */
class AiEnricher(
    private val aiChat: AiChatService
) {

    suspend fun enrich(
        word: String,
        sourceName: String,
        targetName: String,
        partOfSpeech: String = "",
        context: String = ""
    ): AutoFillData? {
        if (!aiChat.isConfigured()) return null

        val system = "You are an expert lexicographer for the language-learning app Lingodo. " +
            "Return ONLY a raw JSON object with NO markdown formatting, NO backticks, and NO extra text."
        // Failures propagate (as AiException) so the caller can show an actionable message.
        val raw = aiChat.chat(
            system,
            buildPrompt(word, sourceName, targetName, partOfSpeech.trim(), context),
            jsonMode = true
        )
        val jsonText = AiJson.extractObject(raw) ?: return null
        return AiFillParser.parse(jsonText)
    }

    /**
     * The standardized prompt. [sourceName] is the native language the meaning is written in;
     * [targetName] is the study language the word belongs to.
     */
    private fun buildPrompt(
        word: String,
        sourceName: String,
        targetName: String,
        partOfSpeech: String,
        context: String = ""
    ): String {
        // The sentence the word appeared in: lets the model choose the sense that actually fits.
        val contextRule = if (context.isBlank()) "" else """

        CONTEXT: the word appeared in this sentence: "$context"
        Choose the sense, part of speech and meaning that the word has IN THIS SENTENCE.
        Prefer using this sentence as the first example.
        """.trimIndent()

        val posRule = if (partOfSpeech.isBlank()) "" else """

        CRITICAL — PART OF SPEECH LOCK: treat "$word" STRICTLY as a $partOfSpeech.
        Every field (definition_meaning, definition, examples, synonyms, antonyms, collocations and
        word_forms) MUST describe ONLY the $partOfSpeech sense. Ignore all other senses completely —
        e.g. if asked for the noun sense of a word, never return its adjective or verb meaning.
        Set "partOfSpeech" to exactly "$partOfSpeech".
        """.trimIndent()

        return """
        Analyze the $targetName word or phrase: "$word" and return ONLY a raw JSON object with NO
        markdown formatting, NO backticks, and NO extra text.

        Translate/Define the word into: $sourceName.
        $contextRule
        $posRule

        Rules for "word_forms":
        1. If "$word" is a VERB:
           - Include inflections: "past tense", "past participle", "gerund", "3rd person singular".
           - CRITICAL: also include related word families/derivatives: "noun", "adjective", "adverb" (if they exist).
        2. If "$word" is a NOUN / ADJECTIVE / ADVERB:
           - Include related word family forms: "verb", "noun", "adjective", "adverb" (whichever apply).
           - Include plural or comparative/superlative forms if applicable.

        STRICT REQUIREMENTS — Spark must fill the whole card:
        - "definition_meaning" is REQUIRED and must NEVER be empty: the translation/meaning of the
          $targetName word, written ONLY in $sourceName using that language's own script.
        - "definition" is REQUIRED: a short definition in $targetName.
        - "phonetic" and "partOfSpeech" are REQUIRED.
        - "examples" must contain at least 2 natural $targetName sentences, each with its
          $sourceName translation in "translation". Every example is an object with "text" and "translation".
        - Give at least 3 "synonyms" and 2 "antonyms" when the word has them, and 2-4 "collocations".
        - Use exactly the keys shown below. Arrays must contain plain strings (or the objects shown).

        Return exactly this JSON structure (use empty strings/arrays only when truly unknown):
        {
          "definition_meaning": "clear, concise translation or definition in $sourceName",
          "phonetic": "IPA transcription of the $targetName word",
          "partOfSpeech": "one of noun, verb, adjective, adverb, phrase, idiom, phrasal verb, preposition",
          "definition": "a simple definition of the word in $targetName",
          "examples": [{"text": "an example sentence in $targetName", "translation": "its translation in $sourceName"}],
          "synonyms": ["synonym1", "synonym2", "synonym3"],
          "antonyms": ["antonym1", "antonym2"],
          "collocations": ["collocation1", "collocation2"],
          "word_forms": [{"form": "noun", "word": "..."}, {"form": "adjective", "word": "..."}, {"form": "past tense", "word": "..."}],
          "tags": ["part_of_speech", "cefr_level_or_topic"]
        }
        """.trimIndent()
    }
}

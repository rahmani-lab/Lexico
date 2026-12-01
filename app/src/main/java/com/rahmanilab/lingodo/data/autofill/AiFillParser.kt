package com.rahmanilab.lingodo.data.autofill

import com.rahmanilab.lingodo.domain.autofill.AutoFillData
import com.rahmanilab.lingodo.domain.model.Example
import com.rahmanilab.lingodo.domain.model.WordForm
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Lenient reader for the AI auto-fill reply. Strict decoding used to throw away the *whole* answer
 * when a model deviated in one field (e.g. `"examples": ["a sentence"]` instead of objects, or
 * `word_forms` as a map), which is why Spark often filled only the dictionary fields and never the
 * translation. Here every field is read independently, accepts the common alternative shapes and
 * key names, and a bad field just stays empty.
 */
object AiFillParser {

    fun parse(jsonText: String): AutoFillData? {
        val root = runCatching { Json.parseToJsonElement(jsonText) }.getOrNull() as? JsonObject ?: return null
        val data = AutoFillData(
            phonetic = root.string("phonetic", "ipa", "pronunciation"),
            partOfSpeech = root.string("partOfSpeech", "part_of_speech", "pos"),
            meaning = root.string("definition_meaning", "meaning", "translation", "translated_meaning"),
            definition = root.string("definition", "english_definition"),
            examples = examples(root["examples"] ?: root["example"]),
            synonyms = strings(root["synonyms"]),
            antonyms = strings(root["antonyms"]),
            collocations = strings(root["collocations"]),
            wordForms = wordForms(root["word_forms"] ?: root["wordForms"]),
            tags = strings(root["tags"])
        )
        val empty = data.meaning.isBlank() && data.definition.isBlank() && data.examples.isEmpty() &&
            data.phonetic.isBlank() && data.synonyms.isEmpty()
        return if (empty) null else data
    }

    private fun JsonObject.string(vararg keys: String): String =
        keys.firstNotNullOfOrNull { k -> (this[k] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } }
            .orEmpty()

    private fun strings(element: JsonElement?): List<String> = when (element) {
        is JsonArray -> element.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
        // "a, b, c" or "a; b"
        is JsonPrimitive -> element.contentOrNull.orEmpty().split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
        else -> emptyList()
    }

    private fun examples(element: JsonElement?): List<Example> {
        val items = when (element) {
            is JsonArray -> element.toList()
            null -> emptyList()
            else -> listOf(element)
        }
        return items.mapNotNull { item ->
            when (item) {
                is JsonPrimitive -> item.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { Example(it) }
                is JsonObject -> {
                    val text = item.string("text", "sentence", "example", "en")
                    if (text.isEmpty()) null else Example(text, item.string("translation", "translated", "meaning"))
                }
                else -> null
            }
        }
    }

    private fun wordForms(element: JsonElement?): List<WordForm> = when (element) {
        is JsonArray -> element.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val word = obj.string("word", "value", "text")
            if (word.isEmpty()) null else WordForm(obj.string("form", "label", "type"), word)
        }
        // {"past tense": "went", "gerund": "going"}
        is JsonObject -> element.mapNotNull { (label, value) ->
            (value as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { WordForm(label, it) }
        }
        else -> emptyList()
    }
}

package com.rahmanilab.lingodo.data.practice

import com.rahmanilab.lingodo.data.preferences.SettingsRepository
import com.rahmanilab.lingodo.domain.practice.WritingPrompt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/** Manages built-in and user-defined Writing & Grammar prompts and the active selection. */
class WritingPromptRepository(private val settings: SettingsRepository) {

    private val json = Json { ignoreUnknownKeys = true }

    /** Built-in presets (with any user edits applied) followed by the user's own prompts. */
    val prompts: Flow<List<WritingPrompt>> =
        settings.customWritingPromptsJson.map { merge(decode(it)) }

    val activePromptId: Flow<String> =
        settings.activeWritingPromptId.map { it.ifBlank { WritingPrompt.DEFAULT_ID } }

    suspend fun allPrompts(): List<WritingPrompt> =
        merge(decode(settings.currentCustomWritingPromptsJson()))

    suspend fun activePrompt(): WritingPrompt {
        val id = settings.currentActiveWritingPromptId().ifBlank { WritingPrompt.DEFAULT_ID }
        return allPrompts().firstOrNull { it.id == id } ?: WritingPrompt.default()
    }

    suspend fun setActive(id: String) = settings.setActiveWritingPromptId(id)

    suspend fun save(prompt: WritingPrompt) {
        val id = prompt.id.ifBlank { "wprompt_custom_${UUID.randomUUID()}" }
        val toSave = prompt.copy(id = id, builtIn = false)
        val custom = decode(settings.currentCustomWritingPromptsJson()).toMutableList()
        val index = custom.indexOfFirst { it.id == id }
        if (index >= 0) custom[index] = toSave else custom.add(toSave)
        settings.setCustomWritingPromptsJson(json.encodeToString(custom))
    }

    /** Deletes a custom prompt, or resets an edited built-in one back to its default text. */
    suspend fun delete(id: String) {
        val custom = decode(settings.currentCustomWritingPromptsJson()).filterNot { it.id == id }
        settings.setCustomWritingPromptsJson(json.encodeToString(custom))
        if (settings.currentActiveWritingPromptId() == id &&
            WritingPrompt.presets.none { it.id == id }
        ) {
            settings.setActiveWritingPromptId(WritingPrompt.DEFAULT_ID)
        }
    }

    /** Presets first (replaced in place by a stored edit sharing their id), then custom prompts. */
    private fun merge(custom: List<WritingPrompt>): List<WritingPrompt> {
        val overrides = custom.associateBy { it.id }
        val presets = WritingPrompt.presets.map { overrides[it.id]?.copy(builtIn = true) ?: it }
        val extras = custom.filterNot { c -> WritingPrompt.presets.any { it.id == c.id } }
        return presets + extras
    }

    private fun decode(raw: String): List<WritingPrompt> =
        if (raw.isBlank()) emptyList()
        else runCatching { json.decodeFromString<List<WritingPrompt>>(raw) }.getOrDefault(emptyList())
}

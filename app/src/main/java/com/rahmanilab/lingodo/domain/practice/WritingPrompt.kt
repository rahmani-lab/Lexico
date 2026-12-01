package com.rahmanilab.lingodo.domain.practice

import kotlinx.serialization.Serializable

/**
 * A topic/prompt for the Writing & Grammar coach (Daily Journal, Email, Essay…). Deliberately
 * separate from the vocabulary Smart Practice [PracticeStyle]s: those shape fill-in-the-blank
 * drills, these shape what the learner is asked to write.
 *
 * @property instructions what the learner is asked to write about.
 * @property useMyWords when true the coach also picks target words from the learner's own cards
 *   and rewards the ones used correctly in the spaced-repetition schedule.
 */
@Serializable
data class WritingPrompt(
    val id: String,
    val emoji: String,
    val name: String,
    val instructions: String,
    val useMyWords: Boolean = false,
    val builtIn: Boolean = false
) {
    companion object {
        const val DEFAULT_ID = "wprompt_my_words"

        val presets: List<WritingPrompt> = listOf(
            WritingPrompt(
                id = DEFAULT_ID,
                emoji = "🧠",
                name = "My Words",
                instructions = "Write a short piece that naturally uses the target words. " +
                    "Say what they mean to you or invent a small story.",
                useMyWords = true,
                builtIn = true
            ),
            WritingPrompt(
                id = "wprompt_journal",
                emoji = "📔",
                name = "Daily Journal",
                instructions = "Write a journal entry about your day: what happened, how you felt, " +
                    "and what you would like to do tomorrow.",
                builtIn = true
            ),
            WritingPrompt(
                id = "wprompt_email",
                emoji = "✉️",
                name = "Email",
                instructions = "Write a clear, polite email to a colleague or teacher asking for " +
                    "help or information. Include a greeting, the request, and a closing.",
                builtIn = true
            ),
            WritingPrompt(
                id = "wprompt_essay",
                emoji = "📝",
                name = "Essay",
                instructions = "Write a short opinion essay on a topic you care about. State your " +
                    "view, give two reasons with examples, and finish with a conclusion.",
                builtIn = true
            )
        )

        fun default(): WritingPrompt = presets.first()
    }
}

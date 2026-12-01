package com.rahmanilab.lingodo.domain.model

/**
 * How a workspace is studied.
 *  - [LANGUAGE]: the full language-learning experience (vocabulary cards, pronunciation, Smart
 *    Practice, Writing & Grammar coach). The default, and what every pre-existing workspace is.
 *  - [GENERAL]: a plain Front/Back Q&A experience for non-language subjects (e.g. a university
 *    course) with the language-specific UI hidden.
 */
enum class WorkspaceMode {
    LANGUAGE,
    GENERAL;

    companion object {
        fun fromName(name: String?): WorkspaceMode =
            entries.firstOrNull { it.name == name } ?: LANGUAGE
    }
}

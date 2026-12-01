package com.rahmanilab.lingodo.domain.model

/** Where tapping/selecting a word looks it up. */
enum class QuickLookupMode {
    /** Only inside LingoDo (e.g. the Reading screen). The default. */
    IN_APP,

    /** Also from the text-selection menu of other apps, through ACTION_PROCESS_TEXT. */
    SYSTEM_WIDE;

    companion object {
        fun fromName(name: String?): QuickLookupMode =
            entries.firstOrNull { it.name == name } ?: IN_APP
    }
}

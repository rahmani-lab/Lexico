package com.rahmanilab.yamora.data.backup

/**
 * Suggested file names for everything Yamora exports. New files use the `yamora` prefix; the
 * importers never look at file names (they read the content), so older `lingodo-*` / `lexico-*`
 * files keep importing unchanged.
 */
object BackupFileNames {
    const val CARDS_JSON = "yamora-cards.json"
    const val CARDS_CSV = "yamora-cards.csv"
    const val FULL_BACKUP = "yamora-backup.json"
    const val SELECTION = "yamora-selection.yamora.json"

    /** Extension of a selective bundle file (the content format id stays [SelectiveBundle.FORMAT]). */
    const val BUNDLE_SUFFIX = ".yamora.json"

    /** A safe default file name for a deck/book export, e.g. "TOEFL.yamora.json". */
    fun bundleFile(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\\n\\r]"), "_").trim().ifBlank { "yamora" } + BUNDLE_SUFFIX
}

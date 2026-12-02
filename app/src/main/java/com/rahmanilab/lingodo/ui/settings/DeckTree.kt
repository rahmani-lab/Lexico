package com.rahmanilab.lingodo.ui.settings

/** Just what the Study-decks tree needs from a deck. */
data class DeckLite(val id: Long, val name: String, val parentId: Long?, val cardCount: Int = 0)

/** A deck in the tree with its sub-decks and whether it takes part in global review/practice. */
data class DeckNode(
    val id: Long,
    val name: String,
    val included: Boolean,
    val children: List<DeckNode>,
    /** Cards directly in this deck (shown in the export/import pickers). */
    val cardCount: Int = 0
) {
    /** This deck and every descendant. */
    val subtree: List<DeckNode> get() = listOf(this) + children.flatMap { it.subtree }

    val subtreeIds: List<Long> get() = subtree.map { it.id }
    val total: Int get() = subtree.size
    val active: Int get() = subtree.count { it.included }

    /** Everything under (and including) this deck is on. */
    val allOn: Boolean get() = active == total

    /** Some, but not all, of the subtree is on. */
    val partial: Boolean get() = active in 1 until total
}

/** The two roots of the Study-decks card. */
data class StudyDecksTree(val reading: List<DeckNode>, val regular: List<DeckNode>) {
    val readingActive get() = reading.sumOf { it.active }
    val readingTotal get() = reading.sumOf { it.total }
    val regularActive get() = regular.sumOf { it.active }
    val regularTotal get() = regular.sumOf { it.total }
}

/**
 * Builds the deck forest. A deck whose parent is missing (deleted, or in another workspace) becomes a
 * root. Siblings are sorted by name; a cycle in bad data is cut instead of looping forever.
 */
fun buildDeckForest(decks: List<DeckLite>, excluded: Set<Long>): List<DeckNode> {
    val byParent = decks.groupBy { it.parentId }
    val ids = decks.map { it.id }.toSet()
    val visited = HashSet<Long>()

    fun node(deck: DeckLite): DeckNode {
        visited += deck.id
        val children = byParent[deck.id].orEmpty()
            .filter { it.id !in visited }
            .sortedBy { it.name.lowercase() }
            .map { node(it) }
        return DeckNode(deck.id, deck.name, deck.id !in excluded, children, deck.cardCount)
    }

    return decks
        .filter { it.parentId == null || it.parentId !in ids }
        .sortedBy { it.name.lowercase() }
        .filter { it.id !in visited }
        .map { node(it) }
}

/**
 * Splits the forest into Reading (a root deck linked to a book/chapter, with everything under it) and
 * regular decks (all others).
 */
fun buildStudyDecksTree(decks: List<DeckLite>, excluded: Set<Long>, readingDeckIds: Set<Long>): StudyDecksTree {
    val (reading, regular) = buildDeckForest(decks, excluded).partition { it.id in readingDeckIds }
    return StudyDecksTree(reading, regular)
}

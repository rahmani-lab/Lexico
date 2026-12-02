package com.rahmanilab.lingodo.data.backup

/**
 * Pure helpers behind selective export/import: choosing subtrees, stripping progress, ordering
 * decks parents-first and re-mapping ids. No Room / Android types, so they are unit-tested directly.
 */

/** Just a deck's place in the hierarchy. */
data class DeckRef(val id: Long, val parentId: Long?)

/** [roots] plus every deck below them, following parent links. Unknown ids are ignored. */
fun descendantsOf(decks: List<DeckRef>, roots: Set<Long>): Set<Long> {
    val known = decks.map { it.id }.toSet()
    val childrenOf = decks.groupBy { it.parentId }
    val result = LinkedHashSet<Long>()
    fun visit(id: Long) {
        if (!result.add(id)) return // also stops cycles in bad data
        childrenOf[id].orEmpty().forEach { visit(it.id) }
    }
    roots.filter { it in known }.forEach { visit(it) }
    return result
}

/** The bundle without any SRS state: every imported card will start as New. */
fun SelectiveBundle.withoutProgress(): SelectiveBundle = copy(
    includeProgress = false,
    decks = decks.map { deck -> deck.copy(cards = deck.cards.map { it.copy(schedule = null) }) }
)

/**
 * Keeps only the chosen decks and books. A deck whose parent was left out becomes top-level; a
 * book/chapter link to a deck that is not in the result is cleared, so nothing points at a missing id.
 */
fun SelectiveBundle.restrictTo(deckIds: Set<Long>, bookIds: Set<Long>): SelectiveBundle {
    val keptDecks = decks.filter { it.id in deckIds }.map { deck ->
        if (deck.parentId != null && deck.parentId !in deckIds) deck.copy(parentId = null) else deck
    }
    val kept = keptDecks.map { it.id }.toSet()
    val keptBooks = books.filter { it.id in bookIds }.map { book ->
        book.copy(
            deckId = book.deckId?.takeIf { it in kept },
            chapters = book.chapters.map { ch -> ch.copy(deckId = ch.deckId?.takeIf { it in kept }) }
        )
    }
    return copy(decks = keptDecks, books = keptBooks)
}

/** Every deck a book links to: its own and its chapters'. */
fun BundleBook.linkedDeckIds(): Set<Long> =
    (listOfNotNull(deckId) + chapters.mapNotNull { it.deckId }).toSet()

/**
 * Decks to export for a quick single-book export: with [includeLinkedDecks] the book's decks and
 * everything under them (its chapter sub-decks), otherwise none.
 */
fun linkedDeckSubtrees(decks: List<DeckRef>, linkedRoots: Set<Long>, includeLinkedDecks: Boolean): Set<Long> =
    if (includeLinkedDecks) descendantsOf(decks, linkedRoots) else emptySet()

/** One deck to create (or reuse) on import. */
data class DeckStep(
    val bundleId: Long,
    val name: String,
    val description: String,
    /** The parent's bundle id — only when the parent is part of the import, else null (top-level). */
    val parentBundleId: Long?,
    val cards: List<BundleCard>
)

/**
 * The selected decks in creation order: every parent comes before its children, so the parent's new
 * id is always known when a child is created. A selected child whose parent is not selected is
 * imported top-level; parent cycles in bad data are broken instead of looping.
 */
fun planDeckSteps(bundle: SelectiveBundle, selectedDeckIds: Set<Long>): List<DeckStep> {
    val selected = bundle.decks.filter { it.id in selectedDeckIds }
    val byId = selected.associateBy { it.id }
    val ordered = ArrayList<DeckStep>()
    val done = HashSet<Long>()
    val visiting = HashSet<Long>()

    fun add(deck: BundleDeck) {
        if (deck.id in done) return
        if (!visiting.add(deck.id)) return // cycle: stop, the deck is emitted by the outer call
        val parent = deck.parentId?.let { byId[it] }
        if (parent != null) add(parent)
        visiting.remove(deck.id)
        if (done.add(deck.id)) {
            ordered += DeckStep(
                bundleId = deck.id,
                name = deck.name,
                description = deck.description,
                parentBundleId = parent?.id?.takeIf { it in done },
                cards = deck.cards
            )
        }
    }
    selected.forEach { add(it) }
    return ordered
}

/** Translates an id from the file into the new local id, or null when it was not imported. */
fun remapId(old: Long?, mapping: Map<Long, Long>): Long? = old?.let { mapping[it] }

/** True when progress should be applied: the file has it and the user did not ask to reset it. */
fun shouldKeepProgress(bundle: SelectiveBundle, resetProgress: Boolean): Boolean =
    bundle.includeProgress && !resetProgress

/** Key for matching an existing deck/book/chapter on re-import: trimmed, case-insensitive, single spaces. */
fun matchKey(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")

/** What the user ticked in the import preview. */
data class ImportSelection(
    val deckIds: Set<Long>,
    val bookIds: Set<Long>,
    val resetProgress: Boolean
)

/** Counts reported after an import. */
data class ImportReport(
    val decksCreated: Int = 0,
    val decksReused: Int = 0,
    val cardsImported: Int = 0,
    val cardsSkipped: Int = 0,
    val booksImported: Int = 0,
    val chaptersImported: Int = 0
)

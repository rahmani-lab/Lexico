package com.rahmanilab.lingodo.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckTreeTest {

    private val decks = listOf(
        DeckLite(1, "TOEFL", null),
        DeckLite(2, "TPO2", 1),
        DeckLite(3, "TPO1", 1),
        DeckLite(4, "Verbs", null),
        DeckLite(5, "Orphan lesson", 99) // parent was deleted
    )

    @Test
    fun forest_nestsChildrenAndSortsByName() {
        val forest = buildDeckForest(decks, emptySet())
        assertEquals(listOf("Orphan lesson", "TOEFL", "Verbs"), forest.map { it.name })
        assertEquals(listOf("TPO1", "TPO2"), forest.first { it.id == 1L }.children.map { it.name })
    }

    @Test
    fun counts_andPartialState() {
        val forest = buildDeckForest(decks, excluded = setOf(2L))
        val toefl = forest.first { it.id == 1L }
        assertEquals(3, toefl.total)
        assertEquals(2, toefl.active)
        assertTrue(toefl.partial)
        assertFalse(toefl.allOn)
        assertEquals(setOf(1L, 2L, 3L), toefl.subtreeIds.toSet())
    }

    @Test
    fun allOffIsNeitherPartialNorAllOn() {
        val toefl = buildDeckForest(decks, excluded = setOf(1L, 2L, 3L)).first { it.id == 1L }
        assertEquals(0, toefl.active)
        assertFalse(toefl.partial)
        assertFalse(toefl.allOn)
    }

    @Test
    fun split_putsReadingRootsAndTheirSubdecksInTheReadingTree() {
        val tree = buildStudyDecksTree(decks, excluded = setOf(4L), readingDeckIds = setOf(1L, 2L, 3L))
        assertEquals(listOf("TOEFL"), tree.reading.map { it.name })
        assertEquals(listOf("Orphan lesson", "Verbs"), tree.regular.map { it.name })
        assertEquals(3, tree.readingTotal)
        assertEquals(3, tree.readingActive)
        assertEquals(2, tree.regularTotal)
        assertEquals(1, tree.regularActive) // "Verbs" is excluded
    }

    @Test
    fun cyclesInBadDataDoNotLoopForever() {
        val cyclic = listOf(DeckLite(1, "A", 2), DeckLite(2, "B", 1))
        // Neither deck is a root, so nothing is shown — but it must terminate.
        assertEquals(emptyList<DeckNode>(), buildDeckForest(cyclic, emptySet()))
    }
}

package com.leclaude.skyjobar.ui.icons

import org.junit.Test
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayerIconsTest {

    @Test
    fun `the catalogue holds animals, plants and objects with unique ids`() {
        val all = PlayerIcons.all
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(PlayerIconCategory.entries.toSet(), all.map { it.category }.toSet())
        assertEquals(PlayerIconCategory.ANIMALS, PlayerIcons.find("fox")?.category)
        assertEquals(PlayerIconCategory.PLANTS, PlayerIcons.find("sunflower")?.category)
        assertEquals(PlayerIconCategory.OBJECTS, PlayerIcons.find("trumpet")?.category)
    }

    @Test
    fun `the random draw avoids icons already taken until none is left`() {
        val all = PlayerIcons.all.map { it.id }
        val taken = all.drop(1)
        repeat(20) { assertEquals(all.first(), PlayerIcons.randomId(taken, Random(it))) }
        // Toutes prises : tirage parmi toutes.
        assertTrue(PlayerIcons.randomId(all, Random(1)) in all)
    }

    @Test
    fun `search ignores case and accents in french and english and spans every category`() {
        assertTrue(PlayerIcons.search("TÊTE de chien", PlayerIconCategory.OBJECTS).any { it.id == "dog_face" })
        assertTrue(PlayerIcons.search("tete chien", PlayerIconCategory.PLANTS).any { it.id == "dog_face" })
        assertTrue(PlayerIcons.search("sunflower", PlayerIconCategory.ANIMALS).any { it.id == "sunflower" })
        assertTrue(PlayerIcons.search("zzzz", PlayerIconCategory.ANIMALS).isEmpty())
        assertEquals(
            PlayerIcons.all.filter { it.category == PlayerIconCategory.PLANTS },
            PlayerIcons.search("  ", PlayerIconCategory.PLANTS),
        )
    }
}

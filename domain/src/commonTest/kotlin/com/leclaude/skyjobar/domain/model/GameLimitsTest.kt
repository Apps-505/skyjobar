package com.leclaude.skyjobar.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameLimitsTest {

    /** Paquet de 150 cartes : 5 « −2 », 15 « 0 », 10 de chacune des autres valeurs. */
    private val deck = (-2..12).flatMap { value ->
        val copies = when (value) {
            -2 -> 5
            0 -> 15
            else -> 10
        }
        List(copies) { value }
    }

    @Test
    fun roundScoreBoundsMatchTheDeck() {
        assertEquals(150, deck.size)
        assertEquals(GameLimits.ROUND_SCORE.first, deck.sorted().take(12).sum())
        assertEquals(GameLimits.ROUND_SCORE.last, deck.sortedDescending().take(12).sum())
    }

    @Test
    fun pointLimitIsAPositiveMultipleOfTen() {
        assertTrue(GameLimits.isValidPointLimit(GameLimits.DEFAULT_POINT_LIMIT))
        assertTrue(GameLimits.isValidPointLimit(150))
        assertFalse(GameLimits.isValidPointLimit(125))
        assertFalse(GameLimits.isValidPointLimit(0))
        assertFalse(GameLimits.isValidPointLimit(-10))
    }

    @Test
    fun twoToEightPlayers() {
        assertEquals(2..8, GameLimits.PLAYERS)
    }
}

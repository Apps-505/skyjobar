package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.model.Variants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameEngineTest {

    private val players = listOf(1L, 2L, 3L)
    private val classic = GameMode.CLASSIC.settings
    private val survivalOnly = GameSettings(variants = Variants(survival = true, rescueKit = true))

    /** Manche fermée par le premier joueur cité. */
    private fun round(vararg scores: Pair<Long, Int>) = RoundInput(mapOf(*scores), scores.first().first)

    private fun play(settings: GameSettings, vararg rounds: RoundInput) =
        GameEngine(settings).play(players, rounds.toList())

    private fun ranks(state: GameState) = Ranking.of(state).map { it.player to it.rank }

    @Test
    fun newGameHasNoWinner() {
        val state = play(classic)
        assertEquals(mapOf(1L to 0, 2L to 0, 3L to 0), state.totals)
        assertFalse(state.finished)
        assertEquals(emptyList(), Ranking.winners(state))
        assertEquals(emptySet(), state.kitHolders)
    }

    @Test
    fun classicGameEndsWhenTheLimitIsReached() {
        val first = round(1L to 1, 2L to 60, 3L to 10)
        assertFalse(play(classic, first).finished)
        val state = play(classic, first, round(1L to 1, 2L to 40, 3L to 10))
        assertTrue(state.finished)
        assertEquals(100, state.totals[2L])
        assertEquals(listOf(1L), Ranking.winners(state))
    }

    @Test
    fun rescuedPlayerDoesNotEndTheGame() {
        val settings = GameSettings(variants = Variants(rescue = true))
        val state = play(settings, round(1L to 1, 2L to 100, 3L to 10))
        assertFalse(state.finished)
        assertEquals(50, state.totals[2L])
    }

    @Test
    fun maxRoundsEndTheGame() {
        val rounds = arrayOf(round(1L to 1, 2L to 2, 3L to 3), round(1L to 1, 2L to 2, 3L to 3))
        assertTrue(play(GameSettings(GameEnd.RoundCount(2)), *rounds).finished)
        assertTrue(play(GameSettings(GameEnd.PointLimit(maxRounds = 2)), *rounds).finished)
        assertFalse(play(GameSettings(GameEnd.RoundCount(3)), *rounds).finished)
    }

    @Test
    fun roundCountHasNoPointLimit() {
        assertFalse(play(GameSettings(GameEnd.RoundCount(3)), round(1L to 1, 2L to 130, 3L to 3)).finished)
    }

    @Test
    fun survivalGoesOnUntilOnePlayerRemains() {
        val first = round(1L to 1, 2L to 101, 3L to 90)
        val state = play(survivalOnly, first)
        assertFalse(state.finished)
        assertEquals(mapOf(2L to 1), state.eliminations)
        assertEquals(setOf(3L), state.kitHolders)

        val end = play(survivalOnly, first, round(1L to 1, 3L to 30))
        assertTrue(end.finished)
        assertEquals(emptySet(), end.kitHolders)
        // Le dernier sorti est devant, même avec un total plus élevé.
        assertEquals(120, end.totals[3L])
        assertEquals(listOf(1L to 1, 3L to 2, 2L to 3), ranks(end))
    }

    @Test
    fun lastPlayersEliminatedTogetherAreRankedByTotal() {
        val state = play(survivalOnly, round(1L to 60, 2L to 120, 3L to 110))
        // Le joueur 1 ferme avec le plus petit score : il reste seul en jeu.
        assertTrue(state.finished)

        val all = play(survivalOnly, round(1L to 130, 2L to 120, 3L to 110))
        assertTrue(all.finished)
        assertEquals(listOf(3L), Ranking.winners(all))
        assertEquals(listOf(3L to 1, 2L to 2, 1L to 3), ranks(all))
    }

    @Test
    fun tiedPlayersShareTheirRank() {
        val state = play(GameSettings(GameEnd.RoundCount(1)), round(3L to 9, 1L to 4, 2L to 4))
        assertEquals(listOf(1L, 2L), Ranking.winners(state))
        assertEquals(listOf(1L to 1, 2L to 1, 3L to 3), ranks(state))
    }

    @Test
    fun correctingARoundCorrectsTheRest() {
        val settings = GameSettings(variants = Variants(milestoneBonus = -10))
        val second = round(1L to 1, 2L to 5, 3L to 10)
        assertEquals(35, play(settings, round(1L to 1, 2L to 30, 3L to 10), second).totals[2L])
        assertEquals(15, play(settings, round(1L to 1, 2L to 20, 3L to 10), second).totals[2L])
    }

    @Test
    fun invalidRoundsAreReportedAndIgnored() {
        val valid = round(1L to 1, 2L to 101, 3L to 9)
        val cases = mapOf(
            round(1L to 1) to RoundProblem.MISSING_SCORE,
            round(1L to 1, 2L to 2, 3L to 3) to RoundProblem.UNEXPECTED_SCORE,
            RoundInput(mapOf(1L to 1, 3L to 3), closer = 2L) to RoundProblem.INVALID_CLOSER,
        )
        cases.forEach { (input, problem) ->
            val state = play(survivalOnly, valid, input, round(1L to 1, 3L to 3))
            assertEquals(InvalidRound(2, problem), state.invalidRound)
            assertEquals(1, state.rounds.size)
        }
        val over = play(GameSettings(GameEnd.RoundCount(1)), valid, valid)
        assertEquals(InvalidRound(2, RoundProblem.GAME_OVER), over.invalidRound)
        assertNull(play(survivalOnly, valid).invalidRound)
    }

    @Test
    fun playersAreChecked() {
        assertFailsWith<IllegalArgumentException> { GameEngine(classic).play(listOf(1L), emptyList()) }
        assertFailsWith<IllegalArgumentException> { GameEngine(classic).play(listOf(1L, 1L), emptyList()) }
        assertFailsWith<IllegalArgumentException> { GameEngine(classic).play((1L..9L).toList(), emptyList()) }
    }
}

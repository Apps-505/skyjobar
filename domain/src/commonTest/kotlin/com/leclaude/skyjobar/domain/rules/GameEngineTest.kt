package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.model.Variants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal val A = PlayerId(1)
internal val B = PlayerId(2)
internal val C = PlayerId(3)
internal val D = PlayerId(4)

/** Manche fermée par le premier joueur cité. */
internal fun round(vararg scores: Pair<PlayerId, Int>) = RoundRecord(RoundInput(mapOf(*scores), scores.first().first))

internal val CLASSIC = GameMode.CLASSIC.settings
internal val SURVIVAL_ONLY = GameSettings(variants = Variants(survival = true, rescueKit = true))

class GameEngineTest {

    private fun play(settings: GameSettings, vararg rounds: RoundRecord) =
        GameEngine.progress(GameSetup(listOf(A, B, C), settings), rounds.toList())

    private fun places(progress: GameProgress) = progress.ranking.map { it.player to it.place }

    @Test
    fun newGameStartsAtZero() {
        val game = play(CLASSIC)
        assertEquals(mapOf(A to 0, B to 0, C to 0), game.totals)
        assertFalse(game.isOver)
        assertEquals(emptySet(), game.kitHolders)
        assertEquals(1, game.nextRound.number)
    }

    @Test
    fun classicGameEndsWhenTheLimitIsReached() {
        val first = round(A to 1, B to 60, C to 10)
        assertFalse(play(CLASSIC, first).isOver)
        val game = play(CLASSIC, first, round(A to 1, B to 40, C to 10))
        assertTrue(game.isOver)
        assertEquals(100, game.totals[B])
        assertEquals(setOf(A), game.winners)
    }

    @Test
    fun rescuedPlayerDoesNotEndTheGame() {
        val game = play(GameSettings(variants = Variants(rescue = true)), round(A to 1, B to 100, C to 10))
        assertFalse(game.isOver)
        assertEquals(50, game.totals[B])
    }

    @Test
    fun maxRoundsEndTheGame() {
        val rounds = arrayOf(round(A to 1, B to 2, C to 3), round(A to 1, B to 2, C to 3))
        assertTrue(play(GameSettings(GameEnd.RoundCount(2)), *rounds).isOver)
        assertTrue(play(GameSettings(GameEnd.PointLimit(maxRounds = 2)), *rounds).isOver)
        assertFalse(play(GameSettings(GameEnd.RoundCount(3)), *rounds).isOver)
    }

    @Test
    fun roundCountHasNoPointLimit() {
        assertFalse(play(GameSettings(GameEnd.RoundCount(3)), round(A to 1, B to 130, C to 3)).isOver)
    }

    @Test
    fun survivalGoesOnUntilOnePlayerRemains() {
        val first = round(A to 1, B to 101, C to 90)
        val game = play(SURVIVAL_ONLY, first)
        assertFalse(game.isOver)
        assertEquals(mapOf(B to 1), game.eliminations)
        assertEquals(listOf(A, C), game.nextRound.players)
        assertEquals(setOf(C), game.kitHolders)

        val end = play(SURVIVAL_ONLY, first, round(A to 1, C to 30))
        assertTrue(end.isOver)
        assertEquals(emptySet(), end.kitHolders)
        assertEquals(mapOf(A to 2, B to 101, C to 120), end.rounds.last().totalsAfter)
        // Le dernier sorti est devant, même avec un total plus élevé.
        assertEquals(listOf(A to 1, C to 2, B to 3), places(end))
    }

    @Test
    fun lastPlayersEliminatedTogetherAreRankedByTotal() {
        val game = play(SURVIVAL_ONLY, round(A to 130, B to 120, C to 110))
        assertTrue(game.isOver)
        assertEquals(listOf(C to 1, B to 2, A to 3), places(game))
    }

    @Test
    fun tiedPlayersShareTheirPlace() {
        val game = play(CLASSIC, round(C to 9, A to 4, B to 4))
        assertEquals(setOf(A, B), game.winners)
        assertEquals(listOf(A to 1, B to 1, C to 3), places(game))
    }

    @Test
    fun invalidInputsAreDetected() {
        val players = listOf(A, B)

        fun errors(closer: PlayerId, vararg scores: Pair<PlayerId, Int>) =
            RoundScorer.validate(RoundInput(mapOf(*scores), closer), players)
        assertEquals(emptySet(), errors(A, A to -17, B to 142))
        assertEquals(setOf(RoundError.MISSING_SCORE), errors(A, A to 1))
        assertEquals(setOf(RoundError.UNEXPECTED_SCORE), errors(A, A to 1, B to 2, C to 3))
        assertEquals(setOf(RoundError.IMPOSSIBLE_SCORE), errors(A, A to 1, B to 143))
        assertEquals(setOf(RoundError.INVALID_CLOSER), errors(C, A to 1, B to 2))
    }

    @Test
    fun setupIsChecked() {
        assertFailsWith<IllegalArgumentException> { GameSetup(listOf(A), CLASSIC) }
        assertFailsWith<IllegalArgumentException> { GameSetup(listOf(A, A), CLASSIC) }
        assertFailsWith<IllegalArgumentException> { GameSetup((1L..9L).map(::PlayerId), CLASSIC) }
    }

    @Test
    fun currentGameIsTheLastUsedUnfinishedOne() {
        fun game(id: Long, activity: Long, finish: FinishState? = null) = SavedGame(
            id,
            createdAt = id,
            GameSetup(listOf(A, B), CLASSIC),
            emptyList(),
            finish,
            lastActivityAt = activity,
        )
        val finished = game(3, activity = 90, finish = FinishState(90, manual = true))
        assertEquals(1L, GameLifecycle.current(listOf(game(1, 50), game(2, 40), finished))?.id)
        assertEquals(2L, GameLifecycle.current(listOf(game(1, 50), game(2, 50)))?.id)
        assertNull(GameLifecycle.current(listOf(finished)))
    }

    @Test
    fun finishFollowsTheRoundsUnlessManual() {
        val over = play(CLASSIC, round(A to 1, B to 100, C to 3))
        val running = play(CLASSIC)
        val manual = FinishState(5, manual = true)
        assertEquals(FinishState(9, manual = false), GameLifecycle.finishAfterChange(over, null, now = 9))
        assertEquals(FinishState(5, false), GameLifecycle.finishAfterChange(over, FinishState(5, false), now = 9))
        assertNull(GameLifecycle.finishAfterChange(running, FinishState(5, false), now = 9))
        assertEquals(manual, GameLifecycle.finishAfterChange(running, manual, now = 9))
    }
}

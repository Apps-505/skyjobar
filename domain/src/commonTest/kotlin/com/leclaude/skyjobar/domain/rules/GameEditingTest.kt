package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Variants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameEditingTest {

    private val players = listOf(A, B, C)

    private fun game(settings: GameSettings, vararg rounds: RoundRecord) =
        SavedGame(1, createdAt = 0, GameSetup(players, settings), rounds.toList(), finish = null)

    /** Partie après la modification. */
    private fun SavedGame.edited(edit: GameEdit) =
        copy(changes = GameEditing.base(this).changes + listOfNotNull(GameEditing.change(edit, this)))

    private val started = game(CLASSIC, round(A to 10, B to 21, C to 60))

    @Test
    fun playedRoundsKeepTheirRules() {
        val withMilestones = GameSettings(variants = Variants(milestoneBonus = -10))
        val edited = started.edited(GameEdit(players, withMilestones))
        val next = edited.copy(records = edited.records + round(A to 1, B to 4, C to 15))
        assertEquals(mapOf(A to 11, B to 15, C to 65), next.progress.totals)
        assertEquals(CLASSIC, next.progress.rounds[0].rules.settings)
        assertEquals(withMilestones, next.progress.rounds[1].rules.settings)
        assertNotNull(next.progress.changeBefore(2))
        assertNull(next.progress.changeBefore(1))
    }

    @Test
    fun arrivingPlayerStartsAtTheAverageAndDepartedPlayersLeaveTheRanking() {
        assertEquals(30, GameEditing.defaultArrivalScore(started.progress))
        val edited = started.edited(GameEdit(listOf(D, A, B), CLASSIC, mapOf(D to 30))).progress
        assertEquals(mapOf(D to 30, A to 10, B to 21), edited.totals)
        assertEquals(mapOf(C to 60), edited.departed)
        assertEquals(listOf(A, B, C, D), edited.allPlayers)
        assertEquals(listOf(D, A, B), edited.nextRound.players)
    }

    @Test
    fun arrivalScoreTriggersNoCorrection() {
        val house = GameSettings(variants = Variants(rescue = true, milestoneBonus = -10))
        val edited = started.edited(GameEdit(players + D, house, mapOf(D to 50)))
        assertEquals(50, edited.progress.totals[D])
    }

    @Test
    fun averageIgnoresEliminatedPlayers() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 101))
        assertEquals(15, GameEditing.defaultArrivalScore(survival.progress))
    }

    @Test
    fun aSecondEditReplacesTheFirstAndUndoingItRemovesTheChange() {
        val once = started.edited(GameEdit(players, GameSettings(GameEnd.PointLimit(200))))
        val twice = once.edited(GameEdit(players, GameSettings(GameEnd.PointLimit(150))))
        assertEquals(150, twice.progress.setup.settings.pointLimit)
        assertEquals(1, twice.changes.size)
        assertEquals(emptyList(), twice.edited(GameEdit(players, CLASSIC)).changes)
    }

    @Test
    fun structuralErrorsAreReported() {
        fun errors(edit: GameEdit) = GameEditing.validate(edit, started)
        assertEquals(listOf<EditError>(EditError.PlayerCount), errors(GameEdit(listOf(A), CLASSIC)))
        assertEquals(listOf<EditError>(EditError.PlayerCount), errors(GameEdit(listOf(A, A), CLASSIC)))
        assertEquals(listOf<EditError>(EditError.Arrivals), errors(GameEdit(players + D, CLASSIC)))
        assertEquals(listOf<EditError>(EditError.Arrivals), errors(GameEdit(players, CLASSIC, mapOf(A to 3))))
        assertFailsWith<IllegalArgumentException> { GameEditing.change(GameEdit(listOf(A), CLASSIC), started) }
    }

    @Test
    fun theLimitMustLetTheGameGoOn() {
        fun errors(end: GameEnd, variants: Variants = Variants()) =
            GameEditing.validate(GameEdit(players, GameSettings(end, variants)), started)
        assertEquals(listOf<EditError>(EditError.LimitTooLow(70)), errors(GameEnd.PointLimit(60)))
        assertEquals(emptyList(), errors(GameEnd.PointLimit(70)))
        // Avec Survie, la limite exacte ne fait pas sortir.
        assertEquals(emptyList(), errors(GameEnd.PointLimit(60), Variants(survival = true)))
        val tooLow = errors(GameEnd.PointLimit(50), Variants(survival = true))
        assertEquals(listOf<EditError>(EditError.LimitTooLow(60)), tooLow)
        assertEquals(listOf<EditError>(EditError.TooFewRounds(2)), errors(GameEnd.RoundCount(1)))
        assertEquals(emptyList(), errors(GameEnd.RoundCount(2)))
    }

    @Test
    fun raisedLimitBringsBackEliminatedPlayers() {
        val finished = game(SURVIVAL_ONLY, round(A to 10, B to 105, C to 125))
        assertTrue(finished.progress.isOver)
        val tooLow = GameEditing.validate(GameEditing.withEnd(finished, GameEnd.PointLimit(100)), finished)
        assertEquals(listOf<EditError>(EditError.LimitTooLow(110)), tooLow)

        val resumed = finished.edited(GameEditing.withEnd(finished, GameEnd.PointLimit(110))).progress
        assertFalse(resumed.isOver)
        assertEquals(listOf(A, B), resumed.nextRound.players)
        assertEquals(mapOf(C to 1), resumed.eliminations)
    }

    @Test
    fun disablingSurvivalBringsEveryoneBack() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 105))
        val edit = GameEdit(players, GameSettings(GameEnd.RoundCount(5)))
        assertEquals(players, survival.edited(edit).progress.nextRound.players)
    }

    @Test
    fun aDepartingPlayerLosesTheKit() {
        val survival = game(SURVIVAL_ONLY, round(A to 10, B to 20, C to 30))
        assertEquals(setOf(C), survival.progress.kitHolders)
        assertEquals(setOf(C), survival.edited(GameEdit(listOf(C, A, B), SURVIVAL_ONLY)).progress.kitHolders)
        assertEquals(emptySet(), survival.edited(GameEdit(listOf(A, B), SURVIVAL_ONLY)).progress.kitHolders)
        assertEquals(emptySet(), survival.edited(GameEdit(players, CLASSIC)).progress.kitHolders)
    }

    @Test
    fun resumingKeepsAPendingArrival() {
        val edited = started.edited(GameEdit(players + D, CLASSIC, mapOf(D to 30)))
        val resumed = edited.edited(GameEditing.withEnd(edited, GameEnd.PointLimit(150)))
        assertEquals(30, resumed.progress.totals[D])
        assertEquals(150, resumed.progress.setup.settings.pointLimit)
        assertEquals(70, GameEditing.minimumLimit(GameEdit(players, CLASSIC), started))
    }

    @Test
    fun changesAreCheckedByTheEngine() {
        val setup = GameSetup(players, CLASSIC)
        assertFailsWith<IllegalArgumentException> { SetupChange(0, setup) }
        assertFailsWith<IllegalArgumentException> {
            GameEngine.progress(setup, emptyList(), listOf(SetupChange(2, setup)))
        }
        val twice = listOf(SetupChange(1, setup), SetupChange(1, setup))
        assertFailsWith<IllegalArgumentException> { GameEngine.progress(setup, emptyList(), twice) }
        val noScore = listOf(SetupChange(1, GameSetup(players + D, CLASSIC)))
        assertFailsWith<IllegalArgumentException> { GameEngine.progress(setup, emptyList(), noScore) }
    }
}

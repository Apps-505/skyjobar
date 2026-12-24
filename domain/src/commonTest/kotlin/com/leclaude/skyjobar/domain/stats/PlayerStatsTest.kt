package com.leclaude.skyjobar.domain.stats

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.domain.rules.A
import com.leclaude.skyjobar.domain.rules.B
import com.leclaude.skyjobar.domain.rules.C
import com.leclaude.skyjobar.domain.rules.D
import com.leclaude.skyjobar.domain.rules.GameEngine
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.SetupChange
import com.leclaude.skyjobar.domain.rules.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlayerStatsTest {

    private val house = GameMode.SKYJOBAR.settings

    private fun game(
        settings: GameSettings,
        vararg rounds: RoundRecord,
        finished: Boolean = true,
        playedAt: Long = 0,
        changes: List<SetupChange> = emptyList(),
    ) = GameForStats(
        GameEngine.progress(GameSetup(listOf(A, B, C), settings), rounds.toList(), changes),
        finished,
        playedAt,
    )

    /** A : 5 − 5 = 0 (réussie), 60 (ratée), 40 (Sauvetage : 100 → 50). B : 25 (palier : 15), 10 (encore 25), 20. */
    private val played = arrayOf(
        round(A to 5, B to 25, C to 30),
        round(A to 30, B to 10, C to 20),
        round(B to 20, A to 40, C to 45),
    )

    @Test
    fun roundScoresAreTheRetainedOnesBeforeRescueAndMilestones() {
        val stats = PlayerStats.of(A, listOf(game(house, *played, playedAt = 7)))
        assertEquals(3, stats.roundScores?.count)
        assertEquals(RoundHighlight(0, 7), stats.bestRound)
        assertEquals(RoundHighlight(60, 7), stats.worstRound)
        assertEquals(listOf(1, 0, 0, 0, 1, 1, 0), stats.distribution)
        assertEquals(1, stats.rescues)
        assertEquals(2, PlayerStats.of(B, listOf(game(house, *played))).milestones)
    }

    @Test
    fun closingsAreCountedWithTheirSuccess() {
        val stats = PlayerStats.of(A, listOf(game(house, *played)))
        assertEquals(2, stats.closings)
        assertEquals(1, stats.successfulClosings)
        assertEquals(0, PlayerStats.of(C, listOf(game(house, *played))).closings)
    }

    @Test
    fun aKitCountsOnlyWhenARoundRemainsToPlay() {
        // C a le plus haut score des manches 1 et 3, A celui de la manche 2.
        assertEquals(1, PlayerStats.of(A, listOf(game(house, *played))).kitsReceived)
        assertEquals(1, PlayerStats.of(C, listOf(game(house, *played))).kitsReceived)
        assertEquals(2, PlayerStats.of(C, listOf(game(house, *played, finished = false))).kitsReceived)
    }

    @Test
    fun eliminationsAreCountedAndMissedRoundsAreNot() {
        val survival = GameSettings(GameEnd.PointLimit(100), Variants(survival = true))
        val stats = PlayerStats.of(
            C,
            listOf(game(survival, round(A to 5, B to 9, C to 120), round(A to 1, B to 4), finished = false)),
        )
        assertEquals(1, stats.eliminations)
        assertEquals(1, stats.roundScores?.count)
    }

    @Test
    fun winsPlacesAndFinalScoresComeFromFinishedGamesInOrder() {
        val won = game(house, round(A to 1, B to 20, C to 30), playedAt = 2)
        val lost = game(house, round(A to 20, B to 10, C to 12), playedAt = 1)
        val inProgress = game(house, round(A to 1, B to 2, C to 3), finished = false, playedAt = 3)
        val stats = PlayerStats.of(A, listOf(won, inProgress, lost))
        assertEquals(3, stats.gamesPlayed)
        assertEquals(2, stats.gamesFinished)
        assertEquals(1, stats.wins)
        assertEquals(listOf(3, 1), stats.recentPlaces)
        assertEquals(2.0, stats.averagePlace)
        assertEquals(18.0, stats.averageFinalScore)
    }

    @Test
    fun roundsCopiedIntoADuplicatedGameCountOnce() {
        val copy = game(house, *played.map { it.copy(inherited = true) }.toTypedArray(), finished = false)
        assertEquals(3, PlayerStats.of(A, listOf(game(house, *played), copy)).roundScores?.count)
        assertNull(PlayerStats.of(A, listOf(copy)).roundScores)
        assertEquals(3, PlayerStats.of(A, listOf(copy), includeInherited = true).roundScores?.count)
    }

    @Test
    fun arrivalScoresAndDeparturesStayOutOfRoundsAndPlaces() {
        val change = SetupChange(2, GameSetup(listOf(A, B, D), house), arrivals = mapOf(D to 40))
        val games = listOf(
            game(house, round(A to 1, B to 2, C to 3), round(A to 1, B to 4, D to 6), changes = listOf(change)),
        )
        assertEquals(6.0, assertNotNull(PlayerStats.of(D, games).roundScores).mean)
        val departed = PlayerStats.of(C, games)
        assertEquals(1, departed.gamesPlayed)
        assertEquals(0, departed.gamesFinished)
        assertNull(departed.averagePlace)
        assertNull(departed.averageFinalScore)
    }
}

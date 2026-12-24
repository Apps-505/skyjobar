package com.leclaude.skyjobar.feature.stats

import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.feature.players.PlayersUiMapper
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StatsMappersTest {

    private val current = SampleGames.skyjobar().copy(id = 2, createdAt = 2_000)
    private val finished = SampleGames.game(GameMode.CLASSIC.settings, round(10, 20, 30), playerCount = 3)
        .copy(id = 1, createdAt = 1_000, finish = FinishState(at = 1_100, manual = true))
    private val games = listOf(current, finished)
    private val sam = ids[3]

    private fun map(player: PlayerId, scope: StatsScope, games: List<SavedGame> = this.games) =
        assertNotNull(PlayerStatsUiMapper.map(player, scope, games, SampleGames.players).player)

    @Test
    fun `players show games and wins`() {
        val players = PlayersUiMapper.map(games, SampleGames.players).players
        assertEquals(2, players.first { it.name == "Camille" }.gamesPlayed)
        assertEquals(1, players.first { it.name == "Camille" }.wins)
        assertEquals(0, players.first { it.name == "Léa" }.gamesPlayed)
    }

    @Test
    fun `current game scope shows the standing in that game only`() {
        val stats = map(sam, StatsScope.CURRENT_GAME)
        assertEquals(4, stats.stats.roundScores?.count)
        assertEquals(4, stats.standing?.playerCount)
        assertEquals(5, map(ids[0], StatsScope.ALL_GAMES).stats.roundScores?.count)
        assertNull(map(ids[0], StatsScope.ALL_GAMES).standing)
    }

    @Test
    fun `current game scope is unavailable to a player who is not in it`() {
        val lea = map(ids[4], StatsScope.CURRENT_GAME)
        assertFalse(lea.currentGameAvailable)
        assertEquals(StatsScope.ALL_GAMES, lea.scope)
        assertFalse(map(sam, StatsScope.CURRENT_GAME, listOf(finished)).currentGameAvailable)
        assertNull(PlayerStatsUiMapper.map(PlayerId(99), StatsScope.ALL_GAMES, games, SampleGames.players).player)
    }
}

package com.leclaude.skyjobar.feature.home

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeUiMapperTest {

    private fun finished(id: Long) = SampleGames.skyjobar().copy(id = id, finish = FinishState(at = id, manual = true))

    @Test
    fun `the current game shows its ranking and the last finished games follow`() {
        val games = listOf(SampleGames.skyjobar(), finished(2), finished(3), finished(4), finished(5))
        val home = HomeUiMapper.map(games, SampleGames.players)
        val current = assertNotNull(home.currentGame)
        assertEquals(4, current.roundsPlayed)
        assertEquals(current.ranking.sortedBy { it.total }, current.ranking)
        assertEquals(listOf(5L, 4L, 3L), home.recentGames.map { it.gameId })
        assertTrue(home.recentGames.all { it.finishedEarly })
    }

    @Test
    fun `without a limit the bars follow the highest total`() {
        val game = SampleGames.game(GameSettings(GameEnd.RoundCount(5)), round(-4, 30, 15, 18))
        val ranking = assertNotNull(HomeUiMapper.map(listOf(game), SampleGames.players).currentGame).ranking
        assertEquals(listOf(0f, 0.5f, 0.6f, 1f), ranking.map { it.progress })
    }

    @Test
    fun `no game yet`() {
        val home = HomeUiMapper.map(emptyList(), emptyList())
        assertNull(home.currentGame)
        assertFalse(home.loading)
    }
}

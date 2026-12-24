package com.leclaude.skyjobar.feature.game

import com.leclaude.skyjobar.domain.model.Closing
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameUiMapperTest {

    private fun map(game: SavedGame) = GameUiMapper.map(game, SampleGames.players)

    @Test
    fun `an eliminated player is marked and the curve stops`() {
        val ui = map(SampleGames.survival())
        val paul = ui.ranking.last()
        assertEquals("Paul", paul.name)
        assertEquals(2, paul.eliminatedAt)
        assertNull(paul.lastRound)
        assertEquals(listOf(0, 52, 110, null), ui.series[1].points)
        assertNull(ui.rounds.last().cells[1])
        assertTrue(assertNotNull(ui.rounds[1].cells[1]).eliminated)
    }

    @Test
    fun `cells show what happened`() {
        val classic = SampleGames.game(GameMode.SKYJOBAR.settings, round(40, 25, 60, 61))
        val cells = map(classic).rounds.single().cells
        assertEquals(RoundCell(80, Closing.FAILURE), cells[0])
        assertEquals(RoundCell(25, milestoneBonus = -10), cells[1])
        val rescued = map(SampleGames.game(GameMode.SKYJOBAR.settings, round(1, 60, 5, 5), round(1, 40, 5, 6)))
        assertEquals(RoundCell(40, rescued = true), rescued.rounds.last().cells[1])
        assertEquals(50, rescued.ranking.last().remaining)
    }

    @Test
    fun `kits are listed until the game is over`() {
        val game = SampleGames.game(GameMode.SKYJOBAR.settings, round(4, 30, 30, 18))
        val kits = map(game.copy(usedKits = setOf(ids[2]))).kits
        assertEquals(listOf("Paul" to false, "Julie" to true), kits.map { it.name to it.used })
        val finished = map(game.copy(finish = FinishState(at = 5, manual = true)))
        assertEquals(emptyList(), finished.kits)
        assertEquals(listOf("Camille"), finished.winners)
    }

    @Test
    fun `there is no limit in a game with a number of rounds`() {
        val ui = map(SampleGames.game(GameSettings(GameEnd.RoundCount(5)), round(4, 30, 30, 18)))
        assertEquals(setOf(null), ui.ranking.map { it.remaining }.toSet())
    }

    @Test
    fun `the chart shows the limit only when it is close or asked for`() {
        assertEquals(44, ChartScale.top(highest = 40, limit = 100, wantsLimit = false))
        assertEquals(100, ChartScale.top(highest = 40, limit = 100, wantsLimit = true))
        assertEquals(100, ChartScale.top(highest = 80, limit = 100, wantsLimit = false))
        assertEquals(130, ChartScale.top(highest = 130, limit = 100, wantsLimit = false))
        assertEquals(44, ChartScale.top(highest = 40, limit = null, wantsLimit = true))
        assertEquals(1, ChartScale.top(highest = 0, limit = null, wantsLimit = false))
        assertFalse(ChartScale.zoomAvailable(highest = 40, limit = null))
    }
}

package com.leclaude.skyjobar.feature.newgame

import com.leclaude.skyjobar.data.repository.LastSetup
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.testing.FakeGameRepository
import com.leclaude.skyjobar.testing.FakePlayerRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewGameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val camille = SampleGames.players[0]
    private val paul = SampleGames.players[1]
    private val julie = SampleGames.players[2]
    private val players = FakePlayerRepository(listOf(camille, paul, julie))
    private var games = FakeGameRepository()

    // Créé à la première utilisation, une fois le dispatcher de test installé par la règle.
    private val viewModel by lazy { NewGameViewModel(players, games) }

    private val state get() = viewModel.uiState.value

    @Test
    fun `the first game proposes the Skyjobar mode and no player`() {
        assertEquals(GameMode.SKYJOBAR.settings, state.settings)
        assertEquals(emptyList(), state.seated)
        assertEquals(listOf(camille, paul, julie), state.availablePlayers)
        assertFalse(state.canStart)
    }

    @Test
    fun `the last players and settings are proposed again`() {
        games = FakeGameRepository(LastSetup(listOf(julie.id, camille.id), GameMode.SURVIVAL.settings))
        assertEquals(listOf(julie, camille), state.seated)
        assertEquals(GameMode.SURVIVAL.settings, state.settings)
        assertTrue(state.canStart)
    }

    @Test
    fun `seats can be filled, reordered and emptied`() {
        listOf(camille, paul, julie).forEach { viewModel.seat(it.id) }
        viewModel.moveSeat(julie.id, camille.id)
        assertEquals(listOf(julie, camille, paul), state.seated)
        viewModel.shiftSeat(julie.id, 1)
        assertEquals(listOf(camille, julie, paul), state.seated)
        viewModel.shiftSeat(camille.id, -1)
        assertEquals(listOf(camille, julie, paul), state.seated)
        viewModel.unseat(julie.id)
        assertEquals(listOf(camille, paul), state.seated)
        assertEquals(listOf(julie), state.availablePlayers)
    }

    @Test
    fun `a new player is seated, or the error is shown`() {
        viewModel.showNewPlayerDialog(true)
        viewModel.addNewPlayer(" ")
        assertEquals(NameError.Blank, state.nameError)
        viewModel.addNewPlayer("camille")
        assertEquals(NameError.Taken("camille"), state.nameError)
        assertTrue(state.newPlayerDialog)
        viewModel.addNewPlayer("Sam")
        assertFalse(state.newPlayerDialog)
        assertEquals(listOf("Sam"), state.seated.map { it.name })
    }

    @Test
    fun `starting creates the game with the chosen settings`() {
        viewModel.seat(camille.id)
        viewModel.start()
        assertEquals(null, state.createdGameId)
        viewModel.seat(paul.id)
        val settings = GameSettings(GameEnd.RoundCount(5))
        viewModel.setSettings(settings)
        viewModel.start()
        assertEquals(1L, state.createdGameId)
        assertEquals(settings, games.games.value.single().setup.settings)
    }

    @Test
    fun `typed limits and round counts are checked`() {
        assertEquals(
            listOf(120, null, null, null, null),
            listOf("120", "125", "0", "10000", "x").map(EndChoices::parseLimit),
        )
        assertEquals(listOf(7, null, null), listOf(" 7 ", "0", "100").map(EndChoices::parseRounds))
    }
}

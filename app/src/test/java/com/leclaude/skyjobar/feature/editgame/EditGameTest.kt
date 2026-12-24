package com.leclaude.skyjobar.feature.editgame

import androidx.lifecycle.SavedStateHandle
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.rules.EditError
import com.leclaude.skyjobar.feature.game.GameViewModel
import com.leclaude.skyjobar.feature.newgame.NameError
import com.leclaude.skyjobar.testing.FakeGameRepository
import com.leclaude.skyjobar.testing.FakePlayerRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EditGameTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val game = SampleGames.game(GameMode.CLASSIC.settings, round(10, 20, 60), playerCount = 3)
    private val repository = FakeGameRepository(initialGames = listOf(game))

    // Créé à la première utilisation, une fois le dispatcher de test installé par la règle.
    private val viewModel by lazy {
        EditGameViewModel(
            SavedStateHandle(mapOf(GameViewModel.GAME_ID to 1L)),
            FakePlayerRepository(SampleGames.players),
            repository,
        )
    }

    private val edit get() = assertNotNull(viewModel.uiState.value.edit)
    private val saved get() = repository.games.value.first()

    @Test
    fun `the form starts from the game as it is`() {
        assertEquals(2, edit.nextRound)
        assertEquals(listOf("Camille", "Paul", "Julie"), edit.seats.map { it.player.name })
        assertEquals(listOf("Sam", "Léa"), edit.available.map { it.name })
        assertEquals(30, edit.defaultArrival)
        assertTrue(edit.canSave)
    }

    @Test
    fun `a player who joins starts with the average unless another score is typed`() {
        viewModel.seat(ids[3])
        assertEquals(ArrivalUi("30", valid = true), edit.seats.last().arrival)
        viewModel.setArrival(ids[3], "")
        assertFalse(edit.canSave)
        viewModel.setArrival(ids[3], "-5")
        viewModel.save()
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(-5, saved.progress.totals[ids[3]])
    }

    @Test
    fun `players move, leave and come back`() {
        viewModel.moveSeat(ids[0], ids[2])
        viewModel.shiftSeat(ids[0], -1)
        viewModel.shiftSeat(ids[1], -1)
        assertEquals(listOf("Paul", "Camille", "Julie"), edit.seats.map { it.player.name })
        viewModel.unseat(ids[1])
        viewModel.unseat(ids[2])
        assertEquals(listOf<EditError>(EditError.PlayerCount), edit.errors)
        viewModel.seat(ids[2])
        assertNull(edit.seats.last().arrival)
        viewModel.save()
        assertEquals(mapOf(ids[1] to 20), saved.progress.departed)
    }

    @Test
    fun `an end already reached is refused with the minimum`() {
        viewModel.setSettings(GameSettings(GameEnd.PointLimit(60)))
        assertEquals(listOf<EditError>(EditError.LimitTooLow(70)), edit.errors)
        viewModel.save()
        assertTrue(saved.changes.isEmpty())
        viewModel.setSettings(GameSettings(GameEnd.RoundCount(1)))
        assertEquals(listOf<EditError>(EditError.TooFewRounds(2)), edit.errors)
    }

    @Test
    fun `a new player joins at once and a name already used is refused`() {
        viewModel.showNewPlayerDialog(true)
        viewModel.addNewPlayer("Paul")
        assertEquals(NameError.Taken("Paul"), viewModel.uiState.value.nameError)
        viewModel.addNewPlayer("Max")
        assertFalse(viewModel.uiState.value.newPlayerDialog)
        assertEquals("Max", edit.seats.last().player.name)
    }

    @Test
    fun `eliminated players are shown with their round`() {
        val survival = SampleGames.survival()
        val ui = EditGameLogic.map(EditGameLogic.initialForm(survival), survival, SampleGames.players)
        assertEquals(listOf(null, 2, null, null), ui.seats.map { it.eliminatedAt })
    }
}

package com.leclaude.skyjobar.feature.history

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.testing.FakeGameRepository
import com.leclaude.skyjobar.testing.FakePlayerRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.round
import com.leclaude.skyjobar.testing.TestDateNames
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val inProgress = SampleGames.skyjobar().copy(id = 3)

    /** Sam dépasse la limite de 100. */
    private val reached = SampleGames.game(GameMode.CLASSIC.settings, round(10, 20, 30, 110))
        .copy(id = 2, createdAt = 2_000, finish = FinishState(at = 2_100, manual = false))

    /** Arrêtée avant la limite. */
    private val stoppedEarly = SampleGames.game(GameMode.CLASSIC.settings, round(10, 20, 30, 40), playerCount = 3)
        .copy(id = 1, createdAt = 1_000, finish = FinishState(at = 1_100, manual = true))

    private val games = listOf(inProgress, reached, stoppedEarly)

    private fun map(filter: HistoryFilter = HistoryFilter.ALL, query: String = "") =
        HistoryUiMapper.map(games, SampleGames.players, filter, query) { if (it == 2_000L) "lun. 14 déc. 2026" else "" }

    private fun TestScope.viewModel(repository: FakeGameRepository): HistoryViewModel {
        val viewModel =
            HistoryViewModel(FakePlayerRepository(SampleGames.players), repository) { TestDateNames.ENGLISH }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun HistoryViewModel.card(id: Long) = uiState.value.games.first { it.gameId == id }

    @Test
    fun `filters keep games in progress or finished`() {
        assertEquals(listOf(3L, 2L, 1L), map().map { it.gameId })
        assertEquals(listOf(3L), map(HistoryFilter.IN_PROGRESS).map { it.gameId })
        assertEquals(listOf(2L, 1L), map(HistoryFilter.FINISHED).map { it.gameId })
    }

    @Test
    fun `search matches every word in player names or date`() {
        assertEquals(3, map(query = "camille").size)
        assertEquals(listOf(2L), map(query = "14 DÉC").map { it.gameId })
        assertEquals(listOf(2L), map(query = "sam déc").map { it.gameId })
        assertTrue(map(query = "hugo").isEmpty())
    }

    @Test
    fun `cards show the ranking and how the game ended`() {
        val card = map().first { it.gameId == 2L }
        assertEquals(HistoryPlayerUi("Sam", 110, 4), card.players.last())
        assertFalse(card.finishedEarly)
        assertTrue(map().first { it.gameId == 1L }.finishedEarly)
    }

    @Test
    fun `resuming opens a game in progress and reopens a game stopped early`() = runTest {
        val repository = FakeGameRepository(initialGames = games)
        val viewModel = viewModel(repository)

        viewModel.resume(viewModel.card(3))
        assertEquals(3L, viewModel.openGame.value)
        // Reprise d'une partie en cours : elle devient la partie de l'accueil.
        assertEquals(listOf(3L), repository.touched)
        viewModel.onNavigated()
        assertNull(viewModel.openGame.value)

        viewModel.resume(viewModel.card(1))
        assertEquals(1L, viewModel.openGame.value)
        assertFalse(repository.games.value.first { it.id == 1L }.isFinished)
    }

    @Test
    fun `resuming a game whose limit is reached asks for a new limit`() = runTest {
        val repository = FakeGameRepository(initialGames = games)
        val viewModel = viewModel(repository)

        viewModel.resume(viewModel.card(2))
        assertEquals(EndAction.RESUME, viewModel.uiState.value.endRequest?.action)
        assertNull(viewModel.openGame.value)
        viewModel.dismissEnd()
        assertNull(viewModel.uiState.value.endRequest)

        viewModel.resume(viewModel.card(2))
        viewModel.confirmEnd(GameEnd.PointLimit(150))
        val resumed = repository.games.value.first { it.id == 2L }
        assertEquals(GameEnd.PointLimit(150), resumed.progress.setup.settings.end)
        assertFalse(resumed.isFinished)
        assertEquals(2L, viewModel.openGame.value)
    }

    @Test
    fun `duplicating opens a copy and leaves the original as it is`() = runTest {
        val repository = FakeGameRepository(initialGames = games)
        val viewModel = viewModel(repository)

        viewModel.duplicate(viewModel.card(2))
        assertEquals(EndAction.DUPLICATE, viewModel.uiState.value.endRequest?.action)
        viewModel.confirmEnd(GameEnd.PointLimit(200))
        assertEquals(4L, viewModel.openGame.value)
        assertEquals(reached, repository.games.value.first { it.id == 2L })

        viewModel.duplicate(viewModel.card(1))
        assertEquals(5L, viewModel.openGame.value)
    }

    @Test
    fun `deleting needs a confirmation`() = runTest {
        val repository = FakeGameRepository(initialGames = games)
        val viewModel = viewModel(repository)

        viewModel.askDelete(2L)
        assertEquals(2L, viewModel.uiState.value.deleteRequest)
        viewModel.dismissDelete()
        assertEquals(3, repository.games.value.size)

        viewModel.askDelete(2L)
        viewModel.confirmDelete()
        assertEquals(listOf(3L, 1L), repository.games.value.map { it.id })
        assertNull(viewModel.uiState.value.deleteRequest)
    }
}

package com.leclaude.skyjobar.feature.round

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.lifecycle.SavedStateHandle
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.testing.FakeGameRepository
import com.leclaude.skyjobar.testing.FakePlayerRepository
import com.leclaude.skyjobar.testing.MainDispatcherRule
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RoundEntryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val games = FakeGameRepository(
        initialGames = listOf(SampleGames.game(GameMode.CLASSIC.settings, round(5, 10, 15), playerCount = 3)),
    )

    private fun viewModel(correction: Boolean) = RoundEntryViewModel(
        SavedStateHandle(mapOf("gameId" to 1L, "correction" to correction)),
        FakePlayerRepository(SampleGames.players),
        games,
    )

    private val RoundEntryViewModel.entry get() = assertNotNull(uiState.value.entry)

    @Test
    fun `a new round is added once complete`() {
        val viewModel = viewModel(correction = false)
        assertEquals(2, viewModel.entry.roundNumber)
        assertEquals(listOf("Camille", "Paul", "Julie"), viewModel.entry.seats.map { it.name })
        viewModel.save()
        assertEquals(1, games.games.value.single().records.size)

        viewModel.setCloser(ids[0])
        ids.take(3).forEach { viewModel.setScore(it, "7") }
        viewModel.toggleSign(ids[0])
        assertEquals("-7", viewModel.entry.form.scores[ids[0]])
        // Le total part de la manche précédente.
        assertEquals(-2, viewModel.entry.evaluation.previews.getValue(ids[0]).result.totalAfter)
        viewModel.save()
        assertTrue(viewModel.entry.saved)
        assertEquals(round(-7, 7, 7), games.games.value.single().records.last().input)
        // Un second appui n'ajoute rien.
        viewModel.save()
        assertEquals(2, games.games.value.single().records.size)
    }

    @Test
    fun `correcting starts from the last round`() {
        val viewModel = viewModel(correction = true)
        assertEquals(1, viewModel.entry.roundNumber)
        assertTrue(viewModel.entry.correcting)
        assertEquals("15", viewModel.entry.form.scores[ids[2]])
        assertEquals(0, viewModel.entry.evaluation.previews.getValue(ids[2]).result.totalBefore)
        viewModel.setScore(ids[2], "3")
        viewModel.save()
        assertEquals(round(5, 10, 3), games.games.value.single().records.single().input)
    }
}

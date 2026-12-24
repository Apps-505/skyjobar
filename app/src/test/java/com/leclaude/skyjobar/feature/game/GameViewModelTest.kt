package com.leclaude.skyjobar.feature.game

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
import kotlin.test.assertTrue

class GameViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val games = FakeGameRepository(
        initialGames = listOf(SampleGames.game(GameMode.SKYJOBAR.settings, round(4, 30, 20, 18))),
    )

    @Test
    fun `kits, deletion and early finish reach the repository`() {
        val viewModel =
            GameViewModel(SavedStateHandle(mapOf("gameId" to 1L)), FakePlayerRepository(SampleGames.players), games)
        viewModel.setKitUsed(ids[1], true)
        assertEquals(setOf(ids[1]), games.games.value.single().usedKits)
        viewModel.finishGame()
        assertTrue(games.games.value.single().isFinished)
        viewModel.deleteLastRound()
        assertEquals(emptyList(), games.games.value.single().records)
    }
}

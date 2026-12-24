package com.leclaude.skyjobar.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.rules.RoundRules
import com.leclaude.skyjobar.feature.round.RoundEntryActions
import com.leclaude.skyjobar.feature.round.RoundEntryForm
import com.leclaude.skyjobar.feature.round.RoundEntryLogic
import com.leclaude.skyjobar.feature.round.RoundEntryScreen
import com.leclaude.skyjobar.feature.round.RoundEntryUi
import com.leclaude.skyjobar.feature.round.RoundEntryUiState
import com.leclaude.skyjobar.feature.round.SeatUi
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class RoundEntryScreenshotTest : ScreenshotTest() {

    private val seats = SampleGames.players.take(4).mapIndexed { index, player ->
        SeatUi(player.id, player.name, index)
    }

    private fun state(vararg scores: String, closer: Int? = null, correcting: Boolean = false): RoundEntryUiState {
        val form = RoundEntryForm(ids.zip(scores.toList()).toMap(), closer?.let { ids[it] })
        val rules = RoundRules(3, seats.map { it.id }, GameMode.SURVIVAL.settings)
        val totals = ids.zip(listOf(60, 38, 90, 40)).toMap()
        val evaluation = RoundEntryLogic.evaluate(form, rules, totals)
        return RoundEntryUiState(loading = false, entry = RoundEntryUi(3, correcting, seats, form, evaluation))
    }

    @Test
    fun complete() = capture("round_entry") {
        RoundEntryScreen(state("20", "12", "19", "-3", closer = 0), RoundEntryActions())
    }

    @Test
    fun impossible() = capture("round_entry_impossible_dark", darkTheme = true) {
        RoundEntryScreen(state("5", "150", "12", correcting = true), RoundEntryActions())
    }
}

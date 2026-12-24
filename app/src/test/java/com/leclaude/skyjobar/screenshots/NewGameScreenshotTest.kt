package com.leclaude.skyjobar.screenshots

import androidx.compose.ui.semantics.selected
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.feature.newgame.NameError
import com.leclaude.skyjobar.feature.newgame.NewGameActions
import com.leclaude.skyjobar.feature.newgame.NewGameScreen
import com.leclaude.skyjobar.feature.newgame.NewGameUiState
import com.leclaude.skyjobar.feature.newgame.NewPlayerFields
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.ui.icons.PlayerIconPicker
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2300dp-xhdpi")
class NewGameScreenshotTest : ScreenshotTest() {

    private val filled =
        NewGameUiState(knownPlayers = SampleGames.players, seated = SampleGames.players.take(3))

    @Test
    fun skyjobar() = capture("new_game") { NewGameScreen(filled, NewGameActions()) }

    @Test
    fun byRounds() = capture("new_game_rounds_dark", darkTheme = true) {
        val settings = GameMode.SURVIVAL.settings.copy(end = GameEnd.RoundCount(7))
        NewGameScreen(filled.copy(seated = SampleGames.players.take(1), settings = settings), NewGameActions())
    }

    @Test
    @Config(qualifiers = "en-w411dp-h2300dp-xhdpi")
    fun survivalEnglish() = capture("new_game_survival_en") {
        NewGameScreen(filled.copy(settings = GameMode.SURVIVAL.settings), NewGameActions())
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun newPlayer() = capture("new_game_new_player") {
        // Sans la fenêtre : un champ de saisie dans une fenêtre bloque Robolectric (testée sur l'émulateur).
        NewPlayerFields("Paul", icon = "fox", error = NameError.Taken("Paul"), onName = {}, onPickIcon = {})
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xxhdpi")
    fun iconPicker() = capture("icon_picker", screen = true) {
        PlayerIconPicker(selected = "fox", onPick = {}, onDismiss = {})
    }
}

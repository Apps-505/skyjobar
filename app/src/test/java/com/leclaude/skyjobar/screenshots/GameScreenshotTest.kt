package com.leclaude.skyjobar.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.feature.game.GameActions
import com.leclaude.skyjobar.feature.game.GameScreen
import com.leclaude.skyjobar.feature.game.GameUiMapper
import com.leclaude.skyjobar.feature.game.GameUiState
import com.leclaude.skyjobar.feature.rules.RulesDialog
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1500dp-xhdpi")
class GameScreenshotTest : ScreenshotTest() {

    private fun state(game: SavedGame) =
        GameUiState(loading = false, game = GameUiMapper.map(game, SampleGames.players))

    @Test
    fun inProgress() = capture("game_in_progress") { GameScreen(state(SampleGames.skyjobar()), GameActions()) }

    @Test
    fun survival() = capture("game_survival_dark", darkTheme = true) {
        GameScreen(state(SampleGames.survival()), GameActions())
    }

    @Test
    fun finished() = capture("game_finished") {
        val rounds = SampleGames.game(GameSettings(GameEnd.RoundCount(2)), round(4, 25, 31, 18), round(27, 38, 9, 13))
        GameScreen(state(rounds.copy(finish = FinishState(at = 1, manual = false))), GameActions())
    }

    @Test
    @Config(qualifiers = "en-w411dp-h891dp-xxhdpi")
    fun noRoundYet() = capture("game_new_en") {
        GameScreen(state(SampleGames.game(GameMode.SKYJOBAR.settings)), GameActions())
    }

    @Test
    fun rules() = capture("game_rules", screen = true) { RulesDialog(GameMode.SURVIVAL.settings, onDismiss = {}) }
}

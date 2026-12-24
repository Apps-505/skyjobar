package com.leclaude.skyjobar.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.GameEditing
import com.leclaude.skyjobar.domain.rules.RoundRecord
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.feature.editgame.EditGameActions
import com.leclaude.skyjobar.feature.editgame.EditGameForm
import com.leclaude.skyjobar.feature.editgame.EditGameLogic
import com.leclaude.skyjobar.feature.editgame.EditGameScreen
import com.leclaude.skyjobar.feature.editgame.EditGameUiState
import com.leclaude.skyjobar.feature.game.GameActions
import com.leclaude.skyjobar.feature.game.GameScreen
import com.leclaude.skyjobar.feature.game.GameUiMapper
import com.leclaude.skyjobar.feature.game.GameUiState
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Modification d'une partie en cours, et ses traces sur l'écran de la partie. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h2400dp-xhdpi")
class EditGameScreenshotTest : ScreenshotTest() {

    private fun state(game: SavedGame, change: (EditGameForm) -> EditGameForm) = EditGameUiState(
        loading = false,
        edit = EditGameLogic.map(change(EditGameLogic.initialForm(game)), game, SampleGames.players),
    )

    /** Sam part, Léa arrive avec la moyenne, la limite passe à 200, moins de variantes, puis une manche. */
    private val changed = SampleGames.skyjobar().let { game ->
        val edit = GameEdit(
            players = ids - ids[3],
            settings = GameSettings(GameEnd.PointLimit(200), Variants(milestoneBonus = -15, rescueKit = true)),
            arrivals = mapOf(ids[4] to 41),
        )
        val next = RoundInput((ids - ids[3]).zip(listOf(12, 9, 30, 22)).toMap(), closer = ids[1])
        game.copy(
            changes = listOf(requireNotNull(GameEditing.change(edit, game))),
            records = game.records + RoundRecord(next),
        )
    }

    @Test
    fun edit() = capture("edit_game") {
        EditGameScreen(
            state(SampleGames.skyjobar()) { it.copy(seated = it.seated - ids[3] + ids[4]) },
            EditGameActions(),
        )
    }

    @Test
    fun editSurvivalErrors() = capture("edit_game_errors_dark", darkTheme = true) {
        val state = state(SampleGames.survival()) {
            it.copy(
                seated = it.seated + ids[4],
                arrivals = mapOf(ids[4] to ""),
                settings = it.settings.copy(end = GameEnd.PointLimit(100, maxRounds = 3)),
            )
        }
        EditGameScreen(state, EditGameActions())
    }

    @Test
    @Config(qualifiers = "en-w411dp-h2400dp-xhdpi")
    fun editTooLowEnglish() = capture("edit_game_limit_en") {
        val state = state(SampleGames.skyjobar()) { it.copy(settings = it.settings.copy(end = GameEnd.PointLimit(30))) }
        EditGameScreen(state, EditGameActions())
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h1700dp-xhdpi")
    fun gameWithChanges() = capture("game_with_changes") {
        GameScreen(GameUiState(loading = false, game = GameUiMapper.map(changed, SampleGames.players)), GameActions())
    }
}

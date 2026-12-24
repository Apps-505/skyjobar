package com.leclaude.skyjobar.screenshots

import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.model.Variants
import com.leclaude.skyjobar.domain.rules.FinishState
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.feature.history.EndAction
import com.leclaude.skyjobar.feature.history.EndDialog
import com.leclaude.skyjobar.feature.history.EndRequest
import com.leclaude.skyjobar.feature.history.HistoryActions
import com.leclaude.skyjobar.feature.history.HistoryFilter
import com.leclaude.skyjobar.feature.history.HistoryScreen
import com.leclaude.skyjobar.feature.history.HistoryUiMapper
import com.leclaude.skyjobar.feature.history.HistoryUiState
import com.leclaude.skyjobar.feature.players.PlayersScreen
import com.leclaude.skyjobar.feature.players.PlayersUiMapper
import com.leclaude.skyjobar.feature.stats.PlayerStatsScreen
import com.leclaude.skyjobar.feature.stats.PlayerStatsUiMapper
import com.leclaude.skyjobar.feature.stats.StatsScope
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.testing.SampleGames.ids
import com.leclaude.skyjobar.testing.SampleGames.round
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h1100dp-xhdpi")
class HistoryStatsScreenshotTest : ScreenshotTest() {

    private val day = 86_400_000L
    private val start = 1_766_200_000_000L

    private fun finished(id: Long, daysAgo: Int, settings: GameSettings, vararg rounds: RoundInput): SavedGame =
        SampleGames.game(settings, *rounds).copy(
            id = id,
            createdAt = start - daysAgo * day,
            finish = FinishState(start - daysAgo * day + 1, manual = false),
        )

    private val games = listOf(
        SampleGames.skyjobar().copy(id = 9),
        finished(8, 7, GameMode.SURVIVAL.settings, round(6, 52, 71, 18), round(101, 58, 39, 28, closer = 3)),
        finished(7, 14, GameSettings(GameEnd.RoundCount(2)), round(4, 25, 31, 18), round(27, 38, -9, 13, closer = 2)),
        finished(6, 21, GameMode.CLASSIC.settings, round(14, 5, 60, 18, closer = 1), round(27, 38, 45, 13, closer = 3)),
        finished(
            5,
            28,
            GameSettings(variants = Variants(milestoneBonus = -15, gambler = true)),
            round(40, 50, 20, 60, closer = 2),
            round(30, 60, 20, 50, closer = 2),
        ),
    )

    private fun history(games: List<SavedGame> = this.games) = HistoryUiState(
        loading = false,
        games = HistoryUiMapper.map(games, SampleGames.players, HistoryFilter.ALL, "") { "" },
    )

    @Composable
    private fun Stats(index: Int, scope: StatsScope, games: List<SavedGame> = this.games) = PlayerStatsScreen(
        PlayerStatsUiMapper.map(ids[index], scope, games, SampleGames.players),
        onBack = {},
        onScope = {},
        onPlayer = {},
    )

    @Test
    fun historyList() = capture("history") { HistoryScreen(history(), HistoryActions()) }

    @Test
    @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun noHistoryEnglish() = capture("history_empty_en") { HistoryScreen(history(emptyList()), HistoryActions()) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xhdpi")
    fun resumeDialog() = capture("history_resume_dialog", screen = true) {
        val game = finished(1, 0, GameSettings(GameEnd.PointLimit(100, 2)), round(60, 20, 90, 10), round(9, 9, 80, 9))
        EndDialog(requireNotNull(EndRequest.of(game, EndAction.RESUME)), onConfirm = {}, onDismiss = {})
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xhdpi")
    fun players() = capture("players") {
        PlayersScreen(PlayersUiMapper.map(games, SampleGames.players), onOpenPlayer = {})
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h1300dp-xhdpi")
    fun statsAllGames() = capture("stats_all_games") { Stats(2, StatsScope.ALL_GAMES) }

    @Test
    fun statsCurrentGame() = capture("stats_current_game_dark", darkTheme = true) { Stats(3, StatsScope.CURRENT_GAME) }

    @Test
    @Config(qualifiers = "en-w411dp-h1300dp-xhdpi")
    fun statsEnglish() = capture("stats_all_games_en") { Stats(3, StatsScope.ALL_GAMES) }

    @Test
    @Config(qualifiers = "fr-w411dp-h891dp-xhdpi")
    fun statsWithoutRound() = capture("stats_empty") { Stats(4, StatsScope.ALL_GAMES) }
}

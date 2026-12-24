package com.leclaude.skyjobar.feature.history

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.ui.format.DateNames
import com.leclaude.skyjobar.ui.format.Dates
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

/** Filtre de l'historique. */
enum class HistoryFilter { ALL, IN_PROGRESS, FINISHED }

/** Joueur d'une partie de l'historique, dans l'ordre du classement. */
data class HistoryPlayerUi(val name: String, val total: Int, val place: Int)

/** Partie de l'historique ; [settings] : réglages en vigueur à sa dernière manche ou pour la prochaine. */
data class HistoryGameUi(
    val gameId: Long,
    val createdAt: Long,
    val finished: Boolean,
    val finishedEarly: Boolean,
    val roundsPlayed: Int,
    val settings: GameSettings,
    val players: List<HistoryPlayerUi>,
)

data class HistoryUiState(
    val loading: Boolean = true,
    val query: String = "",
    val filter: HistoryFilter = HistoryFilter.ALL,
    val games: List<HistoryGameUi> = emptyList(),
    val endRequest: EndRequest? = null,
    val deleteRequest: Long? = null,
)

/** Construit les cartes de l'historique ; la recherche porte sur les noms des joueurs et la date affichée. */
object HistoryUiMapper {

    fun map(
        games: List<SavedGame>,
        players: List<Player>,
        filter: HistoryFilter,
        query: String,
        dateText: (Long) -> String,
    ): List<HistoryGameUi> {
        val names = players.associate { it.id to it.name }
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return games
            .filter {
                when (filter) {
                    HistoryFilter.ALL -> true
                    HistoryFilter.IN_PROGRESS -> !it.isFinished
                    HistoryFilter.FINISHED -> it.isFinished
                }
            }
            .filter { game ->
                val haystack = (game.progress.allPlayers.map { names[it].orEmpty() } + dateText(game.createdAt))
                    .joinToString(" ")
                    .lowercase()
                words.all { it in haystack }
            }
            .map { game(it, names) }
    }

    private fun game(game: SavedGame, names: Map<PlayerId, String>): HistoryGameUi {
        val progress = game.progress
        return HistoryGameUi(
            gameId = game.id,
            createdAt = game.createdAt,
            finished = game.isFinished,
            finishedEarly = game.isFinished && !progress.isOver,
            roundsPlayed = progress.rounds.size,
            settings = progress.setup.settings,
            players = progress.ranking.map { HistoryPlayerUi(names[it.player].orEmpty(), it.total, it.place) },
        )
    }
}

/** Date d'une partie telle qu'affichée et cherchée : « dim. 20 déc. 2026 ». */
object HistoryDates {
    fun format(millis: Long, names: DateNames, zone: TimeZone = TimeZoneContext.System.currentTimeZone()): String =
        Dates.weekdayDayMonthYear(millis, names, zone)
}

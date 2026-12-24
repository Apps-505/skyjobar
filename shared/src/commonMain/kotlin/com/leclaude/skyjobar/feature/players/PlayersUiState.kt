package com.leclaude.skyjobar.feature.players

import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.stats.GameForStats
import com.leclaude.skyjobar.domain.stats.PlayerStats

/** Partie vue par les statistiques : terminée ou non, datée de sa création. */
fun SavedGame.forStats(): GameForStats = GameForStats(progress, finished = isFinished, playedAt = createdAt)

/** [colorIndex] : place du joueur dans la liste de tous les joueurs (couleur stable d'un écran à l'autre). */
data class PlayerRowUi(val id: PlayerId, val name: String, val colorIndex: Int, val gamesPlayed: Int, val wins: Int)

data class PlayersUiState(val loading: Boolean = true, val players: List<PlayerRowUi> = emptyList())

/** Liste des joueurs : les plus actifs d'abord, puis par nom. */
object PlayersUiMapper {
    fun map(games: List<SavedGame>, players: List<Player>): PlayersUiState {
        val forStats = games.map { it.forStats() }
        val rows = players.sortedBy { it.id.value }.mapIndexed { index, player ->
            val stats = PlayerStats.of(player.id, forStats)
            PlayerRowUi(player.id, player.name, index, stats.gamesPlayed, stats.wins)
        }
        return PlayersUiState(
            loading = false,
            players = rows.sortedWith(
                compareByDescending<PlayerRowUi> {
                    it.gamesPlayed
                }.thenBy { it.name.lowercase() },
            ),
        )
    }
}

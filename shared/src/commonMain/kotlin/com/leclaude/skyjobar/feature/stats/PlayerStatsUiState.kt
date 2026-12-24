package com.leclaude.skyjobar.feature.stats

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.GameLifecycle
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.stats.PlayerStats
import com.leclaude.skyjobar.feature.players.forStats

/** Portée des statistiques : la partie en cours, ou toutes les parties. */
enum class StatsScope { CURRENT_GAME, ALL_GAMES }

/** Place et score dans la partie en cours. */
data class CurrentStanding(val place: Int, val playerCount: Int, val total: Int)

/**
 * Fiche d'un joueur.
 *
 * @property currentGameAvailable une partie est en cours et le joueur y figure ; sinon l'onglet est grisé.
 * @property standing place dans la partie en cours (portée [StatsScope.CURRENT_GAME]).
 * @property players tous les joueurs, pour changer de fiche.
 */
data class PlayerStatsUi(
    val playerId: PlayerId,
    val name: String,
    val colorIndex: Int,
    val scope: StatsScope,
    val currentGameAvailable: Boolean,
    val stats: PlayerStats,
    val standing: CurrentStanding?,
    val players: List<Player>,
)

data class PlayerStatsUiState(val loading: Boolean = true, val player: PlayerStatsUi? = null)

object PlayerStatsUiMapper {

    /** La partie en cours est celle de l'accueil : la partie non terminée utilisée en dernier. */
    fun map(player: PlayerId, scope: StatsScope, games: List<SavedGame>, players: List<Player>): PlayerStatsUiState {
        val sorted = players.sortedBy { it.id.value }
        val index = sorted.indexOfFirst { it.id == player }
        if (index < 0) return PlayerStatsUiState(loading = false)
        val current = GameLifecycle.current(games)?.takeIf { player in it.progress.allPlayers }
        val effective = if (current == null) StatsScope.ALL_GAMES else scope
        val stats = if (effective == StatsScope.CURRENT_GAME && current != null) {
            PlayerStats.of(player, listOf(current.forStats()), includeInherited = true)
        } else {
            PlayerStats.of(player, games.map { it.forStats() })
        }
        val standing = current?.takeIf { effective == StatsScope.CURRENT_GAME }?.progress?.let { progress ->
            // Un joueur parti de la partie n'a plus de place au classement.
            progress.ranking.firstOrNull { it.player == player }?.let { ranked ->
                CurrentStanding(ranked.place, progress.ranking.size, ranked.total)
            }
        }
        return PlayerStatsUiState(
            loading = false,
            player = PlayerStatsUi(
                playerId = player,
                name = sorted[index].name,
                colorIndex = index,
                scope = effective,
                currentGameAvailable = current != null,
                stats = stats,
                standing = standing,
                players = sorted,
            ),
        )
    }
}

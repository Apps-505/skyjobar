package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.PlayerId

/** Place d'un joueur au classement ; les ex æquo partagent la place et la suivante est sautée (1, 1, 3). */
data class RankedPlayer(val player: PlayerId, val rank: Int, val total: Int)

object Ranking {
    /**
     * Joueurs en jeu d'abord, puis éliminés du dernier au premier sorti ; à égalité de sortie, le plus petit total
     * devant (docs/REGLES.md, § 2 et 4).
     */
    fun of(state: GameState): List<RankedPlayer> {
        val order = compareByDescending<PlayerId> { state.eliminations[it] ?: Int.MAX_VALUE }
            .thenBy { state.totals.getValue(it) }
        val sorted = state.totals.keys.sortedWith(order)
        return sorted.map { player ->
            val rank = sorted.indexOfFirst { order.compare(it, player) == 0 } + 1
            RankedPlayer(player, rank, state.totals.getValue(player))
        }
    }

    /** Gagnants d'une partie terminée, plusieurs en cas d'égalité ; vide si elle est en cours. */
    fun winners(state: GameState): List<PlayerId> =
        if (state.finished) of(state).filter { it.rank == 1 }.map { it.player } else emptyList()
}

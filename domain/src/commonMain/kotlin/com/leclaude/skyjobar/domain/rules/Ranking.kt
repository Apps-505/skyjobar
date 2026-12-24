package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.PlayerId

/** Place d'un joueur au classement ; plusieurs joueurs peuvent partager une place. */
data class RankedPlayer(val player: PlayerId, val total: Int, val place: Int)

object Ranking {
    /**
     * Joueurs en jeu d'abord, puis éliminés du dernier au premier sorti ([eliminations] : manche de sortie) ; ensuite,
     * le plus petit total devant. Les ex æquo partagent leur place et la suivante est sautée (1, 1, 3).
     */
    fun of(totals: Map<PlayerId, Int>, eliminations: Map<PlayerId, Int> = emptyMap()): List<RankedPlayer> {
        val order = compareByDescending<PlayerId> { eliminations[it] ?: Int.MAX_VALUE }.thenBy { totals.getValue(it) }
        return totals.keys.sortedWith(order).map { player ->
            RankedPlayer(
                player,
                totals.getValue(player),
                place = 1 + totals.keys.count { order.compare(it, player) < 0 },
            )
        }
    }
}

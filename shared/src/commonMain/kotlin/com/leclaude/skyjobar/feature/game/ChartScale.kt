package com.leclaude.skyjobar.feature.game

import kotlin.math.ceil

/**
 * Échelle verticale du graphe de progression (docs/REGLES.md, § 8).
 *
 * Par défaut, le haut du cadre est le plus haut score atteint dans la partie, avec une marge de 10 % ;
 * le zoom arrière montre la limite. Quand le plus haut score atteint 80 % de la limite (ou n'est pas positif),
 * la vue montre directement la limite et le bouton de zoom est masqué.
 * Dans une partie en nombre de manches, il n'y a pas de limite à montrer.
 */
object ChartScale {
    private const val HEADROOM = 1.1
    private const val CLOSE_TO_LIMIT = 0.8

    /** Plus haut point de toutes les courbes (joueurs partis compris). */
    fun highest(series: List<ScoreSeries>): Int = series.flatMap { it.points.filterNotNull() }.maxOrNull() ?: 0

    /** Vrai si les deux vues diffèrent assez pour proposer le bouton de zoom. */
    fun zoomAvailable(highest: Int, limit: Int?): Boolean =
        limit != null && highest > 0 && highest < limit * CLOSE_TO_LIMIT

    /** La cible est dans le cadre : vue demandée, ou seule vue possible. */
    fun showsLimit(highest: Int, limit: Int?, wantsLimit: Boolean): Boolean =
        limit != null && (wantsLimit || !zoomAvailable(highest, limit))

    /** Haut du cadre. */
    fun top(highest: Int, limit: Int?, wantsLimit: Boolean): Int = if (showsLimit(highest, limit, wantsLimit)) {
        maxOf(limit ?: 0, highest)
    } else {
        ceil(highest * HEADROOM).toInt().coerceAtLeast(1)
    }
}

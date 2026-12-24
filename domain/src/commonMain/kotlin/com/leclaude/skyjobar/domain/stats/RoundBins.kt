package com.leclaude.skyjobar.domain.stats

/** Tranches de la répartition des scores de manche : ≤ 0, 1–10, 11–20, 21–30, 31–40, 41–60, 61 et plus. */
object RoundBins {
    /** Bornes supérieures incluses ; la dernière tranche n'a pas de borne. */
    private val UPPER_BOUNDS = listOf(0, 10, 20, 30, 40, 60)

    /** Tranches, dans l'ordre : (borne basse, borne haute), incluses ; null : pas de borne. */
    val BINS: List<Pair<Int?, Int?>> =
        (listOf<Int?>(null) + UPPER_BOUNDS.map { it + 1 }).zip(UPPER_BOUNDS + listOf<Int?>(null))

    /** Nombre de valeurs dans chaque tranche de [BINS]. */
    fun count(values: List<Int>): List<Int> = BINS.map { (low, high) ->
        values.count { (low == null || it >= low) && (high == null || it <= high) }
    }
}

package com.leclaude.skyjobar.domain.stats

import kotlin.math.sqrt

/** Indicateurs d'une série de scores. L'écart type est celui de la population (division par n). */
data class ValueSummary(
    val count: Int,
    val mean: Double,
    val median: Double,
    val min: Int,
    val max: Int,
    val standardDeviation: Double,
) {
    companion object {
        private const val HALF = 2.0

        /** Résumé de [values], ou null pour une série vide. */
        fun of(values: List<Int>): ValueSummary? {
            if (values.isEmpty()) return null
            val sorted = values.sorted()
            val mean = values.average()
            val middle = sorted.size / 2
            val median = if (sorted.size % 2 == 1) {
                sorted[middle].toDouble()
            } else {
                (sorted[middle - 1] + sorted[middle]) / HALF
            }
            val variance = values.sumOf { (it - mean) * (it - mean) } / values.size
            return ValueSummary(
                count = values.size,
                mean = mean,
                median = median,
                min = sorted.first(),
                max = sorted.last(),
                standardDeviation = sqrt(variance),
            )
        }
    }
}

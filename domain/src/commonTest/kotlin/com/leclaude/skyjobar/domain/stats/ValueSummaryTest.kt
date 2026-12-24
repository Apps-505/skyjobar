package com.leclaude.skyjobar.domain.stats

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValueSummaryTest {

    @Test
    fun summary_of_an_odd_series() {
        val summary = ValueSummary.of(listOf(10, -10, 40))!!
        assertEquals(3, summary.count)
        assertEquals(13.333, summary.mean, 0.001)
        assertEquals(10.0, summary.median, 0.0)
        assertEquals(-10, summary.min)
        assertEquals(40, summary.max)
        assertEquals(20.548, summary.standardDeviation, 0.001)
    }

    @Test
    fun median_of_an_even_series_is_the_mean_of_the_two_middle_values() {
        assertEquals(25.0, ValueSummary.of(listOf(40, 10, 20, 30))!!.median, 0.0)
    }

    @Test
    fun empty_series_has_no_summary() {
        assertNull(ValueSummary.of(emptyList()))
    }
}

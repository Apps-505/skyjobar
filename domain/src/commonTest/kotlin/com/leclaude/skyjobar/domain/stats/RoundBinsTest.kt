package com.leclaude.skyjobar.domain.stats

import kotlin.test.Test
import kotlin.test.assertEquals

class RoundBinsTest {

    @Test
    fun bounds_are_inclusive_and_the_last_bin_is_open() {
        val values = listOf(-10, 0, 1, 10, 11, 20, 21, 30, 31, 40, 41, 60, 61, 142)
        assertEquals(listOf(2, 2, 2, 2, 2, 2, 2), RoundBins.count(values))
        assertEquals(7, RoundBins.BINS.size)
        assertEquals(null to 0, RoundBins.BINS.first())
        assertEquals(61 to null, RoundBins.BINS.last())
    }
}

package com.leclaude.skyjobar.ui.format

import com.leclaude.skyjobar.testing.TestDateNames
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class DatesTest {

    private val december23 = 1_798_027_200_000L // 23 décembre 2026, 12 h UTC

    @Test
    fun `dates use the names of the app`() {
        val names = TestDateNames.ENGLISH
        val month = names.monthsShort[11]
        assertEquals("23 $month", Dates.dayMonth(december23, names, TimeZone.UTC))
        assertEquals(
            "${names.weekdaysShort[2]} 23 $month 2026",
            Dates.weekdayDayMonthYear(december23, names, TimeZone.UTC),
        )
    }

    // Version web : les noms arrivent après le premier affichage. L'écran ne doit pas planter en attendant.
    @Test
    fun `dates without names yet are shown without them`() {
        val loading = DateNames(emptyList(), emptyList())
        assertEquals("23", Dates.dayMonth(december23, loading, TimeZone.UTC))
        assertEquals("23 2026", Dates.weekdayDayMonthYear(december23, loading, TimeZone.UTC))
    }
}

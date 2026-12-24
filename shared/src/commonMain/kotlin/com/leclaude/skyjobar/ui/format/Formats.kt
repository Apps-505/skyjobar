package com.leclaude.skyjobar.ui.format

import androidx.compose.runtime.Composable
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.months_short
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getStringArray
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Noms abrégés des mois (janvier en premier), dans la langue de l'appli.
 *
 * Sur le web, les ressources se chargent en différé : la liste est vide au premier affichage d'un écran.
 */
data class DateNames(val monthsShort: List<String>)

@Composable
fun rememberDateNames(): DateNames = DateNames(stringArrayResource(Res.array.months_short))

/**
 * Dates affichées : « 6 déc. ».
 * Un nom pas encore chargé (voir [DateNames]) est omis, le temps que l'écran se redessine.
 */
object Dates {
    @OptIn(ExperimentalTime::class)
    fun localDate(millis: Long, zone: TimeZone = TimeZoneContext.System.currentTimeZone()): LocalDate =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date

    fun dayMonth(millis: Long, names: DateNames, zone: TimeZone = TimeZoneContext.System.currentTimeZone()): String {
        val date = localDate(millis, zone)
        return joined(date.day.toString(), names.monthsShort.getOrNull(date.month.ordinal))
    }

    private fun joined(vararg parts: String?): String = parts.filterNotNull().joinToString(" ")
}

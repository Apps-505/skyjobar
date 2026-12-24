package com.leclaude.skyjobar.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.skyjobar.domain.stats.PlayerStats
import com.leclaude.skyjobar.domain.stats.RoundBins
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.stats_average_place
import com.leclaude.skyjobar.resources.stats_current_place
import com.leclaude.skyjobar.resources.stats_current_score
import com.leclaude.skyjobar.resources.stats_distribution
import com.leclaude.skyjobar.resources.stats_percent
import com.leclaude.skyjobar.resources.stats_recent_places
import com.leclaude.skyjobar.resources.stats_recent_places_hint
import com.leclaude.skyjobar.resources.stats_wins
import com.leclaude.skyjobar.ui.format.decimal
import com.leclaude.skyjobar.ui.format.decimalSeparator
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

internal fun percent(part: Int, whole: Int): Int =
    if (whole == 0) 0 else (part * PERCENT.toDouble() / whole).roundToInt()

/** Victoires (toutes les parties) ou place actuelle (partie en cours). */
@Composable
internal fun Banner(player: PlayerStatsUi) {
    val separator = decimalSeparator()
    val stats = player.stats
    val standing = player.standing
    val text = if (standing != null) {
        BannerText(
            stringResource(Res.string.stats_current_place),
            "${standing.place} / ${standing.playerCount}",
            score(standing.total),
            stringResource(Res.string.stats_current_score),
        )
    } else {
        BannerText(
            stringResource(Res.string.stats_wins),
            "${stats.wins} / ${stats.gamesFinished}",
            stringResource(Res.string.stats_percent, percent(stats.wins, stats.gamesFinished)),
            stats.averagePlace?.let {
                stringResource(Res.string.stats_average_place, decimal(it, separator))
            }.orEmpty(),
        )
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text.label, style = MaterialTheme.typography.bodyMedium)
                Text(text.main, style = ScoreTextStyle.copy(fontSize = 32.sp))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text.side, style = ScoreTextStyle.copy(fontSize = 22.sp))
                Text(text.sub, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private data class BannerText(val label: String, val main: String, val side: String, val sub: String)

/** Libellé d'une tranche : « ≤0 », « 1–10 », « 61+ ». */
private fun binLabel(bin: Pair<Int?, Int?>): String = when {
    bin.first == null -> "≤${bin.second}"
    bin.second == null -> "${bin.first}+"
    else -> "${bin.first}–${bin.second}"
}

@Composable
internal fun DistributionCard(distribution: List<Int>) {
    val max = distribution.maxOrNull()?.takeIf { it > 0 } ?: 1
    val labels = RoundBins.BINS.map(::binLabel)
    val description = labels.zip(distribution).joinToString(", ") { (label, count) -> "$label : $count" }
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(Res.string.stats_distribution), style = MaterialTheme.typography.titleMedium)
            DistributionBars(distribution, max, description)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clearAndSetSemantics {}) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun RecentPlacesCard(places: List<Int>) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                pluralStringResource(Res.plurals.stats_recent_places, places.size, places.size),
                style = MaterialTheme.typography.titleMedium,
            )
            val colors = MaterialTheme.colorScheme
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                places.forEach { place ->
                    val first = place == 1
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (first) colors.primary else colors.surfaceContainerHighest,
                        contentColor = if (first) colors.onPrimary else colors.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(place.toString(), style = ScoreTextStyle.copy(fontSize = 15.sp))
                        }
                    }
                }
                repeat(PlayerStats.RECENT_PLACES - places.size) { Box(Modifier.weight(1f)) }
            }
            Text(
                stringResource(Res.string.stats_recent_places_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal const val PERCENT = 100
private const val BAR_AREA = 130
private const val BAR_HEIGHT = 100

@Composable
private fun DistributionBars(distribution: List<Int>, max: Int, description: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_AREA.dp)
            .semantics { contentDescription = description },
    ) {
        distribution.forEach { count ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clearAndSetSemantics {},
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(count.toString(), style = MaterialTheme.typography.labelSmall)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((BAR_HEIGHT * count / max).dp)
                        .background(
                            if (count == max) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                            RoundedCornerShape(
                                topStart = 6.dp,
                                topEnd = 6.dp,
                                bottomStart = 2.dp,
                                bottomEnd = 2.dp,
                            ),
                        ),
                )
            }
        }
    }
}

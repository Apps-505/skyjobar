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
import com.leclaude.skyjobar.domain.stats.RoundHighlight
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.stats_best
import com.leclaude.skyjobar.resources.stats_closings
import com.leclaude.skyjobar.resources.stats_deviation
import com.leclaude.skyjobar.resources.stats_eliminations
import com.leclaude.skyjobar.resources.stats_final_score
import com.leclaude.skyjobar.resources.stats_kits
import com.leclaude.skyjobar.resources.stats_mean
import com.leclaude.skyjobar.resources.stats_median
import com.leclaude.skyjobar.resources.stats_milestones
import com.leclaude.skyjobar.resources.stats_none
import com.leclaude.skyjobar.resources.stats_per_game
import com.leclaude.skyjobar.resources.stats_percent
import com.leclaude.skyjobar.resources.stats_points
import com.leclaude.skyjobar.resources.stats_regularity
import com.leclaude.skyjobar.resources.stats_rescues
import com.leclaude.skyjobar.resources.stats_worst
import com.leclaude.skyjobar.ui.format.DateNames
import com.leclaude.skyjobar.ui.format.Dates
import com.leclaude.skyjobar.ui.format.decimal
import com.leclaude.skyjobar.ui.format.decimalSeparator
import com.leclaude.skyjobar.ui.format.rememberDateNames
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private data class Tile(val label: String, val value: String, val sub: String)

@Composable
internal fun Tiles(player: PlayerStatsUi) {
    val tiles = statTiles(player)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { TileCard(it, Modifier.weight(1f)) }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun statTiles(player: PlayerStatsUi): List<Tile> {
    val stats = player.stats
    val scores = stats.roundScores ?: return emptyList()
    val separator = decimalSeparator()
    val names = rememberDateNames()
    val points = stringResource(Res.string.stats_points)
    val deviation = decimal(scores.standardDeviation, separator)
    return listOf(
        Tile(stringResource(Res.string.stats_mean), decimal(scores.mean, separator), points),
        Tile(stringResource(Res.string.stats_median), decimal(scores.median, separator), points),
        Tile(stringResource(Res.string.stats_worst), stats.worstRound.value(), stats.worstRound.date(names)),
        Tile(stringResource(Res.string.stats_best), stats.bestRound.value(), stats.bestRound.date(names)),
        Tile(stringResource(Res.string.stats_deviation), deviation, stringResource(Res.string.stats_regularity)),
    ) + listOfNotNull(finalScoreTile(player)) + eventTiles(stats)
}

/** Score final moyen, sur l'ensemble des parties seulement. */
@Composable
private fun finalScoreTile(player: PlayerStatsUi): Tile? {
    if (player.scope != StatsScope.ALL_GAMES) return null
    return Tile(
        stringResource(Res.string.stats_final_score),
        player.stats.averageFinalScore?.let { score(it.roundToInt()) } ?: stringResource(Res.string.stats_none),
        stringResource(Res.string.stats_per_game),
    )
}

/** Fermetures et variantes comptées par l'appli. */
@Composable
private fun eventTiles(stats: PlayerStats): List<Tile> {
    val closings = if (stats.closings == 0) {
        Tile(stringResource(Res.string.stats_closings), stringResource(Res.string.stats_none), "")
    } else {
        Tile(
            stringResource(Res.string.stats_closings),
            "${stats.successfulClosings} / ${stats.closings}",
            stringResource(Res.string.stats_percent, percent(stats.successfulClosings, stats.closings)),
        )
    }
    return listOf(
        closings,
        Tile(stringResource(Res.string.stats_rescues), stats.rescues.toString(), ""),
        Tile(stringResource(Res.string.stats_milestones), stats.milestones.toString(), ""),
        Tile(stringResource(Res.string.stats_eliminations), stats.eliminations.toString(), ""),
        Tile(stringResource(Res.string.stats_kits), stats.kitsReceived.toString(), ""),
    )
}

private fun RoundHighlight?.value(): String = this?.let { score(it.score) } ?: "—"

private fun RoundHighlight?.date(names: DateNames): String = this?.let {
    Dates.dayMonthYear(it.playedAt, names)
}.orEmpty()

@Composable
private fun TileCard(tile: Tile, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                tile.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(tile.value, style = ScoreTextStyle.copy(fontSize = 22.sp))
            // Même vide, la ligne garde des tuiles de même hauteur.
            Text(
                tile.sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

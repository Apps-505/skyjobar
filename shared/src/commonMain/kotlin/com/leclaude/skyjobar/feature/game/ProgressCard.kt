package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.game_chart_zoom_limit
import com.leclaude.skyjobar.resources.game_chart_zoom_scores
import com.leclaude.skyjobar.resources.game_progression
import com.leclaude.skyjobar.resources.game_round_short
import com.leclaude.skyjobar.resources.game_series_detail
import com.leclaude.skyjobar.resources.game_tap_hint
import com.leclaude.skyjobar.ui.components.SectionTitle
import com.leclaude.skyjobar.ui.components.playerColor
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.format.signed
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource

/** Graphe de progression, légende cliquable et détail du joueur sélectionné. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressCard(game: GameUi, selected: Int?, onSelect: (Int?) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Zoom arrière jusqu'à la limite : jamais mémorisé, la partie s'ouvre toujours sur les scores.
            var wantsLimit by rememberSaveable(game.gameId) { mutableStateOf(false) }
            val highest = ChartScale.highest(game.series)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(Res.string.game_progression), modifier = Modifier.weight(1f))
                if (ChartScale.zoomAvailable(highest, game.settings.pointLimit)) {
                    val label = when {
                        wantsLimit -> Res.string.game_chart_zoom_scores
                        else -> Res.string.game_chart_zoom_limit
                    }
                    TextButton(onClick = { wantsLimit = !wantsLimit }) { Text(stringResource(label)) }
                }
            }
            ScoreChart(
                series = game.series,
                limit = game.settings.pointLimit,
                selected = selected,
                onSelect = onSelect,
                wantsLimit = wantsLimit,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                game.series.forEachIndexed { index, series ->
                    FilterChip(
                        selected = selected == index,
                        onClick = { onSelect(if (selected == index) null else index) },
                        label = { Text(series.name) },
                        leadingIcon = {
                            Box(
                                Modifier
                                    .size(width = 14.dp, height = 4.dp)
                                    .background(playerColor(series.colorIndex), RoundedCornerShape(2.dp)),
                            )
                        },
                    )
                }
            }
            val current = selected?.let { game.series.getOrNull(it) }
            if (current == null) {
                Text(
                    text = stringResource(Res.string.game_tap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                SeriesDetail(current)
            }
        }
    }
}

/** Score cumulé après chaque manche (en grand) et résultat de la manche (en petit). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeriesDetail(series: ScoreSeries) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.game_series_detail, series.name),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                series.rounds.forEachIndexed { index, result ->
                    val total = series.points[index + 1]
                    // Manche jouée sans ce joueur : pas de case.
                    if (result == null || total == null) return@forEachIndexed
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
                        Column(
                            modifier = Modifier
                                .width(DETAIL_CELL_WIDTH.dp)
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(Res.string.game_round_short, index + 1),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(score(total), style = ScoreTextStyle)
                            Text(
                                text = signed(result),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DETAIL_CELL_WIDTH = 48

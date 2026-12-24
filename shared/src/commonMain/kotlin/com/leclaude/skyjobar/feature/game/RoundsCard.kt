package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leclaude.skyjobar.domain.model.Closing
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.game_correct_last
import com.leclaude.skyjobar.resources.game_round_short
import com.leclaude.skyjobar.resources.game_rounds
import com.leclaude.skyjobar.resources.game_rounds_hint
import com.leclaude.skyjobar.resources.legend_closed
import com.leclaude.skyjobar.resources.legend_failed
import com.leclaude.skyjobar.resources.legend_milestone
import com.leclaude.skyjobar.resources.legend_out
import com.leclaude.skyjobar.resources.legend_rescued
import com.leclaude.skyjobar.ui.components.SectionTitle
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource

/** Tableau des manches ; seule la dernière se touche, pour la corriger. */
@Composable
internal fun RoundsCard(game: GameUi, onCorrect: () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle(stringResource(Res.string.game_rounds))
            if (game.rounds.isNotEmpty()) Hint(stringResource(Res.string.game_rounds_hint))
            TableRow(label = "", columns = game.players.size) { index ->
                Text(
                    text = game.players[index].take(NAME_ABBREVIATION),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            game.rounds.forEach { round ->
                game.changes.firstOrNull { it.beforeRound == round.number }?.let { ChangeLine(it) }
                HorizontalDivider()
                val isLast = round == game.rounds.last()
                TableRow(
                    label = stringResource(Res.string.game_round_short, round.number),
                    columns = game.players.size,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .then(
                            if (isLast) {
                                Modifier.clickable(
                                    onClickLabel = stringResource(Res.string.game_correct_last),
                                    onClick = onCorrect,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) { index -> Cell(round.cells[index]) }
            }
            game.changes.firstOrNull { it.beforeRound == game.rounds.size + 1 }?.let { ChangeLine(it) }
            legend(game)?.let { Hint(it) }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Score retenu, et dessous ce qui s'est passé. */
@Composable
private fun Cell(cell: RoundCell?) {
    Text(text = cell?.let { score(it.score) } ?: "–", style = ScoreTextStyle.copy(fontSize = 14.sp))
    val marks = cell?.let(::marks).orEmpty()
    if (marks.isNotEmpty()) {
        Text(
            text = marks.joinToString(" "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun marks(cell: RoundCell): List<String> = listOfNotNull(
    when (cell.closing) {
        Closing.SUCCESS -> CLOSED
        Closing.FAILURE -> FAILED
        Closing.NONE -> null
    },
    RESCUED.takeIf { cell.rescued },
    cell.milestoneBonus?.let(::score),
    OUT.takeIf { cell.eliminated },
)

/** Explique les seuls signes présents dans le tableau. */
@Composable
private fun legend(game: GameUi): String? {
    val cells = game.rounds.flatMap { it.cells.filterNotNull() }
    return listOfNotNull(
        stringResource(Res.string.legend_closed, CLOSED).takeIf { cells.any { it.closing == Closing.SUCCESS } },
        stringResource(Res.string.legend_failed, FAILED).takeIf { cells.any { it.closing == Closing.FAILURE } },
        stringResource(Res.string.legend_rescued, RESCUED).takeIf { cells.any { it.rescued } },
        cells.firstNotNullOfOrNull { it.milestoneBonus }
            ?.let { stringResource(Res.string.legend_milestone, score(it)) },
        stringResource(Res.string.legend_out, OUT).takeIf { cells.any { it.eliminated } },
    ).takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun TableRow(label: String, columns: Int, modifier: Modifier = Modifier, cell: @Composable (Int) -> Unit) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp),
        )
        repeat(columns) { index ->
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) { cell(index) }
        }
    }
}

private const val NAME_ABBREVIATION = 4
private const val CLOSED = "✓"
private const val FAILED = "✗"
private const val RESCUED = "÷2"
private const val OUT = "K.O."

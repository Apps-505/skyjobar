package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.GameSetup
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.domain.rules.SetupChange
import com.leclaude.skyjobar.feature.rules.VariantInfo
import com.leclaude.skyjobar.feature.rules.variantLabel
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.change_arrival
import com.leclaude.skyjobar.resources.change_before_round
import com.leclaude.skyjobar.resources.change_departure
import com.leclaude.skyjobar.resources.change_end
import com.leclaude.skyjobar.resources.change_seating
import com.leclaude.skyjobar.resources.change_variants
import com.leclaude.skyjobar.resources.game_departed
import com.leclaude.skyjobar.resources.game_departed_row
import com.leclaude.skyjobar.resources.game_player_stats
import com.leclaude.skyjobar.resources.settings_no_variant
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.format.endLabel
import com.leclaude.skyjobar.ui.format.score
import org.jetbrains.compose.resources.stringResource

/** Changement de paramètres décidé avant la manche [beforeRound]. */
data class ChangeRow(val beforeRound: Int, val items: List<ChangeItem>)

/** Un élément d'un changement de paramètres, dans l'ordre d'affichage. */
sealed interface ChangeItem {
    data class End(val from: GameEnd, val to: GameEnd) : ChangeItem

    data class Arrival(val name: String, val score: Int) : ChangeItem

    data class Departure(val name: String) : ChangeItem

    /** Ordre autour de la table modifié pour les joueurs restés. */
    data object Seating : ChangeItem

    /** Variantes en vigueur après le changement. */
    data class NewVariants(val settings: GameSettings) : ChangeItem
}

/** Joueur parti en cours de partie, hors classement, avec son total au moment de son départ. */
data class DepartedRow(val playerId: PlayerId, val name: String, val colorIndex: Int, val total: Int)

/** Décrit chaque changement de paramètres par rapport à ceux qui le précèdent. */
object GameChangesMapper {

    fun map(game: SavedGame, names: Map<PlayerId, String>): List<ChangeRow> {
        val changes = game.progress.changes
        val before = listOf(game.setup) + changes.map { it.setup }
        return changes.zip(before) { change, previous -> ChangeRow(change.beforeRound, items(previous, change, names)) }
    }

    private fun items(previous: GameSetup, change: SetupChange, names: Map<PlayerId, String>): List<ChangeItem> {
        val next = change.setup
        val stayed = previous.players.filter { it in next.players }
        return buildList {
            if (next.settings.end != previous.settings.end) {
                add(ChangeItem.End(previous.settings.end, next.settings.end))
            }
            change.arrivals.forEach { (player, score) -> add(ChangeItem.Arrival(names[player].orEmpty(), score)) }
            (previous.players - next.players.toSet()).forEach { add(ChangeItem.Departure(names[it].orEmpty())) }
            if (next.players.filter { it in stayed } != stayed) add(ChangeItem.Seating)
            if (next.settings.variants != previous.settings.variants) add(ChangeItem.NewVariants(next.settings))
        }
    }
}

/** Ligne du tableau des manches, avant la manche concernée. */
@Composable
internal fun ChangeLine(change: ChangeRow) {
    HorizontalDivider()
    Text(
        text = stringResource(
            Res.string.change_before_round,
            change.beforeRound,
            change.items.map { changeText(it) }.joinToString(" ; "),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

@Composable
private fun changeText(item: ChangeItem): String = when (item) {
    is ChangeItem.End -> stringResource(Res.string.change_end, endLabel(item.from), endLabel(item.to))

    is ChangeItem.Arrival -> stringResource(Res.string.change_arrival, item.name, score(item.score))

    is ChangeItem.Departure -> stringResource(Res.string.change_departure, item.name)

    ChangeItem.Seating -> stringResource(Res.string.change_seating)

    is ChangeItem.NewVariants -> {
        val active = VariantInfo.active(item.settings)
        if (active.isEmpty()) {
            stringResource(Res.string.settings_no_variant)
        } else {
            val labels = active.map { variantLabel(it, item.settings.variants) }.joinToString(", ")
            stringResource(Res.string.change_variants, labels)
        }
    }
}

@Composable
internal fun DepartedCard(departed: List<DepartedRow>, onPlayer: (PlayerId) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(stringResource(Res.string.game_departed), style = MaterialTheme.typography.titleSmall)
            departed.forEach { row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            onClickLabel = stringResource(Res.string.game_player_stats),
                            onClick = { onPlayer(row.playerId) },
                        )
                        .heightIn(min = 48.dp),
                ) {
                    PlayerAvatar(row.name, row.colorIndex, size = 28.dp)
                    Text(
                        text = stringResource(Res.string.game_departed_row, row.name, score(row.total)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

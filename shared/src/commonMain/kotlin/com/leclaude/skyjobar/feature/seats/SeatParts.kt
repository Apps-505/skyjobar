package com.leclaude.skyjobar.feature.seats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.ic_add
import com.leclaude.skyjobar.resources.ic_close
import com.leclaude.skyjobar.resources.ic_drag_handle
import com.leclaude.skyjobar.resources.new_game_move_down
import com.leclaude.skyjobar.resources.new_game_move_player
import com.leclaude.skyjobar.resources.new_game_move_up
import com.leclaude.skyjobar.resources.new_game_new_player
import com.leclaude.skyjobar.resources.new_game_player_count_error
import com.leclaude.skyjobar.resources.new_game_players_title
import com.leclaude.skyjobar.resources.new_game_remove_player
import com.leclaude.skyjobar.resources.new_game_seat_player
import com.leclaude.skyjobar.resources.players_count
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.components.SectionTitle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Glisser-déposer des joueurs ; leurs lignes ont pour clé l'identifiant du joueur. */
@Composable
fun rememberSeatReorderState(listState: LazyListState, actions: SeatActions): ReorderableLazyListState =
    rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long
        val toId = to.key as? Long
        if (fromId != null && toId != null) actions.onMove(PlayerId(fromId), PlayerId(toId))
    }

/** Joueur placé, réordonnable ; [details] : contenu sous son nom. */
@Composable
fun LazyItemScope.SeatItem(
    reorderState: ReorderableLazyListState,
    player: Player,
    index: Int,
    colorIndex: Int,
    actions: SeatActions,
    details: @Composable ColumnScope.() -> Unit = {},
) {
    ReorderableItem(reorderState, key = player.id.value) { isDragging ->
        SeatRow(
            player = player,
            index = index,
            isDragging = isDragging,
            colorIndex = colorIndex,
            actions = actions,
            dragHandle = { DragHandle(player.name, Modifier.draggableHandle()) },
            details = details,
        )
    }
}

@Composable
fun PlayersIntro(hint: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(Res.string.new_game_players_title))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SeatRow(
    player: Player,
    index: Int,
    isDragging: Boolean,
    colorIndex: Int,
    actions: SeatActions,
    dragHandle: @Composable () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
) {
    val moveUp = stringResource(Res.string.new_game_move_up)
    val moveDown = stringResource(Res.string.new_game_move_down)
    Card(
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 6.dp else 0.dp),
        modifier = Modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction(moveUp) {
                    actions.onShift(player.id, -1)
                    true
                },
                CustomAccessibilityAction(moveDown) {
                    actions.onShift(player.id, 1)
                    true
                },
            )
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = (index + 1).toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(16.dp),
            )
            PlayerAvatar(name = player.name, colorIndex = colorIndex)
            Text(text = player.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { actions.onUnseat(player.id) }) {
                Icon(
                    painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.new_game_remove_player, player.name),
                )
            }
            dragHandle()
        }
        details()
    }
}

/** Poignée de glisser-déposer ; masquée pour TalkBack, qui utilise les actions « Monter » / « Descendre ». */
@Composable
private fun DragHandle(name: String, modifier: Modifier = Modifier) {
    IconButton(onClick = {}, modifier = modifier.clearAndSetSemantics {}) {
        Icon(
            painterResource(Res.drawable.ic_drag_handle),
            contentDescription = stringResource(Res.string.new_game_move_player, name),
        )
    }
}

/** Nombre de joueurs, joueurs connus à ajouter et nouveau joueur. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayersFooter(count: Int, countValid: Boolean, available: List<Player>, actions: SeatActions) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (countValid) {
            Text(
                text = pluralStringResource(Res.plurals.players_count, count, count),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Text(
                text = stringResource(Res.string.new_game_player_count_error),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            available.forEach { player ->
                val description = stringResource(Res.string.new_game_seat_player, player.name)
                AssistChip(
                    onClick = { actions.onSeat(player.id) },
                    label = { Text(player.name) },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_add), contentDescription = null) },
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
            OutlinedButton(onClick = { actions.onShowNewPlayerDialog(true) }) {
                Text(stringResource(Res.string.new_game_new_player))
            }
        }
    }
}

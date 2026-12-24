package com.leclaude.skyjobar.feature.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.home_new_game
import com.leclaude.skyjobar.resources.ic_add
import com.leclaude.skyjobar.resources.ic_close
import com.leclaude.skyjobar.resources.ic_drag_handle
import com.leclaude.skyjobar.resources.new_game_move_down
import com.leclaude.skyjobar.resources.new_game_move_player
import com.leclaude.skyjobar.resources.new_game_move_up
import com.leclaude.skyjobar.resources.new_game_new_player
import com.leclaude.skyjobar.resources.new_game_player_count_error
import com.leclaude.skyjobar.resources.new_game_players_hint
import com.leclaude.skyjobar.resources.new_game_players_title
import com.leclaude.skyjobar.resources.new_game_remove_player
import com.leclaude.skyjobar.resources.new_game_seat_player
import com.leclaude.skyjobar.resources.new_game_start
import com.leclaude.skyjobar.resources.players_count
import com.leclaude.skyjobar.ui.components.MainButton
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.components.ScreenHeader
import com.leclaude.skyjobar.ui.components.SectionTitle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun NewGameRoute(
    onBack: () -> Unit,
    onGameCreated: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewGameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.createdGameId) {
        state.createdGameId?.let(onGameCreated)
    }
    NewGameScreen(
        state = state,
        actions = NewGameActions(
            onBack = onBack,
            onSeat = viewModel::seat,
            onUnseat = viewModel::unseat,
            onMoveSeat = viewModel::moveSeat,
            onShiftSeat = viewModel::shiftSeat,
            onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
            onAddNewPlayer = { name, icon -> viewModel.addNewPlayer(name, icon) },
            onSettings = viewModel::setSettings,
            onStart = viewModel::start,
        ),
        modifier = modifier,
    )
}

/** Création d'une partie : joueurs autour de la table, mode, fin de partie, variantes. */
@Composable
fun NewGameScreen(state: NewGameUiState, actions: NewGameActions, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long
        val toId = to.key as? Long
        if (fromId != null && toId != null) actions.onMoveSeat(PlayerId(fromId), PlayerId(toId))
    }
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                ScreenHeader(stringResource(Res.string.home_new_game), onBack = actions.onBack)
            }
            item(key = "playersTitle") { PlayersIntro() }
            seatItems(state, reorderState, actions)
            item(key = "playersFooter") { PlayersFooter(state, actions) }
            item(key = "mode") { ModeSection(state.settings, actions.onSettings) }
            item(key = "end") {
                EndSection(state.settings.end, onEnd = { actions.onSettings(state.settings.copy(end = it)) })
            }
            item(key = "variants") {
                VariantsSection(
                    settings = state.settings,
                    onVariants = { actions.onSettings(state.settings.copy(variants = it)) },
                )
            }
            item(key = "start") {
                MainButton(
                    stringResource(Res.string.new_game_start),
                    onClick = actions.onStart,
                    enabled = state.canStart,
                )
            }
        }
    }
    if (state.newPlayerDialog) {
        NewPlayerDialog(
            error = state.nameError,
            onConfirm = actions.onAddNewPlayer,
            onDismiss = { actions.onShowNewPlayerDialog(false) },
        )
    }
}

/** Joueurs placés, réordonnables par glisser-déposer. */
private fun LazyListScope.seatItems(
    state: NewGameUiState,
    reorderState: ReorderableLazyListState,
    actions: NewGameActions,
) {
    items(state.seated, key = { it.id.value }) { player ->
        ReorderableItem(reorderState, key = player.id.value) { isDragging ->
            SeatRow(
                player = player,
                index = state.seated.indexOf(player),
                isDragging = isDragging,
                actions = actions,
                dragHandle = { DragHandle(player.name, Modifier.draggableHandle()) },
            )
        }
    }
}

@Composable
private fun PlayersIntro() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(Res.string.new_game_players_title))
        Text(
            text = stringResource(Res.string.new_game_players_hint),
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
    actions: NewGameActions,
    dragHandle: @Composable () -> Unit,
) {
    val moveUp = stringResource(Res.string.new_game_move_up)
    val moveDown = stringResource(Res.string.new_game_move_down)
    Card(
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 6.dp else 0.dp),
        modifier = Modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction(moveUp) {
                    actions.onShiftSeat(player.id, -1)
                    true
                },
                CustomAccessibilityAction(moveDown) {
                    actions.onShiftSeat(player.id, 1)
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
            PlayerAvatar(name = player.name, colorIndex = index)
            Text(text = player.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { actions.onUnseat(player.id) }) {
                Icon(
                    painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.new_game_remove_player, player.name),
                )
            }
            dragHandle()
        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayersFooter(state: NewGameUiState, actions: NewGameActions) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val count = state.seated.size
        if (state.playerCountValid) {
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
            state.availablePlayers.forEach { player ->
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

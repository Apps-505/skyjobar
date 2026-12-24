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
import com.leclaude.skyjobar.feature.seats.PlayersFooter
import com.leclaude.skyjobar.feature.seats.PlayersIntro
import com.leclaude.skyjobar.feature.seats.SeatActions
import com.leclaude.skyjobar.feature.seats.SeatItem
import com.leclaude.skyjobar.feature.seats.rememberSeatReorderState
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
            seats = SeatActions(
                onSeat = viewModel::seat,
                onUnseat = viewModel::unseat,
                onMove = viewModel::moveSeat,
                onShift = viewModel::shiftSeat,
                onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
                onAddNewPlayer = { name, icon -> viewModel.addNewPlayer(name, icon) },
            ),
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
    val reorderState = rememberSeatReorderState(listState, actions.seats)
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
            item(key = "playersTitle") { PlayersIntro(stringResource(Res.string.new_game_players_hint)) }
            items(state.seated, key = { it.id.value }) { player ->
                val index = state.seated.indexOf(player)
                SeatItem(reorderState, player, index, colorIndex = index, actions.seats)
            }
            item(key = "playersFooter") {
                PlayersFooter(state.seated.size, state.playerCountValid, state.availablePlayers, actions.seats)
            }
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
            onConfirm = actions.seats.onAddNewPlayer,
            onDismiss = { actions.seats.onShowNewPlayerDialog(false) },
        )
    }
}

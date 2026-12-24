package com.leclaude.skyjobar.feature.editgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.EditError
import com.leclaude.skyjobar.feature.newgame.EndSection
import com.leclaude.skyjobar.feature.newgame.NewPlayerDialog
import com.leclaude.skyjobar.feature.newgame.VariantsSection
import com.leclaude.skyjobar.feature.seats.PlayersFooter
import com.leclaude.skyjobar.feature.seats.PlayersIntro
import com.leclaude.skyjobar.feature.seats.SeatActions
import com.leclaude.skyjobar.feature.seats.SeatItem
import com.leclaude.skyjobar.feature.seats.rememberSeatReorderState
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.edit_game
import com.leclaude.skyjobar.resources.edit_game_arrival
import com.leclaude.skyjobar.resources.edit_game_arrival_error
import com.leclaude.skyjobar.resources.edit_game_arrival_label
import com.leclaude.skyjobar.resources.edit_game_from_round
import com.leclaude.skyjobar.resources.edit_game_limit_min
import com.leclaude.skyjobar.resources.edit_game_players_hint
import com.leclaude.skyjobar.resources.edit_game_rounds_min
import com.leclaude.skyjobar.resources.edit_game_save
import com.leclaude.skyjobar.resources.edit_game_survival_hint
import com.leclaude.skyjobar.resources.game_eliminated
import com.leclaude.skyjobar.ui.components.MainButton
import com.leclaude.skyjobar.ui.components.ScreenHeader
import com.leclaude.skyjobar.ui.format.score
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableLazyListState

@Composable
fun EditGameRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: EditGameViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    EditGameScreen(
        state = state,
        actions = EditGameActions(
            onBack = onBack,
            seats = SeatActions(
                onSeat = viewModel::seat,
                onUnseat = viewModel::unseat,
                onMove = viewModel::moveSeat,
                onShift = viewModel::shiftSeat,
                onShowNewPlayerDialog = viewModel::showNewPlayerDialog,
                onAddNewPlayer = { name, icon -> viewModel.addNewPlayer(name, icon) },
            ),
            onArrival = viewModel::setArrival,
            onSettings = viewModel::setSettings,
            onSave = viewModel::save,
        ),
        modifier = modifier,
    )
}

/** Modification d'une partie en cours, valable à partir de la prochaine manche. */
@Composable
fun EditGameScreen(state: EditGameUiState, actions: EditGameActions, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val reorderState = rememberSeatReorderState(listState, actions.seats)
    val edit = state.edit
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
            modifier = Modifier.imePadding(),
        ) {
            item(key = "header") {
                ScreenHeader(
                    title = stringResource(Res.string.edit_game),
                    subtitle = edit?.let { stringResource(Res.string.edit_game_from_round, it.nextRound) },
                    onBack = actions.onBack,
                )
            }
            if (edit == null) return@LazyColumn
            editItems(edit, reorderState, actions)
            item(key = "save") {
                MainButton(
                    stringResource(Res.string.edit_game_save),
                    onClick = actions.onSave,
                    enabled = edit.canSave && !state.saving,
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

private fun LazyListScope.editItems(
    edit: EditGameUi,
    reorderState: ReorderableLazyListState,
    actions: EditGameActions,
) {
    item(key = "playersTitle") {
        PlayersIntro(stringResource(Res.string.edit_game_players_hint, score(edit.defaultArrival)))
    }
    items(edit.seats, key = { it.player.id.value }) { seat ->
        SeatItem(reorderState, seat.player, edit.seats.indexOf(seat), seat.colorIndex, actions.seats) {
            seat.eliminatedAt?.let {
                Text(
                    text = stringResource(Res.string.game_eliminated, it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
                )
            }
            seat.arrival?.let { ArrivalField(seat.player, it, actions.onArrival) }
        }
    }
    item(key = "playersFooter") {
        PlayersFooter(edit.seats.size, EditError.PlayerCount !in edit.errors, edit.available, actions.seats)
    }
    item(key = "end") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EndSection(edit.settings.end, onEnd = { actions.onSettings(edit.settings.copy(end = it)) })
            edit.errors.forEach { error -> EndError(error) }
            if (edit.seats.any { it.eliminatedAt != null }) {
                Text(
                    text = stringResource(Res.string.edit_game_survival_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    item(key = "variants") {
        VariantsSection(edit.settings, onVariants = { actions.onSettings(edit.settings.copy(variants = it)) })
    }
}

/** Fin de partie déjà atteinte : ce qu'il faut au minimum. */
@Composable
private fun EndError(error: EditError) {
    val text = when (error) {
        is EditError.LimitTooLow -> stringResource(Res.string.edit_game_limit_min, error.minimum)

        is EditError.TooFewRounds -> pluralStringResource(
            Res.plurals.edit_game_rounds_min,
            error.minimum,
            error.minimum,
        )

        EditError.PlayerCount, EditError.Arrivals -> return
    }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

/** Score de départ d'un joueur qui arrive ou revient. */
@Composable
private fun ArrivalField(player: Player, arrival: ArrivalUi, onArrival: (PlayerId, String) -> Unit) {
    val description = stringResource(Res.string.edit_game_arrival_label, player.name)
    OutlinedTextField(
        value = arrival.text,
        onValueChange = { onArrival(player.id, it) },
        label = { Text(stringResource(Res.string.edit_game_arrival)) },
        isError = !arrival.valid,
        supportingText = if (arrival.valid) {
            null
        } else {
            { Text(stringResource(Res.string.edit_game_arrival_error)) }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .semantics { contentDescription = description },
    )
}

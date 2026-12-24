package com.leclaude.skyjobar.feature.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.feature.rules.RulesDialog
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.action_delete
import com.leclaude.skyjobar.resources.action_finish
import com.leclaude.skyjobar.resources.game_enter_round
import com.leclaude.skyjobar.resources.game_finish_confirm_text
import com.leclaude.skyjobar.resources.game_finish_confirm_title
import com.leclaude.skyjobar.resources.game_finish_now
import com.leclaude.skyjobar.resources.game_finished
import com.leclaude.skyjobar.resources.game_title
import com.leclaude.skyjobar.resources.game_undo
import com.leclaude.skyjobar.resources.game_undo_confirm_text
import com.leclaude.skyjobar.resources.game_who_starts
import com.leclaude.skyjobar.resources.home_winners
import com.leclaude.skyjobar.resources.ic_rules
import com.leclaude.skyjobar.resources.ic_undo
import com.leclaude.skyjobar.resources.rounds_played
import com.leclaude.skyjobar.resources.rules_title
import com.leclaude.skyjobar.ui.components.ConfirmDialog
import com.leclaude.skyjobar.ui.components.MainButton
import com.leclaude.skyjobar.ui.components.ScreenHeader
import com.leclaude.skyjobar.ui.format.Dates
import com.leclaude.skyjobar.ui.format.endLabel
import com.leclaude.skyjobar.ui.format.rememberDateNames
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GameRoute(
    onBack: () -> Unit,
    onNextRound: () -> Unit,
    onCorrectLastRound: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GameViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GameScreen(
        state = state,
        actions = GameActions(
            onBack = onBack,
            onNextRound = onNextRound,
            onCorrectLastRound = onCorrectLastRound,
            onDeleteLastRound = viewModel::deleteLastRound,
            onKitUsed = viewModel::setKitUsed,
            onFinish = viewModel::finishGame,
        ),
        modifier = modifier,
    )
}

/** Fenêtre ouverte par-dessus la partie. */
private enum class GameDialog { FINISH, UNDO, RULES }

/** Partie : classement, kits, progression, manches, manche suivante ou fin de partie. */
@Composable
fun GameScreen(state: GameUiState, actions: GameActions, modifier: Modifier = Modifier) {
    var dialog by rememberSaveable { mutableStateOf<GameDialog?>(null) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val game = state.game
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (game == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                GameHeader(
                    game = game,
                    onBack = actions.onBack,
                    onRules = { dialog = GameDialog.RULES },
                    onUndo = { dialog = GameDialog.UNDO },
                )
            }
            if (game.finished) item(key = "finished") { FinishedBanner(game.winners) }
            item(key = "ranking") { RankingCard(game.ranking) }
            if (game.kits.isNotEmpty()) item(key = "kits") { KitsCard(game.kits, actions.onKitUsed) }
            if (!game.finished) {
                item(key = "next") {
                    NextRound(
                        game = game,
                        onNextRound = actions.onNextRound,
                        onFinish = { dialog = GameDialog.FINISH },
                    )
                }
            }
            if (game.rounds.isNotEmpty()) {
                item(key = "chart") { ProgressCard(game, selected = selected, onSelect = { selected = it }) }
                item(key = "rounds") { RoundsCard(game, onCorrect = actions.onCorrectLastRound) }
            }
        }
    }
    if (game != null) GameDialogs(dialog, game, actions, onDismiss = { dialog = null })
}

@Composable
private fun GameDialogs(dialog: GameDialog?, game: GameUi, actions: GameActions, onDismiss: () -> Unit) {
    when (dialog) {
        GameDialog.FINISH -> ConfirmDialog(
            title = stringResource(Res.string.game_finish_confirm_title),
            text = stringResource(Res.string.game_finish_confirm_text),
            confirm = stringResource(Res.string.action_finish),
            onConfirm = {
                onDismiss()
                actions.onFinish()
            },
            onDismiss = onDismiss,
        )

        GameDialog.UNDO -> ConfirmDialog(
            title = stringResource(Res.string.game_undo),
            text = stringResource(Res.string.game_undo_confirm_text, game.rounds.size),
            confirm = stringResource(Res.string.action_delete),
            onConfirm = {
                onDismiss()
                actions.onDeleteLastRound()
            },
            onDismiss = onDismiss,
        )

        GameDialog.RULES -> RulesDialog(game.settings, onDismiss)

        null -> Unit
    }
}

@Composable
private fun GameHeader(game: GameUi, onBack: () -> Unit, onRules: () -> Unit, onUndo: () -> Unit) {
    ScreenHeader(
        title = stringResource(Res.string.game_title, Dates.dayMonth(game.createdAt, rememberDateNames())),
        subtitle = pluralStringResource(Res.plurals.rounds_played, game.rounds.size, game.rounds.size) +
            " · " + endLabel(game.settings.end),
        onBack = onBack,
    ) {
        IconButton(onClick = onRules) {
            Icon(painterResource(Res.drawable.ic_rules), contentDescription = stringResource(Res.string.rules_title))
        }
        if (game.rounds.isNotEmpty()) {
            IconButton(onClick = onUndo) {
                Icon(painterResource(Res.drawable.ic_undo), contentDescription = stringResource(Res.string.game_undo))
            }
        }
    }
}

@Composable
private fun FinishedBanner(winners: List<String>) {
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.game_finished), style = MaterialTheme.typography.labelLarge)
            Text(
                text = pluralStringResource(Res.plurals.home_winners, winners.size, winners.joinToString(", ")),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

/** Manche suivante, avec le rappel de qui commence, et arrêt de la partie. */
@Composable
private fun NextRound(game: GameUi, onNextRound: () -> Unit, onFinish: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(Res.string.game_who_starts),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        MainButton(stringResource(Res.string.game_enter_round, game.nextRound), onNextRound)
        if (game.rounds.isNotEmpty()) {
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(Res.string.game_finish_now))
            }
        }
    }
}

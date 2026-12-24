package com.leclaude.skyjobar.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.data.settings.ThemeMode
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.app_name
import com.leclaude.skyjobar.resources.backup_share
import com.leclaude.skyjobar.resources.home_current_game
import com.leclaude.skyjobar.resources.home_finished_early
import com.leclaude.skyjobar.resources.home_new_game
import com.leclaude.skyjobar.resources.home_no_games
import com.leclaude.skyjobar.resources.home_recent_games
import com.leclaude.skyjobar.resources.home_resume
import com.leclaude.skyjobar.resources.home_winners
import com.leclaude.skyjobar.resources.ic_add
import com.leclaude.skyjobar.resources.players_count
import com.leclaude.skyjobar.resources.rounds_count
import com.leclaude.skyjobar.resources.rounds_played
import com.leclaude.skyjobar.ui.components.MainButton
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.components.SectionTitle
import com.leclaude.skyjobar.ui.components.playerColor
import com.leclaude.skyjobar.ui.format.Dates
import com.leclaude.skyjobar.ui.format.endLabel
import com.leclaude.skyjobar.ui.format.rememberDateNames
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeRoute(
    onNewGame: () -> Unit,
    onOpenGame: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
    backupViewModel: BackupViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backup by backupViewModel.uiState.collectAsStateWithLifecycle()
    val launchers = rememberBackupLaunchers(
        onExportTarget = backupViewModel::exportTo,
        onImportSource = backupViewModel::importFrom,
        onAutoTarget = backupViewModel::setAutoTarget,
    )
    val shareTitle = stringResource(Res.string.backup_share)
    LaunchedEffect(backup.shareUri) {
        backup.shareUri?.let { uri ->
            launchers.share(uri, shareTitle)
            backupViewModel.onShared()
        }
    }
    HomeScreen(
        state = state,
        onNewGame = onNewGame,
        onThemeMode = viewModel::setThemeMode,
        onOpenGame = onOpenGame,
        modifier = modifier,
        backup = backup,
        backupActions = BackupActions(
            onExportToFolder = { launchers.exportTo(backupViewModel.suggestedFileName()) },
            onShare = backupViewModel::share,
            onImport = launchers.import,
            onSnooze = backupViewModel::snoozeReminder,
            onConfirmImport = backupViewModel::confirmImport,
            onDismissImport = backupViewModel::dismissImport,
            onMessageShown = backupViewModel::messageShown,
            onChooseAutoFile = { launchers.chooseAutoTarget(backupViewModel.suggestedFileName()) },
            onEnablePropose = backupViewModel::enableProposeBackup,
            onInstall = backupViewModel::install,
            onStartWithout = backupViewModel::startWithoutRestore,
            onStorageWarningSeen = backupViewModel::storageWarningSeen,
        ),
    )
}

/** Accueil : partie en cours, nouvelle partie, dernières parties terminées. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onNewGame: () -> Unit = {},
    onThemeMode: (ThemeMode) -> Unit = {},
    onOpenGame: (Long) -> Unit = {},
    backup: BackupUiState = BackupUiState(),
    backupActions: BackupActions = BackupActions(),
) {
    val snackbar = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<HomeDialog?>(null) }
    backup.message?.let { message ->
        val text = backupMessageText(message)
        LaunchedEffect(message) {
            snackbar.showSnackbar(text)
            backupActions.onMessageShown()
        }
    }
    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbar) }) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    HomeMenu(state.themeMode, onThemeMode, backup, backupActions, onDialog = { dialog = it })
                }
            }
            homeNotices(backup, backupActions)
            state.currentGame?.let { game ->
                item(key = "current") { CurrentGameCard(game, onOpen = { onOpenGame(game.gameId) }) }
            }
            item(key = "new") {
                MainButton(stringResource(Res.string.home_new_game), onNewGame, icon = Res.drawable.ic_add)
            }
            item(key = "recentTitle") { SectionTitle(stringResource(Res.string.home_recent_games)) }
            if (state.recentGames.isEmpty() && !state.loading) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.home_no_games),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.recentGames, key = { it.gameId }) { RecentGameRow(it, onOpen = { onOpenGame(it.gameId) }) }
        }
    }
    backup.importRequest?.let { ImportDialog(it, backupActions) }
    HomeDialogs(dialog, onDismiss = { dialog = null })
}

@Composable
private fun CurrentGameCard(game: CurrentGameUi, onOpen: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(
                    text = stringResource(Res.string.home_current_game),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = pluralStringResource(Res.plurals.rounds_played, game.roundsPlayed, game.roundsPlayed) +
                        " · " + endLabel(game.end),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            game.ranking.forEach { row -> RankingRow(row) }
            Button(
                onClick = onOpen,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(stringResource(Res.string.home_resume), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RankingRow(row: RankingRowUi) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = "${row.place}.", style = ScoreTextStyle, modifier = Modifier.width(24.dp))
        PlayerAvatar(name = row.name, colorIndex = row.colorIndex, size = 24.dp)
        Text(text = row.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        LinearProgressIndicator(
            progress = { row.progress },
            modifier = Modifier.width(80.dp),
            color = playerColor(row.colorIndex),
            trackColor = MaterialTheme.colorScheme.surface,
        )
        Text(
            text = score(row.total),
            style = ScoreTextStyle.copy(fontSize = 18.sp),
            textAlign = TextAlign.End,
            modifier = Modifier.width(48.dp),
        )
    }
}

@Composable
private fun RecentGameRow(game: RecentGameUi, onOpen: () -> Unit) {
    val date = Dates.dayMonth(game.finishedAt, rememberDateNames())
    val details = buildList {
        add(pluralStringResource(Res.plurals.players_count, game.playerCount, game.playerCount))
        add(pluralStringResource(Res.plurals.rounds_count, game.roundsPlayed, game.roundsPlayed))
        if (game.finishedEarly) add(stringResource(Res.string.home_finished_early))
    }.joinToString(" · ")
    Card(shape = RoundedCornerShape(14.dp), onClick = onOpen) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlayerAvatar(name = game.winners.firstOrNull().orEmpty(), colorIndex = 0, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(
                        Res.plurals.home_winners,
                        game.winners.size,
                        game.winners.joinToString(", "),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

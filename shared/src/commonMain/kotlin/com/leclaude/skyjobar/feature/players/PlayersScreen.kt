package com.leclaude.skyjobar.feature.players

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.games_count
import com.leclaude.skyjobar.resources.players_empty
import com.leclaude.skyjobar.resources.players_title
import com.leclaude.skyjobar.resources.wins_count
import com.leclaude.skyjobar.ui.icons.EditableAvatar
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlayersRoute(
    onOpenPlayer: (PlayerId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayersViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PlayersScreen(state = state, onOpenPlayer = onOpenPlayer, onIconChange = viewModel::setIcon, modifier = modifier)
}

/** Joueurs connus : parties jouées et victoires ; un joueur ouvre ses statistiques, son icône se change au toucher. */
@Composable
fun PlayersScreen(
    state: PlayersUiState,
    onOpenPlayer: (PlayerId) -> Unit,
    modifier: Modifier = Modifier,
    onIconChange: (PlayerId, String) -> Unit = { _, _ -> },
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(Res.string.players_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (state.players.isEmpty() && !state.loading) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.players_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.players, key = { it.id.value }) { player ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenPlayer(player.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        EditableAvatar(player.name, player.colorIndex, size = 40.dp) { onIconChange(player.id, it) }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(player.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text =
                                    pluralStringResource(
                                        Res.plurals.games_count,
                                        player.gamesPlayed,
                                        player.gamesPlayed,
                                    ) +
                                        " · " + pluralStringResource(Res.plurals.wins_count, player.wins, player.wins),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

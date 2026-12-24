package com.leclaude.skyjobar.feature.round

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.domain.model.Adjustment
import com.leclaude.skyjobar.domain.model.Closing
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.entry_close_failed
import com.leclaude.skyjobar.resources.entry_closed
import com.leclaude.skyjobar.resources.entry_closer
import com.leclaude.skyjobar.resources.entry_doubled
import com.leclaude.skyjobar.resources.entry_edit_title
import com.leclaude.skyjobar.resources.entry_eliminated
import com.leclaude.skyjobar.resources.entry_impossible
import com.leclaude.skyjobar.resources.entry_incomplete
import com.leclaude.skyjobar.resources.entry_milestone
import com.leclaude.skyjobar.resources.entry_scores
import com.leclaude.skyjobar.resources.entry_scores_hint
import com.leclaude.skyjobar.resources.entry_title
import com.leclaude.skyjobar.resources.entry_toggle_sign
import com.leclaude.skyjobar.resources.entry_validate
import com.leclaude.skyjobar.resources.variant_closing_bonus
import com.leclaude.skyjobar.resources.variant_rescue
import com.leclaude.skyjobar.resources.variant_rescue_kit
import com.leclaude.skyjobar.ui.components.MainButton
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.components.ScreenHeader
import com.leclaude.skyjobar.ui.format.score
import com.leclaude.skyjobar.ui.format.signed
import com.leclaude.skyjobar.ui.theme.ScoreTextStyle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RoundEntryRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoundEntryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.entry?.saved) {
        if (state.entry?.saved == true) onSaved()
    }
    RoundEntryScreen(
        state = state,
        actions = RoundEntryActions(
            onBack = onBack,
            onCloser = viewModel::setCloser,
            onScore = viewModel::setScore,
            onToggleSign = viewModel::toggleSign,
            onSave = viewModel::save,
        ),
        modifier = modifier,
    )
}

/** Saisie d'une manche : qui a fermé, le score de chacun, le résultat calculé et la validation. */
@Composable
fun RoundEntryScreen(state: RoundEntryUiState, actions: RoundEntryActions, modifier: Modifier = Modifier) {
    val entry = state.entry
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        if (entry == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.imePadding(),
        ) {
            item(key = "header") {
                val title = if (entry.correcting) Res.string.entry_edit_title else Res.string.entry_title
                ScreenHeader(stringResource(title, entry.roundNumber), onBack = actions.onBack)
            }
            item(key = "closer") { CloserCard(entry, actions.onCloser) }
            item(key = "scores") { ScoresCard(entry, actions) }
            item(key = "save") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entry.evaluation.input == null) {
                        Text(
                            text = stringResource(Res.string.entry_incomplete),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MainButton(
                        label = stringResource(Res.string.entry_validate),
                        onClick = actions.onSave,
                        enabled = entry.evaluation.input != null && !entry.saving,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloserCard(entry: RoundEntryUi, onCloser: (PlayerId) -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.entry_closer), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                entry.seats.forEach { seat ->
                    FilterChip(
                        selected = seat.id == entry.form.closer,
                        onClick = { onCloser(seat.id) },
                        label = { Text(seat.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoresCard(entry: RoundEntryUi, actions: RoundEntryActions) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(stringResource(Res.string.entry_scores), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(Res.string.entry_scores_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.seats.forEach { seat -> ScoreLine(entry, seat, actions) }
        }
    }
}

@Composable
private fun ScoreLine(entry: RoundEntryUi, seat: SeatUi, actions: RoundEntryActions) {
    val impossible = seat.id in entry.evaluation.impossible
    val preview = entry.evaluation.previews[seat.id]
    val isLast = seat == entry.seats.last()
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlayerAvatar(seat.name, seat.colorIndex)
        Column(modifier = Modifier.weight(1f)) {
            Text(seat.name, style = MaterialTheme.typography.titleSmall)
            val note = if (impossible) stringResource(Res.string.entry_impossible) else preview?.let { note(it) }
            note?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (impossible) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        }
        val sign = stringResource(Res.string.entry_toggle_sign, seat.name)
        TextButton(
            onClick = { actions.onToggleSign(seat.id) },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .size(48.dp)
                .clearAndSetSemantics {
                    contentDescription = sign
                    role = Role.Button
                    onClick {
                        actions.onToggleSign(seat.id)
                        true
                    }
                },
        ) { Text("±", style = MaterialTheme.typography.titleMedium) }
        OutlinedTextField(
            value = entry.form.scores[seat.id].orEmpty(),
            onValueChange = { actions.onScore(seat.id, it) },
            singleLine = true,
            isError = impossible,
            textStyle = ScoreTextStyle.copy(fontSize = 18.sp, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
            ),
            modifier = Modifier
                .width(FIELD_WIDTH.dp)
                .semantics { contentDescription = seat.name },
        )
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(RESULT_WIDTH.dp)) {
            if (preview != null) {
                Text(signed(preview.result.score), style = ScoreTextStyle.copy(fontSize = 17.sp))
                Text(
                    text = "= " + score(preview.result.totalAfter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Ce qui arrive au joueur : fermeture, correction du total, élimination, kit. */
@Composable
private fun note(preview: PlayerPreview): String? {
    val result = preview.result
    return listOfNotNull(
        when (result.closing) {
            Closing.NONE -> null

            Closing.SUCCESS ->
                if (result.score != result.cards) Res.string.variant_closing_bonus else Res.string.entry_closed

            Closing.FAILURE ->
                if (result.score != result.cards) Res.string.entry_doubled else Res.string.entry_close_failed
        },
        when (result.adjustment) {
            Adjustment.NONE -> null
            Adjustment.RESCUE -> Res.string.variant_rescue
            Adjustment.MILESTONE -> Res.string.entry_milestone
        },
        Res.string.entry_eliminated.takeIf { result.eliminated },
        Res.string.variant_rescue_kit.takeIf { preview.getsKit },
    ).map { stringResource(it) }.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private const val FIELD_WIDTH = 72
private const val RESULT_WIDTH = 52

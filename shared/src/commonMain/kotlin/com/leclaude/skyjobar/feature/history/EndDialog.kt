package com.leclaude.skyjobar.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.feature.newgame.EndChoices
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.action_cancel
import com.leclaude.skyjobar.resources.end_duplicate_title
import com.leclaude.skyjobar.resources.end_limit_minimum
import com.leclaude.skyjobar.resources.end_more_rounds
import com.leclaude.skyjobar.resources.end_resume_title
import com.leclaude.skyjobar.resources.end_rounds_played
import com.leclaude.skyjobar.resources.end_rounds_total
import com.leclaude.skyjobar.resources.end_step
import com.leclaude.skyjobar.resources.history_duplicate
import com.leclaude.skyjobar.resources.history_resume
import com.leclaude.skyjobar.resources.new_game_limit_points
import com.leclaude.skyjobar.resources.option_other
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Choix de la nouvelle fin de partie pour reprendre ou dupliquer : limite, nombre de manches, ou les deux. */
@Composable
fun EndDialog(request: EndRequest, onConfirm: (GameEnd) -> Unit, onDismiss: () -> Unit) {
    val limit = rememberStepState(request, request.limits, EndChoices::parseLimit)
    val rounds = rememberStepState(request, request.rounds, EndChoices::parseRounds)
    val end = request.newEnd(limit?.value, rounds?.value)
    val resume = request.action == EndAction.RESUME
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (resume) Res.string.end_resume_title else Res.string.end_duplicate_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                limit?.let {
                    val hint = stringResource(Res.string.end_limit_minimum, it.choices.minimum)
                    StepSection(it, hint, label = stringResource(Res.string.new_game_limit_points)) { choice ->
                        stringResource(Res.string.end_step, choice.value, choice.step)
                    }
                }
                rounds?.let {
                    val played = it.choices.current
                    val hint = pluralStringResource(Res.plurals.end_rounds_played, played, played)
                    StepSection(it, hint, label = stringResource(Res.string.end_rounds_total)) { choice ->
                        pluralStringResource(Res.plurals.end_more_rounds, choice.step, choice.step, choice.value)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { end?.let(onConfirm) }, enabled = end != null) {
                Text(stringResource(if (resume) Res.string.history_resume else Res.string.history_duplicate))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Choix en cours : une valeur proposée, ou une valeur tapée ([selected] null). */
@Stable
private class StepState(
    val choices: StepChoices,
    selected: MutableState<Int?>,
    typed: MutableState<String>,
    private val parse: (String) -> Int?,
) {
    var selected by selected
    var typed by typed

    val value: Int? get() = selected ?: parse(typed)?.takeIf { it >= choices.minimum }
}

@Composable
private fun rememberStepState(request: EndRequest, choices: StepChoices?, parse: (String) -> Int?): StepState? {
    val selected = rememberSaveable(request) { mutableStateOf(choices?.default) }
    val typed = rememberSaveable(request) { mutableStateOf("") }
    return choices?.let { StepState(it, selected, typed, parse) }
}

@Composable
private fun StepSection(
    state: StepState,
    hint: String,
    label: String,
    choiceLabel: @Composable (StepChoices.Choice) -> String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.selectableGroup()) {
        Text(text = hint, style = MaterialTheme.typography.bodyMedium)
        state.choices.choices.forEach { choice ->
            ChoiceLine(choiceLabel(choice), selected = state.selected == choice.value, enabled = choice.valid) {
                state.selected = choice.value
            }
        }
        ChoiceLine(stringResource(Res.string.option_other), selected = state.selected == null, enabled = true) {
            state.selected = null
        }
        if (state.selected == null) {
            OutlinedTextField(
                value = state.typed,
                onValueChange = { state.typed = it },
                label = { Text(label) },
                isError = state.typed.isNotEmpty() && state.value == null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ChoiceLine(label: String, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

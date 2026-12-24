package com.leclaude.skyjobar.feature.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.feature.home.rememberBackupLaunchers
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.backup_exported
import com.leclaude.skyjobar.resources.backup_later
import com.leclaude.skyjobar.resources.end_choose_action
import com.leclaude.skyjobar.resources.end_choose_text
import com.leclaude.skyjobar.resources.end_choose_title
import com.leclaude.skyjobar.resources.end_failed_action
import com.leclaude.skyjobar.resources.end_failed_text
import com.leclaude.skyjobar.resources.end_failed_title
import com.leclaude.skyjobar.resources.end_permission_action
import com.leclaude.skyjobar.resources.end_permission_text
import com.leclaude.skyjobar.resources.end_permission_title
import com.leclaude.skyjobar.resources.end_propose_never
import com.leclaude.skyjobar.resources.end_propose_save
import com.leclaude.skyjobar.resources.end_propose_text
import com.leclaude.skyjobar.resources.end_propose_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Sauvegarde de fin de partie, présente sur tous les écrans : fenêtres (choix du fichier, autorisation, échec,
 * proposition) et confirmation brève dans [snackbar].
 */
@Composable
fun EndOfGameBackupHost(snackbar: SnackbarHostState, viewModel: EndOfGameBackupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launchers =
        rememberBackupLaunchers(onExportTarget = {}, onImportSource = {}, onAutoTarget = viewModel::onAutoTarget)
    val savedText = stringResource(Res.string.backup_exported)
    LaunchedEffect(state.saved) {
        if (state.saved) {
            viewModel.savedShown()
            snackbar.showSnackbar(savedText)
        }
    }
    EndOfGamePromptDialog(
        prompt = state.prompt,
        onChooseFile = { launchers.chooseAutoTarget(viewModel.suggestedFileName()) },
        onAllow = { launchers.requestAutoPermission(viewModel::onPermission) },
        onSave = viewModel::saveProposed,
        onDismiss = viewModel::dismiss,
    )
}

/** Fenêtre de la sauvegarde de fin de partie ; rien si [prompt] est null. */
@Composable
fun EndOfGamePromptDialog(
    prompt: EndOfGamePrompt?,
    onChooseFile: () -> Unit = {},
    onAllow: () -> Unit = {},
    onSave: (stopProposing: Boolean) -> Unit = {},
    onDismiss: (stopProposing: Boolean) -> Unit = {},
) {
    when (prompt) {
        null -> Unit

        EndOfGamePrompt.CHOOSE_FILE -> SimplePrompt(
            Texts(Res.string.end_choose_title, Res.string.end_choose_text, Res.string.end_choose_action),
            onConfirm = onChooseFile,
            onDismiss = { onDismiss(false) },
        )

        EndOfGamePrompt.PERMISSION -> SimplePrompt(
            Texts(Res.string.end_permission_title, Res.string.end_permission_text, Res.string.end_permission_action),
            onConfirm = onAllow,
            onDismiss = { onDismiss(false) },
        )

        EndOfGamePrompt.FAILED -> SimplePrompt(
            Texts(Res.string.end_failed_title, Res.string.end_failed_text, Res.string.end_failed_action),
            onConfirm = onChooseFile,
            onDismiss = { onDismiss(false) },
        )

        EndOfGamePrompt.PROPOSE -> ProposePrompt(onSave, onDismiss)
    }
}

private data class Texts(val title: StringResource, val text: StringResource, val action: StringResource)

@Composable
private fun SimplePrompt(texts: Texts, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(texts.title)) },
        text = { Text(stringResource(texts.text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(texts.action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.backup_later)) } },
    )
}

@Composable
private fun ProposePrompt(onSave: (Boolean) -> Unit, onDismiss: (Boolean) -> Unit) {
    var stop by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { onDismiss(false) },
        title = { Text(stringResource(Res.string.end_propose_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.end_propose_text))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = stop, role = Role.Checkbox, onValueChange = { stop = it }),
                ) {
                    Checkbox(checked = stop, onCheckedChange = null)
                    Text(
                        text = stringResource(Res.string.end_propose_never),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(stop) }) { Text(stringResource(Res.string.end_propose_save)) }
        },
        dismissButton = {
            TextButton(onClick = { onDismiss(stop) }) { Text(stringResource(Res.string.backup_later)) }
        },
    )
}

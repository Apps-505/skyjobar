package com.leclaude.skyjobar.feature.newgame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.action_add
import com.leclaude.skyjobar.resources.action_cancel
import com.leclaude.skyjobar.resources.icons_change
import com.leclaude.skyjobar.resources.new_game_name_blank
import com.leclaude.skyjobar.resources.new_game_name_taken
import com.leclaude.skyjobar.resources.new_game_new_player
import com.leclaude.skyjobar.resources.new_game_player_name
import com.leclaude.skyjobar.ui.components.PlayerAvatar
import com.leclaude.skyjobar.ui.icons.LocalPlayerIcons
import com.leclaude.skyjobar.ui.icons.PlayerIconPicker
import com.leclaude.skyjobar.ui.icons.PlayerIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Fenêtre de création d'un joueur ; le joueur créé est placé à la table. Une icône libre est tirée au hasard
 * à l'ouverture et peut être changée avant de valider.
 */
@Composable
fun NewPlayerDialog(
    error: NameError?,
    onConfirm: (name: String, icon: String) -> Unit,
    onDismiss: () -> Unit,
    initialIcon: String? = null,
) {
    var name by rememberSaveable { mutableStateOf("") }
    val usedIcons = LocalPlayerIcons.current.values
    // [initialIcon] : icône imposée (tests d'écran) ; sinon tirée au hasard parmi les libres.
    var icon by rememberSaveable { mutableStateOf(initialIcon ?: PlayerIcons.randomId(usedIcons)) }
    var picking by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.new_game_new_player)) },
        text = {
            NewPlayerFields(name, icon, error, onName = { name = it }, onPickIcon = { picking = true })
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, icon) }) { Text(stringResource(Res.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
    if (picking) {
        PlayerIconPicker(
            selected = icon,
            onPick = {
                icon = it
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

/** Contenu de la fenêtre : icône à changer et nom, avec l'erreur éventuelle. */
@Composable
fun NewPlayerFields(name: String, icon: String, error: NameError?, onName: (String) -> Unit, onPickIcon: () -> Unit) {
    val message = when (error) {
        null -> null
        NameError.Blank -> stringResource(Res.string.new_game_name_blank)
        is NameError.Taken -> stringResource(Res.string.new_game_name_taken, error.name)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val change = stringResource(Res.string.icons_change)
        IconButton(
            onClick = onPickIcon,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = change },
        ) {
            PlayerAvatar(name = name, colorIndex = 0, size = 52.dp, icon = icon)
        }
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            label = { Text(stringResource(Res.string.new_game_player_name)) },
            isError = message != null,
            supportingText = message?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
    }
}

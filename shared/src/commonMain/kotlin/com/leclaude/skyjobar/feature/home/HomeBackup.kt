package com.leclaude.skyjobar.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.data.backup.BackupError
import com.leclaude.skyjobar.data.backup.BackupReminder
import com.leclaude.skyjobar.data.backup.ImportMode
import com.leclaude.skyjobar.data.settings.ThemeMode
import com.leclaude.skyjobar.platform.BackupMode
import com.leclaude.skyjobar.platform.InstallOption
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.about
import com.leclaude.skyjobar.resources.action_cancel
import com.leclaude.skyjobar.resources.backup_auto_file
import com.leclaude.skyjobar.resources.backup_export
import com.leclaude.skyjobar.resources.backup_export_failed
import com.leclaude.skyjobar.resources.backup_export_folder
import com.leclaude.skyjobar.resources.backup_exported
import com.leclaude.skyjobar.resources.backup_import
import com.leclaude.skyjobar.resources.backup_import_choice
import com.leclaude.skyjobar.resources.backup_import_invalid
import com.leclaude.skyjobar.resources.backup_import_newer
import com.leclaude.skyjobar.resources.backup_import_not_backup
import com.leclaude.skyjobar.resources.backup_import_title
import com.leclaude.skyjobar.resources.backup_import_unreadable
import com.leclaude.skyjobar.resources.backup_imported
import com.leclaude.skyjobar.resources.backup_later
import com.leclaude.skyjobar.resources.backup_merge
import com.leclaude.skyjobar.resources.backup_propose_enable
import com.leclaude.skyjobar.resources.backup_reminder_days
import com.leclaude.skyjobar.resources.backup_reminder_never
import com.leclaude.skyjobar.resources.backup_reminder_text
import com.leclaude.skyjobar.resources.backup_replace
import com.leclaude.skyjobar.resources.backup_share
import com.leclaude.skyjobar.resources.backup_skipped
import com.leclaude.skyjobar.resources.home_menu
import com.leclaude.skyjobar.resources.ic_more
import com.leclaude.skyjobar.resources.install_app
import com.leclaude.skyjobar.resources.theme_dark
import com.leclaude.skyjobar.resources.theme_light
import com.leclaude.skyjobar.resources.theme_menu
import com.leclaude.skyjobar.resources.theme_system
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Menu ⋮ de l'accueil : thème, export (dossier ou partage), import, sauvegarde de fin de partie, installation,
 * À propos. [onDialog] ouvre la fenêtre À propos ou les instructions d'installation sur iPhone.
 */
@Composable
internal fun HomeMenu(
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    backup: BackupUiState,
    actions: BackupActions,
    onDialog: (HomeDialog) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    fun close(action: () -> Unit) {
        expanded = false
        action()
    }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(Res.drawable.ic_more), contentDescription = stringResource(Res.string.home_menu))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ThemeItems(theme) { mode -> close { onTheme(mode) } }
            HorizontalDivider()
            val busy = backup.busy
            MenuItem(Res.string.backup_export_folder, !busy) { close(actions.onExportToFolder) }
            MenuItem(Res.string.backup_share, !busy) { close(actions.onShare) }
            MenuItem(Res.string.backup_import, !busy) { close(actions.onImport) }
            when {
                backup.backupMode == BackupMode.AUTO ->
                    MenuItem(Res.string.backup_auto_file, !busy) { close(actions.onChooseAutoFile) }

                !backup.proposeBackup -> MenuItem(Res.string.backup_propose_enable) { close(actions.onEnablePropose) }
            }
            HorizontalDivider()
            when (backup.installOption) {
                InstallOption.PROMPT -> MenuItem(Res.string.install_app) { close(actions.onInstall) }

                InstallOption.IOS_INSTRUCTIONS -> MenuItem(Res.string.install_app) {
                    close { onDialog(HomeDialog.IOS_INSTALL) }
                }

                InstallOption.NONE -> Unit
            }
            MenuItem(Res.string.about) { close { onDialog(HomeDialog.ABOUT) } }
        }
    }
}

@Composable
private fun ThemeItems(theme: ThemeMode, onTheme: (ThemeMode) -> Unit) {
    Text(
        text = stringResource(Res.string.theme_menu),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
    listOf(
        ThemeMode.SYSTEM to Res.string.theme_system,
        ThemeMode.LIGHT to Res.string.theme_light,
        ThemeMode.DARK to Res.string.theme_dark,
    ).forEach { (mode, label) ->
        DropdownMenuItem(
            text = { Text(stringResource(label)) },
            leadingIcon = { RadioButton(selected = mode == theme, onClick = null) },
            onClick = { onTheme(mode) },
        )
    }
}

@Composable
private fun MenuItem(label: StringResource, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, enabled = enabled, onClick = onClick)
}

/** Bandeau de rappel : exporter maintenant, ou plus tard. */
@Composable
internal fun BackupBanner(reminder: BackupReminder.Reminder, busy: Boolean, actions: BackupActions) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = reminder.daysSinceExport?.let {
                    pluralStringResource(Res.plurals.backup_reminder_days, it, it)
                } ?: stringResource(Res.string.backup_reminder_never),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(stringResource(Res.string.backup_reminder_text), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = actions.onExportToFolder, enabled = !busy) {
                    Text(stringResource(Res.string.backup_export))
                }
                TextButton(onClick = actions.onSnooze) { Text(stringResource(Res.string.backup_later)) }
            }
        }
    }
}

/** Fichier valable et données déjà présentes : fusionner ou remplacer. */
@Composable
internal fun ImportDialog(request: ImportRequest, actions: BackupActions) {
    AlertDialog(
        onDismissRequest = actions.onDismissImport,
        title = { Text(pluralStringResource(Res.plurals.backup_import_title, request.games, request.games)) },
        text = { Text(stringResource(Res.string.backup_import_choice)) },
        confirmButton = {
            Row {
                TextButton(
                    onClick = { actions.onConfirmImport(ImportMode.REPLACE) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(Res.string.backup_replace)) }
                TextButton(onClick = { actions.onConfirmImport(ImportMode.MERGE) }) {
                    Text(stringResource(Res.string.backup_merge))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onDismissImport) { Text(stringResource(Res.string.action_cancel)) }
        },
    )
}

/** Texte du message de fin d'export ou d'import. */
@Composable
internal fun backupMessageText(message: BackupMessage): String = when (message) {
    BackupMessage.Exported -> stringResource(Res.string.backup_exported)

    BackupMessage.ExportFailed -> stringResource(Res.string.backup_export_failed)

    is BackupMessage.Imported -> {
        val result = message.result
        buildList {
            add(pluralStringResource(Res.plurals.backup_imported, result.gamesAdded, result.gamesAdded))
            if (result.gamesSkipped > 0) {
                add(pluralStringResource(Res.plurals.backup_skipped, result.gamesSkipped, result.gamesSkipped))
            }
        }.joinToString(" · ")
    }

    is BackupMessage.ImportFailed -> stringResource(
        when (message.error) {
            null -> Res.string.backup_import_unreadable
            BackupError.NOT_A_BACKUP -> Res.string.backup_import_not_backup
            BackupError.NEWER_VERSION -> Res.string.backup_import_newer
            BackupError.INVALID_CONTENT -> Res.string.backup_import_invalid
        },
    )
}

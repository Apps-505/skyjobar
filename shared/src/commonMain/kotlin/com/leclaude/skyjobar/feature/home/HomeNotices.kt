package com.leclaude.skyjobar.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.action_ok
import com.leclaude.skyjobar.resources.restore_action
import com.leclaude.skyjobar.resources.restore_skip
import com.leclaude.skyjobar.resources.restore_text
import com.leclaude.skyjobar.resources.restore_title
import com.leclaude.skyjobar.resources.storage_warning_text
import com.leclaude.skyjobar.resources.storage_warning_title
import org.jetbrains.compose.resources.stringResource

/** Messages en tête de l'accueil : restauration, stockage non protégé, rappel de sauvegarde. */
internal fun LazyListScope.homeNotices(backup: BackupUiState, actions: BackupActions) {
    if (backup.restoreOffer) {
        item(key = "restore") { RestoreCard(backup.busy, actions) }
    }
    if (backup.storageWarning) {
        item(key = "storage") { StorageWarningCard(actions.onStorageWarningSeen) }
    }
    backup.reminder?.let { reminder ->
        item(key = "backup") { BackupBanner(reminder, backup.busy, actions) }
    }
}

/** Application vide : restaurer une sauvegarde, ou commencer sans (la proposition ne revient plus). */
@Composable
internal fun RestoreCard(busy: Boolean, actions: BackupActions) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.restore_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(Res.string.restore_text), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = actions.onImport, enabled = !busy) { Text(stringResource(Res.string.restore_action)) }
                TextButton(onClick = actions.onStartWithout) { Text(stringResource(Res.string.restore_skip)) }
            }
        }
    }
}

/** Version web, stockage non protégé par le navigateur : message discret, affiché jusqu'à « OK ». */
@Composable
internal fun StorageWarningCard(onSeen: () -> Unit) {
    OutlinedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.storage_warning_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(Res.string.storage_warning_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onSeen) { Text(stringResource(Res.string.action_ok)) }
        }
    }
}

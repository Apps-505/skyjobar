package com.leclaude.skyjobar.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.update_available
import com.leclaude.skyjobar.resources.update_close
import com.leclaude.skyjobar.resources.update_reload
import org.jetbrains.compose.resources.stringResource

/** Bandeau « Nouvelle version disponible » de la version web : recharger maintenant, ou refermer. */
@Composable
fun UpdateBanner(onReload: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 16.dp, end = 4.dp),
        ) {
            Text(
                text = stringResource(Res.string.update_available),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onReload) { Text(stringResource(Res.string.update_reload)) }
            TextButton(onClick = onClose) { Text(stringResource(Res.string.update_close)) }
        }
    }
}

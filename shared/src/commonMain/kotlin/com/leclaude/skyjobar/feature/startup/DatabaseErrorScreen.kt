package com.leclaude.skyjobar.feature.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.leclaude.skyjobar.resources.Res
import com.leclaude.skyjobar.resources.database_error_help
import com.leclaude.skyjobar.resources.database_error_retry
import com.leclaude.skyjobar.resources.database_error_text
import com.leclaude.skyjobar.resources.database_error_title
import org.jetbrains.compose.resources.stringResource

/** La base ne s'ouvre pas (version web) : l'appli n'est pas affichée, car rien ne serait enregistré. */
@Composable
fun DatabaseErrorScreen(onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        ) {
            val textWidth = Modifier.widthIn(max = 480.dp)
            Text(
                text = stringResource(Res.string.database_error_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = textWidth,
            )
            Text(
                text = stringResource(Res.string.database_error_text),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = textWidth,
            )
            Text(
                text = stringResource(Res.string.database_error_help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = textWidth,
            )
            Button(onClick = onRetry) { Text(stringResource(Res.string.database_error_retry)) }
        }
    }
}

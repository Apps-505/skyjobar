package com.leclaude.skyjobar.feature.startup

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.leclaude.skyjobar.ui.theme.SkyjobarTheme
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Attente de la base avant le message d'erreur : au-delà du délai de SQLite lui-même (60 s, web/worker/worker.js). */
private val OpeningTimeout = 75.seconds

/**
 * Version web : affiche l'appli ([content]), ou [DatabaseErrorScreen] si la base ne s'ouvre pas ; sinon, l'appli
 * paraîtrait vide et ne garderait rien de ce qui est saisi.
 * [open] : une lecture quelconque de la base, qui l'ouvre ou échoue.
 */
@Composable
fun DatabaseGate(open: suspend () -> Unit, onRetry: () -> Unit, content: @Composable () -> Unit) {
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { failed = !databaseOpens(OpeningTimeout, open) }
    if (failed) {
        SkyjobarTheme(darkTheme = isSystemInDarkTheme()) { DatabaseErrorScreen(onRetry) }
    } else {
        content()
    }
}

/** Faux si [open] échoue, ou n'a pas répondu au bout de [timeout]. */
suspend fun databaseOpens(timeout: Duration, open: suspend () -> Unit): Boolean =
    withTimeoutOrNull(timeout) { runCatching { open() }.isSuccess } ?: false

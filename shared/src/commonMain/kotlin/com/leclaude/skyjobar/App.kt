package com.leclaude.skyjobar

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.leclaude.skyjobar.data.settings.ThemeMode
import com.leclaude.skyjobar.feature.backup.EndOfGameBackupHost
import com.leclaude.skyjobar.ui.icons.LocalPlayerIcons
import com.leclaude.skyjobar.ui.navigation.SkyjobarNavHost
import com.leclaude.skyjobar.ui.theme.SkyjobarTheme
import org.koin.compose.viewmodel.koinViewModel

/** Marge basse de la confirmation de sauvegarde, au-dessus de la barre d'onglets. */
private val SnackbarBottomOffset = 88.dp

/**
 * Racine de l'interface, commune à l'appli Android et à la future version web : thème choisi, navigation et
 * sauvegarde de fin de partie.
 * [onDarkTheme] : prévient la plateforme du thème affiché (couleur des icônes des barres du système).
 */
@Composable
fun App(onDarkTheme: (Boolean) -> Unit = {}) {
    val viewModel: MainViewModel = koinViewModel()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val playerIcons by viewModel.playerIcons.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    LaunchedEffect(darkTheme) { onDarkTheme(darkTheme) }
    SkyjobarTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalPlayerIcons provides playerIcons) {
            Box(Modifier.fillMaxSize()) {
                SkyjobarNavHost()
                EndOfGameBackupHost(snackbar)
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = SnackbarBottomOffset),
                )
            }
        }
    }
}

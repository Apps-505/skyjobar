package com.leclaude.skyjobar.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.bindToBrowserNavigation
import com.leclaude.skyjobar.App
import com.leclaude.skyjobar.data.db.SkyjobarDatabase
import com.leclaude.skyjobar.di.repositoryModule
import com.leclaude.skyjobar.di.viewModelModule
import com.leclaude.skyjobar.feature.startup.DatabaseGate
import kotlinx.browser.document
import kotlinx.browser.window
import org.koin.core.context.startKoin

/**
 * Point d'entrée de la version web : injection de dépendances, puis l'interface commune ([App]), ou un message si la
 * base ne s'ouvre pas ([DatabaseGate]) ; « Réessayer » recharge la page, seul moyen de relancer le worker de SQLite.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalBrowserHistoryApi::class)
fun main() {
    val koin = startKoin { modules(webDataModule, repositoryModule, viewModelModule) }.koin
    val body = document.body ?: return
    ComposeViewport(body) {
        DatabaseGate(
            open = { koin.get<SkyjobarDatabase>().settingsDao().get() },
            onRetry = { window.location.reload() },
        ) {
            // Boutons Précédent/Suivant du navigateur et adresse (#partie/12) reliés à la navigation de l'appli.
            App(onNavHostReady = { it.bindToBrowserNavigation() })
        }
    }
    document.getElementById("loading")?.remove()
}

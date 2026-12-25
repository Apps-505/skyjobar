package com.leclaude.skyjobar.screenshots

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.leclaude.skyjobar.data.backup.BackupContent
import com.leclaude.skyjobar.data.backup.BackupReminder
import com.leclaude.skyjobar.feature.backup.EndOfGamePrompt
import com.leclaude.skyjobar.feature.backup.EndOfGamePromptDialog
import com.leclaude.skyjobar.feature.home.AboutDialog
import com.leclaude.skyjobar.feature.home.BackupUiState
import com.leclaude.skyjobar.feature.home.HomeScreen
import com.leclaude.skyjobar.feature.home.HomeUiState
import com.leclaude.skyjobar.feature.home.ImportRequest
import com.leclaude.skyjobar.feature.home.IosInstallDialog
import com.leclaude.skyjobar.feature.startup.DatabaseErrorScreen
import com.leclaude.skyjobar.platform.InstallOption
import com.leclaude.skyjobar.testing.SampleGames
import com.leclaude.skyjobar.ui.components.UpdateBanner
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Messages et menu de l'accueil, sauvegarde de fin de partie, installation, mise à jour, À propos. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xxhdpi")
class BackupScreenshotTest : ScreenshotTest() {

    @Test
    fun restoreOfferAndStorageWarning() = capture("home_restore") {
        HomeScreen(
            HomeUiState(loading = false),
            backup = BackupUiState(restoreOffer = true, storageWarning = true),
        )
    }

    @Test
    fun reminder() = capture("home_backup_reminder") {
        HomeScreen(
            HomeUiState(loading = false),
            backup = BackupUiState(reminder = BackupReminder.Reminder(daysSinceExport = 34)),
        )
    }

    @Test
    fun importChoice() = capture("import_choice", screen = true) {
        HomeScreen(
            HomeUiState(loading = false),
            backup = BackupUiState(
                importRequest = ImportRequest(BackupContent(emptyList(), listOf(SampleGames.skyjobar()))),
            ),
        )
    }

    @Test
    fun menu() = capture(
        "home_menu",
        screen = true,
        prepare = { onNodeWithContentDescription("Menu").performClick() },
    ) { HomeScreen(HomeUiState(loading = false), backup = BackupUiState(installOption = InstallOption.PROMPT)) }

    @Test
    fun chooseAutomaticFile() = capture("end_backup_choose", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.CHOOSE_FILE)
    }

    @Test
    fun permission() = capture("end_backup_permission", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.PERMISSION)
    }

    @Test
    fun failed() = capture("end_backup_failed", screen = true, darkTheme = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.FAILED)
    }

    @Test
    fun propose() = capture("end_backup_propose", screen = true) {
        EndOfGamePromptDialog(EndOfGamePrompt.PROPOSE)
    }

    @Test
    fun about() = capture("about", screen = true) { AboutDialog(onDismiss = {}) }

    @Test
    fun iosInstall() = capture("install_ios", screen = true) { IosInstallDialog(onDismiss = {}) }

    @Test
    fun updateBanner() = capture("update_banner") { UpdateBanner(onReload = {}, onClose = {}) }

    @Test
    fun databaseError() = capture("database_error") { DatabaseErrorScreen(onRetry = {}) }
}

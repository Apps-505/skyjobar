package com.leclaude.skyjobar.feature.home

import androidx.compose.foundation.layout.size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.backup.BackupContent
import com.leclaude.skyjobar.data.backup.BackupError
import com.leclaude.skyjobar.data.backup.BackupException
import com.leclaude.skyjobar.data.backup.BackupFileException
import com.leclaude.skyjobar.data.backup.BackupFileStore
import com.leclaude.skyjobar.data.backup.BackupMapper
import com.leclaude.skyjobar.data.backup.BackupReminder
import com.leclaude.skyjobar.data.backup.BackupRepository
import com.leclaude.skyjobar.data.backup.ImportMode
import com.leclaude.skyjobar.data.backup.ImportResult
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.data.settings.SettingsRepository
import com.leclaude.skyjobar.platform.BackupMode
import com.leclaude.skyjobar.platform.InstallOption
import com.leclaude.skyjobar.platform.PlatformFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Message affiché après un export ou un import. */
sealed interface BackupMessage {
    data object Exported : BackupMessage

    data object ExportFailed : BackupMessage

    data class Imported(val result: ImportResult) : BackupMessage

    /** [error] : null si le fichier n'a pas pu être lu. */
    data class ImportFailed(val error: BackupError?) : BackupMessage
}

/** Fichier lu et vérifié, en attente du choix fusionner / remplacer. */
data class ImportRequest(val content: BackupContent) {
    val games: Int get() = content.games.size
    val players: Int get() = content.players.size
}

/**
 * État de la sauvegarde sur l'accueil.
 *
 * @property shareUri copie prête à partager : l'écran ouvre la feuille de partage, puis appelle `onShared`.
 * @property restoreOffer proposer de restaurer une sauvegarde (application vide, proposition jamais répondue).
 * @property storageWarning le navigateur refuse de protéger les données : « Pensez à sauvegarder » (une fois).
 * @property autoBackupSet fichier de la sauvegarde automatique choisi.
 * @property proposeBackup sauvegarde proposée en fin de partie (mode [BackupMode.PROPOSE]).
 */
data class BackupUiState(
    val reminder: BackupReminder.Reminder? = null,
    val busy: Boolean = false,
    val importRequest: ImportRequest? = null,
    val message: BackupMessage? = null,
    val shareUri: String? = null,
    val restoreOffer: Boolean = false,
    val storageWarning: Boolean = false,
    val backupMode: BackupMode = BackupMode.AUTO,
    val autoBackupSet: Boolean = false,
    val proposeBackup: Boolean = true,
    val installOption: InstallOption = InstallOption.NONE,
)

@Suppress("LongParameterList", "TooManyFunctions") // Point d'entrée de toutes les actions de sauvegarde de l'accueil.
class BackupViewModel(
    gameRepository: GameRepository,
    playerRepository: PlayerRepository,
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val files: BackupFileStore,
    private val platform: PlatformFeatures,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val local = MutableStateFlow(BackupUiState())

    private val environment = combine(
        platform.installOption,
        platform.storageProtected,
        playerRepository.observePlayers(),
    ) { install, protected, players -> Triple(install, protected, players.isEmpty()) }

    val uiState: StateFlow<BackupUiState> = combine(
        settingsRepository.observeBackup(),
        gameRepository.observeGames(),
        environment,
        local,
    ) { settings, games, (install, protected, noPlayers), state ->
        val autoActive = platform.backupMode == BackupMode.AUTO && settings.autoBackupUri != null
        state.copy(
            reminder = BackupReminder.check(timeSource.now(), settings, games, autoActive),
            restoreOffer = !settings.restoreOfferDone && games.isEmpty() && noPlayers,
            storageWarning = protected == false && !settings.storageWarningShown,
            backupMode = platform.backupMode,
            autoBackupSet = settings.autoBackupUri != null,
            proposeBackup = settings.proposeBackup,
            installOption = install,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BackupUiState())

    /** Nom proposé au sélecteur de fichier. */
    fun suggestedFileName(): String = files.fileName(timeSource.now())

    // Les erreurs d'accès au fichier sont montrées à l'utilisateur (message), sans autre suite.
    @Suppress("SwallowedException")
    fun exportTo(uri: String) = work {
        val message = try {
            files.write(uri, backupRepository.export())
            settingsRepository.setLastExport(timeSource.now())
            BackupMessage.Exported
        } catch (e: BackupFileException) {
            BackupMessage.ExportFailed
        }
        local.update { it.copy(message = message) }
    }

    @Suppress("SwallowedException")
    fun share() = work {
        try {
            val uri = files.shareable(backupRepository.export(), suggestedFileName())
            settingsRepository.setLastExport(timeSource.now())
            local.update { it.copy(shareUri = uri) }
        } catch (e: BackupFileException) {
            local.update { it.copy(message = BackupMessage.ExportFailed) }
        }
    }

    fun onShared() = local.update { it.copy(shareUri = null) }

    /** Nouveau fichier de la sauvegarde automatique (menu ⋮) : enregistré, puis une sauvegarde y est écrite. */
    @Suppress("SwallowedException")
    fun setAutoTarget(uri: String) = work {
        settingsRepository.setAutoBackupUri(uri)
        val message = try {
            files.write(uri, backupRepository.export())
            settingsRepository.setLastExport(timeSource.now())
            BackupMessage.Exported
        } catch (e: BackupFileException) {
            BackupMessage.ExportFailed
        }
        local.update { it.copy(message = message) }
    }

    /** « Commencer sans » : la proposition de restauration ne revient plus. */
    fun startWithoutRestore() {
        viewModelScope.launch { settingsRepository.setRestoreOfferDone() }
    }

    fun storageWarningSeen() {
        viewModelScope.launch { settingsRepository.setStorageWarningShown() }
    }

    /** Réactive la proposition de sauvegarde en fin de partie (après « Ne plus proposer »). */
    fun enableProposeBackup() {
        viewModelScope.launch { settingsRepository.setProposeBackup(true) }
    }

    fun install() = platform.install()

    /** Lit et vérifie le fichier ; s'il y a déjà des données, demande s'il faut fusionner ou remplacer. */
    @Suppress("SwallowedException")
    fun importFrom(uri: String) = work {
        val content = try {
            BackupMapper.decode(files.read(uri))
        } catch (e: BackupException) {
            local.update { it.copy(message = BackupMessage.ImportFailed(e.error)) }
            return@work
        } catch (e: BackupFileException) {
            local.update { it.copy(message = BackupMessage.ImportFailed(null)) }
            return@work
        }
        if (backupRepository.hasData()) {
            local.update { it.copy(importRequest = ImportRequest(content)) }
        } else {
            runImport(content, ImportMode.MERGE)
        }
    }

    fun confirmImport(mode: ImportMode) {
        val request = local.value.importRequest ?: return
        local.update { it.copy(importRequest = null) }
        work { runImport(request.content, mode) }
    }

    fun dismissImport() = local.update { it.copy(importRequest = null) }

    fun snoozeReminder() {
        viewModelScope.launch { settingsRepository.snoozeBackupReminder(BackupReminder.snoozeUntil(timeSource.now())) }
    }

    fun messageShown() = local.update { it.copy(message = null) }

    private suspend fun runImport(content: BackupContent, mode: ImportMode) {
        val result = backupRepository.import(content, mode)
        settingsRepository.setRestoreOfferDone()
        local.update { it.copy(message = BackupMessage.Imported(result)) }
    }

    /** Une opération à la fois ; [busy] pendant qu'elle tourne. */
    private fun work(block: suspend () -> Unit) {
        if (local.value.busy) return
        local.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                local.update { it.copy(busy = false) }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

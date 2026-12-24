package com.leclaude.skyjobar.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.core.TimeSource
import com.leclaude.skyjobar.data.backup.BackupFileException
import com.leclaude.skyjobar.data.backup.BackupFileStore
import com.leclaude.skyjobar.data.backup.BackupRepository
import com.leclaude.skyjobar.data.backup.downloadUri
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.settings.SettingsRepository
import com.leclaude.skyjobar.platform.BackupMode
import com.leclaude.skyjobar.platform.PlatformFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Fenêtre de la sauvegarde de fin de partie. */
enum class EndOfGamePrompt {
    /** Sauvegarde automatique : choisir le fichier (première fin de partie). */
    CHOOSE_FILE,

    /** Version web : le navigateur redemande l'autorisation d'écrire dans le fichier. */
    PERMISSION,

    /** Écriture impossible : choisir un autre fichier. */
    FAILED,

    /** Navigateur sans sauvegarde automatique : « Enregistrer une sauvegarde ? ». */
    PROPOSE,
}

/** [saved] : une sauvegarde vient d'être enregistrée (confirmation brève). */
data class EndOfGameUiState(val prompt: EndOfGamePrompt? = null, val saved: Boolean = false)

/**
 * Sauvegarde complète à chaque fin de partie (voir docs/REGLES.md, « Sauvegarde en fin de partie ») :
 * automatique si la plateforme sait réécrire un fichier, proposée sinon.
 */
@Suppress("LongParameterList")
class EndOfGameBackupViewModel(
    gameRepository: GameRepository,
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val files: BackupFileStore,
    private val platform: PlatformFeatures,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val state = MutableStateFlow(EndOfGameUiState())
    val uiState: StateFlow<EndOfGameUiState> = state.asStateFlow()

    init {
        viewModelScope.launch { gameRepository.finishedGames.collect { onGameFinished() } }
    }

    private suspend fun onGameFinished() {
        val settings = settingsRepository.observeBackup().first()
        when (platform.backupMode) {
            BackupMode.AUTO -> settings.autoBackupUri?.let { write(it) } ?: show(EndOfGamePrompt.CHOOSE_FILE)
            BackupMode.PROPOSE -> if (settings.proposeBackup) show(EndOfGamePrompt.PROPOSE)
        }
    }

    /** Nom proposé au sélecteur de fichier. */
    fun suggestedFileName(): String = files.fileName(timeSource.now())

    /** Fichier de la sauvegarde automatique choisi : gardé pour les prochaines parties, puis écrit. */
    fun onAutoTarget(uri: String) {
        state.update { it.copy(prompt = null) }
        viewModelScope.launch {
            settingsRepository.setAutoBackupUri(uri)
            write(uri)
        }
    }

    /** Réponse du navigateur à la demande d'autorisation ; un refus vaut un échec. */
    fun onPermission(granted: Boolean) {
        state.update { it.copy(prompt = null) }
        viewModelScope.launch {
            val uri = settingsRepository.observeBackup().first().autoBackupUri
            if (granted && uri != null) write(uri) else show(EndOfGamePrompt.FAILED)
        }
    }

    /** « Enregistrer » : téléchargement d'un nouveau fichier. [stopProposing] : case « Ne plus proposer ». */
    fun saveProposed(stopProposing: Boolean) {
        state.update { it.copy(prompt = null) }
        viewModelScope.launch {
            if (stopProposing) settingsRepository.setProposeBackup(false)
            write(downloadUri(suggestedFileName()))
        }
    }

    /** « Plus tard », ou fenêtre refermée. */
    fun dismiss(stopProposing: Boolean = false) {
        state.update { it.copy(prompt = null) }
        if (stopProposing) viewModelScope.launch { settingsRepository.setProposeBackup(false) }
    }

    fun savedShown() = state.update { it.copy(saved = false) }

    @Suppress("SwallowedException")
    private suspend fun write(uri: String) {
        try {
            files.write(uri, backupRepository.export())
            settingsRepository.setLastExport(timeSource.now())
            state.update { it.copy(saved = true) }
        } catch (e: BackupFileException) {
            show(if (e.permissionNeeded) EndOfGamePrompt.PERMISSION else EndOfGamePrompt.FAILED)
        }
    }

    private fun show(prompt: EndOfGamePrompt) = state.update { it.copy(prompt = prompt) }
}

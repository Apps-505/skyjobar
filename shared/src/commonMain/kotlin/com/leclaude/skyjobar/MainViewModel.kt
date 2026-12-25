package com.leclaude.skyjobar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.data.settings.SettingsRepository
import com.leclaude.skyjobar.data.settings.ThemeMode
import com.leclaude.skyjobar.platform.PlatformFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * État global de l'application : le thème choisi, l'icône de chaque joueur (par nom), affichée partout, et le
 * bandeau « Nouvelle version disponible » (version web).
 */
class MainViewModel(
    settingsRepository: SettingsRepository,
    playerRepository: PlayerRepository,
    private val platform: PlatformFeatures,
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = settingsRepository.observeThemeMode()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val playerIcons: StateFlow<Map<String, String>> = playerRepository.observePlayers()
        .map { players -> players.associate { it.name to it.icon } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val updateClosed = MutableStateFlow(false)

    /** Bandeau de mise à jour affiché : nouvelle version prête et bandeau pas refermé. */
    val updateBanner: StateFlow<Boolean> = combine(platform.updateAvailable, updateClosed) { ready, closed ->
        ready && !closed
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun applyUpdate() = platform.applyUpdate()

    /** Bandeau refermé : la nouvelle version s'appliquera à la prochaine ouverture. */
    fun closeUpdateBanner() = updateClosed.update { true }
}

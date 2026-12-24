package com.leclaude.skyjobar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.data.settings.SettingsRepository
import com.leclaude.skyjobar.data.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** État global de l'application : le thème choisi et l'icône de chaque joueur (par nom), affichée partout. */
class MainViewModel(settingsRepository: SettingsRepository, playerRepository: PlayerRepository) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = settingsRepository.observeThemeMode()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val playerIcons: StateFlow<Map<String, String>> = playerRepository.observePlayers()
        .map { players -> players.associate { it.name to it.icon } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
}

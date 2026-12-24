package com.leclaude.skyjobar.feature.newgame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerNameError
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NewGameViewModel(private val playerRepository: PlayerRepository, private val gameRepository: GameRepository) :
    ViewModel() {

    private val state = MutableStateFlow(NewGameUiState())
    val uiState: StateFlow<NewGameUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val known = playerRepository.observePlayers().first().associateBy { it.id }
            val last = gameRepository.lastSetup()
            state.update { it.copy(settings = last.settings, seated = last.players.mapNotNull(known::get)) }
            playerRepository.observePlayers().collect { players -> state.update { it.copy(knownPlayers = players) } }
        }
    }

    fun seat(playerId: PlayerId) = state.update { current ->
        val player = current.availablePlayers.firstOrNull { it.id == playerId } ?: return@update current
        current.copy(seated = current.seated + player)
    }

    fun unseat(playerId: PlayerId) = state.update { current ->
        current.copy(seated = current.seated.filterNot { it.id == playerId })
    }

    /** Déplace [playerId] à la place occupée par [targetId] (glisser-déposer). */
    fun moveSeat(playerId: PlayerId, targetId: PlayerId) = state.update { current ->
        val from = current.seated.indexOfFirst { it.id == playerId }
        val to = current.seated.indexOfFirst { it.id == targetId }
        if (from < 0 || to < 0) return@update current
        val reordered = current.seated.toMutableList().apply { add(to, removeAt(from)) }
        current.copy(seated = reordered)
    }

    /** Déplace [playerId] d'une place ([offset] = −1 vers le haut, +1 vers le bas). */
    fun shiftSeat(playerId: PlayerId, offset: Int) {
        val seated = state.value.seated
        val index = seated.indexOfFirst { it.id == playerId }
        val target = seated.getOrNull(index + offset) ?: return
        moveSeat(playerId, target.id)
    }

    /** Ouvre ou ferme la fenêtre « Nouveau joueur ». */
    fun showNewPlayerDialog(show: Boolean) = state.update { it.copy(newPlayerDialog = show, nameError = null) }

    /** Crée le joueur et le place à la table ; en cas d'erreur, la fenêtre reste ouverte avec le message. */
    fun addNewPlayer(name: String, icon: String? = null) {
        viewModelScope.launch {
            playerRepository.addPlayer(name, icon)
                .onSuccess { player ->
                    state.update {
                        it.copy(
                            seated = it.seated + player,
                            knownPlayers = (it.knownPlayers + player).distinctBy { known -> known.id },
                            newPlayerDialog = false,
                            nameError = null,
                        )
                    }
                }
                .onFailure { error ->
                    val nameError = when (error) {
                        is PlayerNameError.AlreadyUsed -> NameError.Taken(error.name)
                        else -> NameError.Blank
                    }
                    state.update { it.copy(nameError = nameError) }
                }
        }
    }

    fun setSettings(settings: GameSettings) = state.update { it.copy(settings = settings) }

    fun start() {
        val current = state.value
        if (!current.canStart) return
        state.update { it.copy(creating = true) }
        viewModelScope.launch {
            val gameId = runCatching {
                gameRepository.createGame(current.seated.map { it.id }, current.settings)
            }.getOrNull()
            state.update { it.copy(creating = false, createdGameId = gameId) }
        }
    }
}

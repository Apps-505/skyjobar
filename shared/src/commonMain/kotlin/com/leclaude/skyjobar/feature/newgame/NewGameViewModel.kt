package com.leclaude.skyjobar.feature.newgame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerNameError
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.feature.seats.moved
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
        current.copy(seated = current.seated.moved(from, to))
    }

    /** Déplace [playerId] d'une place ([offset] = −1 vers le haut, +1 vers le bas). */
    fun shiftSeat(playerId: PlayerId, offset: Int) = state.update { current ->
        val index = current.seated.indexOfFirst { it.id == playerId }
        current.copy(seated = current.seated.moved(index, index + offset))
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
                .onFailure { error -> state.update { it.copy(nameError = NameError.of(error)) } }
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

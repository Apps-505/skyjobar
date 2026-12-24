package com.leclaude.skyjobar.feature.editgame

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.skyjobar.data.repository.GameRepository
import com.leclaude.skyjobar.data.repository.PlayerRepository
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.rules.SavedGame
import com.leclaude.skyjobar.feature.game.GameViewModel
import com.leclaude.skyjobar.feature.newgame.NameError
import com.leclaude.skyjobar.feature.round.RoundEntryLogic
import com.leclaude.skyjobar.feature.seats.moved
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Écran « Modifier la partie » : la saisie reste locale jusqu'à l'enregistrement. */
class EditGameViewModel(
    savedStateHandle: SavedStateHandle,
    private val playerRepository: PlayerRepository,
    private val gameRepository: GameRepository,
) : ViewModel() {

    private val gameId: Long = requireNotNull(savedStateHandle.get<Long>(GameViewModel.GAME_ID)) { "gameId manquant" }

    private val form = MutableStateFlow<EditGameForm?>(null)
    private val screen = MutableStateFlow(EditGameUiState(loading = false))

    /** Lue une seule fois : la partie ne change pas pendant que l'écran est ouvert. */
    private val game = MutableStateFlow<SavedGame?>(null)

    val uiState: StateFlow<EditGameUiState> =
        combine(game.filterNotNull(), playerRepository.observePlayers(), form.filterNotNull(), screen) {
                current,
                known,
                form,
                local,
            ->
            local.copy(edit = EditGameLogic.map(form, current, known))
        }.stateIn(viewModelScope, SharingStarted.Eagerly, EditGameUiState())

    init {
        viewModelScope.launch {
            // Partie terminée : rien à modifier (l'écran de la partie ne propose pas de l'ouvrir).
            val current = gameRepository.observeGame(gameId).first()?.takeIf { !it.isFinished } ?: return@launch
            form.value = EditGameLogic.initialForm(current)
            game.value = current
        }
    }

    fun seat(playerId: PlayerId) = updateForm { it.copy(seated = it.seated + playerId) }

    fun unseat(playerId: PlayerId) = updateForm { it.copy(seated = it.seated - playerId) }

    /** Déplace [playerId] d'une place ([offset] = −1 vers le haut, +1 vers le bas). */
    fun shiftSeat(playerId: PlayerId, offset: Int) = updateForm {
        val index = it.seated.indexOf(playerId)
        it.copy(seated = it.seated.moved(index, index + offset))
    }

    fun moveSeat(playerId: PlayerId, targetId: PlayerId) = updateForm {
        it.copy(seated = it.seated.moved(it.seated.indexOf(playerId), it.seated.indexOf(targetId)))
    }

    fun setArrival(playerId: PlayerId, text: String) = updateForm {
        it.copy(arrivals = it.arrivals + (playerId to RoundEntryLogic.clean(text, EditGameLogic.ARRIVAL_DIGITS)))
    }

    fun setSettings(settings: GameSettings) = updateForm { it.copy(settings = settings) }

    fun showNewPlayerDialog(show: Boolean) = screen.update { it.copy(newPlayerDialog = show, nameError = null) }

    /** Crée le joueur et le fait arriver dans la partie ; en cas d'erreur, la fenêtre reste ouverte. */
    fun addNewPlayer(name: String, icon: String? = null) {
        viewModelScope.launch {
            playerRepository.addPlayer(name, icon)
                .onSuccess { player ->
                    seat(player.id)
                    screen.update { it.copy(newPlayerDialog = false, nameError = null) }
                }
                .onFailure { error -> screen.update { it.copy(nameError = NameError.of(error)) } }
        }
    }

    /** Enregistre la modification ; l'écran se ferme ensuite. */
    fun save() {
        val state = uiState.value
        if (state.saving || state.edit?.canSave != true) return
        val edit = EditGameLogic.toEdit(checkNotNull(form.value), checkNotNull(game.value))
        screen.update { it.copy(saving = true) }
        viewModelScope.launch {
            val saved = runCatching { gameRepository.editGame(gameId, edit) }.isSuccess
            screen.update { it.copy(saving = false, saved = saved) }
        }
    }

    private fun updateForm(change: (EditGameForm) -> EditGameForm) = form.update { it?.let(change) }
}

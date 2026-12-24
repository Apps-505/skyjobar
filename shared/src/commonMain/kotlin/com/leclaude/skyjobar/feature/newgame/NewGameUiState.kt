package com.leclaude.skyjobar.feature.newgame

import androidx.compose.foundation.layout.size
import com.leclaude.skyjobar.data.repository.PlayerNameError
import com.leclaude.skyjobar.domain.model.GameLimits
import com.leclaude.skyjobar.domain.model.GameMode
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.Player

/** Erreur affichée dans la fenêtre « Nouveau joueur ». */
sealed interface NameError {
    data object Blank : NameError

    data class Taken(val name: String) : NameError

    companion object {
        /** Message correspondant à l'échec d'un ajout de joueur. */
        fun of(error: Throwable): NameError = if (error is PlayerNameError.AlreadyUsed) Taken(error.name) else Blank
    }
}

/**
 * État de l'écran « Nouvelle partie ».
 *
 * @property seated joueurs placés, dans l'ordre autour de la table.
 * @property newPlayerDialog vrai quand la fenêtre « Nouveau joueur » est ouverte.
 * @property createdGameId partie créée : l'écran se ferme.
 */
data class NewGameUiState(
    val knownPlayers: List<Player> = emptyList(),
    val seated: List<Player> = emptyList(),
    val settings: GameSettings = GameMode.SKYJOBAR.settings,
    val newPlayerDialog: Boolean = false,
    val nameError: NameError? = null,
    val creating: Boolean = false,
    val createdGameId: Long? = null,
) {
    /** Joueurs connus pas encore placés. */
    val availablePlayers: List<Player> get() = knownPlayers.filter { known -> seated.none { it.id == known.id } }

    val playerCountValid: Boolean get() = seated.size in GameLimits.PLAYERS

    val canStart: Boolean get() = playerCountValid && !creating && createdGameId == null
}

/** Valeurs proposées pour la fin de partie, et lecture d'une valeur saisie à la main. */
object EndChoices {
    val LIMITS = listOf(100, 150, 200)
    val ROUNDS = listOf(GameLimits.DEFAULT_ROUND_COUNT, 10, 15)
    val MAX_ROUNDS = listOf(10, 15, 20)
    const val DEFAULT_MAX_ROUNDS = 15
    private const val HIGHEST_LIMIT = 9_990
    private const val HIGHEST_ROUNDS = 99

    /** Limite de points saisie : un multiple de 10 jusqu'à 9990, sinon null. */
    fun parseLimit(text: String): Int? =
        text.trim().toIntOrNull()?.takeIf { it <= HIGHEST_LIMIT && GameLimits.isValidPointLimit(it) }

    /** Nombre de manches saisi, de 1 à 99, sinon null. */
    fun parseRounds(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..HIGHEST_ROUNDS }
}

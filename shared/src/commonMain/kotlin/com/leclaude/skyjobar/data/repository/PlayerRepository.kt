package com.leclaude.skyjobar.data.repository

import com.leclaude.skyjobar.domain.model.Player
import com.leclaude.skyjobar.domain.model.PlayerId
import kotlinx.coroutines.flow.Flow

/** Joueurs connus de l'application. */
interface PlayerRepository {
    /** Joueurs par ordre alphabétique (sans tenir compte de la casse). */
    fun observePlayers(): Flow<List<Player>>

    /**
     * Ajoute un joueur. Le nom est nettoyé des espaces autour ; il doit être non vide et unique
     * (sans tenir compte de la casse), sinon le résultat est un échec. Sans [icon], une icône est tirée au hasard
     * parmi celles qu'aucun joueur n'a.
     */
    suspend fun addPlayer(name: String, icon: String? = null): Result<Player>

    /** Change l'icône d'un joueur (une icône déjà prise par un autre joueur est permise). */
    suspend fun setIcon(playerId: PlayerId, icon: String)
}

/** Erreurs à l'ajout d'un joueur. */
sealed class PlayerNameError(message: String) : IllegalArgumentException(message) {
    class Blank : PlayerNameError("Le nom est vide")

    class AlreadyUsed(val name: String) : PlayerNameError("Le nom « $name » est déjà pris")
}

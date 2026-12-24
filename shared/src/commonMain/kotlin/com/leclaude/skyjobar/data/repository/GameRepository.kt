package com.leclaude.skyjobar.data.repository

import com.leclaude.skyjobar.domain.model.GameEnd
import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.domain.model.RoundInput
import com.leclaude.skyjobar.domain.rules.GameEdit
import com.leclaude.skyjobar.domain.rules.SavedGame
import kotlinx.coroutines.flow.Flow

/** Joueurs et réglages proposés pour une nouvelle partie ; sans partie précédente, aucun joueur et le mode Skyjobar. */
data class LastSetup(val players: List<PlayerId>, val settings: GameSettings)

/**
 * Parties et manches. Toutes les règles (validation, fin de partie, limites) viennent du domaine ;
 * une opération refusée lève une [IllegalArgumentException].
 */
interface GameRepository {
    /** Identifiant de chaque partie qui vient de se terminer (règle de fin ou arrêt manuel), une fois enregistrée. */
    val finishedGames: Flow<Long>

    /** Toutes les parties, de la plus récente à la plus ancienne. */
    fun observeGames(): Flow<List<SavedGame>>

    fun observeGame(gameId: Long): Flow<SavedGame?>

    /** Crée une partie ; ses joueurs et ses réglages deviennent ceux proposés pour la suivante. */
    suspend fun createGame(players: List<PlayerId>, settings: GameSettings): Long

    /** Joueurs et réglages de la dernière partie créée, pour pré-remplir une nouvelle partie. */
    suspend fun lastSetup(): LastSetup

    /** Ajoute la manche suivante ; la partie se termine si une règle de fin est remplie. */
    suspend fun addRound(gameId: Long, input: RoundInput)

    /** Corrige la dernière manche, seule modifiable ; la fin de partie est recalculée. */
    suspend fun replaceLastRound(gameId: Long, input: RoundInput)

    /**
     * Supprime la dernière manche ; la fin de partie est recalculée. Un changement de paramètres prévu
     * après elle est supprimé aussi.
     */
    suspend fun deleteLastRound(gameId: Long)

    /** Note si [player] a utilisé son kit de secours pendant la manche en cours. */
    suspend fun setKitUsed(gameId: Long, player: PlayerId, used: Boolean)

    /** Modifie les paramètres d'une partie en cours à partir de la prochaine manche. */
    suspend fun editGame(gameId: Long, edit: GameEdit)

    /** Termine la partie sans attendre ; le classement est celui du moment. */
    suspend fun finishGame(gameId: Long)

    /** Rouvre une partie terminée. Si une règle de fin est remplie, [newEnd] doit permettre de continuer. */
    suspend fun resumeGame(gameId: Long, newEnd: GameEnd? = null)

    /** Note que la partie vient d'être ouverte pour être jouée : elle devient la partie en cours de l'accueil. */
    suspend fun touchGame(gameId: Long)

    /**
     * Crée une copie en cours de la partie, avec toutes ses manches (marquées héritées) et ses changements de
     * paramètres ([newEnd] : mêmes conditions que [resumeGame]). Renvoie l'id de la copie.
     */
    suspend fun duplicateGame(gameId: Long, newEnd: GameEnd? = null): Long

    /**
     * Supprime une partie et ses manches. Dans ses copies, les manches héritées d'elle qu'elle avait jouées elle-même
     * cessent d'être héritées : elles comptent de nouveau, une fois, dans les statistiques.
     */
    suspend fun deleteGame(gameId: Long)
}

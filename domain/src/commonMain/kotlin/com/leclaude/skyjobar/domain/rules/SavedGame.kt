package com.leclaude.skyjobar.domain.rules

import com.leclaude.skyjobar.domain.model.PlayerId

/** Fin d'une partie : date (en millisecondes) et arrêt manuel ou règle de fin remplie. */
data class FinishState(val at: Long, val manual: Boolean)

/**
 * Une partie enregistrée, telle que la couche données la fournit.
 *
 * @property sourceGameId partie d'origine si celle-ci est une copie (partie dupliquée).
 * @property setup paramètres à la création ; ceux en vigueur sont dans [progress] (`progress.setup`).
 * @property changes changements de paramètres en cours de partie (voir [GameEditing]).
 * @property usedKits joueurs qui ont utilisé leur kit de secours pendant la manche en cours.
 * @property lastActivityAt dernière utilisation (création, reprise, manche ajoutée, corrigée ou supprimée).
 */
data class SavedGame(
    val id: Long,
    val createdAt: Long,
    val setup: GameSetup,
    val records: List<RoundRecord>,
    val finish: FinishState?,
    val sourceGameId: Long? = null,
    val usedKits: Set<PlayerId> = emptySet(),
    val lastActivityAt: Long = createdAt,
    val changes: List<SetupChange> = emptyList(),
) {
    val progress: GameProgress by lazy { GameEngine.progress(setup, records, changes) }

    val isFinished: Boolean get() = finish != null
}

/** Partie en cours et fin de partie. */
object GameLifecycle {

    /**
     * Partie en cours affichée sur l'accueil et dans les statistiques : parmi les parties non terminées,
     * celle utilisée en dernier ; à égalité, la plus récente.
     */
    fun current(games: List<SavedGame>): SavedGame? = games
        .filter { !it.isFinished }
        .maxWithOrNull(compareBy<SavedGame> { maxOf(it.lastActivityAt, it.createdAt) }.thenBy { it.createdAt })

    /**
     * État de fin après l'ajout, la correction ou la suppression d'une manche.
     * Un arrêt manuel est conservé ; sinon la partie est terminée tant qu'une règle de fin est remplie.
     */
    fun finishAfterChange(progress: GameProgress, current: FinishState?, now: Long): FinishState? = when {
        current?.manual == true -> current
        progress.isOver -> current ?: FinishState(at = now, manual = false)
        else -> null
    }
}

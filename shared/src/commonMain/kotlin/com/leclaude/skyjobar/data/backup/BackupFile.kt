package com.leclaude.skyjobar.data.backup

import kotlinx.serialization.Serializable

/**
 * Fichier de sauvegarde (JSON). Les identifiants n'ont de sens qu'à l'intérieur du fichier :
 * ils relient parties, places, manches et joueurs.
 *
 * Évolution : ajouter des champs facultatifs garde la [version] ; tout autre changement l'incrémente,
 * et l'import d'une version plus récente que [CURRENT_VERSION] est refusé.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val players: List<BackupPlayer>,
    val games: List<BackupGame>,
) {
    companion object {
        /** Propre à Skyjobar : une sauvegarde d'une autre appli est refusée, même si elle lui ressemble. */
        const val FORMAT = "skyjobar"

        const val CURRENT_VERSION = 1
    }
}

/** Début du fichier, lu en premier : il décide si le reste peut l'être. Commun à toutes les versions du format. */
@Serializable
data class BackupHeader(val format: String, val version: Int)

/** [icon] : identifiant de l'icône du joueur ; une icône inconnue est remplacée à l'import. */
@Serializable
data class BackupPlayer(val id: Long, val name: String, val icon: String? = null)

/**
 * [seats] : joueurs dans l'ordre autour de la table. [sourceGameId] : partie d'origine d'une copie.
 * [usedKits] : joueurs qui ont utilisé leur kit de secours pendant la manche en cours.
 */
@Serializable
data class BackupGame(
    val id: Long,
    val createdAt: Long,
    val lastActivityAt: Long,
    val finishedAt: Long? = null,
    val finishedManually: Boolean = false,
    val sourceGameId: Long? = null,
    val seats: List<Long>,
    val settings: BackupGameSettings,
    val rounds: List<BackupRound>,
    val usedKits: List<Long> = emptyList(),
    val changes: List<BackupChange> = emptyList(),
)

/** [pointLimit] : null dans une partie en nombre de manches ; [maxRounds] est alors obligatoire. */
@Serializable
data class BackupGameSettings(
    val pointLimit: Int? = null,
    val maxRounds: Int? = null,
    val closingBonus: Boolean = false,
    val rescue: Boolean = false,
    val milestoneBonus: Int? = null,
    val survival: Boolean = false,
    val rescueKit: Boolean = false,
    val identicalRow: Boolean = false,
    val straight: Boolean = false,
    val gambler: Boolean = false,
    val gamblerOnLastTurn: Boolean = false,
    val doubleDiscard: Boolean = false,
)

@Serializable
data class BackupRound(val closer: Long, val inherited: Boolean = false, val scores: List<BackupScore>)

/** [cards] : score saisi, avant bonus ou doublement. */
@Serializable
data class BackupScore(val player: Long, val cards: Int)

/**
 * Changement de paramètres valable à partir de la manche [beforeRound].
 * [seats] : joueurs présents ensuite ; [arrivals] : score de départ de ceux qui arrivent ou reviennent.
 */
@Serializable
data class BackupChange(
    val beforeRound: Int,
    val seats: List<Long>,
    val settings: BackupGameSettings,
    val arrivals: List<BackupArrival> = emptyList(),
)

@Serializable
data class BackupArrival(val player: Long, val score: Int)

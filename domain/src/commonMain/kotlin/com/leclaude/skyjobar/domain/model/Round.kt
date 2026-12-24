package com.leclaude.skyjobar.domain.model

/** Identifiant d'un joueur. */
typealias PlayerId = Long

/** Saisie d'une manche : score des cartes de chaque joueur en jeu, avant bonus ou doublement, et joueur qui a fermé. */
data class RoundInput(val scores: Map<PlayerId, Int>, val closer: PlayerId)

/** Issue de la fermeture pour un joueur. */
enum class Closing { NONE, SUCCESS, FAILURE }

/** Correction appliquée au total après la manche. */
enum class Adjustment { NONE, RESCUE, MILESTONE }

/** Résultat d'une manche pour un joueur. */
data class PlayerRound(
    /** Score saisi. */
    val cards: Int,
    /** Score retenu, après bonus ou doublement. */
    val score: Int,
    val closing: Closing,
    val adjustment: Adjustment,
    val totalBefore: Int,
    val totalAfter: Int,
    val eliminated: Boolean,
)

/** Résultat d'une manche ; [kitHolders] : joueurs qui ont un kit pour la manche suivante. */
data class RoundResult(val number: Int, val players: Map<PlayerId, PlayerRound>, val kitHolders: Set<PlayerId>)

package com.leclaude.skyjobar.domain.model

/** Ce qui termine une partie (docs/REGLES.md, § 2). */
sealed interface GameEnd {
    /** Nombre maximum de manches, ou null s'il n'y en a pas. */
    val maxRounds: Int?

    /** Partie jusqu'à [limit] points, avec un nombre maximum de manches facultatif. */
    data class PointLimit(val limit: Int = GameLimits.DEFAULT_POINT_LIMIT, override val maxRounds: Int? = null) :
        GameEnd {
        init {
            require(GameLimits.isValidPointLimit(limit)) { "Limite de points invalide : $limit" }
            require(maxRounds == null || maxRounds > 0) { "Nombre de manches invalide : $maxRounds" }
        }
    }

    /** Partie en [rounds] manches, sans limite de points. */
    data class RoundCount(val rounds: Int) : GameEnd {
        init {
            require(rounds > 0) { "Nombre de manches invalide : $rounds" }
        }

        override val maxRounds: Int get() = rounds
    }
}

/**
 * Variantes d'une partie (docs/REGLES.md, § 4 et 5). Les cinq premières changent les scores ou les kits ;
 * les autres sont seulement rappelées aux joueurs.
 */
data class Variants(
    /** Coup double : bonus du fermeur qui a strictement le plus petit score. */
    val closingBonus: Boolean = false,
    /** Sauvetage : un total égal à la limite est divisé par deux. */
    val rescue: Boolean = false,
    /** Paliers : bonus sur un total multiple de 25 ; null si la variante est désactivée. */
    val milestoneBonus: Int? = null,
    /** Survie : élimination au-delà de la limite. */
    val survival: Boolean = false,
    /** Kit de secours : attribué au plus haut score de la manche. */
    val rescueKit: Boolean = false,
    val identicalRow: Boolean = false,
    val straight: Boolean = false,
    val gambler: Boolean = false,
    /** Gambler autorisé au dernier tour. */
    val gamblerOnLastTurn: Boolean = false,
    val doubleDiscard: Boolean = false,
) {
    init {
        require(milestoneBonus == null || milestoneBonus in MILESTONE_BONUSES) {
            "Bonus de palier invalide : $milestoneBonus"
        }
    }

    companion object {
        const val DEFAULT_MILESTONE_BONUS = -10

        /** Bonus de palier proposés, de −5 à −25 par pas de 5. */
        val MILESTONE_BONUSES = listOf(-5, -10, -15, -20, -25)
    }
}

/** Réglages d'une partie. */
data class GameSettings(val end: GameEnd = GameEnd.PointLimit(), val variants: Variants = Variants()) {

    /** Limite de points, ou null dans une partie en nombre de manches. */
    val pointLimit: Int? get() = (end as? GameEnd.PointLimit)?.limit

    /** Sauvetage et Survie n'ont pas de sens sans limite de points : ils y sont sans effet. */
    val rescueActive: Boolean get() = variants.rescue && pointLimit != null

    val survivalActive: Boolean get() = variants.survival && pointLimit != null
}

/** Modes prêts à jouer (docs/REGLES.md, § 6). */
enum class GameMode(val settings: GameSettings) {
    CLASSIC(GameSettings()),
    SKYJOBAR(GameSettings(variants = houseVariants())),
    SURVIVAL(
        GameSettings(
            end = GameEnd.PointLimit(maxRounds = SURVIVAL_MAX_ROUNDS),
            variants = houseVariants().copy(survival = true),
        ),
    ),
}

private const val SURVIVAL_MAX_ROUNDS = 15

private fun houseVariants() = Variants(
    closingBonus = true,
    rescue = true,
    milestoneBonus = Variants.DEFAULT_MILESTONE_BONUS,
    rescueKit = true,
    identicalRow = true,
    straight = true,
    gambler = true,
)

package com.leclaude.skyjobar.domain.model

/** Bornes communes à toutes les parties (docs/REGLES.md, § 1 à 3). */
object GameLimits {
    /** Nombre de joueurs autorisé. */
    val PLAYERS = 2..8

    /** Limite de points proposée par défaut. */
    const val DEFAULT_POINT_LIMIT = 100

    /** Nombre de manches proposé par défaut dans une partie en nombre de manches. */
    const val DEFAULT_ROUND_COUNT = 5

    /** Une limite de points est un multiple de ce pas : sa moitié (Sauvetage) est toujours entière. */
    const val POINT_LIMIT_STEP = 10

    /** Scores possibles avec 12 cartes, avant bonus ou doublement. */
    val ROUND_SCORE = -17..142

    /** Faux si [cards] est impossible avec 12 cartes : la saisie est alors refusée. */
    fun isPossibleScore(cards: Int): Boolean = cards in ROUND_SCORE

    fun isValidPointLimit(limit: Int): Boolean = limit > 0 && limit % POINT_LIMIT_STEP == 0
}

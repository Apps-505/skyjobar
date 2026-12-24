package com.leclaude.skyjobar.domain.model

import kotlin.jvm.JvmInline

/** Identifiant stable d'un joueur, attribué par la couche données. */
@JvmInline
value class PlayerId(val value: Long)

/**
 * Un joueur connu de l'application, proposé à chaque nouvelle partie.
 * [icon] : identifiant de son icône (catalogue de l'application).
 */
data class Player(val id: PlayerId, val name: String, val icon: String)

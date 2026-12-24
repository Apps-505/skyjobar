package com.leclaude.skyjobar.feature.seats

import com.leclaude.skyjobar.domain.model.PlayerId

/** Actions sur les joueurs autour de la table (nouvelle partie, modification d'une partie). */
data class SeatActions(
    val onSeat: (PlayerId) -> Unit = {},
    val onUnseat: (PlayerId) -> Unit = {},
    val onMove: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val onShift: (PlayerId, Int) -> Unit = { _, _ -> },
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
)

/** Liste où l'élément de rang [from] prend le rang [to] ; inchangée si l'un des deux n'existe pas. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> =
    if (from !in indices || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }

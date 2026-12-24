package com.leclaude.skyjobar.feature.editgame

import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.feature.seats.SeatActions

/** Actions de l'écran « Modifier la partie ». */
data class EditGameActions(
    val onBack: () -> Unit = {},
    val seats: SeatActions = SeatActions(),
    val onArrival: (PlayerId, String) -> Unit = { _, _ -> },
    val onSettings: (GameSettings) -> Unit = {},
    val onSave: () -> Unit = {},
)

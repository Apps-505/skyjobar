package com.leclaude.skyjobar.feature.newgame

import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId
import com.leclaude.skyjobar.feature.seats.SeatActions

/** Actions de l'écran « Nouvelle partie ». */
data class NewGameActions(
    val onBack: () -> Unit = {},
    val seats: SeatActions = SeatActions(),
    val onSettings: (GameSettings) -> Unit = {},
    val onStart: () -> Unit = {},
)

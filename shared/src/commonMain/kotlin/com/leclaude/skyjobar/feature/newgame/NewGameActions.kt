package com.leclaude.skyjobar.feature.newgame

import com.leclaude.skyjobar.domain.model.GameSettings
import com.leclaude.skyjobar.domain.model.PlayerId

/** Actions de l'écran « Nouvelle partie ». */
data class NewGameActions(
    val onBack: () -> Unit = {},
    val onSeat: (PlayerId) -> Unit = {},
    val onUnseat: (PlayerId) -> Unit = {},
    val onMoveSeat: (PlayerId, PlayerId) -> Unit = { _, _ -> },
    val onShiftSeat: (PlayerId, Int) -> Unit = { _, _ -> },
    val onShowNewPlayerDialog: (Boolean) -> Unit = {},
    val onAddNewPlayer: (name: String, icon: String) -> Unit = { _, _ -> },
    val onSettings: (GameSettings) -> Unit = {},
    val onStart: () -> Unit = {},
)

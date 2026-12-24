package com.leclaude.skyjobar.feature.game

import com.leclaude.skyjobar.domain.model.PlayerId

/** Actions de l'écran d'une partie. */
data class GameActions(
    val onBack: () -> Unit = {},
    val onNextRound: () -> Unit = {},
    val onCorrectLastRound: () -> Unit = {},
    val onDeleteLastRound: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onPlayer: (PlayerId) -> Unit = {},
    val onKitUsed: (PlayerId, Boolean) -> Unit = { _, _ -> },
    val onFinish: () -> Unit = {},
)

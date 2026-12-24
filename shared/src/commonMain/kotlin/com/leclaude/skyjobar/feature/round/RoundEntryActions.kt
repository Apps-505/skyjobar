package com.leclaude.skyjobar.feature.round

import com.leclaude.skyjobar.domain.model.PlayerId

/** Actions de l'écran de saisie d'une manche. */
data class RoundEntryActions(
    val onBack: () -> Unit = {},
    val onCloser: (PlayerId) -> Unit = {},
    val onScore: (PlayerId, String) -> Unit = { _, _ -> },
    val onToggleSign: (PlayerId) -> Unit = {},
    val onSave: () -> Unit = {},
)

package com.leclaude.skyjobar.feature.history

import com.leclaude.skyjobar.domain.model.GameEnd

/** Actions de l'écran Historique. */
data class HistoryActions(
    val onQuery: (String) -> Unit = {},
    val onFilter: (HistoryFilter) -> Unit = {},
    val onOpen: (Long) -> Unit = {},
    val onResume: (HistoryGameUi) -> Unit = {},
    val onDuplicate: (HistoryGameUi) -> Unit = {},
    val onConfirmEnd: (GameEnd) -> Unit = {},
    val onDismissEnd: () -> Unit = {},
    val onAskDelete: (Long) -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onDismissDelete: () -> Unit = {},
)

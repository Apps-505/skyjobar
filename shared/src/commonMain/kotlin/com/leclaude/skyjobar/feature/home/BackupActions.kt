package com.leclaude.skyjobar.feature.home

import com.leclaude.skyjobar.data.backup.ImportMode

/** Actions de l'accueil liées à la sauvegarde, à la restauration et à l'installation. */
data class BackupActions(
    val onExportToFolder: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onSnooze: () -> Unit = {},
    val onConfirmImport: (ImportMode) -> Unit = {},
    val onDismissImport: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onChooseAutoFile: () -> Unit = {},
    val onEnablePropose: () -> Unit = {},
    val onInstall: () -> Unit = {},
    val onStartWithout: () -> Unit = {},
    val onStorageWarningSeen: () -> Unit = {},
)

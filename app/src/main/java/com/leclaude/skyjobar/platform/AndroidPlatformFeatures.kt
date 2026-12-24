package com.leclaude.skyjobar.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Appli Android : sauvegarde automatique ; protection du stockage sans objet. */
class AndroidPlatformFeatures : PlatformFeatures {
    override val backupMode: BackupMode = BackupMode.AUTO
    override val storageProtected: StateFlow<Boolean?> = MutableStateFlow(null)
}

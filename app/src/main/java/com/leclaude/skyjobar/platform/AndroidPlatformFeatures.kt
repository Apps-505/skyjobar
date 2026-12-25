package com.leclaude.skyjobar.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Appli Android : sauvegarde automatique ; installation, protection du stockage et mise à jour sans objet. */
class AndroidPlatformFeatures : PlatformFeatures {
    override val backupMode: BackupMode = BackupMode.AUTO
    override val installOption: StateFlow<InstallOption> = MutableStateFlow(InstallOption.NONE)
    override val storageProtected: StateFlow<Boolean?> = MutableStateFlow(null)
    override val updateAvailable: StateFlow<Boolean> = MutableStateFlow(false)

    override fun install() = Unit

    override fun applyUpdate() = Unit
}

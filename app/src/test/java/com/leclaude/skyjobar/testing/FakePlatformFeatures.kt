package com.leclaude.skyjobar.testing

import com.leclaude.skyjobar.platform.BackupMode
import com.leclaude.skyjobar.platform.PlatformFeatures
import kotlinx.coroutines.flow.MutableStateFlow

/** Plateforme simulée : mode de sauvegarde au choix, protection du stockage modifiable par le test. */
class FakePlatformFeatures(override val backupMode: BackupMode = BackupMode.AUTO) : PlatformFeatures {
    override val storageProtected = MutableStateFlow<Boolean?>(null)
}

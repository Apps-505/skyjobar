package com.leclaude.skyjobar.testing

import com.leclaude.skyjobar.platform.BackupMode
import com.leclaude.skyjobar.platform.InstallOption
import com.leclaude.skyjobar.platform.PlatformFeatures
import kotlinx.coroutines.flow.MutableStateFlow

/** Plateforme simulée : mode de sauvegarde au choix, états modifiables par le test. */
class FakePlatformFeatures(override val backupMode: BackupMode = BackupMode.AUTO) : PlatformFeatures {
    override val installOption = MutableStateFlow(InstallOption.NONE)
    override val storageProtected = MutableStateFlow<Boolean?>(null)
    override val updateAvailable = MutableStateFlow(false)
    var installs = 0
    var updates = 0

    override fun install() {
        installs++
    }

    override fun applyUpdate() {
        updates++
    }
}

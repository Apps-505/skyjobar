@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.skyjobar.platform

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Version web : sauvegarde automatique si le navigateur sait réécrire un fichier, installation, mise à jour. */
class WebPlatformFeatures(private val scope: CoroutineScope = MainScope()) : PlatformFeatures {

    override val backupMode: BackupMode = if (skyjobarWeb.canAutoSave()) BackupMode.AUTO else BackupMode.PROPOSE

    private val install = MutableStateFlow(option(skyjobarWeb.installOption()))
    override val installOption: StateFlow<InstallOption> = install.asStateFlow()

    private val protected = MutableStateFlow<Boolean?>(null)
    override val storageProtected: StateFlow<Boolean?> = protected.asStateFlow()

    private val update = MutableStateFlow(false)
    override val updateAvailable: StateFlow<Boolean> = update.asStateFlow()

    init {
        scope.launch {
            while (true) install.value = option(skyjobarWeb.nextInstallOption().await<JsString>().toString())
        }
        scope.launch { update.value = skyjobarWeb.waitForUpdate().await<JsBoolean>().toBoolean() }
        scope.launch {
            protected.value = when (skyjobarWeb.persist().await<JsString>().toString()) {
                "yes" -> true
                "no" -> false
                else -> null
            }
        }
    }

    override fun install() {
        scope.launch { skyjobarWeb.install().await<JsAny?>() }
    }

    override fun applyUpdate() = skyjobarWeb.applyUpdate()

    private fun option(value: String): InstallOption = when (value) {
        "prompt" -> InstallOption.PROMPT
        "ios" -> InstallOption.IOS_INSTRUCTIONS
        else -> InstallOption.NONE
    }
}

package com.leclaude.skyjobar.platform

import kotlinx.coroutines.flow.StateFlow

/** Sauvegarde de fin de partie que permet la plateforme (voir docs/REGLES.md, partie 10). */
enum class BackupMode {
    /** Réécriture automatique d'un fichier choisi une fois : appli Android, Chrome, Edge. */
    AUTO,

    /** Sauvegarde proposée, un nouveau fichier à chaque fois : Safari, Firefox. */
    PROPOSE,
}

/** Installation de la version web sur l'écran d'accueil (voir docs/REGLES.md, partie 11). */
enum class InstallOption {
    /** Sans objet : appli Android, version web déjà installée, ou navigateur qui ne le permet pas. */
    NONE,

    /** Le navigateur propose l'installation (Chrome sur Android). */
    PROMPT,

    /** iPhone : installation à faire soi-même par « Partager › Sur l'écran d'accueil ». */
    IOS_INSTRUCTIONS,
}

/** Ce qui distingue l'appli Android de la version web, hors fichiers de sauvegarde. */
interface PlatformFeatures {
    val backupMode: BackupMode

    val installOption: StateFlow<InstallOption>

    /** Ouvre la proposition d'installation du navigateur ([InstallOption.PROMPT]). */
    fun install()

    /** Données protégées contre l'effacement par le navigateur ; null : sans objet ou pas encore connu. */
    val storageProtected: StateFlow<Boolean?>

    /** Une nouvelle version du site est prête. */
    val updateAvailable: StateFlow<Boolean>

    /** Recharge la page sur la nouvelle version. */
    fun applyUpdate()
}

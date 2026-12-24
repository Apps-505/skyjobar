package com.leclaude.skyjobar.platform

import kotlinx.coroutines.flow.StateFlow

/** Sauvegarde de fin de partie que permet la plateforme (voir docs/REGLES.md, partie 10). */
enum class BackupMode {
    /** Réécriture automatique d'un fichier choisi une fois : appli Android, Chrome, Edge. */
    AUTO,

    /** Sauvegarde proposée, un nouveau fichier à chaque fois : Safari, Firefox. */
    PROPOSE,
}

/** Ce qui distingue l'appli Android de la version web, hors fichiers de sauvegarde. */
interface PlatformFeatures {
    val backupMode: BackupMode

    /** Données protégées contre l'effacement par le navigateur ; null : sans objet ou pas encore connu. */
    val storageProtected: StateFlow<Boolean?>
}

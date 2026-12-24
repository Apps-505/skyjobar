package com.leclaude.skyjobar.feature.home

import androidx.compose.runtime.Composable

/**
 * Accès aux fichiers propres à la plateforme : choisir où enregistrer une sauvegarde, choisir un fichier à importer,
 * partager une copie, choisir le fichier de la sauvegarde automatique de fin de partie.
 *
 * @property requestAutoPermission version web : redemande au navigateur l'autorisation d'écrire dans le fichier
 *   automatique ; à appeler juste après un appui de l'utilisateur. Résultat : autorisation accordée ou non.
 */
class BackupLaunchers(
    val exportTo: (suggestedName: String) -> Unit,
    val import: () -> Unit,
    val share: (uri: String, title: String) -> Unit,
    val chooseAutoTarget: (suggestedName: String) -> Unit = {},
    val requestAutoPermission: (onResult: (Boolean) -> Unit) -> Unit = { it(true) },
)

/** [onExportTarget], [onImportSource] et [onAutoTarget] reçoivent l'adresse du fichier choisi. */
@Composable
expect fun rememberBackupLaunchers(
    onExportTarget: (String) -> Unit,
    onImportSource: (String) -> Unit,
    onAutoTarget: (String) -> Unit = {},
): BackupLaunchers

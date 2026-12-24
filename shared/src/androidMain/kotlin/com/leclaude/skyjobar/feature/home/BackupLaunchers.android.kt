package com.leclaude.skyjobar.feature.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.leclaude.skyjobar.data.backup.BACKUP_MIME_TYPE
import kotlinx.coroutines.launch

/**
 * Sélecteurs de documents Android (aucune permission) et feuille de partage. Le fichier de la sauvegarde automatique
 * garde son autorisation d'écriture après un redémarrage (autorisation persistante).
 */
@Composable
actual fun rememberBackupLaunchers(
    onExportTarget: (String) -> Unit,
    onImportSource: (String) -> Unit,
    onAutoTarget: (String) -> Unit,
): BackupLaunchers {
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) {
        it?.let { uri -> onExportTarget(uri.toString()) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { uri -> onImportSource(uri.toString()) }
    }
    val autoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) {
        it?.let { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (ignored: SecurityException) {
                // Autorisation non persistante : le fichier reste utilisable jusqu'au redémarrage.
            }
            onAutoTarget(uri.toString())
        }
    }
    return remember(exportLauncher, importLauncher, autoLauncher, context) {
        BackupLaunchers(
            exportTo = { name -> exportLauncher.launch(name) },
            // Certains gestionnaires de fichiers ne reconnaissent pas le type JSON : tous les fichiers sont proposés.
            import = { importLauncher.launch(arrayOf(BACKUP_MIME_TYPE, "*/*")) },
            share = { uri, title ->
                val send = Intent(Intent.ACTION_SEND)
                    .setType(BACKUP_MIME_TYPE)
                    .putExtra(Intent.EXTRA_STREAM, uri.toUri())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, title))
            },
            chooseAutoTarget = { name -> autoLauncher.launch(name) },
        )
    }
}

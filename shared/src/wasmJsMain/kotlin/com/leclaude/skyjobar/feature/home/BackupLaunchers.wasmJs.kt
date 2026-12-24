@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.skyjobar.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.leclaude.skyjobar.platform.skyjobarWeb
import kotlinx.coroutines.await
import kotlinx.coroutines.launch

/** Fichiers dans le navigateur (voir skyjobar-web.js) : choix ou téléchargement, choix d'un fichier, partage. */
@Composable
actual fun rememberBackupLaunchers(
    onExportTarget: (String) -> Unit,
    onImportSource: (String) -> Unit,
    onAutoTarget: (String) -> Unit,
): BackupLaunchers {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        BackupLaunchers(
            exportTo = { name ->
                scope.launch { skyjobarWeb.pickExport(name).await<JsString?>()?.let { onExportTarget(it.toString()) } }
            },
            import = {
                scope.launch { skyjobarWeb.pickImport().await<JsString?>()?.let { onImportSource(it.toString()) } }
            },
            share = { uri, title -> scope.launch { skyjobarWeb.share(uri, title).await<JsAny?>() } },
            chooseAutoTarget = { name ->
                scope.launch { skyjobarWeb.pickAuto(name).await<JsString?>()?.let { onAutoTarget(it.toString()) } }
            },
            requestAutoPermission = { onResult ->
                scope.launch { onResult(skyjobarWeb.requestAutoPermission().await<JsBoolean>().toBoolean()) }
            },
        )
    }
}

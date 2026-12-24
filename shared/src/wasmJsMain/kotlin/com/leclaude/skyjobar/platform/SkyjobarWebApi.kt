@file:OptIn(ExperimentalWasmJsInterop::class)

package com.leclaude.skyjobar.platform

import kotlin.js.Promise

/** Pont vers les API du navigateur, défini dans skyjobar-web.js (objet global `skyjobarWeb`). */
external interface SkyjobarWebApi : JsAny {
    fun canAutoSave(): Boolean

    fun pickExport(name: String): Promise<JsString?>

    fun pickAuto(name: String): Promise<JsString?>

    fun pickImport(): Promise<JsString?>

    fun write(id: String, text: String): Promise<JsString>

    fun requestAutoPermission(): Promise<JsBoolean>

    fun read(id: String): Promise<JsString?>

    fun shareable(text: String, name: String): String

    fun share(id: String, title: String): Promise<JsAny?>
}

/** L'objet global `skyjobarWeb` (chargé par index.html avant l'appli). */
external val skyjobarWeb: SkyjobarWebApi

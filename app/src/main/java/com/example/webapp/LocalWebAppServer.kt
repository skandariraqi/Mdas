package com.example.webapp

import android.content.Context

/**
 * Bundled Official Web App (PWA) asset loader for «مَدَى سَدْف ويب».
 * Loads the official PWA HTML/Manifest directly from app assets so users can preview
 * «مَدَى سَدْف ويب» seamlessly over an HTTPS origin without binding any local HTTP socket.
 */
class LocalWebAppServer(private val context: Context) {

    fun readWebAppHtml(): String =
        runCatching {
            context.assets.open("webapp/index.html").bufferedReader().use { it.readText() }
        }.getOrDefault("")

    fun readManifestJson(): String =
        runCatching {
            context.assets.open("webapp/manifest.webmanifest").bufferedReader().use { it.readText() }
        }.getOrDefault("")
}

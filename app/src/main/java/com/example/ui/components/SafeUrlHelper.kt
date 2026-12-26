package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Validates and safely opens external HTTPS links only.
 * Blocks unsafe URI schemes (javascript:, file:, content:, intent:, data:) to prevent phishing/injection.
 */
object SafeUrlHelper {

    fun sanitizeHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val normalized = if (!trimmed.contains("://")) "https://$trimmed" else trimmed
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (scheme != "https") return null
        if (host.isBlank() || host.contains(" ")) return null
        return uri.toString()
    }

    fun isSafeWebViewUrl(raw: String, officialWebUrl: String = "https://web.madasadaf.com"): Boolean {
        val uri = runCatching { Uri.parse(raw.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host?.lowercase() ?: return false
        if (scheme != "https") return false
        val officialHost = runCatching { Uri.parse(officialWebUrl).host?.lowercase() }.getOrNull()
        if (!officialHost.isNullOrBlank() && (host == officialHost || host.endsWith(".$officialHost"))) return true
        if (host == "meet.jit.si" || host.endsWith(".jit.si")) return true
        return false
    }

    fun openExternalHttpsUrl(
        context: Context,
        rawUrl: String,
        onError: (String) -> Unit
    ): Boolean {
        val safeUrl = sanitizeHttpsUrl(rawUrl)
        if (safeUrl == null) {
            onError("الرابط غير صالح؛ يُسمح فقط بروابط HTTPS الآمنة")
            return false
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            onError("تعذر فتح الرابط في المتصفح الخارجي")
            false
        }
    }
}

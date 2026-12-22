package com.example.blockify.ui

import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import org.json.JSONArray
import org.json.JSONObject

object ChromeLoginHelper {

    const val SPOTIFY_LOGIN_URL =
        "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"

    const val GITHUB_REPO_URL = "https://github.com/Aman-Kumar-Yadava/SpotiAman"
    const val GITHUB_ISSUES_URL = "https://github.com/Aman-Kumar-Yadava/SpotiAman/issues"
    const val GITHUB_RELEASES_URL = "https://github.com/Aman-Kumar-Yadava/SpotiAman/releases"

    private val SPOTIFY_COOKIE_URLS = listOf(
        "https://open.spotify.com",
        "https://accounts.spotify.com",
        "https://spotify.com"
    )

    private val VALID_COOKIE_NAME = Regex("""^[!#$%&'*+\-.^_`|~0-9A-Za-z]+$""")

    fun openExternalUrl(context: Context, url: String) {
        try {
            val parsed = Uri.parse(url.trim())
            val scheme = parsed.scheme?.lowercase()
            if (scheme != "https" && scheme != "http") return
            val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // No browser available
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareText(context: Context, subject: String, text: String): Boolean {
        return try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(send, subject))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openChromeLogin(context: Context, url: String = SPOTIFY_LOGIN_URL) {
        val colorParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(0xFF0A1817.toInt())
            .setNavigationBarColor(0xFF0A1817.toInt())
            .build()

        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(colorParams)
            .setShowTitle(true)
            .build()

        try {
            customTabsIntent.launchUrl(context, Uri.parse(url))
        } catch (_: Exception) {
            openExternalUrl(context, url)
        }
    }

    /**
     * Reads all live Spotify cookies currently stored in WebView's CookieManager.
     */
    fun getSpotifyCookieMap(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        try {
            val cm = CookieManager.getInstance()
            SPOTIFY_COOKIE_URLS.forEach { target ->
                val raw = cm.getCookie(target) ?: return@forEach
                raw.split(';').forEach { segment ->
                    val idx = segment.indexOf('=')
                    if (idx > 0) {
                        val name = segment.substring(0, idx).trim()
                        val value = segment.substring(idx + 1).trim()
                        if (name.isNotEmpty()) {
                            result[name] = value
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // WebView cookie storage unavailable
        }
        return result
    }

    /**
     * Returns true when WebView holds a live Spotify session cookie (`sp_dc`).
     */
    fun isSpotifyLoggedIn(): Boolean =
        !getSpotifyCookieMap()["sp_dc"].isNullOrBlank()

    /**
     * Exports live Spotify cookies as a Cookie-Editor compatible JSON array string.
     */
    fun exportSpotifyCookiesJson(cookies: Map<String, String> = getSpotifyCookieMap()): String {
        val arr = JSONArray()
        cookies.forEach { (name, value) ->
            arr.put(
                JSONObject().apply {
                    put("name", name)
                    put("value", value)
                    put("domain", ".spotify.com")
                    put("path", "/")
                    put("secure", true)
                    put("httpOnly", name == "sp_dc" || name == "sp_key")
                    put("sameSite", "lax")
                }
            )
        }
        return arr.toString(2)
    }

    /**
     * Exports live Spotify cookies as a semicolon-separated Cookie header string.
     */
    fun exportSpotifyCookiesHeader(cookies: Map<String, String> = getSpotifyCookieMap()): String {
        return cookies.entries.joinToString("; ") { (k, v) -> "$k=$v" }
    }

    /**
     * Injects Spotify authentication cookies into Android WebView's shared CookieManager.
     * Supports:
     * 1) Raw `sp_dc` value (e.g. `AQB...`)
     * 2) Semicolon-separated Cookie header (e.g. `sp_dc=AQB...; sp_key=...`)
     * 3) JSON array exported from Cookie-Editor (`[{"name":"sp_dc","value":"..."}]`)
     */
    fun injectSpotifyCookies(rawInput: String): Pair<Boolean, String> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return false to "Paste your sp_dc token, Cookie header, or JSON first"
        }

        val pairs = linkedMapOf<String, String>()

        if (trimmed.startsWith("[")) {
            try {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val value = obj.optString("value").trim()
                    if (name.isNotEmpty() && value.isNotEmpty()) {
                        pairs[name] = value
                    }
                }
            } catch (_: Exception) {
                return false to "Invalid JSON cookie export"
            }
        } else if (trimmed.contains('=')) {
            val cleaned = trimmed.removePrefix("Cookie:").removePrefix("cookie:").trim()
            cleaned.split(';').forEach { segment ->
                val idx = segment.indexOf('=')
                if (idx > 0) {
                    val name = segment.substring(0, idx).trim()
                    val value = segment.substring(idx + 1).trim().trim('"')
                    if (name.isNotEmpty() && value.isNotEmpty() &&
                        !name.equals("path", ignoreCase = true) &&
                        !name.equals("domain", ignoreCase = true) &&
                        !name.equals("expires", ignoreCase = true) &&
                        !name.equals("max-age", ignoreCase = true) &&
                        !name.equals("samesite", ignoreCase = true) &&
                        !name.equals("secure", ignoreCase = true) &&
                        !name.equals("httponly", ignoreCase = true)
                    ) {
                        pairs[name] = value
                    }
                }
            }
        } else {
            val bareToken = trimmed.replace("\\s+".toRegex(), "").trim('"')
            if (bareToken.length < 16) {
                return false to "That sp_dc token looks too short"
            }
            pairs["sp_dc"] = bareToken
        }

        if (pairs.isEmpty()) {
            return false to "Could not find any valid cookies to import"
        }

        return try {
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)

            var skippedInvalid = 0
            val importedNames = mutableSetOf<String>()
            pairs.forEach { (rawName, rawValue) ->
                val name = rawName.trim()
                val value = rawValue.replace("\r", "").replace("\n", "").replace(";", "").trim()
                if (!VALID_COOKIE_NAME.matches(name) || value.isEmpty()) {
                    skippedInvalid++
                    return@forEach
                }
                val httpOnly = if (name == "sp_dc" || name == "sp_key") "; HttpOnly" else ""
                val header = "$name=$value; Domain=.spotify.com; Path=/; Secure$httpOnly; SameSite=Lax"
                SPOTIFY_COOKIE_URLS.forEach { target ->
                    cookieManager.setCookie(target, header)
                }
                importedNames.add(name)
            }
            cookieManager.flush()
            val importedCount = importedNames.size
            if (importedCount <= 0) {
                return false to "No valid cookies passed safety validation"
            }

            if (importedNames.contains("sp_dc")) {
                true to "Spotify session imported ($importedCount cookie${if (importedCount == 1) "" else "s"}) — reloading"
            } else {
                true to "Imported $importedCount cookie(s), note: sp_dc was not found"
            }
        } catch (_: Exception) {
            false to "WebView cookie storage is unavailable on this device"
        }
    }

    fun requestPinWidget(context: Context, providerClass: Class<*>): Boolean {
        return try {
            val manager = AppWidgetManager.getInstance(context) ?: return false
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, providerClass)
            manager.requestPinAppWidget(provider, null, null)
        } catch (_: Exception) {
            false
        }
    }
}

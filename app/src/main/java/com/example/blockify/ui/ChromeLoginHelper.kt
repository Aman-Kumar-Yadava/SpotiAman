package com.example.blockify.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import org.json.JSONArray

object ChromeLoginHelper {

    const val SPOTIFY_LOGIN_URL =
        "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F"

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
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                // No browser installed
            }
        }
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
            return false to "Paste your sp_dc token or Cookie header first"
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

            val targets = listOf(
                "https://open.spotify.com",
                "https://accounts.spotify.com",
                "https://spotify.com"
            )
            pairs.forEach { (name, value) ->
                val httpOnly = if (name == "sp_dc" || name == "sp_key") "; HttpOnly" else ""
                val header = "$name=$value; Domain=.spotify.com; Path=/; Secure$httpOnly; SameSite=Lax"
                targets.forEach { target ->
                    cookieManager.setCookie(target, header)
                }
            }
            cookieManager.flush()

            if (pairs.containsKey("sp_dc")) {
                true to "Spotify session imported (${pairs.size} cookie${if (pairs.size == 1) "" else "s"}) — reloading"
            } else {
                true to "Imported ${pairs.size} cookie(s), note: sp_dc was not found"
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

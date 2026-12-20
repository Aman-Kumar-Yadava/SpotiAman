package com.example.blockify.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent

object ChromeLoginHelper {

    fun openChromeLogin(context: Context, url: String = "https://accounts.spotify.com/login") {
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
            // Fallback to default browser intent
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                // No browser installed
            }
        }
    }

    fun requestPinWidget(context: Context, providerClass: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClass)
        return manager.requestPinAppWidget(provider, null, null)
    }
}

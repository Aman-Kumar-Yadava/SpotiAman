package com.example.blockify.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import com.example.blockify.MainActivity
import com.example.blockify.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CloakAlias(
    val id: String,
    val label: String,
    val aliasClassName: String,
    val iconRes: Int
) {
    BLOCKIFY(
        id = "blockify",
        label = "Blockify",
        aliasClassName = "com.example.blockify.BlockifyAlias",
        iconRes = R.mipmap.ic_launcher
    ),
    CALCULATOR(
        id = "calculator",
        label = "Calculator",
        aliasClassName = "com.example.blockify.CalculatorAlias",
        iconRes = R.drawable.ic_cloak_calculator
    ),
    NOTES(
        id = "notes",
        label = "Notes",
        aliasClassName = "com.example.blockify.NotesAlias",
        iconRes = R.drawable.ic_cloak_notes
    ),
    CLOCK(
        id = "clock",
        label = "Clock",
        aliasClassName = "com.example.blockify.ClockAlias",
        iconRes = R.drawable.ic_cloak_clock
    ),
    FILES(
        id = "files",
        label = "Files",
        aliasClassName = "com.example.blockify.FilesAlias",
        iconRes = R.drawable.ic_cloak_files
    ),
    WEATHER(
        id = "weather",
        label = "Weather",
        aliasClassName = "com.example.blockify.WeatherAlias",
        iconRes = R.drawable.ic_cloak_weather
    );

    companion object {
        fun fromId(id: String?): CloakAlias =
            entries.firstOrNull { it.id == id } ?: BLOCKIFY
    }
}

data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val iconBitmap: Bitmap
)

object CloakManager {

    /**
     * Switches the real launcher icon & name via <activity-alias> entries.
     * Always enables the chosen alias first before disabling the others so the app never disappears.
     */
    fun applyLauncherCloak(context: Context, target: CloakAlias) {
        val pm = context.packageManager
        val targetComponent = ComponentName(context, target.aliasClassName)
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        CloakAlias.entries.forEach { alias ->
            if (alias != target) {
                pm.setComponentEnabledSetting(
                    ComponentName(context, alias.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    /**
     * Queries installed launcher apps (using Play-policy compliant <queries> MAIN/LAUNCHER filter)
     * and returns their real icon bitmaps and app labels so the user can clone any app's identity
     * as a pinned home-screen shortcut launching Blockify.
     */
    suspend fun loadInstalledApps(context: Context): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = try {
            pm.queryIntentActivities(intent, 0)
        } catch (_: Exception) {
            emptyList()
        }
        val seen = mutableSetOf<String>()
        resolveInfos
            .asSequence()
            .filter { info ->
                val pkg = info.activityInfo.packageName
                pkg != context.packageName && seen.add(pkg)
            }
            .mapNotNull { info ->
                try {
                    val label = info.loadLabel(pm).toString().trim().ifBlank { return@mapNotNull null }
                    val drawable = info.loadIcon(pm)
                    InstalledAppEntry(
                        packageName = info.activityInfo.packageName,
                        label = label,
                        iconBitmap = drawableToBitmap(drawable, 192)
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    /**
     * Pins a disguised home-screen shortcut wearing the chosen app's exact icon and name.
     */
    fun pinCloakedShortcut(
        context: Context,
        shortcutId: String,
        label: String,
        iconBitmap: Bitmap,
        onResult: (Boolean, String) -> Unit
    ) {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        if (shortcutManager == null || !shortcutManager.isRequestPinShortcutSupported) {
            onResult(false, "Your launcher does not support pinned shortcuts")
            return
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val shortcut = ShortcutInfo.Builder(context, "cloak_$shortcutId")
            .setShortLabel(label.take(24).ifBlank { "App" })
            .setLongLabel(label.take(40).ifBlank { "App" })
            .setIcon(Icon.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()

        val requested = shortcutManager.requestPinShortcut(shortcut, null)
        if (requested) {
            onResult(true, "Shortcut \"$label\" sent to your home screen")
        } else {
            onResult(false, "Could not request shortcut pin on this launcher")
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}

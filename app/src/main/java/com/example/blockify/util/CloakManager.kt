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
    val previewIconRes: Int
) {
    BLOCKIFY(
        id = "blockify",
        label = "Blockify",
        aliasClassName = "com.example.blockify.BlockifyAlias",
        // Use raster PNG for Compose painterResource (mipmap/ic_launcher is adaptive-icon XML on API 26+)
        previewIconRes = R.drawable.blockify_logo_mark
    ),
    CALCULATOR(
        id = "calculator",
        label = "Calculator",
        aliasClassName = "com.example.blockify.CalculatorAlias",
        previewIconRes = R.drawable.ic_cloak_calculator
    ),
    NOTES(
        id = "notes",
        label = "Notes",
        aliasClassName = "com.example.blockify.NotesAlias",
        previewIconRes = R.drawable.ic_cloak_notes
    ),
    CLOCK(
        id = "clock",
        label = "Clock",
        aliasClassName = "com.example.blockify.ClockAlias",
        previewIconRes = R.drawable.ic_cloak_clock
    ),
    FILES(
        id = "files",
        label = "Files",
        aliasClassName = "com.example.blockify.FilesAlias",
        previewIconRes = R.drawable.ic_cloak_files
    ),
    WEATHER(
        id = "weather",
        label = "Weather",
        aliasClassName = "com.example.blockify.WeatherAlias",
        previewIconRes = R.drawable.ic_cloak_weather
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
     * Always enables the target alias FIRST and verifies it succeeded before disabling any others,
     * so the app can never crash or lose its launcher entry.
     */
    fun applyLauncherCloak(context: Context, target: CloakAlias): Boolean {
        val pm = context.packageManager
        val targetComponent = ComponentName(context.packageName, target.aliasClassName)
        return try {
            val currentTargetState = pm.getComponentEnabledSetting(targetComponent)
            if (currentTargetState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            CloakAlias.entries.forEach { alias ->
                if (alias != target) {
                    val otherComponent = ComponentName(context.packageName, alias.aliasClassName)
                    try {
                        val otherState = pm.getComponentEnabledSetting(otherComponent)
                        val shouldDisable = when {
                            otherState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                            otherState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && alias == CloakAlias.BLOCKIFY -> true
                            else -> false
                        }
                        if (shouldDisable) {
                            pm.setComponentEnabledSetting(
                                otherComponent,
                                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                                PackageManager.DONT_KILL_APP
                            )
                        }
                    } catch (_: Exception) {
                        // Ignore individual alias failures on restricted OEM launchers
                    }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Queries installed launcher apps (using Play-policy compliant <queries> MAIN/LAUNCHER filter)
     * and returns lightweight icon thumbnails (96x96) and app labels to avoid OOM on devices with many apps.
     */
    suspend fun loadInstalledApps(context: Context): List<InstalledAppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = try {
            pm.queryIntentActivities(intent, 0)
        } catch (_: Throwable) {
            emptyList()
        }
        val seen = mutableSetOf<String>()
        resolveInfos
            .asSequence()
            .filter { info ->
                val pkg = info.activityInfo?.packageName ?: return@filter false
                pkg != context.packageName && seen.add(pkg)
            }
            .mapNotNull { info ->
                try {
                    val pkg = info.activityInfo.packageName
                    val label = info.loadLabel(pm).toString().trim().ifBlank { return@mapNotNull null }
                    val drawable = info.loadIcon(pm) ?: return@mapNotNull null
                    val thumb = drawableToBitmap(drawable, 96) ?: return@mapNotNull null
                    InstalledAppEntry(
                        packageName = pkg,
                        label = label,
                        iconBitmap = thumb
                    )
                } catch (_: Throwable) {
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
        packageName: String,
        shortcutId: String,
        label: String,
        fallbackBitmap: Bitmap,
        onResult: (Boolean, String) -> Unit
    ) {
        try {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            if (shortcutManager == null || !shortcutManager.isRequestPinShortcutSupported) {
                onResult(false, "Your launcher does not support pinned shortcuts")
                return
            }

            // Re-render crisp 192px icon directly from the target app when pinning; fallback to cached thumbnail
            val pinBitmap = try {
                val appIcon = context.packageManager.getApplicationIcon(packageName)
                drawableToBitmap(appIcon, 192) ?: fallbackBitmap
            } catch (_: Throwable) {
                fallbackBitmap
            }

            if (pinBitmap.isRecycled) {
                onResult(false, "Could not read app icon — please try again")
                return
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val safeId = shortcutId.replace(Regex("[^a-zA-Z0-9_]"), "_").take(48).ifBlank { "app" }
            val safeShort = label.trim().take(24).ifBlank { "App" }
            val safeLong = label.trim().take(40).ifBlank { "App" }

            val shortcut = ShortcutInfo.Builder(context, "cloak_$safeId")
                .setShortLabel(safeShort)
                .setLongLabel(safeLong)
                .setIcon(Icon.createWithBitmap(pinBitmap))
                .setIntent(launchIntent)
                .build()

            val requested = shortcutManager.requestPinShortcut(shortcut, null)
            if (requested) {
                onResult(true, "Shortcut \"$safeShort\" sent to your home screen")
            } else {
                onResult(false, "Could not request shortcut pin on this launcher")
            }
        } catch (_: Exception) {
            onResult(false, "Could not create shortcut on this device")
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap? {
        return try {
            val safeSize = sizePx.coerceIn(32, 256)
            val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }
}

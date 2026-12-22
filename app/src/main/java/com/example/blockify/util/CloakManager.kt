package com.example.blockify.util

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.example.blockify.MainActivity
import com.example.blockify.R
import kotlin.system.exitProcess

enum class CloakAlias(
    val id: String,
    val label: String,
    val aliasClassName: String,
    val previewIconRes: Int
) {
    BLOCKIFY(
        id = "blockify",
        label = "SpotiAman",
        aliasClassName = "com.example.blockify.BlockifyAlias",
        // Use raster PNG for Compose painterResource (mipmap/ic_launcher is adaptive-icon XML on API 26+)
        previewIconRes = R.drawable.blockify_logo_mark
    ),
    SPOTIFY(
        id = "spotify",
        label = "Spotify",
        aliasClassName = "com.example.blockify.SpotifyAlias",
        previewIconRes = R.drawable.ic_cloak_spotify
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

object CloakManager {

    /**
     * Switches the real launcher icon & name via <activity-alias> entries.
     * Always enables the target alias FIRST before disabling others so the app
     * can never lose its launcher entry.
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

    /** Renders a built-in CloakAlias icon (supports both PNG and vector drawables) as a Bitmap. */
    fun loadAliasIconBitmap(context: Context, alias: CloakAlias): Bitmap? {
        return try {
            val drawable = ContextCompat.getDrawable(context, alias.previewIconRes) ?: return null
            drawableToBitmap(drawable, 128)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Updates Android's Recent Apps / App Switcher icon & title dynamically so the app
     * wears the applied cloak name and icon immediately after restart.
     */
    @Suppress("DEPRECATION")
    fun applyTaskDescription(activity: Activity, label: String, iconBitmap: Bitmap?) {
        try {
            val safeLabel = label.trim().ifBlank { activity.getString(R.string.app_name) }
            val safeIcon = iconBitmap?.takeIf { !it.isRecycled }
            val taskDesc = ActivityManager.TaskDescription(safeLabel, safeIcon)
            activity.setTaskDescription(taskDesc)
        } catch (_: Exception) {
            // Graceful no-op on OEM ROMs restricting TaskDescription customization
        }
    }

    /**
     * Cleanly restarts the app launching the newly active launcher alias so the updated
     * launcher icon, name, and Recents task description take effect immediately.
     */
    fun restartApp(activity: Activity, targetAlias: CloakAlias) {
        try {
            val relaunch = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(activity.packageName, targetAlias.aliasClassName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            activity.startActivity(relaunch)
        } catch (_: Exception) {
            val fallback = Intent(activity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            runCatching { activity.startActivity(fallback) }
        }
        activity.finishAffinity()
        exitProcess(0)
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

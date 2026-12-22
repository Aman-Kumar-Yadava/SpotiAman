package com.example.blockify.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils

/**
 * Renders rich album-art-tinted gradient backgrounds with soft ambient glow orbs
 * for Android RemoteViews home screen widgets. Cached strictly per artwork palette
 * and dimensions so zero unnecessary bitmaps are re-rendered during playback.
 */
object WidgetVisuals {

    @Volatile
    private var lastCardKey: String = ""
    @Volatile
    private var cachedCardBitmap: Bitmap? = null

    @Volatile
    private var lastPillKey: String = ""
    @Volatile
    private var cachedPillBitmap: Bitmap? = null

    @Volatile
    private var lastTileKey: String = ""
    @Volatile
    private var cachedTileBitmap: Bitmap? = null

    fun renderGradientCard(
        widthPx: Int,
        heightPx: Int,
        radiusPx: Float,
        darkColor: Int,
        midColor: Int,
        accentColor: Int,
        isPlaying: Boolean,
        cacheSlot: String
    ): Bitmap {
        val stateFlag = if (isPlaying) 1 else 0
        val key = "$cacheSlot|$widthPx|$heightPx|$darkColor|$midColor|$accentColor|$stateFlag"
        val existing = when (cacheSlot) {
            "pill" -> if (lastPillKey == key) cachedPillBitmap else null
            "tile" -> if (lastTileKey == key) cachedTileBitmap else null
            else -> if (lastCardKey == key) cachedCardBitmap else null
        }
        if (existing != null && !existing.isRecycled) return existing

        val w = widthPx.coerceAtLeast(64)
        val h = heightPx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(1f, 1f, w - 1f, h - 1f)

        val deepAnchor = ColorUtils.blendARGB(darkColor, Color.BLACK, 0.35f)
        val richEnd = ColorUtils.blendARGB(midColor, accentColor, 0.16f)

        // 1. Base diagonal multi-stop gradient
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(deepAnchor, darkColor, richEnd),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, basePaint)

        // Clip glows cleanly inside rounded card
        val clipPath = Path().apply {
            addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 2. Soft luminous ambient glow orb
        val glowAlpha = if (isPlaying) 98 else 56
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.84f, h * 0.22f, maxOf(w, h) * 0.72f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(accentColor, glowAlpha),
                    ColorUtils.setAlphaComponent(midColor, 28),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)

        // 3. Subtle secondary cool undertone at bottom-left for depth
        val subGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.12f, h * 0.96f, maxOf(w, h) * 0.55f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(midColor, 72),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, subGlowPaint)

        // 4. Delicate top frosted sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.42f,
                intArrayOf(
                    Color.argb(34, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h * 0.42f, sheenPaint)
        canvas.restore()

        // 5. Crisp subtle glass rim stroke
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(72, 255, 255, 255),
                    ColorUtils.setAlphaComponent(accentColor, 66),
                    Color.argb(26, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, strokePaint)

        when (cacheSlot) {
            "pill" -> {
                lastPillKey = key
                cachedPillBitmap = bmp
            }
            "tile" -> {
                lastTileKey = key
                cachedTileBitmap = bmp
            }
            else -> {
                lastCardKey = key
                cachedCardBitmap = bmp
            }
        }
        return bmp
    }
}

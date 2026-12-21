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
import kotlin.math.PI
import kotlin.math.sin

/**
 * Renders rich album-art-tinted gradient backgrounds, ambient glow orbs,
 * animated wave-flow progress bars, and compact traveling equalizer bars
 * for Android RemoteViews home screen widgets.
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
        wavePhase: Float,
        isPlaying: Boolean,
        cacheSlot: String
    ): Bitmap {
        val bucket = if (isPlaying) ((wavePhase / (PI * 2f).toFloat()) * 6f).toInt() else -1
        val key = "$cacheSlot|$widthPx|$heightPx|$darkColor|$midColor|$accentColor|$bucket"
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
        val richEnd = ColorUtils.blendARGB(midColor, accentColor, 0.14f)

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

        // Clip subsequent glows cleanly inside rounded card
        val clipPath = Path().apply {
            addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 2. Soft breathing ambient glow orb shifting gently with wave phase
        val shiftX = if (isPlaying) sin(wavePhase.toDouble()).toFloat() * (w * 0.08f) else 0f
        val glowCenterX = w * 0.84f + shiftX
        val glowCenterY = h * 0.22f
        val glowRadius = maxOf(w, h) * 0.72f
        val glowAlpha = if (isPlaying) 92 else 58
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                glowCenterX, glowCenterY, glowRadius,
                intArrayOf(
                    ColorUtils.setAlphaComponent(accentColor, glowAlpha),
                    ColorUtils.setAlphaComponent(midColor, 26),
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
                    ColorUtils.setAlphaComponent(midColor, 68),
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

    /**
     * Renders a luminous sine-wave flow progress track (active wave up to [progressFraction],
     * translucent track ahead, glowing playhead dot). Relaxes flat when paused.
     */
    fun renderWaveProgress(
        widthPx: Int,
        heightPx: Int,
        progressFraction: Float,
        phase: Float,
        accentColor: Int,
        isPlaying: Boolean
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(20)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val midY = h / 2f
        val pad = h * 0.34f
        val startX = pad
        val endX = w - pad
        val usableW = (endX - startX).coerceAtLeast(1f)
        val progress = progressFraction.coerceIn(0.02f, 1f)
        val headX = startX + usableW * progress

        // Translucent unfilled track ahead of playhead
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(72, 255, 255, 255)
            strokeWidth = h * 0.17f
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        canvas.drawLine(headX, midY, endX, midY, trackPaint)

        // Build flowing wave path from startX -> headX
        val amplitude = if (isPlaying) h * 0.24f else 0f
        val wavePath = Path()
        val freq = 0.085f
        val steps = 48
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = startX + (headX - startX) * t
            val envelope = sin(t * PI).toFloat().coerceIn(0.2f, 1f)
            val y = midY + sin((x * freq - phase * 2.2f).toDouble()).toFloat() * amplitude * envelope
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }

        val waveShader = LinearGradient(
            startX, 0f, headX.coerceAtLeast(startX + 1f), 0f,
            intArrayOf(
                ColorUtils.blendARGB(accentColor, Color.WHITE, 0.28f),
                Color.WHITE
            ),
            null,
            Shader.TileMode.CLAMP
        )

        // Soft glowing halo underneath the wave
        if (isPlaying) {
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = waveShader
                alpha = 90
                strokeWidth = h * 0.42f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
            }
            canvas.drawPath(wavePath, haloPaint)
        }

        // Crisp luminous wave ribbon
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = waveShader
            strokeWidth = h * 0.20f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
        }
        canvas.drawPath(wavePath, activePaint)

        // Glowing playhead thumb
        if (isPlaying) {
            val thumbGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(accentColor, 120)
            }
            canvas.drawCircle(headX, midY, h * 0.40f, thumbGlow)
        }
        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        canvas.drawCircle(headX, midY, h * 0.24f, thumbPaint)
        return bmp
    }

    /**
     * Renders 5 crisp vertical equalizer bars flowing in a traveling sine wave while playing.
     */
    fun renderEqWaveBars(
        widthPx: Int,
        heightPx: Int,
        phase: Float,
        accentColor: Int,
        isPlaying: Boolean
    ): Bitmap {
        val w = widthPx.coerceAtLeast(48)
        val h = heightPx.coerceAtLeast(24)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val barCount = 5
        val gap = w * 0.11f
        val barW = ((w - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        val maxH = h * 0.88f
        val minH = h * 0.22f
        val centerY = h / 2f

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.WHITE,
                    ColorUtils.blendARGB(accentColor, Color.WHITE, 0.2f)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }

        val calmHeights = floatArrayOf(0.32f, 0.50f, 0.38f, 0.58f, 0.30f)
        for (i in 0 until barCount) {
            val norm = if (isPlaying) {
                val s = (sin((phase * 1.9f + i * 0.92f).toDouble()) + 1.0) / 2.0
                (0.24 + s * 0.76).toFloat()
            } else {
                calmHeights[i]
            }
            val bh = (minH + (maxH - minH) * norm).coerceIn(minH, maxH)
            val left = i * (barW + gap)
            val top = centerY - bh / 2f
            val rect = RectF(left, top, left + barW, top + bh)
            canvas.drawRoundRect(rect, barW / 2f, barW / 2f, barPaint)
        }
        return bmp
    }
}

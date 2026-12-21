package com.example.blockify.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blockify.R
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.media.PlaybackBus
import com.example.blockify.ui.ChromeLoginHelper
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.widgets.AdShieldStatsWidget
import com.example.blockify.widgets.ControlPillWidget
import com.example.blockify.widgets.MiniPlayerWidget
import com.example.blockify.widgets.MusicBarWidget
import com.example.blockify.widgets.NowPlayingCardWidget
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WidgetsGalleryTabContent(
    uiState: BlockifyUiState
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val snapshot by PlaybackBus.snapshot.collectAsStateWithLifecycle()
    val coverBitmap = snapshot.artworkBitmap
    val darkColor = Color(snapshot.dominantDarkColor)
    val midColor = Color(snapshot.dominantMidColor)
    val accentColor = Color(snapshot.accentColor)
    val deepAnchor = lerp(darkColor, Color.Black, 0.35f)
    val displayTitle = snapshot.title.ifBlank { uiState.nowPlayingTitle }
    val displayArtist = snapshot.artist.ifBlank { uiState.nowPlayingArtist }
    val cardShape = RoundedCornerShape(22.dp)

    // Smooth continuous wave-flow animation phase for in-app previews
    val infinite = rememberInfiniteTransition(label = "widget_wave_flow")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val borderBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.28f),
            accentColor.copy(alpha = 0.32f),
            Color.White.copy(alpha = 0.10f)
        )
    )

    fun Modifier.premiumCardBackground(shape: RoundedCornerShape): Modifier =
        this
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(deepAnchor, darkColor, lerp(midColor, accentColor, 0.14f))
                )
            )
            .drawBehind {
                val shift = if (snapshot.isPlaying) sin(wavePhase.toDouble()).toFloat() * size.width * 0.08f else 0f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (snapshot.isPlaying) 0.34f else 0.20f),
                            midColor.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.84f + shift, size.height * 0.2f),
                        radius = maxOf(size.width, size.height) * 0.72f
                    )
                )
            }
            .border(1.dp, borderBrush, shape)

    Text(
        text = "5 Home Screen Widgets",
        style = MaterialTheme.typography.titleMedium,
        color = palette.textSecondary
    )
    Text(
        text = "Adaptive album-art gradients with live wave-flow animation. Displays song info and playback controls only.",
        style = MaterialTheme.typography.bodySmall,
        color = palette.textMuted
    )

    // 1. Mini Player (2x1)
    WidgetPreviewWrapper(
        title = "Mini Player • 2×1",
        subtitle = "Gradient pill with wave bars & play controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, MiniPlayerWidget::class.java) },
        testTag = "pin_widget_mini"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .premiumCardBackground(cardShape)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 42.dp, radiusFraction = 0.2f)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayTitle, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(6.dp))
            WaveEqBars(phase = wavePhase, accent = accentColor, isPlaying = snapshot.isPlaying, width = 18.dp, height = 16.dp)
            Spacer(modifier = Modifier.width(8.dp))
            PlayCircle(snapshot.isPlaying, 36.dp, glyphColor = deepAnchor)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }

    // 2. Music Bar (4x1)
    WidgetPreviewWrapper(
        title = "Music Bar • 4×1",
        subtitle = "Full bar with live wave equalizer & transport",
        onPin = { ChromeLoginHelper.requestPinWidget(context, MusicBarWidget::class.java) },
        testTag = "pin_widget_bar"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .premiumCardBackground(cardShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 48.dp, radiusFraction = 0.2f)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            WaveEqBars(phase = wavePhase, accent = accentColor, isPlaying = snapshot.isPlaying, width = 22.dp, height = 18.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(4.dp))
            PlayCircle(snapshot.isPlaying, 40.dp, glyphColor = deepAnchor)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }

    // 3. Now Playing (4x2)
    WidgetPreviewWrapper(
        title = "Now Playing • 4×2",
        subtitle = "Glowing wave-flow progress bar, timestamps & controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, NowPlayingCardWidget::class.java) },
        testTag = "pin_widget_card"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .premiumCardBackground(cardShape)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetArtThumb(coverBitmap, 60.dp, radiusFraction = 0.2f)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(8.dp))
                WaveEqBars(phase = wavePhase, accent = accentColor, isPlaying = snapshot.isPlaying, width = 26.dp, height = 20.dp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            WaveFlowProgressTrack(
                progress = if (snapshot.durationMs > 0L) snapshot.progressFraction else if (snapshot.isPlaying) 0.44f else 0.25f,
                phase = wavePhase,
                accent = accentColor,
                isPlaying = snapshot.isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    PlaybackBus.formatDurationMs(snapshot.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    PlaybackBus.formatDurationMs(snapshot.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(24.dp))
                PlayCircle(snapshot.isPlaying, 46.dp, glyphColor = deepAnchor)
                Spacer(modifier = Modifier.width(24.dp))
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
    }

    // 4. Album Tile (2x2)
    WidgetPreviewWrapper(
        title = "Album Tile • 2×2",
        subtitle = "Square album art card with wave equalizer & controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, AdShieldStatsWidget::class.java) },
        testTag = "pin_widget_shield"
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .width(168.dp)
                    .premiumCardBackground(cardShape)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WidgetArtThumb(coverBitmap, 64.dp, radiusFraction = 0.2f)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = displayArtist,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                WaveEqBars(phase = wavePhase, accent = accentColor, isPlaying = snapshot.isPlaying, width = 28.dp, height = 14.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    PlayCircle(snapshot.isPlaying, 38.dp, glyphColor = deepAnchor)
                    Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }

    // 5. Control Pill (3x1)
    WidgetPreviewWrapper(
        title = "Control Pill • 3×1",
        subtitle = "Minimal gradient capsule remote with wave indicator",
        onPin = { ChromeLoginHelper.requestPinWidget(context, ControlPillWidget::class.java) },
        testTag = "pin_widget_pill"
    ) {
        val pillShape = RoundedCornerShape(40.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .premiumCardBackground(pillShape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 38.dp, radiusFraction = 0.5f)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            PlayCircle(snapshot.isPlaying, 40.dp, glyphColor = deepAnchor)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            WaveEqBars(phase = wavePhase, accent = accentColor, isPlaying = snapshot.isPlaying, width = 20.dp, height = 16.dp)
        }
    }
}

@Composable
private fun WaveFlowProgressTrack(
    progress: Float,
    phase: Float,
    accent: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val pad = size.height * 0.3f
        val startX = pad
        val endX = size.width - pad
        val headX = startX + (endX - startX) * progress.coerceIn(0.02f, 1f)

        // Inactive track ahead
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(headX, midY),
            end = Offset(endX, midY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        val path = Path()
        val amp = if (isPlaying) size.height * 0.24f else 0f
        val steps = 44
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = startX + (headX - startX) * t
            val env = sin(t * PI).toFloat().coerceIn(0.2f, 1f)
            val y = midY + sin((x * 0.06f - phase * 2f).toDouble()).toFloat() * amp * env
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val activeBrush = Brush.horizontalGradient(
            listOf(lerp(accent, Color.White, 0.25f), Color.White),
            startX = startX,
            endX = headX.coerceAtLeast(startX + 1f)
        )
        if (isPlaying) {
            drawPath(
                path = path,
                brush = activeBrush,
                alpha = 0.36f,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawPath(
            path = path,
            brush = activeBrush,
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (isPlaying) {
            drawCircle(color = accent.copy(alpha = 0.45f), radius = 7.dp.toPx(), center = Offset(headX, midY))
        }
        drawCircle(color = Color.White, radius = 4.2.dp.toPx(), center = Offset(headX, midY))
    }
}

@Composable
private fun WaveEqBars(
    phase: Float,
    accent: Color,
    isPlaying: Boolean,
    width: Dp,
    height: Dp
) {
    Canvas(modifier = Modifier.size(width, height)) {
        val barCount = 5
        val gap = size.width * 0.11f
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val maxH = size.height * 0.88f
        val minH = size.height * 0.24f
        val centerY = size.height / 2f
        val calm = floatArrayOf(0.32f, 0.50f, 0.38f, 0.58f, 0.30f)
        val brush = Brush.verticalGradient(listOf(Color.White, lerp(accent, Color.White, 0.2f)))
        for (i in 0 until barCount) {
            val norm = if (isPlaying) {
                ((sin((phase * 1.8f + i * 0.9f).toDouble()) + 1.0) / 2.0 * 0.76 + 0.24).toFloat()
            } else {
                calm[i]
            }
            val bh = (minH + (maxH - minH) * norm).coerceIn(minH, maxH)
            drawRoundRect(
                brush = brush,
                topLeft = Offset(i * (barW + gap), centerY - bh / 2f),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun WidgetPreviewWrapper(
    title: String,
    subtitle: String,
    onPin: () -> Unit,
    testTag: String,
    preview: @Composable () -> Unit
) {
    val palette = LocalBlockifyPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape((palette.cardRadius - 2.dp).coerceAtLeast(14.dp)),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                Button(
                    onClick = onPin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.bg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag(testTag)
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pin", style = MaterialTheme.typography.labelLarge)
                }
            }
            preview()
        }
    }
}

@Composable
private fun WidgetArtThumb(coverBitmap: Bitmap?, sizeDp: Dp, radiusFraction: Float = 0.2f) {
    val palette = LocalBlockifyPalette.current
    val clipShape = if (radiusFraction >= 0.5f) CircleShape else RoundedCornerShape(sizeDp * radiusFraction)
    if (coverBitmap != null && !coverBitmap.isRecycled) {
        Image(
            bitmap = coverBitmap.asImageBitmap(),
            contentDescription = "Song cover art",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp)
                .clip(clipShape)
                .background(palette.surfaceHigh)
        )
    } else {
        Image(
            painter = painterResource(R.drawable.ic_cover_placeholder),
            contentDescription = "Song cover placeholder",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp)
                .clip(clipShape)
                .background(palette.surfaceHigh)
        )
    }
}

@Composable
private fun PlayCircle(isPlaying: Boolean, sizeDp: Dp, glyphColor: Color) {
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = glyphColor,
            modifier = Modifier.size(sizeDp * 0.58f)
        )
    }
}

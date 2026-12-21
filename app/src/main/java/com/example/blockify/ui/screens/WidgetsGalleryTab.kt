package com.example.blockify.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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

@Composable
fun WidgetsGalleryTabContent(
    uiState: BlockifyUiState
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val snapshot by PlaybackBus.snapshot.collectAsStateWithLifecycle()
    val coverBitmap = snapshot.artworkBitmap
    val widgetCardColor = Color(snapshot.dominantDarkColor)
    val widgetBorder = Color.White.copy(alpha = 0.1f)
    val displayTitle = snapshot.title.ifBlank { uiState.nowPlayingTitle }
    val displayArtist = snapshot.artist.ifBlank { uiState.nowPlayingArtist }
    val cardShape = RoundedCornerShape(22.dp)

    Text(
        text = "5 Home Screen Widgets",
        style = MaterialTheme.typography.titleMedium,
        color = palette.textSecondary
    )
    Text(
        text = "Clean, resizable media widgets tinted to your current album cover. Displays song info and playback controls only.",
        style = MaterialTheme.typography.bodySmall,
        color = palette.textMuted
    )

    // 1. Mini Player (2x1)
    WidgetPreviewWrapper(
        title = "Mini Player • 2×1",
        subtitle = "Resizable from compact pill to full bar",
        onPin = { ChromeLoginHelper.requestPinWidget(context, MiniPlayerWidget::class.java) },
        testTag = "pin_widget_mini"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(widgetCardColor)
                .border(1.dp, widgetBorder, cardShape)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 42.dp, radiusFraction = 0.18f)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayTitle, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            PlayCircle(snapshot.isPlaying, 36.dp, glyphColor = widgetCardColor)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }

    // 2. Music Bar (4x1)
    WidgetPreviewWrapper(
        title = "Music Bar • 4×1",
        subtitle = "Song cover art with prev, play & next controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, MusicBarWidget::class.java) },
        testTag = "pin_widget_bar"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(widgetCardColor)
                .border(1.dp, widgetBorder, cardShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 48.dp, radiusFraction = 0.18f)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(displayTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(6.dp))
            PlayCircle(snapshot.isPlaying, 40.dp, glyphColor = widgetCardColor)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }

    // 3. Now Playing (4x2)
    WidgetPreviewWrapper(
        title = "Now Playing • 4×2",
        subtitle = "Album art, progress bar, timestamps & transport",
        onPin = { ChromeLoginHelper.requestPinWidget(context, NowPlayingCardWidget::class.java) },
        testTag = "pin_widget_card"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(widgetCardColor)
                .border(1.dp, widgetBorder, cardShape)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetArtThumb(coverBitmap, 60.dp, radiusFraction = 0.18f)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(displayArtist, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { if (snapshot.durationMs > 0L) snapshot.progressPercent / 100f else if (snapshot.isPlaying) 0.42f else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.22f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    PlaybackBus.formatDurationMs(snapshot.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    PlaybackBus.formatDurationMs(snapshot.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f)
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
                PlayCircle(snapshot.isPlaying, 46.dp, glyphColor = widgetCardColor)
                Spacer(modifier = Modifier.width(24.dp))
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
    }

    // 4. Album Tile (2x2)
    WidgetPreviewWrapper(
        title = "Album Tile • 2×2",
        subtitle = "Square album art player with playback controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, AdShieldStatsWidget::class.java) },
        testTag = "pin_widget_shield"
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .width(164.dp)
                    .clip(cardShape)
                    .background(widgetCardColor)
                    .border(1.dp, widgetBorder, cardShape)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WidgetArtThumb(coverBitmap, 64.dp, radiusFraction = 0.18f)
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
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    PlayCircle(snapshot.isPlaying, 38.dp, glyphColor = widgetCardColor)
                    Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }

    // 5. Control Pill (3x1)
    WidgetPreviewWrapper(
        title = "Control Pill • 3×1",
        subtitle = "Minimal capsule remote with evenly spaced buttons",
        onPin = { ChromeLoginHelper.requestPinWidget(context, ControlPillWidget::class.java) },
        testTag = "pin_widget_pill"
    ) {
        val pillShape = RoundedCornerShape(40.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillShape)
                .background(widgetCardColor)
                .border(1.dp, widgetBorder, pillShape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 38.dp, radiusFraction = 0.5f)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            PlayCircle(snapshot.isPlaying, 40.dp, glyphColor = widgetCardColor)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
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
private fun WidgetArtThumb(coverBitmap: Bitmap?, sizeDp: Dp, radiusFraction: Float = 0.18f) {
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

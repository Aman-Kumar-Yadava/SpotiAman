package com.example.blockify.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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

    Text(
        text = "5 Home Screen Widgets",
        style = MaterialTheme.typography.titleMedium,
        color = palette.textSecondary
    )
    Text(
        text = "All widgets display the live song cover art (never the app icon) and follow your active ${uiState.selectedTheme.displayName} theme.",
        style = MaterialTheme.typography.bodySmall,
        color = palette.textMuted
    )

    // 1. Compact Mini Player (2x1)
    WidgetPreviewWrapper(
        title = "Mini Player • 2×1",
        subtitle = "Compact cover art, play/pause & skip controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, MiniPlayerWidget::class.java) },
        testTag = "pin_widget_mini"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(palette.cardRadius))
                .background(Brush.horizontalGradient(listOf(palette.bg, palette.surfaceHigh)))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 38.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(uiState.nowPlayingTitle, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(uiState.nowPlayingArtist, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PlayCircle(uiState.isPlaying, 34.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
        }
    }

    // 2. Classic Music Bar (4x1)
    WidgetPreviewWrapper(
        title = "Music Bar • 4×1",
        subtitle = "Song cover art, live blocked badge & full transport",
        onPin = { ChromeLoginHelper.requestPinWidget(context, MusicBarWidget::class.java) },
        testTag = "pin_widget_bar"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(palette.cardRadius))
                .background(Brush.horizontalGradient(listOf(palette.bg, palette.surfaceHigh)))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtThumb(coverBitmap, 44.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(uiState.nowPlayingTitle, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(uiState.nowPlayingArtist, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(palette.primary.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("${uiState.totalBlockedCount}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(4.dp))
            PlayCircle(uiState.isPlaying, 36.dp)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
        }
    }

    // 3. Deluxe Now Playing Card (4x2)
    WidgetPreviewWrapper(
        title = "Now Playing Card • 4×2",
        subtitle = "Full card with cover art, progress bar & controls",
        onPin = { ChromeLoginHelper.requestPinWidget(context, NowPlayingCardWidget::class.java) },
        testTag = "pin_widget_card"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(palette.cardRadius))
                .background(Brush.linearGradient(listOf(palette.bg, palette.surfaceHigh)))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WidgetArtThumb(coverBitmap, 56.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(palette.primary.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (uiState.isCurrentSiteProtected) "AD-FREE • ${uiState.totalBlockedCount} BLOCKED" else "SHIELD PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(uiState.nowPlayingTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(uiState.nowPlayingArtist, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { if (snapshot.durationMs > 0L) snapshot.progressPercent / 100f else if (uiState.isPlaying) 0.42f else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.primary,
                trackColor = Color.White.copy(alpha = 0.16f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(18.dp))
                PlayCircle(uiState.isPlaying, 42.dp)
                Spacer(modifier = Modifier.width(18.dp))
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(24.dp))
            }
        }
    }

    // 4. Ad Shield Stats Tile (2x2)
    WidgetPreviewWrapper(
        title = "Ad Shield Stats • 2×2",
        subtitle = "Song cover thumbnail, live counter & shield toggle",
        onPin = { ChromeLoginHelper.requestPinWidget(context, AdShieldStatsWidget::class.java) },
        testTag = "pin_widget_shield"
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .width(172.dp)
                    .clip(RoundedCornerShape(palette.cardRadius))
                    .background(Brush.linearGradient(listOf(palette.bg, palette.surfaceHigh)))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        WidgetArtThumb(coverBitmap, 26.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = uiState.nowPlayingTitle.ifBlank { "Ad Shield" },
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (uiState.isCurrentSiteProtected) "ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "${uiState.totalBlockedCount}",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primary
                )
                Text("ads blocked", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50.dp))
                        .background(palette.primary.copy(alpha = 0.16f))
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (uiState.isCurrentSiteProtected) "Shield Active" else "Shield Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }

    // 5. Minimal Control Pill (3x1)
    WidgetPreviewWrapper(
        title = "Control Pill • 3×1",
        subtitle = "Floating capsule playback remote with song cover",
        onPin = { ChromeLoginHelper.requestPinWidget(context, ControlPillWidget::class.java) },
        testTag = "pin_widget_pill"
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(Brush.horizontalGradient(listOf(palette.bg, palette.surfaceHigh)))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WidgetArtThumb(coverBitmap, 34.dp)
                Icon(Icons.Filled.SkipPrevious, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(22.dp))
                PlayCircle(uiState.isPlaying, 38.dp)
                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(22.dp))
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
private fun WidgetArtThumb(coverBitmap: Bitmap?, sizeDp: Dp) {
    val palette = LocalBlockifyPalette.current
    val clipShape = RoundedCornerShape((sizeDp * 0.28f).coerceAtLeast(6.dp))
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
private fun PlayCircle(isPlaying: Boolean, sizeDp: Dp) {
    val palette = LocalBlockifyPalette.current
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(palette.primary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = palette.bg,
            modifier = Modifier.size(sizeDp * 0.56f)
        )
    }
}

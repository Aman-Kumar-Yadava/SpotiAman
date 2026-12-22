package com.example.blockify.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.blockify.R
import com.example.blockify.data.AppThemeId
import com.example.blockify.ui.components.BlockifyToggleRow
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.ui.theme.paletteFor

@Composable
fun ThemesTabContent(
    selectedTheme: AppThemeId,
    elegantUi: Boolean,
    onToggleElegantUi: (Boolean) -> Unit,
    onSelectTheme: (AppThemeId) -> Unit
) {
    val activePalette = LocalBlockifyPalette.current

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Appearance & Style",
            style = MaterialTheme.typography.titleMedium,
            color = activePalette.textPrimary
        )
        Text(
            text = "Customize the app, Spotify Web player styling, widgets, and notification tint.",
            style = MaterialTheme.typography.bodySmall,
            color = activePalette.textMuted
        )
    }

    BlockifyToggleRow(
        title = stringResource(R.string.elegant_ui),
        subtitle = stringResource(R.string.elegant_ui_desc),
        icon = Icons.Filled.Palette,
        checked = elegantUi,
        onCheckedChange = onToggleElegantUi,
        switchTestTag = "toggle_elegant_ui"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppThemeId.entries.forEach { theme ->
            ThemeOptionCard(
                theme = theme,
                isSelected = theme == selectedTheme,
                onClick = { onSelectTheme(theme) }
            )
        }
    }
}

@Composable
private fun ThemeOptionCard(
    theme: AppThemeId,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val previewPalette = paletteFor(theme)
    val activePalette = LocalBlockifyPalette.current
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) previewPalette.primary else activePalette.borderSubtle,
        label = "theme_card_border"
    )
    val cardShape = RoundedCornerShape(previewPalette.cardRadius)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable { onClick() }
            .testTag("theme_card_${theme.id}"),
        shape = cardShape,
        color = previewPalette.surfaceElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with title, style tag, and active check
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Color swatch pill
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape((previewPalette.cardRadius - 8.dp).coerceAtLeast(10.dp)))
                        .background(
                            Brush.linearGradient(
                                listOf(previewPalette.primary, previewPalette.secondary)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape((previewPalette.cardRadius - 8.dp).coerceAtLeast(10.dp))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(previewPalette.bg.copy(alpha = 0.85f))
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = theme.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = previewPalette.textPrimary
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(previewPalette.primary.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = previewPalette.primary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = previewPalette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected theme",
                        tint = previewPalette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, previewPalette.textMuted.copy(alpha = 0.6f), CircleShape)
                    )
                }
            }

            // Live miniature player preview styled in that theme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape((previewPalette.cardRadius - 6.dp).coerceAtLeast(10.dp)))
                    .background(
                        Brush.horizontalGradient(
                            listOf(previewPalette.bg, previewPalette.surfaceHigh)
                        )
                    )
                    .border(
                        1.dp,
                        previewPalette.primary.copy(alpha = if (isSelected) 0.35f else 0.14f),
                        RoundedCornerShape((previewPalette.cardRadius - 6.dp).coerceAtLeast(10.dp))
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mini cover swatch
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(previewPalette.secondary.copy(alpha = 0.7f), previewPalette.primary.copy(alpha = 0.8f))
                            )
                        )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewPalette.textPrimary.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(previewPalette.textMuted.copy(alpha = 0.7f))
                    )
                }
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = null,
                    tint = previewPalette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewPalette.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = previewPalette.bg,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = null,
                    tint = previewPalette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

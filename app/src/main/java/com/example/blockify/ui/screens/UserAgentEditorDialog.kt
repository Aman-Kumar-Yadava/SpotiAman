package com.example.blockify.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.blockify.data.CustomUaHistoryItem
import com.example.blockify.engine.ChromeEnvironment
import com.example.blockify.ui.theme.LocalBlockifyPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UserAgentEditorDialog(
    initialDesktopUa: String,
    initialMobileUa: String,
    history: List<CustomUaHistoryItem>,
    onSave: (String, String) -> Unit,
    onDeleteHistory: (CustomUaHistoryItem) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    var desktopText by remember { mutableStateOf(initialDesktopUa) }
    var mobileText by remember { mutableStateOf(initialMobileUa) }
    var selectedCategory by remember { mutableStateOf(ChromeEnvironment.UaCategory.ALL) }

    val defaultUa = remember { ChromeEnvironment.buildDesktopChromeUa(context) }
    val allPresets = remember { ChromeEnvironment.buildRichPresets() }
    val visiblePresets = remember(selectedCategory, allPresets) {
        if (selectedCategory == ChromeEnvironment.UaCategory.ALL) allPresets
        else allPresets.filter { it.category == selectedCategory }
    }
    val desktopWarning = ChromeEnvironment.isUnsupportedSpotifyUa(desktopText)
    val mobileWarning = ChromeEnvironment.isUnsupportedSpotifyUa(mobileText)
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    palette.primary.copy(alpha = 0.16f),
                                    palette.surfaceElevated,
                                    palette.secondary.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "User-Agents (2026 DRM)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Chrome 159 • Edge 159 • Safari 26",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ua_dialog_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Desktop Mode (Landscape)",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary
                    )
                    OutlinedTextField(
                        value = desktopText,
                        onValueChange = { desktopText = it },
                        placeholder = {
                            Text(defaultUa, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        maxLines = 3,
                        isError = desktopWarning,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_desktop_ua_input")
                    )

                    Text(
                        text = "Mobile / Portrait Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.secondary
                    )
                    OutlinedTextField(
                        value = mobileText,
                        onValueChange = { mobileText = it },
                        placeholder = {
                            Text(defaultUa, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        maxLines = 3,
                        isError = mobileWarning,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.secondary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_mobile_ua_input")
                    )

                    // Category filter row for 2026 DRM Presets
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "2026 Trusted DRM Presets",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChromeEnvironment.UaCategory.entries.forEach { cat ->
                            val selected = cat == selectedCategory
                            val bg by animateColorAsState(
                                targetValue = if (selected) palette.primary.copy(alpha = 0.2f) else palette.surface,
                                animationSpec = tween(160),
                                label = "ua_cat_bg"
                            )
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(50.dp))
                                    .clickable { selectedCategory = cat }
                                    .testTag("ua_cat_${cat.name.lowercase()}"),
                                shape = RoundedCornerShape(50.dp),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.primary.copy(alpha = 0.65f) else palette.borderSubtle
                                )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) palette.primary else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        visiblePresets.forEach { preset ->
                            val accent = if (preset.isDesktop) palette.primary else palette.secondary
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (preset.isDesktop) desktopText = preset.userAgent
                                        else mobileText = preset.userAgent
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50.dp))
                                            .background(accent.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (preset.isDesktop) "Desktop" else "Mobile",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Custom User-Agent History
                    if (history.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = palette.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "History (${history.size})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("clear_ua_history_button")
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                        history.forEach { item ->
                            val accent = if (item.isDesktop) palette.primary else palette.secondary
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (item.isDesktop) desktopText = item.userAgent
                                        else mobileText = item.userAgent
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.bg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, palette.borderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (item.isDesktop) "DESKTOP" else "MOBILE",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = accent
                                            )
                                            if (item.savedAtMs > 0L) {
                                                Text(
                                                    text = dateFmt.format(Date(item.savedAtMs)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.userAgent,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.5.sp
                                            ),
                                            color = palette.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteHistory(item) },
                                        modifier = Modifier.testTag("delete_ua_history_item")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete history entry",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Buttons
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { desktopText = ""; mobileText = "" },
                        modifier = Modifier.testTag("reset_ua_button")
                    ) {
                        Text("Reset", color = palette.textSecondary)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = { onSave(desktopText.trim(), mobileText.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.bg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("save_ua_button")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

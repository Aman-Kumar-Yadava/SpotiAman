package com.example.blockify.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.blockify.service.BlockifyShieldTileService
import com.example.blockify.ui.components.BlockifyToggleRow
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.util.CloakAlias
import com.example.blockify.util.CloakManager
import com.example.blockify.util.InstalledAppEntry

@Composable
fun CloakTabContent(
    activeCloakId: String,
    showShieldOrb: Boolean,
    onToggleShieldOrb: (Boolean) -> Unit,
    onApplyCloakAlias: (CloakAlias) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val cardShape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp))

    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCloneTarget by remember { mutableStateOf<InstalledAppEntry?>(null) }

    LaunchedEffect(Unit) {
        isLoadingApps = true
        installedApps = try {
            CloakManager.loadInstalledApps(context)
        } catch (_: Exception) {
            emptyList()
        }
        isLoadingApps = false
    }

    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    // 1. Quick Settings Notification Panel Tile Control
    Text(
        text = "Quick Settings Toggle",
        style = MaterialTheme.typography.titleMedium,
        color = palette.textPrimary
    )
    BlockifyToggleRow(
        title = "Floating Shield Icon",
        subtitle = if (showShieldOrb) "Shown at top-right corner of Spotify" else "Hidden — tap Blockify tile in Quick Settings",
        icon = Icons.Filled.VisibilityOff,
        checked = showShieldOrb,
        onCheckedChange = onToggleShieldOrb,
        switchTestTag = "cloak_toggle_shield_orb"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Blockify Quick Settings Tile",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Add the Blockify button to your notification panel to show or hide the shield icon anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    BlockifyShieldTileService.requestAddTile(context) { msg ->
                        onShowMessage(msg)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.bg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("add_qs_tile_button")
            ) {
                Text("Add Tile", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    // 2. Built-in Launcher Icon & Name Cloak
    Spacer(modifier = Modifier.height(4.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Launcher Icon & Name Cloak",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Text(
            text = "Changes the app's real icon & name in your app drawer (your launcher may take a few seconds to refresh).",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted
        )
    }

    val rows = CloakAlias.entries.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowAliases ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowAliases.forEach { alias ->
                    val selected = alias.id == activeCloakId
                    val border by animateColorAsState(
                        targetValue = if (selected) palette.primary else palette.borderSubtle,
                        label = "cloak_border"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onApplyCloakAlias(alias) }
                            .testTag("cloak_alias_${alias.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.surfaceHigh else palette.surfaceElevated,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Image(
                                    painter = painterResource(alias.previewIconRes),
                                    contentDescription = alias.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Active cloak",
                                        tint = palette.primary,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(palette.bg)
                                    )
                                }
                            }
                            Text(
                                text = alias.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.primary else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // 3. Copy Icon & Name of ANY Installed App (Pinned Shortcut Cloak)
    Spacer(modifier = Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Copy Any Installed App Icon & Name",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Text(
            text = "Pick any app installed on your phone to pin a home-screen shortcut wearing its exact icon and name that opens Blockify.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted
        )
    }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null, tint = palette.textMuted)
        },
        placeholder = { Text("Search installed apps...") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.primary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloak_search_input")
    )

    if (isLoadingApps) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = palette.primary,
                modifier = Modifier.size(28.dp)
            )
        }
    } else if (filteredApps.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderSubtle)
        ) {
            Text(
                text = if (installedApps.isEmpty()) {
                    "No other launcher apps found on this device."
                } else {
                    "No apps match \"$searchQuery\"."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                modifier = Modifier.padding(16.dp)
            )
        }
    } else {
        filteredApps.take(40).forEach { app ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!app.iconBitmap.isRecycled) {
                        Image(
                            bitmap = app.iconBitmap.asImageBitmap(),
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceHigh)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { selectedCloneTarget = app },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.secondary,
                            contentColor = palette.bg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("cloak_clone_${app.packageName}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    selectedCloneTarget?.let { target ->
        var customLabel by remember(target.packageName) { mutableStateOf(target.label) }
        AlertDialog(
            onDismissRequest = { selectedCloneTarget = null },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!target.iconBitmap.isRecycled) {
                        Image(
                            bitmap = target.iconBitmap.asImageBitmap(),
                            contentDescription = target.label,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                        )
                    }
                    Text("Pin Cloaked Shortcut", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Creates a home-screen icon using ${target.label}'s exact icon. Tapping it opens Blockify directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text("Shortcut Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            cursorColor = palette.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloak_custom_label_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalLabel = customLabel.trim().ifBlank { target.label }
                        CloakManager.pinCloakedShortcut(
                            context = context,
                            packageName = target.packageName,
                            shortcutId = target.packageName.replace('.', '_'),
                            label = finalLabel,
                            fallbackBitmap = target.iconBitmap
                        ) { _, msg ->
                            onShowMessage(msg)
                        }
                        selectedCloneTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.bg
                    ),
                    modifier = Modifier.testTag("cloak_pin_confirm_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pin Icon")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedCloneTarget = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

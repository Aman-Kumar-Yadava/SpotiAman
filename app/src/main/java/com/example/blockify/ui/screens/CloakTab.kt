package com.example.blockify.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.util.CloakAlias
import com.example.blockify.util.CloakManager
import com.example.blockify.util.InstalledAppEntry

@Composable
fun CloakTabContent(
    activeCloakId: String,
    pendingCloakId: String?,
    cloakedAppPackage: String,
    cloakedAppLabel: String,
    pendingCloakedAppLabel: String?,
    showShieldOrb: Boolean,
    onToggleShieldOrb: (Boolean) -> Unit,
    onStageCloakAlias: (CloakAlias) -> Unit,
    onStageCopiedApp: (String, String, Bitmap) -> Unit,
    onRestartAndApply: () -> Unit,
    onRestoreDefaultCloak: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val cardShape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp))

    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCloneTarget by remember { mutableStateOf<InstalledAppEntry?>(null) }
    var restartPromptTitle by remember { mutableStateOf<String?>(null) }
    var restartPromptBody by remember { mutableStateOf("") }

    val activeCopiedIcon = remember(cloakedAppPackage, cloakedAppLabel) {
        if (cloakedAppLabel.isNotBlank()) CloakManager.loadActiveCopiedIcon(context) else null
    }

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

    val hasPendingChange = pendingCloakId != null || pendingCloakedAppLabel != null
    val pendingDisplayLabel = when {
        pendingCloakedAppLabel != null -> pendingCloakedAppLabel
        pendingCloakId != null -> CloakAlias.fromId(pendingCloakId).label
        else -> null
    }

    // 0. Pending Restart Banner (shown when a cloak change is saved for next restart)
    if (hasPendingChange && pendingDisplayLabel != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cloak_pending_banner"),
            shape = cardShape,
            color = palette.surfaceHigh,
            border = BorderStroke(1.2.dp, BlockifyAmber.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    tint = BlockifyAmber,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Restart to apply \"$pendingDisplayLabel\"",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Saved — applies on next app restart",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onRestartAndApply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlockifyAmber,
                        contentColor = palette.bg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("cloak_banner_restart_button")
                ) {
                    Text("Restart", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // Active Copied App Identity banner (if currently disguised as a copied app)
    if (cloakedAppLabel.isNotBlank()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = palette.surfaceHigh.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeCopiedIcon != null && !activeCopiedIcon.isRecycled) {
                    Image(
                        bitmap = activeCopiedIcon.asImageBitmap(),
                        contentDescription = cloakedAppLabel,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active disguise: $cloakedAppLabel",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Applied in app & Recent Apps switcher",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                TextButton(
                    onClick = {
                        onRestoreDefaultCloak()
                        restartPromptTitle = "Restore SpotiAman?"
                        restartPromptBody = "Restart the app now to restore the default SpotiAman icon and name."
                    },
                    modifier = Modifier.testTag("cloak_restore_default_button")
                ) {
                    Text("Restore", color = palette.secondary)
                }
            }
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
            text = "Changes the real app drawer icon & name on next restart.",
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
                    val isPending = pendingCloakId == alias.id
                    val selected = alias.id == activeCloakId && cloakedAppLabel.isBlank()
                    val border by animateColorAsState(
                        targetValue = when {
                            isPending -> BlockifyAmber
                            selected -> palette.primary
                            else -> palette.borderSubtle
                        },
                        label = "cloak_border"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onStageCloakAlias(alias)
                                restartPromptTitle = "Restart to Apply \"${alias.label}\"?"
                                restartPromptBody = "Your app icon and name will switch to ${alias.label} when SpotiAman restarts."
                            }
                            .testTag("cloak_alias_${alias.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected || isPending) palette.surfaceHigh else palette.surfaceElevated,
                        border = BorderStroke(if (selected || isPending) 2.dp else 1.dp, border)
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
                                if (isPending) {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = "Pending restart",
                                        tint = BlockifyAmber,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(palette.bg)
                                    )
                                } else if (selected) {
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
                                text = if (isPending) "${alias.label}*" else alias.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected || isPending) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    isPending -> BlockifyAmber
                                    selected -> palette.primary
                                    else -> palette.textPrimary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                repeat(3 - rowAliases.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // 3. Copy Icon & Name of ANY Installed App
    Spacer(modifier = Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Copy Icon & Name From Installed App",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Text(
            text = "Copies the app's icon & name and applies it on next restart (in-app, Recent Apps, and optional pinned home-screen shortcut).",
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
            val isCopiedActive = app.packageName == cloakedAppPackage && cloakedAppLabel.isNotBlank()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (isCopiedActive) palette.surfaceHigh else palette.surfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (isCopiedActive) palette.secondary.copy(alpha = 0.6f) else palette.borderSubtle
                )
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
                            text = if (isCopiedActive) "${app.label} (Applied)" else app.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isCopiedActive) palette.secondary else palette.textPrimary,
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

    // Dialog: Copy selected installed app icon & name (+ apply on restart or pin home shortcut)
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
                    Text("Copy App Identity", style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Applies ${target.label}'s icon and name inside the app and in Android's Recent Apps switcher on next restart. You can also pin a home-screen shortcut wearing this exact icon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text("Cloaked Name") },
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
                    OutlinedButton(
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
                        },
                        border = BorderStroke(1.dp, palette.border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloak_pin_confirm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pin Home-Screen Shortcut", color = palette.textPrimary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalLabel = customLabel.trim().ifBlank { target.label }
                        onStageCopiedApp(target.packageName, finalLabel, target.iconBitmap)
                        selectedCloneTarget = null
                        restartPromptTitle = "Restart to Apply \"$finalLabel\"?"
                        restartPromptBody = "Restart now to switch the app icon and name to $finalLabel, or tap Later to apply on next launch."
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.bg
                    ),
                    modifier = Modifier.testTag("cloak_apply_copied_button")
                ) {
                    Text("Apply & Restart")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedCloneTarget = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    // Popup: Restart app to apply saved cloak settings
    restartPromptTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { restartPromptTitle = null },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    tint = palette.primary
                )
            },
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = restartPromptBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        restartPromptTitle = null
                        onRestartAndApply()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.bg
                    ),
                    modifier = Modifier.testTag("cloak_restart_now_button")
                ) {
                    Text("Restart Now")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        restartPromptTitle = null
                        onShowMessage("Saved — will apply on next app restart")
                    },
                    modifier = Modifier.testTag("cloak_restart_later_button")
                ) {
                    Text("Later", color = palette.textSecondary)
                }
            }
        )
    }
}

package com.example.blockify.ui.screens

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
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.util.CloakAlias

@Composable
fun CloakTabContent(
    activeCloakId: String,
    pendingCloakId: String?,
    onStageCloakAlias: (CloakAlias) -> Unit,
    onRestartAndApply: () -> Unit,
    onRestoreDefaultCloak: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LocalBlockifyPalette.current
    val cardShape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp))
    val activeAlias = remember(activeCloakId) { CloakAlias.fromId(activeCloakId) }

    var restartPromptTitle by remember { mutableStateOf<String?>(null) }
    var restartPromptBody by remember { mutableStateOf("") }

    // Sleek active identity header card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(palette.primary.copy(alpha = 0.14f), palette.surfaceElevated)
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(activeAlias.previewIconRes),
                contentDescription = activeAlias.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Active icon: ${activeAlias.label}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Disguises your launcher icon, name & recents card",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (activeAlias != CloakAlias.BLOCKIFY) {
                TextButton(
                    onClick = {
                        onRestoreDefaultCloak()
                        restartPromptTitle = "Restore SpotiAman?"
                        restartPromptBody = "Restart the app now to restore the default SpotiAman icon and name."
                    },
                    modifier = Modifier.testTag("cloak_restore_default_button")
                ) {
                    Text("Reset", color = palette.secondary)
                }
            }
        }
    }

    // Pending Restart Banner
    if (pendingCloakId != null) {
        val pendingLabel = CloakAlias.fromId(pendingCloakId).label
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
                        text = "Restart to apply \"$pendingLabel\"",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Saved — applies on next launch",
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

    Spacer(modifier = Modifier.height(2.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Choose a Disguise",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
        )
        Text(
            text = "Tap any of the 7 built-in app icons below. Applies cleanly on restart.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted
        )
    }

    val rows = CloakAlias.entries.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowAliases ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowAliases.forEach { alias ->
                    val isPending = pendingCloakId == alias.id
                    val selected = alias.id == activeCloakId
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
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onStageCloakAlias(alias)
                                restartPromptTitle = "Restart to Apply \"${alias.label}\"?"
                                restartPromptBody = "Your app icon and name will switch to ${alias.label} when SpotiAman restarts."
                            }
                            .testTag("cloak_alias_${alias.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected || isPending) palette.surfaceHigh else palette.surfaceElevated,
                        border = BorderStroke(if (selected || isPending) 2.dp else 1.dp, border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Image(
                                    painter = painterResource(alias.previewIconRes),
                                    contentDescription = alias.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                )
                                if (isPending) {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = "Pending restart",
                                        tint = BlockifyAmber,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(palette.bg)
                                    )
                                } else if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Active cloak",
                                        tint = palette.primary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(palette.bg)
                                    )
                                }
                            }
                            Text(
                                text = if (isPending) "${alias.label}*" else alias.label,
                                style = MaterialTheme.typography.labelMedium.copy(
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

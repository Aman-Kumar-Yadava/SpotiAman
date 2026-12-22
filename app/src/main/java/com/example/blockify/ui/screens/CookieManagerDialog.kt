package com.example.blockify.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.blockify.ui.ChromeLoginHelper
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.LocalBlockifyPalette

private enum class CookieTab(val label: String) {
    VIEW("View"),
    IMPORT("Import"),
    EXPORT("Export")
}

private val SENSITIVE_COOKIES = setOf("sp_dc", "sp_key", "sp_t", "__Host-sp_csrf")

@Composable
fun CookieManagerDialog(
    initialTabIndex: Int = 0,
    onImport: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val tabs = CookieTab.entries
    var activeTab by remember { mutableStateOf(tabs[initialTabIndex.coerceIn(0, tabs.lastIndex)]) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var revealSensitive by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var exportAsJson by remember { mutableStateOf(true) }

    val cookies = remember(refreshTick) { ChromeLoginHelper.getSpotifyCookieMap() }
    val hasSession = cookies.containsKey("sp_dc")
    val exportPayload = remember(cookies, exportAsJson) {
        if (cookies.isEmpty()) ""
        else if (exportAsJson) ChromeLoginHelper.exportSpotifyCookiesJson(cookies)
        else ChromeLoginHelper.exportSpotifyCookiesHeader(cookies)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Subtle gradient header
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
                            imageVector = Icons.Filled.Cookie,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Spotify Cookies",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasSession) palette.primary else BlockifyAmber)
                            )
                            Text(
                                text = if (hasSession) "Signed in • ${cookies.size} cookies" else "${cookies.size} cookies • No sp_dc",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            refreshTick++
                            onShowMessage("Cookies refreshed")
                        },
                        modifier = Modifier.testTag("cookie_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh cookies",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cookie_dialog_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Segmented animated tab pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bg.copy(alpha = 0.65f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == activeTab
                        val bg by animateColorAsState(
                            targetValue = if (selected) palette.primary.copy(alpha = 0.18f) else Color.Transparent,
                            animationSpec = tween(180),
                            label = "cookie_tab_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) palette.primary else palette.textSecondary,
                            animationSpec = tween(180),
                            label = "cookie_tab_fg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable { activeTab = tab }
                                .testTag("cookie_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg
                            )
                        }
                    }
                }

                // Animated Tab Body
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "cookie_tab_content",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (tab) {
                            CookieTab.VIEW -> {
                                if (cookies.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surface,
                                        border = BorderStroke(1.dp, palette.borderSubtle)
                                    ) {
                                        Text(
                                            text = "No Spotify cookies found yet. Sign in to Spotify or use the Import tab to load a session.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Tap any row to copy value",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                        OutlinedButton(
                                            onClick = { revealSensitive = !revealSensitive },
                                            border = BorderStroke(1.dp, palette.borderSubtle),
                                            shape = RoundedCornerShape(50.dp),
                                            modifier = Modifier.testTag("cookie_reveal_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (revealSensitive) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = null,
                                                tint = palette.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (revealSensitive) "Hide" else "Reveal",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textPrimary
                                            )
                                        }
                                    }

                                    cookies.entries.forEach { (name, value) ->
                                        val isKey = name in SENSITIVE_COOKIES
                                        val shownValue = if (isKey && !revealSensitive && value.length > 10) {
                                            "${value.take(6)}••••••${value.takeLast(4)}"
                                        } else {
                                            value
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    if (ChromeLoginHelper.copyToClipboard(context, name, "$name=$value")) {
                                                        onShowMessage("Copied $name")
                                                    }
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (name == "sp_dc") palette.primary.copy(alpha = 0.4f) else palette.borderSubtle
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = name,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontFamily = FontFamily.Monospace
                                                        ),
                                                        color = if (name == "sp_dc") palette.primary else palette.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = shownValue,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = FontFamily.Monospace,
                                                            fontSize = 11.sp
                                                        ),
                                                        color = palette.textSecondary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = "Copy $name",
                                                    tint = palette.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            CookieTab.IMPORT -> {
                                Text(
                                    text = "Paste your sp_dc token, Cookie header, or Cookie-Editor JSON export to sign in immediately.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                OutlinedTextField(
                                    value = importText,
                                    onValueChange = { importText = it },
                                    placeholder = {
                                        Text(
                                            text = "sp_dc=AQB... or JSON array",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    minLines = 4,
                                    maxLines = 7,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.primary,
                                        unfocusedBorderColor = palette.border,
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cookie_import_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                                                ?.getItemAt(0)?.coerceToText(context)?.toString()
                                            if (!clip.isNullOrBlank()) {
                                                importText = clip
                                            } else {
                                                onShowMessage("Clipboard is empty")
                                            }
                                        },
                                        border = BorderStroke(1.dp, palette.border),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("paste_cookie_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentPaste,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Paste", color = palette.textPrimary)
                                    }
                                    Button(
                                        onClick = {
                                            onImport(importText)
                                            refreshTick++
                                        },
                                        enabled = importText.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.primary,
                                            contentColor = palette.bg
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("confirm_import_cookie_button")
                                    ) {
                                        Text("Import & Reload", maxLines = 1)
                                    }
                                }
                            }

                            CookieTab.EXPORT -> {
                                if (cookies.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surface,
                                        border = BorderStroke(1.dp, palette.borderSubtle)
                                    ) {
                                        Text(
                                            text = "No cookies to export yet. Sign in to Spotify first.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FormatPill(
                                            label = "JSON (Cookie-Editor)",
                                            selected = exportAsJson,
                                            onClick = { exportAsJson = true },
                                            modifier = Modifier.weight(1f).testTag("cookie_format_json")
                                        )
                                        FormatPill(
                                            label = "Cookie Header",
                                            selected = !exportAsJson,
                                            onClick = { exportAsJson = false },
                                            modifier = Modifier.weight(1f).testTag("cookie_format_header")
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.bg,
                                        border = BorderStroke(1.dp, palette.borderSubtle)
                                    ) {
                                        Text(
                                            text = exportPayload,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.5.sp
                                            ),
                                            color = palette.textSecondary,
                                            maxLines = 10,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (ChromeLoginHelper.copyToClipboard(context, "Spotify Cookies", exportPayload)) {
                                                    onShowMessage("Copied ${cookies.size} cookies")
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.primary,
                                                contentColor = palette.bg
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("cookie_export_copy_button")
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copy")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                ChromeLoginHelper.shareText(
                                                    context = context,
                                                    subject = "SpotiAman Spotify Cookies",
                                                    text = exportPayload
                                                )
                                            },
                                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("cookie_export_share_button")
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share", color = palette.secondary)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBlockifyPalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) palette.primary.copy(alpha = 0.16f) else palette.surface,
        border = BorderStroke(1.dp, if (selected) palette.primary.copy(alpha = 0.6f) else palette.borderSubtle)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) palette.primary else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

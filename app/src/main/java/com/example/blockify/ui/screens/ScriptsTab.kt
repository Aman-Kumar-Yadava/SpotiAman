package com.example.blockify.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.blockify.data.ScriptRunAt
import com.example.blockify.data.UserScript
import com.example.blockify.engine.UserScriptEngine
import com.example.blockify.ui.components.BlockifyToggleSwitch
import com.example.blockify.ui.theme.BlockifyCoral
import com.example.blockify.ui.theme.LocalBlockifyPalette

@Composable
fun ScriptsTabContent(
    scripts: List<UserScript>,
    onSaveScript: (UserScript) -> Unit,
    onToggleScript: (String, Boolean) -> Unit,
    onDeleteScript: (String) -> Unit,
    onImportScript: (String, String?) -> Unit,
    onReloadPage: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    var editingScript by remember { mutableStateOf<UserScript?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }

    // Zero-permission Storage Access Framework file picker for .js / .css / .txt userscripts
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        try {
            val fileName = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onImportScript(content, fileName)
            }
        } catch (_: Exception) {
            // Gracefully ignore unreadable files
        }
    }

    val activeCount = scripts.count { it.isEnabled }
    val cardShape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp))

    // Summary & Action Header
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Userscripts & Custom CSS",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "$activeCount active of ${scripts.size} saved • GM_addStyle ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingScript = UserScript(
                            id = UserScriptEngine.newId(),
                            name = "",
                            isCssOnly = false
                        )
                        isEditorOpen = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.bg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("userscript_new_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("userscript_import_button")
                ) {
                    Icon(
                        Icons.Filled.FileOpen,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                }

                IconButton(
                    onClick = onReloadPage,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceElevated)
                        .testTag("userscript_reload_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reload Spotify to re-run scripts",
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Starter Templates strip
    Text(
        text = "Quick UI Templates",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = palette.textSecondary
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UserScriptEngine.starterTemplates.forEach { tpl ->
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .clickable {
                        editingScript = tpl.copy(id = UserScriptEngine.newId())
                        isEditorOpen = true
                    }
                    .testTag("userscript_tpl_${tpl.id}"),
                shape = RoundedCornerShape(50.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (tpl.isCssOnly) Icons.Filled.Style else Icons.Filled.Code,
                        contentDescription = null,
                        tint = if (tpl.isCssOnly) palette.secondary else palette.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tpl.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(2.dp))

    // Saved scripts list
    if (scripts.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = cardShape,
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "No userscripts saved yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Tap New, Import a .js/.css file, or pick a Quick UI Template above to tune Spotify Web.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
    } else {
        scripts.forEach { script ->
            UserScriptCard(
                script = script,
                onToggle = { enabled -> onToggleScript(script.id, enabled) },
                onEdit = {
                    editingScript = script
                    isEditorOpen = true
                },
                onShare = {
                    try {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, script.name)
                            putExtra(Intent.EXTRA_TEXT, script.code)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Export ${script.name}"))
                    } catch (_: Exception) {
                        // Ignore if no share target available
                    }
                },
                onDelete = { onDeleteScript(script.id) }
            )
        }
    }

    val currentEditing = editingScript
    if (isEditorOpen && currentEditing != null) {
        UserScriptEditorDialog(
            initial = currentEditing,
            onDismiss = {
                isEditorOpen = false
                editingScript = null
            },
            onSave = { saved ->
                onSaveScript(saved)
                isEditorOpen = false
                editingScript = null
            }
        )
    }
}

@Composable
private fun UserScriptCard(
    script: UserScript,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalBlockifyPalette.current
    val cardShape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp))
    val badgeColor = if (script.isCssOnly) palette.secondary else palette.primary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceElevated,
        border = BorderStroke(
            1.dp,
            if (script.isEnabled) badgeColor.copy(alpha = 0.35f) else palette.borderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(badgeColor.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (script.isCssOnly) "CSS" else "JS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                        Text(
                            text = script.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = script.description.ifBlank { "${script.matchPattern} • ${script.runAt.label}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BlockifyToggleSwitch(
                    checked = script.isEnabled,
                    onCheckedChange = onToggle,
                    testTag = "userscript_toggle_${script.id}"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${script.runAt.label} • ${script.code.lines().size} lines",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("userscript_edit_${script.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit script",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("userscript_share_${script.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Export script",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("userscript_delete_${script.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete script",
                            tint = BlockifyCoral.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserScriptEditorDialog(
    initial: UserScript,
    onDismiss: () -> Unit,
    onSave: (UserScript) -> Unit
) {
    val palette = LocalBlockifyPalette.current
    val clipboardManager = LocalClipboardManager.current

    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var description by remember(initial.id) { mutableStateOf(initial.description) }
    var matchPattern by remember(initial.id) { mutableStateOf(initial.matchPattern) }
    var isCssOnly by remember(initial.id) { mutableStateOf(initial.isCssOnly) }
    var runAt by remember(initial.id) { mutableStateOf(initial.runAt) }
    var code by remember(initial.id) { mutableStateOf(initial.code) }
    var nameError by remember { mutableStateOf(false) }
    var codeError by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = palette.primary
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(palette.cardRadius),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initial.name.isBlank()) "New Userscript" else "Edit Userscript",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    TextButton(
                        onClick = {
                            val pasted = clipboardManager.getText()?.text.orEmpty()
                            if (pasted.isNotBlank()) {
                                code = pasted
                                val meta = UserScriptEngine.parseHeader(pasted)
                                if (name.isBlank() && meta.name != null) name = meta.name
                                if (description.isBlank() && meta.description != null) description = meta.description
                                if (meta.matchPattern != null) matchPattern = meta.matchPattern
                                if (meta.runAt != null) runAt = meta.runAt
                                isCssOnly = UserScriptEngine.detectCssOnly(pasted)
                            }
                        },
                        modifier = Modifier.testTag("editor_paste_button")
                    ) {
                        Icon(
                            Icons.Filled.ContentPaste,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Paste", color = palette.primary)
                    }
                }

                // Type selector (JS vs CSS)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isCssOnly,
                        onClick = { isCssOnly = false },
                        label = { Text("JavaScript") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary.copy(alpha = 0.2f),
                            selectedLabelColor = palette.primary
                        ),
                        modifier = Modifier.testTag("editor_type_js")
                    )
                    FilterChip(
                        selected = isCssOnly,
                        onClick = { isCssOnly = true },
                        label = { Text("Custom CSS") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.secondary.copy(alpha = 0.2f),
                            selectedLabelColor = palette.secondary
                        ),
                        modifier = Modifier.testTag("editor_type_css")
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("Script Name") },
                    placeholder = { Text("e.g. Compact Spotify Header") },
                    singleLine = true,
                    isError = nameError,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = matchPattern,
                    onValueChange = { matchPattern = it },
                    label = { Text("Match URL Pattern") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Run-at selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Run at:",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                    ScriptRunAt.entries.forEach { timing ->
                        FilterChip(
                            selected = runAt == timing,
                            onClick = { runAt = timing },
                            label = { Text(timing.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primary.copy(alpha = 0.2f),
                                selectedLabelColor = palette.primary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        codeError = false
                    },
                    isError = codeError,
                    label = {
                        Text(
                            if (codeError) "Code cannot be empty"
                            else if (isCssOnly) "CSS Styles (${code.lines().size} lines)"
                            else "JavaScript Code (${code.lines().size} lines)"
                        )
                    },
                    placeholder = {
                        Text(
                            if (isCssOnly) "[data-testid=\"global-nav-bar\"] { ... }"
                            else "// ==UserScript==\nGM_addStyle(`...`);"
                        )
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    ),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    minLines = 7,
                    maxLines = 14,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_code_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val header = UserScriptEngine.parseHeader(code)
                            val finalName = name.trim().ifBlank { header.name ?: "" }
                            if (finalName.isBlank()) {
                                nameError = true
                                return@Button
                            }
                            if (code.isBlank()) {
                                codeError = true
                                return@Button
                            }
                            val finalRunAt = if (runAt == initial.runAt && header.runAt != null) {
                                header.runAt
                            } else {
                                runAt
                            }
                            onSave(
                                initial.copy(
                                    name = finalName,
                                    description = description.trim().ifBlank { header.description ?: "" },
                                    matchPattern = matchPattern.trim().ifBlank { header.matchPattern ?: "*://open.spotify.com/*" },
                                    runAt = finalRunAt,
                                    code = code,
                                    isCssOnly = isCssOnly,
                                    isEnabled = true
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.bg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("editor_save_button")
                    ) {
                        Text("Save & Apply")
                    }
                }
            }
        }
    }
}

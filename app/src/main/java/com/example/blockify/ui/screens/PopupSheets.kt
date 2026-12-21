package com.example.blockify.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.blockify.R
import com.example.blockify.data.AppThemeId
import com.example.blockify.data.BlockedEvent
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.PopupTab
import com.example.blockify.data.RulesetInfo
import com.example.blockify.data.UserScript
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.engine.ChromeEnvironment
import com.example.blockify.ui.components.BlockifyCounterPill
import com.example.blockify.ui.components.BlockifyToggleRow
import com.example.blockify.ui.components.BlockifyToggleSwitch
import com.example.blockify.ui.components.BlockifyUpdateNoticeCard
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.util.CloakAlias
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.blockify.util.CloakManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BlockifyPopupSheetContent(
    uiState: BlockifyUiState,
    rulesets: List<RulesetInfo>,
    onSelectTab: (PopupTab) -> Unit,
    onSelectTheme: (AppThemeId) -> Unit,
    onToggleAllSites: (Boolean) -> Unit,
    onToggleCurrentSite: () -> Unit,
    onToggleSpotify: (Boolean) -> Unit,
    onToggleAutoMute: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleElegantUi: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleAutoOrientation: (Boolean) -> Unit,
    onSaveCustomUserAgents: (String, String) -> Unit,
    onOpenInAppLogin: () -> Unit,
    onImportSpotifyCookies: (String) -> Unit,
    onToggleRuleset: (String, Boolean) -> Unit,
    onSaveUserScript: (UserScript) -> Unit,
    onToggleUserScript: (String, Boolean) -> Unit,
    onDeleteUserScript: (String) -> Unit,
    onImportUserScript: (String, String?) -> Unit,
    onToggleShieldOrb: (Boolean) -> Unit,
    onStageCloakAlias: (CloakAlias) -> Unit,
    onStageCopiedApp: (String, String, Bitmap) -> Unit,
    onRestartAndApplyCloak: () -> Unit,
    onRestoreDefaultCloak: () -> Unit,
    onShowMessage: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onReloadPage: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismissUpdateNotice: () -> Unit,
    onOpenRateDialog: () -> Unit,
    onResetStats: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val activeCopiedIcon = remember(uiState.cloakedAppPackage, uiState.cloakedAppLabel) {
        if (uiState.cloakedAppLabel.isNotBlank()) CloakManager.loadActiveCopiedIcon(context) else null
    }
    val activeAlias = remember(uiState.activeCloakId) {
        CloakAlias.fromId(uiState.activeCloakId)
    }
    val headerTitle = if (uiState.cloakedAppLabel.isNotBlank()) {
        uiState.cloakedAppLabel
    } else if (activeAlias != CloakAlias.BLOCKIFY) {
        activeAlias.label
    } else {
        stringResource(R.string.app_name)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .background(palette.bg)
            .navigationBarsPadding()
    ) {
        // Branded Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeCopiedIcon != null && !activeCopiedIcon.isRecycled) {
                Image(
                    bitmap = activeCopiedIcon.asImageBitmap(),
                    contentDescription = headerTitle,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Image(
                    painter = painterResource(activeAlias.previewIconRes),
                    contentDescription = headerTitle,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = uiState.selectedTheme.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (uiState.isCurrentSiteProtected) palette.primary else BlockifyAmber)
                    )
                    Text(
                        text = if (uiState.isCurrentSiteProtected) "Active" else "Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isCurrentSiteProtected) palette.primary else BlockifyAmber
                    )
                }
            }
            IconButton(
                onClick = onOpenRateDialog,
                modifier = Modifier.testTag("popup_rate_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Rate Blockify",
                    tint = if (uiState.userRating > 0) palette.toggleEnd else palette.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = { onSelectTab(PopupTab.HELP) },
                modifier = Modifier.testTag("popup_help_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = "Help and guide",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("popup_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Compact Quick Actions bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickNavChip(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = "Back",
                enabled = uiState.canGoBack,
                onClick = { onNavigateBack() },
                testTag = "sheet_back_button"
            )
            QuickNavChip(
                icon = Icons.Filled.Refresh,
                label = "Reload",
                enabled = true,
                onClick = {
                    onReloadPage()
                    onClose()
                },
                testTag = "sheet_reload_button"
            )
            QuickNavChip(
                icon = Icons.Filled.Home,
                label = "Spotify",
                enabled = true,
                onClick = {
                    onOpenUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL)
                    onClose()
                },
                testTag = "sheet_home_button"
            )
            QuickNavChip(
                icon = Icons.Filled.AccountCircle,
                label = "Sign In",
                enabled = true,
                onClick = { onOpenInAppLogin() },
                testTag = "sheet_google_login_button"
            )
        }

        // 7-tab scrollable bar (Shield, Themes, Scripts, Cloak, Rules, Widgets, Help)
        val tabs = listOf(
            PopupTab.SHIELD to R.string.tab_shield,
            PopupTab.THEMES to R.string.tab_themes,
            PopupTab.SCRIPTS to R.string.tab_scripts,
            PopupTab.CLOAK to R.string.tab_cloak,
            PopupTab.RULES to R.string.tab_rules,
            PopupTab.WIDGETS to R.string.tab_widgets,
            PopupTab.HELP to R.string.tab_help
        )
        ScrollableTabRow(
            selectedTabIndex = tabs.indexOfFirst { it.first == uiState.activePopupTab }.coerceAtLeast(0),
            edgePadding = 12.dp,
            containerColor = palette.bg,
            contentColor = palette.primary,
            divider = { HorizontalDivider(color = palette.borderSubtle) },
            indicator = { tabPositions ->
                val idx = tabs.indexOfFirst { it.first == uiState.activePopupTab }
                if (idx in tabPositions.indices) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                        height = 2.5.dp,
                        color = palette.primary
                    )
                }
            }
        ) {
            tabs.forEach { (tab, labelRes) ->
                val selected = tab == uiState.activePopupTab
                Tab(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("popup_tab_${tab.name.lowercase()}"),
                    text = {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) palette.primary else palette.textSecondary,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        // Scrollable tab content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.activePopupTab) {
                PopupTab.SHIELD -> ShieldTabContent(
                    uiState = uiState,
                    onToggleAllSites = onToggleAllSites,
                    onToggleCurrentSite = onToggleCurrentSite,
                    onToggleSpotify = onToggleSpotify,
                    onToggleAutoMute = onToggleAutoMute,
                    onToggleCosmetic = onToggleCosmetic,
                    onToggleElegantUi = onToggleElegantUi,
                    onToggleDesktopMode = onToggleDesktopMode,
                    onToggleAutoOrientation = onToggleAutoOrientation,
                    onSaveCustomUserAgents = onSaveCustomUserAgents,
                    onOpenSpotify = {
                        onOpenUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL)
                        onClose()
                    },
                    onOpenInAppLogin = onOpenInAppLogin,
                    onImportSpotifyCookies = onImportSpotifyCookies,
                    onOpenThemes = { onSelectTab(PopupTab.THEMES) },
                    onOpenHelp = { onSelectTab(PopupTab.HELP) },
                    onDismissUpdateNotice = onDismissUpdateNotice
                )

                PopupTab.THEMES -> ThemesTabContent(
                    selectedTheme = uiState.selectedTheme,
                    onSelectTheme = onSelectTheme
                )

                PopupTab.SCRIPTS -> ScriptsTabContent(
                    scripts = uiState.userScripts,
                    onSaveScript = onSaveUserScript,
                    onToggleScript = onToggleUserScript,
                    onDeleteScript = onDeleteUserScript,
                    onImportScript = onImportUserScript,
                    onReloadPage = {
                        onReloadPage()
                        onClose()
                    }
                )

                PopupTab.CLOAK -> CloakTabContent(
                    activeCloakId = uiState.activeCloakId,
                    pendingCloakId = uiState.pendingCloakId,
                    cloakedAppPackage = uiState.cloakedAppPackage,
                    cloakedAppLabel = uiState.cloakedAppLabel,
                    pendingCloakedAppLabel = uiState.pendingCloakedAppLabel,
                    showShieldOrb = uiState.showShieldOrb,
                    onToggleShieldOrb = onToggleShieldOrb,
                    onStageCloakAlias = onStageCloakAlias,
                    onStageCopiedApp = onStageCopiedApp,
                    onRestartAndApply = onRestartAndApplyCloak,
                    onRestoreDefaultCloak = onRestoreDefaultCloak,
                    onShowMessage = onShowMessage
                )

                PopupTab.RULES -> RulesTabContent(
                    rulesets = rulesets,
                    recentEvents = uiState.recentEvents,
                    onToggleRuleset = onToggleRuleset
                )

                PopupTab.WIDGETS -> WidgetsGalleryTabContent(
                    uiState = uiState
                )

                PopupTab.HELP -> HelpTabContent(
                    uiState = uiState,
                    onOpenRateDialog = onOpenRateDialog,
                    onResetStats = onResetStats
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun QuickNavChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalBlockifyPalette.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(50.dp),
        color = palette.surfaceElevated.copy(alpha = if (enabled) 1f else 0.45f),
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) palette.primary else palette.textMuted,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) palette.textPrimary else palette.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShieldTabContent(
    uiState: BlockifyUiState,
    onToggleAllSites: (Boolean) -> Unit,
    onToggleCurrentSite: () -> Unit,
    onToggleSpotify: (Boolean) -> Unit,
    onToggleAutoMute: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleElegantUi: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleAutoOrientation: (Boolean) -> Unit,
    onSaveCustomUserAgents: (String, String) -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenInAppLogin: () -> Unit,
    onImportSpotifyCookies: (String) -> Unit,
    onOpenThemes: () -> Unit,
    onOpenHelp: () -> Unit,
    onDismissUpdateNotice: () -> Unit
) {
    val palette = LocalBlockifyPalette.current
    var showUaDialog by remember { mutableStateOf(false) }
    var showCookieDialog by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.block_ads_on),
        style = MaterialTheme.typography.titleMedium,
        color = palette.textSecondary
    )

    BlockifyToggleRow(
        title = stringResource(R.string.spotify_web_host),
        subtitle = if (uiState.allSitesEnabled && uiState.spotifyEnabled) {
            "Spotify ad shield & filters active"
        } else {
            "Ad blocking paused on Spotify"
        },
        icon = Icons.Filled.MusicNote,
        checked = uiState.allSitesEnabled && uiState.spotifyEnabled,
        onCheckedChange = { enabled ->
            onToggleAllSites(enabled)
            onToggleSpotify(enabled)
        },
        switchTestTag = "toggle_spotify"
    )

    if (!uiState.currentHost.contains("spotify.com")) {
        BlockifyToggleRow(
            title = uiState.currentHost,
            subtitle = "Tap label to return to Spotify Web",
            icon = Icons.Filled.Public,
            checked = !uiState.isCurrentHostExcluded,
            onCheckedChange = { onToggleCurrentSite() },
            switchTestTag = "toggle_specific_site",
            onTitleClick = onOpenSpotify
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BlockifyCounterPill(
            label = stringResource(R.string.ads_blocked_label),
            count = uiState.currentSiteBlockedCount,
            accent = palette.primary,
            modifier = Modifier.weight(1f)
        )
        BlockifyCounterPill(
            label = stringResource(R.string.total_ads_blocked_label),
            count = uiState.totalBlockedCount,
            accent = palette.secondary,
            modifier = Modifier.weight(1f)
        )
    }

    // Active Theme shortcut card
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)))
            .clickable { onOpenThemes() }
            .testTag("shield_theme_shortcut"),
        shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Theme: ${uiState.selectedTheme.displayName}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Tap to switch Pixel, One UI 9, ColorOS 17, or Xiaomi",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Text(
                text = "Change",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primary
            )
        }
    }

    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = "Spotify Web Engine",
        style = MaterialTheme.typography.titleMedium,
        color = palette.textSecondary
    )

    BlockifyToggleRow(
        title = stringResource(R.string.auto_mute_ads),
        subtitle = stringResource(R.string.auto_mute_ads_desc),
        icon = Icons.AutoMirrored.Filled.VolumeOff,
        checked = uiState.autoMuteAds,
        onCheckedChange = onToggleAutoMute,
        switchTestTag = "toggle_auto_mute"
    )

    BlockifyToggleRow(
        title = stringResource(R.string.hide_upgrade_prompts),
        subtitle = stringResource(R.string.hide_upgrade_prompts_desc),
        icon = Icons.Filled.VisibilityOff,
        checked = uiState.cosmeticBlocking,
        onCheckedChange = onToggleCosmetic,
        switchTestTag = "toggle_cosmetic"
    )

    BlockifyToggleRow(
        title = stringResource(R.string.elegant_ui),
        subtitle = stringResource(R.string.elegant_ui_desc),
        icon = Icons.Filled.Palette,
        checked = uiState.elegantUi,
        onCheckedChange = onToggleElegantUi,
        switchTestTag = "toggle_elegant_ui"
    )

    BlockifyToggleRow(
        title = stringResource(R.string.auto_orientation_mode),
        subtitle = stringResource(R.string.auto_orientation_mode_desc),
        icon = Icons.Filled.ScreenRotation,
        checked = uiState.autoOrientationMode,
        onCheckedChange = onToggleAutoOrientation,
        accentColor = palette.primary,
        switchTestTag = "toggle_auto_orientation"
    )

    BlockifyToggleRow(
        title = stringResource(R.string.desktop_mode),
        subtitle = if (uiState.autoOrientationMode) {
            "Managed automatically by orientation (turn off above to lock)"
        } else {
            stringResource(R.string.desktop_mode_desc)
        },
        icon = Icons.Filled.DesktopWindows,
        checked = uiState.desktopMode,
        onCheckedChange = { enabled ->
            if (uiState.autoOrientationMode) onToggleAutoOrientation(false)
            onToggleDesktopMode(enabled)
        },
        accentColor = palette.secondary,
        switchTestTag = "toggle_desktop_mode"
    )

    // Custom User-Agents card
    val hasCustomUa = uiState.customDesktopUa.isNotBlank() || uiState.customMobileUa.isNotBlank()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)))
            .clickable { showUaDialog = true }
            .testTag("open_custom_ua_card"),
        shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        color = palette.surfaceElevated,
        border = BorderStroke(
            1.dp,
            if (hasCustomUa) palette.primary.copy(alpha = 0.45f) else palette.borderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = null,
                tint = if (hasCustomUa) palette.primary else palette.secondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Custom User-Agents",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = if (hasCustomUa) {
                        "Custom UA active • Tap to edit Desktop & Mobile"
                    } else {
                        "Spotify-playable defaults • Tap to customize both modes"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Text(
                text = "Edit",
                style = MaterialTheme.typography.labelLarge,
                color = palette.primary
            )
        }
    }

    // In-App Google / Spotify Login + Cookie Import card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.google_login_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.google_login_desc),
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
                    onClick = onOpenInAppLogin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.secondary,
                        contentColor = palette.bg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("google_login_in_app_button")
                ) {
                    Text(
                        text = stringResource(R.string.google_login_button),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { showCookieDialog = true },
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_spotify_cookie_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cookie,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Import Cookie",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (uiState.showUpdateNotice) {
        Spacer(modifier = Modifier.height(4.dp))
        BlockifyUpdateNoticeCard(
            onLearnMore = onOpenHelp,
            onDismiss = onDismissUpdateNotice
        )
    }

    if (showUaDialog) {
        UserAgentEditorDialog(
            initialDesktopUa = uiState.customDesktopUa,
            initialMobileUa = uiState.customMobileUa,
            onSave = { desktop, mobile ->
                onSaveCustomUserAgents(desktop, mobile)
                showUaDialog = false
            },
            onDismiss = { showUaDialog = false }
        )
    }

    if (showCookieDialog) {
        CookieImportDialog(
            onImport = { raw ->
                onImportSpotifyCookies(raw)
                showCookieDialog = false
            },
            onDismiss = { showCookieDialog = false }
        )
    }
}

@Composable
private fun UserAgentEditorDialog(
    initialDesktopUa: String,
    initialMobileUa: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBlockifyPalette.current
    var desktopText by remember { mutableStateOf(initialDesktopUa) }
    var mobileText by remember { mutableStateOf(initialMobileUa) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                text = "Custom User-Agents",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            val context = LocalContext.current
            val defaultDesktopUa = remember { ChromeEnvironment.buildDesktopChromeUa(context) }
            val defaultPortraitUa = remember { ChromeEnvironment.buildPortraitChromeUa(context) }
            val presets = remember { ChromeEnvironment.buildSupportedPresets(context) }
            val desktopWarning = ChromeEnvironment.isUnsupportedSpotifyUa(desktopText)
            val mobileWarning = ChromeEnvironment.isUnsupportedSpotifyUa(mobileText)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Leave blank to use verified Spotify-playable Chrome defaults matched to your device's Chromium version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                Text(
                    text = "Desktop Mode (Landscape)",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primary
                )
                OutlinedTextField(
                    value = desktopText,
                    onValueChange = { desktopText = it },
                    placeholder = {
                        Text(
                            text = defaultDesktopUa,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    maxLines = 4,
                    isError = desktopWarning,
                    supportingText = if (desktopWarning) {
                        { Text("Spotify Web rejects Android, Mobile, iOS, and WebView tokens.") }
                    } else null,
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
                    text = "Portrait Mode (Chrome Desktop-Site)",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondary
                )
                OutlinedTextField(
                    value = mobileText,
                    onValueChange = { mobileText = it },
                    placeholder = {
                        Text(
                            text = defaultPortraitUa,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    maxLines = 4,
                    isError = mobileWarning,
                    supportingText = if (mobileWarning) {
                        { Text("Spotify Web rejects Android, Mobile, iOS, and WebView tokens. Tap Reset or a preset below.") }
                    } else null,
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

                Text(
                    text = "Supported Presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .clickable {
                                    if (preset.isDesktop) {
                                        desktopText = preset.userAgent
                                    } else {
                                        mobileText = preset.userAgent
                                    }
                                },
                            shape = RoundedCornerShape(50.dp),
                            color = palette.surface,
                            border = BorderStroke(
                                1.dp,
                                if (preset.isDesktop) palette.primary.copy(alpha = 0.45f)
                                else palette.secondary.copy(alpha = 0.45f)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (preset.isDesktop) palette.primary else palette.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        desktopText = ""
                        mobileText = ""
                    },
                    modifier = Modifier.testTag("reset_ua_button")
                ) {
                    Text("Reset", color = palette.textSecondary)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(desktopText.trim(), mobileText.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.bg
                ),
                modifier = Modifier.testTag("save_ua_button")
            ) {
                Text("Save & Reload")
            }
        }
    )
}

@Composable
private fun CookieImportDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    var cookieText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = {
            Text(
                text = "Import Spotify Session",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "If Google asks for a passkey or blocks WebView, paste your sp_dc cookie value, full Cookie header, or Cookie-Editor JSON from a signed-in browser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = cookieText,
                    onValueChange = { cookieText = it },
                    placeholder = {
                        Text(
                            text = "sp_dc=AQB... or raw token",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    minLines = 3,
                    maxLines = 6,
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
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val primaryClip = cm?.primaryClip
                        val clip = if (primaryClip != null && primaryClip.itemCount > 0) {
                            primaryClip.getItemAt(0)?.coerceToText(context)?.toString()
                        } else {
                            null
                        }
                        if (!clip.isNullOrBlank()) {
                            cookieText = clip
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
                    Text("Paste from clipboard", color = palette.textPrimary)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(cookieText) },
                enabled = cookieText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.bg
                ),
                modifier = Modifier.testTag("confirm_import_cookie_button")
            ) {
                Text("Import & Reload")
            }
        }
    )
}

@Composable
private fun RulesTabContent(
    rulesets: List<RulesetInfo>,
    recentEvents: List<BlockedEvent>,
    onToggleRuleset: (String, Boolean) -> Unit
) {
    val palette = LocalBlockifyPalette.current
    val totalDomains = rulesets.filter { it.isEnabled }.sumOf { it.ruleCount }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        color = palette.surfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.FilterList,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "${NumberFormat.getIntegerInstance().format(totalDomains)} active filter entries",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Extracted from Blockify's bundled declarativeNetRequest rules",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }

    rulesets.forEach { ruleset ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape((palette.cardRadius - 6.dp).coerceAtLeast(10.dp)),
            color = palette.surfaceElevated,
            border = BorderStroke(
                1.dp,
                if (ruleset.isEnabled) palette.primary.copy(alpha = 0.25f) else palette.borderSubtle
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = ruleset.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = NumberFormat.getIntegerInstance().format(ruleset.ruleCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ruleset.isEnabled) palette.primary else palette.textMuted
                        )
                    }
                    Text(
                        text = ruleset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BlockifyToggleSwitch(
                    checked = ruleset.isEnabled,
                    onCheckedChange = { onToggleRuleset(ruleset.id, it) },
                    testTag = "ruleset_toggle_${ruleset.id}"
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Recent Blocked Activity",
        style = MaterialTheme.typography.titleMedium,
        color = palette.textSecondary
    )

    if (recentEvents.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape((palette.cardRadius - 6.dp).coerceAtLeast(10.dp)),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No ads intercepted yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Play music on Spotify Web to see live blocked ads here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
    } else {
        val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
        recentEvents.take(12).forEach { event ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (event.isAdMute) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.Shield,
                        contentDescription = null,
                        tint = if (event.isAdMute) BlockifyAmber else palette.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.host,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = event.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatter.format(Date(event.timestampMs)),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpTabContent(
    uiState: BlockifyUiState,
    onOpenRateDialog: () -> Unit,
    onResetStats: () -> Unit
) {
    val palette = LocalBlockifyPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        color = palette.surfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.help_webview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }
            Text(
                text = stringResource(R.string.help_webview_body),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Text(
                text = "Extension ID: ${stringResource(R.string.blockify_extension_id)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.primary
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp)),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.help_facing_issues),
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            val tips = listOf(
                R.string.help_tip_1,
                R.string.help_tip_2,
                R.string.help_tip_3,
                R.string.help_tip_4
            )
            tips.forEach { res ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape((palette.cardRadius - 6.dp).coerceAtLeast(10.dp)),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = palette.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.help_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onOpenRateDialog,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.bg
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("help_rate_button")
        ) {
            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (uiState.userRating > 0) "Rated ${uiState.userRating}/5" else "Rate Blockify")
        }
        OutlinedButton(
            onClick = onResetStats,
            border = BorderStroke(1.dp, palette.border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("reset_stats_button")
        ) {
            Icon(
                Icons.Filled.RestartAlt,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset stats", color = palette.textSecondary)
        }
    }
}

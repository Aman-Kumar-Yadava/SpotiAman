package com.example.blockify.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.blockify.R
import com.example.blockify.data.AppThemeId
import com.example.blockify.data.BlockedEvent
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.CustomUaHistoryItem
import com.example.blockify.data.PopupTab
import com.example.blockify.data.RulesetInfo
import com.example.blockify.data.UserScript
import com.example.blockify.service.BlockifyShieldTileService
import com.example.blockify.ui.ChromeLoginHelper
import com.example.blockify.ui.components.BlockifyToggleRow
import com.example.blockify.ui.components.BlockifyToggleSwitch
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.LocalBlockifyPalette
import com.example.blockify.util.CloakAlias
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
    onToggleReloadOnOrientation: (Boolean) -> Unit,
    onSaveCustomUserAgents: (String, String) -> Unit,
    onDeleteUaHistory: (CustomUaHistoryItem) -> Unit,
    onClearUaHistory: () -> Unit,
    onOpenInAppLogin: () -> Unit,
    onImportSpotifyCookies: (String) -> Unit,
    onToggleRuleset: (String, Boolean) -> Unit,
    onSaveUserScript: (UserScript) -> Unit,
    onToggleUserScript: (String, Boolean) -> Unit,
    onDeleteUserScript: (String) -> Unit,
    onImportUserScript: (String, String?) -> Unit,
    onToggleShieldOrb: (Boolean) -> Unit,
    onStageCloakAlias: (CloakAlias) -> Unit,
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
    val palette = LocalBlockifyPalette.current
    val activeAlias = remember(uiState.activeCloakId) { CloakAlias.fromId(uiState.activeCloakId) }
    val headerTitle = if (activeAlias != CloakAlias.BLOCKIFY) activeAlias.label else stringResource(R.string.app_name)
    val isLoggedIn = remember(uiState.currentUrl, uiState.isPopupOpen, uiState.pageProgress) {
        ChromeLoginHelper.isSpotifyLoggedIn()
    }
    val statusColor by animateColorAsState(
        targetValue = if (uiState.isCurrentSiteProtected) palette.primary else BlockifyAmber,
        animationSpec = tween(220),
        label = "sheet_status_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 650.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.08f),
                        palette.bg,
                        palette.bg
                    )
                )
            )
            .navigationBarsPadding()
    ) {
        // Sleek Gradient Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(activeAlias.previewIconRes),
                contentDescription = headerTitle,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = if (uiState.isCurrentSiteProtected) "Protected • ${uiState.selectedTheme.displayName}" else "Paused • ${uiState.selectedTheme.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onOpenRateDialog,
                modifier = Modifier.testTag("popup_rate_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Rate SpotiAman",
                    tint = if (uiState.userRating > 0) palette.toggleEnd else palette.textSecondary,
                    modifier = Modifier.size(21.dp)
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
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Compact Quick Actions bar (hides Sign In chip automatically when signed in)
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
                onClick = onNavigateBack,
                testTag = "sheet_back_button",
                modifier = Modifier.weight(1f)
            )
            QuickNavChip(
                icon = Icons.Filled.Refresh,
                label = "Reload",
                enabled = true,
                onClick = {
                    onReloadPage()
                    onClose()
                },
                testTag = "sheet_reload_button",
                modifier = Modifier.weight(1f)
            )
            QuickNavChip(
                icon = Icons.Filled.Home,
                label = "Spotify",
                enabled = true,
                onClick = {
                    onOpenUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL)
                    onClose()
                },
                testTag = "sheet_home_button",
                modifier = Modifier.weight(1f)
            )
            if (!isLoggedIn) {
                QuickNavChip(
                    icon = Icons.Filled.AccountCircle,
                    label = "Sign In",
                    enabled = true,
                    onClick = onOpenInAppLogin,
                    testTag = "sheet_google_login_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Streamlined 6-tab navigation bar
        val tabs = listOf(
            PopupTab.SHIELD to R.string.tab_shield,
            PopupTab.THEMES to R.string.tab_themes,
            PopupTab.WIDGETS to R.string.tab_widgets,
            PopupTab.SCRIPTS to R.string.tab_scripts,
            PopupTab.CLOAK to R.string.tab_cloak,
            PopupTab.HELP to R.string.tab_help
        )
        ScrollableTabRow(
            selectedTabIndex = tabs.indexOfFirst { it.first == uiState.activePopupTab }.coerceAtLeast(0),
            edgePadding = 12.dp,
            containerColor = Color.Transparent,
            contentColor = palette.primary,
            divider = { HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.65f)) },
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
                val textColor by animateColorAsState(
                    targetValue = if (selected) palette.primary else palette.textSecondary,
                    animationSpec = tween(180),
                    label = "tab_text_color"
                )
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
                            color = textColor,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        // Animated tab body
        AnimatedContent(
            targetState = uiState.activePopupTab,
            transitionSpec = {
                (fadeIn(tween(190)) + slideInVertically(tween(190)) { it / 28 }) togetherWith
                    fadeOut(tween(110))
            },
            label = "popup_tab_content",
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        ) { currentTab ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (currentTab) {
                    PopupTab.SHIELD -> HomeTabContent(
                        uiState = uiState,
                        rulesets = rulesets,
                        isLoggedIn = isLoggedIn,
                        onToggleAllSites = onToggleAllSites,
                        onToggleCurrentSite = onToggleCurrentSite,
                        onToggleSpotify = onToggleSpotify,
                        onToggleAutoMute = onToggleAutoMute,
                        onToggleCosmetic = onToggleCosmetic,
                        onToggleRuleset = onToggleRuleset,
                        onToggleShieldOrb = onToggleShieldOrb,
                        onToggleDesktopMode = onToggleDesktopMode,
                        onToggleAutoOrientation = onToggleAutoOrientation,
                        onToggleReloadOnOrientation = onToggleReloadOnOrientation,
                        onSaveCustomUserAgents = onSaveCustomUserAgents,
                        onDeleteUaHistory = onDeleteUaHistory,
                        onClearUaHistory = onClearUaHistory,
                        onOpenSpotify = {
                            onOpenUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL)
                            onClose()
                        },
                        onOpenInAppLogin = onOpenInAppLogin,
                        onImportSpotifyCookies = onImportSpotifyCookies,
                        onShowMessage = onShowMessage
                    )

                    PopupTab.THEMES -> ThemesTabContent(
                        selectedTheme = uiState.selectedTheme,
                        elegantUi = uiState.elegantUi,
                        onToggleElegantUi = onToggleElegantUi,
                        onSelectTheme = onSelectTheme
                    )

                    PopupTab.WIDGETS -> WidgetsGalleryTabContent(
                        uiState = uiState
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
                        onStageCloakAlias = onStageCloakAlias,
                        onRestartAndApply = onRestartAndApplyCloak,
                        onRestoreDefaultCloak = onRestoreDefaultCloak,
                        onShowMessage = onShowMessage
                    )

                    PopupTab.HELP -> AboutTabContent(
                        uiState = uiState,
                        onOpenRateDialog = onOpenRateDialog,
                        onResetStats = onResetStats
                    )
                }

                // Subtle footer credit link
                if (currentTab != PopupTab.HELP) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SpotiAman • Built by Aman Kumar Yadav",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { onSelectTab(PopupTab.HELP) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("footer_credit_link")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun QuickNavChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalBlockifyPalette.current
    Surface(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(50.dp),
        color = palette.surfaceElevated.copy(alpha = if (enabled) 0.92f else 0.4f),
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) palette.primary else palette.textMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) palette.textPrimary else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalBlockifyPalette.current
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        color = palette.textMuted,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun CollapsibleMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalBlockifyPalette.current
    val cardShape = RoundedCornerShape((palette.cardRadius - 2.dp).coerceAtLeast(14.dp))
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "submenu_chevron"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceElevated.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) accent.copy(alpha = 0.42f) else palette.borderSubtle
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = palette.textSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(rotation)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun HomeTabContent(
    uiState: BlockifyUiState,
    rulesets: List<RulesetInfo>,
    isLoggedIn: Boolean,
    onToggleAllSites: (Boolean) -> Unit,
    onToggleCurrentSite: () -> Unit,
    onToggleSpotify: (Boolean) -> Unit,
    onToggleAutoMute: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleRuleset: (String, Boolean) -> Unit,
    onToggleShieldOrb: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleAutoOrientation: (Boolean) -> Unit,
    onToggleReloadOnOrientation: (Boolean) -> Unit,
    onSaveCustomUserAgents: (String, String) -> Unit,
    onDeleteUaHistory: (CustomUaHistoryItem) -> Unit,
    onClearUaHistory: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenInAppLogin: () -> Unit,
    onImportSpotifyCookies: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalBlockifyPalette.current
    val cardShape = RoundedCornerShape((palette.cardRadius - 2.dp).coerceAtLeast(14.dp))
    val isProtected = uiState.allSitesEnabled && uiState.spotifyEnabled
    val heroBorder by animateColorAsState(
        targetValue = if (isProtected) palette.primary.copy(alpha = 0.45f) else BlockifyAmber.copy(alpha = 0.4f),
        animationSpec = tween(240),
        label = "hero_shield_border"
    )

    var adBlockExpanded by remember { mutableStateOf(false) }
    var browserExpanded by remember { mutableStateOf(false) }
    var rulesExpanded by remember { mutableStateOf(false) }
    var showUaDialog by remember { mutableStateOf(false) }
    var showCookieDialog by remember { mutableStateOf(false) }

    val activeRulesCount = remember(rulesets) { rulesets.filter { it.isEnabled }.sumOf { it.ruleCount } }
    val enabledListsCount = remember(rulesets) { rulesets.count { it.isEnabled } }

    // 1. Hero Protection Card (shield toggle + compact inline stats)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, heroBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            (if (isProtected) palette.primary else BlockifyAmber).copy(alpha = 0.16f),
                            palette.surfaceElevated,
                            palette.secondary.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background((if (isProtected) palette.primary else BlockifyAmber).copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = if (isProtected) palette.primary else BlockifyAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.spotify_web_host),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isProtected) "Ad shield active" else "Protection paused",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isProtected) palette.primary else BlockifyAmber
                    )
                }
                BlockifyToggleSwitch(
                    checked = isProtected,
                    onCheckedChange = { enabled ->
                        onToggleAllSites(enabled)
                        onToggleSpotify(enabled)
                    },
                    testTag = "toggle_spotify"
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bg.copy(alpha = 0.5f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineStat(
                    label = stringResource(R.string.ads_blocked_label),
                    value = uiState.currentSiteBlockedCount,
                    color = palette.primary
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(palette.borderSubtle)
                )
                InlineStat(
                    label = stringResource(R.string.total_ads_blocked_label),
                    value = uiState.totalBlockedCount,
                    color = palette.secondary
                )
            }
        }
    }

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

    // 2. Quick Access Controls (front-and-center: Floating Shield toggle + Quick Settings Tile)
    SectionLabel("Quick Controls")
    BlockifyToggleRow(
        title = "Floating Shield Icon",
        subtitle = if (uiState.showShieldOrb) {
            "Visible over Spotify Web"
        } else {
            "Hidden — restore via Quick Settings tile"
        },
        icon = Icons.Filled.Shield,
        checked = uiState.showShieldOrb,
        onCheckedChange = onToggleShieldOrb,
        switchTestTag = "shield_toggle_orb"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceElevated.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quick Settings Tile",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Toggle shield icon from notification panel",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

    // 3. Account & Cookies (hides Sign In button automatically when signed in, keeps Cookies menu)
    SectionLabel("Account & Cookies")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLoggedIn) palette.primary.copy(alpha = 0.34f) else palette.secondary.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isLoggedIn) Icons.Filled.CheckCircle else Icons.Filled.Cookie,
                    contentDescription = null,
                    tint = if (isLoggedIn) palette.primary else palette.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLoggedIn) "Signed in to Spotify" else "Spotify Session & Cookies",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isLoggedIn) {
                            "Active session detected • Manage or back up cookies"
                        } else {
                            "Sign in directly or view, import & export cookies"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isLoggedIn) {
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
                        Text(stringResource(R.string.google_login_button), maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { showCookieDialog = true },
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f)),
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
                        text = if (isLoggedIn) "Manage Cookies" else "Cookies",
                        color = palette.primary,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // 4. Organized Collapsible Sub-Menus
    SectionLabel("Settings")

    CollapsibleMenuCard(
        icon = Icons.Filled.FilterList,
        title = "Ad Blocking & Rules",
        subtitle = "$enabledListsCount lists • ${NumberFormat.getIntegerInstance().format(activeRulesCount)} rules active",
        accent = palette.primary,
        expanded = adBlockExpanded,
        onToggle = { adBlockExpanded = !adBlockExpanded },
        testTag = "submenu_ad_blocking"
    ) {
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

        // Nested Rulesets & Recent Activity sub-menu
        CollapsibleMenuCard(
            icon = Icons.Outlined.Shield,
            title = "Filter Rulesets & Activity",
            subtitle = if (uiState.recentEvents.isEmpty()) {
                "$enabledListsCount of ${rulesets.size} lists enabled"
            } else {
                "$enabledListsCount lists • ${uiState.recentEvents.size} recent blocks"
            },
            accent = palette.secondary,
            expanded = rulesExpanded,
            onToggle = { rulesExpanded = !rulesExpanded },
            testTag = "submenu_filter_rules"
        ) {
            RulesSectionContent(
                rulesets = rulesets,
                recentEvents = uiState.recentEvents,
                onToggleRuleset = onToggleRuleset
            )
        }
    }

    val hasCustomUa = uiState.customDesktopUa.isNotBlank() || uiState.customMobileUa.isNotBlank()
    val browserSubtitle = buildString {
        append(if (uiState.desktopMode) "Desktop" else "Mobile")
        append(if (uiState.autoOrientationMode) " • Auto-rotate" else " • Locked")
        if (hasCustomUa) append(" • Custom UA")
    }
    CollapsibleMenuCard(
        icon = Icons.Filled.Language,
        title = "Browser & Display",
        subtitle = browserSubtitle,
        accent = palette.secondary,
        expanded = browserExpanded,
        onToggle = { browserExpanded = !browserExpanded },
        testTag = "submenu_browser_display"
    ) {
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
            title = stringResource(R.string.reload_on_orientation_change),
            subtitle = if (uiState.reloadOnOrientationChange) {
                stringResource(R.string.reload_on_orientation_change_desc)
            } else {
                "Never reloads page when rotating device"
            },
            icon = Icons.Filled.Refresh,
            checked = uiState.reloadOnOrientationChange,
            onCheckedChange = onToggleReloadOnOrientation,
            accentColor = palette.secondary,
            switchTestTag = "toggle_reload_on_orientation"
        )
        BlockifyToggleRow(
            title = stringResource(R.string.desktop_mode),
            subtitle = if (uiState.autoOrientationMode) {
                "Auto-managed by screen orientation"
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
        val uaSubtitle = buildString {
            append(if (hasCustomUa) "Custom UA active" else "Chrome 159 default")
            if (uiState.customUaHistory.isNotEmpty()) {
                append(" • ${uiState.customUaHistory.size} saved")
            } else {
                append(" • 2026 DRM presets")
            }
        }
        CompactActionRow(
            icon = Icons.Filled.Tune,
            title = "Custom User-Agents",
            subtitle = uaSubtitle,
            accent = if (hasCustomUa) palette.primary else palette.secondary,
            onClick = { showUaDialog = true },
            testTag = "open_custom_ua_card"
        )
    }

    if (showUaDialog) {
        UserAgentEditorDialog(
            initialDesktopUa = uiState.customDesktopUa,
            initialMobileUa = uiState.customMobileUa,
            history = uiState.customUaHistory,
            onSave = { desktop, mobile ->
                onSaveCustomUserAgents(desktop, mobile)
                showUaDialog = false
            },
            onDeleteHistory = onDeleteUaHistory,
            onClearHistory = onClearUaHistory,
            onDismiss = { showUaDialog = false }
        )
    }

    if (showCookieDialog) {
        CookieManagerDialog(
            initialTabIndex = 0,
            onImport = { raw ->
                onImportSpotifyCookies(raw)
                showCookieDialog = false
            },
            onShowMessage = onShowMessage,
            onDismiss = { showCookieDialog = false }
        )
    }
}

@Composable
private fun InlineStat(label: String, value: Int, color: Color) {
    val formatted = remember(value) { NumberFormat.getIntegerInstance().format(value) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalBlockifyPalette.current.textSecondary,
            maxLines = 1
        )
        Text(
            text = formatted,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
private fun CompactActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalBlockifyPalette.current
    val shape = RoundedCornerShape((palette.cardRadius - 4.dp).coerceAtLeast(12.dp))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onClick() }
            .testTag(testTag),
        shape = shape,
        color = palette.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, palette.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun RulesSectionContent(
    rulesets: List<RulesetInfo>,
    recentEvents: List<BlockedEvent>,
    onToggleRuleset: (String, Boolean) -> Unit
) {
    val palette = LocalBlockifyPalette.current
    rulesets.forEach { ruleset ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, if (ruleset.isEnabled) palette.primary.copy(alpha = 0.25f) else palette.borderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = ruleset.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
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
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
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

    SectionLabel("Recent Activity")
    if (recentEvents.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.borderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("No ads intercepted yet", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
        }
    } else {
        val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
        recentEvents.take(8).forEach { event ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (event.isAdMute) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.Shield,
                        contentDescription = null,
                        tint = if (event.isAdMute) BlockifyAmber else palette.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(event.host, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(event.reason, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(formatter.format(Date(event.timestampMs)), style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
            }
        }
    }
}

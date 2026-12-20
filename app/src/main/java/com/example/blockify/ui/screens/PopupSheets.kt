package com.example.blockify.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.blockify.R
import com.example.blockify.data.BlockedEvent
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.PopupTab
import com.example.blockify.data.RulesetInfo
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.ui.components.BlockifyCounterPill
import com.example.blockify.ui.components.BlockifyToggleRow
import com.example.blockify.ui.components.BlockifyToggleSwitch
import com.example.blockify.ui.components.BlockifyUpdateNoticeCard
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.BlockifyAqua
import com.example.blockify.ui.theme.BlockifyBorder
import com.example.blockify.ui.theme.BlockifyBorderSubtle
import com.example.blockify.ui.theme.BlockifyCoral
import com.example.blockify.ui.theme.BlockifyGlowYellow
import com.example.blockify.ui.theme.BlockifyMint
import com.example.blockify.ui.theme.BlockifyObsidian
import com.example.blockify.ui.theme.BlockifySurface
import com.example.blockify.ui.theme.BlockifySurfaceElevated
import com.example.blockify.ui.theme.BlockifySurfaceHigh
import com.example.blockify.ui.theme.BlockifyTextMuted
import com.example.blockify.ui.theme.BlockifyTextPrimary
import com.example.blockify.ui.theme.BlockifyTextSecondary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BlockifyPopupSheetContent(
    uiState: BlockifyUiState,
    rulesets: List<RulesetInfo>,
    onSelectTab: (PopupTab) -> Unit,
    onToggleAllSites: (Boolean) -> Unit,
    onToggleCurrentSite: () -> Unit,
    onToggleSpotify: (Boolean) -> Unit,
    onToggleAutoMute: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleRuleset: (String, Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddException: (String) -> Boolean,
    onRemoveException: (String) -> Unit,
    onDismissUpdateNotice: () -> Unit,
    onOpenRateDialog: () -> Unit,
    onResetStats: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 640.dp)
            .background(BlockifyObsidian)
            .navigationBarsPadding()
    ) {
        // Branded Header matching popup.html
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.blockify_logo_mark),
                contentDescription = stringResource(R.string.cd_blockify_logo),
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = BlockifyTextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.blockify_version),
                        style = MaterialTheme.typography.labelSmall,
                        color = BlockifyTextMuted
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (uiState.isCurrentSiteProtected) BlockifyMint else BlockifyAmber)
                    )
                    Text(
                        text = if (uiState.isCurrentSiteProtected) "Active" else "Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.isCurrentSiteProtected) BlockifyMint else BlockifyAmber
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
                    tint = if (uiState.userRating > 0) BlockifyGlowYellow else BlockifyTextSecondary,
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
                    tint = BlockifyTextSecondary,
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
                    tint = BlockifyTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Clean 4-tab bar
        val tabs = listOf(
            PopupTab.SHIELD to R.string.tab_shield,
            PopupTab.RULES to R.string.tab_rules,
            PopupTab.SITES to R.string.tab_sites,
            PopupTab.HELP to R.string.tab_help
        )
        TabRow(
            selectedTabIndex = tabs.indexOfFirst { it.first == uiState.activePopupTab },
            containerColor = BlockifyObsidian,
            contentColor = BlockifyMint,
            divider = { HorizontalDivider(color = BlockifyBorderSubtle) },
            indicator = { tabPositions ->
                val idx = tabs.indexOfFirst { it.first == uiState.activePopupTab }
                if (idx in tabPositions.indices) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                        height = 2.5.dp,
                        color = BlockifyMint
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
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) BlockifyMint else BlockifyTextSecondary,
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
                    onToggleDesktopMode = onToggleDesktopMode,
                    onOpenSpotify = {
                        onOpenUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL)
                        onClose()
                    },
                    onOpenHelp = { onSelectTab(PopupTab.HELP) },
                    onDismissUpdateNotice = onDismissUpdateNotice
                )

                PopupTab.RULES -> RulesTabContent(
                    rulesets = rulesets,
                    recentEvents = uiState.recentEvents,
                    onToggleRuleset = onToggleRuleset
                )

                PopupTab.SITES -> SitesTabContent(
                    uiState = uiState,
                    onOpenUrl = { url ->
                        onOpenUrl(url)
                        onClose()
                    },
                    onAddException = onAddException,
                    onRemoveException = onRemoveException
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
private fun ShieldTabContent(
    uiState: BlockifyUiState,
    onToggleAllSites: (Boolean) -> Unit,
    onToggleCurrentSite: () -> Unit,
    onToggleSpotify: (Boolean) -> Unit,
    onToggleAutoMute: (Boolean) -> Unit,
    onToggleCosmetic: (Boolean) -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenHelp: () -> Unit,
    onDismissUpdateNotice: () -> Unit
) {
    Text(
        text = stringResource(R.string.block_ads_on),
        style = MaterialTheme.typography.titleMedium,
        color = BlockifyTextSecondary
    )

    // Master switch ("All Websites") matching popup.html
    BlockifyToggleRow(
        title = stringResource(R.string.all_websites),
        subtitle = if (uiState.allSitesEnabled) "Filter rulesets & scripts active" else "Ad blocking paused globally",
        icon = Icons.Filled.Public,
        checked = uiState.allSitesEnabled,
        onCheckedChange = onToggleAllSites,
        switchTestTag = "toggle_all_sites"
    )

    if (uiState.allSitesEnabled) {
        val isSpotifyPage = uiState.currentHost.contains("spotify.com")

        // Active site toggle ("specific_site")
        BlockifyToggleRow(
            title = uiState.currentHost,
            subtitle = if (uiState.isCurrentHostExcluded) "Added to exceptions" else "Current page protection",
            icon = if (isSpotifyPage) Icons.Filled.MusicNote else Icons.Filled.Language,
            checked = !uiState.isCurrentHostExcluded,
            onCheckedChange = { onToggleCurrentSite() },
            switchTestTag = "toggle_specific_site"
        )

        // Separate open.spotify.com toggle when browsing another site (exact popup.js behavior)
        if (!isSpotifyPage) {
            BlockifyToggleRow(
                title = stringResource(R.string.spotify_web_host),
                subtitle = "Tap label to return to Spotify Web",
                icon = Icons.Filled.MusicNote,
                checked = uiState.spotifyEnabled,
                onCheckedChange = onToggleSpotify,
                switchTestTag = "toggle_spotify",
                onTitleClick = onOpenSpotify
            )
        }
    }

    // Blocked counters matching #counter_p and #blocked-count in popup.html
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BlockifyCounterPill(
            label = stringResource(R.string.ads_blocked_label),
            count = uiState.currentSiteBlockedCount,
            accent = BlockifyMint,
            modifier = Modifier.weight(1f)
        )
        BlockifyCounterPill(
            label = stringResource(R.string.total_ads_blocked_label),
            count = uiState.totalBlockedCount,
            accent = BlockifyAqua,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = "Spotify Web Engine",
        style = MaterialTheme.typography.titleMedium,
        color = BlockifyTextSecondary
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
        title = stringResource(R.string.desktop_mode),
        subtitle = stringResource(R.string.desktop_mode_desc),
        icon = Icons.Filled.DesktopWindows,
        checked = uiState.desktopMode,
        onCheckedChange = onToggleDesktopMode,
        accentColor = BlockifyAqua,
        switchTestTag = "toggle_desktop_mode"
    )

    if (uiState.showUpdateNotice) {
        Spacer(modifier = Modifier.height(4.dp))
        BlockifyUpdateNoticeCard(
            onLearnMore = onOpenHelp,
            onDismiss = onDismissUpdateNotice
        )
    }
}

@Composable
private fun RulesTabContent(
    rulesets: List<RulesetInfo>,
    recentEvents: List<BlockedEvent>,
    onToggleRuleset: (String, Boolean) -> Unit
) {
    val totalDomains = rulesets.filter { it.isEnabled }.sumOf { it.ruleCount }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BlockifySurfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BlockifyMint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.FilterList,
                contentDescription = null,
                tint = BlockifyMint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "${NumberFormat.getIntegerInstance().format(totalDomains)} active filter entries",
                    style = MaterialTheme.typography.titleMedium,
                    color = BlockifyTextPrimary
                )
                Text(
                    text = "Extracted from Blockify's bundled declarativeNetRequest rules",
                    style = MaterialTheme.typography.bodySmall,
                    color = BlockifyTextSecondary
                )
            }
        }
    }

    rulesets.forEach { ruleset ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = BlockifySurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (ruleset.isEnabled) BlockifyMint.copy(alpha = 0.25f) else BlockifyBorderSubtle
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
                            color = BlockifyTextPrimary
                        )
                        Text(
                            text = NumberFormat.getIntegerInstance().format(ruleset.ruleCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ruleset.isEnabled) BlockifyMint else BlockifyTextMuted
                        )
                    }
                    Text(
                        text = ruleset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = BlockifyTextSecondary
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
        color = BlockifyTextSecondary
    )

    if (recentEvents.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = BlockifySurface,
            border = BorderStroke(1.dp, BlockifyBorderSubtle)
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
                    tint = BlockifyTextMuted,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No ads intercepted yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = BlockifyTextSecondary
                )
                Text(
                    text = "Play music on Spotify Web or browse YouTube to see live blocks here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BlockifyTextMuted
                )
            }
        }
    } else {
        val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
        recentEvents.take(12).forEach { event ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BlockifySurface,
                border = BorderStroke(1.dp, BlockifyBorderSubtle)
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
                        tint = if (event.isAdMute) BlockifyAmber else BlockifyMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.host,
                            style = MaterialTheme.typography.labelMedium,
                            color = BlockifyTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = event.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = BlockifyTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formatter.format(Date(event.timestampMs)),
                        style = MaterialTheme.typography.labelSmall,
                        color = BlockifyTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SitesTabContent(
    uiState: BlockifyUiState,
    onOpenUrl: (String) -> Unit,
    onAddException: (String) -> Boolean,
    onRemoveException: (String) -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf(false) }
    var exceptionInput by remember { mutableStateOf("") }
    var exceptionError by remember { mutableStateOf(false) }

    Text(
        text = "Open Website in Blockify",
        style = MaterialTheme.typography.titleMedium,
        color = BlockifyTextSecondary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = urlInput,
            onValueChange = {
                urlInput = it
                urlError = false
            },
            placeholder = { Text("open.spotify.com or URL") },
            singleLine = true,
            isError = urlError,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(
                onGo = {
                    val normalized = AdBlockEngine.normalizeUserUrl(urlInput)
                    if (normalized != null) {
                        onOpenUrl(normalized)
                    } else {
                        urlError = true
                    }
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BlockifyMint,
                unfocusedBorderColor = BlockifyBorder,
                focusedTextColor = BlockifyTextPrimary,
                unfocusedTextColor = BlockifyTextPrimary,
                cursorColor = BlockifyMint
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("custom_url_input")
        )
        Button(
            onClick = {
                val normalized = AdBlockEngine.normalizeUserUrl(urlInput)
                if (normalized != null) {
                    onOpenUrl(normalized)
                } else {
                    urlError = true
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = BlockifyMint,
                contentColor = BlockifyObsidian
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(54.dp)
                .testTag("open_custom_url_button")
        ) {
            Icon(
                imageVector = Icons.Filled.OpenInBrowser,
                contentDescription = "Open website",
                modifier = Modifier.size(20.dp)
            )
        }
    }
    if (urlError) {
        Text(
            text = stringResource(R.string.error_invalid_url),
            style = MaterialTheme.typography.bodySmall,
            color = BlockifyCoral
        )
    }

    Text(
        text = "Supported Quick Sites",
        style = MaterialTheme.typography.titleMedium,
        color = BlockifyTextSecondary
    )
    BlockifyUiState.QUICK_SITES.forEach { site ->
        val isCurrent = uiState.currentHost.contains(site.host.removePrefix("www."))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenUrl(site.url) }
                .testTag("quick_site_${site.host}"),
            shape = RoundedCornerShape(14.dp),
            color = if (isCurrent) BlockifySurfaceHigh else BlockifySurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (isCurrent) BlockifyMint.copy(alpha = 0.55f) else BlockifyBorderSubtle
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(BlockifyMint.copy(alpha = 0.22f), BlockifyAqua.copy(alpha = 0.2f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (site.host.contains("spotify")) Icons.Filled.MusicNote else Icons.Filled.Language,
                        contentDescription = null,
                        tint = BlockifyMint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = site.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = BlockifyTextPrimary
                    )
                    Text(
                        text = site.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = BlockifyTextSecondary
                    )
                }
                if (isCurrent) {
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelSmall,
                        color = BlockifyMint
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Exceptions (Allowlist)",
        style = MaterialTheme.typography.titleMedium,
        color = BlockifyTextSecondary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = exceptionInput,
            onValueChange = {
                exceptionInput = it
                exceptionError = false
            },
            placeholder = { Text("Add domain to allow...") },
            singleLine = true,
            isError = exceptionError,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BlockifyMint,
                unfocusedBorderColor = BlockifyBorder,
                focusedTextColor = BlockifyTextPrimary,
                unfocusedTextColor = BlockifyTextPrimary,
                cursorColor = BlockifyMint
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("exception_domain_input")
        )
        OutlinedButton(
            onClick = {
                if (onAddException(exceptionInput)) {
                    exceptionInput = ""
                    exceptionError = false
                } else {
                    exceptionError = true
                }
            },
            border = BorderStroke(1.dp, BlockifyMint.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(54.dp)
                .testTag("add_exception_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.cd_add_exception),
                tint = BlockifyMint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
    if (uiState.exceptions.isEmpty()) {
        Text(
            text = "No excluded domains. Blockify shields all supported websites.",
            style = MaterialTheme.typography.bodySmall,
            color = BlockifyTextMuted
        )
    } else {
        uiState.exceptions.sorted().forEach { host ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BlockifySurface,
                border = BorderStroke(1.dp, BlockifyBorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = host,
                        style = MaterialTheme.typography.labelMedium,
                        color = BlockifyTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onRemoveException(host) },
                        modifier = Modifier.testTag("remove_exception_$host")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_remove_exception),
                            tint = BlockifyTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BlockifySurfaceHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BlockifyMint.copy(alpha = 0.35f))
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
                    tint = BlockifyMint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.help_webview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = BlockifyTextPrimary
                )
            }
            Text(
                text = stringResource(R.string.help_webview_body),
                style = MaterialTheme.typography.bodySmall,
                color = BlockifyTextSecondary
            )
            Text(
                text = "Extension ID: ${stringResource(R.string.blockify_extension_id)}",
                style = MaterialTheme.typography.labelSmall,
                color = BlockifyMint
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BlockifySurfaceElevated,
        border = BorderStroke(1.dp, BlockifyBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.help_facing_issues),
                style = MaterialTheme.typography.titleMedium,
                color = BlockifyTextPrimary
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
                            .background(BlockifyMint)
                    )
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodySmall,
                        color = BlockifyTextSecondary
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = BlockifySurface,
        border = BorderStroke(1.dp, BlockifyBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = BlockifyAqua,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.help_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = BlockifyTextSecondary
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
                containerColor = BlockifyMint,
                contentColor = BlockifyObsidian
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
            border = BorderStroke(1.dp, BlockifyBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("reset_stats_button")
        ) {
            Icon(
                Icons.Filled.RestartAlt,
                contentDescription = null,
                tint = BlockifyTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset stats", color = BlockifyTextSecondary)
        }
    }
}

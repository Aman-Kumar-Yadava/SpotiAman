package com.example.blockify.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blockify.R
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.PopupTab
import com.example.blockify.ui.components.RateUsDialog
import com.example.blockify.ui.screens.BlockifyPopupSheetContent
import com.example.blockify.ui.screens.SpotifyWebScreen
import com.example.blockify.ui.screens.WebPlayerController
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.BlockifyBorder
import com.example.blockify.ui.theme.BlockifyBorderSubtle
import com.example.blockify.ui.theme.BlockifyMint
import com.example.blockify.ui.theme.BlockifyObsidian
import com.example.blockify.ui.theme.BlockifySurface
import com.example.blockify.ui.theme.BlockifySurfaceElevated
import com.example.blockify.ui.theme.BlockifySurfaceHigh
import com.example.blockify.ui.theme.BlockifyTextMuted
import com.example.blockify.ui.theme.BlockifyTextPrimary
import com.example.blockify.ui.theme.BlockifyTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockifyApp(viewModel: BlockifyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val controller = remember { WebPlayerController() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    BackHandler(enabled = uiState.isPopupOpen || uiState.canGoBack) {
        when {
            uiState.isPopupOpen -> viewModel.setPopupOpen(false)
            else -> controller.goBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlockifyObsidian)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek minimal browser + Blockify toolbar above Spotify Web
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BlockifySurface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { controller.goBack() },
                        enabled = uiState.canGoBack,
                        modifier = Modifier.testTag("nav_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = if (uiState.canGoBack) BlockifyTextPrimary else BlockifyTextMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Active site domain pill (tap to open Sites switcher)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { viewModel.setPopupOpen(true, PopupTab.SITES) }
                            .testTag("url_domain_pill"),
                        shape = RoundedCornerShape(50.dp),
                        color = BlockifySurfaceElevated,
                        border = BorderStroke(1.dp, BlockifyBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (uiState.isCurrentSiteProtected) BlockifyMint else BlockifyAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.currentHost,
                                style = MaterialTheme.typography.labelMedium,
                                color = BlockifyTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (uiState.desktopMode) {
                                Text(
                                    text = "DESKTOP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BlockifyTextMuted
                                )
                            }
                        }
                    }

                    if (!uiState.currentHost.contains("spotify.com")) {
                        IconButton(
                            onClick = { controller.loadUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL) },
                            modifier = Modifier.testTag("nav_home_spotify_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = stringResource(R.string.cd_open_spotify_home),
                                tint = BlockifyMint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { controller.reload() },
                        modifier = Modifier.testTag("nav_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_reload_page),
                            tint = BlockifyTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Glowing Blockify Extension Shield button + live badge
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { viewModel.setPopupOpen(true, PopupTab.SHIELD) }
                            .testTag("blockify_shield_button")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (uiState.isCurrentSiteProtected) {
                                BlockifyMint.copy(alpha = 0.16f)
                            } else {
                                BlockifySurfaceHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isCurrentSiteProtected) BlockifyMint.copy(alpha = 0.55f) else BlockifyBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isCurrentSiteProtected) Icons.Filled.Shield else Icons.Outlined.Shield,
                                    contentDescription = stringResource(R.string.cd_open_blockify_controls),
                                    tint = if (uiState.isCurrentSiteProtected) BlockifyMint else BlockifyTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uiState.currentSiteBlockedCount.coerceAtMost(999).toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.isCurrentSiteProtected) BlockifyMint else BlockifyTextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Persistent Spotify Web Player
            SpotifyWebScreen(
                uiState = uiState,
                viewModel = viewModel,
                controller = controller,
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding()
            )
        }

        // Animated Ad-Break Muted banner
        AnimatedVisibility(
            visible = uiState.isAdBreakMuted,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = BlockifySurfaceHigh,
                border = BorderStroke(1.dp, BlockifyAmber.copy(alpha = 0.65f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(BlockifyAmber)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = BlockifyAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.ad_break_muted),
                        style = MaterialTheme.typography.labelLarge,
                        color = BlockifyTextPrimary
                    )
                    TextButton(onClick = { viewModel.unmuteManually() }) {
                        Text("Unmute", color = BlockifyMint)
                    }
                }
            }
        }

        // Ephemeral status feedback pill
        AnimatedVisibility(
            visible = uiState.statusToast != null && !uiState.isPopupOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 20.dp, end = 20.dp)
        ) {
            uiState.statusToast?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = BlockifySurfaceHigh.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, BlockifyMint.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = BlockifyTextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    // Blockify Extension Popup Controls Modal Sheet
    if (uiState.isPopupOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setPopupOpen(false) },
            sheetState = sheetState,
            containerColor = BlockifyObsidian,
            contentColor = BlockifyTextPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            BlockifyPopupSheetContent(
                uiState = uiState,
                rulesets = viewModel.getRulesetInfos(),
                onSelectTab = viewModel::selectPopupTab,
                onToggleAllSites = viewModel::toggleAllSites,
                onToggleCurrentSite = viewModel::toggleCurrentSite,
                onToggleSpotify = viewModel::toggleSpotify,
                onToggleAutoMute = viewModel::toggleAutoMute,
                onToggleCosmetic = viewModel::toggleCosmeticBlocking,
                onToggleDesktopMode = viewModel::toggleDesktopMode,
                onToggleRuleset = viewModel::toggleRuleset,
                onOpenUrl = { url -> controller.loadUrl(url) },
                onAddException = viewModel::addException,
                onRemoveException = viewModel::removeException,
                onDismissUpdateNotice = viewModel::dismissUpdateNotice,
                onOpenRateDialog = { viewModel.setShowRateDialog(true) },
                onResetStats = viewModel::resetStats,
                onClose = { viewModel.setPopupOpen(false) }
            )
        }
    }

    if (uiState.showRateDialog) {
        RateUsDialog(
            initialRating = uiState.userRating,
            onSubmit = viewModel::submitRating,
            onDismiss = { viewModel.setShowRateDialog(false) }
        )
    }
}

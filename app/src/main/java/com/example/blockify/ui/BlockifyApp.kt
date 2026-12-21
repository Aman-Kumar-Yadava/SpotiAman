package com.example.blockify.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.blockify.R
import com.example.blockify.data.PopupTab
import com.example.blockify.ui.components.RateUsDialog
import com.example.blockify.ui.screens.BlockifyPopupSheetContent
import com.example.blockify.ui.screens.SpotifyWebScreen
import com.example.blockify.ui.screens.WebPlayerController
import com.example.blockify.ui.theme.BlockifyAmber
import com.example.blockify.ui.theme.LocalBlockifyPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockifyApp(viewModel: BlockifyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalBlockifyPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember { WebPlayerController() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Draggable offset for the discreet floating Blockify Shield Orb
    var orbOffsetX by remember { mutableFloatStateOf(0f) }
    var orbOffsetY by remember { mutableFloatStateOf(0f) }

    // Runtime POST_NOTIFICATIONS request on Android 13+ for the Notification Media Player
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                com.example.blockify.media.BlockifyMediaService.sync(context)
            }
        }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (granted) {
                com.example.blockify.media.BlockifyMediaService.sync(context)
            } else {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            com.example.blockify.media.BlockifyMediaService.sync(context)
        }
    }

    val pendingDeepLink by viewModel.pendingDeepLinkUrl.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDeepLink) {
        val url = pendingDeepLink ?: return@LaunchedEffect
        if (controller.webView != null) {
            viewModel.consumeDeepLinkUrl()
            controller.loadUrl(url)
        }
    }

    BackHandler(enabled = uiState.isPopupOpen || uiState.canGoBack) {
        when {
            uiState.isPopupOpen -> viewModel.setPopupOpen(false)
            else -> controller.goBack()
        }
    }

    // Pure Full-Screen Mobile UI — NO browser header!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        SpotifyWebScreen(
            uiState = uiState,
            viewModel = viewModel,
            controller = controller,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        )

        // Draggable Floating Blockify Shield Orb (shown/hidden by the Shield menu & Quick Settings tile)
        AnimatedVisibility(
            visible = uiState.showShieldOrb,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 14.dp, end = 12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .offset { IntOffset(orbOffsetX.roundToInt(), orbOffsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            orbOffsetX += dragAmount.x
                            orbOffsetY += dragAmount.y
                        }
                    }
                    .shadow(10.dp, RoundedCornerShape(50.dp))
                    .clip(RoundedCornerShape(50.dp))
                    .clickable { viewModel.setPopupOpen(true, PopupTab.SHIELD) }
                    .testTag("blockify_shield_button"),
                shape = RoundedCornerShape(50.dp),
                color = androidx.compose.ui.graphics.Color.Transparent,
                border = BorderStroke(
                    width = 1.25.dp,
                    color = if (uiState.isCurrentSiteProtected) palette.primary.copy(alpha = 0.72f) else palette.border
                )
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(
                                    if (uiState.isCurrentSiteProtected) palette.primary.copy(alpha = 0.2f) else palette.surfaceHigh.copy(alpha = 0.92f),
                                    palette.bg.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isCurrentSiteProtected) Icons.Filled.Shield else Icons.Outlined.Shield,
                        contentDescription = stringResource(R.string.cd_floating_shield),
                        tint = if (uiState.isCurrentSiteProtected) palette.primary else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = uiState.currentSiteBlockedCount.coerceAtMost(999).toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (uiState.isCurrentSiteProtected) palette.primary else palette.textMuted
                    )
                }
            }
        }

        // Animated Ad-Break Muted pill
        AnimatedVisibility(
            visible = uiState.isAdBreakMuted,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp, start = 16.dp, end = 86.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = palette.surfaceHigh.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, BlockifyAmber.copy(alpha = 0.65f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Ad muted",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    TextButton(onClick = { viewModel.unmuteManually() }) {
                        Text("Unmute", color = palette.primary)
                    }
                }
            }
        }

        // Ephemeral status toast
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
                    color = palette.surfaceHigh.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (uiState.isPopupOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setPopupOpen(false) },
            sheetState = sheetState,
            containerColor = palette.bg,
            contentColor = palette.textPrimary,
            shape = RoundedCornerShape(topStart = palette.cardRadius + 4.dp, topEnd = palette.cardRadius + 4.dp),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            BlockifyPopupSheetContent(
                uiState = uiState,
                rulesets = viewModel.getRulesetInfos(),
                onSelectTab = viewModel::selectPopupTab,
                onSelectTheme = viewModel::selectTheme,
                onToggleAllSites = viewModel::toggleAllSites,
                onToggleCurrentSite = viewModel::toggleCurrentSite,
                onToggleSpotify = viewModel::toggleSpotify,
                onToggleAutoMute = viewModel::toggleAutoMute,
                onToggleCosmetic = viewModel::toggleCosmeticBlocking,
                onToggleElegantUi = viewModel::toggleElegantUi,
                onToggleDesktopMode = viewModel::toggleDesktopMode,
                onToggleAutoOrientation = viewModel::toggleAutoOrientationMode,
                onToggleReloadOnOrientation = viewModel::toggleReloadOnOrientationChange,
                onSaveCustomUserAgents = viewModel::saveCustomUserAgents,
                onDeleteUaHistory = viewModel::deleteUaHistoryItem,
                onClearUaHistory = viewModel::clearUaHistory,
                onOpenInAppLogin = {
                    viewModel.setPopupOpen(false)
                    controller.openInAppLogin(ChromeLoginHelper.SPOTIFY_LOGIN_URL)
                },
                onImportSpotifyCookies = { raw ->
                    val (ok, msg) = ChromeLoginHelper.injectSpotifyCookies(raw)
                    viewModel.showStatusMessage(msg)
                    if (ok) {
                        controller.loadUrl(com.example.blockify.data.BlockifyUiState.DEFAULT_SPOTIFY_URL)
                        viewModel.setPopupOpen(false)
                    }
                },
                onToggleRuleset = viewModel::toggleRuleset,
                onSaveUserScript = viewModel::saveUserScript,
                onToggleUserScript = viewModel::toggleUserScript,
                onDeleteUserScript = viewModel::deleteUserScript,
                onImportUserScript = { raw, name -> viewModel.importUserScriptFromText(raw, name) },
                onToggleShieldOrb = viewModel::toggleShieldOrb,
                onStageCloakAlias = viewModel::stageCloakAlias,
                onStageCopiedApp = viewModel::stageCopiedAppCloak,
                onRestartAndApplyCloak = {
                    val activity = context as? android.app.Activity
                    if (activity != null) {
                        viewModel.restartAndApplyCloak(activity)
                    } else {
                        viewModel.showStatusMessage("Close and reopen the app to apply cloak")
                    }
                },
                onRestoreDefaultCloak = viewModel::stageRestoreDefaultCloak,
                onShowMessage = viewModel::showStatusMessage,
                onNavigateBack = { controller.goBack() },
                onReloadPage = { controller.reload() },
                onOpenUrl = { url -> controller.loadUrl(url) },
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

package com.example.blockify.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.webkit.WebResourceResponse
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.first
import com.example.blockify.data.AppThemeId
import com.example.blockify.data.BlockedEvent
import com.example.blockify.data.BlockifyPreferences
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.PopupTab
import com.example.blockify.data.RulesetInfo
import com.example.blockify.data.ScriptRunAt
import com.example.blockify.data.UserScript
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.engine.AudioMuteController
import com.example.blockify.engine.UserScriptEngine
import com.example.blockify.media.BlockifyMediaService
import com.example.blockify.media.MediaCommand
import com.example.blockify.media.PlaybackBus
import com.example.blockify.service.BlockifyShieldTileService
import com.example.blockify.util.CloakAlias
import com.example.blockify.util.CloakManager
import com.example.blockify.widgets.BlockifyWidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class BlockifyViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = BlockifyPreferences(application)
    val adBlockEngine = AdBlockEngine(application)
    private val audioMuteController = AudioMuteController(application)

    private val _uiState = MutableStateFlow(BlockifyUiState())
    val uiState: StateFlow<BlockifyUiState> = _uiState.asStateFlow()

    private val _pendingDeepLinkUrl = MutableStateFlow<String?>(null)
    val pendingDeepLinkUrl: StateFlow<String?> = _pendingDeepLinkUrl.asStateFlow()

    private val eventIdGen = AtomicLong(1L)
    private var persistCountersJob: Job? = null
    private var toastClearJob: Job? = null

    fun queueDeepLinkUrl(url: String) {
        if (url.isNotBlank()) {
            _pendingDeepLinkUrl.value = url
        }
    }

    fun consumeDeepLinkUrl(): String? {
        val url = _pendingDeepLinkUrl.value
        _pendingDeepLinkUrl.value = null
        return url
    }

    init {
        PlaybackBus.init(application)
        val cachedSong = PlaybackBus.snapshot.value
        if (cachedSong.title != "Nothing playing") {
            _uiState.update {
                it.copy(
                    nowPlayingTitle = cachedSong.title,
                    nowPlayingArtist = cachedSong.artist,
                    isPlaying = cachedSong.isPlaying
                )
            }
        }
        viewModelScope.launch {
            val counts = adBlockEngine.loadFilters()
            _uiState.update { it.copy(ruleCounts = counts) }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { stored ->
                _uiState.update { state ->
                    state.copy(
                        isLoaded = true,
                        allSitesEnabled = stored.allSitesEnabled,
                        spotifyEnabled = stored.spotifyEnabled,
                        desktopMode = stored.desktopMode,
                        autoOrientationMode = stored.autoOrientationMode,
                        reloadOnOrientationChange = stored.reloadOnOrientationChange,
                        customDesktopUa = stored.customDesktopUa,
                        customMobileUa = stored.customMobileUa,
                        customUaHistory = stored.customUaHistory,
                        lastVisitedUrl = stored.lastVisitedUrl,
                        autoMuteAds = stored.autoMuteAds,
                        cosmeticBlocking = stored.cosmeticBlocking,
                        elegantUi = stored.elegantUi,
                        showShieldOrb = stored.showShieldOrb,
                        activeCloakId = stored.activeCloakId,
                        pendingCloakId = stored.pendingCloakId,
                        cloakedAppPackage = stored.cloakedAppPackage,
                        cloakedAppLabel = stored.cloakedAppLabel,
                        pendingCloakedAppPackage = stored.pendingCloakedAppPackage,
                        pendingCloakedAppLabel = stored.pendingCloakedAppLabel,
                        selectedTheme = AppThemeId.fromId(stored.selectedThemeId),
                        enabledRulesets = stored.enabledRulesets,
                        exceptions = stored.exceptions,
                        userScripts = stored.userScripts,
                        spotifyRemovedCount = maxOf(state.spotifyRemovedCount, stored.spotifyRemovedCount),
                        totalBlockedCount = maxOf(state.totalBlockedCount, stored.totalBlockedCount),
                        hostnameStats = if (state.hostnameStats.isEmpty()) stored.hostnameStats else state.hostnameStats,
                        showUpdateNotice = stored.showUpdateNotice,
                        userRating = stored.userRating
                    )
                }
                syncShieldToWidgets()
            }
        }
        viewModelScope.launch {
            PlaybackBus.commands.collect { cmd ->
                if (cmd is MediaCommand.ToggleShield) {
                    toggleAllSites(!_uiState.value.allSitesEnabled)
                }
            }
        }
        viewModelScope.launch {
            BlockifyShieldTileService.orbVisibilityChanges.collect { visible ->
                _uiState.update { it.copy(showShieldOrb = visible) }
            }
        }
    }

    fun onPlaybackMetadata(
        title: String,
        artist: String,
        artworkUrl: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        PlaybackBus.updateMetadata(title, artist, artworkUrl, isPlaying, positionMs, durationMs)
        _uiState.update {
            it.copy(
                nowPlayingTitle = title.ifBlank { it.nowPlayingTitle },
                nowPlayingArtist = artist.ifBlank { it.nowPlayingArtist },
                isPlaying = isPlaying
            )
        }
        syncShieldToWidgets()
        BlockifyMediaService.sync(getApplication())

        if (artworkUrl.isNotBlank()) {
            viewModelScope.launch {
                val bmp = PlaybackBus.loadArtworkIfNeeded(artworkUrl)
                if (bmp != null) {
                    BlockifyWidgetUpdater.updateAll(getApplication())
                    BlockifyMediaService.sync(getApplication())
                }
            }
        }
    }

    private fun syncShieldToWidgets() {
        val s = _uiState.value
        PlaybackBus.updateShieldStats(
            blockedCount = s.totalBlockedCount,
            isShieldActive = s.isCurrentSiteProtected,
            isAdMuted = s.isAdBreakMuted,
            themeId = s.selectedTheme.id
        )
        BlockifyWidgetUpdater.updateAll(getApplication())
    }

    fun evaluateRequest(url: String, pageHost: String, originHeader: String? = null): WebResourceResponse? {
        val snapshot = _uiState.value
        val decision = adBlockEngine.shouldBlock(
            requestUrl = url,
            pageHost = pageHost,
            enabledRulesets = snapshot.enabledRulesets,
            exceptions = snapshot.exceptions,
            allSitesEnabled = snapshot.allSitesEnabled,
            spotifyEnabled = snapshot.spotifyEnabled
        )
        if (!decision.shouldBlock) return null

        recordBlockedEvent(
            blockedHost = decision.matchedHost,
            pageHost = pageHost,
            reason = decision.reason,
            isAdMute = false
        )
        return adBlockEngine.createNoopResponse(decision.noopKind, originHeader)
    }

    fun onAdBreakChanged(isAdActive: Boolean, sourceLabel: String) {
        val snapshot = _uiState.value
        if (isAdActive && snapshot.autoMuteAds && snapshot.isCurrentSiteProtected) {
            audioMuteController.muteForAd()
            _uiState.update { it.copy(isAdBreakMuted = true) }
            recordBlockedEvent(
                blockedHost = snapshot.currentHost,
                pageHost = snapshot.currentHost,
                reason = "$sourceLabel ad break muted",
                isAdMute = true
            )
        } else {
            audioMuteController.unmuteAfterAd()
            _uiState.update { it.copy(isAdBreakMuted = false) }
        }
    }

    private fun recordBlockedEvent(
        blockedHost: String,
        pageHost: String,
        reason: String,
        isAdMute: Boolean
    ) {
        val cleanPage = pageHost.lowercase().ifBlank { "open.spotify.com" }
        val event = BlockedEvent(
            id = eventIdGen.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            host = blockedHost.ifBlank { cleanPage },
            pageHost = cleanPage,
            reason = reason,
            isAdMute = isAdMute
        )
        _uiState.update { state ->
            val updatedStats = state.hostnameStats.toMutableMap()
            updatedStats[cleanPage] = (updatedStats[cleanPage] ?: 0) + 1
            val isSpotify = cleanPage.contains("spotify.com")
            state.copy(
                spotifyRemovedCount = if (isSpotify) state.spotifyRemovedCount + 1 else state.spotifyRemovedCount,
                totalBlockedCount = state.totalBlockedCount + 1,
                hostnameStats = updatedStats,
                recentEvents = (listOf(event) + state.recentEvents).take(50)
            )
        }
        schedulePersistCounters()
        syncShieldToWidgets()
    }

    private fun schedulePersistCounters() {
        persistCountersJob?.cancel()
        persistCountersJob = viewModelScope.launch {
            delay(800L)
            val s = _uiState.value
            preferences.saveCounters(s.spotifyRemovedCount, s.totalBlockedCount, s.hostnameStats)
        }
    }

    fun getRulesetInfos(): List<RulesetInfo> {
        val state = _uiState.value
        val counts = state.ruleCounts
        val enabled = state.enabledRulesets
        return listOf(
            RulesetInfo(
                id = BlockifyUiState.RULESET_CORE,
                title = "Core Spotify Rules",
                description = "rules.json redirects, ad-host cuts & Spotify allow rules",
                ruleCount = counts[BlockifyUiState.RULESET_CORE] ?: 0,
                isEnabled = enabled.contains(BlockifyUiState.RULESET_CORE)
            ),
            RulesetInfo(
                id = BlockifyUiState.RULESET_UBLOCK,
                title = "uBlock Filters",
                description = "Bundled uBlock ad & anti-breakage host filters",
                ruleCount = counts[BlockifyUiState.RULESET_UBLOCK] ?: 0,
                isEnabled = enabled.contains(BlockifyUiState.RULESET_UBLOCK)
            ),
            RulesetInfo(
                id = BlockifyUiState.RULESET_EASYLIST,
                title = "EasyList",
                description = "Primary banner, overlay, and video ad network domains",
                ruleCount = counts[BlockifyUiState.RULESET_EASYLIST] ?: 0,
                isEnabled = enabled.contains(BlockifyUiState.RULESET_EASYLIST)
            ),
            RulesetInfo(
                id = BlockifyUiState.RULESET_EASYPRIVACY,
                title = "EasyPrivacy",
                description = "Third-party trackers, beacons, and analytics pixels",
                ruleCount = counts[BlockifyUiState.RULESET_EASYPRIVACY] ?: 0,
                isEnabled = enabled.contains(BlockifyUiState.RULESET_EASYPRIVACY)
            ),
            RulesetInfo(
                id = BlockifyUiState.RULESET_PGL,
                title = "Peter Lowe's List (PGL)",
                description = "Lightweight ad server & tracking domain blocklist",
                ruleCount = counts[BlockifyUiState.RULESET_PGL] ?: 0,
                isEnabled = enabled.contains(BlockifyUiState.RULESET_PGL)
            ),
            RulesetInfo(
                id = BlockifyUiState.RULESET_URLHAUS,
                title = "URLhaus Full",
                description = "Malware & malicious redirect protection",
                ruleCount = counts[BlockifyUiState.RULESET_URLHAUS] ?: 0,
                isEnabled = enabled.contains(BlockifyUiState.RULESET_URLHAUS)
            )
        )
    }

    fun getInjectionScriptForUrl(url: String): String? {
        val state = _uiState.value
        if (!state.isCurrentSiteProtected) return null
        val host = AdBlockEngine.extractDisplayHost(url)
        return if (host.contains("spotify.com")) {
            adBlockEngine.getSpotifyInjectionJs(
                autoMute = state.autoMuteAds,
                cosmetic = state.cosmeticBlocking,
                elegantUi = state.elegantUi,
                theme = state.selectedTheme
            )
        } else {
            null
        }
    }

    fun getUserScriptInjectionJs(url: String, runAtFilter: ScriptRunAt? = null): String {
        return UserScriptEngine.buildInjectionJs(
            scripts = _uiState.value.userScripts,
            url = url,
            runAtFilter = runAtFilter
        )
    }

    fun saveUserScript(script: UserScript) {
        val stamped = script.copy(updatedAtMs = System.currentTimeMillis())
        val updated = _uiState.value.userScripts.toMutableList().apply {
            val idx = indexOfFirst { it.id == stamped.id }
            if (idx >= 0) this[idx] = stamped else add(0, stamped)
        }
        _uiState.update { it.copy(userScripts = updated) }
        viewModelScope.launch {
            preferences.saveUserScripts(updated)
            showToast("Saved \"${stamped.name}\"")
        }
    }

    fun toggleUserScript(scriptId: String, enabled: Boolean) {
        val updated = _uiState.value.userScripts.map {
            if (it.id == scriptId) it.copy(isEnabled = enabled) else it
        }
        _uiState.update { it.copy(userScripts = updated) }
        viewModelScope.launch {
            preferences.saveUserScripts(updated)
        }
    }

    fun deleteUserScript(scriptId: String) {
        val target = _uiState.value.userScripts.firstOrNull { it.id == scriptId }
        val updated = _uiState.value.userScripts.filterNot { it.id == scriptId }
        _uiState.update { it.copy(userScripts = updated) }
        viewModelScope.launch {
            preferences.saveUserScripts(updated)
            if (target != null) {
                showToast("Deleted \"${target.name}\"")
            }
        }
    }

    fun importUserScriptFromText(rawCode: String, fileName: String? = null): UserScript? {
        val clean = rawCode.trim()
        if (clean.isEmpty()) return null
        val header = UserScriptEngine.parseHeader(clean)
        val fallbackName = fileName
            ?.substringBeforeLast('.')
            ?.replace('_', ' ')
            ?.replace('-', ' ')
            ?.ifBlank { null }
            ?: "Imported Script"
        val isCss = UserScriptEngine.detectCssOnly(clean, fileName)
        val script = UserScript(
            id = UserScriptEngine.newId(),
            name = header.name ?: fallbackName,
            description = header.description ?: if (isCss) "Custom Spotify CSS" else "Imported userscript",
            matchPattern = header.matchPattern ?: "*://open.spotify.com/*",
            runAt = header.runAt ?: ScriptRunAt.DOCUMENT_IDLE,
            code = clean,
            isCssOnly = isCss,
            isEnabled = true,
            updatedAtMs = System.currentTimeMillis()
        )
        saveUserScript(script)
        return script
    }

    fun onPageStarted(url: String) {
        val host = AdBlockEngine.extractDisplayHost(url)
        _uiState.update {
            it.copy(
                currentUrl = url,
                currentHost = host,
                pageError = null
            )
        }
    }

    fun onPageFinished(url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val host = AdBlockEngine.extractDisplayHost(url)
        _uiState.update {
            it.copy(
                currentUrl = url,
                currentHost = host,
                pageTitle = title?.ifBlank { host } ?: host,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                pageProgress = 100
            )
        }
        if (url.startsWith("https://open.spotify.com") && !url.contains("/login") && !url.contains("oauth")) {
            viewModelScope.launch {
                preferences.setLastVisitedUrl(url)
            }
        }
    }

    fun onProgressChanged(progress: Int, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                pageProgress = progress,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
    }

    fun onPageError(description: String) {
        _uiState.update { it.copy(pageError = description) }
    }

    fun setPopupOpen(open: Boolean, tab: PopupTab = _uiState.value.activePopupTab) {
        _uiState.update { it.copy(isPopupOpen = open, activePopupTab = tab) }
    }

    fun selectPopupTab(tab: PopupTab) {
        _uiState.update { it.copy(activePopupTab = tab) }
    }

    fun toggleAllSites(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAllSitesEnabled(enabled)
            if (!enabled) {
                audioMuteController.unmuteAfterAd()
                _uiState.update { it.copy(isAdBreakMuted = false) }
            }
            showToast(if (enabled) "Protection enabled — reload to apply" else "Protection paused on all sites")
        }
    }

    fun toggleCurrentSite() {
        val host = _uiState.value.currentHost
        viewModelScope.launch {
            preferences.toggleException(host)
            showToast("Updated rule for $host")
        }
    }

    fun toggleSpotify(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSpotifyEnabled(enabled)
            if (!enabled) {
                audioMuteController.unmuteAfterAd()
                _uiState.update { it.copy(isAdBreakMuted = false) }
            }
            showToast(if (enabled) "Spotify Web shield enabled" else "Spotify Web added to exceptions")
        }
    }

    fun toggleAutoMute(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoMuteAds(enabled)
            if (!enabled) {
                audioMuteController.unmuteAfterAd()
                _uiState.update { it.copy(isAdBreakMuted = false) }
            }
        }
    }

    fun toggleCosmeticBlocking(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setCosmeticBlocking(enabled)
            showToast("Cosmetic rules updated")
        }
    }

    fun toggleElegantUi(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setElegantUi(enabled)
            showToast(if (enabled) "Elegant Spotify UI ON" else "Default Spotify UI restored")
        }
    }

    fun toggleShieldOrb(visible: Boolean) {
        _uiState.update { it.copy(showShieldOrb = visible) }
        viewModelScope.launch {
            preferences.setShowShieldOrb(visible)
            BlockifyShieldTileService.requestTileSync(getApplication())
            showToast(
                if (visible) "Floating shield icon shown"
                else "Shield hidden — tap Blockify in Quick Settings to show"
            )
        }
    }

    fun refreshShieldOrb() {
        viewModelScope.launch {
            val visible = preferences.settingsFlow.first().showShieldOrb
            _uiState.update { it.copy(showShieldOrb = visible) }
        }
    }

    fun stageCloakAlias(alias: CloakAlias) {
        viewModelScope.launch {
            preferences.setPendingCloakAlias(alias.id)
            _uiState.update {
                it.copy(
                    pendingCloakId = alias.id,
                    pendingCloakedAppPackage = null,
                    pendingCloakedAppLabel = null
                )
            }
        }
    }

    fun stageCopiedAppCloak(packageName: String, label: String, fallbackBitmap: Bitmap) {
        val cleanLabel = label.trim().ifBlank { "App" }
        viewModelScope.launch {
            CloakManager.savePendingCopiedIcon(getApplication(), packageName, fallbackBitmap)
            preferences.setPendingCopiedApp(packageName, cleanLabel)
            _uiState.update {
                it.copy(
                    pendingCloakedAppPackage = packageName,
                    pendingCloakedAppLabel = cleanLabel,
                    pendingCloakId = null
                )
            }
        }
    }

    fun stageRestoreDefaultCloak() {
        stageCloakAlias(CloakAlias.BLOCKIFY)
    }

    /**
     * Applies any staged cloak icon/name automatically on next cold start (if the user tapped Later)
     * and updates Android's Recent Apps TaskDescription so the active cloak stays visible.
     */
    fun applyPendingCloakOnStart(activity: Activity) {
        viewModelScope.launch {
            val stored = try {
                preferences.settingsFlow.first()
            } catch (_: Exception) {
                return@launch
            }
            val app = getApplication<Application>()
            val pendingAliasId = stored.pendingCloakId
            val pendingPkg = stored.pendingCloakedAppPackage
            val pendingLabel = stored.pendingCloakedAppLabel

            when {
                pendingAliasId != null -> {
                    val target = CloakAlias.fromId(pendingAliasId)
                    val ok = CloakManager.applyLauncherCloak(app, target)
                    val finalAliasId = if (ok) target.id else stored.activeCloakId
                    CloakManager.clearCopiedIcons(app)
                    preferences.commitPendingCloak(
                        activeCloakId = finalAliasId,
                        copiedPackage = "",
                        copiedLabel = ""
                    )
                    applyTaskDescForAlias(activity, CloakAlias.fromId(finalAliasId))
                    showToast(
                        if (ok) "Cloak applied: ${target.label}"
                        else "Could not change launcher icon on this device"
                    )
                }
                pendingPkg != null -> {
                    CloakManager.promotePendingIcon(app)
                    val finalLabel = pendingLabel?.ifBlank { "App" } ?: "App"
                    preferences.commitPendingCloak(
                        activeCloakId = stored.activeCloakId,
                        copiedPackage = pendingPkg,
                        copiedLabel = finalLabel
                    )
                    val icon = CloakManager.loadActiveCopiedIcon(app)
                    CloakManager.applyTaskDescription(activity, finalLabel, icon)
                    showToast("Applied cloak: $finalLabel")
                }
                stored.cloakedAppLabel.isNotBlank() -> {
                    val icon = CloakManager.loadActiveCopiedIcon(app)
                    CloakManager.applyTaskDescription(activity, stored.cloakedAppLabel, icon)
                }
                stored.activeCloakId != CloakAlias.BLOCKIFY.id -> {
                    applyTaskDescForAlias(activity, CloakAlias.fromId(stored.activeCloakId))
                }
            }
        }
    }

    /** Commits staged cloak immediately (icon + label + alias) and restarts the app cleanly. */
    fun restartAndApplyCloak(activity: Activity) {
        viewModelScope.launch {
            val stored = try {
                preferences.settingsFlow.first()
            } catch (_: Exception) {
                return@launch
            }
            val app = getApplication<Application>()
            val pendingAliasId = stored.pendingCloakId
            val pendingPkg = stored.pendingCloakedAppPackage
            val pendingLabel = stored.pendingCloakedAppLabel

            var targetAlias = CloakAlias.fromId(stored.activeCloakId)
            when {
                pendingAliasId != null -> {
                    val desired = CloakAlias.fromId(pendingAliasId)
                    val ok = CloakManager.applyLauncherCloak(app, desired)
                    targetAlias = if (ok) desired else targetAlias
                    CloakManager.clearCopiedIcons(app)
                    preferences.commitPendingCloak(
                        activeCloakId = targetAlias.id,
                        copiedPackage = "",
                        copiedLabel = ""
                    )
                }
                pendingPkg != null -> {
                    CloakManager.promotePendingIcon(app)
                    val finalLabel = pendingLabel?.ifBlank { "App" } ?: "App"
                    preferences.commitPendingCloak(
                        activeCloakId = targetAlias.id,
                        copiedPackage = pendingPkg,
                        copiedLabel = finalLabel
                    )
                }
            }
            CloakManager.restartApp(activity, targetAlias)
        }
    }

    private fun applyTaskDescForAlias(activity: Activity, alias: CloakAlias) {
        val icon = CloakManager.loadAliasIconBitmap(activity, alias)
        CloakManager.applyTaskDescription(activity, alias.label, icon)
    }

    fun showStatusMessage(message: String) {
        showToast(message)
    }

    fun selectTheme(theme: AppThemeId) {
        _uiState.update { it.copy(selectedTheme = theme) }
        viewModelScope.launch {
            preferences.setSelectedTheme(theme)
            syncShieldToWidgets()
            BlockifyMediaService.sync(getApplication())
            showToast("${theme.displayName} theme applied")
        }
    }

    fun toggleDesktopMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDesktopMode(enabled)
            showToast(if (enabled) "Desktop mode ON — reloading" else "Mobile mode ON — reloading")
        }
    }

    fun toggleAutoOrientationMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoOrientationMode(enabled)
            showToast(
                if (enabled) "Auto orientation mode ON (Portrait=Mobile, Landscape=Desktop)"
                else "Manual mode lock enabled"
            )
        }
    }

    fun toggleReloadOnOrientationChange(enabled: Boolean) {
        _uiState.update { it.copy(reloadOnOrientationChange = enabled) }
        viewModelScope.launch {
            preferences.setReloadOnOrientationChange(enabled)
            showToast(
                if (enabled) "Will reload on orientation change"
                else "Reload on orientation change disabled"
            )
        }
    }

    fun saveCustomUserAgents(desktopUa: String, mobileUa: String) {
        _uiState.update {
            it.copy(
                customDesktopUa = desktopUa.trim(),
                customMobileUa = mobileUa.trim()
            )
        }
        viewModelScope.launch {
            preferences.setCustomUserAgents(desktopUa, mobileUa)
            showToast("User-Agents saved & added to history")
        }
    }

    fun deleteUaHistoryItem(item: com.example.blockify.data.CustomUaHistoryItem) {
        viewModelScope.launch {
            preferences.removeUaHistoryItem(item.userAgent, item.isDesktop)
            showToast("Removed from history")
        }
    }

    fun clearUaHistory() {
        viewModelScope.launch {
            preferences.clearUaHistory()
            showToast("User-Agent history cleared")
        }
    }

    fun toggleRuleset(rulesetId: String, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setRulesetEnabled(rulesetId, enabled)
        }
    }

    fun addException(rawDomain: String): Boolean {
        val normalized = AdBlockEngine.normalizeUserUrl(rawDomain) ?: return false
        val host = AdBlockEngine.extractDisplayHost(normalized)
        viewModelScope.launch {
            preferences.addException(host)
            showToast("Added $host to exceptions")
        }
        return true
    }

    fun removeException(host: String) {
        viewModelScope.launch {
            preferences.removeException(host)
            showToast("Removed $host from exceptions")
        }
    }

    fun dismissUpdateNotice() {
        viewModelScope.launch {
            preferences.dismissUpdateNotice()
        }
    }

    fun setShowRateDialog(show: Boolean) {
        _uiState.update { it.copy(showRateDialog = show) }
    }

    fun submitRating(stars: Int) {
        viewModelScope.launch {
            preferences.setUserRating(stars)
            _uiState.update { it.copy(showRateDialog = false) }
            showToast("Thanks for rating SpotiAman $stars/5!")
        }
    }

    fun resetStats() {
        viewModelScope.launch {
            persistCountersJob?.cancel()
            preferences.resetStats()
            _uiState.update {
                it.copy(
                    spotifyRemovedCount = 0,
                    totalBlockedCount = 0,
                    hostnameStats = emptyMap(),
                    recentEvents = emptyList()
                )
            }
            showToast("Blocked counters reset")
        }
    }

    private fun showToast(message: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(statusToast = message) }
        toastClearJob = viewModelScope.launch {
            delay(3200L)
            _uiState.update { it.copy(statusToast = null) }
        }
    }

    fun unmuteManually() {
        audioMuteController.unmuteAfterAd()
        _uiState.update { it.copy(isAdBreakMuted = false) }
    }

    override fun onCleared() {
        super.onCleared()
        audioMuteController.release()
    }
}

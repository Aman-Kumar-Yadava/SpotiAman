package com.example.blockify.ui

import android.app.Application
import android.webkit.WebResourceResponse
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.blockify.data.BlockedEvent
import com.example.blockify.data.BlockifyPreferences
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.PopupTab
import com.example.blockify.data.RulesetInfo
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.engine.AudioMuteController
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

    private val eventIdGen = AtomicLong(1L)
    private var persistCountersJob: Job? = null
    private var toastClearJob: Job? = null

    init {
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
                        autoMuteAds = stored.autoMuteAds,
                        cosmeticBlocking = stored.cosmeticBlocking,
                        enabledRulesets = stored.enabledRulesets,
                        exceptions = stored.exceptions,
                        spotifyRemovedCount = maxOf(state.spotifyRemovedCount, stored.spotifyRemovedCount),
                        totalBlockedCount = maxOf(state.totalBlockedCount, stored.totalBlockedCount),
                        hostnameStats = if (state.hostnameStats.isEmpty()) stored.hostnameStats else state.hostnameStats,
                        showUpdateNotice = stored.showUpdateNotice,
                        userRating = stored.userRating
                    )
                }
            }
        }
    }

    fun evaluateRequest(url: String, pageHost: String): WebResourceResponse? {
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
        return adBlockEngine.createNoopResponse(decision.noopKind)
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
        return when {
            host.contains("spotify.com") ->
                adBlockEngine.getSpotifyInjectionJs(state.autoMuteAds, state.cosmeticBlocking)
            host.contains("youtube.com") ->
                adBlockEngine.getYouTubeInjectionJs(state.autoMuteAds, state.cosmeticBlocking)
            else -> null
        }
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
            showToast("Cosmetic rules updated — reload page to refresh CSS")
        }
    }

    fun toggleDesktopMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDesktopMode(enabled)
            showToast(if (enabled) "Desktop Chrome mode ON — reloading" else "Mobile mode ON — reloading")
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
            showToast("Thanks for rating Blockify $stars/5!")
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

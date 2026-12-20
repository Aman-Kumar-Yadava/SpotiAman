package com.example.blockify.data

enum class PopupTab {
    SHIELD,
    RULES,
    SITES,
    HELP
}

data class RulesetInfo(
    val id: String,
    val title: String,
    val description: String,
    val ruleCount: Int,
    val isEnabled: Boolean
)

data class BlockedEvent(
    val id: Long,
    val timestampMs: Long,
    val host: String,
    val pageHost: String,
    val reason: String,
    val isAdMute: Boolean = false
)

data class QuickSite(
    val title: String,
    val subtitle: String,
    val host: String,
    val url: String
)

data class BlockifyUiState(
    val isLoaded: Boolean = false,
    val currentUrl: String = DEFAULT_SPOTIFY_URL,
    val currentHost: String = "open.spotify.com",
    val pageTitle: String = "Spotify – Web Player",
    val pageProgress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val pageError: String? = null,
    val isAdBreakMuted: Boolean = false,
    val allSitesEnabled: Boolean = true,
    val spotifyEnabled: Boolean = true,
    val desktopMode: Boolean = true,
    val autoMuteAds: Boolean = true,
    val cosmeticBlocking: Boolean = true,
    val enabledRulesets: Set<String> = DEFAULT_RULESET_IDS,
    val ruleCounts: Map<String, Int> = emptyMap(),
    val exceptions: Set<String> = emptySet(),
    val spotifyRemovedCount: Int = 0,
    val totalBlockedCount: Int = 0,
    val hostnameStats: Map<String, Int> = emptyMap(),
    val recentEvents: List<BlockedEvent> = emptyList(),
    val showUpdateNotice: Boolean = false,
    val userRating: Int = 0,
    val showRateDialog: Boolean = false,
    val isPopupOpen: Boolean = false,
    val activePopupTab: PopupTab = PopupTab.SHIELD,
    val statusToast: String? = null
) {
    val isCurrentHostExcluded: Boolean
        get() = exceptions.any { exc ->
            val clean = exc.lowercase()
            currentHost.lowercase() == clean || currentHost.lowercase().endsWith(".$clean")
        }

    val isCurrentSiteProtected: Boolean
        get() {
            if (!allSitesEnabled) return false
            if (isCurrentHostExcluded) return false
            if (currentHost.contains("spotify.com") && !spotifyEnabled) return false
            return true
        }

    val currentSiteBlockedCount: Int
        get() = if (currentHost.contains("spotify.com")) {
            spotifyRemovedCount
        } else {
            hostnameStats[currentHost.lowercase()] ?: 0
        }

    companion object {
        const val DEFAULT_SPOTIFY_URL = "https://open.spotify.com/"
        const val RULESET_CORE = "ruleset_0"
        const val RULESET_UBLOCK = "ublock_filters"
        const val RULESET_EASYLIST = "easylist"
        const val RULESET_EASYPRIVACY = "easyprivacy"
        const val RULESET_PGL = "pgl"
        const val RULESET_URLHAUS = "urlhaus_full"

        val DEFAULT_RULESET_IDS = setOf(
            RULESET_CORE,
            RULESET_UBLOCK,
            RULESET_EASYLIST,
            RULESET_EASYPRIVACY,
            RULESET_PGL,
            RULESET_URLHAUS
        )

        val QUICK_SITES = listOf(
            QuickSite(
                title = "Spotify Web",
                subtitle = "Audio ad-mute + filter rules",
                host = "open.spotify.com",
                url = "https://open.spotify.com/"
            ),
            QuickSite(
                title = "YouTube",
                subtitle = "Ad slot hiding + break mute",
                host = "www.youtube.com",
                url = "https://www.youtube.com/"
            ),
            QuickSite(
                title = "Twitch",
                subtitle = "Tracker & ad domain shield",
                host = "www.twitch.tv",
                url = "https://www.twitch.tv/"
            ),
            QuickSite(
                title = "Hulu",
                subtitle = "Ad network filtering",
                host = "www.hulu.com",
                url = "https://www.hulu.com/"
            )
        )
    }
}

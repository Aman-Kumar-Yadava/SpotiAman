package com.example.blockify.data

enum class AppThemeId(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accentHex: String,
    val secondaryHex: String,
    val bgHex: String,
    val surfaceHex: String,
    val surfaceElevatedHex: String,
    val surfaceHighHex: String
) {
    PIXEL(
        id = "pixel",
        displayName = "Pixel",
        subtitle = "Material You tonal sage & soft rounded pills",
        accentHex = "#A8F5C8",
        secondaryHex = "#B4C5FF",
        bgHex = "#111318",
        surfaceHex = "#181B22",
        surfaceElevatedHex = "#1F232C",
        surfaceHighHex = "#292E3A"
    ),
    ONE_UI_9(
        id = "one_ui_9",
        displayName = "One UI 9",
        subtitle = "True OLED black, flagship blue & squircle cards",
        accentHex = "#3E91FF",
        secondaryHex = "#5CE1E6",
        bgHex = "#050507",
        surfaceHex = "#101116",
        surfaceElevatedHex = "#171921",
        surfaceHighHex = "#212531"
    ),
    COLOR_OS_17(
        id = "color_os_17",
        displayName = "ColorOS 17",
        subtitle = "Luminous midnight glass, aqua & silk violet",
        accentHex = "#22E4B5",
        secondaryHex = "#8C7BFF",
        bgHex = "#0B0D1A",
        surfaceHex = "#131628",
        surfaceElevatedHex = "#1B1F36",
        surfaceHighHex = "#242947"
    ),
    XIAOMI(
        id = "xiaomi",
        displayName = "Xiaomi",
        subtitle = "HyperOS matte carbon & vivid solar orange",
        accentHex = "#FF7A18",
        secondaryHex = "#FFB74D",
        bgHex = "#0D0E12",
        surfaceHex = "#15171D",
        surfaceElevatedHex = "#1E2028",
        surfaceHighHex = "#282B36"
    );

    companion object {
        fun fromId(id: String?): AppThemeId = entries.firstOrNull { it.id == id } ?: PIXEL
    }
}

enum class PopupTab {
    SHIELD,
    THEMES,
    SCRIPTS,
    CLOAK,
    RULES,
    WIDGETS,
    HELP
}

enum class ScriptRunAt(val id: String, val label: String) {
    DOCUMENT_START("document-start", "Start"),
    DOCUMENT_END("document-end", "End"),
    DOCUMENT_IDLE("document-idle", "Idle");

    companion object {
        fun fromId(id: String?): ScriptRunAt =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DOCUMENT_IDLE
    }
}

data class UserScript(
    val id: String,
    val name: String,
    val description: String = "",
    val matchPattern: String = "*://open.spotify.com/*",
    val runAt: ScriptRunAt = ScriptRunAt.DOCUMENT_IDLE,
    val code: String = "",
    val isCssOnly: Boolean = false,
    val isEnabled: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class RulesetInfo(
    val id: String,
    val title: String,
    val description: String,
    val ruleCount: Int,
    val isEnabled: Boolean
)

data class CustomUaHistoryItem(
    val userAgent: String,
    val isDesktop: Boolean,
    val savedAtMs: Long = System.currentTimeMillis()
)

data class BlockedEvent(
    val id: Long,
    val timestampMs: Long,
    val host: String,
    val pageHost: String,
    val reason: String,
    val isAdMute: Boolean = false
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
    val autoOrientationMode: Boolean = true,
    val reloadOnOrientationChange: Boolean = true,
    val customDesktopUa: String = "",
    val customMobileUa: String = "",
    val customUaHistory: List<CustomUaHistoryItem> = emptyList(),
    val lastVisitedUrl: String = DEFAULT_SPOTIFY_URL,
    val autoMuteAds: Boolean = true,
    val cosmeticBlocking: Boolean = true,
    val elegantUi: Boolean = true,
    val showShieldOrb: Boolean = true,
    val activeCloakId: String = "blockify",
    val pendingCloakId: String? = null,
    val cloakedAppPackage: String = "",
    val cloakedAppLabel: String = "",
    val pendingCloakedAppPackage: String? = null,
    val pendingCloakedAppLabel: String? = null,
    val selectedTheme: AppThemeId = AppThemeId.PIXEL,
    val isPlaying: Boolean = false,
    val nowPlayingTitle: String = "Spotify Web",
    val nowPlayingArtist: String = "Ready to play",
    val enabledRulesets: Set<String> = DEFAULT_RULESET_IDS,
    val ruleCounts: Map<String, Int> = emptyMap(),
    val exceptions: Set<String> = emptySet(),
    val userScripts: List<UserScript> = emptyList(),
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
        get() = spotifyRemovedCount

    val hasPendingCloakChange: Boolean
        get() = pendingCloakId != null || pendingCloakedAppPackage != null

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
    }
}

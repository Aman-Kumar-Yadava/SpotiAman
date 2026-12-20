package com.example.blockify.engine

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.blockify.data.BlockifyUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream

enum class NoopKind {
    EMPTY,
    VIDEO_MP4,
    AUDIO_MP3,
    SCRIPT_JS,
    STYLE_CSS,
    HTML
}

data class BlockDecision(
    val shouldBlock: Boolean,
    val matchedHost: String = "",
    val reason: String = "",
    val noopKind: NoopKind = NoopKind.EMPTY
)

/**
 * Native Android port of Blockify Chrome extension (v1.9.9.2):
 * - Loads bundled domain lists extracted from rules.json, ublock-filters, easylist, easyprivacy, pgl, urlhaus-full.
 * - Preserves essential Spotify streaming & login domains (spclient.wg.spotify.com, open.spotify.com, scdn.co, etc.).
 * - Returns bundled silent noop media/script assets (noop-1s.mp4, noop-0.1s.mp3, noop.js, noop.css, noop.html).
 * - Supplies ported content_script.js mutify() + styles.css / yt.css cosmetic injection scripts.
 */
class AdBlockEngine(private val context: Context) {

    @Volatile
    private var pglDomains: Set<String> = emptySet()

    @Volatile
    private var easyListDomains: Set<String> = emptySet()

    @Volatile
    private var easyPrivacyDomains: Set<String> = emptySet()

    @Volatile
    private var ublockDomains: Set<String> = emptySet()

    @Volatile
    private var urlhausDomains: Set<String> = emptySet()

    @Volatile
    private var loaded: Boolean = false

    // Exact core Spotify/YouTube rules ported from Blockify's rules.json and background_yt.js
    private val coreSpotifyAdDomains = setOf(
        "2mdn.net",
        "amillionads.com",
        "adstudio.spotify.com",
        "audio-sp-ad.pscdn.co",
        "doubleclick.net",
        "googleadservices.com",
        "googlesyndication.com",
        "googletagservices.com",
        "scorecardresearch.com",
        "quantserve.com",
        "moatads.com",
        "adsrvr.org",
        "adnxs.com",
        "rubiconproject.com",
        "pubmatic.com",
        "criteo.com",
        "criteo.net",
        "outbrain.com",
        "taboola.com"
    )

    private val coreUrlPatterns = listOf(
        "/pagead/",
        "/youtubei/v1/player/ad_break",
        "/get_midroll_",
        "get_video_info?*=adunit",
        "adunit&",
        "/api/adserver/",
        "/ad-logic/",
        "/ads/audio",
        "/ads/v2/",
        "/ad_event/",
        "doubleclick.net/gampad",
        "googleads.g.doubleclick.net",
        "spotify.com/storage-resolve/files/audio/interactive/ad"
    )

    // Domains that must NEVER be blocked to keep Spotify Web login, audio streaming, and artwork working
    private val essentialAllowDomains = setOf(
        "open.spotify.com",
        "spclient.wg.spotify.com",
        "api.spotify.com",
        "accounts.spotify.com",
        "login.app.spotify.com",
        "apresolve.spotify.com",
        "dealer.spotify.com",
        "gew1-spclient.spotify.com",
        "gae2-spclient.spotify.com",
        "guc3-spclient.spotify.com",
        "gue1-spclient.spotify.com",
        "open.spotifycdn.com",
        "encore.scdn.co",
        "i.scdn.co",
        "t.scdn.co",
        "misc.scdn.co",
        "pickasso.spotifycdn.com",
        "audio-fa.scdn.co",
        "audio-ak.spotifycdn.com",
        "heads-fa.scdn.co",
        "seektables.scdn.co"
    )

    suspend fun loadFilters(): Map<String, Int> = withContext(Dispatchers.IO) {
        if (!loaded) {
            pglDomains = readDomainAsset("blockify/pgl_domains.txt")
            easyListDomains = readDomainAsset("blockify/easylist_domains.txt")
            easyPrivacyDomains = readDomainAsset("blockify/easyprivacy_domains.txt")
            ublockDomains = readDomainAsset("blockify/ublock_filters_domains.txt")
            urlhausDomains = readDomainAsset("blockify/urlhaus_full_domains.txt")
            loaded = true
        }
        mapOf(
            BlockifyUiState.RULESET_CORE to (coreSpotifyAdDomains.size + coreUrlPatterns.size),
            BlockifyUiState.RULESET_UBLOCK to ublockDomains.size,
            BlockifyUiState.RULESET_EASYLIST to easyListDomains.size,
            BlockifyUiState.RULESET_EASYPRIVACY to easyPrivacyDomains.size,
            BlockifyUiState.RULESET_PGL to pglDomains.size,
            BlockifyUiState.RULESET_URLHAUS to urlhausDomains.size
        )
    }

    private fun readDomainAsset(assetPath: String): Set<String> {
        return try {
            context.assets.open(assetPath).bufferedReader().useLines { lines ->
                lines.map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() && it.contains('.') }
                    .toHashSet()
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun shouldBlock(
        requestUrl: String,
        pageHost: String,
        enabledRulesets: Set<String>,
        exceptions: Set<String>,
        allSitesEnabled: Boolean,
        spotifyEnabled: Boolean
    ): BlockDecision {
        if (!allSitesEnabled) return BlockDecision(false)

        val lowerPageHost = pageHost.lowercase()
        if (isHostExcluded(lowerPageHost, exceptions)) return BlockDecision(false)
        if (lowerPageHost.contains("spotify.com") && !spotifyEnabled) return BlockDecision(false)

        val lowerUrl = requestUrl.lowercase()
        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {
            return BlockDecision(false)
        }

        val reqHost = extractHost(lowerUrl) ?: return BlockDecision(false)

        // Blockify rules.json priority allow rule for Spotify core streaming/auth hosts
        if (reqHost == "spclient.wg.spotify.com" || reqHost.endsWith(".wg.spotify.com")) {
            return BlockDecision(false)
        }

        // Only allow essential Spotify hosts if they don't hit an explicit ad URL path
        val hasAdPath = coreUrlPatterns.any { lowerUrl.contains(it) }
        if (!hasAdPath && isEssentialSpotifyHost(reqHost)) {
            return BlockDecision(false)
        }

        val kind = detectNoopKind(lowerUrl)

        // 1. Core Spotify & YouTube Rules (ruleset_0)
        if (enabledRulesets.contains(BlockifyUiState.RULESET_CORE)) {
            if (matchesDomainSet(reqHost, coreSpotifyAdDomains)) {
                return BlockDecision(true, reqHost, "Core Spotify Rule", kind)
            }
            if (hasAdPath) {
                return BlockDecision(true, reqHost, "Core Ad URL Filter", kind)
            }
            if (lowerPageHost.contains("spotify.com") &&
                (reqHost.contains("adclick") || reqHost.contains("adeventtracker") || reqHost.contains("analytics.spotify"))
            ) {
                return BlockDecision(true, reqHost, "Spotify Ad Telemetry", kind)
            }
        }

        // Don't apply aggressive generic lists against the page's own root domain
        if (reqHost == lowerPageHost || (lowerPageHost.endsWith("spotify.com") && reqHost.endsWith("spotify.com") && !hasAdPath)) {
            return BlockDecision(false)
        }

        // 2. uBlock Filters
        if (enabledRulesets.contains(BlockifyUiState.RULESET_UBLOCK) && matchesDomainSet(reqHost, ublockDomains)) {
            return BlockDecision(true, reqHost, "uBlock Filters", kind)
        }

        // 3. EasyList
        if (enabledRulesets.contains(BlockifyUiState.RULESET_EASYLIST) && matchesDomainSet(reqHost, easyListDomains)) {
            return BlockDecision(true, reqHost, "EasyList", kind)
        }

        // 4. EasyPrivacy
        if (enabledRulesets.contains(BlockifyUiState.RULESET_EASYPRIVACY) && matchesDomainSet(reqHost, easyPrivacyDomains)) {
            return BlockDecision(true, reqHost, "EasyPrivacy", kind)
        }

        // 5. Peter Lowe's Ad & Tracking List (pgl)
        if (enabledRulesets.contains(BlockifyUiState.RULESET_PGL) && matchesDomainSet(reqHost, pglDomains)) {
            return BlockDecision(true, reqHost, "PGL Ad List", kind)
        }

        // 6. URLhaus Malware List
        if (enabledRulesets.contains(BlockifyUiState.RULESET_URLHAUS) && matchesDomainSet(reqHost, urlhausDomains)) {
            return BlockDecision(true, reqHost, "URLhaus Protection", kind)
        }

        return BlockDecision(false)
    }

    fun createNoopResponse(kind: NoopKind): WebResourceResponse {
        val headers = mapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "no-store"
        )
        return when (kind) {
            NoopKind.VIDEO_MP4 -> assetResponse("blockify/noop-1s.mp4", "video/mp4", headers)
            NoopKind.AUDIO_MP3 -> assetResponse("blockify/noop-0.1s.mp3", "audio/mpeg", headers)
            NoopKind.SCRIPT_JS -> assetResponse("blockify/noop.js", "application/javascript", headers)
            NoopKind.STYLE_CSS -> assetResponse("blockify/noop.css", "text/css", headers)
            NoopKind.HTML -> assetResponse("blockify/noop.html", "text/html", headers)
            NoopKind.EMPTY -> WebResourceResponse(
                "text/plain",
                "utf-8",
                204,
                "No Content",
                headers,
                ByteArrayInputStream(ByteArray(0))
            )
        }
    }

    private fun assetResponse(
        path: String,
        mimeType: String,
        headers: Map<String, String>
    ): WebResourceResponse {
        val stream: InputStream = try {
            context.assets.open(path)
        } catch (_: Exception) {
            ByteArrayInputStream(ByteArray(0))
        }
        return WebResourceResponse(mimeType, "utf-8", 200, "OK", headers, stream)
    }

    private fun detectNoopKind(lowerUrl: String): NoopKind {
        val clean = lowerUrl.substringBefore('?').substringBefore('#')
        return when {
            clean.endsWith(".mp4") || clean.endsWith(".webm") || clean.endsWith(".m4v") -> NoopKind.VIDEO_MP4
            clean.endsWith(".mp3") || clean.endsWith(".m4a") || clean.endsWith(".ogg") || clean.endsWith(".aac") -> NoopKind.AUDIO_MP3
            clean.endsWith(".js") || clean.endsWith(".mjs") -> NoopKind.SCRIPT_JS
            clean.endsWith(".css") -> NoopKind.STYLE_CSS
            clean.endsWith(".html") || clean.endsWith(".htm") -> NoopKind.HTML
            else -> NoopKind.EMPTY
        }
    }

    private fun isEssentialSpotifyHost(host: String): Boolean {
        if (essentialAllowDomains.contains(host)) return true
        return host.endsWith(".scdn.co") ||
            host.endsWith(".spotifycdn.com") ||
            host.endsWith(".spotifycdn.net") ||
            host == "accounts.google.com" ||
            host == "ssl.gstatic.com"
    }

    private fun isHostExcluded(host: String, exceptions: Set<String>): Boolean {
        return exceptions.any { exc ->
            val clean = exc.lowercase().trim()
            clean.isNotEmpty() && (host == clean || host.endsWith(".$clean"))
        }
    }

    private fun matchesDomainSet(host: String, set: Set<String>): Boolean {
        if (set.isEmpty()) return false
        var candidate = host
        while (candidate.contains('.')) {
            if (set.contains(candidate)) return true
            candidate = candidate.substringAfter('.')
        }
        return false
    }

    /**
     * Ported from Blockify content_script.js (mutify) + styles.css.
     * Strictly local — zero external telemetry or Sentry calls.
     */
    fun getSpotifyInjectionJs(autoMute: Boolean, cosmetic: Boolean): String {
        val cssFlag = if (cosmetic) "true" else "false"
        val muteFlag = if (autoMute) "true" else "false"
        return """
            (function() {
                if (window.__blockifyAndroidInstalled) {
                    window.__blockifyAutoMute = $muteFlag;
                    window.__blockifyCosmetic = $cssFlag;
                    return;
                }
                window.__blockifyAndroidInstalled = true;
                window.__blockifyAutoMute = $muteFlag;
                window.__blockifyCosmetic = $cssFlag;

                function applySpotifyCss() {
                    var existing = document.getElementById('blockify-spotify-css');
                    if (!window.__blockifyCosmetic) {
                        if (existing) existing.remove();
                        return;
                    }
                    if (existing) return;
                    var style = document.createElement('style');
                    style.id = 'blockify-spotify-css';
                    style.textContent = `
                        button[title="Upgrade to Premium"],
                        button[aria-label="Upgrade to Premium"],
                        a[href="/download"],
                        [data-testid="ad-companion-card"],
                        [data-testid="ad-companion-card-tagline"],
                        .notistack-CollapseWrapper {
                            display: none !important;
                        }
                    `;
                    (document.head || document.documentElement).appendChild(style);
                }

                applySpotifyCss();

                // Port of Blockify content_script.js mutify() detector
                var SPOTIFY_PANEL_ID = 'Desktop_PanelContainer_Id';
                var SPOTIFY_AD_BREAK_SNIPPET = 'Your music will continue after the break';
                var lastAdState = null;
                var debounceTimer = null;

                function spotifyPanelIndicatesAdBreak() {
                    var panel = document.getElementById(SPOTIFY_PANEL_ID);
                    if (panel) {
                        if ((panel.textContent || '').indexOf(SPOTIFY_AD_BREAK_SNIPPET) !== -1) return true;
                        if (panel.querySelector('[data-testid="ad-companion-card"]')) return true;
                        if (panel.querySelector('[data-testid="ad-companion-card-tagline"]')) return true;
                        if (panel.querySelector('a[data-context-item-type="ad"]')) return true;
                    }
                    // Extra safety check for Now Playing bar ad indicators on Spotify Web
                    var npWidget = document.querySelector('[data-testid="now-playing-widget"]');
                    if (npWidget) {
                        var txt = (npWidget.textContent || '').toLowerCase();
                        if (txt.indexOf('advertisement') !== -1 || txt.indexOf('learn more') !== -1) {
                            if (npWidget.querySelector('a[data-context-item-type="ad"]') || txt === 'advertisement') {
                                return true;
                            }
                        }
                    }
                    if (document.title && document.title.toLowerCase().indexOf('advertisement') !== -1) {
                        return true;
                    }
                    return false;
                }

                function setPageMediaMuted(muted) {
                    var nodes = document.querySelectorAll('audio, video');
                    for (var i = 0; i < nodes.length; i++) {
                        nodes[i].muted = muted;
                    }
                }

                function syncAdBreak() {
                    applySpotifyCss();
                    if (!window.__blockifyAutoMute) {
                        if (lastAdState === true) {
                            lastAdState = false;
                            setPageMediaMuted(false);
                            if (window.AndroidBlockify) window.AndroidBlockify.onAdBreakChanged(false, 'Spotify');
                        }
                        return;
                    }
                    var adActive = spotifyPanelIndicatesAdBreak();
                    if (adActive === lastAdState) return;
                    lastAdState = adActive;
                    setPageMediaMuted(adActive);
                    if (window.AndroidBlockify) {
                        window.AndroidBlockify.onAdBreakChanged(adActive, 'Spotify Web');
                    }
                }

                if (document.body) {
                    var observer = new MutationObserver(function() {
                        if (debounceTimer) clearTimeout(debounceTimer);
                        debounceTimer = setTimeout(syncAdBreak, 350);
                    });
                    observer.observe(document.body, {
                        childList: true,
                        subtree: true,
                        characterData: true,
                        attributes: true
                    });
                    syncAdBreak();
                } else {
                    window.addEventListener('DOMContentLoaded', syncAdBreak);
                }
            })();
        """.trimIndent()
    }

    /**
     * Ported from Blockify notifyonads.js + yt.css.
     */
    fun getYouTubeInjectionJs(autoMute: Boolean, cosmetic: Boolean): String {
        val cssFlag = if (cosmetic) "true" else "false"
        val muteFlag = if (autoMute) "true" else "false"
        return """
            (function() {
                if (window.__blockifyYtInstalled) {
                    window.__blockifyYtAutoMute = $muteFlag;
                    window.__blockifyYtCosmetic = $cssFlag;
                    return;
                }
                window.__blockifyYtInstalled = true;
                window.__blockifyYtAutoMute = $muteFlag;
                window.__blockifyYtCosmetic = $cssFlag;

                function applyYtCss() {
                    var existing = document.getElementById('blockify-yt-css');
                    if (!window.__blockifyYtCosmetic) {
                        if (existing) existing.remove();
                        return;
                    }
                    if (existing) return;
                    var style = document.createElement('style');
                    style.id = 'blockify-yt-css';
                    style.textContent = `
                        ytd-ad-slot-renderer,
                        tp-yt-paper-toast#toast[aria-label="toast"],
                        .ytp-ad-overlay-container,
                        ytm-promoted-sparkles-web-renderer {
                            display: none !important;
                        }
                    `;
                    (document.head || document.documentElement).appendChild(style);
                }

                var lastYtAd = false;
                function syncYtAd() {
                    applyYtCss();
                    if (!window.__blockifyYtAutoMute) {
                        if (lastYtAd) {
                            lastYtAd = false;
                            if (window.AndroidBlockify) window.AndroidBlockify.onAdBreakChanged(false, 'YouTube');
                        }
                        return;
                    }
                    var adShowing = !!document.querySelector('.ad-showing');
                    var video = document.querySelector('video');
                    if (adShowing) {
                        if (video) video.muted = true;
                        var skip = document.querySelector('.ytp-ad-skip-button, .ytp-skip-ad-button');
                        if (skip) skip.click();
                    } else if (lastYtAd && video) {
                        video.muted = false;
                    }
                    if (adShowing !== lastYtAd) {
                        lastYtAd = adShowing;
                        if (window.AndroidBlockify) window.AndroidBlockify.onAdBreakChanged(adShowing, 'YouTube');
                    }
                }

                if (document.body) {
                    var obs = new MutationObserver(syncYtAd);
                    obs.observe(document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
                    syncYtAd();
                }
            })();
        """.trimIndent()
    }

    companion object {
        const val DESKTOP_CHROME_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        fun extractHost(url: String): String? {
            return try {
                Uri.parse(url).host?.lowercase()?.removePrefix("www.")?.ifBlank { null }
            } catch (_: Exception) {
                null
            }
        }

        fun extractDisplayHost(url: String): String {
            return try {
                Uri.parse(url).host?.lowercase()?.ifBlank { "open.spotify.com" } ?: "open.spotify.com"
            } catch (_: Exception) {
                "open.spotify.com"
            }
        }

        fun normalizeUserUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val parsed = Uri.parse(withScheme)
            val host = parsed.host ?: return null
            if (!host.contains('.') || host.contains(' ')) return null
            return withScheme
        }
    }
}

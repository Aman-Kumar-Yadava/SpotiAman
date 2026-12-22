package com.example.blockify.engine

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.blockify.data.AppThemeId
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
 * - Supplies ported content_script.js mutify() + styles.css cosmetic & live theme injection scripts.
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

    // Core Spotify rules ported from Blockify's rules.json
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
        "/api/adserver/",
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
        "seektables.scdn.co",
        "api-partner.spotify.com",
        "clienttoken.spotify.com",
        "login5.spotify.com",
        "web-sdk.spotify.com",
        "ap-gae2.spotify.com",
        "ap-gew1.spotify.com",
        "ap-gew4.spotify.com",
        "ap-guc3.spotify.com",
        "ap-gue1.spotify.com",
        "widevine-proxy.appspot.com"
    )

    // Bare apex CDN domains that must never act as wildcard blockers (e.g. from bundled uBlock lists)
    // because Spotify Web streams audio chunks, cover art, and DRM assets through their subdomains.
    private val ignoredApexDomains = setOf(
        "cloudfront.net",
        "googleusercontent.com",
        "akamaized.net",
        "akamaihd.net",
        "fastly.net",
        "amazonaws.com",
        "googleapis.com",
        "gstatic.com",
        "spotify.com",
        "scdn.co",
        "pscdn.co"
    )

    private val spotifyAdSubdomains = setOf(
        "adstudio.spotify.com",
        "audio-sp-ad.pscdn.co",
        "ads.spotify.com"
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
                    .filter { it.isNotEmpty() && it.contains('.') && !ignoredApexDomains.contains(it) }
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
        if (lowerPageHost.contains("accounts.") ||
            lowerPageHost.contains("google.com") ||
            lowerPageHost.contains("gstatic.com") ||
            lowerPageHost.contains("googleapis.com") ||
            lowerPageHost.contains("googleusercontent.com") ||
            lowerPageHost.contains("recaptcha.net") ||
            lowerPageHost == "login.app.spotify.com" ||
            lowerPageHost == "login5.spotify.com"
        ) {
            return BlockDecision(false)
        }

        val lowerUrl = requestUrl.lowercase()
        if (!lowerUrl.startsWith("http://") && !lowerUrl.startsWith("https://")) {
            return BlockDecision(false)
        }

        val reqHost = extractHost(lowerUrl) ?: return BlockDecision(false)

        // Blockify rules.json priority allow rule for Spotify core streaming/auth hosts
        if (reqHost == "spclient.wg.spotify.com" || reqHost.endsWith(".wg.spotify.com")) {
            return BlockDecision(false)
        }

        // Only match explicit Spotify audio-ad storage path; never block regional spclient control APIs
        val isExplicitSpotifyAudioAd =
            lowerUrl.contains("spotify.com/storage-resolve/files/audio/interactive/ad")
        if (!isExplicitSpotifyAudioAd && isEssentialSpotifyHost(reqHost)) {
            return BlockDecision(false)
        }

        val hasAdPath = coreUrlPatterns.any { lowerUrl.contains(it) }
        val kind = detectNoopKind(lowerUrl)

        // 1. Core Spotify Rules (ruleset_0)
        if (enabledRulesets.contains(BlockifyUiState.RULESET_CORE)) {
            if (matchesDomainSet(reqHost, coreSpotifyAdDomains)) {
                return BlockDecision(true, reqHost, "Core Spotify Rule", kind)
            }
            if (hasAdPath) {
                return BlockDecision(true, reqHost, "Core Ad URL Filter", kind)
            }
            if (lowerPageHost.contains("spotify.com") &&
                (reqHost.contains("adclick") || reqHost.contains("adeventtracker"))
            ) {
                return BlockDecision(true, reqHost, "Spotify Ad Telemetry", kind)
            }
        }

        // Never apply generic third-party lists against Spotify's own domain family
        if (reqHost == lowerPageHost || (lowerPageHost.endsWith("spotify.com") && reqHost.endsWith("spotify.com") && !isExplicitSpotifyAudioAd)) {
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

    fun createNoopResponse(kind: NoopKind, originHeader: String? = null): WebResourceResponse {
        val headers = LinkedHashMap<String, String>(4)
        headers["Cache-Control"] = "no-store"
        val cleanOrigin = originHeader?.trim()?.takeIf {
            it.startsWith("https://") || it.startsWith("http://")
        }
        if (cleanOrigin != null) {
            val originOnly = runCatching {
                val u = Uri.parse(cleanOrigin)
                if (u.scheme != null && u.host != null) "${u.scheme}://${u.host}" else null
            }.getOrNull()
            if (originOnly != null) {
                headers["Access-Control-Allow-Origin"] = originOnly
                headers["Access-Control-Allow-Credentials"] = "true"
                headers["Vary"] = "Origin"
            }
        }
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
        if (spotifyAdSubdomains.contains(host)) return false
        if (host.contains("adclick") || host.contains("adeventtracker") || host.contains("audio-sp-ad")) {
            return false
        }
        if (essentialAllowDomains.contains(host)) return true
        return host == "spotify.com" ||
            host.endsWith(".spotify.com") ||
            host.endsWith(".scdn.co") ||
            host.endsWith(".pscdn.co") ||
            host.endsWith(".spotifycdn.com") ||
            host.endsWith(".spotifycdn.net") ||
            (host.endsWith(".akamaized.net") && host.contains("spotify")) ||
            (host.endsWith(".fastly.net") && host.contains("spotify")) ||
            (host.endsWith(".cloudfront.net") && host.contains("spotify")) ||
            host == "widevine-proxy.appspot.com" ||
            host == "accounts.google.com" ||
            host == "accounts.youtube.com" ||
            host == "ssl.gstatic.com" ||
            host == "www.gstatic.com" ||
            host == "fonts.gstatic.com" ||
            host == "apis.google.com" ||
            host == "oauth2.googleapis.com" ||
            host == "lh3.googleusercontent.com" ||
            host == "www.google.com" ||
            host.endsWith(".recaptcha.net") ||
            host == "recaptcha.net"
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
     * Ported from Blockify content_script.js (mutify) + styles.css + Elegant Mobile UI tuning
     * + live MediaSession metadata bridge & remote commands for Notification Player & Widgets.
     * Strictly local — zero external telemetry or Sentry calls.
     */
    fun getSpotifyInjectionJs(
        autoMute: Boolean,
        cosmetic: Boolean,
        elegantUi: Boolean = true,
        theme: AppThemeId = AppThemeId.PIXEL
    ): String {
        val cssFlag = if (cosmetic) "true" else "false"
        val muteFlag = if (autoMute) "true" else "false"
        val uiFlag = if (elegantUi) "true" else "false"
        val accentTint08 = hexToRgba(theme.accentHex, 0.08)
        val accentTint14 = hexToRgba(theme.accentHex, 0.14)
        val accentTint16 = hexToRgba(theme.accentHex, 0.16)
        val accentTint25 = hexToRgba(theme.accentHex, 0.25)
        val accentTint32 = hexToRgba(theme.accentHex, 0.32)
        val surfaceElev92 = hexToRgba(theme.surfaceElevatedHex, 0.92)
        val bg98 = hexToRgba(theme.bgHex, 0.98)
        val cardRadiusPx = when (theme) {
            AppThemeId.PIXEL -> 14
            AppThemeId.ONE_UI_9 -> 16
            AppThemeId.COLOR_OS_17 -> 12
            AppThemeId.XIAOMI -> 10
        }
        return """
            (function() {
                var KEY = Symbol.for('__ms_c');
                var ctx = document[KEY];
                if (!ctx) {
                    ctx = {
                        autoMute: $muteFlag,
                        cosmetic: $cssFlag,
                        elegantUi: $uiFlag,
                        themeId: '${theme.id}',
                        installed: false,
                        cosmeticSheet: null,
                        themeSheet: null,
                        fallbackCosmetic: null,
                        fallbackTheme: null,
                        viewportSet: false
                    };
                    Object.defineProperty(document, KEY, {
                        value: ctx,
                        enumerable: false,
                        configurable: false,
                        writable: false
                    });
                } else {
                    ctx.autoMute = $muteFlag;
                    ctx.cosmetic = $cssFlag;
                    ctx.elegantUi = $uiFlag;
                    ctx.themeId = '${theme.id}';
                }

                function setSheet(slotName, fallbackSlot, cssText, enabled) {
                    try {
                        if (typeof CSSStyleSheet === 'function' && document.adoptedStyleSheets) {
                            var sheet = ctx[slotName];
                            if (!enabled) {
                                if (sheet) {
                                    document.adoptedStyleSheets = document.adoptedStyleSheets.filter(function(s) { return s !== sheet; });
                                    ctx[slotName] = null;
                                }
                                return;
                            }
                            if (!sheet) {
                                sheet = new CSSStyleSheet();
                                sheet.replaceSync(cssText);
                                ctx[slotName] = sheet;
                                document.adoptedStyleSheets = document.adoptedStyleSheets.concat([sheet]);
                            } else if (sheet.__lastCss !== cssText) {
                                sheet.replaceSync(cssText);
                            }
                            sheet.__lastCss = cssText;
                            return;
                        }
                    } catch (e) {}
                    try {
                        var el = ctx[fallbackSlot];
                        if (!enabled) {
                            if (el && el.parentNode) el.parentNode.removeChild(el);
                            ctx[fallbackSlot] = null;
                            return;
                        }
                        if (!el) {
                            el = document.createElement('style');
                            (document.head || document.documentElement).appendChild(el);
                            ctx[fallbackSlot] = el;
                        }
                        if (el.textContent !== cssText) el.textContent = cssText;
                    } catch (e) {}
                }

                var cosmeticCss = `
                    button[title="Upgrade to Premium"],
                    button[aria-label="Upgrade to Premium"],
                    a[href="/download"],
                    [data-testid="ad-companion-card"],
                    [data-testid="ad-companion-card-tagline"],
                    [data-testid="home-ad-banner"],
                    .notistack-CollapseWrapper {
                        display: none !important;
                    }
                `;

                var targetCss = `
                    :root {
                        --background-base: ${theme.bgHex} !important;
                        --background-highlight: ${theme.surfaceElevatedHex} !important;
                        --background-press: ${theme.surfaceHighHex} !important;
                        --background-elevated-base: ${theme.surfaceHex} !important;
                        --background-elevated-highlight: ${theme.surfaceHighHex} !important;
                        --background-tinted-base: $accentTint08 !important;
                        --background-tinted-highlight: $accentTint14 !important;
                        --text-bright-accent: ${theme.accentHex} !important;
                        --essential-bright-accent: ${theme.accentHex} !important;
                        --essential-positive: ${theme.accentHex} !important;
                    }
                    html, body {
                        background-color: ${theme.bgHex} !important;
                        -webkit-tap-highlight-color: transparent !important;
                        overscroll-behavior-y: contain !important;
                    }
                    [data-testid="now-playing-bar"],
                    footer[data-testid="now-playing-bar"] {
                        background: linear-gradient(180deg, $surfaceElev92, $bg98) !important;
                        backdrop-filter: blur(18px) !important;
                        border-top: 1px solid $accentTint16 !important;
                    }
                    [data-testid="cover-art-image"],
                    [data-testid="now-playing-widget"] img {
                        border-radius: ${cardRadiusPx}px !important;
                    }
                    [data-testid="control-button-playpause"] {
                        box-shadow: 0 4px 14px $accentTint25 !important;
                    }
                    [data-testid="global-nav-bar"] a[href="/download"],
                    [data-testid="signup-bar"],
                    [data-testid="footer-div"] {
                        display: none !important;
                    }
                    ::-webkit-scrollbar { width: 4px !important; height: 4px !important; }
                    ::-webkit-scrollbar-thumb { background: $accentTint32 !important; border-radius: 99px !important; }
                    ::-webkit-scrollbar-track { background: transparent !important; }
                `;

                function applyStyles() {
                    setSheet('cosmeticSheet', 'fallbackCosmetic', cosmeticCss, !!ctx.cosmetic);
                    setSheet('themeSheet', 'fallbackTheme', targetCss, !!ctx.elegantUi);
                    if (ctx.elegantUi && !ctx.viewportSet) {
                        var desiredVp = 'width=device-width, initial-scale=1.0, maximum-scale=1.5, viewport-fit=cover';
                        var vp = document.querySelector('meta[name="viewport"]');
                        if (!vp) {
                            vp = document.createElement('meta');
                            vp.name = 'viewport';
                            vp.setAttribute('content', desiredVp);
                            (document.head || document.documentElement).appendChild(vp);
                        } else if (vp.getAttribute('content') !== desiredVp) {
                            vp.setAttribute('content', desiredVp);
                        }
                        ctx.viewportSet = true;
                    }
                }

                applyStyles();

                if (ctx.installed) return;
                ctx.installed = true;

                function sendEvent(payload) {
                    try {
                        var port = window._appMediaPort;
                        if (!port) return;
                        if (typeof port.postMessage === 'function') {
                            port.postMessage(JSON.stringify(payload));
                        } else if (payload.type === 'ad' && typeof port.onAdBreakChanged === 'function') {
                            port.onAdBreakChanged(!!payload.active, payload.source || 'Spotify Web');
                        } else if (payload.type === 'meta' && typeof port.onPlaybackMetadata === 'function') {
                            port.onPlaybackMetadata(
                                payload.title || 'Spotify Web',
                                payload.artist || 'Spotify',
                                payload.art || '',
                                !!payload.playing,
                                payload.posMs || 0,
                                payload.durMs || 0
                            );
                        }
                    } catch (e) {}
                }

                var SPOTIFY_PANEL_ID = 'Desktop_PanelContainer_Id';
                var SPOTIFY_AD_BREAK_SNIPPET = 'Your music will continue after the break';
                var lastAdState = null;
                var debounceTimer = null;

                function panelIndicatesAdBreak() {
                    var panel = document.getElementById(SPOTIFY_PANEL_ID);
                    if (panel) {
                        if ((panel.textContent || '').indexOf(SPOTIFY_AD_BREAK_SNIPPET) !== -1) return true;
                        if (panel.querySelector('a[data-context-item-type="ad"]')) return true;
                    }
                    var npWidget = document.querySelector('[data-testid="now-playing-widget"]');
                    if (npWidget && npWidget.querySelector('a[data-context-item-type="ad"]')) {
                        return true;
                    }
                    return false;
                }

                function parseTimeToMs(str) {
                    if (!str) return 0;
                    var parts = str.trim().split(':').map(Number);
                    if (parts.some(isNaN)) return 0;
                    if (parts.length === 2) return (parts[0] * 60 + parts[1]) * 1000;
                    if (parts.length === 3) return (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000;
                    return 0;
                }

                var lastMetaKey = '';
                function reportPlaybackMetadata() {
                    try {
                        var title = '';
                        var artist = '';
                        var art = '';
                        if (navigator.mediaSession && navigator.mediaSession.metadata) {
                            var md = navigator.mediaSession.metadata;
                            title = md.title || '';
                            artist = md.artist || '';
                            if (md.artwork && md.artwork.length > 0) {
                                var bestArt = md.artwork[md.artwork.length - 1];
                                var bestSize = 0;
                                for (var ai = 0; ai < md.artwork.length; ai++) {
                                    var item = md.artwork[ai];
                                    var sz = parseInt((item.sizes || '0').split('x')[0], 10) || 0;
                                    if (item.src && sz >= bestSize) {
                                        bestSize = sz;
                                        bestArt = item;
                                    }
                                }
                                art = (bestArt && bestArt.src) || '';
                            }
                        }
                        if (!title) {
                            var tEl = document.querySelector('[data-testid="context-item-link"], [data-testid="context-item-info-title"] a');
                            if (tEl) title = (tEl.textContent || '').trim();
                        }
                        if (!artist) {
                            var aEl = document.querySelector('[data-testid="context-item-info-subtitles"], [data-testid="context-item-info-artist"]');
                            if (aEl) artist = (aEl.textContent || '').trim();
                        }
                        if (!art) {
                            var imgEl = document.querySelector('[data-testid="now-playing-widget"] img, [data-testid="cover-art-image"], img[src*="i.scdn.co/image/"]');
                            if (imgEl && imgEl.src) art = imgEl.src;
                        }

                        var playBtn = document.querySelector('[data-testid="control-button-playpause"]');
                        var aria = playBtn ? (playBtn.getAttribute('aria-label') || '').toLowerCase() : '';
                        var isPlaying = aria.indexOf('pause') !== -1;
                        if (!playBtn && navigator.mediaSession) {
                            isPlaying = navigator.mediaSession.playbackState === 'playing';
                        }

                        var posEl = document.querySelector('[data-testid="playback-position"]');
                        var durEl = document.querySelector('[data-testid="playback-duration"]');
                        var posMs = posEl ? parseTimeToMs(posEl.textContent) : 0;
                        var durMs = durEl ? parseTimeToMs(durEl.textContent) : 0;

                        if (!title && !isPlaying) return;
                        var key = title + '|' + artist + '|' + art + '|' + isPlaying + '|' + Math.floor(posMs / 2000) + '|' + durMs;
                        if (key === lastMetaKey) return;
                        lastMetaKey = key;

                        sendEvent({
                            type: 'meta',
                            title: title || 'Spotify Web',
                            artist: artist || 'Spotify',
                            art: art || '',
                            playing: !!isPlaying,
                            posMs: posMs,
                            durMs: durMs
                        });
                    } catch (e) {}
                }

                // Ad-break muting runs strictly through Android AudioManager (never mutates audio.muted)
                function syncAdBreak() {
                    if (!ctx.autoMute) {
                        if (lastAdState === true) {
                            lastAdState = false;
                            sendEvent({ type: 'ad', active: false, source: 'Spotify' });
                        }
                        return;
                    }
                    var adActive = panelIndicatesAdBreak();
                    if (adActive === lastAdState) return;
                    lastAdState = adActive;
                    sendEvent({ type: 'ad', active: adActive, source: 'Spotify Web' });
                }

                setInterval(function() {
                    reportPlaybackMetadata();
                    syncAdBreak();
                }, 1500);

                function startObserver() {
                    if (!document.body) return;
                    var observer = new MutationObserver(function() {
                        if (debounceTimer) clearTimeout(debounceTimer);
                        debounceTimer = setTimeout(syncAdBreak, 600);
                    });
                    observer.observe(document.body, {
                        childList: true,
                        subtree: true
                    });
                    syncAdBreak();
                }

                if (document.body) {
                    startObserver();
                } else {
                    window.addEventListener('DOMContentLoaded', startObserver);
                }
            })();
        """.trimIndent()
    }

    /**
     * Captures Spotify Web's own registered navigator.mediaSession action handlers
     * (play, pause, nexttrack, previoustrack, seekto) at document-start so native
     * Notification, System Media Player, Bluetooth, and Widget controls work directly
     * on both Desktop & Mobile layouts and DRM/MSE streams.
     */
    fun buildMediaControlHookScript(): String {
        return """
            (function() {
                'use strict';
                var sym = Symbol.for('__sa_mh');
                if (window[sym]) return;
                var handlers = Object.create(null);
                Object.defineProperty(window, sym, {
                    value: handlers,
                    enumerable: false,
                    configurable: false,
                    writable: false
                });
                try {
                    if (typeof MediaSession === 'function' && MediaSession.prototype && typeof MediaSession.prototype.setActionHandler === 'function') {
                        var orig = MediaSession.prototype.setActionHandler;
                        MediaSession.prototype.setActionHandler = function(action, fn) {
                            try {
                                if (typeof fn === 'function') {
                                    handlers[action] = fn;
                                } else {
                                    delete handlers[action];
                                }
                            } catch (e) {}
                            return orig.call(this, action, fn);
                        };
                    }
                } catch (e) {}
            })();
        """.trimIndent()
    }

    /**
     * Lightweight, always-on playback metadata reporter decoupled from ad-blocking rules.
     * Supports both Desktop and Mobile Spotify Web layouts, MediaSession, DOM, <audio>, and document.title.
     */
    fun buildMediaSyncScript(): String {
        return """
            (function() {
                'use strict';
                var sym = Symbol.for('__sa_media_sync');
                // Ensure MediaSession hook exists even if document-start script wasn't supported
                ${buildMediaControlHookScript()}
                function emitMeta(payload) {
                    try {
                        var port = window._appMediaPort;
                        if (!port) return;
                        if (typeof port.postMessage === 'function') {
                            port.postMessage(JSON.stringify(payload));
                        } else if (typeof port.onPlaybackMetadata === 'function') {
                            port.onPlaybackMetadata(
                                payload.title || 'Nothing playing',
                                payload.artist || 'Open Spotify',
                                payload.art || '',
                                !!payload.playing,
                                payload.posMs || 0,
                                payload.durMs || 0
                            );
                        }
                    } catch (e) {}
                }

                function parseTimeToMs(str) {
                    if (!str) return 0;
                    var m = str.trim().match(/^(\d+):(\d{2})(?::(\d{2}))?$/);
                    if (!m) return 0;
                    if (m[3] !== undefined) {
                        return (parseInt(m[1], 10) * 3600 + parseInt(m[2], 10) * 60 + parseInt(m[3], 10)) * 1000;
                    }
                    return (parseInt(m[1], 10) * 60 + parseInt(m[2], 10)) * 1000;
                }

                function extractMeta(force) {
                    try {
                        var title = '';
                        var artist = '';
                        var art = '';
                        if (navigator.mediaSession && navigator.mediaSession.metadata) {
                            var md = navigator.mediaSession.metadata;
                            title = (md.title || '').trim();
                            artist = (md.artist || '').trim();
                            if (md.artwork && md.artwork.length > 0) {
                                var bestArt = md.artwork[md.artwork.length - 1];
                                var bestSize = 0;
                                for (var ai = 0; ai < md.artwork.length; ai++) {
                                    var item = md.artwork[ai];
                                    var sz = parseInt((item.sizes || '0').split('x')[0], 10) || 0;
                                    if (item.src && sz >= bestSize) {
                                        bestSize = sz;
                                        bestArt = item;
                                    }
                                }
                                art = (bestArt && bestArt.src) || '';
                            }
                        }

                        if (!title) {
                            var tEl = document.querySelector('[data-testid="context-item-link"], [data-testid="context-item-info-title"] a, [data-testid="now-playing-bar"] a[href*="/track/"]');
                            if (tEl) title = (tEl.textContent || '').trim();
                        }
                        if (!artist) {
                            var aEl = document.querySelector('[data-testid="context-item-info-subtitles"], [data-testid="context-item-info-artist"], [data-testid="now-playing-bar"] a[href*="/artist/"]');
                            if (aEl) artist = (aEl.textContent || '').trim();
                        }
                        if (!art) {
                            var imgEl = document.querySelector('[data-testid="now-playing-widget"] img, [data-testid="cover-art-image"], [data-testid="now-playing-bar"] img[src*="i.scdn.co/image/"], img[src*="i.scdn.co/image/ab67616d"]');
                            if (imgEl && imgEl.src) art = imgEl.src;
                        }

                        // Fallback: parse document.title ("Song • Artist") on mobile Spotify Web
                        if (!title && document.title) {
                            var dt = document.title.replace(/\s*\|\s*Spotify.*$/i, '').replace(/\s*-\s*Spotify.*$/i, '').trim();
                            if (dt && dt.indexOf('•') !== -1) {
                                var parts = dt.split('•');
                                if (parts[0] && parts[0].trim()) title = parts[0].trim();
                                if (!artist && parts[1] && parts[1].trim()) artist = parts[1].trim();
                            }
                        }

                        var mediaEl = document.querySelector('audio, video');
                        var playBtn = document.querySelector('[data-testid="control-button-playpause"], button[aria-label="Pause"], button[aria-label="Play"]');
                        var aria = playBtn ? (playBtn.getAttribute('aria-label') || '').toLowerCase() : '';
                        var isPlaying = false;
                        if (aria.indexOf('pause') !== -1) {
                            isPlaying = true;
                        } else if (aria.indexOf('play') !== -1) {
                            isPlaying = false;
                        } else if (navigator.mediaSession && navigator.mediaSession.playbackState) {
                            isPlaying = navigator.mediaSession.playbackState === 'playing';
                        } else if (mediaEl) {
                            isPlaying = !mediaEl.paused && !mediaEl.ended && mediaEl.readyState > 1;
                        }

                        var posEl = document.querySelector('[data-testid="playback-position"]');
                        var durEl = document.querySelector('[data-testid="playback-duration"]');
                        var posMs = posEl ? parseTimeToMs(posEl.textContent) : 0;
                        var durMs = durEl ? parseTimeToMs(durEl.textContent) : 0;
                        if (durMs <= 0 && mediaEl && isFinite(mediaEl.duration) && mediaEl.duration > 0) {
                            durMs = Math.round(mediaEl.duration * 1000);
                        }
                        if (posMs <= 0 && mediaEl && isFinite(mediaEl.currentTime) && mediaEl.currentTime > 0) {
                            posMs = Math.round(mediaEl.currentTime * 1000);
                        }

                        if (!title && !isPlaying) return;
                        var key = title + '|' + artist + '|' + art + '|' + isPlaying + '|' + Math.floor(posMs / 1000) + '|' + durMs;
                        if (!force && window[sym] && window[sym].lastKey === key) return;
                        if (!window[sym]) window[sym] = {};
                        window[sym].lastKey = key;
                        emitMeta({
                            type: 'meta',
                            title: title || 'Spotify Web',
                            artist: artist || 'Spotify',
                            art: art || '',
                            playing: !!isPlaying,
                            posMs: posMs,
                            durMs: durMs
                        });
                    } catch (e) {}
                }

                if (window[sym] && window[sym].installed) {
                    if (typeof window[sym].forceReport === 'function') window[sym].forceReport();
                    return;
                }
                window[sym] = {
                    installed: true,
                    lastKey: '',
                    forceReport: function() { extractMeta(true); }
                };

                function bindMediaEvents() {
                    var els = document.querySelectorAll('audio, video');
                    for (var i = 0; i < els.length; i++) {
                        var el = els[i];
                        if (el.__saBound) continue;
                        el.__saBound = true;
                        ['play', 'pause', 'loadedmetadata', 'ended', 'seeked'].forEach(function(ev) {
                            el.addEventListener(ev, function() { extractMeta(true); }, { passive: true });
                        });
                    }
                }

                setInterval(function() {
                    bindMediaEvents();
                    extractMeta(false);
                }, 1000);
                document.addEventListener('visibilitychange', function() { extractMeta(true); });
                bindMediaEvents();
                extractMeta(true);
            })();
        """.trimIndent()
    }

    private fun hexToRgba(hex: String, alpha: Double): String {
        val clean = hex.removePrefix("#")
        val value = clean.toLongOrNull(16) ?: return "rgba(168, 245, 200, $alpha)"
        val r = (value shr 16) and 0xFF
        val g = (value shr 8) and 0xFF
        val b = value and 0xFF
        return "rgba($r, $g, $b, $alpha)"
    }

    data class UaPreset(val label: String, val userAgent: String, val isDesktop: Boolean)

    companion object {
        const val DESKTOP_CHROME_UA =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36"

        const val MOBILE_SPOTIFY_UA =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36"

        const val OAUTH_CLEAN_UA =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36"

        val UA_PRESETS = listOf(
            UaPreset("Android Chrome 159 (Default)", DESKTOP_CHROME_UA, false),
            UaPreset(
                "Android Tablet Chrome 159",
                "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                true
            ),
            UaPreset(
                "Windows 11 Chrome 159",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                true
            ),
            UaPreset(
                "Windows 11 Edge 159",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36 Edg/159.0.4402.55",
                true
            ),
            UaPreset(
                "macOS Chrome 159",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                true
            ),
            UaPreset(
                "macOS Safari 26",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
                true
            ),
            UaPreset(
                "Linux Chrome 159",
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                true
            ),
            UaPreset(
                "iPhone iOS 26 Safari",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Mobile/15E148 Safari/604.1",
                false
            ),
            UaPreset(
                "iPhone iOS 26 Chrome 159",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/159.0.7900.0 Mobile/15E148 Safari/604.1",
                false
            )
        )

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

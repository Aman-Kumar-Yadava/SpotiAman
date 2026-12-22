package com.example.blockify.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.media.MediaDrm
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.UUID
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.blockify.R
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.ScriptRunAt
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.engine.ChromeEnvironment
import com.example.blockify.media.MediaCommand
import com.example.blockify.media.PlaybackBus
import com.example.blockify.ui.BlockifyViewModel
import com.example.blockify.ui.ChromeLoginHelper
import com.example.blockify.ui.theme.LocalBlockifyPalette
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.blockify.util.WebViewSessionStore
import kotlinx.coroutines.delay
import org.json.JSONObject

private const val MEDIA_PORT_NAME = "_appMediaPort"

private fun isAuthOrLoginUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    val path = uri.path?.lowercase() ?: ""
    return host.contains("accounts.google.") ||
        host.contains("accounts.youtube.") ||
        host.contains("myaccount.google.") ||
        host.contains("consent.google.") ||
        host == "accounts.spotify.com" ||
        host == "login.app.spotify.com" ||
        host == "login5.spotify.com" ||
        host.endsWith(".google.com") ||
        (host == "open.spotify.com" && (
            path.startsWith("/login") ||
                path.startsWith("/signup") ||
                path.contains("oauth") ||
                path.contains("authorize")
            ))
}

private fun isAuthHost(host: String?): Boolean {
    if (host.isNullOrBlank()) return false
    val h = host.lowercase()
    return h.contains("accounts.") ||
        h.contains("google.com") ||
        h.contains("youtube.com") ||
        h.contains("gstatic.com") ||
        h.contains("googleapis.com") ||
        h.contains("googleusercontent.com") ||
        h.contains("recaptcha.net") ||
        h == "login.app.spotify.com" ||
        h == "login5.spotify.com"
}

class WebPlayerController {
    var webView: WebView? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }

    /** Loads Spotify/Google sign-in directly inside this exact same WebView tab (no popup or Chrome tab). */
    fun openInAppLogin(url: String = ChromeLoginHelper.SPOTIFY_LOGIN_URL) {
        webView?.loadUrl(url)
    }

    fun reload() {
        webView?.reload()
    }

    fun goBack(): Boolean {
        val wv = webView ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward(): Boolean {
        val wv = webView ?: return false
        return if (wv.canGoForward()) {
            wv.goForward()
            true
        } else {
            false
        }
    }

    fun sendMediaCommand(command: MediaCommand): Boolean {
        val wv = webView ?: return false
        val script = buildMediaCommandJs(command) ?: return false
        val runJs = Runnable {
            runCatching {
                wv.resumeTimers()
                wv.evaluateJavascript(script, null)
            }
            val syncJs = "(function(){var s=window[Symbol.for('__sa_media_sync')];if(s&&s.forceReport)s.forceReport();})();"
            mainHandler.postDelayed({ runCatching { wv.evaluateJavascript(syncJs, null) } }, 320L)
            mainHandler.postDelayed({ runCatching { wv.evaluateJavascript(syncJs, null) } }, 950L)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runJs.run()
        } else {
            mainHandler.post(runJs)
        }
        return true
    }

    private fun buildMediaCommandJs(command: MediaCommand): String? {
        return when (command) {
            MediaCommand.Play -> buildPlayPauseJs("play")
            MediaCommand.Pause -> buildPlayPauseJs("pause")
            MediaCommand.PlayPause -> buildPlayPauseJs("toggle")
            MediaCommand.Next -> """
                (function(){
                    try{
                        var h=window[Symbol.for('__sa_mh')];
                        if(h&&typeof h.nexttrack==='function'){h.nexttrack();return 'mh';}
                    }catch(e){}
                    var sels=[
                        '[data-testid="control-button-skip-forward"]',
                        'button[data-testid*="skip-forward"]',
                        'button[aria-label*="Next" i]',
                        'button[title*="Next" i]'
                    ];
                    for(var i=0;i<sels.length;i++){
                        var b=document.querySelector(sels[i]);
                        if(b&&!b.disabled){b.click();return 'dom';}
                    }
                    try{
                        document.dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowRight',code:'ArrowRight',ctrlKey:true,bubbles:true}));
                    }catch(e){}
                    return 'key';
                })();
            """.trimIndent()
            MediaCommand.Previous -> """
                (function(){
                    try{
                        var h=window[Symbol.for('__sa_mh')];
                        if(h&&typeof h.previoustrack==='function'){h.previoustrack();return 'mh';}
                    }catch(e){}
                    var sels=[
                        '[data-testid="control-button-skip-back"]',
                        'button[data-testid*="skip-back"]',
                        'button[aria-label*="Previous" i]',
                        'button[title*="Previous" i]'
                    ];
                    for(var i=0;i<sels.length;i++){
                        var b=document.querySelector(sels[i]);
                        if(b&&!b.disabled){b.click();return 'dom';}
                    }
                    try{
                        document.dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowLeft',code:'ArrowLeft',ctrlKey:true,bubbles:true}));
                    }catch(e){}
                    var m=document.querySelector('audio,video');
                    if(m){try{m.currentTime=0;}catch(e){}}
                    return 'fallback';
                })();
            """.trimIndent()
            is MediaCommand.SeekTo -> {
                val safeMs = command.positionMs.coerceAtLeast(0L)
                """
                (function(){
                    var sec=${safeMs}/1000.0;
                    try{
                        var h=window[Symbol.for('__sa_mh')];
                        if(h&&typeof h.seekto==='function'){h.seekto({seekTime:sec,fastSeek:false});return 'mh';}
                    }catch(e){}
                    var dur=0;
                    var durEl=document.querySelector('[data-testid="playback-duration"]');
                    if(durEl&&durEl.textContent){
                        var p=durEl.textContent.trim().split(':').map(Number);
                        if(p.length===2&&!p.some(isNaN))dur=p[0]*60+p[1];
                        else if(p.length===3&&!p.some(isNaN))dur=p[0]*3600+p[1]*60+p[2];
                    }
                    var m=document.querySelector('audio,video');
                    if((!dur||!isFinite(dur))&&m&&isFinite(m.duration)&&m.duration>0)dur=m.duration;
                    if(dur>0){
                        var frac=Math.min(1,Math.max(0,sec/dur));
                        var range=document.querySelector('[data-testid="playback-progressbar"] input[type="range"], [data-testid="now-playing-bar"] input[type="range"]');
                        if(range){
                            try{
                                var maxV=parseFloat(range.max)||dur;
                                var val=frac*maxV;
                                var setter=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value').set;
                                setter.call(range,String(val));
                                range.dispatchEvent(new Event('input',{bubbles:true}));
                                range.dispatchEvent(new Event('change',{bubbles:true}));
                                return 'range';
                            }catch(e){}
                        }
                        var bar=document.querySelector('[data-testid="playback-progressbar"], [data-testid="progress-bar"]');
                        if(bar){
                            try{
                                var rect=bar.getBoundingClientRect();
                                if(rect.width>0){
                                    var cx=rect.left+rect.width*frac;
                                    var cy=rect.top+rect.height/2;
                                    ['pointerdown','mousedown','mouseup','pointerup','click'].forEach(function(ev){
                                        bar.dispatchEvent(new MouseEvent(ev,{bubbles:true,cancelable:true,clientX:cx,clientY:cy}));
                                    });
                                    return 'bar';
                                }
                            }catch(e){}
                        }
                    }
                    if(m&&isFinite(m.duration)&&m.duration>0){
                        try{m.currentTime=Math.min(m.duration,Math.max(0,sec));return 'media';}catch(e){}
                    }
                    return 'none';
                })();
                """.trimIndent()
            }
            MediaCommand.ToggleShield -> null
        }
    }

    private fun buildPlayPauseJs(mode: String): String {
        return """
            (function(){
                var mode='$mode';
                var h=window[Symbol.for('__sa_mh')];
                var btn=document.querySelector('[data-testid="control-button-playpause"]');
                var aria=btn?(btn.getAttribute('aria-label')||'').toLowerCase():'';
                var m=document.querySelector('audio,video');
                var isPlaying=false;
                if(aria.indexOf('pause')!==-1){isPlaying=true;}
                else if(aria.indexOf('play')!==-1){isPlaying=false;}
                else if(navigator.mediaSession&&navigator.mediaSession.playbackState==='playing'){isPlaying=true;}
                else if(navigator.mediaSession&&navigator.mediaSession.playbackState==='paused'){isPlaying=false;}
                else if(m){isPlaying=!m.paused&&!m.ended;}
                var wantPlay=(mode==='play')?true:(mode==='pause')?false:!isPlaying;
                try{
                    if(wantPlay&&h&&typeof h.play==='function'){h.play();return 'mh-play';}
                    if(!wantPlay&&h&&typeof h.pause==='function'){h.pause();return 'mh-pause';}
                }catch(e){}
                if(btn&&!btn.disabled){
                    if((wantPlay&&!isPlaying)||(!wantPlay&&isPlaying)){
                        btn.click();return 'dom-main';
                    }
                    return 'noop';
                }
                var alt=wantPlay
                    ?document.querySelector('button[aria-label="Play" i], button[aria-label^="Play " i], [data-testid="play-button"]')
                    :document.querySelector('button[aria-label="Pause" i], button[aria-label^="Pause " i]');
                if(alt&&!alt.disabled){alt.click();return 'dom-alt';}
                if(m){
                    try{if(wantPlay)m.play();else m.pause();return 'media';}catch(e){}
                }
                return 'none';
            })();
        """.trimIndent()
    }
}

private class MediaPortBridge(
    private val onAdBreakCallback: (Boolean, String) -> Unit,
    private val onMetadataCallback: (String, String, String, Boolean, Long, Long) -> Unit
) {
    @JavascriptInterface
    fun onAdBreakChanged(isAdActive: Boolean, source: String) {
        onAdBreakCallback(isAdActive, source)
    }

    @JavascriptInterface
    fun onPlaybackMetadata(
        title: String,
        artist: String,
        artworkUrl: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long
    ) {
        onMetadataCallback(title, artist, artworkUrl, isPlaying, positionMs, durationMs)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyWebScreen(
    uiState: BlockifyUiState,
    viewModel: BlockifyViewModel,
    controller: WebPlayerController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalBlockifyPalette.current
    val currentViewModel by rememberUpdatedState(viewModel)
    val currentHostState by rememberUpdatedState(uiState.currentHost)
    val currentUrlState by rememberUpdatedState(uiState.currentUrl)

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var resumeSnapshot by remember { mutableStateOf(WebViewSessionStore.loadLastFrame(context)) }
    var showResumeOverlay by remember { mutableStateOf(resumeSnapshot != null) }

    LaunchedEffect(uiState.pageProgress, uiState.pageError) {
        if ((uiState.pageProgress >= 85 || uiState.pageError != null) && showResumeOverlay) {
            showResumeOverlay = false
        }
    }

    // Safety net so the cached snapshot never lingers if WebView restores without emitting progress
    LaunchedEffect(showResumeOverlay) {
        if (showResumeOverlay) {
            delay(1800L)
            showResumeOverlay = false
        }
    }

    fun safeBgColor(): Int = try {
        android.graphics.Color.parseColor(uiState.selectedTheme.bgHex)
    } catch (_: Exception) {
        0xFF0B0E11.toInt()
    }

    fun flushCookies() {
        runCatching { CookieManager.getInstance().flush() }
    }

    fun persistSession() {
        flushCookies()
        controller.webView?.let { wv ->
            WebViewSessionStore.saveState(context, wv)
            WebViewSessionStore.captureLastFrame(context, wv)
        }
    }

    fun handlePortJson(raw: String, postFn: (Runnable) -> Unit) {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        when (obj.optString("type")) {
            "ad" -> {
                val active = obj.optBoolean("active", false)
                val source = obj.optString("source", "Spotify Web")
                postFn(Runnable { currentViewModel.onAdBreakChanged(active, source) })
            }
            "meta" -> {
                val title = obj.optString("title", "Spotify Web")
                val artist = obj.optString("artist", "Spotify")
                val art = obj.optString("art", "")
                val playing = obj.optBoolean("playing", false)
                val posMs = obj.optLong("posMs", 0L)
                val durMs = obj.optLong("durMs", 0L)
                postFn(Runnable {
                    currentViewModel.onPlaybackMetadata(title, artist, art, playing, posMs, durMs)
                })
            }
        }
    }

    // Flush cookies, WebView history state, and instant resume frame whenever app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                persistSession()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                controller.webView?.settings?.cacheMode = if (WebViewSessionStore.isNetworkAvailable(context)) {
                    WebSettings.LOAD_DEFAULT
                } else {
                    WebSettings.LOAD_CACHE_ELSE_NETWORK
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Direct process-wide bridge so Notification, System Media Player, Bluetooth, and Widgets
    // execute immediately on the Main Looper even when the app is backgrounded or screen-locked.
    DisposableEffect(controller) {
        val mediaExecutor: (MediaCommand) -> Boolean = { cmd -> controller.sendMediaCommand(cmd) }
        val refreshExecutor: () -> Unit = {
            val wv = controller.webView
            val url = wv?.url
            if (wv != null && !url.isNullOrBlank() &&
                !isAuthOrLoginUrl(url) && AdBlockEngine.extractDisplayHost(url) == "open.spotify.com"
            ) {
                runCatching {
                    wv.resumeTimers()
                    wv.evaluateJavascript(currentViewModel.adBlockEngine.buildMediaSyncScript(), null)
                }
            }
        }
        PlaybackBus.attachMediaExecutor(mediaExecutor)
        PlaybackBus.attachRefreshExecutor(refreshExecutor)
        onDispose {
            PlaybackBus.detachMediaExecutor(mediaExecutor)
            PlaybackBus.detachRefreshExecutor(refreshExecutor)
        }
    }

    // Re-sync auto-mute, cosmetic rules, Elegant Mobile UI CSS, and active theme live
    LaunchedEffect(
        uiState.autoMuteAds,
        uiState.cosmeticBlocking,
        uiState.elegantUi,
        uiState.selectedTheme,
        uiState.allSitesEnabled,
        uiState.spotifyEnabled
    ) {
        val wv = controller.webView ?: return@LaunchedEffect
        wv.setBackgroundColor(safeBgColor())
        val url = wv.url ?: return@LaunchedEffect
        if (isAuthOrLoginUrl(url)) return@LaunchedEffect
        val js = viewModel.getInjectionScriptForUrl(url)
        if (js != null) {
            wv.evaluateJavascript(js, null)
        } else {
            wv.evaluateJavascript(
                "(function(){var c=document[Symbol.for('__ms_c')];if(!c)return;c.autoMute=false;c.cosmetic=false;c.elegantUi=false;try{if(document.adoptedStyleSheets){document.adoptedStyleSheets=document.adoptedStyleSheets.filter(function(s){return s!==c.cosmeticSheet&&s!==c.themeSheet;});}}catch(e){}c.cosmeticSheet=null;c.themeSheet=null;if(c.fallbackCosmetic&&c.fallbackCosmetic.parentNode)c.fallbackCosmetic.parentNode.removeChild(c.fallbackCosmetic);if(c.fallbackTheme&&c.fallbackTheme.parentNode)c.fallbackTheme.parentNode.removeChild(c.fallbackTheme);c.fallbackCosmetic=null;c.fallbackTheme=null;})();",
                null
            )
        }
        // Keep Custom CSS & GM_addStyle rules above theme styles in the cascade
        wv.evaluateJavascript(
            com.example.blockify.engine.UserScriptEngine.buildReassertCssJs(),
            null
        )
    }

    // Re-sync user scripts and custom CSS live whenever added, edited, toggled, or deleted
    LaunchedEffect(uiState.userScripts) {
        val wv = controller.webView ?: return@LaunchedEffect
        val url = wv.url ?: return@LaunchedEffect
        if (isAuthOrLoginUrl(url)) return@LaunchedEffect
        viewModel.getUserScriptPayloads(url).forEach { payload ->
            wv.evaluateJavascript(payload.js) { rawResult ->
                val cleaned = rawResult?.trim()?.removeSurrounding("\"")
                if (cleaned != null && cleaned.startsWith("ERR:")) {
                    viewModel.showStatusMessage("${payload.scriptName} error: ${cleaned.removePrefix("ERR:").take(80)}")
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            persistSession()
            controller.webView?.apply {
                stopLoading()
                runCatching {
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        WebViewCompat.removeWebMessageListener(this, MEDIA_PORT_NAME)
                    } else {
                        removeJavascriptInterface(MEDIA_PORT_NAME)
                    }
                }
                destroy()
            }
            controller.webView = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        val isLandscape = maxWidth > maxHeight
        // Auto-switch: vertical/portrait = Chrome Linux (Desktop-Site), horizontal/landscape = Windows Chrome
        val effectiveDesktopMode = if (uiState.autoOrientationMode) {
            isLandscape
        } else {
            uiState.desktopMode
        }
        val customUa = if (effectiveDesktopMode) uiState.customDesktopUa else uiState.customMobileUa
        val effectiveUa = remember(effectiveDesktopMode, customUa) {
            ChromeEnvironment.resolveEffectiveUa(
                context = context,
                desktopMode = effectiveDesktopMode,
                customUa = customUa,
                isOAuth = false
            )
        }

        var lastAppliedDesktopMode by remember { mutableStateOf<Boolean?>(null) }
        var lastAppliedUa by remember { mutableStateOf<String?>(null) }
        var lastIsLandscape by remember { mutableStateOf<Boolean?>(null) }
        var lastManualDesktopMode by remember { mutableStateOf<Boolean?>(null) }
        var lastCustomDesktopUa by remember { mutableStateOf<String?>(null) }
        var lastCustomMobileUa by remember { mutableStateOf<String?>(null) }

        var rawPullFraction by remember { mutableFloatStateOf(0f) }
        var isPullRefreshing by remember { mutableStateOf(false) }
        var widevineSupported by remember { mutableStateOf<Boolean?>(null) }
        var showDrmNotice by remember { mutableStateOf(false) }
        var drmNoticeDismissed by remember { mutableStateOf(false) }

        LaunchedEffect(uiState.pageProgress, uiState.pageError) {
            if (isPullRefreshing && (uiState.pageProgress >= 95 || uiState.pageError != null)) {
                isPullRefreshing = false
                rawPullFraction = 0f
            }
        }
        LaunchedEffect(isPullRefreshing) {
            if (isPullRefreshing) {
                delay(3500L)
                isPullRefreshing = false
                rawPullFraction = 0f
            }
        }

        // Apply UA/viewport changes safely — NEVER reload mid-login or when user disabled reload-on-rotate!
        LaunchedEffect(effectiveDesktopMode, effectiveUa, isLandscape, uiState.desktopMode, uiState.customDesktopUa, uiState.customMobileUa) {
            val wv = controller.webView ?: return@LaunchedEffect
            val prevMode = lastAppliedDesktopMode
            val prevUa = lastAppliedUa
            val prevLandscape = lastIsLandscape
            val prevManualDesktop = lastManualDesktopMode
            val prevCustomDesktop = lastCustomDesktopUa
            val prevCustomMobile = lastCustomMobileUa

            if (prevMode == null && prevUa == null) {
                lastAppliedDesktopMode = effectiveDesktopMode
                lastAppliedUa = effectiveUa
                lastIsLandscape = isLandscape
                lastManualDesktopMode = uiState.desktopMode
                lastCustomDesktopUa = uiState.customDesktopUa
                lastCustomMobileUa = uiState.customMobileUa
                return@LaunchedEffect
            }

            val rotatedOnly = prevLandscape != isLandscape &&
                prevManualDesktop == uiState.desktopMode &&
                prevCustomDesktop == uiState.customDesktopUa &&
                prevCustomMobile == uiState.customMobileUa

            lastIsLandscape = isLandscape
            lastManualDesktopMode = uiState.desktopMode
            lastCustomDesktopUa = uiState.customDesktopUa
            lastCustomMobileUa = uiState.customMobileUa

            if (prevMode != effectiveDesktopMode || prevUa != effectiveUa) {
                // Keep a single consistent browser fingerprint throughout any Spotify/Google sign-in flow
                if (isAuthOrLoginUrl(wv.url)) return@LaunchedEffect
                lastAppliedDesktopMode = effectiveDesktopMode
                lastAppliedUa = effectiveUa
                if (rotatedOnly && !uiState.reloadOnOrientationChange) {
                    // Honor user preference: adjust viewport cleanly without interrupting playback or reloading
                    wv.settings.useWideViewPort = effectiveDesktopMode
                    wv.settings.loadWithOverviewMode = effectiveDesktopMode
                    return@LaunchedEffect
                }
                ChromeEnvironment.applyCleanChromeEnvironment(
                    settings = wv.settings,
                    context = context,
                    desktopMode = effectiveDesktopMode,
                    customUa = customUa,
                    isOAuth = false
                )
                wv.settings.useWideViewPort = effectiveDesktopMode
                wv.settings.loadWithOverviewMode = effectiveDesktopMode
                flushCookies()
                wv.reload()
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("spotify_webview"),
            update = { container ->
                container.isRefreshing = isPullRefreshing
            },
            factory = { ctx ->
                val webView = WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(safeBgColor())

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        // Same-tab navigation for ALL links, OAuth redirects, and window.open calls
                        javaScriptCanOpenWindowsAutomatically = true
                        setSupportMultipleWindows(false)
                        allowContentAccess = true
                        allowFileAccess = false
                        safeBrowsingEnabled = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        useWideViewPort = effectiveDesktopMode
                        loadWithOverviewMode = effectiveDesktopMode
                        builtInZoomControls = false
                        displayZoomControls = false
                        cacheMode = if (WebViewSessionStore.isNetworkAvailable(ctx)) {
                            WebSettings.LOAD_DEFAULT
                        } else {
                            WebSettings.LOAD_CACHE_ELSE_NETWORK
                        }
                    }

                    // Single consistent Chrome identity for Spotify Web AND Google Sign-In in this same tab
                    ChromeEnvironment.applyCleanChromeEnvironment(
                        settings = settings,
                        context = ctx,
                        desktopMode = effectiveDesktopMode,
                        customUa = customUa,
                        isOAuth = false
                    )

                    lastAppliedDesktopMode = effectiveDesktopMode
                    lastAppliedUa = effectiveUa

                    val webViewInstance = this
                    runCatching {
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(webViewInstance, true)
                        }
                    }

                    // Capture Spotify's native MediaSession action handlers before page JS executes
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                        runCatching {
                            WebViewCompat.addDocumentStartJavaScript(
                                webViewInstance,
                                currentViewModel.adBlockEngine.buildMediaControlHookScript(),
                                setOf("https://open.spotify.com")
                            )
                        }
                    }

                    // Origin-restricted WebMessageListener (invisible outside open.spotify.com);
                    // falls back to neutral @JavascriptInterface only on older WebViews.
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        runCatching {
                            WebViewCompat.addWebMessageListener(
                                webViewInstance,
                                MEDIA_PORT_NAME,
                                setOf("https://open.spotify.com")
                            ) { _, message, _, isMainFrame, _ ->
                                if (isMainFrame) {
                                    val data = message.data ?: return@addWebMessageListener
                                    handlePortJson(data) { r -> post(r) }
                                }
                            }
                        }
                    } else {
                        addJavascriptInterface(
                            MediaPortBridge(
                                onAdBreakCallback = { isAdActive, source ->
                                    post { currentViewModel.onAdBreakChanged(isAdActive, source) }
                                },
                                onMetadataCallback = { title, artist, artUrl, playing, posMs, durMs ->
                                    post {
                                        currentViewModel.onPlaybackMetadata(
                                            title, artist, artUrl, playing, posMs, durMs
                                        )
                                    }
                                }
                            ),
                            MEDIA_PORT_NAME
                        )
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            currentViewModel.onProgressChanged(
                                newProgress,
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                        }

                        // Grant Widevine DRM protected-media permission when supported; otherwise
                        // deny cleanly so WebView stops retrying missing CryptoHalHidl factories.
                        override fun onPermissionRequest(request: PermissionRequest?) {
                            request ?: return
                            val allowed = request.resources.filter {
                                it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                            }
                            post {
                                runCatching {
                                    if (allowed.isNotEmpty()) {
                                        val supported = widevineSupported ?: isWidevineDrmSupported().also {
                                            widevineSupported = it
                                        }
                                        if (supported) {
                                            request.grant(allowed.toTypedArray())
                                        } else {
                                            request.deny()
                                            if (!drmNoticeDismissed) {
                                                showDrmNotice = true
                                            }
                                        }
                                    } else {
                                        request.deny()
                                    }
                                }
                            }
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            customFullscreenView = view
                            customViewCallback = callback
                        }

                        override fun onHideCustomView() {
                            customFullscreenView = null
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val req = request ?: return null
                            if (req.isForMainFrame) return null
                            // Never intercept anything while signing in via Google/Spotify
                            if (isAuthOrLoginUrl(currentUrlState)) return null
                            // Never intercept CORS preflight (OPTIONS) or DRM license / playback API mutations
                            val method = req.method?.uppercase() ?: "GET"
                            if (method != "GET" && method != "HEAD") return null
                            val reqUrl = req.url?.toString() ?: return null
                            val originHeader = req.requestHeaders?.get("Origin")
                                ?: req.requestHeaders?.get("origin")
                            val originOrReferer = originHeader
                                ?: req.requestHeaders?.get("Referer")
                                ?: req.requestHeaders?.get("referer")
                            val pageHost = originOrReferer?.let { AdBlockEngine.extractDisplayHost(it) }
                                ?: currentHostState
                            if (isAuthHost(pageHost)) return null
                            return currentViewModel.evaluateRequest(reqUrl, pageHost, originHeader)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase() ?: return false
                            // Block external Spotify/Play Store app hijack links so everything stays in this app
                            if (scheme == "spotify" || scheme == "intent" || scheme == "market") {
                                return true
                            }
                            // Allow ALL http/https navigations (including Google Sign-In & OAuth callbacks)
                            // to run naturally to completion in this exact same WebView tab.
                            return scheme != "http" && scheme != "https"
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            if (!url.isNullOrBlank()) {
                                currentViewModel.onPageStarted(url)
                                if (!isAuthOrLoginUrl(url)) {
                                    val host = AdBlockEngine.extractDisplayHost(url)
                                    if (host == "open.spotify.com") {
                                        view?.evaluateJavascript(
                                            currentViewModel.adBlockEngine.buildMediaControlHookScript(),
                                            null
                                        )
                                    }
                                    if (currentViewModel.uiState.value.userScripts.any {
                                            it.isEnabled && it.runAt == ScriptRunAt.DOCUMENT_START
                                        }
                                    ) {
                                        currentViewModel.getUserScriptPayloads(
                                            url,
                                            ScriptRunAt.DOCUMENT_START
                                        ).forEach { payload ->
                                            view?.evaluateJavascript(payload.js, null)
                                        }
                                    }
                                }
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            flushCookies()
                            showResumeOverlay = false
                            val targetUrl = url ?: return
                            currentViewModel.onPageFinished(
                                url = targetUrl,
                                title = view?.title,
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )
                            if (isAuthOrLoginUrl(targetUrl)) return
                            val host = AdBlockEngine.extractDisplayHost(targetUrl)
                            if (host == "open.spotify.com") {
                                view?.evaluateJavascript(currentViewModel.adBlockEngine.buildMediaSyncScript(), null)
                                val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                                if (injection != null) {
                                    view?.evaluateJavascript(injection, null)
                                }
                            }
                            if (currentViewModel.uiState.value.userScripts.any { it.isEnabled }) {
                                val target = view
                                currentViewModel.getUserScriptPayloads(targetUrl).forEach { payload ->
                                    target?.evaluateJavascript(payload.js) { rawResult ->
                                        val cleaned = rawResult?.trim()?.removeSurrounding("\"")
                                        if (cleaned != null && cleaned.startsWith("ERR:")) {
                                            currentViewModel.showStatusMessage(
                                                "${payload.scriptName} error: ${cleaned.removePrefix("ERR:").take(80)}"
                                            )
                                        }
                                    }
                                }
                                // Spotify Web mounts SPA <style> nodes after onPageFinished; keep Custom CSS on top
                                target?.postDelayed({
                                    val liveUrl = target.url ?: targetUrl
                                    if (!isAuthOrLoginUrl(liveUrl)) {
                                        target.evaluateJavascript(
                                            com.example.blockify.engine.UserScriptEngine.buildReassertCssJs(),
                                            null
                                        )
                                    }
                                }, 750L)
                            }
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            super.doUpdateVisitedHistory(view, url, isReload)
                            val targetUrl = url ?: return
                            flushCookies()
                            if (isAuthOrLoginUrl(targetUrl)) return
                            val host = AdBlockEngine.extractDisplayHost(targetUrl)
                            if (host == "open.spotify.com") {
                                view?.evaluateJavascript(currentViewModel.adBlockEngine.buildMediaSyncScript(), null)
                                val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                                if (injection != null) {
                                    view?.evaluateJavascript(injection, null)
                                }
                            }
                            if (currentViewModel.uiState.value.userScripts.any { it.isEnabled }) {
                                currentViewModel.getUserScriptPayloads(targetUrl).forEach { payload ->
                                    view?.evaluateJavascript(payload.js, null)
                                }
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame != true) return
                            val code = error?.errorCode ?: return
                            // Ignore harmless cancelled redirects during OAuth handoff
                            if (code == WebViewClient.ERROR_UNSUPPORTED_SCHEME) return
                            currentViewModel.onPageError(
                                error.description?.toString() ?: "Failed to load page"
                            )
                        }
                    }

                    controller.webView = this
                    val deepLink = currentViewModel.consumeDeepLinkUrl()
                    if (deepLink != null) {
                        showResumeOverlay = false
                        loadUrl(deepLink)
                    } else if (WebViewSessionStore.restoreState(ctx, this)) {
                        postDelayed({
                            showResumeOverlay = false
                            val restoredUrl = url ?: ""
                            if (!isAuthOrLoginUrl(restoredUrl)) {
                                if (AdBlockEngine.extractDisplayHost(restoredUrl) == "open.spotify.com") {
                                    evaluateJavascript(currentViewModel.adBlockEngine.buildMediaSyncScript(), null)
                                    val injection = currentViewModel.getInjectionScriptForUrl(restoredUrl)
                                    if (injection != null) {
                                        evaluateJavascript(injection, null)
                                    }
                                }
                                if (currentViewModel.uiState.value.userScripts.any { it.isEnabled }) {
                                    currentViewModel.getUserScriptPayloads(restoredUrl).forEach { payload ->
                                        evaluateJavascript(payload.js, null)
                                    }
                                }
                            }
                        }, 360L)
                    } else {
                        val resumeUrl = currentViewModel.uiState.value.lastVisitedUrl
                            .takeIf { it.startsWith("https://open.spotify.com") }
                            ?: BlockifyUiState.DEFAULT_SPOTIFY_URL
                        loadUrl(resumeUrl)
                    }
                }
                PullToRefreshWebContainer(
                    context = ctx,
                    onPullProgress = { fraction ->
                        rawPullFraction = fraction
                    },
                    onPullCancelled = {
                        rawPullFraction = 0f
                    },
                    onTriggerRefresh = {
                        isPullRefreshing = true
                        rawPullFraction = 1f
                        webView.reload()
                    }
                ).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    addView(webView)
                }
            }
        )

        // Seamless instant-resume cached frame overlay (fades out once live WebView is ready)
        AnimatedVisibility(
            visible = showResumeOverlay && resumeSnapshot != null && resumeSnapshot?.isRecycled == false,
            exit = fadeOut(tween(240)),
            modifier = Modifier.fillMaxSize()
        ) {
            resumeSnapshot?.takeIf { !it.isRecycled }?.let { snap ->
                Image(
                    bitmap = snap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Animated Pull-to-Refresh indicator badge
        val targetIndicator = if (isPullRefreshing) 0.92f else rawPullFraction
        val smoothPull by animateFloatAsState(
            targetValue = targetIndicator,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "pull_refresh_fraction"
        )
        if (smoothPull > 0.03f || isPullRefreshing) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .graphicsLayer {
                        val clamped = smoothPull.coerceIn(0f, 1.35f)
                        translationY = (clamped * 58f * density) - (36f * density)
                        alpha = (clamped * 1.4f).coerceIn(0f, 1f)
                        val sc = (0.72f + clamped * 0.28f).coerceIn(0.72f, 1.08f)
                        scaleX = sc
                        scaleY = sc
                    }
                    .testTag("pull_to_refresh_indicator"),
                shape = CircleShape,
                color = palette.surfaceElevated.copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                border = BorderStroke(
                    width = 1.25.dp,
                    color = if (rawPullFraction >= 1f || isPullRefreshing) palette.primary else palette.borderSubtle
                )
            ) {
                Box(
                    modifier = Modifier.size(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPullRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = palette.primary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Pull to refresh",
                            tint = if (rawPullFraction >= 1f) palette.primary else palette.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    rotationZ = smoothPull * 300f
                                }
                        )
                    }
                }
            }
        }

        // Subtle loading indicator at very top
        if (uiState.pageProgress in 1..99) {
            LinearProgressIndicator(
                progress = { uiState.pageProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter),
                color = palette.primary,
                trackColor = palette.bg.copy(alpha = 0.25f)
            )
        }

        customFullscreenView?.let { fsView ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(fsView)
                    }
                }
            )
        }

        if (showDrmNotice && !drmNoticeDismissed && uiState.pageError == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("drm_unavailable_banner"),
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceElevated.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.drm_unavailable_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.drm_unavailable_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            drmNoticeDismissed = true
                            showDrmNotice = false
                        },
                        modifier = Modifier.testTag("drm_notice_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_drm_notice),
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (uiState.pageError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                shape = RoundedCornerShape(palette.cardRadius),
                color = palette.surfaceElevated.copy(alpha = 0.96f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WifiOff,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.error_page_load),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.pageError,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { controller.reload() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.bg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("retry_load_button")
                    ) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        }
    }
}

private val WIDEVINE_UUID = UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L)

private fun isWidevineDrmSupported(): Boolean {
    return try {
        MediaDrm.isCryptoSchemeSupported(WIDEVINE_UUID)
    } catch (_: Throwable) {
        false
    }
}


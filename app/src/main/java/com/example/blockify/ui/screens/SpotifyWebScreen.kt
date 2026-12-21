package com.example.blockify.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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

    // Dispatched via self-contained IIFE with zero persistent window.* globals
    fun sendMediaCommand(command: MediaCommand) {
        val script = when (command) {
            MediaCommand.PlayPause -> """
                (function(){
                    var b=document.querySelector('[data-testid="control-button-playpause"]');
                    if(b){b.click();return;}
                    var m=document.querySelector('audio,video');
                    if(m){if(m.paused)m.play();else m.pause();}
                })();
            """.trimIndent()
            MediaCommand.Next ->
                "(function(){var n=document.querySelector('[data-testid=\"control-button-skip-forward\"]');if(n)n.click();})();"
            MediaCommand.Previous ->
                "(function(){var p=document.querySelector('[data-testid=\"control-button-skip-back\"]');if(p)p.click();})();"
            is MediaCommand.SeekTo ->
                "(function(){var m=document.querySelector('audio,video');if(m&&isFinite(m.duration)&&m.duration>0)m.currentTime=Math.min(m.duration,Math.max(0,${command.positionMs}/1000));})();"
            MediaCommand.ToggleShield -> null
        }
        if (script != null) {
            webView?.post { webView?.evaluateJavascript(script, null) }
        }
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

    // Wire Notification Player & 5 Home Screen Widgets commands into the live Spotify Web player
    LaunchedEffect(Unit) {
        PlaybackBus.commands.collect { cmd ->
            controller.sendMediaCommand(cmd)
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
    }

    // Re-sync user scripts and custom CSS live whenever added, edited, toggled, or deleted
    LaunchedEffect(uiState.userScripts) {
        val wv = controller.webView ?: return@LaunchedEffect
        val url = wv.url ?: return@LaunchedEffect
        if (isAuthOrLoginUrl(url)) return@LaunchedEffect
        val usJs = viewModel.getUserScriptInjectionJs(url)
        if (usJs.isNotEmpty()) {
            wv.evaluateJavascript(usJs, null)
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

        // Apply UA/viewport changes safely — NEVER reload or swap identity mid-login (which logs users out!)
        LaunchedEffect(effectiveDesktopMode, effectiveUa) {
            val wv = controller.webView ?: return@LaunchedEffect
            val prevMode = lastAppliedDesktopMode
            val prevUa = lastAppliedUa
            if (prevMode == null && prevUa == null) {
                lastAppliedDesktopMode = effectiveDesktopMode
                lastAppliedUa = effectiveUa
                return@LaunchedEffect
            }
            if (prevMode != effectiveDesktopMode || prevUa != effectiveUa) {
                // Keep a single consistent browser fingerprint throughout any Spotify/Google sign-in flow
                if (isAuthOrLoginUrl(wv.url)) return@LaunchedEffect
                lastAppliedDesktopMode = effectiveDesktopMode
                lastAppliedUa = effectiveUa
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
            factory = { ctx ->
                WebView(ctx).apply {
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

                        // Always grant native Widevine DRM protected-media permission cleanly
                        override fun onPermissionRequest(request: PermissionRequest?) {
                            request ?: return
                            val allowed = request.resources.filter {
                                it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                            }
                            post {
                                runCatching {
                                    if (allowed.isNotEmpty()) {
                                        request.grant(allowed.toTypedArray())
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
                                if (!isAuthOrLoginUrl(url) &&
                                    currentViewModel.uiState.value.userScripts.any {
                                        it.isEnabled && it.runAt == ScriptRunAt.DOCUMENT_START
                                    }
                                ) {
                                    val startJs = currentViewModel.getUserScriptInjectionJs(
                                        url,
                                        ScriptRunAt.DOCUMENT_START
                                    )
                                    if (startJs.isNotEmpty()) {
                                        view?.evaluateJavascript(startJs, null)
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
                                val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                                if (injection != null) {
                                    view?.evaluateJavascript(injection, null)
                                }
                            }
                            if (currentViewModel.uiState.value.userScripts.any { it.isEnabled }) {
                                val usJs = currentViewModel.getUserScriptInjectionJs(targetUrl)
                                if (usJs.isNotEmpty()) {
                                    view?.evaluateJavascript(usJs, null)
                                }
                            }
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            super.doUpdateVisitedHistory(view, url, isReload)
                            val targetUrl = url ?: return
                            flushCookies()
                            if (isAuthOrLoginUrl(targetUrl)) return
                            val host = AdBlockEngine.extractDisplayHost(targetUrl)
                            if (host == "open.spotify.com") {
                                val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                                if (injection != null) {
                                    view?.evaluateJavascript(injection, null)
                                }
                            }
                            if (currentViewModel.uiState.value.userScripts.any { it.isEnabled }) {
                                val usJs = currentViewModel.getUserScriptInjectionJs(targetUrl)
                                if (usJs.isNotEmpty()) {
                                    view?.evaluateJavascript(usJs, null)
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
                        postDelayed({ showResumeOverlay = false }, 280L)
                    } else {
                        val resumeUrl = currentViewModel.uiState.value.lastVisitedUrl
                            .takeIf { it.startsWith("https://open.spotify.com") }
                            ?: BlockifyUiState.DEFAULT_SPOTIFY_URL
                        loadUrl(resumeUrl)
                    }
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

package com.example.blockify.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import org.json.JSONObject

private const val MEDIA_PORT_NAME = "_appMediaPort"

class WebPlayerController {
    var webView: WebView? = null
    var onOpenInAppLogin: ((String) -> Unit)? = null

    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }

    fun openInAppLogin(url: String = ChromeLoginHelper.SPOTIFY_LOGIN_URL) {
        val opener = onOpenInAppLogin
        if (opener != null) {
            opener(url)
        } else {
            webView?.loadUrl(url)
        }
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
    val palette = LocalBlockifyPalette.current
    val currentViewModel by rememberUpdatedState(viewModel)
    val currentHostState by rememberUpdatedState(uiState.currentHost)

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // In-app OAuth overlay WebView sharing the exact same CookieManager jar as Spotify Web
    var oauthPopupWebView by remember { mutableStateOf<WebView?>(null) }
    var oauthTitle by remember { mutableStateOf("Sign in to Spotify") }
    var oauthProgress by remember { mutableIntStateOf(0) }

    fun safeBgColor(): Int = try {
        android.graphics.Color.parseColor(uiState.selectedTheme.bgHex)
    } catch (_: Exception) {
        0xFF0B0E11.toInt()
    }

    fun closeOAuthPopup(reloadUrl: String? = null) {
        val popup = oauthPopupWebView
        oauthPopupWebView = null
        oauthProgress = 0
        if (popup != null) {
            runCatching { CookieManager.getInstance().flush() }
            popup.stopLoading()
            (popup.parent as? ViewGroup)?.removeView(popup)
            popup.destroy()
        }
        if (reloadUrl != null) {
            controller.webView?.loadUrl(reloadUrl)
        }
    }

    fun isSpotifyPlayerLanding(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path?.lowercase() ?: ""
        return host == "open.spotify.com" && !path.startsWith("/login") && !path.startsWith("/signup")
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

    fun createOAuthWebView(ctx: Context, initialUrl: String? = null): WebView {
        oauthTitle = "Sign in to Spotify"
        oauthProgress = 0
        val popup = WebView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(safeBgColor())
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(true)
                allowContentAccess = true
                allowFileAccess = false
                safeBrowsingEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
            }
            ChromeEnvironment.applyCleanChromeEnvironment(
                settings = settings,
                context = ctx,
                desktopMode = false,
                customUa = "",
                isOAuth = true
            )

            val popupInstance = this
            runCatching {
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    setAcceptThirdPartyCookies(popupInstance, true)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    oauthProgress = newProgress
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank() && title != "about:blank") {
                        oauthTitle = title
                    }
                }

                override fun onCloseWindow(window: WebView?) {
                    closeOAuthPopup(reloadUrl = BlockifyUiState.DEFAULT_SPOTIFY_URL)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    transport.webView = popupInstance
                    resultMsg.sendToTarget()
                    return true
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase() ?: return false
                    if (scheme == "spotify" || scheme == "intent" || scheme == "market") {
                        return true
                    }
                    if (isSpotifyPlayerLanding(uri.toString())) {
                        closeOAuthPopup(reloadUrl = uri.toString())
                        currentViewModel.showStatusMessage("Signed in — loading Spotify Web")
                        return true
                    }
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (isSpotifyPlayerLanding(url)) {
                        closeOAuthPopup(reloadUrl = url)
                        currentViewModel.showStatusMessage("Signed in — loading Spotify Web")
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val host = url?.let { AdBlockEngine.extractDisplayHost(it) } ?: ""
                    if (host.contains("spotify.com") || host.contains("google.com")) {
                        runCatching { CookieManager.getInstance().flush() }
                    }
                    if (isSpotifyPlayerLanding(url)) {
                        closeOAuthPopup(reloadUrl = url)
                    }
                }
            }
        }
        if (!initialUrl.isNullOrBlank()) {
            popup.loadUrl(initialUrl)
        }
        return popup
    }

    // Bind in-app OAuth launcher into controller
    DisposableEffect(controller) {
        controller.onOpenInAppLogin = { url ->
            closeOAuthPopup(reloadUrl = null)
            oauthPopupWebView = createOAuthWebView(context, url)
        }
        onDispose {
            controller.onOpenInAppLogin = null
        }
    }

    BackHandler(enabled = oauthPopupWebView != null) {
        val popup = oauthPopupWebView
        if (popup != null && popup.canGoBack()) {
            popup.goBack()
        } else {
            closeOAuthPopup(reloadUrl = null)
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
        val usJs = viewModel.getUserScriptInjectionJs(url)
        if (usJs.isNotEmpty()) {
            wv.evaluateJavascript(usJs, null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            oauthPopupWebView?.apply {
                stopLoading()
                destroy()
            }
            oauthPopupWebView = null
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
        // Auto-switch: vertical/portrait = Android 17 Chrome mode, horizontal/landscape = Desktop Chrome mode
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

        // Apply live User-Agent, Client Hints & viewport changes on rotation, toggle, or custom UA save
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
                runCatching { CookieManager.getInstance().flush() }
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
                        javaScriptCanOpenWindowsAutomatically = true
                        setSupportMultipleWindows(true)
                        allowContentAccess = true
                        allowFileAccess = false
                        safeBrowsingEnabled = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        useWideViewPort = effectiveDesktopMode
                        loadWithOverviewMode = effectiveDesktopMode
                        builtInZoomControls = false
                        displayZoomControls = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }

                    // Present regular Android 17 / Desktop Chrome identity with real Chromium Client Hints
                    // and zero X-Requested-With WebView header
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

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean {
                            closeOAuthPopup(reloadUrl = null)
                            val popup = createOAuthWebView(ctx, initialUrl = null)
                            oauthPopupWebView = popup
                            val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                            transport.webView = popup
                            resultMsg.sendToTarget()
                            return true
                        }

                        override fun onCloseWindow(window: WebView?) {
                            if (window === oauthPopupWebView) {
                                closeOAuthPopup(reloadUrl = BlockifyUiState.DEFAULT_SPOTIFY_URL)
                            }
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
                            return currentViewModel.evaluateRequest(reqUrl, pageHost, originHeader)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase() ?: return false
                            val host = uri.host?.lowercase() ?: ""
                            if (scheme == "spotify" || scheme == "intent" || scheme == "market") {
                                return true
                            }
                            // Route Google OAuth into our clean-UA overlay sharing the exact same cookie jar
                            if (request.isForMainFrame &&
                                (host == "accounts.google.com" || host == "accounts.youtube.com")
                            ) {
                                closeOAuthPopup(reloadUrl = null)
                                oauthPopupWebView = createOAuthWebView(ctx, uri.toString())
                                return true
                            }
                            return scheme != "http" && scheme != "https"
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            if (!url.isNullOrBlank()) {
                                currentViewModel.onPageStarted(url)
                                if (currentViewModel.uiState.value.userScripts.any {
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
                            val targetUrl = url ?: return
                            val host = AdBlockEngine.extractDisplayHost(targetUrl)
                            if (host.contains("spotify.com") || host.contains("google.com")) {
                                runCatching { CookieManager.getInstance().flush() }
                            }
                            currentViewModel.onPageFinished(
                                url = targetUrl,
                                title = view?.title,
                                canGoBack = view?.canGoBack() ?: false,
                                canGoForward = view?.canGoForward() ?: false
                            )
                            val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                            if (injection != null) {
                                view?.evaluateJavascript(injection, null)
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
                            val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                            if (injection != null) {
                                view?.evaluateJavascript(injection, null)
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
                            if (request?.isForMainFrame == true) {
                                currentViewModel.onPageError(
                                    error?.description?.toString() ?: "Failed to load page"
                                )
                            }
                        }
                    }

                    controller.webView = this
                    loadUrl(BlockifyUiState.DEFAULT_SPOTIFY_URL)
                }
            }
        )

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

        // Full-screen in-app Google / Spotify Sign-In WebView overlay (shares CookieManager jar)
        oauthPopupWebView?.let { popup ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("oauth_overlay"),
                color = palette.bg
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = palette.surfaceElevated,
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (popup.canGoBack()) {
                                        popup.goBack()
                                    } else {
                                        closeOAuthPopup(reloadUrl = null)
                                    }
                                },
                                modifier = Modifier.testTag("oauth_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_navigate_back),
                                    tint = palette.textPrimary
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = oauthTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "In-app login • saves cookies to Spotify Web",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { popup.reload() },
                                modifier = Modifier.testTag("oauth_reload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_reload_page),
                                    tint = palette.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { closeOAuthPopup(reloadUrl = null) },
                                modifier = Modifier.testTag("oauth_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    tint = palette.textPrimary
                                )
                            }
                        }
                    }

                    if (oauthProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { oauthProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = palette.primary,
                            trackColor = palette.bg.copy(alpha = 0.25f)
                        )
                    }

                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("oauth_webview"),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                (popup.parent as? ViewGroup)?.removeView(popup)
                                addView(popup)
                            }
                        },
                        update = { container ->
                            if (popup.parent !== container) {
                                container.removeAllViews()
                                (popup.parent as? ViewGroup)?.removeView(popup)
                                container.addView(popup)
                            }
                        }
                    )
                }
            }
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

        if (uiState.pageError != null && oauthPopupWebView == null) {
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

package com.example.blockify.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaDrm
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import java.util.UUID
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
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
import com.example.blockify.R
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.data.ScriptRunAt
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.media.MediaCommand
import com.example.blockify.media.PlaybackBus
import com.example.blockify.ui.BlockifyViewModel
import com.example.blockify.ui.ChromeLoginHelper
import com.example.blockify.ui.theme.LocalBlockifyPalette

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

    fun sendMediaCommand(command: MediaCommand) {
        val script = when (command) {
            MediaCommand.PlayPause -> "window.__blockifyCmd && window.__blockifyCmd('toggle');"
            MediaCommand.Next -> "window.__blockifyCmd && window.__blockifyCmd('next');"
            MediaCommand.Previous -> "window.__blockifyCmd && window.__blockifyCmd('prev');"
            is MediaCommand.SeekTo -> "window.__blockifyCmd && window.__blockifyCmd('seek', ${command.positionMs});"
            MediaCommand.ToggleShield -> null
        }
        if (script != null) {
            webView?.post { webView?.evaluateJavascript(script, null) }
        }
    }
}

private class BlockifyJsBridge(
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

private val WIDEVINE_UUID = UUID(-0x121074568629b532L, -0x5c37d8232ae2de13L)

private const val NO_WIDEVINE_GUARD_JS = """
(function() {
  if (window.__blockifyWidevineGuarded) return;
  window.__blockifyWidevineGuarded = true;
  if (!navigator.requestMediaKeySystemAccess) return;
  const orig = navigator.requestMediaKeySystemAccess.bind(navigator);
  navigator.requestMediaKeySystemAccess = function(keySystem, configs) {
    if (typeof keySystem === 'string' && keySystem.toLowerCase().indexOf('widevine') !== -1) {
      return Promise.reject(new DOMException('Widevine DRM is not supported on this device.', 'NotSupportedError'));
    }
    return orig(keySystem, configs);
  };
})();
"""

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

    // Only treat Widevine as missing if MediaDrm cleanly reports false (never block if query throws)
    val widevineConfirmedMissing = remember {
        try {
            !MediaDrm.isCryptoSchemeSupported(WIDEVINE_UUID)
        } catch (_: Throwable) {
            false
        }
    }
    var showDrmNotice by remember(widevineConfirmedMissing) {
        mutableStateOf(widevineConfirmedMissing)
    }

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
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
                // Clean Chrome mobile UA (no "; wv" / "Version/4.0") for Google OAuth
                userAgentString = AdBlockEngine.OAUTH_CLEAN_UA
            }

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
                    // Reuse the same overlay WebView for nested OAuth popups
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
                "window.__blockifyAutoMute = false; window.__blockifyCosmetic = false; window.__blockifyElegantUi = false;",
                null
            )
        }
    }

    // Re-sync user scripts and custom CSS live whenever added, edited, toggled, or deleted
    LaunchedEffect(uiState.userScripts) {
        val wv = controller.webView ?: return@LaunchedEffect
        val url = wv.url ?: return@LaunchedEffect
        val usJs = viewModel.getUserScriptInjectionJs(url)
        wv.evaluateJavascript(usJs, null)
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
                removeJavascriptInterface("AndroidBlockify")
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
        // Auto-switch: vertical/portrait = Mobile mode, horizontal/landscape = Desktop mode
        val effectiveDesktopMode = if (uiState.autoOrientationMode) {
            isLandscape
        } else {
            uiState.desktopMode
        }
        val effectiveUa = if (effectiveDesktopMode) {
            uiState.customDesktopUa.ifBlank { AdBlockEngine.DESKTOP_CHROME_UA }
        } else {
            uiState.customMobileUa.ifBlank { AdBlockEngine.MOBILE_SPOTIFY_UA }
        }

        var lastAppliedDesktopMode by remember { mutableStateOf<Boolean?>(null) }
        var lastAppliedUa by remember { mutableStateOf<String?>(null) }

        // Apply live User-Agent & viewport changes on rotation, toggle, or custom UA save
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
                wv.settings.userAgentString = effectiveUa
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
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        useWideViewPort = effectiveDesktopMode
                        loadWithOverviewMode = effectiveDesktopMode
                        builtInZoomControls = false
                        displayZoomControls = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        userAgentString = effectiveUa
                    }

                    lastAppliedDesktopMode = effectiveDesktopMode
                    lastAppliedUa = effectiveUa

                    val webViewInstance = this
                    runCatching {
                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(webViewInstance, true)
                        }
                    }

                    addJavascriptInterface(
                        BlockifyJsBridge(
                            onAdBreakCallback = { isAdActive, source ->
                                post {
                                    currentViewModel.onAdBreakChanged(isAdActive, source)
                                }
                            },
                            onMetadataCallback = { title, artist, artUrl, playing, posMs, durMs ->
                                post {
                                    currentViewModel.onPlaybackMetadata(
                                        title,
                                        artist,
                                        artUrl,
                                        playing,
                                        posMs,
                                        durMs
                                    )
                                }
                            }
                        ),
                        "AndroidBlockify"
                    )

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
                            // Open OAuth popups (e.g. Google Sign-In) inside the app's shared CookieManager jar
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

                        override fun onPermissionRequest(request: PermissionRequest?) {
                            request ?: return
                            val allowed = if (widevineConfirmedMissing) {
                                emptyList()
                            } else {
                                request.resources.filter {
                                    it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                                }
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
                            // Never intercept CORS preflight (OPTIONS) or DRM license / playback API mutations (POST/PUT/DELETE)
                            val method = req.method?.uppercase() ?: "GET"
                            if (method != "GET" && method != "HEAD") return null
                            val reqUrl = req.url?.toString() ?: return null
                            val originOrReferer = req.requestHeaders?.get("Origin")
                                ?: req.requestHeaders?.get("Referer")
                            val pageHost = originOrReferer?.let { AdBlockEngine.extractDisplayHost(it) }
                                ?: currentHostState
                            return currentViewModel.evaluateRequest(reqUrl, pageHost)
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
                            // Route Google OAuth into our in-app clean-UA overlay sharing the exact same cookie jar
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
                            if (widevineConfirmedMissing) {
                                view?.evaluateJavascript(NO_WIDEVINE_GUARD_JS, null)
                            }
                            if (!url.isNullOrBlank()) {
                                currentViewModel.onPageStarted(url)
                                val startJs = currentViewModel.getUserScriptInjectionJs(
                                    url,
                                    ScriptRunAt.DOCUMENT_START
                                )
                                view?.evaluateJavascript(startJs, null)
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
                            val usJs = currentViewModel.getUserScriptInjectionJs(targetUrl)
                            view?.evaluateJavascript(usJs, null)
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            super.doUpdateVisitedHistory(view, url, isReload)
                            val targetUrl = url ?: return
                            val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                            if (injection != null) {
                                view?.evaluateJavascript(injection, null)
                            }
                            val usJs = currentViewModel.getUserScriptInjectionJs(targetUrl)
                            view?.evaluateJavascript(usJs, null)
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

        if (widevineConfirmedMissing && showDrmNotice && oauthPopupWebView == null && uiState.pageError == null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("drm_notice_banner"),
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceElevated.copy(alpha = 0.96f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.drm_unavailable_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = palette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.drm_unavailable_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = { showDrmNotice = false },
                        modifier = Modifier.testTag("drm_notice_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_drm_notice),
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

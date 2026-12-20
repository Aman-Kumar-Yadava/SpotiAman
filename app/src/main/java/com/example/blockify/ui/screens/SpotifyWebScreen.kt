package com.example.blockify.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.blockify.R
import com.example.blockify.data.BlockifyUiState
import com.example.blockify.engine.AdBlockEngine
import com.example.blockify.ui.BlockifyViewModel
import com.example.blockify.ui.theme.BlockifyMint
import com.example.blockify.ui.theme.BlockifyObsidian
import com.example.blockify.ui.theme.BlockifySurfaceElevated
import com.example.blockify.ui.theme.BlockifyTextPrimary
import com.example.blockify.ui.theme.BlockifyTextSecondary

/**
 * Persistent WebView controller so Spotify Web keeps playing uninterrupted
 * even when the user opens Blockify's Popup Controls sheet.
 */
class WebPlayerController {
    var webView: WebView? = null

    fun loadUrl(url: String) {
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

    fun evaluateJs(script: String) {
        webView?.evaluateJavascript(script, null)
    }
}

private class BlockifyJsBridge(
    private val onAdBreakCallback: (Boolean, String) -> Unit
) {
    @JavascriptInterface
    fun onAdBreakChanged(isAdActive: Boolean, source: String) {
        onAdBreakCallback(isAdActive, source)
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
    val currentViewModel by rememberUpdatedState(viewModel)
    val currentHostState by rememberUpdatedState(uiState.currentHost)
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var lastDesktopMode by remember { mutableStateOf(uiState.desktopMode) }

    // Apply live User-Agent switching when the user toggles Desktop Chrome mode
    LaunchedEffect(uiState.desktopMode) {
        val wv = controller.webView ?: return@LaunchedEffect
        if (lastDesktopMode != uiState.desktopMode) {
            lastDesktopMode = uiState.desktopMode
            wv.settings.userAgentString = if (uiState.desktopMode) {
                AdBlockEngine.DESKTOP_CHROME_UA
            } else {
                WebSettings.getDefaultUserAgent(wv.context)
            }
            wv.settings.useWideViewPort = uiState.desktopMode
            wv.settings.loadWithOverviewMode = uiState.desktopMode
            wv.reload()
        }
    }

    // Re-sync auto-mute and cosmetic flags live into the active Spotify/YouTube page
    LaunchedEffect(uiState.autoMuteAds, uiState.cosmeticBlocking, uiState.allSitesEnabled, uiState.spotifyEnabled) {
        val wv = controller.webView ?: return@LaunchedEffect
        val url = wv.url ?: return@LaunchedEffect
        val js = viewModel.getInjectionScriptForUrl(url)
        if (js != null) {
            wv.evaluateJavascript(js, null)
        } else {
            wv.evaluateJavascript(
                "window.__blockifyAutoMute = false; window.__blockifyCosmetic = false;",
                null
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.webView?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidBlockify")
                destroy()
            }
            controller.webView = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BlockifyObsidian)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("spotify_webview"),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.parseColor("#0A1817"))

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        allowContentAccess = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        useWideViewPort = uiState.desktopMode
                        loadWithOverviewMode = uiState.desktopMode
                        builtInZoomControls = true
                        displayZoomControls = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        userAgentString = if (uiState.desktopMode) {
                            AdBlockEngine.DESKTOP_CHROME_UA
                        } else {
                            WebSettings.getDefaultUserAgent(context)
                        }
                    }

                    val webViewInstance = this
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(webViewInstance, true)
                    }

                    addJavascriptInterface(
                        BlockifyJsBridge { isAdActive, source ->
                            post {
                                currentViewModel.onAdBreakChanged(isAdActive, source)
                            }
                        },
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

                        override fun onPermissionRequest(request: PermissionRequest?) {
                            request ?: return
                            // Grant Widevine DRM (RESOURCE_PROTECTED_MEDIA_ID) required by open.spotify.com audio playback
                            val allowed = request.resources.filter {
                                it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                            }
                            if (allowed.isNotEmpty()) {
                                request.grant(allowed.toTypedArray())
                            } else {
                                request.deny()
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
                            val reqUrl = req.url?.toString() ?: return null
                            return currentViewModel.evaluateRequest(reqUrl, currentHostState)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val scheme = uri.scheme?.lowercase() ?: return false
                            // Prevent Spotify Web from jumping out to the native app / Play Store
                            if (scheme == "spotify" || scheme == "intent" || scheme == "market") {
                                return true
                            }
                            return scheme != "http" && scheme != "https"
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            if (!url.isNullOrBlank()) {
                                currentViewModel.onPageStarted(url)
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val targetUrl = url ?: return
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
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            super.doUpdateVisitedHistory(view, url, isReload)
                            val targetUrl = url ?: return
                            val injection = currentViewModel.getInjectionScriptForUrl(targetUrl)
                            if (injection != null) {
                                view?.evaluateJavascript(injection, null)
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

        // Subtle loading bar along top edge of WebView
        if (uiState.pageProgress in 1..99) {
            LinearProgressIndicator(
                progress = { uiState.pageProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter),
                color = BlockifyMint,
                trackColor = BlockifyObsidian.copy(alpha = 0.35f)
            )
        }

        // Fullscreen HTML5 video container (for YouTube/Twitch)
        customFullscreenView?.let { fsView ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BlockifyObsidian),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(fsView)
                    }
                }
            )
        }

        // Clean error fallback overlay when offline or blocked
        if (uiState.pageError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                shape = RoundedCornerShape(22.dp),
                color = BlockifySurfaceElevated.copy(alpha = 0.96f)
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
                        tint = BlockifyMint,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.error_page_load),
                        style = MaterialTheme.typography.titleMedium,
                        color = BlockifyTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.pageError,
                        style = MaterialTheme.typography.bodySmall,
                        color = BlockifyTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { controller.reload() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlockifyMint,
                            contentColor = BlockifyObsidian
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

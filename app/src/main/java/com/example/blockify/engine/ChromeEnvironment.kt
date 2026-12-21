package com.example.blockify.engine

import android.content.Context
import android.os.Build
import android.webkit.WebSettings
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/**
 * Configures Android WebView with the requested default Chrome 159 User-Agent
 * for both desktop and non-desktop modes, matching Client Hints cleanly and
 * stripping the `X-Requested-With` app header.
 */
object ChromeEnvironment {

    const val DEFAULT_CHROME_UA =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Mobile Safari/537.36"

    private val CHROME_VERSION_REGEX = Regex("""Chrome/(\d+\.\d+\.\d+\.\d+)""")
    private const val FALLBACK_CHROME_VERSION = "159.0.0.0"

    @Volatile
    private var cachedChromiumVersion: String? = null

    fun extractChromiumVersion(context: Context): String {
        cachedChromiumVersion?.let { return it }
        val defaultUa = runCatching { WebSettings.getDefaultUserAgent(context) }.getOrNull().orEmpty()
        val match = CHROME_VERSION_REGEX.find(defaultUa)?.groupValues?.getOrNull(1)
        val version = match?.takeIf { it.isNotBlank() } ?: FALLBACK_CHROME_VERSION
        cachedChromiumVersion = version
        return version
    }

    fun extractMajorVersion(fullVersion: String): String =
        fullVersion.substringBefore('.').takeIf { it.all(Char::isDigit) && it.isNotEmpty() } ?: "159"

    fun buildDesktopChromeUa(@Suppress("UNUSED_PARAMETER") context: Context): String = DEFAULT_CHROME_UA

    fun buildPortraitChromeUa(@Suppress("UNUSED_PARAMETER") context: Context): String = DEFAULT_CHROME_UA

    fun buildOAuthChromeUa(@Suppress("UNUSED_PARAMETER") context: Context): String = DEFAULT_CHROME_UA

    enum class UaCategory(val label: String) {
        ALL("All"),
        DESKTOP("Desktop"),
        ANDROID("Android"),
        IOS("iOS")
    }

    data class RichUaPreset(
        val label: String,
        val badge: String,
        val userAgent: String,
        val isDesktop: Boolean,
        val category: UaCategory
    )

    fun buildRichPresets(): List<RichUaPreset> {
        return listOf(
            RichUaPreset(
                label = "Android Chrome 159 (Default)",
                badge = "Widevine DRM",
                userAgent = DEFAULT_CHROME_UA,
                isDesktop = false,
                category = UaCategory.ANDROID
            ),
            RichUaPreset(
                label = "Android Tablet Chrome 159",
                badge = "Widevine • Desktop Site",
                userAgent = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                isDesktop = true,
                category = UaCategory.ANDROID
            ),
            RichUaPreset(
                label = "Windows 11 Chrome 159",
                badge = "Widevine DRM • Desktop",
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                isDesktop = true,
                category = UaCategory.DESKTOP
            ),
            RichUaPreset(
                label = "Windows 11 Edge 159",
                badge = "PlayReady & Widevine",
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36 Edg/159.0.4402.55",
                isDesktop = true,
                category = UaCategory.DESKTOP
            ),
            RichUaPreset(
                label = "macOS Chrome 159",
                badge = "Widevine DRM • Desktop",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                isDesktop = true,
                category = UaCategory.DESKTOP
            ),
            RichUaPreset(
                label = "macOS Safari 26",
                badge = "FairPlay DRM • Desktop",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
                isDesktop = true,
                category = UaCategory.DESKTOP
            ),
            RichUaPreset(
                label = "Linux Chrome 159",
                badge = "Widevine DRM • Desktop",
                userAgent = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/159.0.0.0 Safari/537.36",
                isDesktop = true,
                category = UaCategory.DESKTOP
            ),
            RichUaPreset(
                label = "iPhone iOS 26 Safari",
                badge = "FairPlay DRM • Mobile",
                userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Mobile/15E148 Safari/604.1",
                isDesktop = false,
                category = UaCategory.IOS
            ),
            RichUaPreset(
                label = "iPhone iOS 26 Chrome 159",
                badge = "iOS CriOS • Mobile",
                userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/159.0.7900.0 Mobile/15E148 Safari/604.1",
                isDesktop = false,
                category = UaCategory.IOS
            ),
            RichUaPreset(
                label = "iPadOS 26 Safari",
                badge = "FairPlay DRM • Tablet",
                userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
                isDesktop = true,
                category = UaCategory.IOS
            )
        )
    }

    fun buildSupportedPresets(@Suppress("UNUSED_PARAMETER") context: Context): List<AdBlockEngine.UaPreset> {
        return buildRichPresets().map {
            AdBlockEngine.UaPreset(it.label, it.userAgent, it.isDesktop)
        }
    }

    fun isUnsupportedSpotifyUa(ua: String): Boolean {
        val clean = ua.trim()
        if (clean.isEmpty() || clean == DEFAULT_CHROME_UA) return false
        return clean.contains("; wv", ignoreCase = true)
    }

    fun resolveEffectiveUa(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") desktopMode: Boolean,
        customUa: String = "",
        @Suppress("UNUSED_PARAMETER") isOAuth: Boolean = false
    ): String {
        if (customUa.isNotBlank()) return customUa.trim()
        return DEFAULT_CHROME_UA
    }

    fun applyCleanChromeEnvironment(
        settings: WebSettings,
        context: Context,
        desktopMode: Boolean,
        customUa: String = "",
        isOAuth: Boolean = false
    ) {
        val effectiveUa = resolveEffectiveUa(context, desktopMode, customUa, isOAuth)
        settings.userAgentString = effectiveUa

        // Strip X-Requested-With: <packageName> so servers see a regular Chrome browser
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            runCatching {
                @Suppress("DEPRECATION")
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
            }
        }

        // Align Sec-CH-UA / navigator.userAgentData Client Hints accurately with the active UA
        val isChromeUa = effectiveUa.contains("Chrome/") && !effectiveUa.contains("Firefox/")
        if (isChromeUa && WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) {
            runCatching {
                val realFullVersion = extractChromiumVersion(context)
                val uaFull = CHROME_VERSION_REGEX.find(effectiveUa)?.groupValues?.getOrNull(1)
                    ?.takeIf { it.isNotBlank() }
                    ?: realFullVersion
                val uaMajor = extractMajorVersion(uaFull)
                val fullVersion = if (uaFull == "$uaMajor.0.0.0" && uaMajor == extractMajorVersion(realFullVersion)) {
                    realFullVersion
                } else {
                    uaFull
                }

                val primaryBrand = if (effectiveUa.contains("Edg/")) "Microsoft Edge" else "Google Chrome"
                val brands = listOf(
                    UserAgentMetadata.BrandVersion.Builder()
                        .setBrand("Not)A;Brand")
                        .setMajorVersion("99")
                        .setFullVersion("99.0.0.0")
                        .build(),
                    UserAgentMetadata.BrandVersion.Builder()
                        .setBrand("Chromium")
                        .setMajorVersion(uaMajor)
                        .setFullVersion(fullVersion)
                        .build(),
                    UserAgentMetadata.BrandVersion.Builder()
                        .setBrand(primaryBrand)
                        .setMajorVersion(uaMajor)
                        .setFullVersion(fullVersion)
                        .build()
                )

                val isWindows = effectiveUa.contains("Windows NT")
                val isMac = effectiveUa.contains("Macintosh")
                val isChromeOs = effectiveUa.contains("CrOS")
                val isLinuxDesktop = effectiveUa.contains("X11; Linux")

                val builder = UserAgentMetadata.Builder()
                    .setBrandVersionList(brands)
                    .setFullVersion(fullVersion)
                    .setModel("")
                    .setWow64(false)

                when {
                    isWindows -> builder
                        .setPlatform("Windows")
                        .setPlatformVersion("15.0.0")
                        .setArchitecture("x86")
                        .setBitness(64)
                        .setMobile(false)
                    isMac -> builder
                        .setPlatform("macOS")
                        .setPlatformVersion("15.3.0")
                        .setArchitecture("arm")
                        .setBitness(64)
                        .setMobile(false)
                    isChromeOs -> builder
                        .setPlatform("Chrome OS")
                        .setPlatformVersion("14541.0.0")
                        .setArchitecture("x86")
                        .setBitness(64)
                        .setMobile(false)
                    isLinuxDesktop -> builder
                        .setPlatform("Linux")
                        .setPlatformVersion("6.8.0")
                        .setArchitecture("x86")
                        .setBitness(64)
                        .setMobile(false)
                    else -> {
                        val osMajor = Build.VERSION.RELEASE
                            ?.substringBefore('.')
                            ?.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
                            ?: "15"
                        builder
                            .setPlatform("Android")
                            .setPlatformVersion("$osMajor.0.0")
                            .setArchitecture("arm")
                            .setBitness(64)
                            .setMobile(effectiveUa.contains("Mobile"))
                    }
                }

                WebSettingsCompat.setUserAgentMetadata(settings, builder.build())
            }
        }
    }
}

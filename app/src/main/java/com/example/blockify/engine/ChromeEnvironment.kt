package com.example.blockify.engine

import android.content.Context
import android.os.Build
import android.webkit.WebSettings
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/**
 * Configures Android WebView to present a clean, Spotify-supported Chrome browser identity:
 * - Uses desktop-class Chrome UAs with matching Client Hints in BOTH portrait (`X11; Linux x86_64`,
 *   identical to Chrome for Android's "Desktop site") and landscape (`Windows NT 10.0; Win64; x64`),
 *   because Spotify Web explicitly rejects `Android` / `Mobile` / `; wv` User-Agents.
 * - Uses the frozen reduced `Linux; Android 10; K` Chrome UA strictly for Google Sign-In OAuth.
 * - Matches the real underlying Chromium major/full version from `WebSettings.getDefaultUserAgent`.
 * - Strips the `X-Requested-With` header and replaces `"Android WebView"` Client Hints.
 */
object ChromeEnvironment {

    private val CHROME_VERSION_REGEX = Regex("""Chrome/(\d+\.\d+\.\d+\.\d+)""")
    private const val FALLBACK_CHROME_VERSION = "138.0.0.0"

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
        fullVersion.substringBefore('.').takeIf { it.all(Char::isDigit) && it.isNotEmpty() } ?: "138"

    fun buildDesktopChromeUa(context: Context): String {
        val major = extractMajorVersion(extractChromiumVersion(context))
        return "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36"
    }

    /**
     * Exact User-Agent Chrome for Android sends when "Desktop site" is enabled.
     * Spotify Web accepts this UA and Client Hints while letting the page fit portrait screens.
     */
    fun buildPortraitChromeUa(context: Context): String {
        val major = extractMajorVersion(extractChromiumVersion(context))
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36"
    }

    /**
     * Frozen Chrome reduced mobile UA (real Chrome on all Android 10–17+ devices sends `Android 10; K`,
     * never `Android 17; K`, putting the actual OS release in `Sec-CH-UA-Platform-Version`).
     */
    fun buildOAuthChromeUa(context: Context): String {
        val major = extractMajorVersion(extractChromiumVersion(context))
        return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Mobile Safari/537.36"
    }

    fun buildSupportedPresets(context: Context): List<AdBlockEngine.UaPreset> {
        val major = extractMajorVersion(extractChromiumVersion(context))
        return listOf(
            AdBlockEngine.UaPreset(
                "Chrome Windows (Desktop)",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36",
                true
            ),
            AdBlockEngine.UaPreset(
                "Chrome Linux (Portrait)",
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36",
                false
            ),
            AdBlockEngine.UaPreset(
                "Chrome macOS (Desktop)",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36",
                true
            ),
            AdBlockEngine.UaPreset(
                "ChromeOS (Portrait)",
                "Mozilla/5.0 (X11; CrOS x86_64 14541.0.0) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36",
                false
            ),
            AdBlockEngine.UaPreset(
                "Edge Windows (Desktop)",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36 Edg/$major.0.0.0",
                true
            )
        )
    }

    fun isUnsupportedSpotifyUa(ua: String): Boolean {
        val clean = ua.trim()
        if (clean.isEmpty()) return false
        return clean.contains("Android", ignoreCase = true) ||
            clean.contains("Mobile", ignoreCase = true) ||
            clean.contains("; wv", ignoreCase = true) ||
            clean.contains("Version/", ignoreCase = true) ||
            clean.contains("iPad", ignoreCase = true) ||
            clean.contains("iPhone", ignoreCase = true)
    }

    fun resolveEffectiveUa(
        context: Context,
        desktopMode: Boolean,
        customUa: String = "",
        isOAuth: Boolean = false
    ): String {
        if (customUa.isNotBlank()) return customUa.trim()
        return when {
            isOAuth -> buildOAuthChromeUa(context)
            desktopMode -> buildDesktopChromeUa(context)
            else -> buildPortraitChromeUa(context)
        }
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

        // Strip X-Requested-With: <packageName> so servers see a regular browser, not an embedded WebView
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            runCatching {
                @Suppress("DEPRECATION")
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
            }
        }

        // Only emit Chrome/Edge Client Hints when using a Chromium-compatible UA
        val isChromeUa = effectiveUa.contains("Chrome/") && !effectiveUa.contains("Firefox/")
        if (isChromeUa && WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) {
            runCatching {
                val realFullVersion = extractChromiumVersion(context)
                val uaMajor = CHROME_VERSION_REGEX.find(effectiveUa)
                    ?.groupValues?.getOrNull(1)
                    ?.substringBefore('.')
                    ?.takeIf { it.isNotBlank() }
                    ?: extractMajorVersion(realFullVersion)
                val realMajor = extractMajorVersion(realFullVersion)
                val fullVersion = if (uaMajor == realMajor) realFullVersion else "$uaMajor.0.0.0"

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
                val isAndroidUa = effectiveUa.contains("Android")

                val builder = UserAgentMetadata.Builder()
                    .setBrandVersionList(brands)
                    .setFullVersion(fullVersion)
                    .setModel("")
                    .setWow64(false)

                when {
                    isOAuth || isAndroidUa -> {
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
                    isWindows -> {
                        builder
                            .setPlatform("Windows")
                            .setPlatformVersion("15.0.0")
                            .setArchitecture("x86")
                            .setBitness(64)
                            .setMobile(false)
                    }
                    isMac -> {
                        builder
                            .setPlatform("macOS")
                            .setPlatformVersion("15.3.0")
                            .setArchitecture("arm")
                            .setBitness(64)
                            .setMobile(false)
                    }
                    isChromeOs -> {
                        builder
                            .setPlatform("Chrome OS")
                            .setPlatformVersion("14541.0.0")
                            .setArchitecture("x86")
                            .setBitness(64)
                            .setMobile(false)
                    }
                    isLinuxDesktop || !desktopMode -> {
                        builder
                            .setPlatform("Linux")
                            .setPlatformVersion("6.8.0")
                            .setArchitecture("x86")
                            .setBitness(64)
                            .setMobile(false)
                    }
                    else -> {
                        builder
                            .setPlatform("Windows")
                            .setPlatformVersion("15.0.0")
                            .setArchitecture("x86")
                            .setBitness(64)
                            .setMobile(false)
                    }
                }

                WebSettingsCompat.setUserAgentMetadata(settings, builder.build())
            }
        }
    }
}

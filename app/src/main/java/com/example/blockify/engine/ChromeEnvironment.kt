package com.example.blockify.engine

import android.content.Context
import android.webkit.WebSettings
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/**
 * Configures Android WebView to present a clean, authentic Chrome browser environment:
 * - Strips the `X-Requested-With` app package header (regular Chrome never sends it).
 * - Replaces `Sec-CH-UA` / `navigator.userAgentData` Client Hints so "Android WebView" never leaks.
 * - Matches the real underlying Chromium major/full version from `WebSettings.getDefaultUserAgent`.
 * - Provides Android 17 Chrome (portrait, without `; wv` or `Mobile` wall trigger) and
 *   Windows Desktop Chrome profiles with consistent Client Hints.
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
     * Regular Android 17 Chrome UA (reduced UA format, no `; wv`, no `Version/4.0`, and no `Mobile`
     * token so Spotify Web serves the playable player instead of the Play Store redirect wall).
     */
    fun buildAndroid17ChromeUa(context: Context): String {
        val major = extractMajorVersion(extractChromiumVersion(context))
        return "Mozilla/5.0 (Linux; Android 17; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Safari/537.36"
    }

    /** Regular Android 17 Chrome mobile UA (no `; wv`, no `Version/4.0`) for Google Sign-In. */
    fun buildAndroid17OAuthUa(context: Context): String {
        val major = extractMajorVersion(extractChromiumVersion(context))
        return "Mozilla/5.0 (Linux; Android 17; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Mobile Safari/537.36"
    }

    fun resolveEffectiveUa(
        context: Context,
        desktopMode: Boolean,
        customUa: String = "",
        isOAuth: Boolean = false
    ): String {
        if (customUa.isNotBlank()) return customUa.trim()
        return when {
            isOAuth -> buildAndroid17OAuthUa(context)
            desktopMode -> buildDesktopChromeUa(context)
            else -> buildAndroid17ChromeUa(context)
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
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
            }
        }

        // Only emit Chrome Client Hints when using a Chrome-compatible UA
        val isChromeUa = effectiveUa.contains("Chrome/") &&
            !effectiveUa.contains("Firefox/") &&
            !effectiveUa.contains("Version/")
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
                        .setBrand("Google Chrome")
                        .setMajorVersion(uaMajor)
                        .setFullVersion(fullVersion)
                        .build()
                )

                val isWindows = effectiveUa.contains("Windows NT")
                val isMac = effectiveUa.contains("Macintosh")
                val isLinuxDesktop = effectiveUa.contains("X11; Linux")

                val builder = UserAgentMetadata.Builder()
                    .setBrandVersionList(brands)
                    .setFullVersion(fullVersion)
                    .setModel("")
                    .setWow64(false)

                when {
                    isWindows || (desktopMode && !isOAuth && !isMac && !isLinuxDesktop) -> {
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
                    isLinuxDesktop -> {
                        builder
                            .setPlatform("Linux")
                            .setPlatformVersion("6.8.0")
                            .setArchitecture("x86")
                            .setBitness(64)
                            .setMobile(false)
                    }
                    else -> {
                        builder
                            .setPlatform("Android")
                            .setPlatformVersion("17.0.0")
                            .setArchitecture("arm")
                            .setBitness(64)
                            .setMobile(isOAuth)
                    }
                }

                WebSettingsCompat.setUserAgentMetadata(settings, builder.build())
            }
        }
    }
}

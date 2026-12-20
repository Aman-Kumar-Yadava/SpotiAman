package com.example.blockify.engine

import com.example.blockify.data.ScriptRunAt
import com.example.blockify.data.UserScript
import org.json.JSONObject
import java.util.UUID

data class ParsedUserScriptHeader(
    val name: String? = null,
    val description: String? = null,
    val matchPattern: String? = null,
    val runAt: ScriptRunAt? = null
)

/**
 * Lightweight local Userscript & UserCSS injection engine for Spotify Web.
 * - Supports standard ==UserScript== headers (@name, @description, @match, @run-at).
 * - Provides GM_addStyle(css) polyfill and live <style> cleanup when CSS scripts are toggled off.
 * - Wraps every script in isolated try/catch blocks so a broken snippet never breaks Spotify Web.
 */
object UserScriptEngine {

    val starterTemplates: List<UserScript> = listOf(
        UserScript(
            id = "tpl_compact_top",
            name = "Compact Header",
            description = "Tightens the top nav bar height and removes extra spacing",
            matchPattern = "*://open.spotify.com/*",
            runAt = ScriptRunAt.DOCUMENT_END,
            isCssOnly = true,
            code = """
                [data-testid="global-nav-bar"] {
                    min-height: 44px !important;
                    padding-top: 2px !important;
                    padding-bottom: 2px !important;
                }
                [data-testid="top-bar-back-button"],
                [data-testid="top-bar-forward-button"] {
                    transform: scale(0.9) !important;
                }
            """.trimIndent()
        ),
        UserScript(
            id = "tpl_oled_black",
            name = "OLED Pure Black",
            description = "Switches Spotify Web surfaces to true #000000 OLED black",
            matchPattern = "*://open.spotify.com/*",
            runAt = ScriptRunAt.DOCUMENT_START,
            isCssOnly = true,
            code = """
                :root {
                    --background-base: #000000 !important;
                    --background-elevated-base: #08080A !important;
                    --background-highlight: #121216 !important;
                }
                html, body, main {
                    background-color: #000000 !important;
                }
            """.trimIndent()
        ),
        UserScript(
            id = "tpl_clean_home",
            name = "Clean Home Feed",
            description = "Hides promo banners, download prompts, and footer clutter",
            matchPattern = "*://open.spotify.com/*",
            runAt = ScriptRunAt.DOCUMENT_IDLE,
            isCssOnly = true,
            code = """
                [data-testid="signup-bar"],
                [data-testid="footer-div"],
                a[href="/download"],
                button[aria-label="Install App"],
                [data-testid="home-ad-banner"] {
                    display: none !important;
                }
            """.trimIndent()
        ),
        UserScript(
            id = "tpl_js_style",
            name = "JS UI Tweaker",
            description = "Starter userscript using GM_addStyle to round album covers",
            matchPattern = "*://open.spotify.com/*",
            runAt = ScriptRunAt.DOCUMENT_IDLE,
            isCssOnly = false,
            code = """
                // ==UserScript==
                // @name         JS UI Tweaker
                // @description  Round album covers & tweak spacing via JS
                // @match        *://open.spotify.com/*
                // @run-at       document-idle
                // ==/UserScript==

                GM_addStyle(`
                    [data-testid="cover-art-image"],
                    [data-testid="now-playing-widget"] img {
                        border-radius: 14px !important;
                    }
                `);
                console.log('[Blockify Userscript] UI Tweaker active');
            """.trimIndent()
        )
    )

    fun newId(): String = "us_" + UUID.randomUUID().toString().replace("-", "").take(10)

    fun parseHeader(rawCode: String): ParsedUserScriptHeader {
        val start = rawCode.indexOf("==UserScript==")
        val end = rawCode.indexOf("==/UserScript==")
        if (start == -1 || end == -1 || end <= start) return ParsedUserScriptHeader()

        var name: String? = null
        var description: String? = null
        val matches = mutableListOf<String>()
        var runAt: ScriptRunAt? = null

        rawCode.substring(start, end).lines().forEach { line ->
            val trimmed = line.trim().removePrefix("//").trim()
            when {
                trimmed.startsWith("@name ") -> name = trimmed.removePrefix("@name ").trim()
                trimmed.startsWith("@description ") -> description = trimmed.removePrefix("@description ").trim()
                trimmed.startsWith("@match ") -> matches.add(trimmed.removePrefix("@match ").trim())
                trimmed.startsWith("@include ") -> matches.add(trimmed.removePrefix("@include ").trim())
                trimmed.startsWith("@run-at ") -> runAt = ScriptRunAt.fromId(trimmed.removePrefix("@run-at ").trim())
            }
        }
        return ParsedUserScriptHeader(
            name = name?.takeIf { it.isNotBlank() },
            description = description?.takeIf { it.isNotBlank() },
            matchPattern = matches.takeIf { it.isNotEmpty() }?.joinToString(", "),
            runAt = runAt
        )
    }

    fun detectCssOnly(code: String, fileName: String? = null): Boolean {
        if (fileName?.endsWith(".css", ignoreCase = true) == true) return true
        if (fileName?.endsWith(".js", ignoreCase = true) == true) return false
        if (code.contains("==UserScript==")) return false
        val trimmed = code.trim()
        val looksLikeJs = trimmed.contains("function") ||
            trimmed.contains("const ") ||
            trimmed.contains("let ") ||
            trimmed.contains("var ") ||
            trimmed.contains("document.") ||
            trimmed.contains("window.") ||
            trimmed.contains("GM_addStyle")
        val looksLikeCss = trimmed.contains("{") && trimmed.contains(":") && trimmed.contains("}") && !looksLikeJs
        return looksLikeCss
    }

    fun matchesUrl(patternList: String, url: String): Boolean {
        val target = url.lowercase()
        val patterns = patternList.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (patterns.isEmpty()) return true
        return patterns.any { pattern ->
            val p = pattern.lowercase()
            if (p == "*" || p == "*://*/*" || p == "<all_urls>") return@any true
            val regexStr = Regex.escape(p)
                .replace("\\*", ".*")
            try {
                Regex("^$regexStr$").matches(target)
            } catch (_: Exception) {
                target.contains(p.replace("*", ""))
            }
        }
    }

    /**
     * Generates a single self-contained JS payload that:
     * 1. Exposes GM_addStyle(css) + clean style registry.
     * 2. Removes <style> elements belonging to disabled/deleted CSS scripts.
     * 3. Applies enabled CSS scripts live (updating textContent only if changed).
     * 4. Executes enabled JS scripts once per (id + updatedAtMs + code hash) per document load.
     */
    fun buildInjectionJs(
        scripts: List<UserScript>,
        url: String,
        runAtFilter: ScriptRunAt? = null
    ): String {
        val sb = StringBuilder()
        sb.append(
            """
            (function() {
                window.__blockifyRanScripts = window.__blockifyRanScripts || {};
                window.__blockifyCssIds = window.__blockifyCssIds || {};
                if (typeof window.GM_addStyle !== 'function') {
                    window.GM_addStyle = function(css) {
                        var s = document.createElement('style');
                        s.textContent = css;
                        (document.head || document.documentElement).appendChild(s);
                        return s;
                    };
                }
            """.trimIndent()
        ).append("\n")

        // Collect IDs of active CSS scripts for cleanup
        val activeCssIds = scripts
            .filter { it.isEnabled && it.isCssOnly && matchesUrl(it.matchPattern, url) }
            .map { "blockify-us-${safeDomId(it.id)}" }
            .toSet()

        // Remove any previously injected CSS style tags whose script was disabled or deleted
        sb.append(
            """
                var activeCss = ${JSONObject.quote(activeCssIds.joinToString(","))}.split(',').filter(Boolean);
                var existingStyles = document.querySelectorAll('style[data-blockify-userscript="true"]');
                for (var si = 0; si < existingStyles.length; si++) {
                    var el = existingStyles[si];
                    if (activeCss.indexOf(el.id) === -1) el.remove();
                }
            """.trimIndent()
        ).append("\n")

        scripts.forEach { script ->
            if (!script.isEnabled) return@forEach
            if (!matchesUrl(script.matchPattern, url)) return@forEach
            if (runAtFilter != null && script.runAt != runAtFilter) return@forEach
            val code = script.code.trim()
            if (code.isEmpty()) return@forEach

            if (script.isCssOnly) {
                val domId = "blockify-us-${safeDomId(script.id)}"
                val quotedCss = JSONObject.quote(code)
                sb.append(
                    """
                    try {
                        var cssEl = document.getElementById('$domId');
                        if (!cssEl) {
                            cssEl = document.createElement('style');
                            cssEl.id = '$domId';
                            cssEl.setAttribute('data-blockify-userscript', 'true');
                            (document.head || document.documentElement).appendChild(cssEl);
                        }
                        var nextCss = $quotedCss;
                        if (cssEl.textContent !== nextCss) cssEl.textContent = nextCss;
                    } catch (e) { console.error('[Blockify CSS Error: ${safeLabel(script.name)}]', e); }
                    """.trimIndent()
                ).append("\n")
            } else {
                val versionKey = "${safeDomId(script.id)}_${script.updatedAtMs}_${code.hashCode()}"
                val quotedCode = JSONObject.quote(code)
                val safeName = safeLabel(script.name)
                sb.append(
                    """
                    try {
                        if (!window.__blockifyRanScripts['$versionKey']) {
                            window.__blockifyRanScripts['$versionKey'] = true;
                            (new Function('GM_addStyle', $quotedCode))(window.GM_addStyle);
                        }
                    } catch (e) { console.error('[Blockify JS Error: $safeName]', e); }
                    """.trimIndent()
                ).append("\n")
            }
        }

        sb.append("})();")
        return sb.toString()
    }

    private fun safeDomId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "script" }

    private fun safeLabel(raw: String): String =
        raw.replace("'", "").replace("\n", " ").take(40)
}

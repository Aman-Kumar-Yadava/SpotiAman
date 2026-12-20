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
        val matchingScripts = scripts.filter { script ->
            script.isEnabled &&
                matchesUrl(script.matchPattern, url) &&
                (runAtFilter == null || script.runAt == runAtFilter) &&
                script.code.isNotBlank()
        }
        val activeCssIds = scripts
            .filter { it.isEnabled && it.isCssOnly && matchesUrl(it.matchPattern, url) }
            .map { safeDomId(it.id) }
            .toSet()

        // If no scripts match and we only need cleanup (which is a no-op if registry doesn't exist),
        // emit nothing at all on initial page loads to avoid leaving any JS footprint.
        val cleanupOnly = matchingScripts.isEmpty()

        val sb = StringBuilder()
        sb.append(
            if (cleanupOnly) {
                """
                (function() {
                    var KEY = Symbol.for('__ms_us');
                    var reg = document[KEY];
                    if (!reg) return;
                """.trimIndent()
            } else {
                """
                (function() {
                    var KEY = Symbol.for('__ms_us');
                    var reg = document[KEY];
                    if (!reg) {
                        reg = { ran: Object.create(null), sheets: Object.create(null), els: Object.create(null) };
                        Object.defineProperty(document, KEY, {
                            value: reg,
                            enumerable: false,
                            configurable: false,
                            writable: false
                        });
                    }
                    function localAddStyle(css) {
                        try {
                            if (typeof CSSStyleSheet === 'function' && document.adoptedStyleSheets) {
                                var s = new CSSStyleSheet();
                                s.replaceSync(css);
                                document.adoptedStyleSheets = document.adoptedStyleSheets.concat([s]);
                                return s;
                            }
                        } catch (e) {}
                        var el = document.createElement('style');
                        el.textContent = css;
                        (document.head || document.documentElement).appendChild(el);
                        return el;
                    }
                """.trimIndent()
            }
        ).append("\n")

        // Remove stylesheets belonging to disabled or deleted CSS scripts
        sb.append(
            """
                var activeCss = ${JSONObject.quote(activeCssIds.joinToString(","))}.split(',').filter(Boolean);
                var activeMap = Object.create(null);
                for (var ai = 0; ai < activeCss.length; ai++) activeMap[activeCss[ai]] = true;
                for (var sk in reg.sheets) {
                    if (!activeMap[sk]) {
                        var oldSheet = reg.sheets[sk];
                        try {
                            document.adoptedStyleSheets = document.adoptedStyleSheets.filter(function(x) { return x !== oldSheet; });
                        } catch (e) {}
                        delete reg.sheets[sk];
                    }
                }
                for (var ek in reg.els) {
                    if (!activeMap[ek]) {
                        var oldEl = reg.els[ek];
                        if (oldEl && oldEl.parentNode) oldEl.parentNode.removeChild(oldEl);
                        delete reg.els[ek];
                    }
                }
            """.trimIndent()
        ).append("\n")

        matchingScripts.forEach { script ->
            val code = script.code.trim()
            val sid = safeDomId(script.id)
            if (script.isCssOnly) {
                val quotedCss = JSONObject.quote(code)
                sb.append(
                    """
                    try {
                        var nextCss = $quotedCss;
                        if (typeof CSSStyleSheet === 'function' && document.adoptedStyleSheets) {
                            var sh = reg.sheets['$sid'];
                            if (!sh) {
                                sh = new CSSStyleSheet();
                                sh.replaceSync(nextCss);
                                reg.sheets['$sid'] = sh;
                                document.adoptedStyleSheets = document.adoptedStyleSheets.concat([sh]);
                            } else if (sh.__lastCss !== nextCss) {
                                sh.replaceSync(nextCss);
                            }
                            sh.__lastCss = nextCss;
                        } else {
                            var se = reg.els['$sid'];
                            if (!se) {
                                se = document.createElement('style');
                                (document.head || document.documentElement).appendChild(se);
                                reg.els['$sid'] = se;
                            }
                            if (se.textContent !== nextCss) se.textContent = nextCss;
                        }
                    } catch (e) {}
                    """.trimIndent()
                ).append("\n")
            } else {
                val versionKey = "${sid}_${script.updatedAtMs}_${code.hashCode()}"
                val quotedCode = JSONObject.quote(code)
                sb.append(
                    """
                    try {
                        if (!reg.ran['$versionKey']) {
                            reg.ran['$versionKey'] = true;
                            (new Function('GM_addStyle', $quotedCode))(localAddStyle);
                        }
                    } catch (e) {}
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

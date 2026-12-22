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

data class ScriptInjectionPayload(
    val scriptId: String,
    val scriptName: String,
    val isCss: Boolean,
    val js: String
)

/**
 * Local Userscript & UserCSS injection engine for Spotify Web.
 * - Supports standard ==UserScript== headers (@name, @description, @match, @include, @run-at;
 *   spaces or tabs).
 * - Executes JS directly via WebView evaluateJavascript() inline wrapper (bypasses Spotify Web's
 *   strict CSP 'unsafe-eval' restriction that broke new Function()).
 * - Isolates each JS userscript into its own payload so a syntax or runtime error in one script
 *   never prevents other scripts or CSS rules from running.
 * - Injects CSS via dedicated <style data-spotiaman-us="..."> elements kept at the end of <head>
 *   for reliable cascade priority across all Android WebView versions (API 26–36).
 * - Tracks GM_addStyle / GM.addStyle elements per script ID so disabling, editing, or deleting a
 *   JS or CSS script cleanly removes its old styles immediately without requiring a reload.
 */
object UserScriptEngine {

    private val HEADER_LINE_REGEX = Regex("""^@([a-zA-Z-]+)\s+(.+)$""")
    private val JS_KEYWORD_REGEX = Regex("""\b(function|const|let|var|return|if|for|while|class|async|await)\b|document\.|window\.|GM_addStyle|GM\.|=>""")
    private val BLOCK_COMMENT_REGEX = Regex("""/\*[\s\S]*?\*/""")
    private val LINE_COMMENT_REGEX = Regex("""(?m)^\s*//.*$""")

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
            val match = HEADER_LINE_REGEX.matchEntire(trimmed) ?: return@forEach
            val key = match.groupValues[1].lowercase()
            val value = match.groupValues[2].trim()
            when (key) {
                "name" -> if (value.isNotBlank()) name = value
                "description" -> if (value.isNotBlank()) description = value
                "match", "include" -> if (value.isNotBlank()) matches.add(value)
                "run-at" -> runAt = ScriptRunAt.fromId(value)
            }
        }
        return ParsedUserScriptHeader(
            name = name,
            description = description,
            matchPattern = matches.takeIf { it.isNotEmpty() }?.joinToString(", "),
            runAt = runAt
        )
    }

    fun detectCssOnly(code: String, fileName: String? = null): Boolean {
        val lowerName = fileName?.lowercase().orEmpty()
        if (lowerName.endsWith(".css") || lowerName.endsWith(".styl")) return true
        if (lowerName.endsWith(".js") || lowerName.endsWith(".mjs")) return false
        if (code.contains("==UserScript==")) return false

        val stripped = code
            .replace(BLOCK_COMMENT_REGEX, " ")
            .replace(LINE_COMMENT_REGEX, " ")
            .trim()
        val looksLikeJs = JS_KEYWORD_REGEX.containsMatchIn(stripped)
        val looksLikeCss = stripped.contains("{") && stripped.contains(":") && stripped.contains("}") && !looksLikeJs
        return looksLikeCss
    }

    fun matchesUrl(patternList: String, url: String): Boolean {
        val rawTarget = url.trim().lowercase()
        if (rawTarget.isEmpty()) return false
        // Normalize bare origin (e.g. https://open.spotify.com) so *://open.spotify.com/* matches
        val normalizedTarget = if (Regex("""^https?://[^/?#]+$""").matches(rawTarget)) "$rawTarget/" else rawTarget
        val targetHost = normalizedTarget
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')

        val patterns = patternList.split(',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (patterns.isEmpty()) return true

        return patterns.any { pattern ->
            val p = pattern.lowercase()
            if (p == "*" || p == "*://*/*" || p == "<all_urls>" || p == "http://*/*" || p == "https://*/*") {
                return@any true
            }
            // Greasemonkey / Tampermonkey regex @include /.../
            if (p.length > 2 && p.startsWith("/") && p.endsWith("/")) {
                return@any try {
                    Regex(pattern.substring(1, pattern.length - 1), RegexOption.IGNORE_CASE)
                        .containsMatchIn(normalizedTarget)
                } catch (_: Exception) {
                    false
                }
            }
            // Bare hostname convenience (e.g. "open.spotify.com" or "spotify.com")
            if (!p.contains("://") && !p.contains('*') && !p.contains('/')) {
                return@any targetHost == p || targetHost.endsWith(".$p")
            }
            val regexBody = buildString {
                var i = 0
                while (i < p.length) {
                    if (p.startsWith("://*.", i)) {
                        append("://(?:[^/]+\\.)?")
                        i += 5
                    } else if (p[i] == '*') {
                        append(".*")
                        i++
                    } else {
                        append(Regex.escape(p[i].toString()))
                        i++
                    }
                }
            }
            try {
                Regex("^$regexBody$").matches(normalizedTarget) ||
                    Regex("^$regexBody$").matches(rawTarget)
            } catch (_: Exception) {
                normalizedTarget.contains(p.replace("*", ""))
            }
        }
    }

    /**
     * Generates a list of isolated payloads:
     * 1. First payload initializes the registry, removes disabled/deleted CSS & JS GM_addStyle
     *    elements (and clears ran state for disabled scripts so re-enabling re-runs them), and
     *    injects/updates all enabled CSS scripts as <style data-spotiaman-us="..."> elements at
     *    the end of <head> (so Custom CSS always overrides Spotify's SPA styles).
     * 2. Each matching enabled JS userscript gets its own isolated payload executed directly via
     *    evaluateJavascript() — completely bypassing Spotify Web's CSP 'unsafe-eval' restriction.
     */
    fun buildInjectionPayloads(
        scripts: List<UserScript>,
        url: String,
        runAtFilter: ScriptRunAt? = null
    ): List<ScriptInjectionPayload> {
        val matchingCss = scripts.filter { script ->
            script.isEnabled &&
                script.isCssOnly &&
                matchesUrl(script.matchPattern, url) &&
                (runAtFilter == null || script.runAt == runAtFilter) &&
                script.code.isNotBlank()
        }
        val matchingJs = scripts.filter { script ->
            script.isEnabled &&
                !script.isCssOnly &&
                matchesUrl(script.matchPattern, url) &&
                (runAtFilter == null || script.runAt == runAtFilter) &&
                script.code.isNotBlank()
        }
        val activeCssIds = scripts
            .filter { it.isEnabled && it.isCssOnly && matchesUrl(it.matchPattern, url) }
            .map { safeDomId(it.id) }
        val activeJsIds = scripts
            .filter { it.isEnabled && !it.isCssOnly && matchesUrl(it.matchPattern, url) }
            .map { safeDomId(it.id) }

        val payloads = mutableListOf<ScriptInjectionPayload>()
        val cleanupOnly = matchingCss.isEmpty() && matchingJs.isEmpty()

        val cssSb = StringBuilder()
        cssSb.append(
            if (cleanupOnly) {
                """
                (function() {
                    var KEY = Symbol.for('__ms_us');
                    var reg = document[KEY];
                    if (!reg) return 'OK';
                """.trimIndent()
            } else {
                """
                (function() {
                    var KEY = Symbol.for('__ms_us');
                    var reg = document[KEY];
                    if (!reg) {
                        reg = {
                            ran: Object.create(null),
                            cssEls: Object.create(null),
                            jsEls: Object.create(null),
                            sheets: Object.create(null),
                            els: Object.create(null)
                        };
                        Object.defineProperty(document, KEY, {
                            value: reg,
                            enumerable: false,
                            configurable: false,
                            writable: false
                        });
                    }
                    if (!reg.cssEls) reg.cssEls = Object.create(null);
                    if (!reg.jsEls) reg.jsEls = Object.create(null);
                    if (!reg.ran) reg.ran = Object.create(null);
                    function getMount() {
                        return document.head || document.documentElement;
                    }
                """.trimIndent()
            }
        ).append("\n")

        // Cleanup legacy adoptedStyleSheets & old elements from previous engine version
        cssSb.append(
            """
                var activeCss = ${JSONObject.quote(activeCssIds.joinToString(","))}.split(',').filter(Boolean);
                var activeCssMap = Object.create(null);
                for (var ai = 0; ai < activeCss.length; ai++) activeCssMap[activeCss[ai]] = true;

                var activeJs = ${JSONObject.quote(activeJsIds.joinToString(","))}.split(',').filter(Boolean);
                var activeJsMap = Object.create(null);
                for (var aj = 0; aj < activeJs.length; aj++) activeJsMap[activeJs[aj]] = true;

                if (reg.sheets) {
                    for (var sk in reg.sheets) {
                        var oldSheet = reg.sheets[sk];
                        try {
                            if (document.adoptedStyleSheets) {
                                document.adoptedStyleSheets = document.adoptedStyleSheets.filter(function(x) { return x !== oldSheet; });
                            }
                        } catch (e) {}
                        delete reg.sheets[sk];
                    }
                }
                if (reg.els) {
                    for (var ek in reg.els) {
                        var oldEl = reg.els[ek];
                        if (oldEl && oldEl.parentNode) oldEl.parentNode.removeChild(oldEl);
                        delete reg.els[ek];
                    }
                }
                if (reg.cssEls) {
                    for (var ck in reg.cssEls) {
                        if (!activeCssMap[ck]) {
                            var cel = reg.cssEls[ck];
                            if (cel && cel.parentNode) cel.parentNode.removeChild(cel);
                            delete reg.cssEls[ck];
                        }
                    }
                }
                if (reg.jsEls) {
                    for (var jk in reg.jsEls) {
                        if (!activeJsMap[jk]) {
                            var arr = reg.jsEls[jk];
                            if (arr) {
                                for (var ji = 0; ji < arr.length; ji++) {
                                    if (arr[ji] && arr[ji].parentNode) arr[ji].parentNode.removeChild(arr[ji]);
                                }
                            }
                            delete reg.jsEls[jk];
                        }
                    }
                }
                if (reg.ran) {
                    for (var rk in reg.ran) {
                        if (!activeJsMap[rk]) {
                            delete reg.ran[rk];
                        }
                    }
                }
            """.trimIndent()
        ).append("\n")

        // Apply/refresh enabled CSS scripts at the end of <head> for guaranteed cascade priority
        matchingCss.forEach { script ->
            val sid = safeDomId(script.id)
            val quotedCss = JSONObject.quote(script.code.trim())
            cssSb.append(
                """
                try {
                    var mount = getMount();
                    if (mount) {
                        var nextCss = $quotedCss;
                        var el = reg.cssEls['$sid'];
                        if (!el) {
                            el = document.createElement('style');
                            el.setAttribute('type', 'text/css');
                            el.setAttribute('data-spotiaman-us', '$sid');
                            reg.cssEls['$sid'] = el;
                        }
                        if (el.textContent !== nextCss) el.textContent = nextCss;
                        if (el.parentNode !== mount || el !== mount.lastElementChild) {
                            mount.appendChild(el);
                        }
                    }
                } catch (e) {
                    return 'ERR:' + (e && e.message ? e.message : String(e));
                }
                """.trimIndent()
            ).append("\n")
        }

        cssSb.append("return 'OK'; })();")
        payloads.add(
            ScriptInjectionPayload(
                scriptId = "__css_sync__",
                scriptName = "Custom CSS",
                isCss = true,
                js = cssSb.toString()
            )
        )

        // Emit one isolated CSP-safe inline wrapper per enabled matching JS userscript
        matchingJs.forEach { script ->
            val sid = safeDomId(script.id)
            val code = script.code.trim()
            val versionKey = "${script.updatedAtMs}_${code.hashCode()}"
            val infoJson = JSONObject()
                .put(
                    "script",
                    JSONObject()
                        .put("name", script.name)
                        .put("description", script.description)
                        .put("match", script.matchPattern)
                        .put("version", "1.0")
                )
                .put("scriptHandler", "SpotiAman")
                .put("version", "1.0")
                .toString()

            val jsPayload = """
                (function() {
                    var KEY = Symbol.for('__ms_us');
                    var reg = document[KEY];
                    if (!reg) {
                        reg = {
                            ran: Object.create(null),
                            cssEls: Object.create(null),
                            jsEls: Object.create(null),
                            sheets: Object.create(null),
                            els: Object.create(null)
                        };
                        Object.defineProperty(document, KEY, {
                            value: reg,
                            enumerable: false,
                            configurable: false,
                            writable: false
                        });
                    }
                    if (!reg.jsEls) reg.jsEls = Object.create(null);
                    if (!reg.ran) reg.ran = Object.create(null);

                    var sid = '$sid';
                    var vKey = '$versionKey';
                    if (reg.ran[sid] === vKey) return 'SKIP';

                    // Clean up previous version's GM_addStyle elements before re-running
                    var prev = reg.jsEls[sid];
                    if (prev) {
                        for (var i = 0; i < prev.length; i++) {
                            if (prev[i] && prev[i].parentNode) prev[i].parentNode.removeChild(prev[i]);
                        }
                    }
                    reg.jsEls[sid] = [];
                    reg.ran[sid] = vKey;

                    function saAddStyle(css) {
                        var el = document.createElement('style');
                        el.setAttribute('type', 'text/css');
                        el.setAttribute('data-spotiaman-us-js', sid);
                        el.textContent = String(css == null ? '' : css);
                        var mount = document.head || document.documentElement;
                        if (mount) mount.appendChild(el);
                        reg.jsEls[sid].push(el);
                        return el;
                    }
                    var prefix = '__sa_gm_' + sid + '_';
                    function saGet(k, def) {
                        try {
                            var raw = localStorage.getItem(prefix + k);
                            return raw === null ? def : JSON.parse(raw);
                        } catch (e) { return def; }
                    }
                    function saSet(k, v) {
                        try { localStorage.setItem(prefix + k, JSON.stringify(v)); } catch (e) {}
                    }
                    function saDel(k) {
                        try { localStorage.removeItem(prefix + k); } catch (e) {}
                    }
                    function saList() {
                        var out = [];
                        try {
                            for (var li = 0; li < localStorage.length; li++) {
                                var lk = localStorage.key(li);
                                if (lk && lk.indexOf(prefix) === 0) out.push(lk.slice(prefix.length));
                            }
                        } catch (e) {}
                        return out;
                    }
                    var saInfo = $infoJson;
                    var saGM = {
                        info: saInfo,
                        addStyle: function(css) { return Promise.resolve(saAddStyle(css)); },
                        getValue: function(k, d) { return Promise.resolve(saGet(k, d)); },
                        setValue: function(k, v) { saSet(k, v); return Promise.resolve(); },
                        deleteValue: function(k) { saDel(k); return Promise.resolve(); },
                        listValues: function() { return Promise.resolve(saList()); }
                    };
                    var saLog = function() {
                        try { console.log.apply(console, ['[SpotiAman:' + saInfo.script.name + ']'].concat([].slice.call(arguments))); } catch (e) {}
                    };

                    try {
                        (function(GM_addStyle, GM_getValue, GM_setValue, GM_deleteValue, GM_listValues, GM_info, GM_log, GM, unsafeWindow) {
$code
                        })(saAddStyle, saGet, saSet, saDel, saList, saInfo, saLog, saGM, window);
                        return 'OK';
                    } catch (e) {
                        return 'ERR:' + (e && e.message ? e.message : String(e));
                    }
                })();
            """.trimIndent()

            payloads.add(
                ScriptInjectionPayload(
                    scriptId = script.id,
                    scriptName = script.name,
                    isCss = false,
                    js = jsPayload
                )
            )
        }

        return payloads
    }

    /**
     * Lightweight cascade helper that moves existing Custom CSS & GM_addStyle <style> tags to the
     * bottom of <head> after Spotify SPA updates or theme toggles.
     */
    fun buildReassertCssJs(): String = """
        (function() {
            var reg = document[Symbol.for('__ms_us')];
            var mount = document.head || document.documentElement;
            if (!reg || !mount) return;
            if (reg.cssEls) {
                for (var ck in reg.cssEls) {
                    var el = reg.cssEls[ck];
                    if (el) mount.appendChild(el);
                }
            }
            if (reg.jsEls) {
                for (var jk in reg.jsEls) {
                    var arr = reg.jsEls[jk];
                    if (arr) {
                        for (var i = 0; i < arr.length; i++) {
                            if (arr[i]) mount.appendChild(arr[i]);
                        }
                    }
                }
            }
        })();
    """.trimIndent()

    private fun safeDomId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "script" }
}

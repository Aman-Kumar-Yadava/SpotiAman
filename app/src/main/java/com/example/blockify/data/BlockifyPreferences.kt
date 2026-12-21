package com.example.blockify.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.blockifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "blockify_prefs")

data class StoredSettings(
    val allSitesEnabled: Boolean = true,
    val spotifyEnabled: Boolean = true,
    val desktopMode: Boolean = true,
    val autoOrientationMode: Boolean = true,
    val reloadOnOrientationChange: Boolean = true,
    val customDesktopUa: String = "",
    val customMobileUa: String = "",
    val customUaHistory: List<CustomUaHistoryItem> = emptyList(),
    val lastVisitedUrl: String = BlockifyUiState.DEFAULT_SPOTIFY_URL,
    val autoMuteAds: Boolean = true,
    val cosmeticBlocking: Boolean = true,
    val elegantUi: Boolean = true,
    val showShieldOrb: Boolean = true,
    val activeCloakId: String = "blockify",
    val pendingCloakId: String? = null,
    val cloakedAppPackage: String = "",
    val cloakedAppLabel: String = "",
    val pendingCloakedAppPackage: String? = null,
    val pendingCloakedAppLabel: String? = null,
    val selectedThemeId: String = AppThemeId.PIXEL.id,
    val enabledRulesets: Set<String> = BlockifyUiState.DEFAULT_RULESET_IDS,
    val exceptions: Set<String> = emptySet(),
    val userScripts: List<UserScript> = emptyList(),
    val spotifyRemovedCount: Int = 0,
    val totalBlockedCount: Int = 0,
    val hostnameStats: Map<String, Int> = emptyMap(),
    val showUpdateNotice: Boolean = true,
    val userRating: Int = 0
)

class BlockifyPreferences(private val context: Context) {

    private object Keys {
        val ALL_SITES = booleanPreferencesKey("all_sites_enabled")
        val SPOTIFY_ENABLED = booleanPreferencesKey("spotify_enabled")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val AUTO_ORIENTATION_MODE = booleanPreferencesKey("auto_orientation_mode")
        val RELOAD_ON_ORIENTATION_CHANGE = booleanPreferencesKey("reload_on_orientation_change")
        val CUSTOM_DESKTOP_UA = stringPreferencesKey("custom_desktop_ua")
        val CUSTOM_MOBILE_UA = stringPreferencesKey("custom_mobile_ua")
        val CUSTOM_UA_HISTORY_JSON = stringPreferencesKey("custom_ua_history_json")
        val LAST_VISITED_URL = stringPreferencesKey("last_visited_url")
        val AUTO_MUTE_ADS = booleanPreferencesKey("auto_mute_ads")
        val COSMETIC_BLOCKING = booleanPreferencesKey("cosmetic_blocking")
        val ELEGANT_UI = booleanPreferencesKey("elegant_ui")
        val SHOW_SHIELD_ORB = booleanPreferencesKey("show_shield_orb")
        val ACTIVE_CLOAK_ID = stringPreferencesKey("active_cloak_id")
        val PENDING_CLOAK_ID = stringPreferencesKey("pending_cloak_id")
        val CLOAKED_APP_PKG = stringPreferencesKey("cloaked_app_pkg")
        val CLOAKED_APP_LABEL = stringPreferencesKey("cloaked_app_label")
        val PENDING_CLOAKED_APP_PKG = stringPreferencesKey("pending_cloaked_app_pkg")
        val PENDING_CLOAKED_APP_LABEL = stringPreferencesKey("pending_cloaked_app_label")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val ENABLED_RULESETS = stringSetPreferencesKey("enabled_rulesets")
        val EXCEPTIONS = stringSetPreferencesKey("exceptions")
        val USER_SCRIPTS_JSON = stringPreferencesKey("user_scripts_json")
        val SPOTIFY_REMOVED_COUNT = intPreferencesKey("spotify_removed_count")
        val TOTAL_BLOCKED_COUNT = intPreferencesKey("total_blocked_count")
        val HOSTNAME_STATS_JSON = stringPreferencesKey("hostname_stats_json")
        val SHOW_UPDATE_NOTICE = booleanPreferencesKey("show_update_notice")
        val USER_RATING = intPreferencesKey("user_rating")
    }

    val settingsFlow: Flow<StoredSettings> = context.blockifyDataStore.data.map { prefs ->
        StoredSettings(
            allSitesEnabled = prefs[Keys.ALL_SITES] ?: true,
            spotifyEnabled = prefs[Keys.SPOTIFY_ENABLED] ?: true,
            desktopMode = prefs[Keys.DESKTOP_MODE] ?: true,
            autoOrientationMode = prefs[Keys.AUTO_ORIENTATION_MODE] ?: true,
            reloadOnOrientationChange = prefs[Keys.RELOAD_ON_ORIENTATION_CHANGE] ?: true,
            customDesktopUa = prefs[Keys.CUSTOM_DESKTOP_UA] ?: "",
            customMobileUa = prefs[Keys.CUSTOM_MOBILE_UA] ?: "",
            customUaHistory = decodeUaHistory(prefs[Keys.CUSTOM_UA_HISTORY_JSON]),
            lastVisitedUrl = prefs[Keys.LAST_VISITED_URL]?.takeIf { it.startsWith("https://") }
                ?: BlockifyUiState.DEFAULT_SPOTIFY_URL,
            autoMuteAds = prefs[Keys.AUTO_MUTE_ADS] ?: true,
            cosmeticBlocking = prefs[Keys.COSMETIC_BLOCKING] ?: true,
            elegantUi = prefs[Keys.ELEGANT_UI] ?: true,
            showShieldOrb = prefs[Keys.SHOW_SHIELD_ORB] ?: true,
            activeCloakId = prefs[Keys.ACTIVE_CLOAK_ID] ?: "blockify",
            pendingCloakId = prefs[Keys.PENDING_CLOAK_ID]?.ifBlank { null },
            cloakedAppPackage = prefs[Keys.CLOAKED_APP_PKG] ?: "",
            cloakedAppLabel = prefs[Keys.CLOAKED_APP_LABEL] ?: "",
            pendingCloakedAppPackage = prefs[Keys.PENDING_CLOAKED_APP_PKG]?.ifBlank { null },
            pendingCloakedAppLabel = prefs[Keys.PENDING_CLOAKED_APP_LABEL]?.ifBlank { null },
            selectedThemeId = prefs[Keys.SELECTED_THEME] ?: AppThemeId.PIXEL.id,
            enabledRulesets = prefs[Keys.ENABLED_RULESETS] ?: BlockifyUiState.DEFAULT_RULESET_IDS,
            exceptions = prefs[Keys.EXCEPTIONS] ?: emptySet(),
            userScripts = decodeUserScripts(prefs[Keys.USER_SCRIPTS_JSON]),
            spotifyRemovedCount = prefs[Keys.SPOTIFY_REMOVED_COUNT] ?: 0,
            totalBlockedCount = prefs[Keys.TOTAL_BLOCKED_COUNT] ?: 0,
            hostnameStats = decodeStatsMap(prefs[Keys.HOSTNAME_STATS_JSON]),
            showUpdateNotice = prefs[Keys.SHOW_UPDATE_NOTICE] ?: true,
            userRating = prefs[Keys.USER_RATING] ?: 0
        )
    }

    suspend fun setAllSitesEnabled(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.ALL_SITES] = enabled }
    }

    suspend fun setSpotifyEnabled(enabled: Boolean) {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.SPOTIFY_ENABLED] = enabled
            val current = (prefs[Keys.EXCEPTIONS] ?: emptySet()).toMutableSet()
            if (enabled) {
                current.remove("open.spotify.com")
            } else {
                current.add("open.spotify.com")
            }
            prefs[Keys.EXCEPTIONS] = current
        }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.DESKTOP_MODE] = enabled }
    }

    suspend fun setAutoOrientationMode(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.AUTO_ORIENTATION_MODE] = enabled }
    }

    suspend fun setReloadOnOrientationChange(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.RELOAD_ON_ORIENTATION_CHANGE] = enabled }
    }

    suspend fun setCustomUserAgents(desktopUa: String, mobileUa: String) {
        val cleanDesktop = desktopUa.trim()
        val cleanMobile = mobileUa.trim()
        val now = System.currentTimeMillis()
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_DESKTOP_UA] = cleanDesktop
            prefs[Keys.CUSTOM_MOBILE_UA] = cleanMobile

            val history = decodeUaHistory(prefs[Keys.CUSTOM_UA_HISTORY_JSON]).toMutableList()
            if (cleanDesktop.isNotEmpty()) {
                history.removeAll { it.userAgent == cleanDesktop && it.isDesktop }
                history.add(0, CustomUaHistoryItem(cleanDesktop, isDesktop = true, savedAtMs = now))
            }
            if (cleanMobile.isNotEmpty()) {
                history.removeAll { it.userAgent == cleanMobile && !it.isDesktop }
                history.add(0, CustomUaHistoryItem(cleanMobile, isDesktop = false, savedAtMs = now))
            }
            prefs[Keys.CUSTOM_UA_HISTORY_JSON] = encodeUaHistory(history.take(15))
        }
    }

    suspend fun removeUaHistoryItem(userAgent: String, isDesktop: Boolean) {
        context.blockifyDataStore.edit { prefs ->
            val updated = decodeUaHistory(prefs[Keys.CUSTOM_UA_HISTORY_JSON])
                .filterNot { it.userAgent == userAgent && it.isDesktop == isDesktop }
            prefs[Keys.CUSTOM_UA_HISTORY_JSON] = encodeUaHistory(updated)
        }
    }

    suspend fun clearUaHistory() {
        context.blockifyDataStore.edit { it.remove(Keys.CUSTOM_UA_HISTORY_JSON) }
    }

    suspend fun setLastVisitedUrl(url: String) {
        if (!url.startsWith("https://open.spotify.com")) return
        context.blockifyDataStore.edit { it[Keys.LAST_VISITED_URL] = url }
    }

    suspend fun setAutoMuteAds(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.AUTO_MUTE_ADS] = enabled }
    }

    suspend fun setCosmeticBlocking(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.COSMETIC_BLOCKING] = enabled }
    }

    suspend fun setElegantUi(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.ELEGANT_UI] = enabled }
    }

    suspend fun setShowShieldOrb(visible: Boolean) {
        context.blockifyDataStore.edit { it[Keys.SHOW_SHIELD_ORB] = visible }
    }

    suspend fun toggleShowShieldOrb(): Boolean {
        val updated = context.blockifyDataStore.edit { prefs ->
            val current = prefs[Keys.SHOW_SHIELD_ORB] ?: true
            prefs[Keys.SHOW_SHIELD_ORB] = !current
        }
        return updated[Keys.SHOW_SHIELD_ORB] ?: true
    }

    suspend fun setActiveCloakId(cloakId: String) {
        context.blockifyDataStore.edit { it[Keys.ACTIVE_CLOAK_ID] = cloakId }
    }

    suspend fun setPendingCloakAlias(cloakId: String) {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.PENDING_CLOAK_ID] = cloakId
            prefs.remove(Keys.PENDING_CLOAKED_APP_PKG)
            prefs.remove(Keys.PENDING_CLOAKED_APP_LABEL)
        }
    }

    suspend fun setPendingCopiedApp(packageName: String, label: String) {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.PENDING_CLOAKED_APP_PKG] = packageName
            prefs[Keys.PENDING_CLOAKED_APP_LABEL] = label
            prefs.remove(Keys.PENDING_CLOAK_ID)
        }
    }

    suspend fun commitPendingCloak(
        activeCloakId: String,
        copiedPackage: String,
        copiedLabel: String
    ) {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CLOAK_ID] = activeCloakId
            prefs[Keys.CLOAKED_APP_PKG] = copiedPackage
            prefs[Keys.CLOAKED_APP_LABEL] = copiedLabel
            prefs.remove(Keys.PENDING_CLOAK_ID)
            prefs.remove(Keys.PENDING_CLOAKED_APP_PKG)
            prefs.remove(Keys.PENDING_CLOAKED_APP_LABEL)
        }
    }

    suspend fun clearCloakToDefault() {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.PENDING_CLOAK_ID] = "blockify"
            prefs[Keys.PENDING_CLOAKED_APP_PKG] = ""
            prefs[Keys.PENDING_CLOAKED_APP_LABEL] = ""
        }
    }

    suspend fun setSelectedTheme(theme: AppThemeId) {
        context.blockifyDataStore.edit { it[Keys.SELECTED_THEME] = theme.id }
    }

    suspend fun setRulesetEnabled(rulesetId: String, enabled: Boolean) {
        context.blockifyDataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_RULESETS] ?: BlockifyUiState.DEFAULT_RULESET_IDS).toMutableSet()
            if (enabled) current.add(rulesetId) else current.remove(rulesetId)
            prefs[Keys.ENABLED_RULESETS] = current
        }
    }

    suspend fun toggleException(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isEmpty()) return
        context.blockifyDataStore.edit { prefs ->
            val current = (prefs[Keys.EXCEPTIONS] ?: emptySet()).toMutableSet()
            if (current.contains(clean)) {
                current.remove(clean)
                if (clean == "open.spotify.com") prefs[Keys.SPOTIFY_ENABLED] = true
            } else {
                current.add(clean)
                if (clean == "open.spotify.com") prefs[Keys.SPOTIFY_ENABLED] = false
            }
            prefs[Keys.EXCEPTIONS] = current
        }
    }

    suspend fun addException(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isEmpty()) return
        context.blockifyDataStore.edit { prefs ->
            val current = (prefs[Keys.EXCEPTIONS] ?: emptySet()).toMutableSet()
            current.add(clean)
            prefs[Keys.EXCEPTIONS] = current
            if (clean == "open.spotify.com") prefs[Keys.SPOTIFY_ENABLED] = false
        }
    }

    suspend fun removeException(host: String) {
        val clean = host.trim().lowercase()
        context.blockifyDataStore.edit { prefs ->
            val current = (prefs[Keys.EXCEPTIONS] ?: emptySet()).toMutableSet()
            current.remove(clean)
            prefs[Keys.EXCEPTIONS] = current
            if (clean == "open.spotify.com") prefs[Keys.SPOTIFY_ENABLED] = true
        }
    }

    suspend fun saveCounters(
        spotifyRemovedCount: Int,
        totalBlockedCount: Int,
        hostnameStats: Map<String, Int>
    ) {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.SPOTIFY_REMOVED_COUNT] = spotifyRemovedCount
            prefs[Keys.TOTAL_BLOCKED_COUNT] = totalBlockedCount
            prefs[Keys.HOSTNAME_STATS_JSON] = encodeStatsMap(hostnameStats)
        }
    }

    suspend fun resetStats() {
        context.blockifyDataStore.edit { prefs ->
            prefs[Keys.SPOTIFY_REMOVED_COUNT] = 0
            prefs[Keys.TOTAL_BLOCKED_COUNT] = 0
            prefs[Keys.HOSTNAME_STATS_JSON] = "{}"
        }
    }

    suspend fun dismissUpdateNotice() {
        context.blockifyDataStore.edit { it[Keys.SHOW_UPDATE_NOTICE] = false }
    }

    suspend fun setUserRating(stars: Int) {
        context.blockifyDataStore.edit { it[Keys.USER_RATING] = stars.coerceIn(0, 5) }
    }

    suspend fun saveUserScripts(scripts: List<UserScript>) {
        context.blockifyDataStore.edit { it[Keys.USER_SCRIPTS_JSON] = encodeUserScripts(scripts) }
    }

    private fun decodeUserScripts(raw: String?): List<UserScript> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    val name = obj.optString("name").ifBlank { "Untitled script" }
                    add(
                        UserScript(
                            id = id,
                            name = name,
                            description = obj.optString("description", ""),
                            matchPattern = obj.optString("matchPattern", "*://open.spotify.com/*"),
                            runAt = ScriptRunAt.fromId(obj.optString("runAt")),
                            code = obj.optString("code", ""),
                            isCssOnly = obj.optBoolean("isCssOnly", false),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            updatedAtMs = obj.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeUserScripts(scripts: List<UserScript>): String {
        val arr = JSONArray()
        scripts.forEach { script ->
            val obj = JSONObject()
                .put("id", script.id)
                .put("name", script.name)
                .put("description", script.description)
                .put("matchPattern", script.matchPattern)
                .put("runAt", script.runAt.id)
                .put("code", script.code)
                .put("isCssOnly", script.isCssOnly)
                .put("isEnabled", script.isEnabled)
                .put("updatedAtMs", script.updatedAtMs)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeStatsMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = json.optInt(k, 0)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeStatsMap(map: Map<String, Int>): String {
        val json = JSONObject()
        map.entries.take(100).forEach { (k, v) -> json.put(k, v) }
        return json.toString()
    }

    private fun decodeUaHistory(raw: String?): List<CustomUaHistoryItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val ua = obj.optString("ua").trim().ifBlank { continue }
                    add(
                        CustomUaHistoryItem(
                            userAgent = ua,
                            isDesktop = obj.optBoolean("isDesktop", false),
                            savedAtMs = obj.optLong("savedAtMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeUaHistory(items: List<CustomUaHistoryItem>): String {
        val arr = JSONArray()
        items.take(15).forEach { item ->
            arr.put(
                JSONObject()
                    .put("ua", item.userAgent)
                    .put("isDesktop", item.isDesktop)
                    .put("savedAtMs", item.savedAtMs)
            )
        }
        return arr.toString()
    }
}

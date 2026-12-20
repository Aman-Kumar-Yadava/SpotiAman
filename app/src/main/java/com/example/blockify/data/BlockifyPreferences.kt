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
import org.json.JSONObject

private val Context.blockifyDataStore: DataStore<Preferences> by preferencesDataStore(name = "blockify_prefs")

data class StoredSettings(
    val allSitesEnabled: Boolean = true,
    val spotifyEnabled: Boolean = true,
    val desktopMode: Boolean = true,
    val autoMuteAds: Boolean = true,
    val cosmeticBlocking: Boolean = true,
    val enabledRulesets: Set<String> = BlockifyUiState.DEFAULT_RULESET_IDS,
    val exceptions: Set<String> = emptySet(),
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
        val AUTO_MUTE_ADS = booleanPreferencesKey("auto_mute_ads")
        val COSMETIC_BLOCKING = booleanPreferencesKey("cosmetic_blocking")
        val ENABLED_RULESETS = stringSetPreferencesKey("enabled_rulesets")
        val EXCEPTIONS = stringSetPreferencesKey("exceptions")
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
            autoMuteAds = prefs[Keys.AUTO_MUTE_ADS] ?: true,
            cosmeticBlocking = prefs[Keys.COSMETIC_BLOCKING] ?: true,
            enabledRulesets = prefs[Keys.ENABLED_RULESETS] ?: BlockifyUiState.DEFAULT_RULESET_IDS,
            exceptions = prefs[Keys.EXCEPTIONS] ?: emptySet(),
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

    suspend fun setAutoMuteAds(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.AUTO_MUTE_ADS] = enabled }
    }

    suspend fun setCosmeticBlocking(enabled: Boolean) {
        context.blockifyDataStore.edit { it[Keys.COSMETIC_BLOCKING] = enabled }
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
}

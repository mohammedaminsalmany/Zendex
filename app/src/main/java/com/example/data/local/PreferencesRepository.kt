package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ReaderPreferences
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zendex_prefs")

class PreferencesRepository(private val context: Context) {
  private object Keys {
    val THEME = stringPreferencesKey("theme")
    val READER_MODE = booleanPreferencesKey("reader_mode")
    val TEXT_SIZE = intPreferencesKey("text_size")
    val SOURCE_FILTER = stringPreferencesKey("source_filter")
    val FEED_OVERRIDES = stringPreferencesKey("feed_overrides")
    val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    val LAST_NOTIFIED_ARTICLE_ID = stringPreferencesKey("last_notified_article_id")
    val NOTIFICATION_PERMISSION_REQUESTED = booleanPreferencesKey("notification_permission_requested")
  }

  val preferencesFlow: Flow<ReaderPreferences> =
    context.dataStore.data.map { prefs ->
      ReaderPreferences(
        theme = ThemePreference.fromStorage(prefs[Keys.THEME]),
        readerMode = prefs[Keys.READER_MODE] ?: false,
        textSizeStep = (prefs[Keys.TEXT_SIZE] ?: 1).coerceIn(0, 3),
        sourceFilter = prefs[Keys.SOURCE_FILTER]?.takeIf { it.isNotBlank() } ?: "all",
        feedEnabledOverrides = decodeOverrides(prefs[Keys.FEED_OVERRIDES]),
        recentSearches = decodeRecent(prefs[Keys.RECENT_SEARCHES]),
      )
    }

  suspend fun setTheme(theme: ThemePreference) {
    context.dataStore.edit { it[Keys.THEME] = theme.storageValue }
  }

  suspend fun setReaderMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.READER_MODE] = enabled }
  }

  suspend fun setTextSizeStep(step: Int) {
    context.dataStore.edit { it[Keys.TEXT_SIZE] = step.coerceIn(0, 3) }
  }

  suspend fun setSourceFilter(sourceId: String) {
    context.dataStore.edit { it[Keys.SOURCE_FILTER] = sourceId.ifBlank { "all" } }
  }

  suspend fun setFeedEnabled(feedId: String, enabled: Boolean) {
    context.dataStore.edit { prefs ->
      val current = decodeOverrides(prefs[Keys.FEED_OVERRIDES]).toMutableMap()
      current[feedId] = enabled
      prefs[Keys.FEED_OVERRIDES] = encodeOverrides(current)
    }
  }

  suspend fun removeFeedOverride(feedId: String) {
    context.dataStore.edit { prefs ->
      val current = decodeOverrides(prefs[Keys.FEED_OVERRIDES]).toMutableMap()
      current.remove(feedId)
      prefs[Keys.FEED_OVERRIDES] = encodeOverrides(current)
    }
  }

  suspend fun addRecentSearch(query: String) {
    val cleaned = query.replace(Regex("\\s+"), " ").trim()
    if (cleaned.length < 2) return
    context.dataStore.edit { prefs ->
      val updated =
        decodeRecent(prefs[Keys.RECENT_SEARCHES])
          .filterNot { it.equals(cleaned, ignoreCase = true) }
          .toMutableList()
      updated.add(0, cleaned)
      prefs[Keys.RECENT_SEARCHES] = encodeRecent(updated.take(6))
    }
  }

  suspend fun clearRecentSearches() {
    context.dataStore.edit { prefs -> prefs[Keys.RECENT_SEARCHES] = "[]" }
  }

  suspend fun getLastNotifiedArticleId(): String? =
    context.dataStore.data.first()[Keys.LAST_NOTIFIED_ARTICLE_ID]

  suspend fun setLastNotifiedArticleId(articleId: String) {
    context.dataStore.edit { prefs -> prefs[Keys.LAST_NOTIFIED_ARTICLE_ID] = articleId }
  }

  suspend fun wasNotificationPermissionRequested(): Boolean =
    context.dataStore.data.first()[Keys.NOTIFICATION_PERMISSION_REQUESTED] ?: false

  suspend fun markNotificationPermissionRequested() {
    context.dataStore.edit { prefs -> prefs[Keys.NOTIFICATION_PERMISSION_REQUESTED] = true }
  }

  private fun decodeOverrides(raw: String?): Map<String, Boolean> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          put(k, obj.optBoolean(k, true))
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun encodeOverrides(map: Map<String, Boolean>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  private fun decodeRecent(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      List(arr.length()) { arr.optString(it, "") }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())
  }

  private fun encodeRecent(list: List<String>): String = JSONArray(list).toString()
}

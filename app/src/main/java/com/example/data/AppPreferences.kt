package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ReadingRefillQueue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appPrefsDataStore by preferencesDataStore(name = "yds_app_prefs")

enum class AppThemeMode(val labelTr: String) {
  LIGHT("Açık"),
  DARK("Koyu");

  fun toggled(): AppThemeMode = if (this == LIGHT) DARK else LIGHT

  companion object {
    fun fromNameSafe(raw: String?): AppThemeMode {
      return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIGHT
    }
  }
}

object AppPreferences {
  private val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
  private val KEY_READ_ARTICLES = stringSetPreferencesKey("reading_workshop_read_ids")
  private val KEY_READ_ARTICLES_CLOUD_MIGRATED = booleanPreferencesKey("reading_workshop_read_ids_cloud_migrated")
  private val KEY_REFILL_B1 = intPreferencesKey("reading_refill_remaining_b1")
  private val KEY_REFILL_B2 = intPreferencesKey("reading_refill_remaining_b2")
  private val KEY_REFILL_C1 = intPreferencesKey("reading_refill_remaining_c1")

  fun observeThemeMode(context: Context): Flow<AppThemeMode> {
    return context.applicationContext.appPrefsDataStore.data.map { prefs ->
      AppThemeMode.fromNameSafe(prefs[KEY_THEME_MODE])
    }
  }

  suspend fun setThemeMode(context: Context, mode: AppThemeMode) {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      prefs[KEY_THEME_MODE] = mode.name
    }
  }

  fun observeReadArticleIds(context: Context): Flow<Set<String>> {
    return context.applicationContext.appPrefsDataStore.data.map { prefs ->
      prefs[KEY_READ_ARTICLES] ?: emptySet()
    }
  }

  suspend fun setReadArticleIds(context: Context, articleIds: Set<String>) {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      prefs[KEY_READ_ARTICLES] = articleIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }
  }

  suspend fun isReadArticlesCloudMigrated(context: Context): Boolean {
    val prefs = context.applicationContext.appPrefsDataStore.data.first()
    return prefs[KEY_READ_ARTICLES_CLOUD_MIGRATED] == true
  }

  suspend fun markReadArticlesCloudMigrated(context: Context) {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      prefs[KEY_READ_ARTICLES_CLOUD_MIGRATED] = true
    }
  }

  suspend fun toggleReadArticle(context: Context, articleId: String): Boolean {
    var nowRead = false
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      val current = prefs[KEY_READ_ARTICLES] ?: emptySet()
      if (articleId in current) {
        prefs[KEY_READ_ARTICLES] = current - articleId
        nowRead = false
      } else {
        prefs[KEY_READ_ARTICLES] = current + articleId
        nowRead = true
      }
    }
    return nowRead
  }

  suspend fun getReadingRefillQueue(context: Context): ReadingRefillQueue {
    val prefs = context.applicationContext.appPrefsDataStore.data.first()
    return ReadingRefillQueue(
      remainingB1 = (prefs[KEY_REFILL_B1] ?: 0).coerceAtLeast(0),
      remainingB2 = (prefs[KEY_REFILL_B2] ?: 0).coerceAtLeast(0),
      remainingC1 = (prefs[KEY_REFILL_C1] ?: 0).coerceAtLeast(0),
    )
  }

  suspend fun saveReadingRefillQueue(context: Context, queue: ReadingRefillQueue) {
    context.applicationContext.appPrefsDataStore.edit { prefs ->
      prefs[KEY_REFILL_B1] = queue.remainingB1.coerceAtLeast(0)
      prefs[KEY_REFILL_B2] = queue.remainingB2.coerceAtLeast(0)
      prefs[KEY_REFILL_C1] = queue.remainingC1.coerceAtLeast(0)
    }
  }
}

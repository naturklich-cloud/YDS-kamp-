package com.example.notifications

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore by preferencesDataStore(name = "yds_reminder_prefs")

data class ScheduledReviewCard(
  val cardId: String,
  val word: String,
  val nextReviewEpochMs: Long,
)

data class LocalReminderSettings(
  val enabled: Boolean = true,
  val hour: Int = 20,
  val minute: Int = 0,
  val intervalDays: Int = 1,
  val dueVocabCount: Int = 0,
  val scheduledReviewCards: List<ScheduledReviewCard> = emptyList(),
  val dailyPlanEnabled: Boolean = true,
  val dailyPlanHour: Int = 19,
  val dailyPlanMinute: Int = 0,
  val dailyPlanSummary: String = "",
) {
  fun dueCardsAt(nowMs: Long = System.currentTimeMillis()): List<ScheduledReviewCard> {
    return scheduledReviewCards
      .filter { it.nextReviewEpochMs <= nowMs }
      .sortedBy { it.nextReviewEpochMs }
  }

  fun effectiveDueCount(nowMs: Long = System.currentTimeMillis()): Int {
    return if (scheduledReviewCards.isNotEmpty()) {
      dueCardsAt(nowMs).size
    } else {
      dueVocabCount.coerceAtLeast(0)
    }
  }

  fun nextUpcomingReviewEpochMs(nowMs: Long = System.currentTimeMillis()): Long? {
    return scheduledReviewCards
      .filter { it.nextReviewEpochMs > nowMs }
      .minOfOrNull { it.nextReviewEpochMs }
  }
}

object ReminderPrefs {
  private val KEY_ENABLED = booleanPreferencesKey("reminder_enabled")
  private val KEY_HOUR = intPreferencesKey("reminder_hour")
  private val KEY_MINUTE = intPreferencesKey("reminder_minute")
  private val KEY_INTERVAL = intPreferencesKey("reminder_interval_days")
  private val KEY_DUE_COUNT = intPreferencesKey("due_vocab_count")
  private val KEY_REVIEW_SCHEDULE = stringPreferencesKey("review_schedule_v1")
  private val KEY_DAILY_PLAN_ENABLED = booleanPreferencesKey("daily_plan_enabled")
  private val KEY_DAILY_PLAN_HOUR = intPreferencesKey("daily_plan_hour")
  private val KEY_DAILY_PLAN_MINUTE = intPreferencesKey("daily_plan_minute")
  private val KEY_DAILY_PLAN_SUMMARY = stringPreferencesKey("daily_plan_summary")

  private const val MAX_STORED_REVIEW_CARDS = 400

  suspend fun save(
    context: Context,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    intervalDays: Int,
    dueVocabCount: Int,
  ) {
    context.applicationContext.reminderDataStore.edit { prefs ->
      prefs[KEY_ENABLED] = enabled
      prefs[KEY_HOUR] = hour.coerceIn(0, 23)
      prefs[KEY_MINUTE] = minute.coerceIn(0, 59)
      prefs[KEY_INTERVAL] = intervalDays.coerceIn(1, 7)
      prefs[KEY_DUE_COUNT] = dueVocabCount.coerceAtLeast(0)
    }
  }

  suspend fun updateDueCount(context: Context, dueVocabCount: Int) {
    context.applicationContext.reminderDataStore.edit { prefs ->
      prefs[KEY_DUE_COUNT] = dueVocabCount.coerceAtLeast(0)
    }
  }

  suspend fun updateReviewSchedule(
    context: Context,
    reviewCards: List<ScheduledReviewCard>,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    val sorted = reviewCards
      .sortedBy { it.nextReviewEpochMs }
      .take(MAX_STORED_REVIEW_CARDS)
    val encoded = encodeReviewSchedule(sorted)
    val liveDueCount = sorted.count { it.nextReviewEpochMs <= nowMs }
    context.applicationContext.reminderDataStore.edit { prefs ->
      prefs[KEY_REVIEW_SCHEDULE] = encoded
      prefs[KEY_DUE_COUNT] = liveDueCount
    }
  }

  suspend fun saveDailyPlan(
    context: Context,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    summaryLine: String,
  ) {
    context.applicationContext.reminderDataStore.edit { prefs ->
      prefs[KEY_DAILY_PLAN_ENABLED] = enabled
      prefs[KEY_DAILY_PLAN_HOUR] = hour.coerceIn(0, 23)
      prefs[KEY_DAILY_PLAN_MINUTE] = minute.coerceIn(0, 59)
      prefs[KEY_DAILY_PLAN_SUMMARY] = summaryLine.take(240)
    }
  }

  fun observe(context: Context): Flow<LocalReminderSettings> {
    return context.applicationContext.reminderDataStore.data.map { prefs ->
      LocalReminderSettings(
        enabled = prefs[KEY_ENABLED] ?: true,
        hour = prefs[KEY_HOUR] ?: 20,
        minute = prefs[KEY_MINUTE] ?: 0,
        intervalDays = prefs[KEY_INTERVAL] ?: 1,
        dueVocabCount = prefs[KEY_DUE_COUNT] ?: 0,
        scheduledReviewCards = decodeReviewSchedule(prefs[KEY_REVIEW_SCHEDULE].orEmpty()),
        dailyPlanEnabled = prefs[KEY_DAILY_PLAN_ENABLED] ?: true,
        dailyPlanHour = prefs[KEY_DAILY_PLAN_HOUR] ?: 19,
        dailyPlanMinute = prefs[KEY_DAILY_PLAN_MINUTE] ?: 0,
        dailyPlanSummary = prefs[KEY_DAILY_PLAN_SUMMARY].orEmpty(),
      )
    }
  }

  suspend fun read(context: Context): LocalReminderSettings {
    return observe(context).first()
  }

  internal fun encodeReviewSchedule(cards: List<ScheduledReviewCard>): String {
    if (cards.isEmpty()) return ""
    return cards.take(MAX_STORED_REVIEW_CARDS).joinToString(separator = "\n") { card ->
      val safeId = sanitizeField(card.cardId)
      val safeWord = sanitizeField(card.word)
      "$safeId\t$safeWord\t${card.nextReviewEpochMs}"
    }
  }

  internal fun decodeReviewSchedule(raw: String): List<ScheduledReviewCard> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence()
      .mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size < 3) return@mapNotNull null
        val id = parts[0].trim()
        val word = parts[1].trim()
        val nextReviewMs = parts[2].trim().toLongOrNull() ?: return@mapNotNull null
        if (id.isEmpty() || word.isEmpty()) return@mapNotNull null
        ScheduledReviewCard(
          cardId = id,
          word = word,
          nextReviewEpochMs = nextReviewMs,
        )
      }
      .toList()
  }

  private fun sanitizeField(value: String): String {
    return value
      .replace('\t', ' ')
      .replace('\n', ' ')
      .replace('\r', ' ')
      .trim()
  }
}

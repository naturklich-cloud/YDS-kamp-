package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class VocabReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val isTest = inputData.getBoolean(KEY_IS_TEST, false)
    val settings = ReminderPrefs.read(applicationContext)

    if (!settings.enabled && !isTest) {
      return Result.success()
    }

    val nowMs = System.currentTimeMillis()
    val dueCards = settings.dueCardsAt(nowMs)
    val fallbackDue = inputData.getInt(KEY_FALLBACK_DUE_COUNT, 0).coerceAtLeast(0)
    val effectiveDueCount = settings.effectiveDueCount(nowMs).let { computed ->
      if (isTest && computed == 0 && fallbackDue > 0) fallbackDue else computed
    }
    val sampleWords = dueCards.take(3).map { it.word }
    val totalReviewCount = settings.scheduledReviewCards.size.coerceAtLeast(effectiveDueCount)

    StudyReminderReceiver.showStudyNotification(
      context = applicationContext,
      dueCount = effectiveDueCount,
      sampleWords = sampleWords,
      totalReviewCount = totalReviewCount,
    )

    return Result.success()
  }

  companion object {
    const val KEY_IS_TEST = "vocab_reminder_is_test"
    const val KEY_FALLBACK_DUE_COUNT = "vocab_reminder_fallback_due_count"
  }
}

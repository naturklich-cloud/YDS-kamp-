package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.workDataOf
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object StudyReminderScheduler {
  const val UNIQUE_PERIODIC_WORK_NAME = "yds_vocab_daily_spaced_repetition_reminder"
  const val UNIQUE_TEST_WORK_NAME = "yds_vocab_reminder_test_now"
  const val UNIQUE_DAILY_PLAN_WORK_NAME = "yds_daily_study_plan_reminder"
  const val WORK_TAG = "yds_vocab_spaced_repetition"

  private const val LEGACY_ALARM_REQUEST_CODE = 8801
  private const val MIN_INITIAL_DELAY_MS = 60_000L

  fun computeInitialDelayMillis(
    hour: Int,
    minute: Int,
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Long {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)

    val target = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, safeHour)
      set(Calendar.MINUTE, safeMinute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMillis) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    return (target.timeInMillis - nowMillis).coerceAtLeast(MIN_INITIAL_DELAY_MS)
  }

  fun schedule(
    context: Context,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    intervalDays: Int,
    replaceExisting: Boolean = true,
  ) {
    val appContext = context.applicationContext
    StudyReminderReceiver.ensureChannel(appContext)
    cancelLegacyAlarmIfAny(appContext)

    val workManager = WorkManager.getInstance(appContext)
    if (!enabled) {
      workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
      return
    }

    val safeIntervalDays = intervalDays.coerceIn(1, 7).toLong()
    val initialDelayMs = computeInitialDelayMillis(hour = hour, minute = minute)

    val request = PeriodicWorkRequestBuilder<VocabReminderWorker>(
      repeatInterval = safeIntervalDays,
      repeatIntervalTimeUnit = TimeUnit.DAYS,
    )
      .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
      .setBackoffCriteria(
        BackoffPolicy.EXPONENTIAL,
        WorkRequest.MIN_BACKOFF_MILLIS,
        TimeUnit.MILLISECONDS,
      )
      .addTag(WORK_TAG)
      .build()

    val policy = if (replaceExisting) {
      ExistingPeriodicWorkPolicy.UPDATE
    } else {
      ExistingPeriodicWorkPolicy.KEEP
    }

    workManager.enqueueUniquePeriodicWork(
      UNIQUE_PERIODIC_WORK_NAME,
      policy,
      request,
    )
  }

  fun cancel(context: Context) {
    val appContext = context.applicationContext
    cancelLegacyAlarmIfAny(appContext)
    WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
  }

  fun sendTestNow(context: Context, dueCount: Int) {
    val appContext = context.applicationContext
    StudyReminderReceiver.ensureChannel(appContext)

    val request = OneTimeWorkRequestBuilder<VocabReminderWorker>()
      .setInputData(
        workDataOf(
          VocabReminderWorker.KEY_IS_TEST to true,
          VocabReminderWorker.KEY_FALLBACK_DUE_COUNT to dueCount.coerceAtLeast(0),
        )
      )
      .addTag(WORK_TAG)
      .build()

    WorkManager.getInstance(appContext).enqueueUniqueWork(
      UNIQUE_TEST_WORK_NAME,
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  fun scheduleDailyPlan(
    context: Context,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    replaceExisting: Boolean = true,
  ) {
    val appContext = context.applicationContext
    StudyReminderReceiver.ensureChannel(appContext)
    val workManager = WorkManager.getInstance(appContext)
    if (!enabled) {
      workManager.cancelUniqueWork(UNIQUE_DAILY_PLAN_WORK_NAME)
      return
    }

    val initialDelayMs = computeInitialDelayMillis(hour = hour, minute = minute)
    val request = PeriodicWorkRequestBuilder<DailyPlanReminderWorker>(
      repeatInterval = 1L,
      repeatIntervalTimeUnit = TimeUnit.DAYS,
    )
      .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
      .setBackoffCriteria(
        BackoffPolicy.EXPONENTIAL,
        WorkRequest.MIN_BACKOFF_MILLIS,
        TimeUnit.MILLISECONDS,
      )
      .addTag(WORK_TAG)
      .build()

    val policy = if (replaceExisting) {
      ExistingPeriodicWorkPolicy.UPDATE
    } else {
      ExistingPeriodicWorkPolicy.KEEP
    }
    workManager.enqueueUniquePeriodicWork(UNIQUE_DAILY_PLAN_WORK_NAME, policy, request)
  }

  fun observePeriodicWorkState(context: Context): Flow<WorkInfo.State?> {
    return WorkManager.getInstance(context.applicationContext)
      .getWorkInfosForUniqueWorkFlow(UNIQUE_PERIODIC_WORK_NAME)
      .map { infos -> infos.firstOrNull()?.state }
  }

  private fun cancelLegacyAlarmIfAny(appContext: Context) {
    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(appContext, StudyReminderReceiver::class.java)
    val existingIntent = PendingIntent.getBroadcast(
      appContext,
      LEGACY_ALARM_REQUEST_CODE,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (existingIntent != null) {
      alarmManager.cancel(existingIntent)
      existingIntent.cancel()
    }
  }
}

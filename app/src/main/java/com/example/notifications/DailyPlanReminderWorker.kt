package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DailyPlanReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val isTest = inputData.getBoolean(KEY_IS_TEST, false)
    val settings = ReminderPrefs.read(applicationContext)
    if (!settings.dailyPlanEnabled && !isTest) {
      return Result.success()
    }

    StudyReminderReceiver.showDailyPlanNotification(
      context = applicationContext,
      summaryLine = settings.dailyPlanSummary,
    )
    return Result.success()
  }

  companion object {
    const val KEY_IS_TEST = "daily_plan_reminder_is_test"
  }
}

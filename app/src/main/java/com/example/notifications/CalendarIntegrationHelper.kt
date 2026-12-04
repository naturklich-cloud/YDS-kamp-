package com.example.notifications

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.model.DailyStudyPlan
import java.util.Calendar
import java.util.TimeZone

object CalendarIntegrationHelper {

  fun buildDailyPlanCalendarIntent(
    plan: DailyStudyPlan,
    hour: Int,
    minute: Int,
    nowMs: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): Intent {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val startCal = Calendar.getInstance(timeZone).apply {
      timeInMillis = nowMs
      set(Calendar.HOUR_OF_DAY, safeHour)
      set(Calendar.MINUTE, safeMinute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (timeInMillis <= nowMs) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }
    val durationMinutes = plan.totalEstimatedMinutes.coerceIn(20, 120)
    val endMs = startCal.timeInMillis + durationMinutes * 60_000L
    val repeatDays = (plan.daysUntilExam ?: 30).coerceIn(1, 120)

    val description = buildString {
      append("Hedef YDS Puanı: ${plan.targetScore}")
      plan.daysUntilExam?.let { append(" • Sınava $it gün") }
      append("\nTempo: ${plan.intensity.labelTr}\n\nBugünün Görevleri:\n")
      plan.tasks.forEachIndexed { idx, task ->
        append("${idx + 1}. ${task.title} (${task.estimatedMinutes} dk)\n")
      }
      append("\nYDS Kampı uygulamasından otomatik oluşturuldu.")
    }

    return Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startCal.timeInMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
      putExtra(CalendarContract.Events.TITLE, "YDS Kampı • Günlük Çalışma Planı (Hedef ${plan.targetScore})")
      putExtra(CalendarContract.Events.DESCRIPTION, description)
      putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
      putExtra(CalendarContract.Events.RRULE, "FREQ=DAILY;COUNT=$repeatDays")
    }
  }

  fun launchAddToCalendar(
    context: Context,
    plan: DailyStudyPlan,
    hour: Int,
    minute: Int,
  ): Boolean {
    val intent = buildDailyPlanCalendarIntent(plan, hour, minute).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }
}

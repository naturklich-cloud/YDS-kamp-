package com.example

import com.example.notifications.LocalReminderSettings
import com.example.notifications.ReminderPrefs
import com.example.notifications.ScheduledReviewCard
import com.example.notifications.StudyReminderReceiver
import com.example.notifications.StudyReminderScheduler
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabReminderSchedulerTest {

  private val utc: TimeZone = TimeZone.getTimeZone("UTC")

  private fun utcMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
    return Calendar.getInstance(utc).apply {
      set(year, monthZeroBased, day, hour, minute, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  @Test
  fun computeInitialDelay_sameDayFutureTime_returnsExactHoursAhead() {
    val now = utcMillis(2026, Calendar.NOVEMBER, 28, 14, 0)
    val delayMs = StudyReminderScheduler.computeInitialDelayMillis(
      hour = 20,
      minute = 0,
      nowMillis = now,
      timeZone = utc,
    )
    assertEquals(6L * 60L * 60L * 1000L, delayMs)
  }

  @Test
  fun computeInitialDelay_pastTargetTime_rollsToNextDay() {
    val now = utcMillis(2026, Calendar.NOVEMBER, 28, 21, 30)
    val delayMs = StudyReminderScheduler.computeInitialDelayMillis(
      hour = 20,
      minute = 0,
      nowMillis = now,
      timeZone = utc,
    )
    val expectedMs = (22L * 60L + 30L) * 60L * 1000L
    assertEquals(expectedMs, delayMs)
  }

  @Test
  fun computeInitialDelay_exactTargetMinute_rollsToNextDay() {
    val now = utcMillis(2026, Calendar.NOVEMBER, 28, 20, 0)
    val delayMs = StudyReminderScheduler.computeInitialDelayMillis(
      hour = 20,
      minute = 0,
      nowMillis = now,
      timeZone = utc,
    )
    assertEquals(24L * 60L * 60L * 1000L, delayMs)
  }

  @Test
  fun reviewScheduleEncodeDecode_roundTripsAndSanitizesDelimiters() {
    val input = listOf(
      ScheduledReviewCard("core_1", "mitigate", 1_700_000_000_000L),
      ScheduledReviewCard("pv_4", "bring\tabout\nnow", 1_700_086_400_000L),
    )
    val encoded = ReminderPrefs.encodeReviewSchedule(input)
    val decoded = ReminderPrefs.decodeReviewSchedule(encoded)

    assertEquals(2, decoded.size)
    assertEquals("core_1", decoded[0].cardId)
    assertEquals("mitigate", decoded[0].word)
    assertEquals(1_700_000_000_000L, decoded[0].nextReviewEpochMs)
    assertEquals("bring about now", decoded[1].word)
  }

  @Test
  fun localReminderSettings_computesLiveDueCardsDynamicallyAtFutureWorkerTime() {
    val day0 = 1_700_000_000_000L
    val day1 = day0 + 86_400_000L
    val day3 = day0 + 3 * 86_400_000L

    val settings = LocalReminderSettings(
      enabled = true,
      hour = 20,
      minute = 0,
      intervalDays = 1,
      dueVocabCount = 0,
      scheduledReviewCards = listOf(
        ScheduledReviewCard("c3", "scrutinize", day3),
        ScheduledReviewCard("c1", "alleviate", day1),
        ScheduledReviewCard("c2", "albeit", day1 + 1_000L),
      ),
    )

    // Right after user reviewed them on day0, none are due yet
    assertEquals(0, settings.effectiveDueCount(day0))
    assertEquals(day1, settings.nextUpcomingReviewEpochMs(day0))

    // When WorkManager wakes up on day2, c1 and c2 are now due in chronological order
    val day2 = day0 + 2 * 86_400_000L
    val dueAtDay2 = settings.dueCardsAt(day2)
    assertEquals(listOf("alleviate", "albeit"), dueAtDay2.map { it.word })
    assertEquals(2, settings.effectiveDueCount(day2))
  }

  @Test
  fun notificationCopy_mentionsSampleDueWordsAndRemainingCount() {
    val (title, body) = StudyReminderReceiver.buildNotificationCopy(
      dueCount = 5,
      sampleWords = listOf("mitigate", "alleviate", "scrutinize", "extra"),
      totalReviewCount = 12,
    )
    assertTrue(title.contains("5 Kart"))
    assertTrue(body.contains("mitigate, alleviate, scrutinize"))
    assertTrue(body.contains("2 kart daha"))
  }
}

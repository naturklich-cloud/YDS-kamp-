package com.example

import com.example.model.DailyTaskLog
import com.example.model.ExamAttempt
import com.example.model.StudyPlannerEngine
import com.example.model.WeeklyAnalyticsEngine
import com.example.model.YdsCategory
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyAnalyticsEngineTest {

  private val utc = TimeZone.getTimeZone("UTC")
  private val dayMs = 86_400_000L

  private fun dateKey(epochMs: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utc }.format(Date(epochMs))
  }

  @Test
  fun emptyHistoryProducesSevenZeroedDays() {
    val now = 1_764_374_400_000L // 2025-11-29T00:00:00Z
    val summary = WeeklyAnalyticsEngine.buildWeeklyAnalytics(
      attempts = emptyList(),
      dailyTaskLogs = emptyList(),
      nowMs = now,
      timeZone = utc,
    )
    assertEquals(7, summary.days.size)
    assertTrue(summary.days.last().isToday)
    assertEquals(0, summary.weeklyAccuracyPercent)
    assertEquals(0, summary.weeklyQuestionsSolved)
    assertEquals(0, summary.weeklyTaskCompletionRate)
    assertEquals(0, summary.activeDaysCount)
    assertNull(summary.bestDayLabel)
    assertNull(summary.accuracyTrendDelta)
  }

  @Test
  fun aggregatesAccuracyTaskCompletionAndTrendAcrossSevenDays() {
    val now = 1_764_417_600_000L // 2025-11-29T12:00:00Z
    val fiveDaysAgo = now - 5 * dayMs
    val oneDayAgo = now - 1 * dayMs

    val attempts = listOf(
      ExamAttempt(
        id = "a1",
        totalQuestions = 20,
        correctCount = 12,
        wrongCount = 8,
        score = 60.0,
        categoryCorrect = mapOf(YdsCategory.VOCAB.name to 4L, YdsCategory.GRAMMAR.name to 8L),
        categoryTotal = mapOf(YdsCategory.VOCAB.name to 10L, YdsCategory.GRAMMAR.name to 10L),
        createdAt = Timestamp(Date(fiveDaysAgo)),
      ),
      ExamAttempt(
        id = "a2",
        totalQuestions = 20,
        correctCount = 18,
        wrongCount = 2,
        score = 90.0,
        categoryCorrect = mapOf(YdsCategory.VOCAB.name to 9L, YdsCategory.READING.name to 9L),
        categoryTotal = mapOf(YdsCategory.VOCAB.name to 10L, YdsCategory.READING.name to 10L),
        createdAt = Timestamp(Date(oneDayAgo)),
      ),
    )

    val logs = listOf(
      DailyTaskLog(
        dateKey = dateKey(fiveDaysAgo),
        completedTaskIds = listOf(StudyPlannerEngine.TASK_ID_VOCAB),
        targetQuestionCount = 20L,
      ),
      DailyTaskLog(
        dateKey = dateKey(now),
        completedTaskIds = listOf(
          StudyPlannerEngine.TASK_ID_QUIZ,
          StudyPlannerEngine.TASK_ID_VOCAB,
          StudyPlannerEngine.TASK_ID_REVIEW,
        ),
        targetQuestionCount = 20L,
      ),
    )

    val summary = WeeklyAnalyticsEngine.buildWeeklyAnalytics(
      attempts = attempts,
      dailyTaskLogs = logs,
      defaultTargetQuestions = 20,
      nowMs = now,
      timeZone = utc,
    )

    assertEquals(7, summary.days.size)
    assertEquals(40, summary.weeklyQuestionsSolved)
    assertEquals(75, summary.weeklyAccuracyPercent) // 30 / 40
    assertEquals(3, summary.activeDaysCount)
    assertEquals(30, summary.accuracyTrendDelta) // 90% - 60% = +30%
    // 5 days ago: vocab manual + quiz auto (20 solved >= 20 target) = 2
    // 1 day ago: quiz auto (20 solved >= 20 target) = 1
    // today: 3 manual = 3 -> total 6 / 21 = 29%
    assertEquals(6, summary.weeklyTasksCompleted)
    assertEquals(21, summary.weeklyTasksTotal)
    assertEquals(29, summary.weeklyTaskCompletionRate)
    assertNotNull(summary.bestDayLabel)
    assertEquals(3, summary.categoryStats.size)
  }
}

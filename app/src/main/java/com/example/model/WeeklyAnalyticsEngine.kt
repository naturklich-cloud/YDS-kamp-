package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class DailyAnalyticsPoint(
  val dateKey: String,
  val dayShortLabel: String,
  val dayMonthLabel: String,
  val isToday: Boolean,
  val questionsSolved: Int,
  val correctCount: Int,
  val wrongCount: Int,
  val examCount: Int,
  val accuracyPercent: Int?,
  val averageScore: Double?,
  val tasksCompleted: Int,
  val totalTasks: Int = 3,
) {
  val taskCompletionPercent: Int
    get() = if (totalTasks <= 0) 0 else ((tasksCompleted * 100f) / totalTasks.toFloat()).roundToInt().coerceIn(0, 100)
}

data class WeeklyCategoryStat(
  val category: YdsCategory,
  val correct: Int,
  val total: Int,
) {
  val accuracyPercent: Int
    get() = if (total <= 0) 0 else ((correct * 100f) / total.toFloat()).roundToInt().coerceIn(0, 100)
}

data class WeeklyAnalyticsSummary(
  val days: List<DailyAnalyticsPoint>,
  val weeklyAccuracyPercent: Int,
  val weeklyAverageScore: Double,
  val weeklyQuestionsSolved: Int,
  val weeklyExamCount: Int,
  val weeklyTasksCompleted: Int,
  val weeklyTasksTotal: Int,
  val weeklyTaskCompletionRate: Int,
  val activeDaysCount: Int,
  val bestDayLabel: String?,
  val accuracyTrendDelta: Int?,
  val categoryStats: List<WeeklyCategoryStat>,
)

object WeeklyAnalyticsEngine {
  private const val TASKS_PER_DAY = 3

  fun buildWeeklyAnalytics(
    attempts: List<ExamAttempt>,
    dailyTaskLogs: List<DailyTaskLog>,
    defaultTargetQuestions: Int = 20,
    nowMs: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
  ): WeeklyAnalyticsSummary {
    val trLocale = Locale.forLanguageTag("tr")
    val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
    val dayMonthFormatter = SimpleDateFormat("d MMM", trLocale).apply { this.timeZone = timeZone }

    val daySlots = (6 downTo 0).map { daysAgo ->
      val cal = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMs
        add(Calendar.DAY_OF_YEAR, -daysAgo)
      }
      val date = cal.time
      Triple(
        keyFormatter.format(date),
        turkishShortDay(cal.get(Calendar.DAY_OF_WEEK)),
        dayMonthFormatter.format(date),
      )
    }

    val validDateKeys = daySlots.map { it.first }.toSet()
    val logsByDate = dailyTaskLogs.associateBy { it.dateKey }
    val attemptsByDate = attempts
      .mapNotNull { attempt ->
        val ts = attempt.createdAt?.toDate()?.time ?: return@mapNotNull null
        val key = keyFormatter.format(Date(ts))
        if (key in validDateKeys) key to attempt else null
      }
      .groupBy({ it.first }, { it.second })

    val points = daySlots.mapIndexed { idx, (dateKey, shortLabel, dayMonth) ->
      val dayAttempts = attemptsByDate[dateKey].orEmpty()
      val correct = dayAttempts.sumOf { it.correctCount.toInt() }
      val wrong = dayAttempts.sumOf { it.wrongCount.toInt() }
      val solved = correct + wrong
      val accuracy = if (solved > 0) ((correct * 100f) / solved.toFloat()).roundToInt().coerceIn(0, 100) else null
      val avgScore = if (dayAttempts.isNotEmpty()) dayAttempts.map { it.score }.average() else null

      val log = logsByDate[dateKey]
      val completedSet = log?.completedTaskIds?.toMutableSet() ?: mutableSetOf()
      val dayTargetQuestions = (log?.targetQuestionCount?.toInt() ?: defaultTargetQuestions).coerceAtLeast(5)
      if (solved >= dayTargetQuestions) {
        completedSet.add(StudyPlannerEngine.TASK_ID_QUIZ)
      }
      val completedCount = completedSet.size.coerceIn(0, TASKS_PER_DAY)

      DailyAnalyticsPoint(
        dateKey = dateKey,
        dayShortLabel = shortLabel,
        dayMonthLabel = dayMonth,
        isToday = idx == daySlots.lastIndex,
        questionsSolved = solved,
        correctCount = correct,
        wrongCount = wrong,
        examCount = dayAttempts.size,
        accuracyPercent = accuracy,
        averageScore = avgScore,
        tasksCompleted = completedCount,
        totalTasks = TASKS_PER_DAY,
      )
    }

    val weekAttempts = attemptsByDate.values.flatten()
    val totalSolved = points.sumOf { it.questionsSolved }
    val totalCorrect = points.sumOf { it.correctCount }
    val weeklyAccuracy = if (totalSolved > 0) ((totalCorrect * 100f) / totalSolved.toFloat()).roundToInt().coerceIn(0, 100) else 0
    val weeklyAvgScore = if (weekAttempts.isNotEmpty()) weekAttempts.map { it.score }.average() else 0.0
    val weeklyTasksCompleted = points.sumOf { it.tasksCompleted }
    val weeklyTasksTotal = points.size * TASKS_PER_DAY
    val weeklyTaskRate = if (weeklyTasksTotal > 0) {
      ((weeklyTasksCompleted * 100f) / weeklyTasksTotal.toFloat()).roundToInt().coerceIn(0, 100)
    } else {
      0
    }
    val activeDays = points.count { it.questionsSolved > 0 || it.tasksCompleted > 0 }
    val bestDay = points
      .filter { it.questionsSolved > 0 || it.tasksCompleted > 0 }
      .maxByOrNull { (it.accuracyPercent ?: 0) + (it.tasksCompleted * 15) + it.questionsSolved }
      ?.let { "${it.dayShortLabel} (${it.dayMonthLabel})" }

    val firstHalfAccuracies = points.take(3).mapNotNull { it.accuracyPercent }
    val secondHalfAccuracies = points.drop(3).mapNotNull { it.accuracyPercent }
    val trendDelta = if (firstHalfAccuracies.isNotEmpty() && secondHalfAccuracies.isNotEmpty()) {
      (secondHalfAccuracies.average() - firstHalfAccuracies.average()).roundToInt()
    } else {
      null
    }

    val catCorrect = mutableMapOf<YdsCategory, Int>()
    val catTotal = mutableMapOf<YdsCategory, Int>()
    weekAttempts.forEach { attempt ->
      attempt.categoryCorrect.forEach { (k, v) ->
        val cat = YdsCategory.fromNameSafe(k)
        catCorrect[cat] = (catCorrect[cat] ?: 0) + v.toInt()
      }
      attempt.categoryTotal.forEach { (k, v) ->
        val cat = YdsCategory.fromNameSafe(k)
        catTotal[cat] = (catTotal[cat] ?: 0) + v.toInt()
      }
    }
    val categoryStats = catTotal.entries
      .filter { it.value > 0 }
      .map { (cat, total) ->
        WeeklyCategoryStat(
          category = cat,
          correct = catCorrect[cat] ?: 0,
          total = total,
        )
      }
      .sortedByDescending { it.accuracyPercent }

    return WeeklyAnalyticsSummary(
      days = points,
      weeklyAccuracyPercent = weeklyAccuracy,
      weeklyAverageScore = weeklyAvgScore,
      weeklyQuestionsSolved = totalSolved,
      weeklyExamCount = weekAttempts.size,
      weeklyTasksCompleted = weeklyTasksCompleted,
      weeklyTasksTotal = weeklyTasksTotal,
      weeklyTaskCompletionRate = weeklyTaskRate,
      activeDaysCount = activeDays,
      bestDayLabel = bestDay,
      accuracyTrendDelta = trendDelta,
      categoryStats = categoryStats,
    )
  }

  private fun turkishShortDay(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.MONDAY -> "Pzt"
    Calendar.TUESDAY -> "Sal"
    Calendar.WEDNESDAY -> "Çar"
    Calendar.THURSDAY -> "Per"
    Calendar.FRIDAY -> "Cum"
    Calendar.SATURDAY -> "Cmt"
    Calendar.SUNDAY -> "Paz"
    else -> ""
  }
}

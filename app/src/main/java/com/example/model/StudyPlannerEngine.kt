package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class PlanIntensity(val labelTr: String, val descriptionTr: String) {
  LIGHT("Hafif Tempo", "Hedefinize yakınsınız; düzenli pekiştirme yeterli."),
  BALANCED("Dengeli Tempo", "İstikrarlı soru ve kelime rutiniyle sağlam ilerleyiş."),
  INTENSIVE("Yoğun Kamp", "Puan açığını kapatmak için odaklanmış günlük çalışma."),
  FINAL_SPRINT("Son Düzlük", "Sınava az kaldı; zayıf konular ve hız odaklı tempo."),
}

enum class DailyTaskType {
  QUIZ,
  VOCAB,
  MISTAKES_OR_READING,
}

data class DailyStudyTask(
  val id: String,
  val type: DailyTaskType,
  val title: String,
  val subtitle: String,
  val targetCount: Int,
  val estimatedMinutes: Int,
  val recommendedCategories: Set<YdsCategory> = emptySet(),
  val isAutoCompleted: Boolean = false,
  val isManuallyCompleted: Boolean = false,
) {
  val isCompleted: Boolean get() = isAutoCompleted || isManuallyCompleted
}

data class DailyStudyPlan(
  val dateKey: String,
  val targetScore: Int,
  val currentBaselineScore: Int,
  val scoreGap: Int,
  val examDateEpochMs: Long?,
  val daysUntilExam: Int?,
  val intensity: PlanIntensity,
  val targetQuestionCount: Int,
  val targetVocabCount: Int,
  val totalEstimatedMinutes: Int,
  val tasks: List<DailyStudyTask>,
) {
  val completedTaskCount: Int get() = tasks.count { it.isCompleted }
  val progressFraction: Float
    get() = if (tasks.isEmpty()) 0f else (completedTaskCount.toFloat() / tasks.size.toFloat()).coerceIn(0f, 1f)
}

data class PlacementEvaluation(
  val correctCount: Int,
  val totalQuestions: Int,
  val score: Int,
  val levelCode: String,
  val levelLabelTr: String,
  val recommendedTargetScore: Int,
  val weakestCategories: List<YdsCategory>,
  val rationaleTr: String,
)

object StudyPlannerEngine {
  const val TASK_ID_QUIZ = "daily_quiz"
  const val TASK_ID_VOCAB = "daily_vocab"
  const val TASK_ID_REVIEW = "daily_review"

  private const val DAY_MS = 86_400_000L

  val PLACEMENT_20_BLUEPRINT: List<Pair<YdsCategory, Int>> = listOf(
    YdsCategory.VOCAB to 3,
    YdsCategory.GRAMMAR to 3,
    YdsCategory.CLOZE_TEST to 3,
    YdsCategory.SENTENCE_COMPLETION to 3,
    YdsCategory.TRANSLATION to 2,
    YdsCategory.READING to 2,
    YdsCategory.DIALOGUE to 1,
    YdsCategory.RESTATEMENT to 1,
    YdsCategory.PARAGRAPH_COMPLETION to 1,
    YdsCategory.IRRELEVANT_SENTENCE to 1,
  )

  fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
  }

  fun computeDaysUntilExam(examDateEpochMs: Long?, nowMs: Long = System.currentTimeMillis()): Int? {
    if (examDateEpochMs == null || examDateEpochMs <= 0L) return null
    val diffMs = examDateEpochMs - nowMs
    if (diffMs <= 0L) return 0
    return ceil(diffMs.toDouble() / DAY_MS.toDouble()).toInt().coerceAtLeast(1)
  }

  fun evaluatePlacement(
    correctCount: Int,
    totalQuestions: Int = 20,
    categoryCorrect: Map<YdsCategory, Int> = emptyMap(),
    categoryTotal: Map<YdsCategory, Int> = emptyMap(),
    daysUntilExam: Int? = null,
  ): PlacementEvaluation {
    val safeTotal = totalQuestions.coerceAtLeast(1)
    val safeCorrect = correctCount.coerceIn(0, safeTotal)
    // Exact user-requested formula: Puan = Doğru sayısı x 5 (0..100)
    val score = (safeCorrect * 5).coerceIn(0, 100)

    val (levelCode, levelLabel) = when {
      score < 45 -> "A2" to "Temel / Başlangıç Seviyesi"
      score < 60 -> "B1" to "Orta Altı Seviye"
      score < 75 -> "B2" to "Orta Üstü Seviye"
      score < 90 -> "C1" to "İleri Akademik Seviye"
      else -> "C2" to "Uzman Akademik Seviye"
    }

    val baseGain = when {
      score < 40 -> 20
      score < 55 -> 18
      score < 70 -> 15
      score < 85 -> 10
      score < 95 -> 5
      else -> 0
    }

    val timeAdjustedGain = when {
      daysUntilExam == null -> baseGain
      daysUntilExam <= 14 -> (baseGain * 0.45).roundToInt().coerceAtLeast(5)
      daysUntilExam <= 35 -> (baseGain * 0.75).roundToInt().coerceAtLeast(5)
      daysUntilExam >= 90 -> (baseGain + 5).coerceAtMost(25)
      else -> baseGain
    }

    val rawTarget = if (score >= 95) 100 else (score + timeAdjustedGain)
    val roundedTarget = (((rawTarget + 2) / 5) * 5).coerceIn(55, 100)
    val finalRecommendedTarget = if (score < 95 && roundedTarget <= score) {
      (((score + 5) / 5) * 5).coerceIn(55, 100)
    } else {
      roundedTarget
    }

    val weakest = categoryTotal.entries
      .filter { it.value > 0 }
      .map { (cat, total) ->
        val correct = categoryCorrect[cat] ?: 0
        val ratio = correct.toDouble() / total.toDouble()
        Triple(cat, ratio, total)
      }
      .filter { it.second < 0.75 }
      .sortedWith(compareBy<Triple<YdsCategory, Double, Int>> { it.second }.thenByDescending { it.third })
      .take(3)
      .map { it.first }

    val timeNote = when {
      daysUntilExam == null -> "Düzenli günlük çalışma planı ile"
      daysUntilExam <= 14 -> "Sınava $daysUntilExam gün gibi kısa bir süre kaldığı için"
      daysUntilExam <= 45 -> "Sınava kalan $daysUntilExam günde disiplinli çalışmayla"
      else -> "Önünüzdeki $daysUntilExam günlük hazırlık sürecinde"
    }
    val weakText = if (weakest.isNotEmpty()) {
      " Özellikle ${weakest.joinToString(", ") { it.shortTitle }} alanlarına odaklanmak puanınızı hızla yükseltecektir."
    } else {
      " Tüm alanlarda dengeli bir performans sergilediniz; hız ve tam deneme pratiğine odaklanın."
    }

    val rationale = "$safeCorrect doğru yanıtla $score puan ($levelCode) aldınız. " +
      "$timeNote ulaşılabilir ve gerçekçi hedef puanınız $finalRecommendedTarget olarak önerilir.$weakText"

    return PlacementEvaluation(
      correctCount = safeCorrect,
      totalQuestions = safeTotal,
      score = score,
      levelCode = levelCode,
      levelLabelTr = levelLabel,
      recommendedTargetScore = finalRecommendedTarget,
      weakestCategories = weakest,
      rationaleTr = rationale,
    )
  }

  fun buildDailyPlan(
    profile: UserProfile,
    estimatedYdsScore: Double,
    categoryAccuracyRatios: Map<YdsCategory, Pair<Int, Int>>,
    dueVocabCount: Int,
    activeMistakeCount: Int,
    manualCompletedTaskIds: Set<String>,
    todayQuestionsSolved: Int,
    nowMs: Long = System.currentTimeMillis(),
  ): DailyStudyPlan {
    val dateKey = todayDateKey(nowMs)
    val targetScore = profile.targetScore.toInt().coerceIn(50, 100)
    val baseline = when {
      estimatedYdsScore > 0.0 -> estimatedYdsScore.roundToInt()
      profile.lastPlacementScore != null -> profile.lastPlacementScore.toInt()
      else -> (targetScore - 15).coerceIn(45, 85)
    }
    val scoreGap = (targetScore - baseline).coerceAtLeast(0)
    val daysLeft = computeDaysUntilExam(profile.examDateEpochMs, nowMs)

    val intensity = when {
      daysLeft != null && daysLeft <= 14 -> PlanIntensity.FINAL_SPRINT
      (daysLeft != null && daysLeft <= 45 && scoreGap >= 15) || scoreGap >= 25 -> PlanIntensity.INTENSIVE
      scoreGap <= 5 && (daysLeft == null || daysLeft > 30) -> PlanIntensity.LIGHT
      else -> PlanIntensity.BALANCED
    }

    val targetQuestionCount = when (intensity) {
      PlanIntensity.LIGHT -> 15
      PlanIntensity.BALANCED -> 20
      PlanIntensity.INTENSIVE -> 30
      PlanIntensity.FINAL_SPRINT -> 40
    }
    val targetVocabCount = when (intensity) {
      PlanIntensity.LIGHT -> 10
      PlanIntensity.BALANCED -> 15
      PlanIntensity.INTENSIVE -> 20
      PlanIntensity.FINAL_SPRINT -> 20
    }

    val weakCategories = categoryAccuracyRatios.entries
      .filter { it.value.second > 0 }
      .sortedBy { (it.value.first.toDouble() / it.value.second.toDouble()) }
      .take(2)
      .map { it.key }
      .toSet()
      .ifEmpty { setOf(YdsCategory.VOCAB, YdsCategory.GRAMMAR, YdsCategory.CLOZE_TEST) }

    val weakNames = weakCategories.joinToString(" & ") { it.shortTitle }
    val quizMinutes = (targetQuestionCount * 1.4).roundToInt().coerceIn(15, 60)
    val vocabMinutes = if (targetVocabCount >= 20) 15 else 10
    val reviewMinutes = if (activeMistakeCount > 0) 12 else 15

    val quizTask = DailyStudyTask(
      id = TASK_ID_QUIZ,
      type = DailyTaskType.QUIZ,
      title = "$targetQuestionCount Odaklı YDS Sorusu Çöz",
      subtitle = "Öncelikli alanlar: $weakNames • Yaklaşık $quizMinutes dk",
      targetCount = targetQuestionCount,
      estimatedMinutes = quizMinutes,
      recommendedCategories = weakCategories,
      isAutoCompleted = todayQuestionsSolved >= targetQuestionCount,
      isManuallyCompleted = TASK_ID_QUIZ in manualCompletedTaskIds,
    )

    val vocabSubtitle = if (dueVocabCount > 0) {
      "$dueVocabCount tekrar bekleyen kart var • Kart veya Kelime Avı ($vocabMinutes dk)"
    } else {
      "En çok çıkan kelimeler ve phrasal verb tekrarı • $vocabMinutes dk"
    }
    val vocabTask = DailyStudyTask(
      id = TASK_ID_VOCAB,
      type = DailyTaskType.VOCAB,
      title = "$targetVocabCount YDS Kelime Kartı Çalış",
      subtitle = vocabSubtitle,
      targetCount = targetVocabCount,
      estimatedMinutes = vocabMinutes,
      isAutoCompleted = false,
      isManuallyCompleted = TASK_ID_VOCAB in manualCompletedTaskIds,
    )

    val reviewTask = if (activeMistakeCount > 0) {
      val mistakeGoal = activeMistakeCount.coerceAtMost(10)
      DailyStudyTask(
        id = TASK_ID_REVIEW,
        type = DailyTaskType.MISTAKES_OR_READING,
        title = "Yanlış Defterinden $mistakeGoal Soru Tekrar Et",
        subtitle = "Aktif $activeMistakeCount yanlış soruyu kapatarak netini artır • $reviewMinutes dk",
        targetCount = mistakeGoal,
        estimatedMinutes = reviewMinutes,
        isAutoCompleted = false,
        isManuallyCompleted = TASK_ID_REVIEW in manualCompletedTaskIds,
      )
    } else {
      DailyStudyTask(
        id = TASK_ID_REVIEW,
        type = DailyTaskType.MISTAKES_OR_READING,
        title = "1 Okuma veya Cloze Test Seti Çöz",
        subtitle = "YDS'de en yüksek ağırlıklı paragraf hızını koru • $reviewMinutes dk",
        targetCount = 8,
        estimatedMinutes = reviewMinutes,
        recommendedCategories = setOf(YdsCategory.READING, YdsCategory.CLOZE_TEST),
        isAutoCompleted = todayQuestionsSolved >= (targetQuestionCount + 8),
        isManuallyCompleted = TASK_ID_REVIEW in manualCompletedTaskIds,
      )
    }

    val tasks = listOf(quizTask, vocabTask, reviewTask)
    return DailyStudyPlan(
      dateKey = dateKey,
      targetScore = targetScore,
      currentBaselineScore = baseline,
      scoreGap = scoreGap,
      examDateEpochMs = profile.examDateEpochMs,
      daysUntilExam = daysLeft,
      intensity = intensity,
      targetQuestionCount = targetQuestionCount,
      targetVocabCount = targetVocabCount,
      totalEstimatedMinutes = tasks.sumOf { it.estimatedMinutes },
      tasks = tasks,
    )
  }
}

package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

fun String?.cleanOptional(): String? {
  val trimmed = this?.trim() ?: return null
  if (trimmed.isBlank() || trimmed.equals("null", ignoreCase = true)) return null
  return trimmed
}

enum class YdsCategory(
  val titleTr: String,
  val shortTitle: String,
  val officialMockCount: Int,
) {
  VOCAB("Kelime Bilgisi", "Kelime", 6),
  GRAMMAR("Dil Bilgisi (Gramer)", "Gramer", 10),
  CLOZE_TEST("Cloze Test", "Cloze", 10),
  SENTENCE_COMPLETION("Cümle Tamamlama", "Cümle Tam.", 10),
  TRANSLATION("Çeviri (İng-Tür / Tür-İng)", "Çeviri", 6),
  READING("Okuma Parçaları", "Okuma", 20),
  DIALOGUE("Diyalog Tamamlama", "Diyalog", 5),
  RESTATEMENT("Yakın Anlamlı Cümle", "Yakın Anlam", 4),
  PARAGRAPH_COMPLETION("Paragraf Tamamlama", "Paragraf", 4),
  IRRELEVANT_SENTENCE("Anlam Bütünlüğünü Bozan", "Anlam Bozan", 5);

  companion object {
    fun fromNameSafe(raw: String?): YdsCategory {
      return YdsCategoryClassifier.parseCategoryAlias(raw) ?: VOCAB
    }
  }
}

data class YdsQuestion(
  val id: String,
  val category: YdsCategory,
  val passageGroupId: String? = null,
  val passage: String? = null,
  val stem: String,
  val examTag: String = "",
  val realOsym: Boolean = false,
  val options: List<String>,
  val correctIndex: Int,
  val explanation: String = "",
  val sourceLabel: String = "YDS Kampı Arşivi",
) {
  fun cleanPassage(): String? = passage.cleanOptional()

  fun cleanExamTag(): String = examTag.cleanOptional().orEmpty()

  fun cleanExplanation(): String = explanation.cleanOptional().orEmpty()

  fun displayStem(): String {
    val p = cleanPassage()
    val raw = stem.cleanOptional().orEmpty()
    val cleanBase = if (p != null) {
      val normP = p.replace(Regex("\\s+"), " ").trim()
      val normS = raw.replace(Regex("\\s+"), " ").trim()
      val prefixSample = normP.take(65)
      val isDuplicate = normS.isBlank() ||
        normS.equals(normP, ignoreCase = true) ||
        (prefixSample.length >= 30 && normS.contains(prefixSample, ignoreCase = true)) ||
        (normS.length >= 60 && normP.contains(normS.take(60), ignoreCase = true))

      if (isDuplicate) {
        if (category == YdsCategory.CLOZE_TEST) {
          val blankMatch = Regex("\\((\\d+)\\)\\s*-{2,}").find(p)
          val num = blankMatch?.groupValues?.getOrNull(1)
          if (num != null) {
            "Parçadaki $num numaralı boşluğa anlam ve dilbilgisi bakımından uygun düşen seçeneği bulunuz."
          } else {
            "Parçadaki boşluğa anlam ve dilbilgisi bakımından en uygun seçeneği bulunuz."
          }
        } else {
          "Yukarıdaki parçaya göre doğru seçeneği bulunuz."
        }
      } else {
        raw
      }
    } else {
      raw.ifBlank {
        if (category == YdsCategory.CLOZE_TEST) {
          "Parçadaki boşluğa uygun düşen seçeneği bulunuz."
        } else {
          "Doğru seçeneği bulunuz."
        }
      }
    }
    return cleanBase
  }

  fun formattedStem(): String {
    val base = displayStem()
    val tag = cleanExamTag()
    return if (realOsym && tag.isNotBlank() && !base.contains("($tag)")) {
      "$base ($tag)"
    } else {
      base
    }
  }
}

enum class VocabStatus(val labelTr: String) {
  NEW("Yeni"),
  REVIEW("Tekrar Edilecek"),
  LEARNED("Öğrenildi");

  companion object {
    fun fromNameSafe(raw: String?): VocabStatus {
      return entries.firstOrNull { it.name == raw } ?: NEW
    }
  }
}

enum class VocabDeck(
  val titleTr: String,
  val shortTitle: String,
  val badgeLabel: String,
  val assetFileName: String,
) {
  CORE_200(
    titleTr = "En Çok Çıkan 200 Kelime",
    shortTitle = "200 Kelime",
    badgeLabel = "Kelime",
    assetFileName = "yds_vocab.json",
  ),
  PHRASAL_100(
    titleTr = "En Çok Çıkan 100 Phrasal Verb",
    shortTitle = "100 Phrasal",
    badgeLabel = "Phrasal Verb",
    assetFileName = "yds_phrasal_verbs.json",
  ),
  CONJUNCTIONS_50(
    titleTr = "En Çok Çıkan 50 Bağlaç",
    shortTitle = "50 Bağlaç",
    badgeLabel = "Bağlaç",
    assetFileName = "yds_conjunctions.json",
  ),
  PREPOSITIONS(
    titleTr = "Preposition Kullanım Alanları",
    shortTitle = "Preposition",
    badgeLabel = "Preposition",
    assetFileName = "yds_prepositions.json",
  );
}

data class VocabCard(
  val id: String,
  val word: String,
  val partOfSpeech: String,
  val frequencyRank: Int,
  val frequencyTier: String,
  val turkishMeaning: String,
  val synonyms: List<String>,
  val exampleEn: String,
  val exampleTr: String,
  val deck: VocabDeck = VocabDeck.CORE_200,
  val usageNote: String = "",
)

data class VocabCardWithProgress(
  val card: VocabCard,
  val status: VocabStatus,
  val reviewCount: Int,
  val intervalDays: Int,
  val nextReviewEpochMs: Long,
) {
  fun isDue(nowMs: Long = System.currentTimeMillis()): Boolean {
    return status == VocabStatus.REVIEW && nextReviewEpochMs <= nowMs
  }
}

enum class ExamMode(val titleTr: String) {
  MOCK_80("Deneme Sınavı (80 Soru)"),
  PLACEMENT_20("Seviye Tespit Sınavı (20 Soru)"),
  CUSTOM("Özelleştirilebilir Test"),
  MISTAKE_REVIEW("Yanlış Soru Tekrarı");

  companion object {
    fun fromNameSafe(raw: String?): ExamMode {
      return entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
  }
}

enum class FeedbackMode(val titleTr: String, val subtitleTr: String) {
  INSTANT("Anında Geri Bildirim", "Şık seçer seçmez doğru cevap ve açıklama gösterilir"),
  END_OF_EXAM("Test Sonu Sonuç", "Testi bitirince sonuç hesaplanır, önceki sorulara dönülebilir"),
}

enum class QuestionSourceFilter(val labelTr: String) {
  ALL("Tüm Sorular"),
  PDF_ONLY("Sadece PDF"),
  OSYM_ONLY("Sadece ÖSYM Etiketli"),
  CUSTOM_ONLY("PDF & AI Havuzu"),
}

data class ExamConfig(
  val mode: ExamMode,
  val title: String,
  val categories: Set<YdsCategory>,
  val questionCount: Int,
  val durationMinutes: Int?,
  val feedbackMode: FeedbackMode,
  val sourceFilter: QuestionSourceFilter = QuestionSourceFilter.ALL,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val targetScore: Long = 80L,
  val reminderEnabled: Boolean = true,
  val reminderHour: Long = 20L,
  val reminderMinute: Long = 0L,
  val reminderIntervalDays: Long = 1L,
  val dailyStreak: Long = 0L,
  val lastStudyDay: String? = null,
  val examDateEpochMs: Long? = null,
  val dailyPlanEnabled: Boolean = true,
  val dailyPlanHour: Long = 19L,
  val dailyPlanMinute: Long = 0L,
  val lastPlacementScore: Long? = null,
  val recommendedTargetScore: Long? = null,
  val readArticleIds: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(uid: String): Map<String, Any> {
    return buildMap {
      put("userId", uid)
      put("displayName", displayName.ifBlank { "YDS Adayı" }.take(80))
      put("targetScore", targetScore.coerceIn(50L, 100L))
      put("reminderEnabled", reminderEnabled)
      put("reminderHour", reminderHour.coerceIn(0L, 23L))
      put("reminderMinute", reminderMinute.coerceIn(0L, 59L))
      put("reminderIntervalDays", reminderIntervalDays.coerceIn(1L, 7L))
      put("dailyStreak", dailyStreak.coerceIn(0L, 10000L))
      lastStudyDay?.take(20)?.let { put("lastStudyDay", it) }
      examDateEpochMs?.takeIf { it >= 0L }?.let { put("examDateEpochMs", it) }
      put("dailyPlanEnabled", dailyPlanEnabled)
      put("dailyPlanHour", dailyPlanHour.coerceIn(0L, 23L))
      put("dailyPlanMinute", dailyPlanMinute.coerceIn(0L, 59L))
      lastPlacementScore?.let { put("lastPlacementScore", it.coerceIn(0L, 100L)) }
      recommendedTargetScore?.let { put("recommendedTargetScore", it.coerceIn(50L, 100L)) }
      val safeReadIds = readArticleIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(500)
      if (safeReadIds.isNotEmpty()) {
        put("readArticleIds", safeReadIds)
      }
      put("createdAt", FieldValue.serverTimestamp())
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }
}

@Keep
@IgnoreExtraProperties
data class DailyTaskLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val dateKey: String = "",
  val completedTaskIds: List<String> = emptyList(),
  val targetQuestionCount: Long = 20L,
  val targetVocabCount: Long = 15L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(uid: String): Map<String, Any> {
    return mapOf(
      "userId" to uid,
      "dateKey" to dateKey.take(10),
      "completedTaskIds" to completedTaskIds.distinct().take(10),
      "targetQuestionCount" to targetQuestionCount.coerceIn(5L, 100L),
      "targetVocabCount" to targetVocabCount.coerceIn(5L, 100L),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
  }
}

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
  @DocumentId val id: String = "",
  val userId: String = "",
  val mode: String = ExamMode.CUSTOM.name,
  val title: String = "",
  val totalQuestions: Long = 0L,
  val correctCount: Long = 0L,
  val wrongCount: Long = 0L,
  val blankCount: Long = 0L,
  val score: Double = 0.0,
  val durationSeconds: Long = 0L,
  val categoryCorrect: Map<String, Long> = emptyMap(),
  val categoryTotal: Map<String, Long> = emptyMap(),
  val pinnedToActive: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(uid: String): Map<String, Any> {
    return mapOf(
      "userId" to uid,
      "mode" to mode,
      "title" to title.ifBlank { "YDS Testi" }.take(120),
      "totalQuestions" to totalQuestions.coerceIn(1L, 80L),
      "correctCount" to correctCount.coerceIn(0L, totalQuestions.coerceIn(1L, 80L)),
      "wrongCount" to wrongCount.coerceIn(0L, totalQuestions.coerceIn(1L, 80L)),
      "blankCount" to blankCount.coerceIn(0L, totalQuestions.coerceIn(1L, 80L)),
      "score" to score.coerceIn(0.0, 100.0),
      "durationSeconds" to durationSeconds.coerceIn(0L, 36000L),
      "categoryCorrect" to categoryCorrect,
      "categoryTotal" to categoryTotal,
      "pinnedToActive" to pinnedToActive,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
  }
}

data class PartitionedExamAttempts(
  val activeAttempts: List<ExamAttempt>,
  val archivedAttempts: List<ExamAttempt>,
)

object ExamHistoryArchivePolicy {
  const val ACTIVE_RECENT_LIMIT = 5

  /**
   * Partitions newest-first exam attempts into:
   * - Active list: recalled/pinned tests at top + newest [recentLimit] unpinned tests
   * - Archive list: all remaining older unpinned tests beyond [recentLimit]
   */
  fun partition(
    attemptsNewestFirst: List<ExamAttempt>,
    recentLimit: Int = ACTIVE_RECENT_LIMIT,
  ): PartitionedExamAttempts {
    val safeLimit = recentLimit.coerceAtLeast(1)
    val pinned = attemptsNewestFirst.filter { it.pinnedToActive }
    val unpinned = attemptsNewestFirst.filterNot { it.pinnedToActive }
    val recentUnpinned = unpinned.take(safeLimit)
    val archived = unpinned.drop(safeLimit)
    return PartitionedExamAttempts(
      activeAttempts = pinned + recentUnpinned,
      archivedAttempts = archived,
    )
  }
}

@Keep
@IgnoreExtraProperties
data class MistakeRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val questionId: String = "",
  val category: String = YdsCategory.VOCAB.name,
  val passage: String? = null,
  val stem: String = "",
  val examTag: String? = null,
  val options: List<String> = emptyList(),
  val correctIndex: Long = 0L,
  val selectedIndex: Long = 0L,
  val explanation: String? = null,
  val wrongCount: Long = 1L,
  val resolved: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toQuestion(): YdsQuestion {
    val safeOptions = if (options.size == 5) options else List(5) { idx -> options.getOrElse(idx) { "${'A' + idx})" } }
    val cleanTag = examTag.cleanOptional().orEmpty()
    val raw = YdsQuestion(
      id = questionId.ifBlank { id },
      category = YdsCategory.fromNameSafe(category),
      passage = passage.cleanOptional(),
      stem = stem.cleanOptional().orEmpty(),
      examTag = cleanTag,
      realOsym = cleanTag.isNotBlank(),
      options = safeOptions,
      correctIndex = correctIndex.toInt().coerceIn(0, 4),
      explanation = explanation.cleanOptional().orEmpty(),
      sourceLabel = "Yanlış Defteri",
    )
    return YdsCategoryClassifier.repairQuestionStructure(raw)
  }
}

@Keep
@IgnoreExtraProperties
data class VocabProgress(
  @DocumentId val id: String = "",
  val userId: String = "",
  val cardId: String = "",
  val word: String = "",
  val status: String = VocabStatus.NEW.name,
  val reviewCount: Long = 0L,
  val intervalDays: Long = 0L,
  val nextReviewEpochMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomQuestion(
  @DocumentId val id: String = "",
  val userId: String = "",
  val category: String = YdsCategory.VOCAB.name,
  val passageGroupId: String? = null,
  val passage: String? = null,
  val stem: String = "",
  val examTag: String? = null,
  val realOsym: Boolean = false,
  val options: List<String> = emptyList(),
  val correctIndex: Long = 0L,
  val explanation: String? = null,
  val sourceLabel: String = "PDF İçe Aktarma",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toYdsQuestion(): YdsQuestion {
    val safeOptions = if (options.size == 5) options else List(5) { idx -> options.getOrElse(idx) { "${'A' + idx})" } }
    val cleanTag = examTag.cleanOptional().orEmpty()
    val cleanPass = passage.cleanOptional()
    val cleanStem = stem.cleanOptional().orEmpty()
    val rawQuestion = YdsQuestion(
      id = id,
      category = YdsCategory.fromNameSafe(category),
      passageGroupId = passageGroupId.cleanOptional(),
      passage = cleanPass,
      stem = cleanStem,
      examTag = cleanTag,
      realOsym = realOsym && cleanTag.isNotBlank(),
      options = safeOptions,
      correctIndex = correctIndex.toInt().coerceIn(0, 4),
      explanation = explanation.cleanOptional().orEmpty(),
      sourceLabel = sourceLabel.cleanOptional() ?: "Yapay Zeka Havuzu",
    )
    return YdsCategoryClassifier.repairQuestionStructure(rawQuestion)
  }

  fun toValidYdsQuestionOrNull(): YdsQuestion? {
    val repaired = toYdsQuestion()
    return repaired.takeIf { YdsCategoryClassifier.isStructurallyValid(it) }
  }
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState {
  data object Idle : AiTaskState
  data class Loading(val message: String = "İşleniyor...") : AiTaskState
  data class Success(val message: String) : AiTaskState
  data class Error(val message: String) : AiTaskState
}

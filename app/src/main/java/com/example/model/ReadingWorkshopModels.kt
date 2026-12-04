package com.example.model

enum class ReadingLevel(
  val code: String,
  val labelTr: String,
  val targetBandTr: String,
  val descriptionTr: String,
) {
  B1(
    code = "B1",
    labelTr = "Temel Akademik",
    targetBandTr = "55–65 Puan",
    descriptionTr = "Net cümle yapıları, temel bağlaçlar ve sık çıkan akademik fiiller",
  ),
  B2(
    code = "B2",
    labelTr = "YDS Standart",
    targetBandTr = "65–80 Puan",
    descriptionTr = "Sıfat/zarf cümlecikleri, kısaltmalar ve gerçek YDS paragraf yoğunluğu",
  ),
  C1(
    code = "C1",
    labelTr = "İleri Akademik",
    targetBandTr = "80–95+ Puan",
    descriptionTr = "Yoğun akademik üslup, devrik yapılar, üst düzey çıkarım ve terimler",
  ),
}

enum class ReadingDomain(val labelTr: String) {
  HEALTH("Tıp & Sağlık"),
  TECH("Bilim & Teknoloji"),
  PSYCHOLOGY("Psikoloji & Toplum"),
  ENVIRONMENT("Çevre & İklim"),
  HISTORY("Tarih & Arkeoloji"),
  ECONOMICS("Ekonomi & Politika"),
}

enum class SentenceChunkRole(val labelTr: String) {
  CONNECTOR("Bağlaç / Geçiş"),
  SUBJECT("Özne"),
  VERB("Yüklem / Fiil"),
  CLAUSE("Yan Cümle"),
  MODIFIER("Zarf / Edat Öbeği"),
}

data class SentenceChunk(
  val text: String,
  val role: SentenceChunkRole,
  val noteTr: String,
)

data class ReadingVocabItem(
  val word: String,
  val partOfSpeech: String,
  val meaningTr: String,
  val synonyms: List<String>,
  val academicNote: String,
)

data class ReadingSentence(
  val index: Int,
  val english: String,
  val turkishTranslation: String,
  val grammarPattern: String,
  val chunks: List<SentenceChunk>,
  val keyTerms: List<ReadingVocabItem>,
)

data class ReadingCheckQuestion(
  val id: String,
  val questionTypeTr: String,
  val stem: String,
  val options: List<String>,
  val correctIndex: Int,
  val explanationTr: String,
)

data class ReadingArticle(
  val id: String,
  val title: String,
  val subtitleTr: String,
  val level: ReadingLevel,
  val domain: ReadingDomain,
  val estimatedMinutes: Int,
  val ydsStrategyTipTr: String,
  val sentences: List<ReadingSentence>,
  val comprehensionQuestions: List<ReadingCheckQuestion>,
  val isAiGenerated: Boolean = false,
) {
  val wordCount: Int
    get() = sentences.sumOf { s -> s.english.split(Regex("\\s+")).count { it.isNotBlank() } }

  val allVocabulary: List<ReadingVocabItem>
    get() = sentences
      .flatMap { it.keyTerms }
      .distinctBy { it.word.trim().lowercase() }
}

const val READING_REFILL_PER_LEVEL = 10

data class ReadingRefillQueue(
  val remainingB1: Int = 0,
  val remainingB2: Int = 0,
  val remainingC1: Int = 0,
) {
  val totalRemaining: Int
    get() = remainingB1.coerceAtLeast(0) + remainingB2.coerceAtLeast(0) + remainingC1.coerceAtLeast(0)

  val isEmpty: Boolean
    get() = totalRemaining == 0

  fun remainingFor(level: ReadingLevel): Int = when (level) {
    ReadingLevel.B1 -> remainingB1.coerceAtLeast(0)
    ReadingLevel.B2 -> remainingB2.coerceAtLeast(0)
    ReadingLevel.C1 -> remainingC1.coerceAtLeast(0)
  }

  fun decrement(level: ReadingLevel): ReadingRefillQueue = when (level) {
    ReadingLevel.B1 -> copy(remainingB1 = (remainingB1 - 1).coerceAtLeast(0))
    ReadingLevel.B2 -> copy(remainingB2 = (remainingB2 - 1).coerceAtLeast(0))
    ReadingLevel.C1 -> copy(remainingC1 = (remainingC1 - 1).coerceAtLeast(0))
  }

  fun nextLevelAndDomain(stepIndex: Int): Pair<ReadingLevel, ReadingDomain>? {
    if (isEmpty) return null
    val levels = ReadingLevel.entries
    val startIdx = Math.floorMod(stepIndex, levels.size)
    val chosenLevel = (0 until levels.size)
      .map { offset -> levels[(startIdx + offset) % levels.size] }
      .firstOrNull { remainingFor(it) > 0 }
      ?: return null
    val domains = ReadingDomain.entries
    val domainIdx = Math.floorMod((stepIndex / levels.size) + chosenLevel.ordinal * 2, domains.size)
    return chosenLevel to domains[domainIdx]
  }
}

object ReadingRefillPlanner {
  fun fullWave(perLevel: Int = READING_REFILL_PER_LEVEL): ReadingRefillQueue {
    val safe = perLevel.coerceAtLeast(0)
    return ReadingRefillQueue(
      remainingB1 = safe,
      remainingB2 = safe,
      remainingC1 = safe,
    )
  }

  fun shouldTriggerNewRefillWave(
    allArticles: List<ReadingArticle>,
    readArticleIds: Set<String>,
    existingQueue: ReadingRefillQueue,
  ): Boolean {
    if (!existingQueue.isEmpty) return false
    if (allArticles.isEmpty()) return false
    return allArticles.all { it.id in readArticleIds }
  }
}


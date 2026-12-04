package com.example.data

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.model.ReadingArticle
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.model.SentenceChunkRole
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiRepo"
private const val MODEL_PRIMARY = "gemini-3.8-flash"
private const val MODEL_LITE = "gemini-3.5-flash-lite"
private const val PDF_PAGES_PER_BATCH = 2

data class AiExplanationResult(
  val summary: String,
  val grammarOrVocabRule: String,
  val distractorNote: String,
)

data class AiQuestionRepairResult(
  val repairedQuestion: YdsQuestion,
  val changeSummary: String,
  val hadError: Boolean,
)

data class AiSentenceAnalysisResult(
  val translationStrategy: String,
  val syntaxBreakdown: String,
  val ydsExamTip: String,
  val keyPhraseNotes: String,
)

class QuotaExhaustedException(
  message: String,
  cause: Throwable? = null,
) : Exception(message, cause)

class GeminiAiRepository {

  private val explanationSchema = Schema.obj(
    properties = mapOf(
      "summary" to Schema.string(description = "Doğru cevabın net Türkçe özeti"),
      "grammarOrVocabRule" to Schema.string(description = "Sorunun test ettiği dilbilgisi, bağlaç veya kelime kuralı"),
      "distractorNote" to Schema.string(description = "Çeldirici şıkların neden elendiği"),
    )
  )

  private val questionArraySchema = Schema.obj(
    properties = mapOf(
      "questions" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "category" to Schema.enumeration(
              values = YdsCategory.entries.map { it.name },
              description = "YDS soru kategorisi",
            ),
            "passage" to Schema.string(description = "Varsa okuma veya cloze metni", nullable = true),
            "stem" to Schema.string(description = "Soru kökü metni"),
            "examTag" to Schema.string(description = "Gerçek ÖSYM sınav yılı ve adı (örn. 2025 Sonbahar YDS), yoksa boş string", nullable = true),
            "realOsym" to Schema.boolean(description = "Gerçek ÖSYM sınav sorusu ise true"),
            "options" to Schema.array(items = Schema.string(), description = "A-E arası tam 5 seçenek"),
            "correctIndex" to Schema.integer(description = "Doğru seçeneğin 0-4 arası indeksi"),
            "explanation" to Schema.string(description = "Kısa Türkçe çözüm açıklaması"),
          ),
          optionalProperties = listOf("passage", "examTag"),
        ),
        description = "Üretilen YDS soruları listesi",
      )
    )
  )

  private val pdfQuestionArraySchema = Schema.obj(
    properties = mapOf(
      "questions" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "questionNumber" to Schema.integer(description = "PDF sayfasında yazan soru numarası, yoksa 0", nullable = true),
            "category" to Schema.enumeration(
              values = YdsCategory.entries.map { it.name },
              description = "YDS soru kategorisi",
            ),
            "passage" to Schema.string(description = "Varsa okuma veya cloze metni (birebir orijinal metin)", nullable = true),
            "stem" to Schema.string(description = "Sorunun PDF'teki birebir orijinal soru kökü"),
            "examTag" to Schema.string(description = "Sadece gerçek ÖSYM sınavıysa sınav adı ve yılı (örn. 2024 İlkbahar YDS), yoksa boş string", nullable = true),
            "realOsym" to Schema.boolean(description = "Sadece gerçek ÖSYM sınav sorusu ise true"),
            "options" to Schema.array(items = Schema.string(), description = "A-E arası birebir tam 5 seçenek"),
            "correctIndex" to Schema.integer(description = "Doğru seçeneğin 0 (A) ile 4 (E) arası indeksi"),
            "answerFoundOnPage" to Schema.boolean(description = "Doğru cevap bu sayfalarda açıkça yazıyorsa veya işaretliyse true", nullable = true),
            "explanation" to Schema.string(description = "Kısa Türkçe çözüm notu"),
          ),
          optionalProperties = listOf("questionNumber", "passage", "examTag", "answerFoundOnPage"),
        ),
        description = "Sayfalardan birebir çıkarılan TÜM çoktan seçmeli sorular",
      )
    )
  )

  private val answerKeySchema = Schema.obj(
    properties = mapOf(
      "examTag" to Schema.string(description = "Sadece gerçek ÖSYM sınav kitapçığıysa sınav yılı ve adı, değilse boş string", nullable = true),
      "realOsym" to Schema.boolean(description = "Gerçek ÖSYM sınav kitapçığıysa true"),
      "answers" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "questionNumber" to Schema.integer(description = "Soru numarası"),
            "correctLetter" to Schema.string(description = "Doğru şık harfi: A, B, C, D veya E"),
          ),
        ),
        description = "Cevap anahtarı tablosu varsa soru numarası ve doğru harf çiftleri",
      ),
    ),
    optionalProperties = listOf("examTag"),
  )

  private val sentenceAnalysisSchema = Schema.obj(
    properties = mapOf(
      "translationStrategy" to Schema.string(description = "Cümleyi Türkçeye doğru çevirme sırası ve ana fiil/özne ilişkisi"),
      "syntaxBreakdown" to Schema.string(description = "Cümledeki yan cümlecikler, kısaltmalar, zaman/çatı ve bağlaçların kısa analizi"),
      "ydsExamTip" to Schema.string(description = "Bu cümle yapısının YDS'de hangi soru tiplerinde (çeviri, bağlaç, kısaltma, anlam) nasıl sorulabileceği"),
      "keyPhraseNotes" to Schema.string(description = "Cümledeki akademik kalıplar, edat kullanımları ve önemli eş anlamlılar"),
    )
  )

  private val explanationModels: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_PRIMARY, MODEL_LITE).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = explanationSchema
        },
      )
    }
  }

  private val readingArticleSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string(description = "Özgün akademik İngilizce başlık (en fazla 100 karakter)"),
      "subtitleTr" to Schema.string(description = "Metnin konusunu özetleyen kısa Türkçe alt başlık"),
      "domain" to Schema.enumeration(
        values = ReadingDomain.entries.map { it.name },
        description = "Akademik alan",
      ),
      "estimatedMinutes" to Schema.integer(description = "Tahmini okuma ve analiz süresi (3 ile 10 dakika arası)"),
      "ydsStrategyTipTr" to Schema.string(description = "Bu metni ve benzeri YDS paragraflarını çözerken uygulanacak pratik Türkçe strateji notu"),
      "sentences" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "english" to Schema.string(description = "Akademik İngilizce cümle"),
            "turkishTranslation" to Schema.string(description = "Cümlenin akıcı ve birebir akademik Türkçe çevirisi"),
            "grammarPattern" to Schema.string(description = "Cümlede öne çıkan YDS dilbilgisi/bağlaç kalıbının kısa Türkçe açıklaması"),
            "chunks" to Schema.array(
              items = Schema.obj(
                properties = mapOf(
                  "text" to Schema.string(description = "Cümleden alınan öğe/ifade öbeği"),
                  "role" to Schema.enumeration(
                    values = SentenceChunkRole.entries.map { it.name },
                    description = "Öğenin cümledeki görevi",
                  ),
                  "noteTr" to Schema.string(description = "Öğenin kısa Türkçe işlev açıklaması"),
                ),
              ),
              description = "Cümlenin 2-4 temel yapısal öğesi",
            ),
            "keyTerms" to Schema.array(
              items = Schema.obj(
                properties = mapOf(
                  "word" to Schema.string(description = "Cümlede geçen önemli YDS akademik kelimesi veya kalıbı"),
                  "partOfSpeech" to Schema.string(description = "Sözcük türü kısaltması: v., n., adj., adv., prep., conj."),
                  "meaningTr" to Schema.string(description = "Net Türkçe anlamı"),
                  "synonyms" to Schema.array(
                    items = Schema.string(),
                    description = "2-3 İngilizce eş anlamlı",
                  ),
                  "academicNote" to Schema.string(description = "YDS sınavında kullanım/edat veya bağlam notu"),
                ),
              ),
              description = "Cümleden seçilen 2-3 önemli akademik kelime",
            ),
          ),
        ),
        description = "Bütünlüklü akademik metni oluşturan 4-6 cümle",
      ),
      "comprehensionQuestions" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "questionTypeTr" to Schema.string(description = "Soru türü: Ana Fikir, Çıkarım, Detay veya Yazar Tutumu"),
            "stem" to Schema.string(description = "ÖSYM YDS formatında İngilizce okuma anlama soru kökü"),
            "options" to Schema.array(
              items = Schema.string(),
              description = "A) .. E) formatında tam 5 İngilizce seçenek",
            ),
            "correctIndex" to Schema.integer(description = "Doğru seçeneğin 0-4 arası indeksi"),
            "explanationTr" to Schema.string(description = "Doğru şıkkın metne dayalı kısa Türkçe açıklaması"),
          ),
        ),
        description = "Parçaya bağlı tam 2 adet YDS okuma anlama kontrol sorusu",
      ),
    ),
  )

  private val sentenceAnalysisModels: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_PRIMARY, MODEL_LITE).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = sentenceAnalysisSchema
        },
      )
    }
  }

  private val readingArticleModels: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_LITE, MODEL_PRIMARY).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = readingArticleSchema
          temperature = 0.55f
          maxOutputTokens = 8192
        },
      )
    }
  }

  private val questionModelsForBulk: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_LITE, MODEL_PRIMARY).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = questionArraySchema
        },
      )
    }
  }

  private val questionModelsForPdf: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_PRIMARY, MODEL_LITE).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = pdfQuestionArraySchema
          temperature = 0.1f
          maxOutputTokens = 16384
        },
      )
    }
  }

  private val repairQuestionSchema = Schema.obj(
    properties = mapOf(
      "hadError" to Schema.boolean(description = "Soruda kategori, yazım, paragraf veya cevap anahtarı hatası tespit edilip düzeltildiyse true"),
      "changeSummary" to Schema.string(description = "Yapılan düzeltmelerin veya doğrulamanın 1-2 cümlelik net Türkçe özeti"),
      "category" to Schema.enumeration(
        values = YdsCategory.entries.map { it.name },
        description = "Sorunun doğru YDS kategorisi",
      ),
      "passage" to Schema.string(description = "Varsa düzeltilmiş okuma, cloze, paragraf veya (I)-(V) anlam bozan metni; gerekmiyorsa boş bırak", nullable = true),
      "stem" to Schema.string(description = "Düzeltilmiş soru kökü"),
      "options" to Schema.array(items = Schema.string(), description = "A) .. E) formatında düzeltilmiş tam 5 seçenek"),
      "correctIndex" to Schema.integer(description = "Doğrulanmış doğru şıkkın 0 (A) ile 4 (E) arası indeksi"),
      "explanation" to Schema.string(description = "Düzeltilmiş sorunun net Türkçe çözüm açıklaması"),
    ),
    optionalProperties = listOf("passage"),
  )

  private val repairModels: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_PRIMARY, MODEL_LITE).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = repairQuestionSchema
          temperature = 0.1f
          maxOutputTokens = 8192
        },
      )
    }
  }

  private val answerKeyModels: List<Pair<String, GenerativeModel>> by lazy {
    listOf(MODEL_LITE, MODEL_PRIMARY).map { modelName ->
      modelName to Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
          responseMimeType = "application/json"
          responseSchema = answerKeySchema
          temperature = 0.0f
          maxOutputTokens = 8192
        },
      )
    }
  }

  suspend fun explainQuestion(
    question: YdsQuestion,
    selectedIndex: Int?,
  ): Result<AiExplanationResult> {
    return try {
      val selectedText = selectedIndex?.let { idx ->
        question.options.getOrNull(idx)
      } ?: "Boş bırakıldı"
      val correctText = question.options.getOrNull(question.correctIndex) ?: ""
      val prompt = buildString {
        appendLine("Sen deneyimli bir YDS eğitmenisin. Aşağıdaki YDS sorusunu Türkçe olarak açıkla.")
        appendLine("Kategori: ${question.category.titleTr}")
        if (!question.passage.isNullOrBlank()) {
          appendLine("Parça: ${question.passage}")
        }
        appendLine("Soru: ${question.formattedStem()}")
        question.options.forEach { appendLine(it) }
        appendLine("Doğru Şık: $correctText")
        appendLine("Adayın Seçimi: $selectedText")
      }
      val jsonStr = executeTextWithFallback(explanationModels, prompt)
      val json = JSONObject(jsonStr)
      Result.success(
        AiExplanationResult(
          summary = json.optString("summary"),
          grammarOrVocabRule = json.optString("grammarOrVocabRule"),
          distractorNote = json.optString("distractorNote"),
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Explanation failed", e)
      Result.failure(toFriendlyException(e, "Yapay zeka açıklaması alınamadı."))
    }
  }

  suspend fun analyzeReadingSentence(
    articleTitle: String,
    levelLabel: String,
    sentenceEn: String,
    passageContext: String,
  ): Result<AiSentenceAnalysisResult> {
    return try {
      val prompt = buildString {
        appendLine("Sen deneyimli bir YDS okuma ve çeviri eğitmenisin.")
        appendLine("Aşağıdaki akademik İngilizce cümleyi YDS'ye hazırlanan bir aday için net, anlaşılır ve pratik şekilde Türkçe analiz et.")
        appendLine("Metin Başlığı: $articleTitle ($levelLabel)")
        if (passageContext.isNotBlank()) {
          appendLine("Metin Bağlamı: ${passageContext.take(650)}")
        }
        appendLine("Analiz Edilecek Cümle: $sentenceEn")
      }
      val jsonStr = executeTextWithFallback(sentenceAnalysisModels, prompt)
      val json = JSONObject(jsonStr)
      Result.success(
        AiSentenceAnalysisResult(
          translationStrategy = json.optString("translationStrategy"),
          syntaxBreakdown = json.optString("syntaxBreakdown"),
          ydsExamTip = json.optString("ydsExamTip"),
          keyPhraseNotes = json.optString("keyPhraseNotes"),
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Sentence analysis failed", e)
      Result.failure(toFriendlyException(e, "Yapay zeka cümle analizi alınamadı."))
    }
  }

  suspend fun generateReadingArticle(
    level: ReadingLevel,
    preferredDomain: ReadingDomain,
    existingTitles: List<String>,
  ): Result<ReadingArticle> {
    return try {
      val levelSpec = when (level) {
        ReadingLevel.B1 -> "CEFR B1 (YDS 55-65 puan bandı): 4-5 net ve akıcı akademik cümle (toplam ~95-130 kelime), temel bağlaçlar (although, because, therefore, while) ve yüksek frekanslı akademik fiiller."
        ReadingLevel.B2 -> "CEFR B2 (YDS 65-80 puan bandı): 5 özgün YDS standardında akademik cümle (toplam ~125-165 kelime), sıfat/zarf cümlecikleri, participle kısaltmaları ve gerçek YDS paragraf yoğunluğu."
        ReadingLevel.C1 -> "CEFR C1 (YDS 80-95+ puan bandı): 5-6 üst düzey akademik cümle (toplam ~150-200 kelime), devrik yapılar, nüanslı akademik bağlaçlar (notwithstanding, insofar as, albeit) ve ileri çıkarım gerektiren üslup."
      }
      val avoidTitlesBlock = if (existingTitles.isNotEmpty()) {
        val sample = existingTitles.takeLast(35).joinToString(" | ")
        "\nTEKRAR YASAĞI: Aşağıdaki mevcut başlık ve konulardan tamamen farklı, yeni bir konu seç:\n$sample"
      } else {
        ""
      }
      val q1Target = (0..4).random()
      val q2Target = ((q1Target + (1..4).random()) % 5)
      val prompt = """
        Sen deneyimli bir ÖSYM YDS akademik İngilizce metin yazarı ve eğitmenisin.
        Okuma Atölyesi için tek bir özgün, bütünlüklü akademik İngilizce okuma parçası ve eksiksiz cümle/kelime analizi üret.

        HEDEF SEVİYE: ${level.code} — $levelSpec
        HEDEF ALAN: ${preferredDomain.name} (${preferredDomain.labelTr})
        $avoidTitlesBlock

        ZORUNLU KALİTE KURALLARI:
        1. Parçanın tüm cümleleri tek bir tutarlı akademik makale paragrafı oluşturmalı; her cümlenin akıcı Türkçe çevirisi (turkishTranslation) ve öne çıkan YDS dilbilgisi/bağlaç kalıbı (grammarPattern) eksiksiz olmalı.
        2. Her cümle için 2-4 adet yapısal öğe (chunks: CONNECTOR, SUBJECT, VERB, CLAUSE, MODIFIER) ve o cümlede gerçekten geçen 2-3 önemli YDS akademik kelimesi (keyTerms) ekle.
        3. Parçanın sonunda ÖSYM YDS formatında tam 2 adet okuma anlama sorusu (comprehensionQuestions) üret. Her soruda A) .. E) formatında tam 5 seçenek olmalı.
        4. Doğru şık çeşitliliği için 1. sorunun doğru şıkkını indeks $q1Target (${'A' + q1Target}), 2. sorunun doğru şıkkını indeks $q2Target (${'A' + q2Target}) yap.
        5. Tüm açıklamalar, çeviriler, alt başlık ve YDS strateji notu doğal ve anlaşılır Türkçe olmalı.
      """.trimIndent()

      val jsonStr = executeTextWithFallback(readingArticleModels, prompt, timeoutMs = 75_000L)
      val articleId = "ai_${level.code.lowercase()}_${System.currentTimeMillis()}_${(1000..9999).random()}"
      val parsed = ReadingArticleCodec.parseGeneratedArticleJson(
        jsonStr = jsonStr,
        level = level,
        fallbackDomain = preferredDomain,
        id = articleId,
      )
      if (parsed == null) {
        Result.failure(Exception("Üretilen okuma parçası formatı doğrulanamadı."))
      } else {
        Result.success(parsed)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Reading article generation failed for ${level.code}", e)
      Result.failure(toFriendlyException(e, "Yapay zeka okuma parçası üretemedi."))
    }
  }

  suspend fun repairQuestion(
    question: YdsQuestion,
    issueReason: String,
    userNote: String = "",
  ): Result<AiQuestionRepairResult> {
    return try {
      val currentCorrectLetter = ('A' + question.correctIndex.coerceIn(0, 4))
      val prompt = buildString {
        appendLine("Sen uzman bir ÖSYM YDS soru editörü ve dilbilimcisiniz.")
        appendLine("Kullanıcı aşağıdaki YDS sorusunda hata olabileceğini bildirdi.")
        appendLine("Bildirilen Sorun Türü: $issueReason")
        if (userNote.isNotBlank()) {
          appendLine("Kullanıcı Notu: ${userNote.trim().take(300)}")
        }
        appendLine()
        appendLine("MEVCUT SORU VERİSİ:")
        appendLine("Mevcut Kategori: ${question.category.name} (${question.category.titleTr})")
        if (!question.cleanPassage().isNullOrBlank()) {
          appendLine("Mevcut Parça (passage): ${question.cleanPassage()}")
        } else {
          appendLine("Mevcut Parça (passage): YOK")
        }
        appendLine("Mevcut Soru Kökü (stem): ${question.stem}")
        appendLine("Mevcut Seçenekler:")
        question.options.forEach { appendLine(it) }
        appendLine("Mevcut Doğru Cevap: $currentCorrectLetter (index=${question.correctIndex})")
        if (question.cleanExplanation().isNotBlank()) {
          appendLine("Mevcut Açıklama: ${question.cleanExplanation()}")
        }
        appendLine()
        appendLine("GÖREVİN (TÜM ADIMLARI TİTİZLİKLE UYGULA):")
        appendLine("1. KATEGORİ KONTROLÜ: Sorunun gerçek türünü belirle (VOCAB, GRAMMAR, CLOZE_TEST, SENTENCE_COMPLETION, TRANSLATION, READING, DIALOGUE, RESTATEMENT, PARAGRAPH_COMPLETION, IRRELEVANT_SENTENCE). Yanlışsa doğru kategoriye taşı.")
        appendLine("2. YAZIM, BOŞLUK VE PARAGRAF KONTROLÜ: Yazım, noktalama, OCR/satır kırılma hatalarını düzelt. Eksik boşluk ('----') varsa yerine koy.")
        appendLine("   - IRRELEVANT_SENTENCE ise 5 numaralı cümleyi '(I) ... (II) ... (III) ... (IV) ... (V) ...' biçiminde 'passage' alanına koy, 'options' alanını tam olarak ['A) I', 'B) II', 'C) III', 'D) IV', 'E) V'] yap.")
        appendLine("   - CLOZE_TEST veya READING ise metni 'passage' alanında tut, 'stem' içinde metni tekrarlama.")
        appendLine("   - VOCAB / GRAMMAR / SENTENCE_COMPLETION / TRANSLATION / RESTATEMENT ise 'passage' alanını null bırak.")
        appendLine("3. CEVAP ANAHTARI DOĞRULAMA: Soruyu sıfırdan bağımsız olarak çöz. Mevcut doğru şık hatalıysa 'correctIndex' (0=A, 1=B, 2=C, 3=D, 4=E) değerini kesin doğru şıkka göre düzelt ve Türkçe 'explanation' alanını güncelle.")
        appendLine("4. Şıkları mutlaka 'A) ...', 'B) ...', 'C) ...', 'D) ...', 'E) ...' biçiminde tam 5 eleman olarak döndür.")
        appendLine("5. 'changeSummary' alanında neyin düzeltildiğini (veya sorunun neden doğru olduğunu) 1-2 sade Türkçe cümleyle özetle.")
      }

      val jsonStr = executeTextWithFallback(repairModels, prompt, timeoutMs = 60_000L)
      val json = JSONObject(jsonStr)
      val hadError = json.optBoolean("hadError", true)
      val changeSummary = json.optCleanString("changeSummary").ifBlank {
        "Soru yapay zeka tarafından incelenip güncellendi."
      }
      val parsedCategory = com.example.model.YdsCategoryClassifier.parseCategoryAlias(
        json.optCleanString("category")
      ) ?: question.category
      val parsedPassage = json.optCleanString("passage").takeIf { it.isNotBlank() }
      val parsedStem = json.optCleanString("stem").ifBlank { question.stem }
      val optionsArr = json.optJSONArray("options")
      val rawOptions = if (optionsArr != null && optionsArr.length() == 5) {
        List(5) { idx -> optionsArr.optString(idx, question.options.getOrElse(idx) { "${'A' + idx})" }) }
      } else {
        question.options
      }
      val parsedCorrect = json.optInt("correctIndex", question.correctIndex).coerceIn(0, 4)
      val parsedExplanation = json.optCleanString("explanation").ifBlank { question.explanation }

      val candidate = YdsQuestion(
        id = question.id,
        category = parsedCategory,
        passageGroupId = question.passageGroupId,
        passage = parsedPassage,
        stem = parsedStem,
        examTag = question.cleanExamTag(),
        realOsym = question.realOsym && question.cleanExamTag().isNotBlank(),
        options = rawOptions,
        correctIndex = parsedCorrect,
        explanation = parsedExplanation,
        sourceLabel = question.sourceLabel.ifBlank { "YDS Kampı Arşivi" },
      )
      val normalized = com.example.service.PdfQuestionNormalizer.normalizeSingle(
        raw = candidate,
        sourceLabel = candidate.sourceLabel,
      ) ?: com.example.model.YdsCategoryClassifier.repairQuestionStructure(candidate)
      val finalQuestion = normalized.copy(
        id = question.id,
        passageGroupId = question.passageGroupId,
        examTag = question.cleanExamTag(),
        realOsym = question.realOsym && question.cleanExamTag().isNotBlank(),
        sourceLabel = question.sourceLabel.ifBlank { "YDS Kampı Arşivi" },
      )

      Result.success(
        AiQuestionRepairResult(
          repairedQuestion = finalQuestion,
          changeSummary = changeSummary,
          hadError = hadError,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Question repair failed", e)
      Result.failure(toFriendlyException(e, "Soru yapay zeka tarafından düzeltilemedi."))
    }
  }

  suspend fun extractQuestionsFromPdfFile(
    pdfFile: File,
    fileName: String,
    onProgress: (String) -> Unit,
    onBatchExtracted: suspend (List<YdsQuestion>) -> Unit,
  ): Result<PdfImportReport> {
    if (!pdfFile.exists() || pdfFile.length() == 0L) {
      return Result.failure(Exception("PDF dosyası okunamadı."))
    }
    if (pdfFile.length() > MAX_PDF_FILE_BYTES) {
      return Result.failure(Exception("PDF dosyası 80 MB sınırını aşıyor."))
    }

    val sourceLabel = PdfExtractionHelper.buildSourceLabel(fileName)
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    return try {
      val openedPfd = withContext(Dispatchers.IO) {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
      }
      pfd = openedPfd
      val pdfRenderer = withContext(Dispatchers.IO) { PdfRenderer(openedPfd) }
      renderer = pdfRenderer

      val pageCount = pdfRenderer.pageCount
      if (pageCount <= 0) {
        return Result.failure(Exception("PDF dosyasında okunabilir sayfa bulunamadı."))
      }

      onProgress("PDF açıldı ($pageCount sayfa). Kapak ve cevap anahtarı taranıyor...")

      // Phase 0: Scan cover page + last up to 2 pages for ÖSYM tag and answer key
      var detectedExamTag = ""
      var detectedRealOsym = false
      var globalAnswerKey: Map<Int, Int> = emptyMap()
      if (pageCount >= 2) {
        val keyMeta = scanCoverAndAnswerKey(pdfRenderer, pageCount, fileName)
        detectedExamTag = keyMeta.first
        detectedRealOsym = keyMeta.second
        globalAnswerKey = keyMeta.third
      }

      val seenFingerprints = HashSet<String>()
      var carryOverPassage: String? = null
      var totalExtracted = 0
      var failedPages = 0
      var pageIndex = 0

      while (pageIndex < pageCount) {
        val endExclusive = (pageIndex + PDF_PAGES_PER_BATCH).coerceAtMost(pageCount)
        val pageIndices = (pageIndex until endExclusive).toList()
        onProgress(
          "Sayfa ${pageIndex + 1}-$endExclusive / $pageCount taranıyor • $totalExtracted soru eklendi..."
        )

        val batchResult = extractBatchFromPages(
          renderer = pdfRenderer,
          pageIndices = pageIndices,
          totalPages = pageCount,
          fileName = fileName,
          sourceLabel = sourceLabel,
          fallbackExamTag = detectedExamTag,
          fallbackRealOsym = detectedRealOsym,
          globalAnswerKey = globalAnswerKey,
          carryOverPassage = carryOverPassage,
        )

        val extractedItems = if (batchResult.isSuccess) {
          batchResult.getOrNull().orEmpty()
        } else if (pageIndices.size > 1) {
          // Dense 2-page batch failed/timed out: fall back to 1 page at a time so no page is lost
          buildList {
            for (singlePage in pageIndices) {
              onProgress(
                "Sayfa ${singlePage + 1} / $pageCount tekil taranıyor • $totalExtracted soru eklendi..."
              )
              val singleRes = extractBatchFromPages(
                renderer = pdfRenderer,
                pageIndices = listOf(singlePage),
                totalPages = pageCount,
                fileName = fileName,
                sourceLabel = sourceLabel,
                fallbackExamTag = detectedExamTag,
                fallbackRealOsym = detectedRealOsym,
                globalAnswerKey = globalAnswerKey,
                carryOverPassage = carryOverPassage,
              )
              if (singleRes.isSuccess) {
                addAll(singleRes.getOrNull().orEmpty())
              } else {
                failedPages++
                Log.w(TAG, "Page ${singlePage + 1} extraction failed", singleRes.exceptionOrNull())
              }
            }
          }
        } else {
          failedPages++
          Log.w(TAG, "Page ${pageIndex + 1} extraction failed", batchResult.exceptionOrNull())
          emptyList()
        }

        val lastPassageInBatch = extractedItems
          .mapNotNull { it.question.cleanPassage() }
          .lastOrNull()
        if (!lastPassageInBatch.isNullOrBlank()) {
          carryOverPassage = lastPassageInBatch
        }

        val uniqueNewQuestions = extractedItems
          .map { it.question }
          .filter { q ->
            val fp = PdfExtractionHelper.questionFingerprint(q)
            seenFingerprints.add(fp)
          }

        if (uniqueNewQuestions.isNotEmpty()) {
          onBatchExtracted(uniqueNewQuestions)
          totalExtracted += uniqueNewQuestions.size
          onProgress(
            "Sayfa ${pageIndex + 1}-$endExclusive / $pageCount tamamlandı • $totalExtracted soru kütüphaneye eklendi"
          )
        }

        pageIndex = endExclusive
        if (pageIndex < pageCount) {
          delay(650L)
        }
      }

      if (totalExtracted == 0) {
        Result.failure(
          Exception(
            "PDF içinden 5 şıklı (A-E) YDS/İngilizce test sorusu çıkarılamadı. Belge salt konu anlatımı veya taranmamış/korumalı olabilir."
          )
        )
      } else {
        Result.success(
          PdfImportReport(
            totalPages = pageCount,
            extractedCount = totalExtracted,
            failedPages = failedPages,
            sourceLabel = sourceLabel,
          )
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "PDF extraction failed", e)
      Result.failure(toFriendlyException(e, "PDF ayrıştırma başarısız oldu."))
    } finally {
      try {
        renderer?.close()
      } catch (_: Exception) {
      }
      try {
        pfd?.close()
      } catch (_: Exception) {
      }
    }
  }

  private suspend fun scanCoverAndAnswerKey(
    renderer: PdfRenderer,
    pageCount: Int,
    fileName: String,
  ): Triple<String, Boolean, Map<Int, Int>> {
    val indices = linkedSetOf(0)
    if (pageCount >= 2) indices.add(pageCount - 1)
    if (pageCount >= 4) indices.add(pageCount - 2)

    val bitmaps = mutableListOf<Bitmap>()
    return try {
      withContext(Dispatchers.IO) {
        for (idx in indices) {
          bitmaps.add(PdfExtractionHelper.renderPageBitmap(renderer, idx, targetWidthPx = 1280))
        }
      }
      val prompt = """
        Bu görseller bir PDF test kitapçığının ilk sayfası ve son sayfalarıdır.
        Dosya adı: $fileName
        1. Eğer kitapçık GERÇEK bir ÖSYM sınavıysa (YDS, e-YDS, KPDS, ÜDS, YÖKDİL), examTag alanına sınav yılını ve adını yaz (ör. "2024 İlkbahar YDS") ve realOsym=true yap. Değilse realOsym=false ve examTag="" yap.
        2. Sayfalarda CEVAP ANAHTARI / ANSWER KEY tablosu varsa, tüm soru numarası ve doğru harf (A-E) eşleştirmelerini "answers" dizisine eksiksiz çıkar. Cevap anahtarı yoksa "answers": [] döndür.
      """.trimIndent()

      val payload = content {
        text(prompt)
        bitmaps.forEach { image(it) }
      }
      val jsonStr = executeContentWithFallback(answerKeyModels, payload, timeoutMs = 45_000L)
      PdfExtractionHelper.parseAnswerKeyJson(jsonStr)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Phase-0 answer key scan skipped: ${e.message}")
      Triple("", false, emptyMap())
    } finally {
      bitmaps.forEach { if (!it.isRecycled) it.recycle() }
    }
  }

  private suspend fun extractBatchFromPages(
    renderer: PdfRenderer,
    pageIndices: List<Int>,
    totalPages: Int,
    fileName: String,
    sourceLabel: String,
    fallbackExamTag: String,
    fallbackRealOsym: Boolean,
    globalAnswerKey: Map<Int, Int>,
    carryOverPassage: String?,
  ): Result<List<ExtractedPdfItem>> {
    val bitmaps = mutableListOf<Bitmap>()
    return try {
      withContext(Dispatchers.IO) {
        for (idx in pageIndices) {
          bitmaps.add(PdfExtractionHelper.renderPageBitmap(renderer, idx, targetWidthPx = 1520))
        }
      }

      val pageLabel = pageIndices.joinToString(", ") { "${it + 1}" }
      val carryContext = if (!carryOverPassage.isNullOrBlank()) {
        "\nÖnceki sayfanın sonundaki okuma/cloze parçası (bu sayfadaki sorular buna devam ediyorsa passage alanına birebir ekle):\n${carryOverPassage.take(1800)}"
      } else {
        ""
      }

      val prompt = """
        Bu görseller "$fileName" PDF belgesinin $pageLabel. sayfalarıdır (toplam $totalPages sayfa).
        GÖREV: Bu sayfalarda yer alan TÜM A-E arası 5 şıklı çoktan seçmeli test sorularını BİREBİR AYNEN çıkar.

        KRİTİK KURALLAR:
        1. SORU SAYISI SINIRI YOKTUR: Sayfalarda kaç soru varsa (1, 8, 12 veya daha fazla) HİÇBİRİNİ ATLAMADAN hepsini sırayla çıkar.
        2. BİREBİR AKTARIM: Soru kökünü (stem), varsa okuma/cloze metnini (passage) ve A-E şıklarını (options) özetlemeden, değiştirmeden, eksiltmeden PDF'te yazıldığı haliyle AYNEN aktar.
        3. Her sorunun PDF'te yazan numarasını questionNumber alanına yaz (yoksa 0).
        4. Şıkları mutlaka "A) ...", "B) ...", "C) ...", "D) ...", "E) ..." biçiminde tam 5 elemanlı dizi olarak döndür.
        5. CLOZE_TEST soruları: Numaralı boşlukları içeren parçayı YALNIZCA "passage" alanına koy; "stem" alanına sadece ilgili boşluk numarasını soran kısa Türkçe soru kökünü yaz (parçayı stem içinde tekrarlama).
        6. READING (Okuma Parçası) soruları: Aynı okuma parçasına bağlı her sorunun "passage" alanına o okuma parçasının tam orijinal metnini ekle, "stem" alanına ilgili soru cümlesini birebir yaz.
        7. Eğer sayfa sadece kapak, içindekiler, konu anlatımı, kelime listesi veya cevap anahtarı tablosuysa ve 5 şıklı soru içermiyorsa "questions": [] döndür. Yeni soru UYDURMA.
        8. Doğru cevap (A=0, B=1, C=2, D=3, E=4) bu sayfalarda açıkça belirtilmişse veya işaretliyse answerFoundOnPage=true yap; değilse answerFoundOnPage=false yap ve soruyu doğru çözerek correctIndex belirle.
        9. Sadece gerçek ÖSYM sınavıysa realOsym=true ve examTag="Yıl Dönem SınavAdı" yap; aksi halde realOsym=false ve examTag="" yap.
        10. explanation alanına 1 kısa Türkçe çözüm cümlesi yaz.$carryContext
      """.trimIndent()

      val payload = content {
        text(prompt)
        bitmaps.forEach { image(it) }
      }
      val jsonStr = executeContentWithFallback(questionModelsForPdf, payload, timeoutMs = 90_000L)
      val items = PdfExtractionHelper.parsePdfQuestionsLenient(
        jsonStr = jsonStr,
        sourceLabel = sourceLabel,
        fallbackExamTag = fallbackExamTag,
        fallbackRealOsym = fallbackRealOsym,
        globalAnswerKey = globalAnswerKey,
      )
      Result.success(items)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      bitmaps.forEach { if (!it.isRecycled) it.recycle() }
    }
  }

  suspend fun generatePracticeQuestions(
    categories: List<YdsCategory>,
    count: Int,
    focusInstruction: String? = null,
  ): Result<List<YdsQuestion>> {
    val safeCount = count.coerceIn(1, 15)
    val activeCats = categories.ifEmpty { listOf(YdsCategory.VOCAB, YdsCategory.GRAMMAR) }
    val categoryNames = activeCats.joinToString(", ") { it.name }
    val isIrrelevantBatch = activeCats.contains(YdsCategory.IRRELEVANT_SENTENCE)
    val isCohesiveClozeBatch = activeCats.size == 1 && activeCats.first() == YdsCategory.CLOZE_TEST && safeCount >= 2
    val isCohesiveReadingBatch = activeCats.size == 1 && activeCats.first() == YdsCategory.READING && safeCount >= 2
    val romanLabels = listOf("I", "II", "III", "IV", "V")
    val targetOrder = List(safeCount) { it % 5 }.shuffled()
    val diversityInstruction = if (isIrrelevantBatch) {
      val assignments = targetOrder.mapIndexed { idx, targetIdx ->
        "Question ${idx + 1} -> correctIndex=$targetIdx (${romanLabels[targetIdx]})"
      }.joinToString("; ")
      """
        CRITICAL ANSWER POSITION DIVERSITY RULE FOR IRRELEVANT_SENTENCE:
        - NEVER make (III) the default answer! You MUST distribute the irrelevant sentence evenly across ALL FIVE positions (I, II, III, IV, V).
        - Follow this exact target answer assignment for this batch: $assignments.
        - Ensure the other 4 sentences form a genuinely seamless, cohesive academic paragraph without the irrelevant sentence, and that the explanation accurately references the exact Roman numeral of the irrelevant sentence.
      """.trimIndent()
    } else {
      val letterLabels = listOf("A", "B", "C", "D", "E")
      val assignments = targetOrder.mapIndexed { idx, targetIdx ->
        "Question ${idx + 1} -> ${letterLabels[targetIdx]} (index $targetIdx)"
      }.joinToString("; ")
      """
        ANSWER OPTION DIVERSITY RULE:
        - Distribute correct answers evenly across options A-E (do not cluster on C). Target distribution: $assignments.
      """.trimIndent()
    }

    val cohesiveBatchRules = when {
      isCohesiveClozeBatch -> {
        val blankList = (1..safeCount).joinToString(", ") { "($it)----" }
        """
          CRITICAL COHESIVE CLOZE TEST PASSAGE RULE (MANDATORY):
          - Write ONE SINGLE cohesive academic English Cloze Test passage (110-170 words) containing EXACTLY $safeCount sequential numbered blanks in order: $blankList.
          - DO NOT write separate unrelated paragraphs! ALL $safeCount question objects MUST copy the EXACT SAME full passage verbatim into their "passage" field.
          - Question 1 MUST ask ONLY for blank (1), Question 2 for blank (2), ..., Question $safeCount for blank ($safeCount) in strict ascending order.
          - Each "stem" MUST be ONLY the short Turkish instruction: "Parçadaki X numaralı boşluğa anlam ve dilbilgisi bakımından uygun düşen ifadeyi bulunuz." (replace X with 1..$safeCount). NEVER repeat the passage inside "stem".
          - Follow official ÖSYM YDS Cloze variety across the blanks: include vocabulary, grammar/tense/passive, connector/conjunction, preposition, and participle/clause choices.
        """.trimIndent()
      }
      isCohesiveReadingBatch -> {
        """
          CRITICAL COHESIVE READING PASSAGE RULE (MANDATORY):
          - Write ONE SINGLE cohesive academic English reading passage (160-230 words).
          - DO NOT write separate unrelated passages! ALL $safeCount question objects MUST copy the EXACT SAME full reading passage verbatim into their "passage" field.
          - Write $safeCount distinct comprehension questions about that SAME passage (e.g. detail, inference, vocabulary/reference, main idea or author's attitude).
        """.trimIndent()
      }
      else -> ""
    }

    val subTopicFocusRule = focusInstruction?.takeIf { it.isNotBlank() }?.let {
      "SUBTOPIC FOCUS REQUIREMENT (MANDATORY): $it"
    }.orEmpty()

    return try {
      val prompt = """
        Generate $safeCount original academic English YDS-level multiple-choice questions strictly matching the official ÖSYM YDS format for categories: [$categoryNames].
        Mandatory rules for EVERY question:
        - Every question MUST have exactly 5 options formatted as "A) ...", "B) ...", "C) ...", "D) ...", "E) ...".
        - Set "category" strictly to one of [$categoryNames].
        - Set realOsym=false and examTag="" (never write "null").
        - Set correctIndex (0..4) accurately and keep "explanation" concise (1-2 short Turkish sentences).
        $diversityInstruction
        $cohesiveBatchRules
        $subTopicFocusRule

        Strict category-specific structure rules (DO NOT deviate):
        - VOCAB: "passage"=null. "stem"=single academic English sentence containing "----". "options"=5 short English words or phrasal verbs (1-3 words each).
        - GRAMMAR: "passage"=null. "stem"=single academic English sentence containing one or two "----" blanks. "options"=5 grammar/connector/tense choices.
        - CLOZE_TEST: "passage"=academic English paragraph containing numbered blanks "(1)----", "(2)----", etc. "stem"=ONLY short Turkish instruction ("Parçadaki X numaralı boşluğa anlam ve dilbilgisi bakımından uygun düşen ifadeyi bulunuz."). NEVER repeat the passage inside "stem".
        - SENTENCE_COMPLETION: "passage"=null. "stem"=incomplete academic English sentence with "----". "options"=5 full English clauses completing the sentence.
        - TRANSLATION: "passage"=null. Either English sentence in "stem" + 5 Turkish sentence options, OR Turkish sentence in "stem" + 5 English sentence options.
        - READING: "passage"=substantial academic English reading passage (120-220 words). "stem"=distinct English comprehension question about the passage. "options"=5 answer choices.
        - DIALOGUE: "passage"=null. "stem"=multi-turn dialogue with speaker names and one missing turn "----" (e.g., "Doctor: ... \nPatient: ---- \nDoctor: ..."). "options"=5 conversational replies.
        - RESTATEMENT: "passage"=null. "stem"=one complete academic English sentence (no blank). "options"=5 complete English sentences paraphrasing the stem.
        - PARAGRAPH_COMPLETION: "passage"=null (or put the paragraph in "passage" and short Turkish prompt in "stem"). Must include a coherent 4-5 sentence academic English paragraph containing one missing-sentence blank "----". "options"=5 complete English sentences.
        - IRRELEVANT_SENTENCE: Put the 5 numbered sentences "(I) ... (II) ... (III) ... (IV) ... (V) ..." together as a full paragraph inside "passage", with Turkish stem "Yukarıdaki parçada cümleler sırasıyla okunduğunda anlam bütünlüğünü bozan cümleyi bulunuz." and "options" MUST be EXACTLY ["A) I", "B) II", "C) III", "D) IV", "E) V"]. NEVER put the sentences themselves into options A-E without the (I)-(V) paragraph!
      """.trimIndent()

      val jsonStr = executeTextWithFallback(questionModelsForBulk, prompt)
      val rawParsed = parseQuestionsJson(jsonStr, sourceLabel = "Yapay Zeka Pratiği")
      val normalizedRaw = com.example.service.PdfQuestionNormalizer.normalizeBatch(
        rawQuestions = rawParsed,
        sourceLabel = "Yapay Zeka Pratiği",
      ).validQuestions
      val normalized = if (isCohesiveClozeBatch || isCohesiveReadingBatch) {
        val batchGroupId = if (isCohesiveClozeBatch) {
          "ai_clz_${System.currentTimeMillis()}"
        } else {
          "ai_rdg_${System.currentTimeMillis()}"
        }
        val anchorPassage = normalizedRaw.firstNotNullOfOrNull { it.cleanPassage() }
        val grouped = normalizedRaw.map { q ->
          val sharedPassage = q.cleanPassage() ?: anchorPassage
          q.copy(
            passageGroupId = if (sharedPassage != null) batchGroupId else q.passageGroupId,
            passage = sharedPassage,
          )
        }
        if (isCohesiveClozeBatch) {
          grouped.sortedBy { com.example.model.PassageGroupAssembler.extractBlankNumber(it) ?: Int.MAX_VALUE }
        } else {
          grouped
        }
      } else {
        normalizedRaw
      }
      if (normalized.isEmpty()) {
        Result.failure(Exception("Geçerli soru üretilemedi."))
      } else {
        Result.success(normalized)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Practice generation failed", e)
      Result.failure(toFriendlyException(e, "Yapay zeka soru üretemedi."))
    }
  }

  private suspend fun executeTextWithFallback(
    models: List<Pair<String, GenerativeModel>>,
    prompt: String,
    timeoutMs: Long = 60_000L,
  ): String {
    var lastError: Exception? = null
    for ((index, pair) in models.withIndex()) {
      val (name, model) = pair
      try {
        val response = withTimeout(timeoutMs) {
          model.generateContent(prompt)
        }
        val text = response.text
        if (!text.isNullOrBlank()) return text
        lastError = IllegalStateException("$name boş yanıt döndürdü.")
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          Log.w(TAG, "Timeout on model $name", e)
          lastError = e
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "Model $name failed: ${e.message}", e)
        lastError = e
      }
      if (index < models.lastIndex) {
        delay(if (isQuotaError(lastError)) 4_000L else 1_200L)
      }
    }
    throw lastError ?: IllegalStateException("Yapay zeka yanıt alınamadı.")
  }

  private suspend fun executeContentWithFallback(
    models: List<Pair<String, GenerativeModel>>,
    inputContent: Content,
    timeoutMs: Long = 90_000L,
  ): String {
    var lastError: Exception? = null
    for ((index, pair) in models.withIndex()) {
      val (name, model) = pair
      try {
        val response = withTimeout(timeoutMs) {
          model.generateContent(inputContent)
        }
        val text = response.text
        if (!text.isNullOrBlank()) return text
        lastError = IllegalStateException("$name boş yanıt döndürdü.")
      } catch (e: CancellationException) {
        if (e is TimeoutCancellationException) {
          Log.w(TAG, "Timeout on model $name", e)
          lastError = e
        } else {
          throw e
        }
      } catch (e: Exception) {
        Log.w(TAG, "Model $name failed on content: ${e.message}", e)
        lastError = e
      }
      if (index < models.lastIndex) {
        delay(if (isQuotaError(lastError)) 5_000L else 1_500L)
      }
    }
    throw lastError ?: IllegalStateException("Yapay zeka yanıt alınamadı.")
  }

  private fun JSONObject.optCleanString(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
  }

  private fun parseQuestionsJson(jsonStr: String, sourceLabel: String): List<YdsQuestion> {
    return PdfExtractionHelper.parsePdfQuestionsLenient(
      jsonStr = jsonStr,
      sourceLabel = sourceLabel,
      fallbackExamTag = "",
      fallbackRealOsym = false,
      globalAnswerKey = emptyMap(),
    ).map { it.question }
  }

  private fun toFriendlyException(error: Throwable, fallbackMessage: String): Exception {
    if (error is TimeoutCancellationException) {
      return Exception("İstek zaman aşımına uğradı. Lütfen tekrar deneyin.", error)
    }
    if (isQuotaError(error)) {
      return QuotaExhaustedException(
        "Gemini API anlık veya günlük kotası doldu. Birkaç saniye bekleyip tekrar deneyin.",
        error,
      )
    }
    return Exception(error.localizedMessage ?: fallbackMessage, error)
  }

  companion object {
    fun isQuotaError(error: Throwable?): Boolean {
      var current: Throwable? = error
      while (current != null) {
        if (current is QuotaExhaustedException) return true
        val className = current::class.java.simpleName.lowercase()
        val msg = current.message?.lowercase().orEmpty()
        if (className.contains("quota") ||
          msg.contains("quota") ||
          msg.contains("resource_exhausted") ||
          msg.contains("429") ||
          msg.contains("rate limit") ||
          msg.contains("too many requests")
        ) {
          return true
        }
        current = current.cause
      }
      return false
    }
  }
}

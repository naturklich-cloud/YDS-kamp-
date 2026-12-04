package com.example.data

import com.example.model.ReadingArticle
import com.example.model.ReadingCheckQuestion
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.model.ReadingSentence
import com.example.model.ReadingVocabItem
import com.example.model.SentenceChunk
import com.example.model.SentenceChunkRole
import org.json.JSONArray
import org.json.JSONObject

object ReadingArticleCodec {

  fun encodePayload(article: ReadingArticle): String {
    val root = JSONObject()
    val sentencesArr = JSONArray()
    article.sentences.forEachIndexed { idx, sentence ->
      val sObj = JSONObject().apply {
        put("index", idx)
        put("english", sentence.english.trim())
        put("turkishTranslation", sentence.turkishTranslation.trim())
        put("grammarPattern", sentence.grammarPattern.trim())
        val chunksArr = JSONArray()
        sentence.chunks.forEach { chunk ->
          chunksArr.put(
            JSONObject().apply {
              put("text", chunk.text.trim())
              put("role", chunk.role.name)
              put("noteTr", chunk.noteTr.trim())
            }
          )
        }
        put("chunks", chunksArr)
        val termsArr = JSONArray()
        sentence.keyTerms.forEach { term ->
          termsArr.put(
            JSONObject().apply {
              put("word", term.word.trim())
              put("partOfSpeech", term.partOfSpeech.trim())
              put("meaningTr", term.meaningTr.trim())
              val synArr = JSONArray()
              term.synonyms.forEach { syn ->
                val clean = syn.trim()
                if (clean.isNotBlank()) synArr.put(clean)
              }
              put("synonyms", synArr)
              put("academicNote", term.academicNote.trim())
            }
          )
        }
        put("keyTerms", termsArr)
      }
      sentencesArr.put(sObj)
    }
    root.put("sentences", sentencesArr)

    val questionsArr = JSONArray()
    article.comprehensionQuestions.forEachIndexed { idx, q ->
      val qObj = JSONObject().apply {
        put("id", q.id.ifBlank { "${article.id}_q${idx + 1}" })
        put("questionTypeTr", q.questionTypeTr.trim())
        put("stem", q.stem.trim())
        val optArr = JSONArray()
        q.options.forEach { optArr.put(it.trim()) }
        put("options", optArr)
        put("correctIndex", q.correctIndex.coerceIn(0, 4))
        put("explanationTr", q.explanationTr.trim())
      }
      questionsArr.put(qObj)
    }
    root.put("comprehensionQuestions", questionsArr)
    return root.toString()
  }

  fun decodeStoredArticle(
    id: String,
    levelRaw: String?,
    domainRaw: String?,
    title: String?,
    subtitleTr: String?,
    estimatedMinutes: Int,
    ydsStrategyTipTr: String?,
    payloadJson: String?,
  ): ReadingArticle? {
    if (id.isBlank() || title.isNullOrBlank() || payloadJson.isNullOrBlank()) return null
    val level = ReadingLevel.entries.firstOrNull { it.name.equals(levelRaw?.trim(), ignoreCase = true) }
      ?: return null
    val domain = ReadingDomain.entries.firstOrNull { it.name.equals(domainRaw?.trim(), ignoreCase = true) }
      ?: ReadingDomain.TECH
    return try {
      val root = JSONObject(payloadJson)
      val sentences = parseSentences(root.optJSONArray("sentences"))
      if (sentences.isEmpty()) return null
      val questions = parseQuestions(root.optJSONArray("comprehensionQuestions"), id)
      ReadingArticle(
        id = id,
        title = title.trim().take(180),
        subtitleTr = (subtitleTr?.trim().orEmpty()).ifBlank { "${level.code} akademik okuma metni" }.take(240),
        level = level,
        domain = domain,
        estimatedMinutes = estimatedMinutes.coerceIn(1, 30),
        ydsStrategyTipTr = (ydsStrategyTipTr?.trim().orEmpty())
          .ifBlank { "Ana fiili ve bağlaçları takip ederek paragrafın temel iddiasını netleştirin." }
          .take(1200),
        sentences = sentences,
        comprehensionQuestions = questions,
        isAiGenerated = true,
      )
    } catch (_: Exception) {
      null
    }
  }

  fun parseGeneratedArticleJson(
    jsonStr: String,
    level: ReadingLevel,
    fallbackDomain: ReadingDomain,
    id: String,
  ): ReadingArticle? {
    val cleanedJson = extractJsonObject(jsonStr) ?: return null
    return try {
      val root = JSONObject(cleanedJson)
      val title = root.optClean("title").take(180)
      if (title.length < 4) return null
      val subtitleTr = root.optClean("subtitleTr")
        .ifBlank { "${level.code} düzeyinde özgün YDS akademik okuma parçası" }
        .take(240)
      val domainRaw = root.optClean("domain")
      val domain = ReadingDomain.entries.firstOrNull { it.name.equals(domainRaw, ignoreCase = true) }
        ?: fallbackDomain
      val estimatedMinutes = root.optInt("estimatedMinutes", defaultMinutesFor(level)).coerceIn(2, 15)
      val ydsStrategyTipTr = root.optClean("ydsStrategyTipTr")
        .ifBlank { "Her cümlede ana özne-yüklem omurgasını ve zıtlık/sebep-sonuç bağlaçlarını işaretleyerek okuyun." }
        .take(1200)

      val sentences = parseSentences(root.optJSONArray("sentences"))
      if (sentences.size < 3) return null

      val questions = parseQuestions(root.optJSONArray("comprehensionQuestions"), id)
      ReadingArticle(
        id = id,
        title = title,
        subtitleTr = subtitleTr,
        level = level,
        domain = domain,
        estimatedMinutes = estimatedMinutes,
        ydsStrategyTipTr = ydsStrategyTipTr,
        sentences = sentences,
        comprehensionQuestions = questions,
        isAiGenerated = true,
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun parseSentences(arr: JSONArray?): List<ReadingSentence> {
    if (arr == null) return emptyList()
    val result = mutableListOf<ReadingSentence>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val english = obj.optClean("english")
      val turkish = obj.optClean("turkishTranslation")
      if (english.length < 10 || turkish.length < 6) continue

      val grammarPattern = obj.optClean("grammarPattern")
        .ifBlank { "Akademik cümle yapısı ve bağlaç dengesi" }

      val chunks = parseChunks(obj.optJSONArray("chunks"), english)
      val keyTerms = parseVocabItems(obj.optJSONArray("keyTerms"))

      result.add(
        ReadingSentence(
          index = result.size,
          english = english,
          turkishTranslation = turkish,
          grammarPattern = grammarPattern,
          chunks = chunks,
          keyTerms = keyTerms,
        )
      )
    }
    return result
  }

  private fun parseChunks(arr: JSONArray?, fallbackSentence: String): List<SentenceChunk> {
    val result = mutableListOf<SentenceChunk>()
    if (arr != null) {
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val text = obj.optClean("text")
        if (text.isBlank()) continue
        val roleRaw = obj.optClean("role")
        val role = SentenceChunkRole.entries.firstOrNull { it.name.equals(roleRaw, ignoreCase = true) }
          ?: SentenceChunkRole.CLAUSE
        val noteTr = obj.optClean("noteTr").ifBlank { role.labelTr }
        result.add(SentenceChunk(text = text, role = role, noteTr = noteTr))
      }
    }
    if (result.isEmpty() && fallbackSentence.isNotBlank()) {
      result.add(
        SentenceChunk(
          text = fallbackSentence.take(80),
          role = SentenceChunkRole.CLAUSE,
          noteTr = "Ana akademik ifade öbeği",
        )
      )
    }
    return result
  }

  private fun parseVocabItems(arr: JSONArray?): List<ReadingVocabItem> {
    if (arr == null) return emptyList()
    val result = mutableListOf<ReadingVocabItem>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val word = obj.optClean("word")
      val meaningTr = obj.optClean("meaningTr")
      if (word.isBlank() || meaningTr.isBlank()) continue
      val partOfSpeech = obj.optClean("partOfSpeech").ifBlank { "n./v." }
      val synArr = obj.optJSONArray("synonyms")
      val synonyms = buildList {
        if (synArr != null) {
          for (s in 0 until synArr.length()) {
            val syn = synArr.optString(s, "").trim()
            if (syn.isNotBlank() && !syn.equals("null", ignoreCase = true)) {
              add(syn)
            }
          }
        }
      }.take(4)
      val academicNote = obj.optClean("academicNote")
        .ifBlank { "YDS akademik metinlerinde sık geçen temel ifade." }
      result.add(
        ReadingVocabItem(
          word = word,
          partOfSpeech = partOfSpeech,
          meaningTr = meaningTr,
          synonyms = synonyms,
          academicNote = academicNote,
        )
      )
    }
    return result
  }

  private fun parseQuestions(arr: JSONArray?, articleId: String): List<ReadingCheckQuestion> {
    if (arr == null) return emptyList()
    val result = mutableListOf<ReadingCheckQuestion>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val stem = obj.optClean("stem")
      val optArr = obj.optJSONArray("options") ?: continue
      if (stem.isBlank() || optArr.length() < 5) continue
      val options = List(5) { idx ->
        val raw = optArr.optString(idx, "").trim()
        formatOption(idx, raw)
      }
      if (options.any { it.length < 4 }) continue
      val correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 4)
      val questionTypeTr = obj.optClean("questionTypeTr").ifBlank { "Anlama / Çıkarım" }
      val explanationTr = obj.optClean("explanationTr")
        .ifBlank { "Doğru seçenek parçadaki ana argümanla doğrudan örtüşmektedir." }
      val qId = obj.optClean("id").ifBlank { "${articleId}_q${result.size + 1}" }
      result.add(
        ReadingCheckQuestion(
          id = qId,
          questionTypeTr = questionTypeTr,
          stem = stem,
          options = options,
          correctIndex = correctIndex,
          explanationTr = explanationTr,
        )
      )
    }
    return result
  }

  private fun formatOption(index: Int, raw: String): String {
    val letter = ('A' + index)
    val stripped = raw.replace(Regex("^[A-Ea-e]\\s*[).:\\-]\\s*"), "").trim()
    return "$letter) $stripped"
  }

  private fun defaultMinutesFor(level: ReadingLevel): Int = when (level) {
    ReadingLevel.B1 -> 4
    ReadingLevel.B2 -> 6
    ReadingLevel.C1 -> 7
  }

  private fun extractJsonObject(raw: String): String? {
    val trimmed = raw.trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    return trimmed.substring(start, end + 1)
  }

  private fun JSONObject.optClean(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
  }
}

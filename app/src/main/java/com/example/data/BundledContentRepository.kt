package com.example.data

import android.content.Context
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import com.example.model.VocabCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class BundledContentRepository(context: Context) {
  private val appContext = context.applicationContext

  @Volatile
  private var cachedQuestions: List<YdsQuestion>? = null

  @Volatile
  private var cachedVocab: List<VocabCard>? = null

  private fun org.json.JSONObject.optCleanString(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
  }

  suspend fun getBundledQuestions(): List<YdsQuestion> = withContext(Dispatchers.IO) {
    cachedQuestions?.let { return@withContext it }
    val jsonText = appContext.assets.open("yds_questions.json").bufferedReader().use { it.readText() }
    val array = JSONArray(jsonText)
    val parsed = buildList {
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val optionsJson = obj.getJSONArray("options")
        val options = List(optionsJson.length()) { idx -> optionsJson.getString(idx) }
        val examTag = obj.optCleanString("examTag")
        val realOsym = obj.optBoolean("realOsym", false) && examTag.isNotBlank()
        add(
          YdsQuestion(
            id = obj.getString("id"),
            category = YdsCategory.fromNameSafe(obj.getString("category")),
            passageGroupId = obj.optCleanString("passageGroupId").takeIf { it.isNotBlank() },
            passage = obj.optCleanString("passage").takeIf { it.isNotBlank() },
            stem = obj.optCleanString("stem"),
            examTag = examTag,
            realOsym = realOsym,
            options = options,
            correctIndex = obj.getInt("correctIndex").coerceIn(0, 4),
            explanation = obj.optCleanString("explanation"),
            sourceLabel = obj.optCleanString("sourceLabel").ifBlank { "YDS Kampı Arşivi" },
          )
        )
      }
    }
    cachedQuestions = parsed
    parsed
  }

  suspend fun getBundledVocab(): List<VocabCard> = withContext(Dispatchers.IO) {
    cachedVocab?.let { return@withContext it }
    val parsed = buildList {
      com.example.model.VocabDeck.entries.forEach { deck ->
        val jsonText = appContext.assets.open(deck.assetFileName).bufferedReader().use { it.readText() }
        val array = JSONArray(jsonText)
        val deckCards = buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val synJson = obj.getJSONArray("synonyms")
            val synonyms = List(synJson.length()) { idx -> synJson.getString(idx) }
            add(
              VocabCard(
                id = obj.getString("id"),
                word = obj.getString("word"),
                partOfSpeech = obj.getString("partOfSpeech"),
                frequencyRank = obj.getInt("frequencyRank"),
                frequencyTier = obj.getString("frequencyTier"),
                turkishMeaning = obj.getString("turkishMeaning"),
                synonyms = synonyms,
                exampleEn = obj.getString("exampleEn"),
                exampleTr = obj.getString("exampleTr"),
                deck = deck,
                usageNote = obj.optCleanString("usageNote"),
              )
            )
          }
        }.sortedBy { it.frequencyRank }
        addAll(deckCards)
      }
    }
    cachedVocab = parsed
    parsed
  }

  fun buildMock80Exam(allQuestions: List<YdsQuestion>): List<YdsQuestion> {
    val result = mutableListOf<YdsQuestion>()
    YdsCategory.entries.forEach { category ->
      val inCategory = allQuestions.filter { it.category == category }
      if (com.example.model.PassageGroupAssembler.isPassageCategory(category)) {
        result.addAll(
          com.example.model.PassageGroupAssembler.selectGroupedQuestions(
            allQuestions = inCategory,
            category = category,
            targetCount = category.officialMockCount,
          )
        )
      } else {
        result.addAll(inCategory.shuffled().take(category.officialMockCount))
      }
    }
    // If custom/imported questions exceed or bundled questions have <80 due to missing items, fill up to 80
    if (result.size < 80) {
      val usedIds = result.map { it.id }.toSet()
      val remaining = allQuestions.filterNot { it.id in usedIds }
      val nonPassageRemaining = remaining.filterNot {
        com.example.model.PassageGroupAssembler.isPassageCategory(it.category)
      }.shuffled()
      result.addAll(nonPassageRemaining.take(80 - result.size))
      if (result.size < 80) {
        val stillUsed = result.map { it.id }.toSet()
        val passageFallback = remaining.filter {
          it.id !in stillUsed && com.example.model.PassageGroupAssembler.isPassageCategory(it.category)
        }
        listOf(YdsCategory.CLOZE_TEST, YdsCategory.READING).forEach { cat ->
          if (result.size < 80) {
            result.addAll(
              com.example.model.PassageGroupAssembler.selectGroupedQuestions(
                allQuestions = passageFallback,
                category = cat,
                targetCount = 80 - result.size,
              )
            )
          }
        }
      }
    }
    return result.take(80)
  }

  fun buildCustomQuiz(
    allQuestions: List<YdsQuestion>,
    categories: Set<YdsCategory>,
    requestedCount: Int,
  ): List<YdsQuestion> {
    return com.example.model.PassageGroupAssembler.buildCustomQuiz(
      allQuestions = allQuestions,
      categories = categories,
      requestedCount = requestedCount,
    )
  }

  fun buildPlacement20Exam(allQuestions: List<YdsQuestion>): List<YdsQuestion> {
    val result = mutableListOf<YdsQuestion>()
    com.example.model.StudyPlannerEngine.PLACEMENT_20_BLUEPRINT.forEach { (category, count) ->
      val inCategory = allQuestions.filter { it.category == category }
      if (com.example.model.PassageGroupAssembler.isPassageCategory(category)) {
        result.addAll(
          com.example.model.PassageGroupAssembler.selectGroupedQuestions(
            allQuestions = inCategory,
            category = category,
            targetCount = count,
          )
        )
      } else {
        result.addAll(inCategory.shuffled().take(count))
      }
    }
    if (result.size < 20) {
      val usedIds = result.map { it.id }.toSet()
      val remaining = allQuestions.filterNot { it.id in usedIds }
      val nonPassageRemaining = remaining.filterNot {
        com.example.model.PassageGroupAssembler.isPassageCategory(it.category)
      }.shuffled()
      result.addAll(nonPassageRemaining.take(20 - result.size))
    }
    return result.take(20)
  }
}

package com.example

import com.example.data.TopicQuizCatalog
import com.example.data.YdsStudyTopicsRepository
import com.example.model.ExamAttempt
import com.example.model.ExamHistoryArchivePolicy
import com.example.model.PassageGroupAssembler
import com.example.model.StudyPlannerEngine
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.model.VocabDeck
import com.example.model.WeeklyAnalyticsEngine
import com.example.model.WordHuntEngine
import com.example.model.WordHuntOutcome
import com.example.model.YdsCategory
import com.example.model.YdsCategoryClassifier
import com.example.model.YdsQuestion
import com.example.service.PdfQuestionNormalizer
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end pure-JVM audit test across every bundled asset and every mode in YDS Kampi.
 */
class AllModesAuditTest {

  // Minimal RFC-8259 JSON parser for pure-JVM unit tests (avoids Android's stubbed org.json).
  private class MiniJsonParser(private val src: String) {
    private var i = 0
    fun parse(): Any? { skipWs(); return readValue() }
    private fun skipWs() { while (i < src.length && src[i].isWhitespace()) i++ }
    private fun readValue(): Any? {
      skipWs()
      return when (src[i]) {
        '{' -> readObject()
        '[' -> readArray()
        '"' -> readString()
        't' -> { i += 4; true }
        'f' -> { i += 5; false }
        'n' -> { i += 4; null }
        else -> readNumber()
      }
    }
    private fun readObject(): Map<String, Any?> {
      val map = LinkedHashMap<String, Any?>()
      i++ // '{'
      skipWs()
      if (src[i] == '}') { i++; return map }
      while (true) {
        skipWs()
        val key = readString()
        skipWs(); i++ // ':'
        map[key] = readValue()
        skipWs()
        if (src[i] == '}') { i++; break }
        i++ // ','
      }
      return map
    }
    private fun readArray(): List<Any?> {
      val list = mutableListOf<Any?>()
      i++ // '['
      skipWs()
      if (src[i] == ']') { i++; return list }
      while (true) {
        list.add(readValue())
        skipWs()
        if (src[i] == ']') { i++; break }
        i++ // ','
      }
      return list
    }
    private fun readString(): String {
      i++ // '"'
      val sb = StringBuilder()
      while (i < src.length) {
        val c = src[i++]
        if (c == '"') return sb.toString()
        if (c == '\\') {
          when (val e = src[i++]) {
            '"', '\\', '/' -> sb.append(e)
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            'b' -> sb.append('\b')
            'f' -> sb.append('\u000C')
            'u' -> {
              val hex = src.substring(i, i + 4)
              i += 4
              sb.append(hex.toInt(16).toChar())
            }
            else -> sb.append(e)
          }
        } else {
          sb.append(c)
        }
      }
      return sb.toString()
    }
    private fun readNumber(): Number {
      val start = i
      while (i < src.length && (src[i].isDigit() || src[i] in "-+.eE")) i++
      val s = src.substring(start, i)
      return if (s.contains('.') || s.contains('e') || s.contains('E')) s.toDouble() else s.toLong()
    }
  }

  private fun assetsDir(): File {
    val candidates = listOf(
      File("src/main/assets"),
      File("app/src/main/assets"),
    )
    return candidates.firstOrNull { it.exists() && it.isDirectory }
      ?: error("Could not locate assets directory from ${File(".").absolutePath}")
  }

  private fun Map<String, Any?>.cleanStr(key: String): String {
    val v = (this[key] as? String)?.trim().orEmpty()
    return if (v.equals("null", ignoreCase = true)) "" else v
  }

  @Suppress("UNCHECKED_CAST")
  private fun loadBundledQuestions(): List<YdsQuestion> {
    val file = File(assetsDir(), "yds_questions.json")
    val array = MiniJsonParser(file.readText()).parse() as List<Map<String, Any?>>
    return array.map { obj ->
      val options = (obj["options"] as List<Any?>).map { it.toString() }
      val examTag = obj.cleanStr("examTag")
      val realOsym = (obj["realOsym"] as? Boolean == true) && examTag.isNotBlank()
      YdsQuestion(
        id = obj.cleanStr("id"),
        category = YdsCategory.fromNameSafe(obj.cleanStr("category")),
        passageGroupId = obj.cleanStr("passageGroupId").takeIf { it.isNotBlank() },
        passage = obj.cleanStr("passage").takeIf { it.isNotBlank() },
        stem = obj.cleanStr("stem"),
        examTag = examTag,
        realOsym = realOsym,
        options = options,
        correctIndex = (obj["correctIndex"] as Number).toInt(),
        explanation = obj.cleanStr("explanation"),
        sourceLabel = obj.cleanStr("sourceLabel").ifBlank { "YDS Kampı Arşivi" },
      )
    }
  }

  @Suppress("UNCHECKED_CAST")
  private fun loadBundledVocab(): List<VocabCard> {
    return VocabDeck.entries.flatMap { deck ->
      val file = File(assetsDir(), deck.assetFileName)
      assertTrue("Missing asset file ${deck.assetFileName}", file.exists())
      val array = MiniJsonParser(file.readText()).parse() as List<Map<String, Any?>>
      array.map { obj ->
        val synonyms = (obj["synonyms"] as List<Any?>).map { it.toString() }
        VocabCard(
          id = obj.cleanStr("id"),
          word = obj.cleanStr("word"),
          partOfSpeech = obj.cleanStr("partOfSpeech"),
          frequencyRank = (obj["frequencyRank"] as Number).toInt(),
          frequencyTier = obj.cleanStr("frequencyTier"),
          turkishMeaning = obj.cleanStr("turkishMeaning"),
          synonyms = synonyms,
          exampleEn = obj.cleanStr("exampleEn"),
          exampleTr = obj.cleanStr("exampleTr"),
          deck = deck,
          usageNote = obj.cleanStr("usageNote"),
        )
      }
    }
  }

  @Test
  fun audit01_bundledQuestionsIntegrityAndClozeCohesion() {
    val questions = loadBundledQuestions()
    println("AUDIT_STATS: Total bundled questions = ${questions.size}")
    assertTrue("Expected at least 300 bundled questions", questions.size >= 300)

    val ids = questions.map { it.id }
    val duplicateIds = ids.groupingBy { it }.eachCount().filter { it.value > 1 }
    assertTrue("Duplicate question IDs found: $duplicateIds", duplicateIds.isEmpty())

    val brokenQuestions = mutableListOf<String>()
    val structuralFailures = mutableListOf<String>()

    for (q in questions) {
      if (q.options.size != 5) brokenQuestions += "${q.id}: options=${q.options.size}"
      if (q.correctIndex !in 0..4) brokenQuestions += "${q.id}: correctIndex=${q.correctIndex}"
      if (q.stem.isBlank() && q.cleanPassage().isNullOrBlank()) brokenQuestions += "${q.id}: empty stem+passage"
      if (q.options.any { it.isBlank() }) brokenQuestions += "${q.id}: blank option"
      if (!YdsCategoryClassifier.isStructurallyValid(q)) {
        structuralFailures += "${q.id} (${q.category.name}): stem='${q.stem.take(60)}' passageLen=${q.cleanPassage()?.length ?: 0}"
      }
    }

    println("AUDIT_STATS: Category counts = ${questions.groupingBy { it.category }.eachCount()}")
    println("AUDIT_STATS: Structural failures (${structuralFailures.size}): ${structuralFailures.take(15)}")
    assertTrue("Broken questions: $brokenQuestions", brokenQuestions.isEmpty())

    // Check Cloze Test groups
    val cloze = questions.filter { it.category == YdsCategory.CLOZE_TEST }
    val clozeGroups = cloze.groupBy { PassageGroupAssembler.effectiveGroupKey(it) }
    val clozeSizes = clozeGroups.values.map { it.size }
    println("AUDIT_STATS: Cloze total=${cloze.size}, groups=${clozeGroups.size}, sizes=$clozeSizes")
    val orphanCloze = clozeGroups.filterValues { it.size < 5 }
    println("AUDIT_STATS: Non-5 Cloze groups (${orphanCloze.size}): ${orphanCloze.keys}")

    // Check Reading groups
    val reading = questions.filter { it.category == YdsCategory.READING }
    val readingGroups = reading.groupBy { PassageGroupAssembler.effectiveGroupKey(it) }
    println("AUDIT_STATS: Reading total=${reading.size}, groups=${readingGroups.size}, sizes=${readingGroups.values.map { it.size }}")

    // Check Translation directions
    val trans = questions.filter { it.category == YdsCategory.TRANSLATION }
    val transEnTr = TopicQuizCatalog.groups.first { it.category == YdsCategory.TRANSLATION }
      .subTopics.first { it.id == "trans_en_tr" }
    val transTrEn = TopicQuizCatalog.groups.first { it.category == YdsCategory.TRANSLATION }
      .subTopics.first { it.id == "trans_tr_en" }
    val enTrMatches = trans.filter { TopicQuizCatalog.questionMatchesSubTopic(it, transEnTr) }
    val trEnMatches = trans.filter { TopicQuizCatalog.questionMatchesSubTopic(it, transTrEn) }
    println("AUDIT_STATS: Translation total=${trans.size}, en->tr=${enTrMatches.size}, tr->en=${trEnMatches.size}")
    trans.take(4).forEach { q ->
      println("AUDIT_TRANS_SAMPLE: id=${q.id} stem='${q.stem.take(90)}' opt0='${q.options.firstOrNull()?.take(50)}'")
    }
    assertTrue("EN->TR translation questions must be detected!", enTrMatches.isNotEmpty())
    assertTrue("TR->EN translation questions must be detected!", trEnMatches.isNotEmpty())
  }

  @Test
  fun audit02_placement20AndMock80Assembly() {
    val questions = loadBundledQuestions()

    // Placement 20
    val placement = mutableListOf<YdsQuestion>()
    StudyPlannerEngine.PLACEMENT_20_BLUEPRINT.forEach { (cat, count) ->
      val inCat = questions.filter { it.category == cat }
      if (PassageGroupAssembler.isPassageCategory(cat)) {
        placement.addAll(PassageGroupAssembler.selectGroupedQuestions(inCat, cat, count, Random(42)))
      } else {
        placement.addAll(inCat.shuffled(Random(42)).take(count))
      }
    }
    assertEquals("Placement must assemble 20 questions", 20, placement.size)
    assertEquals("No duplicate IDs in Placement 20", 20, placement.map { it.id }.distinct().size)

    // Verify Cloze questions in Placement 20 share the SAME passage and ascending blank numbers
    val placementCloze = placement.filter { it.category == YdsCategory.CLOZE_TEST }
    assertEquals(3, placementCloze.size)
    assertEquals(
      "Placement Cloze questions must come from 1 cohesive passage",
      1,
      placementCloze.map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct().size,
    )
    val placementBlanks = placementCloze.mapNotNull { PassageGroupAssembler.extractBlankNumber(it) }
    assertEquals("Placement Cloze blanks must be ascending", placementBlanks.sorted(), placementBlanks)

    // Mock 80
    val mock = mutableListOf<YdsQuestion>()
    YdsCategory.entries.forEach { cat ->
      val inCat = questions.filter { it.category == cat }
      if (PassageGroupAssembler.isPassageCategory(cat)) {
        mock.addAll(PassageGroupAssembler.selectGroupedQuestions(inCat, cat, cat.officialMockCount, Random(7)))
      } else {
        mock.addAll(inCat.shuffled(Random(7)).take(cat.officialMockCount))
      }
    }
    assertEquals("Mock must assemble 80 questions", 80, mock.size)
    assertEquals("No duplicate IDs in Mock 80", 80, mock.map { it.id }.distinct().size)

    // Verify Mock 80 Cloze has exactly 2 passages of 5 questions each, ordered ascending
    val mockCloze = mock.filter { it.category == YdsCategory.CLOZE_TEST }
    assertEquals(10, mockCloze.size)
    val first5Key = mockCloze.take(5).map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct()
    val next5Key = mockCloze.drop(5).map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct()
    assertEquals("First 5 Cloze questions must share 1 passage", 1, first5Key.size)
    assertEquals("Next 5 Cloze questions must share 1 passage", 1, next5Key.size)
    assertTrue("Two Cloze passages must be distinct", first5Key.first() != next5Key.first())
  }

  @Test
  fun audit03_all10TopicQuizGroupsAndAll36SubTopics() {
    val questions = loadBundledQuestions()
    assertEquals("Must have all 10 YDS categories in TopicQuizCatalog", 10, TopicQuizCatalog.groups.size)
    val groupCats = TopicQuizCatalog.groups.map { it.category }.toSet()
    assertEquals(YdsCategory.entries.toSet(), groupCats)

    val allSubIds = TopicQuizCatalog.groups.flatMap { it.subTopics }.map { it.id }
    assertEquals("All subtopic IDs must be unique", allSubIds.size, allSubIds.distinct().size)

    for (group in TopicQuizCatalog.groups) {
      assertTrue("${group.title} should have >= 2 subtopics", group.subTopics.size >= 2)
      for (sub in group.subTopics) {
        val matchCount = TopicQuizCatalog.countMatchingSubTopicQuestions(questions, sub)
        val assembled = TopicQuizCatalog.assembleSubTopicQuiz(questions, sub, Random(123))
        println("AUDIT_SUBTOPIC: ${group.category.name}/${sub.id} -> matches=$matchCount, assembled=${assembled.size}")
        assertEquals(
          "Subtopic ${sub.id} should assemble exactly ${sub.questionCount} questions from bundled pool",
          sub.questionCount,
          assembled.size,
        )
        assertEquals(
          "Subtopic ${sub.id} must have no duplicate questions",
          assembled.size,
          assembled.map { it.id }.distinct().size,
        )
        assertTrue(
          "Subtopic ${sub.id} must only contain ${group.category}",
          assembled.all { it.category == group.category },
        )

        if (group.category == YdsCategory.CLOZE_TEST) {
          // Must be 2 contiguous cohesive passages of 5 questions each, blanks ascending!
          val p1 = assembled.take(5)
          val p2 = assembled.drop(5)
          assertEquals("Cloze ${sub.id} part 1 must share 1 passage", 1, p1.map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct().size)
          assertEquals("Cloze ${sub.id} part 2 must share 1 passage", 1, p2.map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct().size)
          val b1 = p1.mapNotNull { PassageGroupAssembler.extractBlankNumber(it) }
          val b2 = p2.mapNotNull { PassageGroupAssembler.extractBlankNumber(it) }
          assertEquals("Cloze ${sub.id} part 1 blanks ascending", b1.sorted(), b1)
          assertEquals("Cloze ${sub.id} part 2 blanks ascending", b2.sorted(), b2)
        }
      }
    }
  }

  @Test
  fun audit04_customQuizCombinations() {
    val questions = loadBundledQuestions()

    // Single categories
    for (cat in YdsCategory.entries) {
      val q10 = PassageGroupAssembler.buildCustomQuiz(questions, setOf(cat), 10, Random(9))
      assertEquals("Single category $cat 10-question quiz", 10, q10.size)
      assertEquals(10, q10.map { it.id }.distinct().size)
    }

    // Multi-category including passage categories (like Dashboard Gramer Hazinesi & Okuma Atölyesi)
    val grammarCloze = PassageGroupAssembler.buildCustomQuiz(
      questions,
      setOf(YdsCategory.GRAMMAR, YdsCategory.CLOZE_TEST),
      10,
      Random(11),
    )
    assertEquals(10, grammarCloze.size)
    val clozeInMix = grammarCloze.filter { it.category == YdsCategory.CLOZE_TEST }
    if (clozeInMix.isNotEmpty()) {
      assertEquals(
        "Cloze questions in mixed quiz must belong to 1 cohesive passage",
        1,
        clozeInMix.map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct().size,
      )
    }

    val readingPara = PassageGroupAssembler.buildCustomQuiz(
      questions,
      setOf(YdsCategory.READING, YdsCategory.PARAGRAPH_COMPLETION),
      10,
      Random(12),
    )
    assertEquals(10, readingPara.size)

    // OSYM_ONLY filter check
    val osymOnly = questions.filter { it.realOsym }
    println("AUDIT_STATS: realOsym count = ${osymOnly.size}")
  }

  @Test
  fun audit05_studyTopicsAndWorkedExamplesIntegrity() {
    val topics = YdsStudyTopicsRepository.allTopics
    assertEquals(6, topics.size)
    val subTopics = topics.flatMap { it.subTopics }
    println("AUDIT_STATS: Study main topics=${topics.size}, subtopics=${subTopics.size}")
    assertEquals(subTopics.size, subTopics.map { it.id }.distinct().size)

    for (sub in subTopics) {
      assertTrue("${sub.id} title blank", sub.title.isNotBlank())
      assertTrue("${sub.id} summary blank", sub.summary.isNotBlank())
      assertTrue("${sub.id} keyRules empty", sub.keyRules.isNotEmpty())
      assertTrue("${sub.id} questionTypes empty", sub.questionTypes.isNotEmpty())
      assertTrue("${sub.id} solvingTactics empty", sub.solvingTactics.isNotEmpty())
      val ex = sub.example
      assertTrue("${sub.id} example stem blank", ex.stem.isNotBlank())
      assertEquals("${sub.id} example must have 5 options", 5, ex.options.size)
      assertTrue("${sub.id} example correctIndex invalid", ex.correctIndex in 0..4)
      assertTrue("${sub.id} example tacticalSolution blank", ex.tacticalSolution.isNotBlank())
    }
  }

  @Test
  fun audit06_vocabDecksAndWordHuntAcrossAllDecks() {
    val allVocab = loadBundledVocab()
    println("AUDIT_STATS: Total vocab cards=${allVocab.size}, byDeck=${allVocab.groupingBy { it.deck }.eachCount()}")
    assertTrue("Expected > 200 vocab cards", allVocab.size > 200)

    val dupIds = allVocab.map { it.id }.groupingBy { it }.eachCount().filter { it.value > 1 }
    assertTrue("Duplicate vocab IDs: $dupIds", dupIds.isEmpty())

    for (card in allVocab) {
      assertTrue("Blank word in ${card.id}", card.word.isNotBlank())
      assertTrue("Blank Turkish meaning in ${card.id}", card.turkishMeaning.isNotBlank())
      assertTrue("Blank exampleEn in ${card.id}", card.exampleEn.isNotBlank())
      assertTrue("Blank exampleTr in ${card.id}", card.exampleTr.isNotBlank())
    }

    // Exercise WordHuntEngine on EVERY deck individually + combined
    for (deck in VocabDeck.entries) {
      val deckCards = allVocab.filter { it.deck == deck }
      var state = WordHuntEngine.startNewGame(deckCards, Random(5))
      assertFalse("WordHunt must start active for $deck", state.isFinished)
      assertNotNull(state.currentRound)
      assertEquals(5, state.currentRound!!.options.size)

      // Play 10 rounds (correct, timeout, wrong)
      state = WordHuntEngine.submitAnswer(state, state.currentRound!!.correctIndex)
      assertEquals(WordHuntOutcome.CORRECT, state.lastOutcome)
      assertEquals(1, state.correctCount)

      state = WordHuntEngine.advanceToNextRound(state, deckCards, Random(6))
      state = WordHuntEngine.handleTimeout(state)
      assertEquals(WordHuntOutcome.TIMEOUT_SKIPPED, state.lastOutcome)
      assertEquals("Timeout must NOT count as wrong", 0, state.wrongCount)

      // Test 3 wrongs terminate game
      for (w in 1..3) {
        state = WordHuntEngine.advanceToNextRound(state, deckCards, Random(10 + w))
        val wrongIdx = (state.currentRound!!.correctIndex + 1) % 5
        state = WordHuntEngine.submitAnswer(state, wrongIdx)
        assertEquals(w, state.wrongCount)
      }
      assertTrue("3 wrongs must end WordHunt for $deck", state.isFinished)
    }

    // Edge case: small deck wrap-around duplicate missedCards check!
    val tinyDeck = allVocab.take(5)
    var tinyState = WordHuntEngine.startNewGame(tinyDeck, Random(99))
    var backToBackRepeats = 0
    for (step in 0 until 20) {
      val prevId = tinyState.currentRound?.card?.id
      tinyState = WordHuntEngine.submitAnswer(tinyState, tinyState.currentRound!!.correctIndex)
      tinyState = WordHuntEngine.advanceToNextRound(tinyState, tinyDeck, Random(100 + step))
      if (tinyState.currentRound?.card?.id == prevId) {
        backToBackRepeats++
      }
    }
    println("AUDIT_STATS: WordHunt tiny-deck back-to-back repeats = $backToBackRepeats")
  }

  @Test
  fun audit07_plannerAnalyticsArchiveAndPdfNormalizer() {
    val profile = UserProfile(userId = "u1", displayName = "Test", targetScore = 85L, dailyStreak = 4L)
    val plan = StudyPlannerEngine.buildDailyPlan(
      profile = profile,
      estimatedYdsScore = 65.0,
      categoryAccuracyRatios = mapOf(YdsCategory.CLOZE_TEST to (2 to 10)),
      dueVocabCount = 7,
      activeMistakeCount = 4,
      manualCompletedTaskIds = emptySet(),
      todayQuestionsSolved = 0,
    )
    assertEquals(3, plan.tasks.size)

    val weekly = WeeklyAnalyticsEngine.buildWeeklyAnalytics(
      attempts = emptyList(),
      dailyTaskLogs = emptyList(),
      defaultTargetQuestions = plan.targetQuestionCount,
    )
    assertEquals(7, weekly.days.size)

    val attempts = (1..8).map { i ->
      ExamAttempt(id = "att_$i", title = "Test $i", score = 70.0 + i, pinnedToActive = (i == 8))
    }
    val partitioned = ExamHistoryArchivePolicy.partition(attempts)
    assertEquals(6, partitioned.activeAttempts.size)
    assertEquals(2, partitioned.archivedAttempts.size)

    // PDF Normalizer sanity
    val normalized = PdfQuestionNormalizer.normalizeSingle(
      YdsQuestion(
        id = "raw",
        category = YdsCategory.VOCAB,
        stem = "The researchers decided to ---- the experiment due to safety concerns.",
        options = listOf("call off", "put on", "look into", "bring up", "turn in"),
        correctIndex = 0,
      ),
      sourceLabel = "YDS 2024.pdf",
    )
    assertNotNull("Valid PDF vocab question must pass normalizer", normalized)
  }
}

package com.example.model

import java.util.Locale
import kotlin.random.Random

/**
 * Keeps passage-based YDS questions (CLOZE_TEST and READING) grouped by their shared passage
 * and ordered sequentially by blank number / question order — even for Firestore or PDF-imported
 * questions that do not carry an explicit [YdsQuestion.passageGroupId].
 */
object PassageGroupAssembler {

  private val blankTokenInPassageRegex = Regex("\\((\\d{1,3})\\)\\s*[-–—_]{2,}")
  private val blankNumInStemPatterns = listOf(
    Regex("(\\d{1,3})\\s*(?:numaralı|no['’]?lu|nolu|\\.|-)\\s*boşlu", RegexOption.IGNORE_CASE),
    Regex("boşluk\\s*(?:no\\.?\\s*)?(\\d{1,3})", RegexOption.IGNORE_CASE),
    Regex("\\bblank\\s*(?:#|no\\.?\\s*)?(\\d{1,3})\\b", RegexOption.IGNORE_CASE),
    Regex("\\((\\d{1,3})\\)"),
  )
  private val standaloneNumberRegex = Regex("\\b(\\d{1,3})\\b")
  private val nonAlphaNumRegex = Regex("[^a-z0-9]")

  fun isPassageCategory(category: YdsCategory): Boolean {
    return category == YdsCategory.CLOZE_TEST || category == YdsCategory.READING
  }

  /**
   * Computes a canonical grouping key for a passage-based question.
   * Questions with the same explicit [YdsQuestion.passageGroupId] OR the same normalized
   * passage text are always placed in the same cohesive group.
   */
  fun effectiveGroupKey(question: YdsQuestion): String {
    val explicitId = question.passageGroupId?.trim()
    if (!explicitId.isNullOrBlank()) {
      return "gid:${question.category.name}:$explicitId"
    }
    val passage = question.cleanPassage()
    if (!passage.isNullOrBlank()) {
      // Strip blank numbers/dashes so minor formatting variations like "(17) ---" vs "(17)----"
      // never split questions that belong to the exact same passage.
      val withoutBlankMarks = blankTokenInPassageRegex.replace(passage, " ")
      val alphaNum = nonAlphaNumRegex.replace(withoutBlankMarks.lowercase(Locale.US), "")
      if (alphaNum.length >= 40) {
        val signature = if (alphaNum.length >= 160) {
          "${alphaNum.take(110)}|${alphaNum.takeLast(50)}"
        } else {
          alphaNum
        }
        return "ptxt:${question.category.name}:$signature"
      }
    }
    return "solo:${question.id}"
  }

  /**
   * Extracts the blank number referenced by a CLOZE_TEST question (e.g. 1..5 or 17..21).
   */
  fun extractBlankNumber(question: YdsQuestion): Int? {
    val candidates = listOfNotNull(
      question.stem.cleanOptional(),
      question.displayStem().cleanOptional(),
    ).distinct()

    for (text in candidates) {
      for (pattern in blankNumInStemPatterns) {
        val num = pattern.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (num != null && num in 1..200) return num
      }
    }

    if (question.category == YdsCategory.CLOZE_TEST) {
      val shortStem = question.stem.cleanOptional().orEmpty()
      if (shortStem.length in 4..140) {
        val fallbackNum = standaloneNumberRegex.find(shortStem)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (fallbackNum != null && fallbackNum in 1..200) return fallbackNum
      }
      val passageBlanks = extractPassageBlankNumbers(question.cleanPassage())
      if (passageBlanks.size == 1) {
        return passageBlanks.first()
      }
    }
    return null
  }

  /**
   * Lists all numbered blanks `(N)----` appearing in a Cloze passage in order of appearance.
   */
  fun extractPassageBlankNumbers(passage: String?): List<Int> {
    val clean = passage.cleanOptional() ?: return emptyList()
    return blankTokenInPassageRegex.findAll(clean)
      .mapNotNull { it.groupValues.getOrNull(1)?.toIntOrNull() }
      .toList()
  }

  private data class RankedPassageGroup(
    val key: String,
    val questions: List<YdsQuestion>,
    val tier: Int,
  )

  private fun buildRankedGroups(
    categoryQuestions: List<YdsQuestion>,
    category: YdsCategory,
    random: Random,
  ): List<RankedPassageGroup> {
    if (categoryQuestions.isEmpty()) return emptyList()

    val grouped = categoryQuestions.groupBy { effectiveGroupKey(it) }
    val ranked = grouped.map { (key, rawMembers) ->
      val orderedMembers = if (category == YdsCategory.CLOZE_TEST) {
        val sorted = rawMembers.sortedWith(
          compareBy<YdsQuestion> { extractBlankNumber(it) ?: Int.MAX_VALUE }
            .thenBy { it.id }
        )
        // Avoid duplicate blank numbers within the same passage group
        val seenBlanks = mutableSetOf<Int>()
        sorted.filter { q ->
          val blank = extractBlankNumber(q)
          blank == null || seenBlanks.add(blank)
        }
      } else {
        rawMembers.sortedBy { it.id }
      }

      val tier = computeGroupTier(category, orderedMembers)
      RankedPassageGroup(key = key, questions = orderedMembers, tier = tier)
    }

    // Group by tier (best cohesive passages first), randomize order within each tier
    return ranked
      .groupBy { it.tier }
      .toSortedMap()
      .values
      .flatMap { sameTier -> sameTier.shuffled(random) }
  }

  private fun computeGroupTier(category: YdsCategory, orderedMembers: List<YdsQuestion>): Int {
    if (orderedMembers.isEmpty()) return 9
    if (category == YdsCategory.CLOZE_TEST) {
      val passageBlanks = extractPassageBlankNumbers(orderedMembers.first().cleanPassage())
      val firstMemberBlank = extractBlankNumber(orderedMembers.first())
      val startsAtPassageStart = passageBlanks.isEmpty() || firstMemberBlank == passageBlanks.first()
      val coversAllPassageBlanks = passageBlanks.size >= 2 && orderedMembers.size >= passageBlanks.size
      return when {
        orderedMembers.size >= 4 && startsAtPassageStart && (coversAllPassageBlanks || passageBlanks.isEmpty()) -> 0
        orderedMembers.size >= 2 && startsAtPassageStart -> 1
        orderedMembers.size >= 2 -> 2
        orderedMembers.size == 1 && passageBlanks.size <= 1 -> 3
        else -> 4 // Single orphan question ripped out of a multi-blank passage — dead last
      }
    }
    // READING
    return when {
      orderedMembers.size >= 4 -> 0
      orderedMembers.size >= 2 -> 1
      else -> 2
    }
  }

  /**
   * Counts questions that belong to cohesive multi-question passages (size >= 2) for [category].
   */
  fun countCohesiveQuestions(questions: List<YdsQuestion>, category: YdsCategory): Int {
    val inCategory = questions.filter { it.category == category }
    if (!isPassageCategory(category)) return inCategory.size
    return inCategory
      .groupBy { effectiveGroupKey(it) }
      .values
      .filter { it.size >= 2 }
      .sumOf { it.size }
  }

  /**
   * Selects up to [targetCount] questions for a passage-based category (CLOZE_TEST or READING),
   * strictly preserving passage cohesion and ascending blank/question order.
   */
  fun selectGroupedQuestions(
    allQuestions: List<YdsQuestion>,
    category: YdsCategory,
    targetCount: Int,
    random: Random = Random.Default,
  ): List<YdsQuestion> {
    if (targetCount <= 0) return emptyList()
    val inCategory = allQuestions.filter { it.category == category }
    if (inCategory.isEmpty()) return emptyList()

    val pool = buildRankedGroups(inCategory, category, random).toMutableList()
    val selected = mutableListOf<YdsQuestion>()
    var remaining = targetCount

    while (remaining > 0 && pool.isNotEmpty()) {
      val bestTier = pool.minOf { it.tier }

      // Prefer a complete multi-question group in the best tier (or tier <= 1) that fits cleanly
      val exactCohesiveIdx = pool.indexOfFirst {
        it.tier <= bestTier.coerceAtMost(1) && it.questions.size in 2..remaining
      }
      if (exactCohesiveIdx >= 0) {
        val chosen = pool.removeAt(exactCohesiveIdx)
        selected.addAll(chosen.questions)
        remaining -= chosen.questions.size
        continue
      }

      // If remaining is smaller than a full cohesive passage (e.g. 3 in Placement 20),
      // take the FIRST `remaining` sequential blanks from the best cohesive passage instead of
      // falling back to broken single-blank orphan fragments.
      val topIdx = pool.indexOfFirst { it.tier == bestTier }
      val chosen = pool.removeAt(if (topIdx >= 0) topIdx else 0)
      val slice = chosen.questions.take(remaining)
      selected.addAll(slice)
      remaining -= slice.size
    }

    return selected
  }

  /**
   * Assembles a custom quiz for the chosen [categories] and [requestedCount],
   * ensuring Cloze Test and Reading questions ALWAYS stay grouped by passage and in sequential
   * blank/question order.
   */
  fun buildCustomQuiz(
    allQuestions: List<YdsQuestion>,
    categories: Set<YdsCategory>,
    requestedCount: Int,
    random: Random = Random.Default,
  ): List<YdsQuestion> {
    val target = requestedCount.coerceIn(1, 50)
    val activeCategories = categories.ifEmpty { YdsCategory.entries.toSet() }
    val filtered = allQuestions.filter { it.category in activeCategories }
    if (filtered.isEmpty()) return emptyList()

    // Single passage category (e.g. Cloze Test only or Reading only)
    if (activeCategories.size == 1) {
      val onlyCat = activeCategories.first()
      return if (isPassageCategory(onlyCat)) {
        selectGroupedQuestions(filtered, onlyCat, target, random)
      } else {
        filtered.shuffled(random).take(target)
      }
    }

    // Multiple categories selected: separate passage categories from standalone categories
    val passageCats = activeCategories.filter { isPassageCategory(it) }
    val standaloneCats = activeCategories.filterNot { isPassageCategory(it) }

    val availablePassageByCat = passageCats.associateWith { cat ->
      filtered.filter { it.category == cat }
    }.filterValues { it.isNotEmpty() }

    val standalonePool = filtered
      .filter { it.category in standaloneCats }
      .shuffled(random)
      .toMutableList()

    if (availablePassageByCat.isEmpty()) {
      return standalonePool.take(target)
    }

    val result = mutableListOf<YdsQuestion>()
    val totalActiveWithStock = availablePassageByCat.size + standaloneCats.count { cat ->
      standalonePool.any { it.category == cat }
    }.coerceAtLeast(if (standalonePool.isNotEmpty()) 1 else 0)

    // Allocate cohesive passage blocks for each selected passage category first
    val passageBlocks = mutableListOf<YdsQuestion>()
    var remainingBudget = target
    val perCatFairShare = (target / totalActiveWithStock.coerceAtLeast(1)).coerceAtLeast(1)

    availablePassageByCat.forEach { (cat, catQuestions) ->
      if (remainingBudget <= 0) return@forEach
      val naturalUnit = if (cat == YdsCategory.CLOZE_TEST) 5 else 4
      // Snap quota to a clean passage multiple when possible so passages stay intact
      val rawQuota = if (standalonePool.isEmpty() && availablePassageByCat.size == 1) {
        remainingBudget
      } else {
        val snapped = ((perCatFairShare + naturalUnit / 2) / naturalUnit).coerceAtLeast(1) * naturalUnit
        snapped.coerceAtMost(remainingBudget)
      }
      val picked = selectGroupedQuestions(catQuestions, cat, rawQuota, random)
      passageBlocks.addAll(picked)
      remainingBudget -= picked.size
    }

    // Fill remaining slots with standalone questions first
    if (remainingBudget > 0 && standalonePool.isNotEmpty()) {
      val takeStandalone = standalonePool.take(remainingBudget)
      result.addAll(takeStandalone)
      remainingBudget -= takeStandalone.size
    }

    // Place cohesive passage blocks contiguously
    result.addAll(passageBlocks)

    // If still short (e.g. standalone pool ran out), top up from remaining passage questions cohesively
    if (remainingBudget > 0) {
      val usedIds = result.map { it.id }.toSet()
      availablePassageByCat.keys.forEach { cat ->
        if (remainingBudget <= 0) return@forEach
        val leftover = filtered.filter { it.category == cat && it.id !in usedIds }
        val extra = selectGroupedQuestions(leftover, cat, remainingBudget, random)
        result.addAll(extra)
        remainingBudget -= extra.size
      }
    }

    return result.take(target)
  }

  /**
   * Computes position metadata (`indexInPassage`, `totalInPassage`, `blankNumber`) for a question
   * inside an active exam session so the UI can show e.g. "Parçadaki 2 / 5 Soru (Boşluk 18)".
   */
  data class PassagePositionInfo(
    val positionInPassage: Int,
    val totalInPassage: Int,
    val blankNumber: Int?,
  )

  fun passagePositionInSession(
    sessionQuestions: List<YdsQuestion>,
    currentIndex: Int,
  ): PassagePositionInfo? {
    val current = sessionQuestions.getOrNull(currentIndex) ?: return null
    if (!isPassageCategory(current.category) || current.cleanPassage().isNullOrBlank()) return null

    val targetKey = effectiveGroupKey(current)
    // Count contiguous run containing currentIndex so repeated passages never merge counts
    var start = currentIndex
    while (start > 0 && effectiveGroupKey(sessionQuestions[start - 1]) == targetKey) {
      start--
    }
    var end = currentIndex
    while (end < sessionQuestions.lastIndex && effectiveGroupKey(sessionQuestions[end + 1]) == targetKey) {
      end++
    }
    val total = end - start + 1
    val pos = currentIndex - start + 1
    return PassagePositionInfo(
      positionInPassage = pos,
      totalInPassage = total,
      blankNumber = if (current.category == YdsCategory.CLOZE_TEST) extractBlankNumber(current) else null,
    )
  }
}

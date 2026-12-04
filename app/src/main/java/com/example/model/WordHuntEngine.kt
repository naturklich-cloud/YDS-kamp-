package com.example.model

import kotlin.random.Random

const val WORD_HUNT_ROUND_DURATION_MS = 8_000L
const val WORD_HUNT_MAX_WRONGS = 3
const val WORD_HUNT_OPTION_COUNT = 5

enum class WordHuntOutcome {
  NONE,
  CORRECT,
  WRONG,
  TIMEOUT_SKIPPED,
}

data class WordHuntRound(
  val card: VocabCard,
  val options: List<String>,
  val correctIndex: Int,
)

data class WordHuntState(
  val isActive: Boolean = false,
  val isFinished: Boolean = false,
  val roundNumber: Int = 0,
  val currentRound: WordHuntRound? = null,
  val usedCardIds: Set<String> = emptySet(),
  val correctCount: Int = 0,
  val wrongCount: Int = 0,
  val maxWrongs: Int = WORD_HUNT_MAX_WRONGS,
  val timeoutCount: Int = 0,
  val streak: Int = 0,
  val bestStreak: Int = 0,
  val remainingMs: Long = WORD_HUNT_ROUND_DURATION_MS,
  val selectedOptionIndex: Int? = null,
  val lastOutcome: WordHuntOutcome = WordHuntOutcome.NONE,
  val missedCards: List<VocabCard> = emptyList(),
) {
  val remainingLives: Int get() = (maxWrongs - wrongCount).coerceAtLeast(0)
}

object WordHuntEngine {

  fun startNewGame(
    pool: List<VocabCard>,
    random: Random = Random.Default,
  ): WordHuntState {
    val validPool = pool.filter { it.word.isNotBlank() && it.turkishMeaning.isNotBlank() }
    val firstRound = buildRound(validPool, emptySet(), random)
      ?: return WordHuntState(isActive = true, isFinished = true)

    return WordHuntState(
      isActive = true,
      isFinished = false,
      roundNumber = 1,
      currentRound = firstRound,
      usedCardIds = setOf(firstRound.card.id),
      correctCount = 0,
      wrongCount = 0,
      maxWrongs = WORD_HUNT_MAX_WRONGS,
      timeoutCount = 0,
      streak = 0,
      bestStreak = 0,
      remainingMs = WORD_HUNT_ROUND_DURATION_MS,
      selectedOptionIndex = null,
      lastOutcome = WordHuntOutcome.NONE,
      missedCards = emptyList(),
    )
  }

  fun buildRound(
    pool: List<VocabCard>,
    usedCardIds: Set<String>,
    random: Random = Random.Default,
  ): WordHuntRound? {
    val validPool = pool.filter { it.word.isNotBlank() && it.turkishMeaning.isNotBlank() }
    if (validPool.isEmpty()) return null

    val unseen = validPool.filterNot { it.id in usedCardIds }
    val candidates = unseen.ifEmpty { validPool }
    val target = candidates[random.nextInt(candidates.size)]
    val correctMeaning = target.turkishMeaning.trim()
    val correctNorm = correctMeaning.lowercase()

    val sameDeckDistractors = validPool
      .asSequence()
      .filter { it.id != target.id && it.deck == target.deck }
      .map { it.turkishMeaning.trim() }
      .filter { it.isNotEmpty() && it.lowercase() != correctNorm }
      .distinctBy { it.lowercase() }
      .toList()
      .shuffled(random)

    val otherDeckDistractors = validPool
      .asSequence()
      .filter { it.id != target.id && it.deck != target.deck }
      .map { it.turkishMeaning.trim() }
      .filter { it.isNotEmpty() && it.lowercase() != correctNorm }
      .distinctBy { it.lowercase() }
      .toList()
      .shuffled(random)

    val seenNorms = mutableSetOf(correctNorm)
    val distractors = mutableListOf<String>()
    for (meaning in sameDeckDistractors + otherDeckDistractors) {
      if (distractors.size >= WORD_HUNT_OPTION_COUNT - 1) break
      if (seenNorms.add(meaning.lowercase())) {
        distractors.add(meaning)
      }
    }

    if (distractors.size < WORD_HUNT_OPTION_COUNT - 1) {
      return null
    }

    val allOptions = (distractors + correctMeaning).shuffled(random)
    val correctIdx = allOptions.indexOfFirst { it.equals(correctMeaning, ignoreCase = true) }
      .coerceAtLeast(0)

    return WordHuntRound(
      card = target,
      options = allOptions,
      correctIndex = correctIdx,
    )
  }

  fun submitAnswer(
    state: WordHuntState,
    selectedOptionIndex: Int,
  ): WordHuntState {
    val round = state.currentRound ?: return state
    if (state.isFinished || state.lastOutcome != WordHuntOutcome.NONE) return state
    if (selectedOptionIndex !in round.options.indices) return state

    val isCorrect = selectedOptionIndex == round.correctIndex
    return if (isCorrect) {
      val nextStreak = state.streak + 1
      state.copy(
        correctCount = state.correctCount + 1,
        streak = nextStreak,
        bestStreak = maxOf(state.bestStreak, nextStreak),
        selectedOptionIndex = selectedOptionIndex,
        lastOutcome = WordHuntOutcome.CORRECT,
      )
    } else {
      val nextWrongs = state.wrongCount + 1
      val finished = nextWrongs >= state.maxWrongs
      val nextMissed = if (state.missedCards.any { it.id == round.card.id }) {
        state.missedCards
      } else {
        state.missedCards + round.card
      }
      state.copy(
        wrongCount = nextWrongs,
        streak = 0,
        selectedOptionIndex = selectedOptionIndex,
        lastOutcome = WordHuntOutcome.WRONG,
        missedCards = nextMissed,
        isFinished = finished,
      )
    }
  }

  fun handleTimeout(state: WordHuntState): WordHuntState {
    if (state.isFinished || state.lastOutcome != WordHuntOutcome.NONE || state.currentRound == null) {
      return state
    }
    // Critical rule: Timeout without marking MUST NOT count as wrong!
    return state.copy(
      timeoutCount = state.timeoutCount + 1,
      streak = 0,
      remainingMs = 0L,
      selectedOptionIndex = null,
      lastOutcome = WordHuntOutcome.TIMEOUT_SKIPPED,
    )
  }

  fun advanceToNextRound(
    state: WordHuntState,
    pool: List<VocabCard>,
    random: Random = Random.Default,
  ): WordHuntState {
    if (state.isFinished) return state
    val validPool = pool.filter { it.word.isNotBlank() && it.turkishMeaning.isNotBlank() }
    val nextUsed = if (state.usedCardIds.size >= validPool.size) {
      if (validPool.size > 1) setOfNotNull(state.currentRound?.card?.id) else emptySet()
    } else {
      state.usedCardIds
    }
    val nextRound = buildRound(validPool, nextUsed, random)
      ?: return state.copy(isFinished = true)

    return state.copy(
      roundNumber = state.roundNumber + 1,
      currentRound = nextRound,
      usedCardIds = nextUsed + nextRound.card.id,
      remainingMs = WORD_HUNT_ROUND_DURATION_MS,
      selectedOptionIndex = null,
      lastOutcome = WordHuntOutcome.NONE,
    )
  }
}

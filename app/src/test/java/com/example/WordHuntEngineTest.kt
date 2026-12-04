package com.example

import com.example.data.AppThemeMode
import com.example.model.VocabCard
import com.example.model.VocabDeck
import com.example.model.WORD_HUNT_OPTION_COUNT
import com.example.model.WORD_HUNT_ROUND_DURATION_MS
import com.example.model.WordHuntEngine
import com.example.model.WordHuntOutcome
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordHuntEngineTest {

  private fun samplePool(): List<VocabCard> {
    val pairs = listOf(
      "mitigate" to "hafifletmek, azaltmak",
      "scrutinize" to "dikkatle incelemek",
      "alleviate" to "yatıştırmak, dindirmek",
      "albeit" to "her ne kadar, -e rağmen",
      "proliferate" to "hızla çoğalmak",
      "compelling" to "ikna edici, çarpıcı",
      "ubiquitous" to "her yerde bulunan",
      "deteriorate" to "kötüleşmek, bozulmak",
    )
    return pairs.mapIndexed { idx, (word, meaning) ->
      VocabCard(
        id = "core_${idx + 1}",
        word = word,
        partOfSpeech = "v.",
        frequencyRank = idx + 1,
        frequencyTier = "Yüksek",
        turkishMeaning = meaning,
        synonyms = emptyList(),
        exampleEn = "Example $word",
        exampleTr = "Örnek $meaning",
        deck = VocabDeck.CORE_200,
      )
    }
  }

  @Test
  fun startNewGame_producesFiveUniqueTurkishOptionsIncludingCorrectAnswer() {
    val pool = samplePool()
    val state = WordHuntEngine.startNewGame(pool, Random(42))
    val round = state.currentRound
    assertNotNull(round)
    assertEquals(WORD_HUNT_OPTION_COUNT, round!!.options.size)
    assertEquals(WORD_HUNT_OPTION_COUNT, round.options.map { it.lowercase() }.toSet().size)
    assertEquals(round.card.turkishMeaning, round.options[round.correctIndex])
    assertEquals(8_000L, WORD_HUNT_ROUND_DURATION_MS)
    assertEquals(WORD_HUNT_ROUND_DURATION_MS, state.remainingMs)
    assertEquals(3, state.remainingLives)
  }

  @Test
  fun timeoutWithoutSelection_doesNotCountAsWrongAndContinuesGame() {
    val pool = samplePool()
    var state = WordHuntEngine.startNewGame(pool, Random(7))

    // Simulate 5 consecutive timeouts without picking an answer
    repeat(5) {
      state = WordHuntEngine.handleTimeout(state)
      assertEquals(WordHuntOutcome.TIMEOUT_SKIPPED, state.lastOutcome)
      assertEquals(0, state.wrongCount)
      assertEquals(3, state.remainingLives)
      assertFalse(state.isFinished)
      state = WordHuntEngine.advanceToNextRound(state, pool, Random(7 + it))
    }

    assertEquals(5, state.timeoutCount)
    assertEquals(0, state.wrongCount)
    assertFalse(state.isFinished)
  }

  @Test
  fun threeWrongAnswers_completesGameAndRecordsMissedWords() {
    val pool = samplePool()
    val rng = Random(99)
    var state = WordHuntEngine.startNewGame(pool, rng)

    // 1 correct answer first
    val firstCorrectIdx = state.currentRound!!.correctIndex
    state = WordHuntEngine.submitAnswer(state, firstCorrectIdx)
    assertEquals(1, state.correctCount)
    assertEquals(0, state.wrongCount)
    assertEquals(WordHuntOutcome.CORRECT, state.lastOutcome)
    state = WordHuntEngine.advanceToNextRound(state, pool, rng)

    // 3 wrong answers should end the game on the 3rd wrong
    repeat(3) { attempt ->
      val round = state.currentRound!!
      val wrongIdx = (round.correctIndex + 1) % round.options.size
      state = WordHuntEngine.submitAnswer(state, wrongIdx)
      assertEquals(WordHuntOutcome.WRONG, state.lastOutcome)
      assertEquals(attempt + 1, state.wrongCount)
      if (attempt < 2) {
        assertFalse(state.isFinished)
        state = WordHuntEngine.advanceToNextRound(state, pool, rng)
      } else {
        assertTrue(state.isFinished)
        assertEquals(0, state.remainingLives)
      }
    }

    assertEquals(3, state.missedCards.size)
    assertEquals(1, state.correctCount)
  }

  @Test
  fun wrapAround_neverRepeatsSameCardBackToBack() {
    val pool = samplePool()
    val rng = Random(123)
    var state = WordHuntEngine.startNewGame(pool, rng)
    var previousId = state.currentRound!!.card.id

    // Cycle across multiple full wraps of the 8-card pool
    repeat(30) {
      state = WordHuntEngine.submitAnswer(state, state.currentRound!!.correctIndex)
      state = WordHuntEngine.advanceToNextRound(state, pool, rng)
      val currentId = state.currentRound!!.card.id
      assertTrue(
        "Card $currentId repeated back-to-back on round ${state.roundNumber}",
        currentId != previousId,
      )
      previousId = currentId
    }
  }

  @Test
  fun repeatedMistakeOnSameCard_deduplicatesMissedCardsList() {
    val pool = samplePool()
    val state = WordHuntEngine.startNewGame(pool, Random(55))
    val round = state.currentRound!!
    val card = round.card
    val wrongIdx = (round.correctIndex + 1) % round.options.size
    val withAlreadyMissed = state.copy(missedCards = listOf(card))

    val afterWrong = WordHuntEngine.submitAnswer(withAlreadyMissed, wrongIdx)
    assertEquals(1, afterWrong.missedCards.size)
    assertEquals(card.id, afterWrong.missedCards.first().id)
  }

  @Test
  fun appThemeMode_togglesCleanlyBetweenLightAndDark() {
    assertEquals(AppThemeMode.DARK, AppThemeMode.LIGHT.toggled())
    assertEquals(AppThemeMode.LIGHT, AppThemeMode.DARK.toggled())
    assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromNameSafe(null))
    assertEquals(AppThemeMode.DARK, AppThemeMode.fromNameSafe("DARK"))
  }
}

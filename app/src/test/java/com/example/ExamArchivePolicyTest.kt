package com.example

import com.example.model.ExamAttempt
import com.example.model.ExamHistoryArchivePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamArchivePolicyTest {

  private fun sampleAttempt(id: String, pinned: Boolean = false): ExamAttempt {
    return ExamAttempt(
      id = id,
      userId = "u1",
      title = "Test $id",
      totalQuestions = 20,
      correctCount = 15,
      wrongCount = 5,
      blankCount = 0,
      score = 75.0,
      pinnedToActive = pinned,
    )
  }

  @Test
  fun archivesEverythingBeyondNewestFiveWhenNonePinned() {
    val all = (1..8).map { sampleAttempt("t$it") }
    val result = ExamHistoryArchivePolicy.partition(all)

    assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), result.activeAttempts.map { it.id })
    assertEquals(listOf("t6", "t7", "t8"), result.archivedAttempts.map { it.id })
  }

  @Test
  fun recalledArchivedAttemptMovesToTopOfActiveListAndLeavesArchive() {
    val all = listOf(
      sampleAttempt("t1"),
      sampleAttempt("t2"),
      sampleAttempt("t3"),
      sampleAttempt("t4"),
      sampleAttempt("t5"),
      sampleAttempt("t6"),
      sampleAttempt("t7", pinned = true),
      sampleAttempt("t8"),
    )
    val result = ExamHistoryArchivePolicy.partition(all)

    assertEquals("t7", result.activeAttempts.first().id)
    assertEquals(listOf("t7", "t1", "t2", "t3", "t4", "t5"), result.activeAttempts.map { it.id })
    assertEquals(listOf("t6", "t8"), result.archivedAttempts.map { it.id })
  }

  @Test
  fun fiveOrFewerAttemptsLeaveArchiveEmpty() {
    val all = (1..5).map { sampleAttempt("t$it") }
    val result = ExamHistoryArchivePolicy.partition(all)

    assertEquals(5, result.activeAttempts.size)
    assertTrue(result.archivedAttempts.isEmpty())
  }
}

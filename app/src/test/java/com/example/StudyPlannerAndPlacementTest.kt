package com.example

import com.example.model.PlanIntensity
import com.example.model.StudyPlannerEngine
import com.example.model.UserProfile
import com.example.model.YdsCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyPlannerAndPlacementTest {

  @Test
  fun placementBlueprintSumsToExactly20Questions() {
    val total = StudyPlannerEngine.PLACEMENT_20_BLUEPRINT.sumOf { it.second }
    assertEquals(20, total)
  }

  @Test
  fun placementScoreFollowsExactCorrectTimesFiveFormula() {
    for (correct in 0..20) {
      val eval = StudyPlannerEngine.evaluatePlacement(correctCount = correct, totalQuestions = 20)
      assertEquals(correct * 5, eval.score)
      assertTrue(eval.recommendedTargetScore in 55..100)
      assertEquals(0, eval.recommendedTargetScore % 5)
    }
  }

  @Test
  fun placementTargetRecommendationAdaptsToExamDeadline() {
    val relaxed = StudyPlannerEngine.evaluatePlacement(
      correctCount = 12, // 60 points
      totalQuestions = 20,
      categoryCorrect = mapOf(YdsCategory.GRAMMAR to 1, YdsCategory.VOCAB to 3),
      categoryTotal = mapOf(YdsCategory.GRAMMAR to 3, YdsCategory.VOCAB to 3),
      daysUntilExam = 100,
    )
    val tight = StudyPlannerEngine.evaluatePlacement(
      correctCount = 12, // 60 points
      totalQuestions = 20,
      daysUntilExam = 10,
    )
    assertEquals(60, relaxed.score)
    assertEquals("B2", relaxed.levelCode)
    assertTrue("Longer prep window should allow a higher realistic target", relaxed.recommendedTargetScore > tight.recommendedTargetScore)
    assertTrue(YdsCategory.GRAMMAR in relaxed.weakestCategories)
  }

  @Test
  fun dailyPlanScalesIntensityByExamCountdownAndScoreGap() {
    val now = 1_750_000_000_000L
    val sprintProfile = UserProfile(
      userId = "u1",
      targetScore = 85L,
      examDateEpochMs = now + 10L * 86_400_000L,
    )
    val sprintPlan = StudyPlannerEngine.buildDailyPlan(
      profile = sprintProfile,
      estimatedYdsScore = 60.0,
      categoryAccuracyRatios = mapOf(YdsCategory.READING to (2 to 10)),
      dueVocabCount = 12,
      activeMistakeCount = 4,
      manualCompletedTaskIds = emptySet(),
      todayQuestionsSolved = 0,
      nowMs = now,
    )
    assertEquals(PlanIntensity.FINAL_SPRINT, sprintPlan.intensity)
    assertEquals(40, sprintPlan.targetQuestionCount)
    assertEquals(3, sprintPlan.tasks.size)
    assertEquals(0, sprintPlan.completedTaskCount)

    val lightProfile = UserProfile(
      userId = "u1",
      targetScore = 80L,
      examDateEpochMs = now + 60L * 86_400_000L,
    )
    val lightPlan = StudyPlannerEngine.buildDailyPlan(
      profile = lightProfile,
      estimatedYdsScore = 78.0,
      categoryAccuracyRatios = emptyMap(),
      dueVocabCount = 0,
      activeMistakeCount = 0,
      manualCompletedTaskIds = setOf(StudyPlannerEngine.TASK_ID_VOCAB),
      todayQuestionsSolved = 15,
      nowMs = now,
    )
    assertEquals(PlanIntensity.LIGHT, lightPlan.intensity)
    assertEquals(15, lightPlan.targetQuestionCount)
    assertTrue(lightPlan.tasks.first { it.id == StudyPlannerEngine.TASK_ID_QUIZ }.isAutoCompleted)
    assertTrue(lightPlan.tasks.first { it.id == StudyPlannerEngine.TASK_ID_VOCAB }.isCompleted)
    assertFalse(lightPlan.tasks.first { it.id == StudyPlannerEngine.TASK_ID_REVIEW }.isCompleted)
    assertEquals(2, lightPlan.completedTaskCount)
  }
}

package com.example

import com.example.model.PassageGroupAssembler
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PassageGroupAssemblerTest {

  private fun clozePassageQuestions(
    passageId: String,
    passageText: String,
    blanks: List<Int>,
    withGroupId: Boolean,
  ): List<YdsQuestion> {
    return blanks.map { blank ->
      YdsQuestion(
        id = "${passageId}_b$blank",
        category = YdsCategory.CLOZE_TEST,
        passageGroupId = if (withGroupId) passageId else null,
        passage = passageText,
        stem = "Parçadaki $blank numaralı boşluğa anlam ve dilbilgisi bakımından uygun düşen ifadeyi bulunuz.",
        options = listOf("A) a", "B) b", "C) c", "D) d", "E) e"),
        correctIndex = 0,
      )
    }
  }

  private val passageA =
    "Urban trees significantly (1)---- summer heat while filtering exhaust particles. (2)----, planners struggle (3)---- compacted soil, yet permeable pavements (4)---- urban roots thrive (5)---- decades."
  private val passageB =
    "Deep-sea hydrothermal vents transformed biology because scientists previously assumed all ecosystems (17)---- sunlight. Specialized microbes convert chemicals (18)---- energy (19)---- complete darkness, (20)---- extreme pressure (21)---- the ocean floor."
  private val passageOrphan =
    "Ancient astronomers tracked planetary orbits (1)---- bronze instruments (2)---- centuries, (3)---- their calculations (4)---- remarkably accurate (5)---- modern standards."

  @Test
  fun customCloze10_groupsFirestoreQuestionsWithoutGroupId_andOrdersBlanksSequentially() {
    // Simulate scrambled Firestore Cloze questions (passageGroupId == null) PLUS a broken orphan blank #4
    val pool = buildList {
      // Orphan blank #4 from an unrelated passage
      addAll(clozePassageQuestions("orphan", passageOrphan, listOf(4), withGroupId = false))
      // Passage A stored in scrambled order without passageGroupId
      addAll(clozePassageQuestions("pA", passageA, listOf(4, 2, 5, 1, 3), withGroupId = false))
      // Passage B stored in scrambled order with passageGroupId
      addAll(clozePassageQuestions("pB", passageB, listOf(21, 19, 17, 20, 18), withGroupId = true))
    }

    val quiz = PassageGroupAssembler.buildCustomQuiz(
      allQuestions = pool,
      categories = setOf(YdsCategory.CLOZE_TEST),
      requestedCount = 10,
      random = Random(42),
    )

    assertEquals(10, quiz.size)

    // First 5 questions must belong to ONE complete passage in strict ascending blank order
    val firstFive = quiz.take(5)
    val firstKeys = firstFive.map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct()
    assertEquals(1, firstKeys.size)
    val firstBlanks = firstFive.map { PassageGroupAssembler.extractBlankNumber(it)!! }
    assertTrue(firstBlanks == listOf(1, 2, 3, 4, 5) || firstBlanks == listOf(17, 18, 19, 20, 21))

    // Next 5 questions must belong to the OTHER complete passage in strict ascending blank order
    val nextFive = quiz.drop(5)
    val nextKeys = nextFive.map { PassageGroupAssembler.effectiveGroupKey(it) }.distinct()
    assertEquals(1, nextKeys.size)
    assertTrue(firstKeys.first() != nextKeys.first())
    val nextBlanks = nextFive.map { PassageGroupAssembler.extractBlankNumber(it)!! }
    assertTrue(nextBlanks == listOf(1, 2, 3, 4, 5) || nextBlanks == listOf(17, 18, 19, 20, 21))

    // Broken orphan blank #4 must NEVER be picked ahead of complete passages
    assertTrue(quiz.none { it.id.startsWith("orphan") })
  }

  @Test
  fun partialSlice_startsAtFirstBlankOfCohesivePassage() {
    val pool = buildList {
      addAll(clozePassageQuestions("orphan", passageOrphan, listOf(4), withGroupId = false))
      addAll(clozePassageQuestions("pA", passageA, listOf(5, 3, 1, 4, 2), withGroupId = false))
    }

    // E.g. Placement 20 asks for 3 Cloze questions
    val picked = PassageGroupAssembler.selectGroupedQuestions(
      allQuestions = pool,
      category = YdsCategory.CLOZE_TEST,
      targetCount = 3,
      random = Random(7),
    )

    assertEquals(3, picked.size)
    assertEquals(listOf(1, 2, 3), picked.map { PassageGroupAssembler.extractBlankNumber(it) })
  }

  @Test
  fun mixedGrammarAndCloze10_keepsClozePassageContiguousAndOrdered() {
    val grammar = (1..10).map { i ->
      YdsQuestion(
        id = "g_$i",
        category = YdsCategory.GRAMMAR,
        stem = "Grammar sentence $i ---- here.",
        options = listOf("A) a", "B) b", "C) c", "D) d", "E) e"),
        correctIndex = 0,
      )
    }
    val cloze = clozePassageQuestions("pA", passageA, listOf(4, 1, 5, 2, 3), withGroupId = false)

    val quiz = PassageGroupAssembler.buildCustomQuiz(
      allQuestions = grammar + cloze,
      categories = setOf(YdsCategory.GRAMMAR, YdsCategory.CLOZE_TEST),
      requestedCount = 10,
      random = Random(123),
    )

    assertEquals(10, quiz.size)
    val clozeIndices = quiz.indices.filter { quiz[it].category == YdsCategory.CLOZE_TEST }
    assertEquals(5, clozeIndices.size)
    // All 5 Cloze questions must be contiguous (back-to-back)
    assertEquals(clozeIndices.last() - clozeIndices.first() + 1, clozeIndices.size)
    // And in strict blank order 1..5
    assertEquals(
      listOf(1, 2, 3, 4, 5),
      clozeIndices.map { PassageGroupAssembler.extractBlankNumber(quiz[it]) },
    )

    // Verify passagePositionInSession reports 1/5 .. 5/5 with blank numbers 1..5
    clozeIndices.forEachIndexed { offset, idx ->
      val pos = PassageGroupAssembler.passagePositionInSession(quiz, idx)!!
      assertEquals(offset + 1, pos.positionInPassage)
      assertEquals(5, pos.totalInPassage)
      assertEquals(offset + 1, pos.blankNumber)
    }
  }
}

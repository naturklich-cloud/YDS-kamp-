package com.example

import com.example.data.ReadingWorkshopCatalog
import com.example.model.READING_REFILL_PER_LEVEL
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.model.ReadingRefillPlanner
import com.example.model.ReadingRefillQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingWorkshopCatalogTest {

  @Test
  fun catalogContainsBalancedLeveledAcademicArticlesWithCompleteAnalysis() {
    val articles = ReadingWorkshopCatalog.allArticles
    assertEquals(9, articles.size)
    assertEquals(3, ReadingWorkshopCatalog.articlesByLevel(ReadingLevel.B1).size)
    assertEquals(3, ReadingWorkshopCatalog.articlesByLevel(ReadingLevel.B2).size)
    assertEquals(3, ReadingWorkshopCatalog.articlesByLevel(ReadingLevel.C1).size)
    assertEquals(articles.size, articles.map { it.id }.toSet().size)

    articles.forEach { article ->
      assertTrue("${article.id} title", article.title.isNotBlank())
      assertTrue("${article.id} subtitle", article.subtitleTr.isNotBlank())
      assertTrue("${article.id} strategy tip", article.ydsStrategyTipTr.isNotBlank())
      assertTrue("${article.id} sentences", article.sentences.size >= 4)
      assertTrue("${article.id} vocab", article.allVocabulary.size >= 8)
      assertEquals("${article.id} comprehension questions", 2, article.comprehensionQuestions.size)

      article.sentences.forEach { sentence ->
        assertTrue("${article.id} s${sentence.index} en", sentence.english.isNotBlank())
        assertTrue("${article.id} s${sentence.index} tr", sentence.turkishTranslation.isNotBlank())
        assertTrue("${article.id} s${sentence.index} grammar", sentence.grammarPattern.isNotBlank())
        assertTrue("${article.id} s${sentence.index} chunks", sentence.chunks.size >= 2)
        assertTrue("${article.id} s${sentence.index} keyTerms", sentence.keyTerms.isNotEmpty())
      }

      article.comprehensionQuestions.forEach { q ->
        assertEquals("${q.id} options", 5, q.options.size)
        assertTrue("${q.id} correctIndex", q.correctIndex in 0..4)
        assertTrue("${q.id} explanation", q.explanationTr.isNotBlank())
      }
    }
  }

  @Test
  fun filterArticlesMatchesLevelDomainAndVocabKeyword() {
    val filtered = ReadingWorkshopCatalog.filterArticles(
      level = ReadingLevel.C1,
      domain = null,
      query = "mitigate",
    )
    assertTrue(filtered.isEmpty())

    val b2Bias = ReadingWorkshopCatalog.filterArticles(
      level = ReadingLevel.B2,
      domain = null,
      query = "mitigate",
    )
    assertEquals(1, b2Bias.size)
    assertEquals("b2_cognitive_bias", b2Bias.first().id)
  }

  @Test
  fun refillPlannerTriggersOnlyWhenAllArticlesReadAndQueueEmpty() {
    val all = ReadingWorkshopCatalog.allArticles
    val allIds = all.map { it.id }.toSet()
    val partialIds = allIds.drop(1).toSet()

    assertFalse(
      ReadingRefillPlanner.shouldTriggerNewRefillWave(
        allArticles = all,
        readArticleIds = partialIds,
        existingQueue = ReadingRefillQueue(),
      )
    )
    assertTrue(
      ReadingRefillPlanner.shouldTriggerNewRefillWave(
        allArticles = all,
        readArticleIds = allIds,
        existingQueue = ReadingRefillQueue(),
      )
    )
    assertFalse(
      ReadingRefillPlanner.shouldTriggerNewRefillWave(
        allArticles = all,
        readArticleIds = allIds,
        existingQueue = ReadingRefillQueue(remainingB1 = 2),
      )
    )
  }

  @Test
  fun refillFullWaveProducesTenPerLevelInterleavedAcrossDomains() {
    var queue = ReadingRefillPlanner.fullWave()
    assertEquals(READING_REFILL_PER_LEVEL * 3, queue.totalRemaining)
    assertEquals(10, queue.remainingB1)
    assertEquals(10, queue.remainingB2)
    assertEquals(10, queue.remainingC1)

    val producedLevels = mutableListOf<ReadingLevel>()
    val producedDomains = mutableSetOf<ReadingDomain>()
    var step = 0
    while (!queue.isEmpty) {
      val next = queue.nextLevelAndDomain(step)
      assertTrue("Expected next item at step $step", next != null)
      val (level, domain) = next!!
      producedLevels.add(level)
      producedDomains.add(domain)
      queue = queue.decrement(level)
      step++
    }

    assertEquals(30, producedLevels.size)
    assertEquals(10, producedLevels.count { it == ReadingLevel.B1 })
    assertEquals(10, producedLevels.count { it == ReadingLevel.B2 })
    assertEquals(10, producedLevels.count { it == ReadingLevel.C1 })
    assertEquals(ReadingLevel.B1, producedLevels[0])
    assertEquals(ReadingLevel.B2, producedLevels[1])
    assertEquals(ReadingLevel.C1, producedLevels[2])
    assertEquals(ReadingDomain.entries.size, producedDomains.size)
  }
}

package com.example.data

import com.example.model.ReadingArticle
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel

object ReadingWorkshopCatalog {

  val allArticles: List<ReadingArticle> by lazy {
    B1_READING_ARTICLES + B2_READING_ARTICLES + C1_READING_ARTICLES
  }

  fun articlesByLevel(level: ReadingLevel?): List<ReadingArticle> {
    if (level == null) return allArticles
    return allArticles.filter { it.level == level }
  }

  fun filterArticles(
    level: ReadingLevel?,
    domain: ReadingDomain?,
    query: String,
    articles: List<ReadingArticle> = allArticles,
  ): List<ReadingArticle> {
    val cleanQuery = query.trim().lowercase()
    return articles.filter { article ->
      val levelOk = level == null || article.level == level
      val domainOk = domain == null || article.domain == domain
      val queryOk = cleanQuery.isEmpty() ||
        article.title.lowercase().contains(cleanQuery) ||
        article.subtitleTr.lowercase().contains(cleanQuery) ||
        article.domain.labelTr.lowercase().contains(cleanQuery) ||
        article.allVocabulary.any { v ->
          v.word.lowercase().contains(cleanQuery) || v.meaningTr.lowercase().contains(cleanQuery)
        }
      levelOk && domainOk && queryOk
    }
  }

  fun findById(id: String, articles: List<ReadingArticle> = allArticles): ReadingArticle? =
    articles.firstOrNull { it.id == id }
}

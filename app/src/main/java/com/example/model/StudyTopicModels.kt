package com.example.model

enum class TopicAccentTone {
  LAVENDER,
  SKY,
  MINT,
  PEACH,
  INDIGO,
  ROSE,
}

data class TopicWorkedExample(
  val passage: String? = null,
  val stem: String,
  val options: List<String>,
  val correctIndex: Int,
  val tacticalSolution: String,
)

data class StudySubTopic(
  val id: String,
  val title: String,
  val badge: String,
  val summary: String,
  val keyRules: List<String>,
  val questionTypes: List<String>,
  val solvingTactics: List<String>,
  val example: TopicWorkedExample,
  val relatedCategory: YdsCategory,
)

data class StudyMainTopic(
  val id: String,
  val title: String,
  val subtitle: String,
  val accentTone: TopicAccentTone,
  val subTopics: List<StudySubTopic>,
)

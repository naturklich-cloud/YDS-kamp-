package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiExplanationResult
import com.example.data.AiQuestionRepairResult
import com.example.data.BundledContentRepository
import com.example.data.FirestoreUserRepository
import com.example.data.GeminiAiRepository
import com.example.model.ExamAttempt
import com.example.model.ExamConfig
import com.example.model.ExamMode
import com.example.model.FeedbackMode
import com.example.model.PlacementEvaluation
import com.example.model.QuestionSourceFilter
import com.example.model.StudyPlannerEngine
import com.example.model.UiState
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExamResultSummary(
  val attempt: ExamAttempt,
  val questions: List<YdsQuestion>,
  val answers: Map<Int, Int>,
  val placementEvaluation: PlacementEvaluation? = null,
  val recommendedTargetApplied: Boolean = false,
)

data class ExamSessionUiState(
  val isActive: Boolean = false,
  val isPreparing: Boolean = false,
  val preparingTitle: String = "",
  val preparingMessage: String = "",
  val preparingProgress: Float? = null,
  val preparingError: String? = null,
  val config: ExamConfig? = null,
  val questions: List<YdsQuestion> = emptyList(),
  val currentIndex: Int = 0,
  val answers: Map<Int, Int> = emptyMap(),
  val flaggedIndices: Set<Int> = emptySet(),
  val remainingSeconds: Int? = null,
  val elapsedSeconds: Int = 0,
  val isPaused: Boolean = false,
  val aiExplanations: Map<String, UiState<AiExplanationResult>> = emptyMap(),
  val repairStates: Map<String, UiState<AiQuestionRepairResult>> = emptyMap(),
  val resultSummary: ExamResultSummary? = null,
  val saveMessage: String? = null,
) {
  val currentQuestion: YdsQuestion? get() = questions.getOrNull(currentIndex)
  val answeredCount: Int get() = answers.size
}

class ExamSessionViewModel(
  private val currentUserId: String,
  private val bundledRepo: BundledContentRepository,
  private val userRepo: FirestoreUserRepository,
  private val aiRepo: GeminiAiRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ExamSessionUiState())
  val uiState: StateFlow<ExamSessionUiState> = _uiState.asStateFlow()

  private var timerJob: Job? = null
  private var prepareJob: Job? = null
  private var activePlacementDaysUntilExam: Int? = null

  fun startPlacement20Exam(
    allQuestions: List<YdsQuestion>,
    daysUntilExam: Int? = null,
    fallbackPool: List<YdsQuestion> = emptyList(),
  ) {
    prepareJob?.cancel()
    timerJob?.cancel()
    activePlacementDaysUntilExam = daysUntilExam
    _uiState.value = ExamSessionUiState(
      isActive = true,
      isPreparing = true,
      preparingTitle = "Seviye Tespit Sınavı Hazırlanıyor",
      preparingMessage = "Tüm YDS alanlarından dengeli 20 soru seçiliyor (45 dk)...",
      preparingProgress = null,
      preparingError = null,
    )

    prepareJob = viewModelScope.launch {
      val startedAtMs = System.currentTimeMillis()
      val workingPool = allQuestions.toMutableList()

      val deficits = StudyPlannerEngine.PLACEMENT_20_BLUEPRINT.mapNotNull { (category, requiredCount) ->
        val existingCount = com.example.model.PassageGroupAssembler.countCohesiveQuestions(workingPool, category)
        val needed = (requiredCount - existingCount).coerceAtLeast(0)
        if (needed > 0) category to needed else null
      }

      if (deficits.isNotEmpty()) {
        val totalNeeded = deficits.sumOf { it.second }
        var generatedTotal = 0
        var consecutiveErrors = 0

        for ((category, neededForCategory) in deficits) {
          if (consecutiveErrors >= 2) break
          var remaining = neededForCategory
          while (remaining > 0 && consecutiveErrors < 2) {
            val batchSize = when (category) {
              YdsCategory.CLOZE_TEST -> 5
              YdsCategory.READING -> 4
              else -> remaining.coerceAtMost(4)
            }
            _uiState.update {
              it.copy(
                preparingMessage = "Seviye tespiti için ${category.shortTitle} soruları üretiliyor ($generatedTotal / $totalNeeded)...",
                preparingProgress = (generatedTotal.toFloat() / totalNeeded.toFloat()).coerceIn(0.05f, 0.95f),
              )
            }
            val result = aiRepo.generatePracticeQuestions(listOf(category), batchSize)
            val generated = result.getOrNull().orEmpty()
            if (generated.isNotEmpty()) {
              consecutiveErrors = 0
              userRepo.saveCustomQuestions(currentUserId, generated)
              workingPool.addAll(generated)
              generatedTotal += generated.size
              remaining = (remaining - generated.size).coerceAtLeast(0)
            } else {
              consecutiveErrors++
            }
          }
        }
      }

      val elapsedMs = System.currentTimeMillis() - startedAtMs
      if (elapsedMs < 500L) {
        delay(500L - elapsedMs)
      }

      if (fallbackPool.isNotEmpty()) {
        val existingIds = workingPool.map { it.id }.toHashSet()
        for ((category, requiredCount) in StudyPlannerEngine.PLACEMENT_20_BLUEPRINT) {
          if (com.example.model.PassageGroupAssembler.countCohesiveQuestions(workingPool, category) < requiredCount) {
            workingPool.addAll(fallbackPool.filter { it.category == category && existingIds.add(it.id) })
          }
        }
      }

      val assembled = bundledRepo.buildPlacement20Exam(workingPool)
      if (assembled.isEmpty()) {
        _uiState.update {
          it.copy(
            preparingProgress = null,
            preparingError = "Seviye tespit sınavı için yeterli soru hazırlanamadı. Lütfen tekrar deneyin.",
          )
        }
        return@launch
      }

      val config = ExamConfig(
        mode = ExamMode.PLACEMENT_20,
        title = "Seviye Tespit Sınavı (${assembled.size} Soru)",
        categories = YdsCategory.entries.toSet(),
        questionCount = assembled.size,
        durationMinutes = 45,
        feedbackMode = FeedbackMode.END_OF_EXAM,
      )
      launchSession(config, assembled)
    }
  }

  fun applyRecommendedTargetScore(score: Int) {
    val safeScore = score.coerceIn(50, 100).toLong()
    viewModelScope.launch {
      val res = userRepo.updateTargetScore(currentUserId, safeScore)
      if (res.isSuccess) {
        _uiState.update { current ->
          current.copy(
            resultSummary = current.resultSummary?.copy(recommendedTargetApplied = true),
            saveMessage = "Önerilen hedef ($safeScore puan) profilinize uygulandı ve günlük plan güncellendi.",
          )
        }
      } else {
        _uiState.update {
          it.copy(saveMessage = res.exceptionOrNull()?.localizedMessage ?: "Hedef puan güncellenemedi.")
        }
      }
    }
  }

  fun startMock80Exam(
    allQuestions: List<YdsQuestion>,
    durationMinutes: Int = 180,
    fallbackPool: List<YdsQuestion> = emptyList(),
  ) {
    prepareJob?.cancel()
    timerJob?.cancel()
    val safeDuration = durationMinutes.coerceIn(30, 240)
    _uiState.value = ExamSessionUiState(
      isActive = true,
      isPreparing = true,
      preparingTitle = "YDS Deneme Sınavı Hazırlanıyor",
      preparingMessage = "Arşivden hiç çözmediğiniz 80 YDS sorusu seçiliyor...",
      preparingProgress = null,
      preparingError = null,
    )

    prepareJob = viewModelScope.launch {
      val startedAtMs = System.currentTimeMillis()
      val workingPool = allQuestions.toMutableList()

      val deficits = YdsCategory.entries.mapNotNull { category ->
        val existingCount = com.example.model.PassageGroupAssembler.countCohesiveQuestions(workingPool, category)
        val needed = (category.officialMockCount - existingCount).coerceAtLeast(0)
        if (needed > 0) category to needed else null
      }

      if (deficits.isNotEmpty()) {
        val totalNeeded = deficits.sumOf { it.second }
        var generatedTotal = 0
        var consecutiveErrors = 0

        for ((category, neededForCategory) in deficits) {
          if (consecutiveErrors >= 2) break
          var remaining = neededForCategory
          while (remaining > 0 && consecutiveErrors < 2) {
            val batchSize = when (category) {
              YdsCategory.CLOZE_TEST -> 5
              YdsCategory.READING -> 4
              else -> remaining.coerceAtMost(6)
            }
            _uiState.update {
              it.copy(
                preparingMessage = "Arşivde eksik kalan ${category.shortTitle} soruları yapay zeka ile üretiliyor ($generatedTotal / $totalNeeded)...",
                preparingProgress = (generatedTotal.toFloat() / totalNeeded.toFloat()).coerceIn(0.05f, 0.95f),
              )
            }
            val result = aiRepo.generatePracticeQuestions(listOf(category), batchSize)
            val generated = result.getOrNull().orEmpty()
            if (generated.isNotEmpty()) {
              consecutiveErrors = 0
              userRepo.saveCustomQuestions(currentUserId, generated)
              workingPool.addAll(generated)
              generatedTotal += generated.size
              remaining = (remaining - generated.size).coerceAtLeast(0)
            } else {
              consecutiveErrors++
            }
          }
        }
      }

      val elapsedMs = System.currentTimeMillis() - startedAtMs
      if (elapsedMs < 550L) {
        delay(550L - elapsedMs)
      }

      if (fallbackPool.isNotEmpty()) {
        val existingIds = workingPool.map { it.id }.toHashSet()
        for (category in YdsCategory.entries) {
          if (com.example.model.PassageGroupAssembler.countCohesiveQuestions(workingPool, category) < category.officialMockCount) {
            workingPool.addAll(fallbackPool.filter { it.category == category && existingIds.add(it.id) })
          }
        }
      }

      val assembled = bundledRepo.buildMock80Exam(workingPool)
      if (assembled.isEmpty()) {
        _uiState.update {
          it.copy(
            preparingProgress = null,
            preparingError = "Hiç çözülmemiş yeterli soru bulunamadı ve yeni soru üretilemedi. İnternet bağlantınızı kontrol edip tekrar deneyin.",
          )
        }
        return@launch
      }

      val config = ExamConfig(
        mode = ExamMode.MOCK_80,
        title = "YDS Tam Deneme Sınavı (${assembled.size} Soru)",
        categories = YdsCategory.entries.toSet(),
        questionCount = assembled.size,
        durationMinutes = safeDuration,
        feedbackMode = FeedbackMode.END_OF_EXAM,
      )
      launchSession(config, assembled)
    }
  }

  fun startCustomExam(
    allQuestions: List<YdsQuestion>,
    categories: Set<YdsCategory>,
    questionCount: Int,
    feedbackMode: FeedbackMode,
    sourceFilter: QuestionSourceFilter,
    fallbackPool: List<YdsQuestion> = emptyList(),
  ) {
    prepareJob?.cancel()
    timerJob?.cancel()

    val activeCategories = categories.ifEmpty { YdsCategory.entries.toSet() }
    val targetCount = questionCount.coerceIn(1, 50)
    val categoryLabel = if (categories.isEmpty() || categories.size == YdsCategory.entries.size) {
      "Karma YDS Testi"
    } else if (categories.size == 1) {
      categories.first().titleTr
    } else {
      "${categories.size} Kategorili Konu Denemesi"
    }

    _uiState.value = ExamSessionUiState(
      isActive = true,
      isPreparing = true,
      preparingTitle = "$categoryLabel Hazırlanıyor",
      preparingMessage = "Seçili konulardan hiç çözmediğiniz $targetCount soru taranıyor...",
      preparingProgress = null,
      preparingError = null,
    )

    prepareJob = viewModelScope.launch {
      val startedAtMs = System.currentTimeMillis()
      val filteredPool = when (sourceFilter) {
        QuestionSourceFilter.ALL -> allQuestions
        QuestionSourceFilter.PDF_ONLY -> allQuestions.filter {
          it.sourceLabel.startsWith("PDF:", ignoreCase = true) ||
            it.sourceLabel.contains("PDF", ignoreCase = true)
        }
        QuestionSourceFilter.OSYM_ONLY -> allQuestions.filter { it.realOsym }
        QuestionSourceFilter.CUSTOM_ONLY -> allQuestions.filter { it.sourceLabel != "YDS Kampı Arşivi" }
      }.toMutableList()

      val currentMatching = activeCategories.sumOf { cat ->
        com.example.model.PassageGroupAssembler.countCohesiveQuestions(filteredPool, cat)
      }
      val allowAiTopUp = sourceFilter == QuestionSourceFilter.ALL || sourceFilter == QuestionSourceFilter.CUSTOM_ONLY
      val deficit = (targetCount - currentMatching).coerceAtLeast(0)

      if (deficit > 0 && allowAiTopUp) {
        val catList = activeCategories.toList()
        var generatedTotal = 0
        var remaining = deficit
        var catCursor = 0
        var consecutiveErrors = 0

        while (remaining > 0 && consecutiveErrors < 2) {
          val category = catList[catCursor % catList.size]
          catCursor++
          val batchSize = when (category) {
            YdsCategory.CLOZE_TEST -> 5
            YdsCategory.READING -> 4
            else -> remaining.coerceAtMost(6)
          }
          _uiState.update {
            it.copy(
              preparingMessage = "Arşivde yeterli soru yok; ${category.shortTitle} için yeni sorular üretiliyor ($generatedTotal / $deficit)...",
              preparingProgress = (generatedTotal.toFloat() / deficit.toFloat()).coerceIn(0.05f, 0.95f),
            )
          }
          val result = aiRepo.generatePracticeQuestions(listOf(category), batchSize)
          val generated = result.getOrNull().orEmpty()
          if (generated.isNotEmpty()) {
            consecutiveErrors = 0
            userRepo.saveCustomQuestions(currentUserId, generated)
            filteredPool.addAll(generated)
            generatedTotal += generated.size
            remaining = (remaining - generated.size).coerceAtLeast(0)
          } else {
            consecutiveErrors++
          }
        }
      }

      val elapsedMs = System.currentTimeMillis() - startedAtMs
      if (elapsedMs < 500L) {
        delay(500L - elapsedMs)
      }

      val availableAfterAi = activeCategories.sumOf { cat ->
        com.example.model.PassageGroupAssembler.countCohesiveQuestions(filteredPool, cat)
      }
      if (availableAfterAi < targetCount && fallbackPool.isNotEmpty()) {
        val fallbackFiltered = when (sourceFilter) {
          QuestionSourceFilter.ALL -> fallbackPool
          QuestionSourceFilter.PDF_ONLY -> fallbackPool.filter {
            it.sourceLabel.startsWith("PDF:", ignoreCase = true) ||
              it.sourceLabel.contains("PDF", ignoreCase = true)
          }
          QuestionSourceFilter.OSYM_ONLY -> fallbackPool.filter { it.realOsym }
          QuestionSourceFilter.CUSTOM_ONLY -> fallbackPool.filter { it.sourceLabel != "YDS Kampı Arşivi" }
        }
        val existingIds = filteredPool.map { it.id }.toHashSet()
        filteredPool.addAll(
          fallbackFiltered.filter { it.category in activeCategories && existingIds.add(it.id) }
        )
      }

      val assembled = bundledRepo.buildCustomQuiz(filteredPool, activeCategories, targetCount)
      if (assembled.isEmpty()) {
        _uiState.update {
          it.copy(
            preparingProgress = null,
            preparingError = "Seçili kategori ve kaynak filtresinde yeterli soru hazırlanamadı. Filtreyi genişleterek tekrar deneyin.",
          )
        }
        return@launch
      }

      val config = ExamConfig(
        mode = ExamMode.CUSTOM,
        title = "$categoryLabel (${assembled.size} Soru)",
        categories = activeCategories,
        questionCount = assembled.size,
        durationMinutes = null,
        feedbackMode = feedbackMode,
        sourceFilter = sourceFilter,
      )
      launchSession(config, assembled)
    }
  }

  fun startSubTopicQuiz(
    allQuestions: List<YdsQuestion>,
    subTopic: com.example.data.ExamSubTopicOption,
    feedbackMode: FeedbackMode = FeedbackMode.INSTANT,
    fallbackPool: List<YdsQuestion> = emptyList(),
  ) {
    prepareJob?.cancel()
    timerJob?.cancel()

    val targetCount = subTopic.questionCount.coerceIn(1, 50)
    val category = subTopic.category

    _uiState.value = ExamSessionUiState(
      isActive = true,
      isPreparing = true,
      preparingTitle = "${subTopic.title} Hazırlanıyor",
      preparingMessage = "${subTopic.title} için $targetCount soru seçiliyor...",
      preparingProgress = null,
      preparingError = null,
    )

    prepareJob = viewModelScope.launch {
      val startedAtMs = System.currentTimeMillis()
      val workingPool = allQuestions.toMutableList()
      val currentMatching = com.example.data.TopicQuizCatalog.countMatchingSubTopicQuestions(workingPool, subTopic)
      val deficit = (targetCount - currentMatching).coerceAtLeast(0)

      if (deficit > 0) {
        var generatedTotal = 0
        var remaining = deficit
        var consecutiveErrors = 0
        val maxCalls = if (category == YdsCategory.CLOZE_TEST || category == YdsCategory.READING) 2 else 2
        var calls = 0

        while (remaining > 0 && consecutiveErrors < 2 && calls < maxCalls) {
          calls++
          val batchSize = when (category) {
            YdsCategory.CLOZE_TEST -> 5
            YdsCategory.READING -> 4
            else -> remaining.coerceAtMost(6)
          }
          _uiState.update {
            it.copy(
              preparingMessage = "${subTopic.title} için odaklı sorular hazırlanıyor ($generatedTotal / $deficit)...",
              preparingProgress = (generatedTotal.toFloat() / deficit.toFloat()).coerceIn(0.08f, 0.92f),
            )
          }
          val result = aiRepo.generatePracticeQuestions(
            categories = listOf(category),
            count = batchSize,
            focusInstruction = subTopic.aiFocusInstruction,
          )
          val generated = result.getOrNull().orEmpty()
          if (generated.isNotEmpty()) {
            consecutiveErrors = 0
            userRepo.saveCustomQuestions(currentUserId, generated)
            workingPool.addAll(generated)
            generatedTotal += generated.size
            remaining = (remaining - generated.size).coerceAtLeast(0)
          } else {
            consecutiveErrors++
          }
        }
      }

      val elapsedMs = System.currentTimeMillis() - startedAtMs
      if (elapsedMs < 450L) {
        delay(450L - elapsedMs)
      }

      val matchingAfterAi = com.example.data.TopicQuizCatalog.countMatchingSubTopicQuestions(workingPool, subTopic)
      if (matchingAfterAi < targetCount && fallbackPool.isNotEmpty()) {
        val existingIds = workingPool.map { it.id }.toHashSet()
        workingPool.addAll(fallbackPool.filter { it.category == category && existingIds.add(it.id) })
      }

      val assembled = com.example.data.TopicQuizCatalog.assembleSubTopicQuiz(
        pool = workingPool,
        subTopic = subTopic,
      )
      if (assembled.isEmpty()) {
        _uiState.update {
          it.copy(
            preparingProgress = null,
            preparingError = "${subTopic.title} için yeterli soru hazırlanamadı. Lütfen tekrar deneyin.",
          )
        }
        return@launch
      }

      val config = ExamConfig(
        mode = ExamMode.CUSTOM,
        title = "${subTopic.title} (${assembled.size} Soru)",
        categories = setOf(category),
        questionCount = assembled.size,
        durationMinutes = null,
        feedbackMode = feedbackMode,
        sourceFilter = QuestionSourceFilter.ALL,
      )
      launchSession(config, assembled)
    }
  }

  fun startPdfBookletQuiz(
    questions: List<YdsQuestion>,
    bookletTitle: String,
    feedbackMode: FeedbackMode = FeedbackMode.INSTANT,
  ) {
    if (questions.isEmpty()) return
    val selected = questions.take(80)
    val config = ExamConfig(
      mode = ExamMode.CUSTOM,
      title = "${bookletTitle.take(90)} (${selected.size} Soru)",
      categories = selected.map { it.category }.toSet(),
      questionCount = selected.size,
      durationMinutes = null,
      feedbackMode = feedbackMode,
      sourceFilter = QuestionSourceFilter.PDF_ONLY,
    )
    launchSession(config, selected)
  }

  fun startMistakesQuiz(
    mistakeQuestions: List<YdsQuestion>,
    feedbackMode: FeedbackMode = FeedbackMode.INSTANT,
  ) {
    if (mistakeQuestions.isEmpty()) return
    val selected = mistakeQuestions.take(40)
    val config = ExamConfig(
      mode = ExamMode.MISTAKE_REVIEW,
      title = "Yanlış Soru Tekrar Kampı (${selected.size} Soru)",
      categories = selected.map { it.category }.toSet(),
      questionCount = selected.size,
      durationMinutes = null,
      feedbackMode = feedbackMode,
    )
    launchSession(config, selected)
  }

  private fun launchSession(config: ExamConfig, questions: List<YdsQuestion>) {
    timerJob?.cancel()
    val totalSeconds = config.durationMinutes?.let { it * 60 }
    _uiState.value = ExamSessionUiState(
      isActive = true,
      isPreparing = false,
      preparingTitle = "",
      preparingMessage = "",
      preparingProgress = null,
      preparingError = null,
      config = config,
      questions = questions,
      currentIndex = 0,
      answers = emptyMap(),
      flaggedIndices = emptySet(),
      remainingSeconds = totalSeconds,
      elapsedSeconds = 0,
      isPaused = false,
      aiExplanations = emptyMap(),
      repairStates = emptyMap(),
      resultSummary = null,
      saveMessage = null,
    )
    startTimerLoop()
  }

  private fun startTimerLoop() {
    timerJob?.cancel()
    timerJob = viewModelScope.launch {
      while (true) {
        delay(1000L)
        val current = _uiState.value
        if (!current.isActive || current.resultSummary != null || current.isPaused) continue

        val nextElapsed = current.elapsedSeconds + 1
        val currentRemaining = current.remainingSeconds
        if (currentRemaining != null) {
          val nextRemaining = (currentRemaining - 1).coerceAtLeast(0)
          _uiState.update {
            it.copy(remainingSeconds = nextRemaining, elapsedSeconds = nextElapsed)
          }
          if (nextRemaining == 0) {
            finishExam()
            break
          }
        } else {
          _uiState.update { it.copy(elapsedSeconds = nextElapsed) }
        }
      }
    }
  }

  fun selectOption(optionIndex: Int) {
    val state = _uiState.value
    val config = state.config ?: return
    val idx = state.currentIndex
    // In INSTANT mode, lock answer once selected so user sees immediate feedback;
    // in END_OF_EXAM mode (including MOCK_80), user can freely revise answers before finishing!
    if (config.feedbackMode == FeedbackMode.INSTANT && state.answers.containsKey(idx)) {
      return
    }
    _uiState.update {
      it.copy(answers = it.answers + (idx to optionIndex))
    }
  }

  fun goToQuestion(index: Int) {
    val size = _uiState.value.questions.size
    if (index in 0 until size) {
      _uiState.update { it.copy(currentIndex = index) }
    }
  }

  fun previousQuestion() {
    val prev = _uiState.value.currentIndex - 1
    if (prev >= 0) {
      _uiState.update { it.copy(currentIndex = prev) }
    }
  }

  fun nextQuestion() {
    val state = _uiState.value
    val next = state.currentIndex + 1
    if (next < state.questions.size) {
      _uiState.update { it.copy(currentIndex = next) }
    }
  }

  fun toggleFlag(index: Int = _uiState.value.currentIndex) {
    _uiState.update { state ->
      val updated = if (index in state.flaggedIndices) {
        state.flaggedIndices - index
      } else {
        state.flaggedIndices + index
      }
      state.copy(flaggedIndices = updated)
    }
  }

  fun togglePause() {
    _uiState.update { it.copy(isPaused = !it.isPaused) }
  }

  fun requestAiExplanationForCurrent() {
    val state = _uiState.value
    val question = state.currentQuestion ?: return
    val selected = state.answers[state.currentIndex]
    viewModelScope.launch {
      _uiState.update {
        it.copy(aiExplanations = it.aiExplanations + (question.id to UiState.Loading))
      }
      val result = aiRepo.explainQuestion(question, selected)
      result.fold(
        onSuccess = { exp ->
          _uiState.update {
            it.copy(aiExplanations = it.aiExplanations + (question.id to UiState.Success(exp)))
          }
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              aiExplanations = it.aiExplanations + (
                question.id to UiState.Error(err.localizedMessage ?: "Açıklama alınamadı.")
              )
            )
          }
        }
      )
    }
  }

  fun repairQuestion(
    questionIndex: Int,
    issueReason: String,
    userNote: String,
  ) {
    val state = _uiState.value
    val question = state.questions.getOrNull(questionIndex) ?: return
    viewModelScope.launch {
      _uiState.update {
        it.copy(repairStates = it.repairStates + (question.id to UiState.Loading))
      }
      val result = aiRepo.repairQuestion(
        question = question,
        issueReason = issueReason,
        userNote = userNote,
      )
      result.fold(
        onSuccess = { repairResult ->
          val repaired = repairResult.repairedQuestion
          userRepo.saveRepairedQuestion(currentUserId, repaired)
          userRepo.updateRepairedMistakeIfPresent(currentUserId, repaired)

          _uiState.update { current ->
            val updatedQuestions = current.questions.mapIndexed { idx, q ->
              if (idx == questionIndex) repaired else q
            }
            val updatedSummary = current.resultSummary?.let { summary ->
              val newSummaryQuestions = summary.questions.mapIndexed { idx, q ->
                if (idx == questionIndex) repaired else q
              }
              var correctCount = 0
              var wrongCount = 0
              var blankCount = 0
              newSummaryQuestions.forEachIndexed { idx, q ->
                val sel = summary.answers[idx]
                when {
                  sel == null -> blankCount++
                  sel == q.correctIndex -> correctCount++
                  else -> wrongCount++
                }
              }
              val total = newSummaryQuestions.size.coerceAtLeast(1)
              val isPlacement = summary.attempt.mode == ExamMode.PLACEMENT_20.name
              val newScore = if (isPlacement) {
                (correctCount * 5).coerceIn(0, 100).toDouble()
              } else {
                ((correctCount.toDouble() / total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
              }
              val newPlacementEval = if (isPlacement) {
                val catC = mutableMapOf<YdsCategory, Int>()
                val catT = mutableMapOf<YdsCategory, Int>()
                newSummaryQuestions.forEachIndexed { idx, q ->
                  catT[q.category] = (catT[q.category] ?: 0) + 1
                  if (summary.answers[idx] == q.correctIndex) {
                    catC[q.category] = (catC[q.category] ?: 0) + 1
                  }
                }
                StudyPlannerEngine.evaluatePlacement(
                  correctCount = correctCount,
                  totalQuestions = total,
                  categoryCorrect = catC,
                  categoryTotal = catT,
                  daysUntilExam = activePlacementDaysUntilExam,
                )
              } else {
                summary.placementEvaluation
              }
              summary.copy(
                questions = newSummaryQuestions,
                attempt = summary.attempt.copy(
                  correctCount = correctCount.toLong(),
                  wrongCount = wrongCount.toLong(),
                  blankCount = blankCount.toLong(),
                  score = newScore,
                ),
                placementEvaluation = newPlacementEval,
              )
            }
            current.copy(
              questions = updatedQuestions,
              aiExplanations = current.aiExplanations - question.id,
              repairStates = current.repairStates + (repaired.id to UiState.Success(repairResult)),
              resultSummary = updatedSummary,
            )
          }
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              repairStates = it.repairStates + (
                question.id to UiState.Error(err.localizedMessage ?: "Soru düzeltilemedi.")
              )
            )
          }
        },
      )
    }
  }

  fun finishExam() {
    val state = _uiState.value
    val config = state.config ?: return
    if (state.resultSummary != null) return
    timerJob?.cancel()

    val questions = state.questions
    var correctCount = 0
    var wrongCount = 0
    var blankCount = 0
    val catCorrect = mutableMapOf<String, Long>()
    val catTotal = mutableMapOf<String, Long>()
    val correctQuestions = mutableListOf<YdsQuestion>()
    val wrongPairs = mutableListOf<Pair<YdsQuestion, Int>>()
    val resolvedMistakeIds = mutableListOf<String>()

    questions.forEachIndexed { idx, q ->
      val catKey = q.category.name
      catTotal[catKey] = (catTotal[catKey] ?: 0L) + 1L
      val selected = state.answers[idx]
      when {
        selected == null -> blankCount++
        selected == q.correctIndex -> {
          correctCount++
          catCorrect[catKey] = (catCorrect[catKey] ?: 0L) + 1L
          correctQuestions.add(q)
          if (config.mode == ExamMode.MISTAKE_REVIEW) {
            resolvedMistakeIds.add(q.id)
          }
        }
        else -> {
          wrongCount++
          wrongPairs.add(q to selected)
        }
      }
    }

    val total = questions.size.coerceAtLeast(1)
    val isPlacement = config.mode == ExamMode.PLACEMENT_20
    val placementEval = if (isPlacement) {
      val enumCatCorrect = catCorrect.mapKeys { YdsCategory.fromNameSafe(it.key) }.mapValues { it.value.toInt() }
      val enumCatTotal = catTotal.mapKeys { YdsCategory.fromNameSafe(it.key) }.mapValues { it.value.toInt() }
      StudyPlannerEngine.evaluatePlacement(
        correctCount = correctCount,
        totalQuestions = total,
        categoryCorrect = enumCatCorrect,
        categoryTotal = enumCatTotal,
        daysUntilExam = activePlacementDaysUntilExam,
      )
    } else {
      null
    }

    val score = if (isPlacement && placementEval != null) {
      placementEval.score.toDouble()
    } else {
      ((correctCount.toDouble() / total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    val attempt = ExamAttempt(
      userId = currentUserId,
      mode = config.mode.name,
      title = config.title,
      totalQuestions = total.toLong(),
      correctCount = correctCount.toLong(),
      wrongCount = wrongCount.toLong(),
      blankCount = blankCount.toLong(),
      score = score,
      durationSeconds = state.elapsedSeconds.toLong(),
      categoryCorrect = catCorrect,
      categoryTotal = catTotal,
    )

    _uiState.update {
      it.copy(
        resultSummary = ExamResultSummary(
          attempt = attempt,
          questions = questions,
          answers = state.answers,
          placementEvaluation = placementEval,
          recommendedTargetApplied = false,
        )
      )
    }

    viewModelScope.launch {
      val saveAttemptRes = userRepo.recordExamAttempt(currentUserId, attempt)
      if (placementEval != null) {
        userRepo.savePlacementResult(
          userId = currentUserId,
          placementScore = placementEval.score.toLong(),
          recommendedTargetScore = placementEval.recommendedTargetScore.toLong(),
        )
      }
      if (correctQuestions.isNotEmpty()) {
        userRepo.markQuestionsSolved(currentUserId, correctQuestions)
      }
      wrongPairs.forEach { (q, selected) ->
        userRepo.upsertMistake(currentUserId, q, selected)
      }
      resolvedMistakeIds.forEach { id ->
        userRepo.setMistakeResolved(currentUserId, id, true)
      }
      val msg = if (saveAttemptRes.isSuccess) {
        buildString {
          append("Sonuç kaydedildi.")
          if (correctQuestions.isNotEmpty()) {
            append(" Doğru yapılan ${correctQuestions.size} soru tekrar çıkmayacak şekilde işaretlendi.")
          }
          if (wrongPairs.isNotEmpty()) {
            append(" ${wrongPairs.size} yanlış soru Yanlış Defterine eklendi.")
          }
        }
      } else {
        "Sonuç buluta kaydedilirken hata oluştu: ${saveAttemptRes.exceptionOrNull()?.localizedMessage}"
      }
      _uiState.update { it.copy(saveMessage = msg) }
    }
  }

  fun closeSession() {
    prepareJob?.cancel()
    timerJob?.cancel()
    _uiState.value = ExamSessionUiState()
  }

  override fun onCleared() {
    super.onCleared()
    prepareJob?.cancel()
    timerJob?.cancel()
  }
}

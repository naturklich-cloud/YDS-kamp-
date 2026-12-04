package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiExplanationResult
import com.example.data.AiQuestionRepairResult
import com.example.data.AiSentenceAnalysisResult
import com.example.data.AppPreferences
import com.example.data.BundledContentRepository
import com.example.data.FirestoreUserRepository
import com.example.data.GeminiAiRepository
import com.example.data.ReadingWorkshopCatalog
import com.example.model.AiTaskState
import com.example.model.READING_REFILL_PER_LEVEL
import com.example.model.ReadingArticle
import com.example.model.ReadingRefillPlanner
import com.example.model.ReadingRefillQueue
import com.example.service.PartialPdfIngestionException
import com.example.service.PdfQuestionIngestionService
import com.example.service.PdfSource
import com.example.model.CustomQuestion
import com.example.model.DailyStudyPlan
import com.example.model.DailyTaskLog
import com.example.model.ExamAttempt
import com.example.model.MistakeRecord
import com.example.model.StudyPlannerEngine
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.model.VocabCardWithProgress
import com.example.model.VocabProgress
import com.example.model.VocabStatus
import com.example.model.WeeklyAnalyticsEngine
import com.example.model.WeeklyAnalyticsSummary
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import com.example.notifications.ReminderPrefs
import com.example.notifications.ScheduledReviewCard
import com.example.notifications.StudyReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

val TARGET_LAUNCH_YDS_QUESTIONS: Int = YdsCategory.entries.sumOf { it.officialMockCount }
private const val BACKGROUND_DELAY_MS = 4_500L

enum class BackgroundGenStatus {
  IDLE,
  RUNNING,
  PAUSED_BY_USER,
  PAUSED_BY_QUOTA,
  COMPLETED,
}

data class BackgroundGenState(
  val status: BackgroundGenStatus = BackgroundGenStatus.IDLE,
  val generatedCount: Int = 0,
  val targetCount: Int = TARGET_LAUNCH_YDS_QUESTIONS,
  val statusMessage: String = "Bu oturum için 80 soruluk YDS otomatik üretimi hazırlanıyor...",
)

enum class ReadingRefillStatus {
  IDLE,
  RUNNING,
  PAUSED_BY_USER,
  PAUSED_BY_QUOTA,
  COMPLETED,
}

data class ReadingRefillState(
  val status: ReadingRefillStatus = ReadingRefillStatus.IDLE,
  val generatedCount: Int = 0,
  val targetCount: Int = READING_REFILL_PER_LEVEL * 3,
  val remainingB1: Int = 0,
  val remainingB2: Int = 0,
  val remainingC1: Int = 0,
  val statusMessage: String = "",
)

data class CategoryAccuracy(
  val category: YdsCategory,
  val correct: Int,
  val total: Int,
) {
  val percent: Int get() = if (total > 0) ((correct * 100f) / total).toInt() else 0
}

data class DashboardSummary(
  val profile: UserProfile,
  val estimatedYdsScore: Double,
  val totalQuestionsSolved: Int,
  val overallAccuracyPercent: Int,
  val totalExamsCompleted: Int,
  val categoryAccuracies: List<CategoryAccuracy>,
  val recentAttempts: List<ExamAttempt>,
  val archivedAttempts: List<ExamAttempt>,
  val activeMistakeCount: Int,
  val learnedVocabCount: Int,
  val reviewVocabCount: Int,
  val dueVocabCount: Int,
  val totalVocabCount: Int,
  val dailyPlan: DailyStudyPlan,
  val weeklyAnalytics: WeeklyAnalyticsSummary,
)

class MainDashboardViewModel(
  private val appContext: Context,
  private val currentUserId: String,
  private val displayName: String?,
  private val bundledRepo: BundledContentRepository,
  private val userRepo: FirestoreUserRepository,
  private val aiRepo: GeminiAiRepository,
  private val pdfIngestionService: PdfQuestionIngestionService,
) : ViewModel() {

  private val aiMutex = Mutex()
  private var backgroundJob: Job? = null
  private var importJob: Job? = null
  private var readingRefillJob: Job? = null
  private var readingRefillTargetCount: Int = READING_REFILL_PER_LEVEL * 3
  private var readingRefillGeneratedInWave: Int = 0
  private val launchGenerationPlan: List<Pair<YdsCategory, Int>> = buildOfficialYdsLaunchPlan()
  private var launchQueueIndex = 0
  private var sessionGeneratedCount = 0
  private var lastReviewScheduleSignature: String? = null
  private var hasBootstrappedWorkManager = false

  private val bundledQuestionsFlow = flow {
    emit(bundledRepo.getBundledQuestions())
  }

  private val bundledVocabFlow = flow {
    emit(bundledRepo.getBundledVocab())
  }

  val bundledQuestionCount: StateFlow<Int> = bundledQuestionsFlow
    .map { it.size }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = 400,
    )

  private val legacyReadIdsMigrated = MutableStateFlow(false)

  private val profileFlow = userRepo.observeUserProfile(currentUserId)
    .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
    .catch { error -> emit(unwrapFirestoreError("observeUserProfile", error)) }
    .shareIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      replay = 1,
    )

  private val localReadArticleIdsFlow = AppPreferences.observeReadArticleIds(appContext)
    .catch { emit(emptySet()) }

  val readArticleIds: StateFlow<Set<String>> = combine(
    profileFlow,
    localReadArticleIdsFlow,
    legacyReadIdsMigrated,
  ) { profState, localIds, migrated ->
    val cloudProfile = (profState as? UiState.Success)?.data
    val cloudIds = cloudProfile?.readArticleIds?.toSet().orEmpty()
    when {
      migrated && cloudProfile != null -> cloudIds
      cloudProfile != null -> cloudIds + localIds
      else -> localIds
    }
  }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptySet(),
    )

  private val sharedReadingArticlesFlow = userRepo.observeSharedReadingArticles(currentUserId)
    .catch { error ->
      Log.w("DashboardVM", "Error observing shared reading articles", error)
      emit(emptyList())
    }

  private val personalReadingArticlesFlow = userRepo.observeCustomReadingArticles(currentUserId)
    .catch { error ->
      Log.w("DashboardVM", "Error observing custom reading articles", error)
      emit(emptyList())
    }

  private val cloudReadingArticlesFlow = combine(
    sharedReadingArticlesFlow,
    personalReadingArticlesFlow,
  ) { sharedArticles, personalArticles ->
    val seenIds = HashSet<String>(sharedArticles.size + personalArticles.size)
    buildList(sharedArticles.size + personalArticles.size) {
      sharedArticles.forEach { article ->
        if (seenIds.add(article.id)) add(article)
      }
      personalArticles.forEach { article ->
        if (seenIds.add(article.id)) add(article)
      }
    }
  }

  val readingArticles: StateFlow<List<ReadingArticle>> = cloudReadingArticlesFlow
    .map { cloudArticles ->
      val cloudIds = cloudArticles.mapTo(HashSet()) { it.id }
      val bundledRemaining = ReadingWorkshopCatalog.allArticles.filterNot { it.id in cloudIds }
      cloudArticles + bundledRemaining
    }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = ReadingWorkshopCatalog.allArticles,
    )

  private val _readingRefillState = MutableStateFlow(ReadingRefillState())
  val readingRefillState: StateFlow<ReadingRefillState> = _readingRefillState.asStateFlow()

  private val _readingSentenceAnalyses =
    MutableStateFlow<Map<String, UiState<AiSentenceAnalysisResult>>>(emptyMap())
  val readingSentenceAnalyses: StateFlow<Map<String, UiState<AiSentenceAnalysisResult>>> =
    _readingSentenceAnalyses.asStateFlow()

  private val dailyTaskLogsFlow = userRepo.observeDailyTaskLogs(currentUserId)
    .catch { error ->
      Log.w("DashboardVM", "Error observing dailyTaskLogs", error)
      emit(emptyList())
    }

  private val attemptsFlow = userRepo.observeExamAttempts(currentUserId)
    .map<List<ExamAttempt>, UiState<List<ExamAttempt>>> { UiState.Success(it) }
    .catch { error -> emit(unwrapFirestoreError("observeExamAttempts", error)) }

  val mistakesState: StateFlow<UiState<List<MistakeRecord>>> = userRepo.observeMistakes(currentUserId)
    .map<List<MistakeRecord>, UiState<List<MistakeRecord>>> { UiState.Success(it) }
    .catch { error -> emit(unwrapFirestoreError("observeMistakes", error)) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  private val vocabProgressFlow = userRepo.observeVocabProgress(currentUserId)
    .map<Map<String, VocabProgress>, UiState<Map<String, VocabProgress>>> { UiState.Success(it) }
    .catch { error -> emit(unwrapFirestoreError("observeVocabProgress", error)) }

  private val sharedQuestionsFlow = userRepo.observeSharedQuestions(currentUserId)
    .map<List<CustomQuestion>, UiState<List<CustomQuestion>>> { UiState.Success(it) }
    .catch { error -> emit(unwrapFirestoreError("observeSharedQuestions", error)) }
    .onStart { emit(UiState.Loading) }

  private val personalQuestionsFlow = userRepo.observeCustomQuestions(currentUserId)
    .map<List<CustomQuestion>, UiState<List<CustomQuestion>>> { UiState.Success(it) }
    .catch { error -> emit(unwrapFirestoreError("observeCustomQuestions", error)) }
    .onStart { emit(UiState.Loading) }

  val customQuestionsState: StateFlow<UiState<List<CustomQuestion>>> = combine(
    sharedQuestionsFlow,
    personalQuestionsFlow,
  ) { sharedState, personalState ->
    val sharedList = (sharedState as? UiState.Success)?.data
    val personalList = (personalState as? UiState.Success)?.data
    when {
      sharedList != null || personalList != null -> {
        val merged = LinkedHashMap<String, CustomQuestion>()
        sharedList.orEmpty().forEach { q -> merged[q.id] = q }
        personalList.orEmpty().forEach { q -> merged.putIfAbsent(q.id, q) }
        UiState.Success(
          merged.values.sortedByDescending { it.createdAt?.seconds ?: 0L }
        )
      }
      sharedState is UiState.Error && personalState is UiState.Error -> sharedState
      sharedState is UiState.Error && personalState !is UiState.Loading -> sharedState
      personalState is UiState.Error && sharedState !is UiState.Loading -> personalState
      else -> UiState.Loading
    }
  }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  val solvedQuestionIds: StateFlow<Set<String>> = userRepo.observeSolvedQuestionIds(currentUserId)
    .catch { error ->
      Log.w("DashboardVM", "Error observing solvedQuestionIds", error)
      emit(emptySet())
    }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptySet(),
    )

  val allQuestions: StateFlow<List<YdsQuestion>> = combine(
    bundledQuestionsFlow,
    customQuestionsState,
  ) { bundled, customState ->
    val customList = (customState as? UiState.Success)?.data
      ?.mapNotNull { it.toValidYdsQuestionOrNull() }
      ?: emptyList()
    val customIdSet = buildSet {
      customList.forEach { q ->
        add(q.id)
        add(userRepo.sanitizeQuestionDocId(q.id))
      }
    }
    val remainingBundled = bundled.filterNot { q ->
      q.id in customIdSet || userRepo.sanitizeQuestionDocId(q.id) in customIdSet
    }
    customList + remainingBundled
  }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptyList(),
    )

  val unsolvedQuestions: StateFlow<List<YdsQuestion>> = combine(
    allQuestions,
    solvedQuestionIds,
  ) { all, solved ->
    if (solved.isEmpty()) {
      all
    } else {
      all.filterNot { q ->
        q.id in solved || userRepo.sanitizeQuestionDocId(q.id) in solved
      }
    }
  }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptyList(),
    )

  val vocabCardsState: StateFlow<UiState<List<VocabCardWithProgress>>> = combine(
    bundledVocabFlow,
    vocabProgressFlow,
  ) { cards, progressState ->
    when (progressState) {
      is UiState.Loading -> UiState.Loading
      is UiState.Error -> UiState.Error(progressState.message)
      is UiState.Success -> {
        val progressMap = progressState.data
        val merged = cards.map { card ->
          val progress = progressMap[card.id]
          VocabCardWithProgress(
            card = card,
            status = VocabStatus.fromNameSafe(progress?.status),
            reviewCount = (progress?.reviewCount ?: 0L).toInt(),
            intervalDays = (progress?.intervalDays ?: 0L).toInt(),
            nextReviewEpochMs = progress?.nextReviewEpochMs ?: 0L,
          )
        }
        UiState.Success(merged)
      }
    }
  }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  val dashboardState: StateFlow<UiState<DashboardSummary>> = combine(
    profileFlow,
    attemptsFlow,
    mistakesState,
    vocabCardsState,
    dailyTaskLogsFlow,
  ) { profState, attState, mistState, vocState, dailyLogs ->
    val firstError = listOf(profState, attState, mistState, vocState)
      .filterIsInstance<UiState.Error>()
      .firstOrNull()
    if (firstError != null) return@combine firstError

    if (profState !is UiState.Success ||
      attState !is UiState.Success ||
      mistState !is UiState.Success ||
      vocState !is UiState.Success
    ) {
      return@combine UiState.Loading
    }

    val profile = profState.data ?: UserProfile(
      userId = currentUserId,
      displayName = displayName ?: "YDS Adayı",
      targetScore = 80L,
    )
    val attempts = attState.data
    val mistakes = mistState.data
    val vocab = vocState.data

    val totalSolved = attempts.sumOf { (it.correctCount + it.wrongCount).toInt() }
    val totalCorrect = attempts.sumOf { it.correctCount.toInt() }
    val accuracyPercent = if (totalSolved > 0) ((totalCorrect * 100f) / totalSolved).toInt() else 0

    val mockAttempts = attempts.filter { it.mode == "MOCK_80" }
    val placementAttempts = attempts.filter { it.mode == "PLACEMENT_20" }
    val estimatedScore = when {
      mockAttempts.isNotEmpty() -> mockAttempts.take(3).map { it.score }.average()
      placementAttempts.isNotEmpty() -> placementAttempts.first().score
      attempts.isNotEmpty() -> attempts.take(5).map { it.score }.average()
      profile.lastPlacementScore != null -> profile.lastPlacementScore.toDouble()
      else -> 0.0
    }

    val categoryCorrectMap = mutableMapOf<YdsCategory, Int>()
    val categoryTotalMap = mutableMapOf<YdsCategory, Int>()
    attempts.forEach { attempt ->
      attempt.categoryCorrect.forEach { (catKey, count) ->
        val cat = YdsCategory.fromNameSafe(catKey)
        categoryCorrectMap[cat] = (categoryCorrectMap[cat] ?: 0) + count.toInt()
      }
      attempt.categoryTotal.forEach { (catKey, count) ->
        val cat = YdsCategory.fromNameSafe(catKey)
        categoryTotalMap[cat] = (categoryTotalMap[cat] ?: 0) + count.toInt()
      }
    }
    val categoryAccuracies = YdsCategory.entries.map { cat ->
      CategoryAccuracy(
        category = cat,
        correct = categoryCorrectMap[cat] ?: 0,
        total = categoryTotalMap[cat] ?: 0,
      )
    }

    val now = System.currentTimeMillis()
    val learnedCount = vocab.count { it.status == VocabStatus.LEARNED }
    val reviewCount = vocab.count { it.status == VocabStatus.REVIEW }
    val dueCount = vocab.count { it.isDue(now) }
    val activeMistakes = mistakes.count { !it.resolved }

    val todayKey = StudyPlannerEngine.todayDateKey(now)
    val todayQuestionsSolved = attempts
      .filter { att ->
        val ts = att.createdAt?.toDate()?.time ?: return@filter false
        StudyPlannerEngine.todayDateKey(ts) == todayKey
      }
      .sumOf { (it.correctCount + it.wrongCount).toInt() }

    val categoryRatioMap = categoryAccuracies.associate { it.category to (it.correct to it.total) }
    val todayLog = dailyLogs.firstOrNull { it.dateKey == todayKey }
    val manualCompleted = todayLog?.completedTaskIds?.toSet().orEmpty()
    val dailyPlan = StudyPlannerEngine.buildDailyPlan(
      profile = profile,
      estimatedYdsScore = estimatedScore,
      categoryAccuracyRatios = categoryRatioMap,
      dueVocabCount = dueCount,
      activeMistakeCount = activeMistakes,
      manualCompletedTaskIds = manualCompleted,
      todayQuestionsSolved = todayQuestionsSolved,
      nowMs = now,
    )
    val weeklyAnalytics = WeeklyAnalyticsEngine.buildWeeklyAnalytics(
      attempts = attempts,
      dailyTaskLogs = dailyLogs,
      defaultTargetQuestions = dailyPlan.targetQuestionCount,
      nowMs = now,
    )

    val reviewSchedule = vocab
      .filter { it.status == VocabStatus.REVIEW }
      .map {
        ScheduledReviewCard(
          cardId = it.card.id,
          word = it.card.word,
          nextReviewEpochMs = it.nextReviewEpochMs,
        )
      }
      .sortedBy { it.nextReviewEpochMs }

    val scheduleSignature = "$dueCount|${reviewSchedule.size}|${reviewSchedule.hashCode()}"
    if (scheduleSignature != lastReviewScheduleSignature) {
      lastReviewScheduleSignature = scheduleSignature
      viewModelScope.launch(Dispatchers.IO) {
        ReminderPrefs.updateReviewSchedule(appContext, reviewSchedule, now)
      }
    }

    if (!hasBootstrappedWorkManager) {
      hasBootstrappedWorkManager = true
      val enabled = profile.reminderEnabled
      val hour = profile.reminderHour.toInt()
      val minute = profile.reminderMinute.toInt()
      val intervalDays = profile.reminderIntervalDays.toInt()
      val planEnabled = profile.dailyPlanEnabled
      val planHour = profile.dailyPlanHour.toInt()
      val planMinute = profile.dailyPlanMinute.toInt()
      val planSummaryLine = "Bugünün görevi: ${dailyPlan.targetQuestionCount} soru, ${dailyPlan.targetVocabCount} kelime kartı (${dailyPlan.intensity.labelTr})."
      viewModelScope.launch(Dispatchers.IO) {
        ReminderPrefs.save(appContext, enabled, hour, minute, intervalDays, dueCount)
        ReminderPrefs.saveDailyPlan(appContext, planEnabled, planHour, planMinute, planSummaryLine)
        StudyReminderScheduler.schedule(
          context = appContext,
          enabled = enabled,
          hour = hour,
          minute = minute,
          intervalDays = intervalDays,
          replaceExisting = false,
        )
        StudyReminderScheduler.scheduleDailyPlan(
          context = appContext,
          enabled = planEnabled,
          hour = planHour,
          minute = planMinute,
          replaceExisting = false,
        )
      }
    }

    val partitionedAttempts = com.example.model.ExamHistoryArchivePolicy.partition(attempts)

    UiState.Success(
      DashboardSummary(
        profile = profile,
        estimatedYdsScore = estimatedScore,
        totalQuestionsSolved = totalSolved,
        overallAccuracyPercent = accuracyPercent,
        totalExamsCompleted = attempts.size,
        categoryAccuracies = categoryAccuracies,
        recentAttempts = partitionedAttempts.activeAttempts,
        archivedAttempts = partitionedAttempts.archivedAttempts,
        activeMistakeCount = activeMistakes,
        learnedVocabCount = learnedCount,
        reviewVocabCount = reviewCount,
        dueVocabCount = dueCount,
        totalVocabCount = vocab.size,
        dailyPlan = dailyPlan,
        weeklyAnalytics = weeklyAnalytics,
      )
    )
  }
    .flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = UiState.Loading,
    )

  private val _importState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
  val importState: StateFlow<AiTaskState> = _importState.asStateFlow()

  private val _backgroundGenState = MutableStateFlow(BackgroundGenState())
  val backgroundGenState: StateFlow<BackgroundGenState> = _backgroundGenState.asStateFlow()

  private val _mistakeExplanations = MutableStateFlow<Map<String, UiState<AiExplanationResult>>>(emptyMap())
  val mistakeExplanations: StateFlow<Map<String, UiState<AiExplanationResult>>> = _mistakeExplanations.asStateFlow()

  private val _mistakeRepairStates = MutableStateFlow<Map<String, UiState<AiQuestionRepairResult>>>(emptyMap())
  val mistakeRepairStates: StateFlow<Map<String, UiState<AiQuestionRepairResult>>> = _mistakeRepairStates.asStateFlow()

  private val _actionBanner = MutableStateFlow<String?>(null)
  val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

  init {
    viewModelScope.launch(Dispatchers.IO) {
      userRepo.ensureUserProfile(currentUserId, displayName)
      syncLocalReadArticlesWithCloud()
      userRepo.syncPersonalPoolToSharedPool(currentUserId).onSuccess { (syncedQuestions, syncedArticles) ->
        when {
          syncedQuestions > 0 && syncedArticles > 0 -> {
            _actionBanner.value = "$syncedQuestions soru ve $syncedArticles okuma parçası ortak bulut havuzuna eşitlendi."
          }
          syncedQuestions > 0 -> {
            _actionBanner.value = "$syncedQuestions mevcut soru ortak bulut havuzuna eşitlendi."
          }
          syncedArticles > 0 -> {
            _actionBanner.value = "$syncedArticles okuma parçası ortak bulut havuzuna eşitlendi."
          }
        }
      }
      delay(800L)
      checkAndStartReadingRefillOnSignIn()
    }
    viewModelScope.launch {
      delay(2_500L)
      startBackgroundGenerationLoop()
    }
  }

  private suspend fun syncLocalReadArticlesWithCloud() {
    try {
      val alreadyMigrated = AppPreferences.isReadArticlesCloudMigrated(appContext)
      val localIds = AppPreferences.observeReadArticleIds(appContext).first()
      val profileState = profileFlow.first { it is UiState.Success || it is UiState.Error }
      val cloudProfile = (profileState as? UiState.Success)?.data
      val cloudIds = cloudProfile?.readArticleIds?.toSet().orEmpty()
      if (!alreadyMigrated) {
        val merged = cloudIds + localIds
        if (merged != cloudIds && merged.isNotEmpty()) {
          val writeRes = userRepo.setReadArticleIds(currentUserId, merged)
          if (writeRes.isSuccess) {
            AppPreferences.markReadArticlesCloudMigrated(appContext)
          }
        } else if (cloudProfile != null) {
          AppPreferences.markReadArticlesCloudMigrated(appContext)
        }
        if (merged != localIds) {
          AppPreferences.setReadArticleIds(appContext, merged)
        }
      } else if (cloudProfile != null && cloudIds != localIds) {
        AppPreferences.setReadArticleIds(appContext, cloudIds)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("DashboardVM", "Failed to sync local read articles with cloud", e)
    } finally {
      legacyReadIdsMigrated.value = true
    }
  }

  fun showBanner(message: String) {
    _actionBanner.value = message
  }

  fun clearBanner() {
    _actionBanner.value = null
  }

  fun resetImportState() {
    _importState.value = AiTaskState.Idle
  }

  fun startOrResumeBackgroundGeneration() {
    if (launchQueueIndex >= launchGenerationPlan.size) {
      _backgroundGenState.value = BackgroundGenState(
        status = BackgroundGenStatus.COMPLETED,
        generatedCount = sessionGeneratedCount.coerceAtLeast(TARGET_LAUNCH_YDS_QUESTIONS),
        targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
        statusMessage = "Bu açılışta tüm YDS kategorilerinden $sessionGeneratedCount yeni soru otomatik üretilip veritabanına eklendi.",
      )
      return
    }
    startBackgroundGenerationLoop()
  }

  fun pauseBackgroundGeneration() {
    backgroundJob?.cancel()
    backgroundJob = null
    _backgroundGenState.value = BackgroundGenState(
      status = BackgroundGenStatus.PAUSED_BY_USER,
      generatedCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS),
      targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
      statusMessage = "Kullanıcı tarafından duraklatıldı ($sessionGeneratedCount / $TARGET_LAUNCH_YDS_QUESTIONS).",
    )
  }

  private fun buildOfficialYdsLaunchPlan(): List<Pair<YdsCategory, Int>> {
    val plan = mutableListOf<Pair<YdsCategory, Int>>()
    YdsCategory.entries.forEach { category ->
      var remaining = category.officialMockCount
      val preferredChunk = when (category) {
        YdsCategory.CLOZE_TEST -> 5
        YdsCategory.READING -> 4
        else -> 5
      }
      while (remaining > 0) {
        val batchSize = when {
          category == YdsCategory.CLOZE_TEST -> remaining.coerceAtMost(5)
          category == YdsCategory.READING -> remaining.coerceAtMost(4)
          remaining <= 6 -> remaining
          else -> preferredChunk
        }
        plan.add(category to batchSize)
        remaining -= batchSize
      }
    }
    return plan
  }

  private fun startBackgroundGenerationLoop() {
    if (backgroundJob?.isActive == true) return
    backgroundJob = viewModelScope.launch {
      var consecutiveFailures = 0
      while (isActive) {
        if (launchQueueIndex >= launchGenerationPlan.size) {
          _backgroundGenState.value = BackgroundGenState(
            status = BackgroundGenStatus.COMPLETED,
            generatedCount = sessionGeneratedCount.coerceAtLeast(TARGET_LAUNCH_YDS_QUESTIONS),
            targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
            statusMessage = "Bu açılışta tüm YDS kategorilerinden $sessionGeneratedCount yeni soru otomatik üretilip veritabanına eklendi.",
          )
          break
        }

        val (nextCategory, batchSize) = launchGenerationPlan[launchQueueIndex]
        val displayCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS)
        _backgroundGenState.value = BackgroundGenState(
          status = BackgroundGenStatus.RUNNING,
          generatedCount = displayCount,
          targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
          statusMessage = "Açılış otomatik üretimi: ${nextCategory.shortTitle} ($batchSize soru) • $displayCount / $TARGET_LAUNCH_YDS_QUESTIONS",
        )

        val batchResult = aiMutex.withLock {
          aiRepo.generatePracticeQuestions(listOf(nextCategory), batchSize)
        }

        if (batchResult.isSuccess) {
          val generated = batchResult.getOrNull().orEmpty()
          if (generated.isNotEmpty()) {
            consecutiveFailures = 0
            val saveRes = userRepo.saveCustomQuestions(currentUserId, generated)
            val savedCount = saveRes.getOrNull() ?: 0
            sessionGeneratedCount += savedCount
            launchQueueIndex++
            _backgroundGenState.value = BackgroundGenState(
              status = BackgroundGenStatus.RUNNING,
              generatedCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS),
              targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
              statusMessage = "${nextCategory.shortTitle} eklendi ($sessionGeneratedCount / $TARGET_LAUNCH_YDS_QUESTIONS)...",
            )
            delay(BACKGROUND_DELAY_MS)
          } else {
            consecutiveFailures++
            if (consecutiveFailures >= 3) {
              _backgroundGenState.value = BackgroundGenState(
                status = BackgroundGenStatus.PAUSED_BY_QUOTA,
                generatedCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS),
                targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
                statusMessage = "Otomatik soru üretimi geçici olarak duraklatıldı ($sessionGeneratedCount / $TARGET_LAUNCH_YDS_QUESTIONS). Ayarlardan devam ettirebilirsiniz.",
              )
              break
            }
            delay(8_000L)
          }
        } else {
          val err = batchResult.exceptionOrNull()
          if (GeminiAiRepository.isQuotaError(err)) {
            consecutiveFailures++
            if (consecutiveFailures >= 3) {
              _backgroundGenState.value = BackgroundGenState(
                status = BackgroundGenStatus.PAUSED_BY_QUOTA,
                generatedCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS),
                targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
                statusMessage = "Gemini API kotası dolduğu için duraklatıldı ($sessionGeneratedCount / $TARGET_LAUNCH_YDS_QUESTIONS). Ayarlardan devam ettirebilirsiniz.",
              )
              break
            } else {
              val backoffMs = consecutiveFailures * 18_000L
              _backgroundGenState.value = BackgroundGenState(
                status = BackgroundGenStatus.RUNNING,
                generatedCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS),
                targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
                statusMessage = "API hız sınırı nedeniyle ${backoffMs / 1000} sn bekleniyor ($sessionGeneratedCount / $TARGET_LAUNCH_YDS_QUESTIONS)...",
              )
              delay(backoffMs)
            }
          } else {
            consecutiveFailures++
            if (consecutiveFailures >= 3) {
              _backgroundGenState.value = BackgroundGenState(
                status = BackgroundGenStatus.PAUSED_BY_QUOTA,
                generatedCount = sessionGeneratedCount.coerceAtMost(TARGET_LAUNCH_YDS_QUESTIONS),
                targetCount = TARGET_LAUNCH_YDS_QUESTIONS,
                statusMessage = err?.localizedMessage ?: "Otomatik üretim duraklatıldı.",
              )
              break
            }
            delay(10_000L)
          }
        }
      }
    }
  }

  fun updateTargetScore(score: Long) {
    viewModelScope.launch {
      val result = userRepo.updateTargetScore(currentUserId, score)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Hedef puan güncellenemedi."
      } else {
        _actionBanner.value = "Hedef YDS puanı $score olarak kaydedildi."
      }
    }
  }

  fun updateStudyPlanSettings(
    targetScore: Long,
    examDateEpochMs: Long?,
    dailyPlanEnabled: Boolean,
    dailyPlanHour: Int,
    dailyPlanMinute: Int,
  ) {
    viewModelScope.launch {
      val plan = (dashboardState.value as? UiState.Success)?.data?.dailyPlan
      val summaryLine = if (plan != null) {
        "Hedef $targetScore puan için günlük plan: ${plan.targetQuestionCount} soru, ${plan.targetVocabCount} kelime kartı."
      } else {
        "Hedef $targetScore puan için günlük YDS görevlerin seni bekliyor."
      }
      ReminderPrefs.saveDailyPlan(
        context = appContext,
        enabled = dailyPlanEnabled,
        hour = dailyPlanHour,
        minute = dailyPlanMinute,
        summaryLine = summaryLine,
      )
      StudyReminderScheduler.scheduleDailyPlan(
        context = appContext,
        enabled = dailyPlanEnabled,
        hour = dailyPlanHour,
        minute = dailyPlanMinute,
        replaceExisting = true,
      )

      val result = userRepo.updateStudyPlanSettings(
        userId = currentUserId,
        targetScore = targetScore,
        examDateEpochMs = examDateEpochMs,
        dailyPlanEnabled = dailyPlanEnabled,
        dailyPlanHour = dailyPlanHour,
        dailyPlanMinute = dailyPlanMinute,
      )
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Günlük plan kaydedilemedi."
      } else {
        val hh = dailyPlanHour.toString().padStart(2, '0')
        val mm = dailyPlanMinute.toString().padStart(2, '0')
        _actionBanner.value = if (dailyPlanEnabled) {
          "Günlük çalışma planı güncellendi ve her gün $hh:$mm hatırlatıcısı kuruldu."
        } else {
          "Günlük çalışma planı güncellendi."
        }
      }
    }
  }

  fun toggleDailyTask(taskId: String, completed: Boolean) {
    val summary = (dashboardState.value as? UiState.Success)?.data ?: return
    val plan = summary.dailyPlan
    viewModelScope.launch {
      val result = userRepo.toggleDailyTaskCompletion(
        userId = currentUserId,
        dateKey = plan.dateKey,
        taskId = taskId,
        completed = completed,
        targetQuestionCount = plan.targetQuestionCount,
        targetVocabCount = plan.targetVocabCount,
      )
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Görev durumu kaydedilemedi."
      }
    }
  }

  fun updateReminderSettings(
    enabled: Boolean,
    hour: Int,
    minute: Int,
    intervalDays: Int,
  ) {
    viewModelScope.launch {
      val dueCount = (dashboardState.value as? UiState.Success)?.data?.dueVocabCount ?: 0
      ReminderPrefs.save(appContext, enabled, hour, minute, intervalDays, dueCount)
      StudyReminderScheduler.schedule(
        context = appContext,
        enabled = enabled,
        hour = hour,
        minute = minute,
        intervalDays = intervalDays,
        replaceExisting = true,
      )

      val result = userRepo.updateReminderSettings(currentUserId, enabled, hour, minute, intervalDays)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Hatırlatıcı buluta kaydedilemedi."
      } else {
        val hh = hour.toString().padStart(2, '0')
        val mm = minute.toString().padStart(2, '0')
        _actionBanner.value = if (enabled) {
          "Günlük tekrar hatırlatıcısı $hh:$mm ($intervalDays günde bir) için zamanlandı."
        } else {
          "Kelime hatırlatıcıları kapatıldı."
        }
      }
    }
  }

  fun sendTestReminderNotification() {
    val dueCount = (dashboardState.value as? UiState.Success)?.data?.dueVocabCount ?: 0
    StudyReminderScheduler.sendTestNow(appContext, dueCount)
    _actionBanner.value = "Örnek kelime tekrar bildirimi gönderiliyor..."
  }

  fun setVocabStatus(card: VocabCard, status: VocabStatus) {
    viewModelScope.launch {
      val result = userRepo.setVocabStatus(currentUserId, card, status)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Kelime durumu kaydedilemedi."
      }
    }
  }

  fun setMistakeResolved(mistakeId: String, resolved: Boolean) {
    viewModelScope.launch {
      val result = userRepo.setMistakeResolved(currentUserId, mistakeId, resolved)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Soru durumu güncellenemedi."
      }
    }
  }

  fun deleteMistake(mistakeId: String) {
    viewModelScope.launch {
      val result = userRepo.deleteMistake(currentUserId, mistakeId)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Soru silinemedi."
      }
    }
  }

  fun setExamAttemptPinned(attemptId: String, pinned: Boolean) {
    if (attemptId.isBlank()) return
    viewModelScope.launch {
      val result = userRepo.setExamAttemptPinned(currentUserId, attemptId, pinned)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Test kaydı güncellenemedi."
      } else {
        _actionBanner.value = if (pinned) {
          "Eski test aktif listeye geri çağrıldı ve sabitlendi."
        } else {
          "Sabitleme kaldırıldı; kayıt arşive taşındı."
        }
      }
    }
  }

  fun deleteExamAttempt(attemptId: String) {
    if (attemptId.isBlank()) return
    viewModelScope.launch {
      val result = userRepo.deleteExamAttempt(currentUserId, attemptId)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Test kaydı silinemedi."
      } else {
        _actionBanner.value = "Test sonucu kaydı silindi."
      }
    }
  }

  fun deleteArchivedAttempts(attemptIds: List<String>) {
    if (attemptIds.isEmpty()) return
    viewModelScope.launch {
      val result = userRepo.deleteExamAttempts(currentUserId, attemptIds)
      result.fold(
        onSuccess = { count ->
          _actionBanner.value = "Arşivdeki $count test kaydı silindi."
        },
        onFailure = { err ->
          _actionBanner.value = err.localizedMessage ?: "Arşiv kayıtları silinemedi."
        },
      )
    }
  }

  fun explainMistakeWithAi(mistake: MistakeRecord) {
    val key = mistake.id.ifBlank { mistake.questionId }
    viewModelScope.launch {
      _mistakeExplanations.value = _mistakeExplanations.value + (key to UiState.Loading)
      val result = aiMutex.withLock {
        aiRepo.explainQuestion(
          question = mistake.toQuestion(),
          selectedIndex = mistake.selectedIndex.toInt(),
        )
      }
      result.fold(
        onSuccess = { exp ->
          _mistakeExplanations.value = _mistakeExplanations.value + (key to UiState.Success(exp))
          val combinedText = "${exp.summary}\n\nKural: ${exp.grammarOrVocabRule}\nÇeldirici: ${exp.distractorNote}"
          userRepo.updateMistakeExplanation(currentUserId, key, combinedText)
        },
        onFailure = { err ->
          _mistakeExplanations.value = _mistakeExplanations.value + (
            key to UiState.Error(err.localizedMessage ?: "Yapay zeka açıklaması alınamadı.")
          )
        }
      )
    }
  }

  fun cancelPdfImport() {
    importJob?.cancel()
    importJob = null
    _importState.value = AiTaskState.Error("PDF içe aktarma kullanıcı tarafından iptal edildi. Şu ana kadar çıkarılan sorular kütüphaneye kaydedildi.")
  }

  fun importQuestionsFromPdfUri(uri: Uri) {
    startPdfIngestion(PdfSource.ContentUri(uri))
  }

  fun importQuestionsFromPdfUrl(rawUrl: String) {
    startPdfIngestion(PdfSource.RemoteUrl(rawUrl))
  }

  private fun startPdfIngestion(source: PdfSource) {
    importJob?.cancel()
    importJob = viewModelScope.launch {
      val wasBackgroundRunning = backgroundJob?.isActive == true
      if (wasBackgroundRunning) {
        backgroundJob?.cancel()
        backgroundJob = null
      }
      try {
        val result = aiMutex.withLock {
          pdfIngestionService.ingest(
            userId = currentUserId,
            source = source,
            onProgress = { progress ->
              _importState.value = AiTaskState.Loading(progress.message)
            },
          )
        }
        result.fold(
          onSuccess = { summary ->
            val totalNow = bundledQuestionCount.value +
              ((customQuestionsState.value as? UiState.Success)?.data?.size ?: summary.savedCount)
            _importState.value = AiTaskState.Success(
              PdfQuestionIngestionService.formatSummaryMessage(summary, totalNow)
            )
          },
          onFailure = { err ->
            if (err is PartialPdfIngestionException && err.savedCount > 0) {
              _importState.value = AiTaskState.Success(err.localizedMessage ?: "Sorular kısmen kaydedildi.")
            } else {
              _importState.value = AiTaskState.Error(err.localizedMessage ?: "PDF ayrıştırma başarısız oldu.")
            }
          },
        )
      } catch (e: CancellationException) {
        throw e
      } finally {
        if (wasBackgroundRunning && launchQueueIndex < launchGenerationPlan.size) {
          startBackgroundGenerationLoop()
        }
      }
    }
  }

  fun repairMistakeQuestion(
    record: MistakeRecord,
    issueReason: String,
    userNote: String,
  ) {
    val key = record.id.ifBlank { record.questionId }
    viewModelScope.launch {
      _mistakeRepairStates.value = _mistakeRepairStates.value + (key to UiState.Loading)
      val result = aiMutex.withLock {
        aiRepo.repairQuestion(
          question = record.toQuestion(),
          issueReason = issueReason,
          userNote = userNote,
        )
      }
      result.fold(
        onSuccess = { repairResult ->
          val repaired = repairResult.repairedQuestion
          userRepo.saveRepairedQuestion(currentUserId, repaired)
          userRepo.updateRepairedMistakeIfPresent(currentUserId, repaired)
          _mistakeExplanations.value = _mistakeExplanations.value - key
          _mistakeRepairStates.value = _mistakeRepairStates.value + (key to UiState.Success(repairResult))
          _actionBanner.value = "AI düzeltmesi kaydedildi: ${repairResult.changeSummary}"
        },
        onFailure = { err ->
          _mistakeRepairStates.value = _mistakeRepairStates.value + (
            key to UiState.Error(err.localizedMessage ?: "Soru yapay zeka ile düzeltilemedi.")
          )
        }
      )
    }
  }

  fun deleteCustomQuestion(questionId: String) {
    viewModelScope.launch {
      val result = userRepo.deleteCustomQuestion(currentUserId, questionId)
      if (result.isFailure) {
        _actionBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Soru silinemedi."
      }
    }
  }

  fun toggleReadingArticleRead(articleId: String) {
    viewModelScope.launch {
      val currentSet = readArticleIds.value
      val nowRead = articleId !in currentSet
      val updatedReadIds = if (nowRead) currentSet + articleId else currentSet - articleId
      AppPreferences.setReadArticleIds(appContext, updatedReadIds)
      val cloudResult = userRepo.setReadArticleIds(currentUserId, updatedReadIds)
      if (cloudResult.isFailure) {
        _actionBanner.value = cloudResult.exceptionOrNull()?.localizedMessage
          ?: "Okuma durumu buluta kaydedilemedi."
        return@launch
      }
      if (nowRead) {
        val currentArticles = readingArticles.value
        val savedQueue = AppPreferences.getReadingRefillQueue(appContext)
        val finishedAll = ReadingRefillPlanner.shouldTriggerNewRefillWave(
          allArticles = currentArticles,
          readArticleIds = updatedReadIds,
          existingQueue = savedQueue,
        )
        _actionBanner.value = if (finishedAll) {
          "Tüm okuma parçalarını tamamladın! Bir sonraki girişte her seviye için 10'ar yeni metin (30 metin) otomatik üretilecek."
        } else {
          "Metin okundu olarak işaretlendi ve buluta eşitlendi."
        }
      } else {
        _actionBanner.value = "Okundu işareti kaldırıldı."
      }
    }
  }

  private suspend fun checkAndStartReadingRefillOnSignIn() {
    try {
      val cloudArticles = cloudReadingArticlesFlow.first()
      val cloudIds = cloudArticles.mapTo(HashSet()) { it.id }
      val allCurrent = cloudArticles + ReadingWorkshopCatalog.allArticles.filterNot { it.id in cloudIds }
      val profileState = profileFlow.first { it is UiState.Success || it is UiState.Error }
      val cloudReadIds = (profileState as? UiState.Success)?.data?.readArticleIds?.toSet().orEmpty()
      val localReadIds = AppPreferences.observeReadArticleIds(appContext).first()
      val readIds = if ((profileState as? UiState.Success)?.data != null) cloudReadIds else localReadIds
      val savedQueue = AppPreferences.getReadingRefillQueue(appContext)

      when {
        !savedQueue.isEmpty -> {
          readingRefillTargetCount = savedQueue.totalRemaining.coerceAtLeast(1)
          readingRefillGeneratedInWave = 0
          startReadingRefillLoop(savedQueue)
        }
        ReadingRefillPlanner.shouldTriggerNewRefillWave(
          allArticles = allCurrent,
          readArticleIds = readIds,
          existingQueue = savedQueue,
        ) -> {
          val wave = ReadingRefillPlanner.fullWave(READING_REFILL_PER_LEVEL)
          AppPreferences.saveReadingRefillQueue(appContext, wave)
          readingRefillTargetCount = wave.totalRemaining
          readingRefillGeneratedInWave = 0
          _actionBanner.value = "Tüm okuma metinleri tamamlandı! Her seviye için 10'ar yeni akademik metin (30 metin) üretiliyor..."
          startReadingRefillLoop(wave)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("DashboardVM", "Reading refill check failed on sign-in", e)
    }
  }

  fun triggerReadingRefillWaveNow() {
    if (readingRefillJob?.isActive == true) return
    viewModelScope.launch {
      val savedQueue = AppPreferences.getReadingRefillQueue(appContext)
      val queueToRun = if (!savedQueue.isEmpty) {
        savedQueue
      } else {
        val freshWave = ReadingRefillPlanner.fullWave(READING_REFILL_PER_LEVEL)
        AppPreferences.saveReadingRefillQueue(appContext, freshWave)
        freshWave
      }
      readingRefillTargetCount = queueToRun.totalRemaining.coerceAtLeast(1)
      readingRefillGeneratedInWave = 0
      startReadingRefillLoop(queueToRun)
    }
  }

  fun pauseReadingRefill() {
    readingRefillJob?.cancel()
    readingRefillJob = null
    val current = _readingRefillState.value
    _readingRefillState.value = current.copy(
      status = ReadingRefillStatus.PAUSED_BY_USER,
      statusMessage = "Yeni metin üretimi duraklatıldı (${current.generatedCount} / ${current.targetCount}). Kaldığı yerden devam ettirebilirsiniz.",
    )
  }

  fun resumeReadingRefill() {
    if (readingRefillJob?.isActive == true) return
    viewModelScope.launch {
      val savedQueue = AppPreferences.getReadingRefillQueue(appContext)
      if (savedQueue.isEmpty) {
        _readingRefillState.value = _readingRefillState.value.copy(
          status = ReadingRefillStatus.COMPLETED,
          remainingB1 = 0,
          remainingB2 = 0,
          remainingC1 = 0,
          statusMessage = "Bekleyen tüm okuma parçaları tamamlandı.",
        )
        return@launch
      }
      if (readingRefillTargetCount < savedQueue.totalRemaining + readingRefillGeneratedInWave) {
        readingRefillTargetCount = savedQueue.totalRemaining + readingRefillGeneratedInWave
      }
      startReadingRefillLoop(savedQueue)
    }
  }

  private fun startReadingRefillLoop(initialQueue: ReadingRefillQueue) {
    if (readingRefillJob?.isActive == true) return
    readingRefillJob = viewModelScope.launch {
      var queue = initialQueue
      var stepIndex = 0
      var consecutiveFailures = 0

      while (isActive && !queue.isEmpty) {
        val nextPair = queue.nextLevelAndDomain(stepIndex) ?: break
        val (level, domain) = nextPair

        _readingRefillState.value = ReadingRefillState(
          status = ReadingRefillStatus.RUNNING,
          generatedCount = readingRefillGeneratedInWave,
          targetCount = readingRefillTargetCount,
          remainingB1 = queue.remainingB1,
          remainingB2 = queue.remainingB2,
          remainingC1 = queue.remainingC1,
          statusMessage = "${level.code} (${domain.labelTr}) yeni akademik metni üretiliyor... ($readingRefillGeneratedInWave / $readingRefillTargetCount)",
        )

        val existingTitles = readingArticles.value.map { it.title }
        val genResult = aiMutex.withLock {
          aiRepo.generateReadingArticle(
            level = level,
            preferredDomain = domain,
            existingTitles = existingTitles,
          )
        }

        if (genResult.isSuccess) {
          val article = genResult.getOrNull()
          if (article != null) {
            val saveRes = userRepo.saveReadingArticle(currentUserId, article)
            if (saveRes.isSuccess) {
              consecutiveFailures = 0
              queue = queue.decrement(level)
              AppPreferences.saveReadingRefillQueue(appContext, queue)
              readingRefillGeneratedInWave++
              stepIndex++
              _readingRefillState.value = ReadingRefillState(
                status = if (queue.isEmpty) ReadingRefillStatus.COMPLETED else ReadingRefillStatus.RUNNING,
                generatedCount = readingRefillGeneratedInWave,
                targetCount = readingRefillTargetCount,
                remainingB1 = queue.remainingB1,
                remainingB2 = queue.remainingB2,
                remainingC1 = queue.remainingC1,
                statusMessage = if (queue.isEmpty) {
                  "Her seviye için 10'ar yeni akademik metin kütüphanene eklendi!"
                } else {
                  "${level.code} metni eklendi ($readingRefillGeneratedInWave / $readingRefillTargetCount)..."
                },
              )
              if (!queue.isEmpty) {
                delay(3_500L)
              }
            } else {
              consecutiveFailures++
              if (consecutiveFailures >= 3) {
                _readingRefillState.value = ReadingRefillState(
                  status = ReadingRefillStatus.PAUSED_BY_QUOTA,
                  generatedCount = readingRefillGeneratedInWave,
                  targetCount = readingRefillTargetCount,
                  remainingB1 = queue.remainingB1,
                  remainingB2 = queue.remainingB2,
                  remainingC1 = queue.remainingC1,
                  statusMessage = "Bulut kaydı geçici olarak duraklatıldı. Bir sonraki girişte kaldığı yerden devam edecek.",
                )
                break
              }
              delay(6_000L)
            }
          } else {
            consecutiveFailures++
            delay(5_000L)
          }
        } else {
          val err = genResult.exceptionOrNull()
          consecutiveFailures++
          if (GeminiAiRepository.isQuotaError(err)) {
            if (consecutiveFailures >= 3) {
              _readingRefillState.value = ReadingRefillState(
                status = ReadingRefillStatus.PAUSED_BY_QUOTA,
                generatedCount = readingRefillGeneratedInWave,
                targetCount = readingRefillTargetCount,
                remainingB1 = queue.remainingB1,
                remainingB2 = queue.remainingB2,
                remainingC1 = queue.remainingC1,
                statusMessage = "API kotası dolduğu için duraklatıldı ($readingRefillGeneratedInWave / $readingRefillTargetCount). Kalan ${queue.totalRemaining} metin sonraki girişte otomatik tamamlanacak.",
              )
              break
            } else {
              val backoffMs = consecutiveFailures * 18_000L
              _readingRefillState.value = ReadingRefillState(
                status = ReadingRefillStatus.RUNNING,
                generatedCount = readingRefillGeneratedInWave,
                targetCount = readingRefillTargetCount,
                remainingB1 = queue.remainingB1,
                remainingB2 = queue.remainingB2,
                remainingC1 = queue.remainingC1,
                statusMessage = "API hız sınırı nedeniyle ${backoffMs / 1000} sn bekleniyor ($readingRefillGeneratedInWave / $readingRefillTargetCount)...",
              )
              delay(backoffMs)
            }
          } else {
            if (consecutiveFailures >= 3) {
              _readingRefillState.value = ReadingRefillState(
                status = ReadingRefillStatus.PAUSED_BY_QUOTA,
                generatedCount = readingRefillGeneratedInWave,
                targetCount = readingRefillTargetCount,
                remainingB1 = queue.remainingB1,
                remainingB2 = queue.remainingB2,
                remainingC1 = queue.remainingC1,
                statusMessage = err?.localizedMessage ?: "Yeni metin üretimi geçici olarak duraklatıldı.",
              )
              break
            }
            delay(8_000L)
          }
        }
      }

      if (queue.isEmpty) {
        _readingRefillState.value = ReadingRefillState(
          status = ReadingRefillStatus.COMPLETED,
          generatedCount = readingRefillGeneratedInWave,
          targetCount = readingRefillTargetCount,
          remainingB1 = 0,
          remainingB2 = 0,
          remainingC1 = 0,
          statusMessage = "Her seviye için 10'ar yeni akademik metin kütüphanene eklendi!",
        )
        _actionBanner.value = "Okuma Atölyesi güncellendi: yeni akademik metinler hazır!"
      }
    }
  }

  fun analyzeReadingSentenceWithAi(article: ReadingArticle, sentenceIndex: Int) {
    val sentence = article.sentences.getOrNull(sentenceIndex) ?: return
    val key = "${article.id}_$sentenceIndex"
    if (_readingSentenceAnalyses.value[key] is UiState.Loading) return

    viewModelScope.launch {
      _readingSentenceAnalyses.value = _readingSentenceAnalyses.value + (key to UiState.Loading)
      val passageContext = article.sentences.joinToString(" ") { it.english }
      val result = aiMutex.withLock {
        aiRepo.analyzeReadingSentence(
          articleTitle = article.title,
          levelLabel = "${article.level.code} ${article.level.labelTr}",
          sentenceEn = sentence.english,
          passageContext = passageContext,
        )
      }
      _readingSentenceAnalyses.value = _readingSentenceAnalyses.value + (
        key to result.fold(
          onSuccess = { UiState.Success(it) },
          onFailure = { UiState.Error(it.localizedMessage ?: "Yapay zeka cümle analizi alınamadı.") },
        )
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    backgroundJob?.cancel()
    importJob?.cancel()
    readingRefillJob?.cancel()
  }

  private fun unwrapFirestoreError(tag: String, error: Throwable): UiState.Error {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val rootError = firestoreError ?: error
    Log.w("DashboardVM", "Error in $tag", rootError)
    return UiState.Error(rootError.localizedMessage ?: "Veriler yüklenirken hata oluştu.")
  }
}

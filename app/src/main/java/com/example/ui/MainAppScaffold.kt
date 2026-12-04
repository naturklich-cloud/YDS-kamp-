package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppThemeMode
import com.example.firebase.signOutUser
import com.example.model.DailyTaskType
import com.example.model.FeedbackMode
import com.example.model.QuestionSourceFilter
import com.example.model.ReadingArticle
import com.example.model.StudyMainTopic
import com.example.model.StudySubTopic
import com.example.model.UiState
import com.example.model.VocabCard
import com.example.model.YdsCategory
import com.example.notifications.CalendarIntegrationHelper
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.cardBorderColor
import com.example.viewmodel.ExamSessionViewModel
import com.example.viewmodel.MainDashboardViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_EXAMS = "exams"
const val ROUTE_TOPICS = "topics"
const val ROUTE_VOCAB = "vocab"
const val ROUTE_MISTAKES = "mistakes"

private data class NavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
  dashboardViewModel: MainDashboardViewModel,
  examViewModel: ExamSessionViewModel,
  themeMode: AppThemeMode,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  initialTabRoute: String?,
  onInitialTabConsumed: () -> Unit,
  onSignedOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val dashboardState by dashboardViewModel.dashboardState.collectAsStateWithLifecycle()
  val vocabState by dashboardViewModel.vocabCardsState.collectAsStateWithLifecycle()
  val mistakesState by dashboardViewModel.mistakesState.collectAsStateWithLifecycle()
  val customQuestionsState by dashboardViewModel.customQuestionsState.collectAsStateWithLifecycle()
  val allQuestions by dashboardViewModel.allQuestions.collectAsStateWithLifecycle()
  val unsolvedQuestions by dashboardViewModel.unsolvedQuestions.collectAsStateWithLifecycle()
  val solvedQuestionIds by dashboardViewModel.solvedQuestionIds.collectAsStateWithLifecycle()
  val bundledCount by dashboardViewModel.bundledQuestionCount.collectAsStateWithLifecycle()
  val backgroundGenState by dashboardViewModel.backgroundGenState.collectAsStateWithLifecycle()
  val importState by dashboardViewModel.importState.collectAsStateWithLifecycle()
  val mistakeExplanations by dashboardViewModel.mistakeExplanations.collectAsStateWithLifecycle()
  val mistakeRepairStates by dashboardViewModel.mistakeRepairStates.collectAsStateWithLifecycle()
  val readArticleIds by dashboardViewModel.readArticleIds.collectAsStateWithLifecycle()
  val readingArticles by dashboardViewModel.readingArticles.collectAsStateWithLifecycle()
  val readingRefillState by dashboardViewModel.readingRefillState.collectAsStateWithLifecycle()
  val readingSentenceAnalyses by dashboardViewModel.readingSentenceAnalyses.collectAsStateWithLifecycle()
  val actionBanner by dashboardViewModel.actionBanner.collectAsStateWithLifecycle()

  val examState by examViewModel.uiState.collectAsStateWithLifecycle()
  var selectedTabRoute by rememberSaveable { mutableStateOf(ROUTE_DASHBOARD) }
  var showSettingsSheet by remember { mutableStateOf(false) }
  var showStatisticsScreen by remember { mutableStateOf(false) }
  var showWeeklyChartsScreen by remember { mutableStateOf(false) }
  var showReadingWorkshop by remember { mutableStateOf(false) }
  var activeReadingArticle by remember { mutableStateOf<ReadingArticle?>(null) }
  var activeWordHuntCards by remember { mutableStateOf<List<VocabCard>?>(null) }
  var activeTopicDetail by remember { mutableStateOf<Pair<StudyMainTopic, StudySubTopic>?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(actionBanner) {
    val message = actionBanner
    if (!message.isNullOrBlank()) {
      snackbarHostState.showSnackbar(message)
      dashboardViewModel.clearBanner()
    }
  }

  // Distraction-free Word Hunt (Kelime Avı) overlay
  val huntCards = activeWordHuntCards
  if (huntCards != null) {
    WordHuntScreen(
      cards = huntCards,
      onClose = { activeWordHuntCards = null },
    )
    return
  }

  // Dedicated full-screen Weekly Visual Charts view
  val currentSummaryForStats = (dashboardState as? UiState.Success)?.data
  if (showWeeklyChartsScreen && currentSummaryForStats != null) {
    WeeklyAnalyticsScreen(
      summary = currentSummaryForStats,
      onBack = { showWeeklyChartsScreen = false },
      onOpenStatistics = {
        showWeeklyChartsScreen = false
        showStatisticsScreen = true
      },
    )
    return
  }

  // Dedicated full-screen Statistics & Exam History view
  if (showStatisticsScreen && currentSummaryForStats != null) {
    StatisticsHistoryScreen(
      summary = currentSummaryForStats,
      snackbarHostState = snackbarHostState,
      onTogglePinAttempt = { id, pinned -> dashboardViewModel.setExamAttemptPinned(id, pinned) },
      onDeleteAttempt = { id -> dashboardViewModel.deleteExamAttempt(id) },
      onDeleteArchivedAttempts = { ids -> dashboardViewModel.deleteArchivedAttempts(ids) },
      onOpenWeeklyCharts = { showWeeklyChartsScreen = true },
      onBack = { showStatisticsScreen = false },
    )
    return
  }

  // If an exam or customizable test is currently active or preparing, render ActiveExamScreen
  if (examState.isActive) {
    ActiveExamScreen(
      state = examState,
      onSelectOption = { examViewModel.selectOption(it) },
      onPrevious = { examViewModel.previousQuestion() },
      onNext = { examViewModel.nextQuestion() },
      onGoToQuestion = { examViewModel.goToQuestion(it) },
      onToggleFlag = { examViewModel.toggleFlag() },
      onTogglePause = { examViewModel.togglePause() },
      onRequestAiExplanation = { examViewModel.requestAiExplanationForCurrent() },
      onRepairQuestion = { idx, reason, note -> examViewModel.repairQuestion(idx, reason, note) },
      onApplyRecommendedTargetScore = { score -> examViewModel.applyRecommendedTargetScore(score) },
      onFinishExam = { examViewModel.finishExam() },
      onCloseSession = { examViewModel.closeSession() },
    )
    return
  }

  // Dedicated full-screen Subtopic Lesson & Tactics view
  val topicDetail = activeTopicDetail
  if (topicDetail != null) {
    TopicDetailScreen(
      mainTopic = topicDetail.first,
      subTopic = topicDetail.second,
      onStartTopicPractice = { category ->
        activeTopicDetail = null
        examViewModel.startCustomExam(
          allQuestions = unsolvedQuestions,
          categories = setOf(category),
          questionCount = 10,
          feedbackMode = FeedbackMode.INSTANT,
          sourceFilter = QuestionSourceFilter.ALL,
          fallbackPool = allQuestions,
        )
      },
      onBack = { activeTopicDetail = null },
    )
    return
  }

  // Dedicated full-screen Reading Workshop Article Detail & Sentence/Word Analyzer
  val readingArticle = activeReadingArticle
  if (readingArticle != null) {
    ReadingArticleDetailScreen(
      article = readingArticle,
      isRead = readingArticle.id in readArticleIds,
      aiSentenceAnalyses = readingSentenceAnalyses,
      snackbarHostState = snackbarHostState,
      onToggleRead = { dashboardViewModel.toggleReadingArticleRead(readingArticle.id) },
      onRequestAiSentenceAnalysis = { sentenceIdx ->
        dashboardViewModel.analyzeReadingSentenceWithAi(readingArticle, sentenceIdx)
      },
      onStartReadingPractice = {
        activeReadingArticle = null
        showReadingWorkshop = false
        examViewModel.startCustomExam(
          allQuestions = unsolvedQuestions,
          categories = setOf(YdsCategory.READING),
          questionCount = 8,
          feedbackMode = FeedbackMode.INSTANT,
          sourceFilter = QuestionSourceFilter.ALL,
          fallbackPool = allQuestions,
        )
      },
      onBack = { activeReadingArticle = null },
    )
    return
  }

  // Dedicated full-screen Reading Workshop Library
  if (showReadingWorkshop) {
    ReadingWorkshopScreen(
      articles = readingArticles,
      readArticleIds = readArticleIds,
      refillState = readingRefillState,
      snackbarHostState = snackbarHostState,
      onSelectArticle = { article -> activeReadingArticle = article },
      onStartRefillNow = { dashboardViewModel.triggerReadingRefillWaveNow() },
      onPauseRefill = { dashboardViewModel.pauseReadingRefill() },
      onResumeRefill = { dashboardViewModel.resumeReadingRefill() },
      onStartReadingPractice = {
        showReadingWorkshop = false
        examViewModel.startCustomExam(
          allQuestions = unsolvedQuestions,
          categories = setOf(YdsCategory.READING),
          questionCount = 8,
          feedbackMode = FeedbackMode.INSTANT,
          sourceFilter = QuestionSourceFilter.ALL,
          fallbackPool = allQuestions,
        )
      },
      onBack = { showReadingWorkshop = false },
    )
    return
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: selectedTabRoute

  LaunchedEffect(navBackStackEntry?.destination?.route) {
    navBackStackEntry?.destination?.route?.let { route ->
      selectedTabRoute = route
    }
  }

  LaunchedEffect(initialTabRoute) {
    if (!initialTabRoute.isNullOrBlank()) {
      selectedTabRoute = initialTabRoute
      navController.navigate(initialTabRoute) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
      onInitialTabConsumed()
    }
  }

  val summary = (dashboardState as? UiState.Success)?.data
  val dueVocabCount = summary?.dueVocabCount ?: 0
  val activeMistakeCount = summary?.activeMistakeCount ?: 0
  val customQuestionsCount = (customQuestionsState as? UiState.Success)?.data?.size ?: 0

  if (showSettingsSheet) {
    SettingsBottomSheet(
      totalQuestionCount = allQuestions.size,
      unsolvedQuestionCount = unsolvedQuestions.size,
      bundledQuestionCount = bundledCount,
      customQuestionCount = customQuestionsCount,
      solvedQuestionCount = solvedQuestionIds.size,
      backgroundGenState = backgroundGenState,
      importState = importState,
      userProfile = summary?.profile,
      themeMode = themeMode,
      onSelectThemeMode = onSelectThemeMode,
      onPauseBackgroundGen = { dashboardViewModel.pauseBackgroundGeneration() },
      onResumeBackgroundGen = { dashboardViewModel.startOrResumeBackgroundGeneration() },
      onImportPdfUri = { uri -> dashboardViewModel.importQuestionsFromPdfUri(uri) },
      onImportPdfUrl = { url -> dashboardViewModel.importQuestionsFromPdfUrl(url) },
      onCancelImport = { dashboardViewModel.cancelPdfImport() },
      onResetImportState = { dashboardViewModel.resetImportState() },
      onUpdateTargetScore = { dashboardViewModel.updateTargetScore(it) },
      onSignOut = { signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut) },
      onDismiss = { showSettingsSheet = false },
    )
  }

  val tabs = remember {
    listOf(
      NavTab(ROUTE_DASHBOARD, "Ana Sayfa", Icons.Filled.Home, Icons.Outlined.Home),
      NavTab(ROUTE_EXAMS, "Sınavlar", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
      NavTab(ROUTE_TOPICS, "Konular", Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
      NavTab(ROUTE_VOCAB, "Kelimeler", Icons.Filled.Style, Icons.Outlined.Style),
      NavTab(ROUTE_MISTAKES, "Yanlışlar", Icons.Filled.ErrorOutline, Icons.Outlined.ErrorOutline),
    )
  }

  fun navigateToTab(route: String) {
    selectedTabRoute = route
    if (currentRoute != route) {
      navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = "YDS Kampı",
              style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 24.sp,
                letterSpacing = (-0.3).sp,
              ),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
            )
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
          actions = {
            IconButton(
              onClick = { onSelectThemeMode(themeMode.toggled()) },
              modifier = Modifier.testTag("theme_toggle_button"),
            ) {
              Icon(
                imageVector = if (themeMode == AppThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (themeMode == AppThemeMode.DARK) "Açık temaya geç" else "Koyu temaya geç",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { showSettingsSheet = true },
              modifier = Modifier.testTag("settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Ayarlar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
        )
      },
      bottomBar = {
        if (!useRail) {
          AiryBottomNavigationBar(
            tabs = tabs,
            currentRoute = currentRoute,
            dueVocabCount = dueVocabCount,
            activeMistakeCount = activeMistakeCount,
            onSelectTab = { route -> navigateToTab(route) },
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight(),
          ) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              val badgeCount = when (tab.route) {
                ROUTE_VOCAB -> dueVocabCount
                ROUTE_MISTAKES -> activeMistakeCount
                else -> 0
              }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab.route) },
                icon = {
                  BadgedBox(
                    badge = {
                      if (badgeCount > 0) {
                        Badge { Text("$badgeCount") }
                      }
                    }
                  ) {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  }
                },
                label = { Text(tab.label) },
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = selectedTabRoute,
            modifier = Modifier
              .widthIn(max = 840.dp)
              .fillMaxSize(),
          ) {
            composable(ROUTE_DASHBOARD) {
              DashboardScreen(
                dashboardState = dashboardState,
                onStartPlacement20 = { daysLeft ->
                  examViewModel.startPlacement20Exam(unsolvedQuestions, daysLeft, fallbackPool = allQuestions)
                },
                onStartMock80 = {
                  examViewModel.startMock80Exam(unsolvedQuestions, 180, fallbackPool = allQuestions)
                },
                onStartFocusedPractice = { categories, count ->
                  examViewModel.startCustomExam(
                    allQuestions = unsolvedQuestions,
                    categories = categories,
                    questionCount = count,
                    feedbackMode = FeedbackMode.INSTANT,
                    sourceFilter = QuestionSourceFilter.ALL,
                    fallbackPool = allQuestions,
                  )
                },
                onOpenExamsTab = { navigateToTab(ROUTE_EXAMS) },
                onOpenTopicsTab = { navigateToTab(ROUTE_TOPICS) },
                onOpenReadingWorkshop = { showReadingWorkshop = true },
                onOpenVocabTab = { navigateToTab(ROUTE_VOCAB) },
                onLaunchDailyTask = { task ->
                  when (task.type) {
                    DailyTaskType.QUIZ -> {
                      examViewModel.startCustomExam(
                        allQuestions = unsolvedQuestions,
                        categories = task.recommendedCategories,
                        questionCount = task.targetCount,
                        feedbackMode = FeedbackMode.INSTANT,
                        sourceFilter = QuestionSourceFilter.ALL,
                        fallbackPool = allQuestions,
                      )
                    }
                    DailyTaskType.VOCAB -> navigateToTab(ROUTE_VOCAB)
                    DailyTaskType.MISTAKES_OR_READING -> {
                      val activeMistakes = (mistakesState as? UiState.Success)?.data?.filter { !it.resolved }.orEmpty()
                      if (activeMistakes.isNotEmpty()) {
                        navigateToTab(ROUTE_MISTAKES)
                      } else {
                        examViewModel.startCustomExam(
                          allQuestions = unsolvedQuestions,
                          categories = task.recommendedCategories,
                          questionCount = task.targetCount,
                          feedbackMode = FeedbackMode.INSTANT,
                          sourceFilter = QuestionSourceFilter.ALL,
                          fallbackPool = allQuestions,
                        )
                      }
                    }
                  }
                },
                onToggleDailyTask = { taskId, completed ->
                  dashboardViewModel.toggleDailyTask(taskId, completed)
                },
                onAddPlanToCalendar = { plan, hour, minute ->
                  val launched = CalendarIntegrationHelper.launchAddToCalendar(context, plan, hour, minute)
                  if (!launched) {
                    dashboardViewModel.showBanner("Cihazda takvim uygulaması bulunamadı; yerel hatırlatıcı aktif tutuluyor.")
                  }
                },
                onSaveStudyPlan = { targetScore, examMs, enabled, hour, minute ->
                  dashboardViewModel.updateStudyPlanSettings(targetScore, examMs, enabled, hour, minute)
                },
                onOpenStatistics = { showStatisticsScreen = true },
                onOpenWeeklyCharts = { showWeeklyChartsScreen = true },
              )
            }
            composable(ROUTE_EXAMS) {
              ExamHubScreen(
                unsolvedQuestions = unsolvedQuestions,
                onStartPlacement20 = {
                  examViewModel.startPlacement20Exam(unsolvedQuestions, summary?.dailyPlan?.daysUntilExam, fallbackPool = allQuestions)
                },
                onStartMock80 = { mins ->
                  examViewModel.startMock80Exam(unsolvedQuestions, mins, fallbackPool = allQuestions)
                },
                onStartCustomQuiz = { cats, count, fb, src ->
                  examViewModel.startCustomExam(unsolvedQuestions, cats, count, fb, src, fallbackPool = allQuestions)
                },
                onStartSubTopicQuiz = { subTopic, fb ->
                  examViewModel.startSubTopicQuiz(unsolvedQuestions, subTopic, fb, fallbackPool = allQuestions)
                },
              )
            }
            composable(ROUTE_TOPICS) {
              TopicsScreen(
                onSelectSubTopic = { mainTopic, subTopic ->
                  activeTopicDetail = mainTopic to subTopic
                },
              )
            }
            composable(ROUTE_VOCAB) {
              VocabScreen(
                vocabState = vocabState,
                userProfile = summary?.profile,
                onSetStatus = { card, status -> dashboardViewModel.setVocabStatus(card, status) },
                onSaveReminderSettings = { enabled, hour, minute, interval ->
                  dashboardViewModel.updateReminderSettings(enabled, hour, minute, interval)
                },
                onSendTestNotification = { dashboardViewModel.sendTestReminderNotification() },
                onStartWordHunt = { cards -> activeWordHuntCards = cards },
              )
            }
            composable(ROUTE_MISTAKES) {
              MistakesScreen(
                mistakesState = mistakesState,
                aiExplanations = mistakeExplanations,
                repairStates = mistakeRepairStates,
                onStartMistakesQuiz = { qs -> examViewModel.startMistakesQuiz(qs) },
                onExplainWithAi = { record -> dashboardViewModel.explainMistakeWithAi(record) },
                onRepairWithAi = { record, reason, note ->
                  dashboardViewModel.repairMistakeQuestion(record, reason, note)
                },
                onToggleResolved = { id, resolved -> dashboardViewModel.setMistakeResolved(id, resolved) },
                onDeleteMistake = { id -> dashboardViewModel.deleteMistake(id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AiryBottomNavigationBar(
  tabs: List<NavTab>,
  currentRoute: String,
  dueVocabCount: Int,
  activeMistakeCount: Int,
  onSelectTab: (String) -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val barShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

  Surface(
    shape = barShape,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 10.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val selected = currentRoute == tab.route
        val badgeCount = when (tab.route) {
          ROUTE_VOCAB -> dueVocabCount
          ROUTE_MISTAKES -> activeMistakeCount
          else -> 0
        }
        val activeColor = MaterialTheme.colorScheme.primary
        val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelectTab(tab.route) }
            .padding(vertical = 6.dp)
            .testTag("nav_tab_${tab.route}"),
        ) {
          // Crisp top accent indicator matching the reference aesthetic
          Box(
            modifier = Modifier
              .width(28.dp)
              .height(3.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(if (selected) activeColor else Color.Transparent),
          )
          Spacer(modifier = Modifier.height(6.dp))
          BadgedBox(
            badge = {
              if (badgeCount > 0) {
                Badge { Text("$badgeCount") }
              }
            },
          ) {
            Icon(
              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
              contentDescription = tab.label,
              tint = if (selected) activeColor else inactiveColor,
              modifier = Modifier.size(23.dp),
            )
          }
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

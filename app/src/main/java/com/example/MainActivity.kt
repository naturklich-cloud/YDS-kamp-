package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppPreferences
import com.example.data.AppThemeMode
import com.example.data.BundledContentRepository
import com.example.data.FirestoreUserRepository
import com.example.data.GeminiAiRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.notifications.StudyReminderReceiver
import com.example.service.PdfQuestionIngestionService
import com.example.ui.AuthScreen
import com.example.ui.MainAppScaffold
import com.example.ui.ROUTE_VOCAB
import com.example.ui.SplashLoadingScreen
import com.example.ui.theme.YdsKampiTheme
import com.example.viewmodel.ExamSessionViewModel
import com.example.viewmodel.MainDashboardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val pendingTabRoute = mutableStateOf<String?>(null)

  companion object {
    private var coldSplashCompleted = false
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
    )

    // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
    configureAppCheck(this, intent)
    StudyReminderReceiver.ensureChannel(this)
    extractNotificationRoute(intent)

    setContent {
      val appContext = applicationContext
      val themeScope = rememberCoroutineScope()
      val themeMode by remember(appContext) {
        AppPreferences.observeThemeMode(appContext)
      }.collectAsStateWithLifecycle(initialValue = AppThemeMode.LIGHT)

      val isDark = themeMode == AppThemeMode.DARK
      var appliedDarkBars by remember { mutableStateOf(false) }
      LaunchedEffect(isDark) {
        if (appliedDarkBars != isDark) {
          appliedDarkBars = isDark
          enableEdgeToEdge(
            statusBarStyle = if (isDark) {
              SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
              SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (isDark) {
              SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
              SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
          )
        }
      }

      var showSplash by remember { mutableStateOf(!coldSplashCompleted) }
      // Defer mounting heavy Firebase/ViewModel/Auth tree until after the first splash frames commit
      var mountMainContent by remember { mutableStateOf(coldSplashCompleted) }

      LaunchedEffect(showSplash) {
        if (showSplash) {
          withFrameNanos {}
          withFrameNanos {}
          delay(220L)
          mountMainContent = true
          delay(2_100L)
          coldSplashCompleted = true
          showSplash = false
        } else {
          mountMainContent = true
        }
      }

      YdsKampiTheme(darkTheme = isDark) {
        Box(modifier = Modifier.fillMaxSize()) {
          if (mountMainContent) {
            YdsKampiRoot(
              themeMode = themeMode,
              allowAutoSignIn = !showSplash,
              onSelectThemeMode = { nextMode ->
                themeScope.launch {
                  AppPreferences.setThemeMode(appContext, nextMode)
                }
              },
              initialTabRoute = pendingTabRoute.value,
              onInitialTabConsumed = { pendingTabRoute.value = null },
            )
          }

          AnimatedVisibility(
            visible = showSplash,
            modifier = Modifier
              .fillMaxSize()
              .zIndex(10f),
            exit = fadeOut(
              animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            ) + scaleOut(
              targetScale = 1.07f,
              animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            ),
          ) {
            SplashLoadingScreen()
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractNotificationRoute(intent)
  }

  private fun extractNotificationRoute(intent: Intent?) {
    if (intent?.getStringExtra(StudyReminderReceiver.EXTRA_OPEN_TAB) == "vocab") {
      pendingTabRoute.value = ROUTE_VOCAB
    }
  }
}

@Composable
private fun YdsKampiRoot(
  themeMode: AppThemeMode,
  allowAutoSignIn: Boolean,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  initialTabRoute: String?,
  onInitialTabConsumed: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val auth = remember { Firebase.auth }
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  var autoSignInAttempted by remember { mutableStateOf(false) }
  LaunchedEffect(allowAutoSignIn) {
    if (allowAutoSignIn && !autoSignInAttempted) {
      autoSignInAttempted = true
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {},
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    val uid = user.uid
    val displayName = user.displayName
    val sharedBundledRepo = remember(context.applicationContext) {
      BundledContentRepository(context.applicationContext)
    }
    val sharedAiRepo = remember { GeminiAiRepository() }
    val sharedUserRepo = remember(context.applicationContext) {
      val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
      FirestoreUserRepository(FirebaseFirestore.getInstance(databaseId))
    }

    key(uid) {
      val dashboardViewModel: MainDashboardViewModel = viewModel(
        key = "dashboard_$uid",
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            MainDashboardViewModel(
              appContext = app,
              currentUserId = uid,
              displayName = displayName,
              bundledRepo = sharedBundledRepo,
              userRepo = sharedUserRepo,
              aiRepo = sharedAiRepo,
              pdfIngestionService = PdfQuestionIngestionService(
                appContext = app,
                aiRepo = sharedAiRepo,
                userRepo = sharedUserRepo,
              ),
            )
          }
        },
      )

      val examViewModel: ExamSessionViewModel = viewModel(
        key = "exam_$uid",
        factory = viewModelFactory {
          initializer {
            ExamSessionViewModel(
              currentUserId = uid,
              bundledRepo = sharedBundledRepo,
              userRepo = sharedUserRepo,
              aiRepo = sharedAiRepo,
            )
          }
        },
      )

      MainAppScaffold(
        dashboardViewModel = dashboardViewModel,
        examViewModel = examViewModel,
        themeMode = themeMode,
        onSelectThemeMode = onSelectThemeMode,
        initialTabRoute = initialTabRoute,
        onInitialTabConsumed = onInitialTabConsumed,
        onSignedOut = {
          // Firebase authStateFlow automatically emits null and routes to AuthScreen
        },
      )
    }
  }
}

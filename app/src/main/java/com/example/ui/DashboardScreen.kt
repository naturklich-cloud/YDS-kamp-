package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyStudyPlan
import com.example.model.DailyStudyTask
import com.example.model.UiState
import com.example.model.YdsCategory
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.pastelIndigoBg
import com.example.ui.theme.pastelIndigoIcon
import com.example.ui.theme.pastelLavenderBg
import com.example.ui.theme.pastelLavenderIcon
import com.example.ui.theme.pastelMintBg
import com.example.ui.theme.pastelMintIcon
import com.example.ui.theme.pastelPeachBg
import com.example.ui.theme.pastelPeachIcon
import com.example.ui.theme.pastelRoseBg
import com.example.ui.theme.pastelRoseIcon
import com.example.ui.theme.pastelSkyBg
import com.example.ui.theme.pastelSkyIcon
import com.example.viewmodel.DashboardSummary
import java.util.Locale

@Composable
fun DashboardScreen(
  dashboardState: UiState<DashboardSummary>,
  onStartPlacement20: (Int?) -> Unit,
  onStartMock80: () -> Unit,
  onStartFocusedPractice: (Set<YdsCategory>, Int) -> Unit,
  onOpenExamsTab: () -> Unit,
  onOpenTopicsTab: () -> Unit,
  onOpenReadingWorkshop: () -> Unit,
  onOpenVocabTab: () -> Unit,
  onLaunchDailyTask: (DailyStudyTask) -> Unit,
  onToggleDailyTask: (String, Boolean) -> Unit,
  onAddPlanToCalendar: (DailyStudyPlan, Int, Int) -> Unit,
  onSaveStudyPlan: (Long, Long?, Boolean, Int, Int) -> Unit,
  onOpenStatistics: () -> Unit,
  onOpenWeeklyCharts: () -> Unit,
) {
  var showFullPlanSheet by remember { mutableStateOf(false) }
  var showPlanSettingsDialog by remember { mutableStateOf(false) }

  when (dashboardState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    is UiState.Error -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = dashboardState.message,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }

    is UiState.Success -> {
      val summary = dashboardState.data
      val plan = summary.dailyPlan

      if (showFullPlanSheet) {
        DailyPlanModalSheet(
          summary = summary,
          onToggleTask = onToggleDailyTask,
          onLaunchTask = onLaunchDailyTask,
          onAddToCalendar = {
            onAddPlanToCalendar(
              plan,
              summary.profile.dailyPlanHour.toInt(),
              summary.profile.dailyPlanMinute.toInt(),
            )
          },
          onEditPlan = {
            showFullPlanSheet = false
            showPlanSettingsDialog = true
          },
          onStartPlacement20 = { onStartPlacement20(plan.daysUntilExam) },
          onOpenStatistics = onOpenStatistics,
          onDismiss = { showFullPlanSheet = false },
        )
      }

      if (showPlanSettingsDialog) {
        DailyPlanSettingsDialog(
          initialTargetScore = summary.profile.targetScore.toInt(),
          initialExamDateEpochMs = summary.profile.examDateEpochMs,
          initialEnabled = summary.profile.dailyPlanEnabled,
          initialHour = summary.profile.dailyPlanHour.toInt(),
          initialMinute = summary.profile.dailyPlanMinute.toInt(),
          onDismiss = { showPlanSettingsDialog = false },
          onSave = { target, examMs, enabled, hour, minute ->
            showPlanSettingsDialog = false
            onSaveStudyPlan(target.toLong(), examMs, enabled, hour, minute)
          },
        )
      }

      // Compute the smartest single "Continue where you left off" action
      val nextPendingTask = plan.tasks.firstOrNull { !it.isCompleted }
      val needsPlacement = summary.profile.lastPlacementScore == null && summary.totalExamsCompleted == 0

      Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          // 1) CALM CENTERED DAILY SUMMARY HERO CARD
          item {
            DailySummaryHeroCard(
              summary = summary,
              onOpenFullPlan = { showFullPlanSheet = true },
            )
          }

          // 2) "KALDIĞIN YERDEN DEVAM ET" QUICK RESUME SECTION
          item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              SectionHeading(text = "Kaldığın yerden devam et")
              ContinueStudyCard(
                eyebrow = when {
                  needsPlacement -> "Seviye Tespiti"
                  nextPendingTask != null -> "Bugünkü Görev"
                  else -> "Deneme Sınavı"
                },
                title = when {
                  needsPlacement -> "20 Soruluk Mini Sınav"
                  nextPendingTask != null -> nextPendingTask.title
                  else -> "Tam YDS Denemesi"
                },
                meta = when {
                  needsPlacement -> "20 soru · 45 dk · Seviyeni belirle"
                  nextPendingTask != null -> "${nextPendingTask.targetCount} öğe · ~${nextPendingTask.estimatedMinutes} dk"
                  else -> "80 soru · 180 dk · Gerçek sınav"
                },
                ctaLabel = if (needsPlacement) "Başla" else "Devam et",
                onClick = {
                  when {
                    needsPlacement -> onStartPlacement20(plan.daysUntilExam)
                    nextPendingTask != null -> onLaunchDailyTask(nextPendingTask)
                    else -> onStartMock80()
                  }
                },
              )
            }
          }

          // 3) "ÇALIŞMA MODÜLLERİ" PASTEL ICON-LED STACK
          item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              SectionHeading(text = "Çalışma Modülleri")

              StudyModuleCard(
                title = "Deneme Sınavları",
                subtitle = "Seviye Tespiti & 80 Soru YDS",
                icon = Icons.Filled.Timer,
                tileBackground = pastelPeachBg(),
                tileTint = pastelPeachIcon(),
                testTag = "module_exams_card",
                onClick = onOpenExamsTab,
              )

              StudyModuleCard(
                title = "Konu Anlatımları",
                subtitle = "Ana Konular, Soru Tipleri & Taktikler",
                icon = Icons.Filled.AutoStories,
                tileBackground = pastelRoseBg(),
                tileTint = pastelRoseIcon(),
                testTag = "module_topics_card",
                onClick = onOpenTopicsTab,
              )

              StudyModuleCard(
                title = "Gramer Hazinesi",
                subtitle = "Dil Bilgisi & Cloze Pratiği",
                icon = Icons.Filled.LibraryBooks,
                tileBackground = pastelLavenderBg(),
                tileTint = pastelLavenderIcon(),
                testTag = "module_grammar_card",
                onClick = {
                  onStartFocusedPractice(
                    setOf(YdsCategory.GRAMMAR, YdsCategory.CLOZE_TEST),
                    10,
                  )
                },
              )

              StudyModuleCard(
                title = "Okuma Atölyesi",
                subtitle = "Seviyeli Akademik Metinler · Cümle & Kelime Analizi",
                icon = Icons.Filled.MenuBook,
                tileBackground = pastelMintBg(),
                tileTint = pastelMintIcon(),
                testTag = "module_reading_card",
                onClick = onOpenReadingWorkshop,
              )

              StudyModuleCard(
                title = "Kelime & Cümle Çalışması",
                subtitle = if (summary.dueVocabCount > 0) {
                  "${summary.dueVocabCount} tekrar kartı · Kelime Avı"
                } else {
                  "Akademik Kartlar & Kelime Avı"
                },
                icon = Icons.Outlined.EditNote,
                tileBackground = pastelSkyBg(),
                tileTint = pastelSkyIcon(),
                testTag = "module_vocab_card",
                onClick = onOpenVocabTab,
              )

              StudyModuleCard(
                title = "Haftalık Grafik & Analiz",
                subtitle = "%${summary.weeklyAnalytics.weeklyTaskCompletionRate} görev · 7 günlük trend",
                icon = Icons.Filled.Insights,
                tileBackground = pastelIndigoBg(),
                tileTint = pastelIndigoIcon(),
                testTag = "home_open_weekly_charts_button",
                onClick = onOpenWeeklyCharts,
              )
            }
          }
        }

        // Warm circular floating roadmap/statistics shortcut badge (bottom-right)
        FloatingRoadmapBadge(
          onClick = onOpenStatistics,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 18.dp, bottom = 14.dp),
        )
      }
    }
  }
}

@Composable
private fun SectionHeading(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleLarge.copy(
      fontSize = 20.sp,
      letterSpacing = (-0.2).sp,
    ),
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onBackground,
    modifier = Modifier.padding(horizontal = 2.dp),
  )
}

@Composable
private fun DailySummaryHeroCard(
  summary: DashboardSummary,
  onOpenFullPlan: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val plan = summary.dailyPlan
  val allCompleted = plan.tasks.isNotEmpty() && plan.completedTaskCount == plan.tasks.size
  val remainingCount = (plan.tasks.size - plan.completedTaskCount).coerceAtLeast(0)
  val daysLeft = plan.daysUntilExam
  val formattedScore = if (summary.totalExamsCompleted > 0 || summary.profile.lastPlacementScore != null) {
    String.format(Locale.US, "%.0f", summary.estimatedYdsScore)
  } else {
    "--"
  }

  val cardBackgroundBrush = if (isDark) {
    Brush.verticalGradient(
      colors = listOf(Color(0xFF1F2B44), Color(0xFF1A2338)),
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(Color(0xFFFFFFFF), Color(0xFFFBFAFF)),
    )
  }

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 3.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("home_daily_summary_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(cardBackgroundBrush)
        .padding(horizontal = 22.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Soft pastel mint centered status badge
      Surface(
        color = pastelMintBg(),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.size(54.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (allCompleted) Icons.Filled.CheckCircle else Icons.Filled.Eco,
            contentDescription = null,
            tint = pastelMintIcon(),
            modifier = Modifier.size(28.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = when {
          allCompleted -> "Bugünün hedefleri tamam"
          plan.completedTaskCount > 0 -> "$remainingCount görev kaldı"
          else -> "Bugün ${plan.tasks.size} görevin var"
        },
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = when {
          daysLeft != null && daysLeft > 0 -> "Sınava $daysLeft gün · ~${plan.totalEstimatedMinutes} dk"
          else -> "~${plan.totalEstimatedMinutes} dk günlük tempo"
        },
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Subtle compact micro-pills row (Score · Goal · Tasks)
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactHeroPill(label = "Puan $formattedScore")
        CompactHeroPill(label = "Hedef ${summary.profile.targetScore}")
        CompactHeroPill(label = "${plan.completedTaskCount}/${plan.tasks.size} Görev")
      }

      Spacer(modifier = Modifier.height(16.dp))

      OutlinedButton(
        onClick = onOpenFullPlan,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("home_view_full_plan_button"),
      ) {
        Text(
          text = "Tüm planı gör",
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun CompactHeroPill(label: String) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    shape = RoundedCornerShape(999.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
private fun ContinueStudyCard(
  eyebrow: String,
  title: String,
  meta: String,
  ctaLabel: String,
  onClick: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .clickable(onClick = onClick)
      .testTag("home_continue_card"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 92.dp)
        .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = pastelPeachBg(),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(54.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Timer,
            contentDescription = null,
            tint = pastelPeachIcon(),
            modifier = Modifier.size(27.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = eyebrow,
          style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = meta,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 4.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = ctaLabel,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
        Text(
          text = ctaLabel,
          style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun StudyModuleCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tileBackground: Color,
  tileTint: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 1.5.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 82.dp)
        .padding(horizontal = 16.dp, vertical = 15.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = tileBackground,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(52.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tileTint,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(15.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "$title aç",
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(24.dp),
      )
    }
  }
}

@Composable
private fun FloatingRoadmapBadge(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .size(56.dp)
      .shadow(elevation = 8.dp, shape = CircleShape)
      .clip(CircleShape)
      .background(
        Brush.linearGradient(
          colors = listOf(Color(0xFFFFA726), Color(0xFFF97316)),
        ),
      )
      .clickable(onClick = onClick)
      .testTag("home_open_statistics_card"),
  ) {
    Icon(
      imageVector = Icons.Filled.Route,
      contentDescription = "İstatistikler ve test geçmişini aç",
      tint = Color.White,
      modifier = Modifier.size(28.dp),
    )
  }
}

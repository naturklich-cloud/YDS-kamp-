package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExamAttempt
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.pastelIndigoBg
import com.example.ui.theme.pastelIndigoIcon
import com.example.ui.theme.pastelLavenderBg
import com.example.ui.theme.pastelLavenderIcon
import com.example.ui.theme.pastelMintBg
import com.example.ui.theme.pastelMintIcon
import com.example.ui.theme.pastelPeachBg
import com.example.ui.theme.pastelPeachIcon
import com.example.ui.theme.pastelSkyBg
import com.example.ui.theme.pastelSkyIcon
import com.example.viewmodel.CategoryAccuracy
import com.example.viewmodel.DashboardSummary
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsHistoryScreen(
  summary: DashboardSummary,
  snackbarHostState: SnackbarHostState? = null,
  onTogglePinAttempt: (String, Boolean) -> Unit,
  onDeleteAttempt: (String) -> Unit,
  onDeleteArchivedAttempts: (List<String>) -> Unit,
  onOpenWeeklyCharts: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  // 0 = Active (Last 5 + Pinned), 1 = Archive
  var selectedTab by remember { mutableIntStateOf(0) }
  var categoriesExpanded by remember { mutableStateOf(false) }
  var attemptPendingDelete by remember { mutableStateOf<ExamAttempt?>(null) }
  var showClearArchiveDialog by remember { mutableStateOf(false) }

  val pendingDelete = attemptPendingDelete
  if (pendingDelete != null) {
    AlertDialog(
      onDismissRequest = { attemptPendingDelete = null },
      title = { Text("Test Kaydını Sil") },
      text = {
        Text("\"${pendingDelete.title}\" sonucunu kalıcı olarak silmek istiyor musun?")
      },
      confirmButton = {
        Button(
          onClick = {
            val id = pendingDelete.id
            attemptPendingDelete = null
            if (id.isNotBlank()) onDeleteAttempt(id)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_attempt_button"),
        ) {
          Text("Sil")
        }
      },
      dismissButton = {
        TextButton(onClick = { attemptPendingDelete = null }) {
          Text("İptal")
        }
      },
    )
  }

  if (showClearArchiveDialog) {
    AlertDialog(
      onDismissRequest = { showClearArchiveDialog = false },
      title = { Text("Arşivi Temizle") },
      text = {
        Text("Arşivdeki ${summary.archivedAttempts.size} eski test kaydı kalıcı olarak silinsin mi?")
      },
      confirmButton = {
        Button(
          onClick = {
            val ids = summary.archivedAttempts.mapNotNull { it.id.takeIf(String::isNotBlank) }
            showClearArchiveDialog = false
            onDeleteArchivedAttempts(ids)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_clear_archive_button"),
        ) {
          Text("Tümünü Sil")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearArchiveDialog = false }) {
          Text("İptal")
        }
      },
    )
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = {
      if (snackbarHostState != null) {
        SnackbarHost(snackbarHostState)
      }
    },
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "İstatistikler & Arşiv",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("stats_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Geri dön",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1) WEEKLY VISUAL CHARTS SHORTCUT CARD
      item {
        WeeklyChartBannerCard(
          completionPercent = summary.weeklyAnalytics.weeklyTaskCompletionRate,
          activeDays = summary.weeklyAnalytics.activeDaysCount,
          onClick = onOpenWeeklyCharts,
        )
      }

      // 2) COMPACT 2x2 PASTEL ICON KPI GRID
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PastelKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.LocalFireDepartment,
              value = "${summary.profile.dailyStreak} gün",
              label = "Seri",
              tileBg = pastelPeachBg(),
              tileTint = pastelPeachIcon(),
            )
            PastelKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.School,
              value = "${summary.totalQuestionsSolved}",
              label = "Soru",
              tileBg = pastelIndigoBg(),
              tileTint = pastelIndigoIcon(),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PastelKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.BookmarkAdded,
              value = "${summary.learnedVocabCount}/${summary.totalVocabCount}",
              label = "Kelime",
              tileBg = pastelSkyBg(),
              tileTint = pastelSkyIcon(),
            )
            PastelKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.Verified,
              value = "%${summary.overallAccuracyPercent}",
              label = "Doğruluk",
              tileBg = pastelMintBg(),
              tileTint = pastelMintIcon(),
            )
          }
        }
      }

      // 3) SEGMENTED ACTIVE (LAST 5 + PINNED) vs ARCHIVE SWITCHER
      item {
        HistoryArchiveSegmentedBar(
          selectedTab = selectedTab,
          activeCount = summary.recentAttempts.size,
          archivedCount = summary.archivedAttempts.size,
          onSelectTab = { selectedTab = it },
        )
      }

      if (selectedTab == 0) {
        if (summary.recentAttempts.isEmpty()) {
          item {
            CompactEmptyStateCard(
              icon = Icons.Filled.School,
              tileBg = pastelIndigoBg(),
              tileTint = pastelIndigoIcon(),
              title = "Henüz test sonucu yok",
              subtitle = "Tamamladığın son 5 test burada görünür.",
            )
          }
        } else {
          items(
            items = summary.recentAttempts,
            key = { "active_${it.id.ifBlank { it.title + it.durationSeconds }}" },
          ) { attempt ->
            ActiveAttemptCard(
              attempt = attempt,
              onUnpin = if (attempt.pinnedToActive && attempt.id.isNotBlank()) {
                { onTogglePinAttempt(attempt.id, false) }
              } else {
                null
              },
              onDelete = { attemptPendingDelete = attempt },
            )
          }
        }
      } else {
        if (summary.archivedAttempts.isEmpty()) {
          item {
            CompactEmptyStateCard(
              icon = Icons.Filled.History,
              tileBg = pastelLavenderBg(),
              tileTint = pastelLavenderIcon(),
              title = "Arşiv boş",
              subtitle = "5. testten eski sonuçlar otomatik burada saklanır.",
            )
          }
        } else {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${summary.archivedAttempts.size} arşivli test",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(
                onClick = { showClearArchiveDialog = true },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("clear_archive_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.DeleteSweep,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Tüm Arşivi Sil",
                  color = MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }

          items(
            items = summary.archivedAttempts,
            key = { "archived_${it.id.ifBlank { it.title + it.durationSeconds }}" },
          ) { attempt ->
            ArchivedAttemptCard(
              attempt = attempt,
              onRecallToActive = {
                if (attempt.id.isNotBlank()) {
                  onTogglePinAttempt(attempt.id, true)
                }
              },
              onDelete = { attemptPendingDelete = attempt },
            )
          }
        }
      }

      // 4) COLLAPSIBLE 10-CATEGORY BREAKDOWN (KEEPS PAGE LIGHT & VISUAL)
      item {
        CollapsibleCategoryBreakdownCard(
          accuracies = summary.categoryAccuracies,
          expanded = categoriesExpanded,
          onToggleExpand = { categoriesExpanded = !categoriesExpanded },
        )
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
  }
}

@Composable
private fun WeeklyChartBannerCard(
  completionPercent: Int,
  activeDays: Int,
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
      .testTag("stats_open_weekly_charts_button"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = pastelIndigoBg(),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Insights,
            contentDescription = null,
            tint = pastelIndigoIcon(),
            modifier = Modifier.size(24.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Haftalık Grafik Raporu",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "%$completionPercent görev · $activeDays/7 aktif gün",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "Haftalık grafikleri aç",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(24.dp),
      )
    }
  }
}

@Composable
private fun PastelKpiCard(
  modifier: Modifier = Modifier,
  icon: ImageVector,
  value: String,
  label: String,
  tileBg: Color,
  tileTint: Color,
) {
  val isDark = LocalIsDarkTheme.current
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 1.dp,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = tileBg,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tileTint,
            modifier = Modifier.size(21.dp),
          )
        }
      }
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun HistoryArchiveSegmentedBar(
  selectedTab: Int,
  activeCount: Int,
  archivedCount: Int,
  onSelectTab: (Int) -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      SegmentedTabPill(
        modifier = Modifier
          .weight(1f)
          .testTag("stats_tab_active"),
        selected = selectedTab == 0,
        label = "Son 5 ($activeCount)",
        onClick = { onSelectTab(0) },
      )
      SegmentedTabPill(
        modifier = Modifier
          .weight(1f)
          .testTag("open_archive_sheet_button"),
        selected = selectedTab == 1,
        label = "Arşiv ($archivedCount)",
        onClick = { onSelectTab(1) },
      )
    }
  }
}

@Composable
private fun SegmentedTabPill(
  modifier: Modifier = Modifier,
  selected: Boolean,
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
    shape = RoundedCornerShape(14.dp),
    shadowElevation = if (selected) 1.5.dp else 0.dp,
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ActiveAttemptCard(
  attempt: ExamAttempt,
  onUnpin: (() -> Unit)?,
  onDelete: () -> Unit,
) {
  val dateStr = attempt.createdAt?.toDate()?.let {
    SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr")).format(it)
  } ?: "Yeni"

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = 1.dp,
      color = if (attempt.pinnedToActive) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
      } else {
        cardBorderColor()
      },
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = if (attempt.pinnedToActive) pastelLavenderBg() else pastelIndigoBg(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(46.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = String.format(Locale.US, "%.0f", attempt.score),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (attempt.pinnedToActive) pastelLavenderIcon() else pastelIndigoIcon(),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = attempt.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (attempt.pinnedToActive) {
            Surface(
              color = pastelLavenderBg(),
              shape = RoundedCornerShape(8.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.PushPin,
                  contentDescription = null,
                  tint = pastelLavenderIcon(),
                  modifier = Modifier.size(11.dp),
                )
                Text(
                  text = "Sabit",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                  fontWeight = FontWeight.Bold,
                  color = pastelLavenderIcon(),
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "$dateStr · ${attempt.correctCount}D ${attempt.wrongCount}Y ${attempt.blankCount}B",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (onUnpin != null) {
        IconButton(
          onClick = onUnpin,
          modifier = Modifier.testTag("unpin_attempt_${attempt.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Archive,
            contentDescription = "Tekrar arşive gönder",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      IconButton(
        onClick = onDelete,
        enabled = attempt.id.isNotBlank(),
        modifier = Modifier.testTag("delete_attempt_${attempt.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Test kaydını sil",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ArchivedAttemptCard(
  attempt: ExamAttempt,
  onRecallToActive: () -> Unit,
  onDelete: () -> Unit,
) {
  val dateStr = attempt.createdAt?.toDate()?.let {
    SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("tr")).format(it)
  } ?: "Eski"

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = pastelLavenderBg(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = String.format(Locale.US, "%.0f", attempt.score),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = pastelLavenderIcon(),
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = attempt.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "$dateStr · ${attempt.correctCount}D ${attempt.wrongCount}Y ${attempt.blankCount}B",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = onRecallToActive,
          enabled = attempt.id.isNotBlank(),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("recall_attempt_${attempt.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Restore,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Geri Çağır & Sabitle",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
            fontWeight = FontWeight.SemiBold,
          )
        }

        IconButton(
          onClick = onDelete,
          enabled = attempt.id.isNotBlank(),
          modifier = Modifier
            .size(48.dp)
            .testTag("delete_attempt_${attempt.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Arşiv kaydını sil",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun CompactEmptyStateCard(
  icon: ImageVector,
  tileBg: Color,
  tileTint: Color,
  title: String,
  subtitle: String,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = tileBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tileTint,
            modifier = Modifier.size(24.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun CollapsibleCategoryBreakdownCard(
  accuracies: List<CategoryAccuracy>,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
) {
  val solvedCount = accuracies.count { it.total > 0 }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onToggleExpand),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "10 YDS Alanı Analizi",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "$solvedCount/10 alanda veri var",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = if (expanded) "Alan analizini daralt" else "Alan analizini genişlet",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier.padding(top = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          accuracies.forEach { item ->
            val progress = if (item.total > 0) item.correct.toFloat() / item.total.toFloat() else 0f
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = item.category.shortTitle,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (item.total > 0) "%${item.percent} (${item.correct}/${item.total})" else "--",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp)),
                color = if (item.percent >= 70) correctContentColor() else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

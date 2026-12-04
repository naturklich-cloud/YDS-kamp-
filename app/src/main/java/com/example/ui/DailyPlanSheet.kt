package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyStudyPlan
import com.example.model.DailyStudyTask
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.pastelIndigoBg
import com.example.ui.theme.pastelIndigoIcon
import com.example.ui.theme.pastelPeachBg
import com.example.ui.theme.pastelPeachIcon
import com.example.viewmodel.DashboardSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyPlanModalSheet(
  summary: DashboardSummary,
  onToggleTask: (String, Boolean) -> Unit,
  onLaunchTask: (DailyStudyTask) -> Unit,
  onAddToCalendar: () -> Unit,
  onEditPlan: () -> Unit,
  onStartPlacement20: () -> Unit,
  onOpenStatistics: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val plan = summary.dailyPlan
  val hh = summary.profile.dailyPlanHour.toInt().toString().padStart(2, '0')
  val mm = summary.profile.dailyPlanMinute.toInt().toString().padStart(2, '0')
  val daysLeft = plan.daysUntilExam

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Bugünün Çalışma Planı",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${plan.intensity.labelTr} · ~${plan.totalEstimatedMinutes} dk · " +
              if (summary.profile.dailyPlanEnabled) "Hatırlatıcı $hh:$mm" else "Hatırlatıcı kapalı",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          color = if (plan.completedTaskCount == plan.tasks.size) {
            correctContainerColor()
          } else {
            MaterialTheme.colorScheme.primaryContainer
          },
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "${plan.completedTaskCount}/${plan.tasks.size}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (plan.completedTaskCount == plan.tasks.size) {
              correctContentColor()
            } else {
              MaterialTheme.colorScheme.onPrimaryContainer
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      // Target & Exam Countdown pill strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = pastelIndigoBg(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .clickable(onClick = onEditPlan)
            .testTag("home_edit_target_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Tune,
              contentDescription = null,
              tint = pastelIndigoIcon(),
              modifier = Modifier.size(18.dp),
            )
            Column {
              Text(
                text = "Hedef Puan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${summary.profile.targetScore} Puan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Surface(
          color = pastelPeachBg(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .clickable(onClick = onEditPlan)
            .testTag("home_exam_countdown_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Event,
              contentDescription = null,
              tint = pastelPeachIcon(),
              modifier = Modifier.size(18.dp),
            )
            Column {
              Text(
                text = "Sınav Takvimi",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = when {
                  daysLeft == null -> "Tarih Seç"
                  daysLeft == 0 -> "Sınav Günü!"
                  else -> "$daysLeft Gün Kaldı"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      LinearProgressIndicator(
        progress = { plan.progressFraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(999.dp)),
        color = if (plan.completedTaskCount == plan.tasks.size) {
          correctContentColor()
        } else {
          MaterialTheme.colorScheme.primary
        },
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        plan.tasks.forEach { task ->
          DailyTaskRowItem(
            task = task,
            onToggle = { checked -> onToggleTask(task.id, checked) },
            onLaunch = {
              onDismiss()
              onLaunchTask(task)
            },
          )
        }
      }

      HorizontalDivider(color = cardBorderColor())

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FilledTonalButton(
          onClick = onAddToCalendar,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("home_add_to_calendar_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Takvime Ekle",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
        }

        OutlinedButton(
          onClick = onEditPlan,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("home_edit_plan_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Tune,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Planı Düzenle",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            onDismiss()
            onStartPlacement20()
          },
          border = BorderStroke(1.dp, cardBorderColor()),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("home_start_placement20_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Speed,
            contentDescription = null,
            tint = pastelPeachIcon(),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Seviye Tespiti",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onOpenStatistics()
          },
          border = BorderStroke(1.dp, cardBorderColor()),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("plan_sheet_open_stats_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.BarChart,
            contentDescription = null,
            tint = pastelIndigoIcon(),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Test Geçmişi",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun DailyTaskRowItem(
  task: DailyStudyTask,
  onToggle: (Boolean) -> Unit,
  onLaunch: () -> Unit,
) {
  val containerColor = if (task.isCompleted) {
    correctContainerColor().copy(alpha = 0.42f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
  }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 6.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Checkbox(
        checked = task.isCompleted,
        onCheckedChange = { checked ->
          if (!task.isAutoCompleted) {
            onToggle(checked)
          }
        },
        modifier = Modifier.testTag("daily_task_checkbox_${task.id}"),
      )

      Column(
        modifier = Modifier
          .weight(1f)
          .padding(end = 8.dp),
      ) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
          fontWeight = FontWeight.SemiBold,
          textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
          color = if (task.isCompleted) {
            MaterialTheme.colorScheme.onSurfaceVariant
          } else {
            MaterialTheme.colorScheme.onSurface
          },
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = if (task.isAutoCompleted) "Bugünkü hedefin otomatik tamamlandı" else task.subtitle,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
          color = if (task.isAutoCompleted) correctContentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (task.isCompleted) {
        Icon(
          imageVector = Icons.Filled.CheckCircle,
          contentDescription = "Tamamlandı",
          tint = correctContentColor(),
          modifier = Modifier.size(26.dp),
        )
      } else {
        FilledTonalButton(
          onClick = onLaunch,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("daily_task_start_${task.id}"),
        ) {
          Text(
            text = "Başlat",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyPlanSettingsDialog(
  initialTargetScore: Int,
  initialExamDateEpochMs: Long?,
  initialEnabled: Boolean,
  initialHour: Int,
  initialMinute: Int,
  onDismiss: () -> Unit,
  onSave: (targetScore: Int, examDateEpochMs: Long?, enabled: Boolean, hour: Int, minute: Int) -> Unit,
) {
  var targetSlider by remember { mutableFloatStateOf(initialTargetScore.toFloat().coerceIn(50f, 100f)) }
  var selectedExamMs by remember { mutableStateOf(initialExamDateEpochMs) }
  var reminderEnabled by remember { mutableStateOf(initialEnabled) }
  var selectedHour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
  var selectedMinute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }
  var showDatePicker by remember { mutableStateOf(false) }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { /* Scheduled either way; permission enables OS display on API 33+ */ },
  )

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = selectedExamMs ?: (System.currentTimeMillis() + 60L * 86_400_000L),
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            selectedExamMs = datePickerState.selectedDateMillis
            showDatePicker = false
          }
        ) {
          Text("Seç")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("İptal")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  val formattedDate = selectedExamMs?.let {
    SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("tr")).format(Date(it))
  } ?: "Belirlenmedi"

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "Günlük Çalışma Planı",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Hedef YDS Puanı: ${targetSlider.roundToInt()}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        Slider(
          value = targetSlider,
          onValueChange = { targetSlider = it },
          valueRange = 50f..100f,
          steps = 9,
          modifier = Modifier.testTag("plan_target_score_slider"),
        )

        HorizontalDivider()

        Text(
          text = "Hedef Sınav Tarihi: $formattedDate",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(30 to "1 Ay", 60 to "2 Ay", 90 to "3 Ay").forEach { (days, label) ->
            FilterChip(
              selected = false,
              onClick = { selectedExamMs = System.currentTimeMillis() + days * 86_400_000L },
              label = { Text("+$label") },
            )
          }
          FilterChip(
            selected = selectedExamMs != null,
            onClick = { showDatePicker = true },
            leadingIcon = {
              Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text("Takvimden Seç") },
          )
        }

        HorizontalDivider()

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Günlük Görev Hatırlatıcısı",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Switch(
            checked = reminderEnabled,
            onCheckedChange = { enabled ->
              reminderEnabled = enabled
              if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            modifier = Modifier.testTag("plan_reminder_switch"),
          )
        }

        if (reminderEnabled) {
          Text(
            text = "Çalışma Saati",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(9 to 0, 12 to 30, 18 to 0, 19 to 30, 21 to 0).forEach { (h, m) ->
              val label = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
              FilterChip(
                selected = selectedHour == h && selectedMinute == m,
                onClick = {
                  selectedHour = h
                  selectedMinute = m
                },
                label = { Text(label) },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            targetSlider.roundToInt(),
            selectedExamMs,
            reminderEnabled,
            selectedHour,
            selectedMinute,
          )
        },
        modifier = Modifier.testTag("save_daily_plan_button"),
      ) {
        Text("Planı Kaydet")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Vazgeç")
      }
    },
  )
}

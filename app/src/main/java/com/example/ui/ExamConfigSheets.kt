package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FeedbackMode
import com.example.model.QuestionSourceFilter
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import kotlin.math.roundToInt

internal data class ExamOptionInfoContent(
  val title: String,
  val summaryBadge: String? = null,
  val description: String,
  val icon: ImageVector,
  val iconBg: Color,
  val iconTint: Color,
  val actionLabel: String? = null,
  val onAction: (() -> Unit)? = null,
)

@Composable
internal fun ExamInfoDialog(
  info: ExamOptionInfoContent,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(26.dp),
    icon = {
      Surface(
        color = info.iconBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.size(52.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = info.icon,
            contentDescription = null,
            tint = info.iconTint,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    },
    title = {
      Text(
        text = info.title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!info.summaryBadge.isNullOrBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = info.summaryBadge,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
        Text(
          text = info.description,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      val action = info.onAction
      val label = info.actionLabel
      if (action != null && !label.isNullOrBlank()) {
        Button(
          onClick = {
            onDismiss()
            action()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("exam_info_dialog_action_button"),
        ) {
          Text(label)
        }
      } else {
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("exam_info_dialog_close_button"),
        ) {
          Text("Tamam")
        }
      }
    },
    dismissButton = if (info.onAction != null && !info.actionLabel.isNullOrBlank()) {
      {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("exam_info_dialog_dismiss_button"),
        ) {
          Text("Kapat")
        }
      }
    } else {
      null
    },
  )
}

@Composable
internal fun InfoCircleButton(
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier
      .size(48.dp)
      .testTag(testTag),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      modifier = Modifier.size(34.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(19.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MockExamConfigSheet(
  initialDurationMinutes: Int,
  onStartMock80: (Int) -> Unit,
  onShowInfo: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedDuration by remember { mutableIntStateOf(initialDurationMinutes) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Deneme Sınavı",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        InfoCircleButton(
          contentDescription = "Deneme Sınavı açıklaması",
          testTag = "mock_sheet_info_button",
          onClick = onShowInfo,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Sınav Süresi",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          listOf(120, 150, 180).forEach { mins ->
            FilterChip(
              selected = selectedDuration == mins,
              onClick = { selectedDuration = mins },
              label = {
                Text(
                  text = if (mins == 180) "180 dk (Standart)" else "$mins dk",
                  style = MaterialTheme.typography.labelLarge,
                )
              },
              modifier = Modifier.testTag("mock_duration_${mins}_chip"),
            )
          }
        }
      }

      Button(
        onClick = {
          onDismiss()
          onStartMock80(selectedDuration)
        },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("start_mock_80_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Sınavı Başlat ($selectedDuration dk)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CustomQuizConfigSheet(
  unsolvedQuestions: List<YdsQuestion>,
  onStartCustomQuiz: (Set<YdsCategory>, Int, FeedbackMode, QuestionSourceFilter) -> Unit,
  onShowMainInfo: () -> Unit,
  onShowSubInfo: (title: String, description: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedCategories by remember { mutableStateOf(setOf(YdsCategory.VOCAB, YdsCategory.GRAMMAR)) }
  var customCountSlider by remember { mutableFloatStateOf(20f) }
  var feedbackMode by remember { mutableStateOf(FeedbackMode.INSTANT) }
  var sourceFilter by remember { mutableStateOf(QuestionSourceFilter.ALL) }

  // Imported PDFs stay silently in the background pool — never exposed as a separate test type.
  val hasOsymQuestions = remember(unsolvedQuestions) { unsolvedQuestions.any { it.realOsym } }
  val activeSourceFilter = if (hasOsymQuestions) sourceFilter else QuestionSourceFilter.ALL
  val availableSourceFilters = remember(hasOsymQuestions) {
    if (hasOsymQuestions) {
      listOf(
        QuestionSourceFilter.ALL to "Tüm Havuz",
        QuestionSourceFilter.OSYM_ONLY to "ÖSYM Çıkmış",
      )
    } else {
      listOf(QuestionSourceFilter.ALL to "Tüm Havuz")
    }
  }

  val filteredBySource = remember(unsolvedQuestions, activeSourceFilter) {
    when (activeSourceFilter) {
      QuestionSourceFilter.OSYM_ONLY -> unsolvedQuestions.filter { it.realOsym }
      else -> unsolvedQuestions
    }
  }
  val countByCategory = remember(filteredBySource) {
    filteredBySource.groupingBy { it.category }.eachCount()
  }
  val inSelectedCount = remember(filteredBySource, selectedCategories) {
    filteredBySource.count { it.category in selectedCategories }
  }
  val allowAiTopUp = activeSourceFilter == QuestionSourceFilter.ALL
  val maxSelectable = 50
  val countValue = customCountSlider.roundToInt().coerceIn(5, maxSelectable)
  val effectiveQuestionCount = if (allowAiTopUp) countValue else countValue.coerceAtMost(inSelectedCount)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Özelleştirilebilir Test",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        InfoCircleButton(
          contentDescription = "Özelleştirilebilir Test açıklaması",
          testTag = "custom_sheet_info_button",
          onClick = onShowMainInfo,
        )
      }

      // Categories
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Kategoriler",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${selectedCategories.size} seçili",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          YdsCategory.entries.forEach { cat ->
            val isSelected = cat in selectedCategories
            val catCount = countByCategory[cat] ?: 0
            FilterChip(
              selected = isSelected,
              onClick = {
                selectedCategories = if (isSelected && selectedCategories.size > 1) {
                  selectedCategories - cat
                } else {
                  selectedCategories + cat
                }
              },
              leadingIcon = if (isSelected) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else {
                null
              },
              label = { Text("${cat.shortTitle} ($catCount)") },
            )
          }
        }
      }

      HorizontalDivider()

      // Question count
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Soru Sayısı: $countValue",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          InfoCircleButton(
            contentDescription = "Soru sayısı bilgisi",
            testTag = "custom_count_info_button",
            onClick = {
              val detail = when {
                inSelectedCount >= countValue ->
                  "Seçili kategorilerde $inSelectedCount adet çözülmemiş soru hazır."
                allowAiTopUp ->
                  "Havuzda $inSelectedCount çözülmemiş soru var. Eksik ${countValue - inSelectedCount} soru test başlangıcında otomatik olarak üretilip havuza eklenir."
                inSelectedCount > 0 ->
                  "ÖSYM Çıkmış filtresinde seçili alanlarda $inSelectedCount soru bulunuyor. Test $effectiveQuestionCount soruyla başlatılır."
                else ->
                  "Seçili filtrede henüz çözülmemiş soru yok. Tüm Havuz seçeneğini seçerek devam edebilirsiniz."
              }
              onShowSubInfo("Soru Sayısı", detail)
            },
          )
        }
        Slider(
          value = countValue.toFloat(),
          onValueChange = { customCountSlider = it },
          valueRange = 5f..maxSelectable.toFloat(),
          modifier = Modifier.testTag("custom_count_slider"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(10, 20, 30, 40, 50).forEach { preset ->
            FilterChip(
              selected = countValue == preset,
              onClick = { customCountSlider = preset.toFloat() },
              label = { Text("$preset") },
            )
          }
        }
      }

      // Feedback mode (clean label + info icon, no long subtitle underneath)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Geri Bildirim",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          InfoCircleButton(
            contentDescription = "Geri bildirim modu açıklaması",
            testTag = "feedback_mode_info_button",
            onClick = {
              onShowSubInfo(
                "Geri Bildirim Modu",
                "• Anında: Şıkkı işaretler işaretlemez doğru cevap ve açıklama gösterilir.\n\n• Test Sonu: Tüm soruları tamamladıktan sonra sonuç hesaplanır, bitirmeden önceki sorulara dönebilirsiniz.",
              )
            },
          )
        }
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          FeedbackMode.entries.forEachIndexed { idx, mode ->
            SegmentedButton(
              shape = SegmentedButtonDefaults.itemShape(idx, FeedbackMode.entries.size),
              selected = feedbackMode == mode,
              onClick = { feedbackMode = mode },
              modifier = Modifier.testTag("feedback_mode_${mode.name.lowercase()}"),
            ) {
              Text(
                text = if (mode == FeedbackMode.INSTANT) "Anında" else "Test Sonu",
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }

      // Source filter (shown only when ÖSYM-tagged questions exist; PDFs stay in background pool)
      if (hasOsymQuestions) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Soru Kaynağı",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            InfoCircleButton(
              contentDescription = "Soru kaynağı açıklaması",
              testTag = "source_filter_info_button",
              onClick = {
                onShowSubInfo(
                  "Soru Kaynağı",
                  "• Tüm Havuz: Yerleşik arşiv, içe aktardığınız PDF soruları ve yapay zeka ile üretilen tüm sorulardan dengeli seçim yapılır.\n\n• ÖSYM Çıkmış: Yalnızca ÖSYM sınav etiketi taşıyan sorulardan test oluşturulur.",
                )
              },
            )
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            availableSourceFilters.forEach { (filter, label) ->
              FilterChip(
                selected = activeSourceFilter == filter,
                onClick = { sourceFilter = filter },
                label = { Text(label) },
                modifier = Modifier.testTag("source_filter_${filter.name.lowercase()}"),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = {
          if (effectiveQuestionCount > 0) {
            onDismiss()
            onStartCustomQuiz(selectedCategories, effectiveQuestionCount, feedbackMode, activeSourceFilter)
          }
        },
        enabled = effectiveQuestionCount > 0,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("start_custom_quiz_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (effectiveQuestionCount > 0) {
            "Testi Başlat ($effectiveQuestionCount Soru)"
          } else {
            "Seçili Filtrede Soru Yok"
          },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

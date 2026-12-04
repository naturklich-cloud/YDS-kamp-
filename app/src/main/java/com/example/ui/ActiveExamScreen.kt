package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.AiExplanationResult
import com.example.data.AiQuestionRepairResult
import com.example.model.FeedbackMode
import com.example.model.UiState
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.QuestionExplanationStyle
import com.example.ui.theme.QuestionOptionStyle
import com.example.ui.theme.QuestionPassageStyle
import com.example.ui.theme.QuestionStemStyle
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.wrongContainerColor
import com.example.ui.theme.wrongContentColor
import com.example.viewmodel.ExamResultSummary
import com.example.viewmodel.ExamSessionUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActiveExamScreen(
  state: ExamSessionUiState,
  onSelectOption: (Int) -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onGoToQuestion: (Int) -> Unit,
  onToggleFlag: () -> Unit,
  onTogglePause: () -> Unit,
  onRequestAiExplanation: () -> Unit,
  onRepairQuestion: (questionIndex: Int, issueReason: String, userNote: String) -> Unit,
  onApplyRecommendedTargetScore: (Int) -> Unit,
  onFinishExam: () -> Unit,
  onCloseSession: () -> Unit,
) {
  var showExitDialog by remember { mutableStateOf(false) }
  var showFinishDialog by remember { mutableStateOf(false) }
  var showQuestionGrid by remember { mutableStateOf(false) }
  var repairTargetIndex by remember { mutableStateOf<Int?>(null) }

  BackHandler {
    if (state.isPreparing || state.resultSummary != null) {
      onCloseSession()
    } else {
      showExitDialog = true
    }
  }

  if (state.isPreparing) {
    ExamPreparingScreen(
      title = state.preparingTitle.ifBlank { "Sorular Hazırlanıyor" },
      message = state.preparingMessage.ifBlank { "Hiç çözmediğiniz sorular arşivden seçiliyor..." },
      progress = state.preparingProgress,
      errorMessage = state.preparingError,
      onCancel = onCloseSession,
    )
    return
  }

  val activeRepairIndex = repairTargetIndex
  if (activeRepairIndex != null) {
    val targetQuestion = state.resultSummary?.questions?.getOrNull(activeRepairIndex)
      ?: state.questions.getOrNull(activeRepairIndex)
    if (targetQuestion != null) {
      QuestionRepairDialog(
        questionCategoryLabel = targetQuestion.category.titleTr,
        onDismiss = { repairTargetIndex = null },
        onConfirm = { reason, note ->
          repairTargetIndex = null
          onRepairQuestion(activeRepairIndex, reason, note)
        },
      )
    } else {
      repairTargetIndex = null
    }
  }

  val resultSummary = state.resultSummary
  if (resultSummary != null) {
    ExamResultScreen(
      summary = resultSummary,
      saveMessage = state.saveMessage,
      repairStates = state.repairStates,
      onRequestRepair = { idx -> repairTargetIndex = idx },
      onApplyRecommendedTargetScore = onApplyRecommendedTargetScore,
      onClose = onCloseSession,
    )
    return
  }

  val config = state.config ?: return
  val question = state.currentQuestion ?: return
  val selectedOption = state.answers[state.currentIndex]
  val showInstantFeedback = config.feedbackMode == FeedbackMode.INSTANT && selectedOption != null
  val isFlagged = state.currentIndex in state.flaggedIndices

  val bodyListState = rememberLazyListState()
  val stripListState = rememberLazyListState()
  LaunchedEffect(state.currentIndex) {
    bodyListState.scrollToItem(0)
    stripListState.animateScrollToItem((state.currentIndex - 2).coerceAtLeast(0))
  }

  if (showExitDialog) {
    AlertDialog(
      onDismissRequest = { showExitDialog = false },
      title = { Text("Sınavdan Çıkılsın mı?") },
      text = { Text("Testi bitirmeden çıkarsanız bu oturumun yanıtları kaydedilmeyecektir.") },
      confirmButton = {
        Button(
          onClick = {
            showExitDialog = false
            onCloseSession()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Çık")
        }
      },
      dismissButton = {
        TextButton(onClick = { showExitDialog = false }) { Text("Devam Et") }
      },
    )
  }

  if (showFinishDialog) {
    val blankCount = state.questions.size - state.answeredCount
    AlertDialog(
      onDismissRequest = { showFinishDialog = false },
      title = { Text("Testi Bitir") },
      text = {
        Text(
          "Toplam ${state.questions.size} sorudan ${state.answeredCount} tanesini yanıtladınız ($blankCount boş). Sınavı bitirip sonuçları görmek istiyor musunuz?"
        )
      },
      confirmButton = {
        Button(onClick = {
          showFinishDialog = false
          onFinishExam()
        }) {
          Text("Bitir ve Puanla")
        }
      },
      dismissButton = {
        TextButton(onClick = { showFinishDialog = false }) { Text("Sorulara Dön") }
      },
    )
  }

  if (showQuestionGrid) {
    AnswerStatusModalSheet(
      state = state,
      onDismiss = { showQuestionGrid = false },
      onJumpToQuestion = { idx ->
        showQuestionGrid = false
        onGoToQuestion(idx)
      },
    )
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = { showExitDialog = true }) {
              Icon(Icons.Filled.Close, contentDescription = "Sınavdan çık")
            }
            Column {
              Text(
                text = config.mode.titleTr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Soru ${state.currentIndex + 1} / ${state.questions.size}",
                style = MaterialTheme.typography.titleSmall,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val timerText = formatSeconds(state.remainingSeconds ?: state.elapsedSeconds)
            Surface(
              color = if ((state.remainingSeconds ?: 9999) < 300) {
                MaterialTheme.colorScheme.errorContainer
              } else {
                MaterialTheme.colorScheme.primaryContainer
              },
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = timerText, style = MaterialTheme.typography.labelSmall)
              }
            }

            if (state.remainingSeconds != null) {
              IconButton(onClick = onTogglePause) {
                Icon(
                  imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                  contentDescription = if (state.isPaused) "Devam ettir" else "Duraklat",
                )
              }
            }

            IconButton(onClick = onToggleFlag) {
              Icon(
                imageVector = if (isFlagged) Icons.Filled.Flag else Icons.Outlined.Flag,
                contentDescription = "Soruyu işaretle",
                tint = if (isFlagged) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Dedicated Cevap Durumu status strip with button showing answered/blank overview
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          val blankCount = (state.questions.size - state.answeredCount).coerceAtLeast(0)
          Text(
            text = "Yanıtlanan: ${state.answeredCount} • Boş: $blankCount",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FilledTonalButton(
            onClick = { showQuestionGrid = true },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("answer_status_button"),
          ) {
            Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Cevap Durumu", style = MaterialTheme.typography.labelLarge)
          }
        }

        // Quick horizontal question navigator strip
        LazyRow(
          state = stripListState,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          itemsIndexed(state.questions) { idx, _ ->
            val isCurrent = idx == state.currentIndex
            val isAnswered = state.answers.containsKey(idx)
            val flagged = idx in state.flaggedIndices
            Surface(
              color = when {
                isCurrent -> MaterialTheme.colorScheme.primary
                flagged -> MaterialTheme.colorScheme.secondaryContainer
                isAnswered -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
              },
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier
                .size(width = 36.dp, height = 32.dp)
                .clickable { onGoToQuestion(idx) },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "${idx + 1}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
        HorizontalDivider()
      }
    },
    bottomBar = {
      Surface(
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onPrevious,
            enabled = state.currentIndex > 0,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("prev_question_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Önceki")
          }

          if (state.currentIndex < state.questions.size - 1) {
            Button(
              onClick = onNext,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("next_question_button"),
            ) {
              Text("Sonraki")
              Spacer(modifier = Modifier.width(6.dp))
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          }

          FilledTonalButton(
            onClick = { showFinishDialog = true },
            modifier = Modifier
              .height(48.dp)
              .testTag("finish_exam_button"),
          ) {
            Text("Testi Bitir")
          }
        }
      }
    },
  ) { innerPadding ->
    if (state.isPaused) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text("Sınav Duraklatıldı", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              "Sayaç durduruldu. Hazır olduğunuzda kaldığınız sorudan devam edebilirsiniz.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onTogglePause) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Sınava Devam Et")
            }
          }
        }
      }
      return@Scaffold
    }

    LazyColumn(
      state = bodyListState,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = question.category.titleTr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            val cleanTag = question.cleanExamTag()
            val badgeText = cleanTag.ifBlank {
              question.sourceLabel.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) } ?: "YDS Soru Bankası"
            }
            Surface(
              color = if (question.realOsym && cleanTag.isNotBlank()) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceVariant
              },
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = if (question.realOsym && cleanTag.isNotBlank()) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          TextButton(
            onClick = { repairTargetIndex = state.currentIndex },
            enabled = state.repairStates[question.id] !is UiState.Loading,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("report_question_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.ReportProblem,
              contentDescription = "Soruyu raporla ve yapay zeka ile düzelt",
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "AI Düzelt",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.tertiary,
            )
          }
        }
      }

      val currentRepairState = state.repairStates[question.id]
      if (currentRepairState != null) {
        item {
          QuestionRepairStatusBanner(repairState = currentRepairState)
        }
      }

      val cleanPassage = question.cleanPassage()
      if (!cleanPassage.isNullOrBlank()) {
        item {
          val passagePos = remember(state.questions, state.currentIndex) {
            com.example.model.PassageGroupAssembler.passagePositionInSession(
              sessionQuestions = state.questions,
              currentIndex = state.currentIndex,
            )
          }
          val primaryHighlight = MaterialTheme.colorScheme.primary
          val highlightBg = MaterialTheme.colorScheme.primaryContainer
          val passageAnnotated = remember(cleanPassage, question.category, passagePos?.blankNumber, primaryHighlight, highlightBg) {
            val activeBlank = passagePos?.blankNumber
            if (question.category == YdsCategory.CLOZE_TEST && activeBlank != null) {
              val activeRegex = Regex("\\($activeBlank\\)\\s*[-–—_]{2,}")
              buildAnnotatedString {
                var cursor = 0
                activeRegex.findAll(cleanPassage).forEach { match ->
                  if (match.range.first > cursor) {
                    append(cleanPassage.substring(cursor, match.range.first))
                  }
                  withStyle(
                    SpanStyle(
                      color = primaryHighlight,
                      background = highlightBg,
                      fontWeight = FontWeight.ExtraBold,
                    )
                  ) {
                    append(" ${match.value} ")
                  }
                  cursor = match.range.last + 1
                }
                if (cursor < cleanPassage.length) {
                  append(cleanPassage.substring(cursor))
                }
              }
            } else {
              buildAnnotatedString { append(cleanPassage) }
            }
          }

          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = when (question.category) {
                    YdsCategory.CLOZE_TEST -> "Cloze Test Parçası"
                    YdsCategory.PARAGRAPH_COMPLETION -> "Paragraf"
                    YdsCategory.IRRELEVANT_SENTENCE -> "Anlam Bütünlüğünü Bozan Parça"
                    YdsCategory.DIALOGUE -> "Diyalog"
                    else -> "Okuma Parçası"
                  },
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
                if (passagePos != null && passagePos.totalInPassage >= 2) {
                  val badgeLabel = if (passagePos.blankNumber != null) {
                    "Parça ${passagePos.positionInPassage}/${passagePos.totalInPassage} • Boşluk (${passagePos.blankNumber})"
                  } else {
                    "Parça Sorusu ${passagePos.positionInPassage}/${passagePos.totalInPassage}"
                  }
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp),
                  ) {
                    Text(
                      text = badgeLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = passageAnnotated,
                style = QuestionPassageStyle,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = question.formattedStem(),
            style = QuestionStemStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(18.dp),
          )
        }
      }

      itemsIndexed(question.options) { optIdx, optionText ->
        val isSelected = selectedOption == optIdx
        val isCorrectOption = optIdx == question.correctIndex

        val okBg = correctContainerColor()
        val okFg = correctContentColor()
        val errBg = wrongContainerColor()
        val errFg = wrongContentColor()

        val cardBg = when {
          showInstantFeedback && isCorrectOption -> okBg
          showInstantFeedback && isSelected && !isCorrectOption -> errBg
          isSelected -> MaterialTheme.colorScheme.primaryContainer
          else -> MaterialTheme.colorScheme.surface
        }
        val textColor = when {
          showInstantFeedback && isCorrectOption -> okFg
          showInstantFeedback && isSelected && !isCorrectOption -> errFg
          isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
          else -> MaterialTheme.colorScheme.onSurface
        }
        val borderColor = when {
          showInstantFeedback && isCorrectOption -> okFg
          showInstantFeedback && isSelected && !isCorrectOption -> errFg
          isSelected -> MaterialTheme.colorScheme.primary
          else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = cardBg),
          border = BorderStroke(if (isSelected || (showInstantFeedback && isCorrectOption)) 2.dp else 1.dp, borderColor),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("option_card_$optIdx")
            .clickable { onSelectOption(optIdx) },
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = optionText,
              style = QuestionOptionStyle,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
              color = textColor,
              modifier = Modifier.weight(1f),
            )
            if (showInstantFeedback && isCorrectOption) {
              Icon(Icons.Filled.CheckCircle, contentDescription = "Doğru cevap", tint = okFg)
            }
          }
        }
      }

      item {
        AnimatedVisibility(visible = showInstantFeedback) {
          val aiState = state.aiExplanations[question.id]
          val okFg = correctContentColor()
          val errFg = wrongContentColor()
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = if (selectedOption == question.correctIndex) "Doğru Yanıt!" else "Yanlış Yanıt",
                style = MaterialTheme.typography.titleMedium,
                color = if (selectedOption == question.correctIndex) okFg else errFg,
              )
              val cleanExpl = question.cleanExplanation()
              if (cleanExpl.isNotBlank()) {
                Text(cleanExpl, style = QuestionExplanationStyle, color = MaterialTheme.colorScheme.onTertiaryContainer)
              }

              when (aiState) {
                null -> {
                  OutlinedButton(
                    onClick = onRequestAiExplanation,
                    modifier = Modifier.testTag("ai_explain_button"),
                  ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yapay Zeka ile Detaylı Çözüm Analizi")
                  }
                }
                is UiState.Loading -> {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Gemini çözümü hazırlıyor...", style = MaterialTheme.typography.bodySmall)
                  }
                }
                is UiState.Error -> {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(
                      onClick = onRequestAiExplanation,
                      modifier = Modifier.testTag("ai_explain_retry_button"),
                    ) {
                      Text("Tekrar Dene")
                    }
                  }
                }
                is UiState.Success -> {
                  AiExplanationBlock(aiState.data)
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun AiExplanationBlock(result: AiExplanationResult) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text("Özet: ${result.summary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    Text("Kural: ${result.grammarOrVocabRule}", style = MaterialTheme.typography.bodySmall)
    Text("Çeldirici Notu: ${result.distractorNote}", style = MaterialTheme.typography.bodySmall)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamResultScreen(
  summary: ExamResultSummary,
  saveMessage: String?,
  repairStates: Map<String, UiState<AiQuestionRepairResult>>,
  onRequestRepair: (Int) -> Unit,
  onApplyRecommendedTargetScore: (Int) -> Unit,
  onClose: () -> Unit,
) {
  val attempt = summary.attempt
  val placementEval = summary.placementEvaluation

  Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = HeroNavyStart),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(attempt.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = if (placementEval != null) "${placementEval.score}" else String.format(Locale.US, "%.1f", attempt.score),
              style = MaterialTheme.typography.displaySmall,
              color = Color(0xFFFBBF24),
            )
            Text(
              text = if (placementEval != null) {
                "Seviye Puanı (${placementEval.correctCount} Doğru × 5 = ${placementEval.score})"
              } else {
                "YDS Puanı (100 Üzerinden)"
              },
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.88f),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              Text("Doğru: ${attempt.correctCount}", style = MaterialTheme.typography.labelLarge, color = Color(0xFF86EFAC))
              Text("Yanlış: ${attempt.wrongCount}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFCA5A5))
              Text("Boş: ${attempt.blankCount}", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Süre: ${formatSeconds(attempt.durationSeconds.toInt())}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.8f),
            )
          }
        }
      }

      if (placementEval != null) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Seviye Analizi & Hedef Önerisi",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Surface(
                  color = MaterialTheme.colorScheme.secondary,
                  shape = RoundedCornerShape(999.dp),
                ) {
                  Text(
                    text = placementEval.levelCode,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              Text(
                text = placementEval.levelLabelTr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = placementEval.rationaleTr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )

              if (placementEval.weakestCategories.isNotEmpty()) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  placementEval.weakestCategories.forEach { cat ->
                    Surface(
                      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                      shape = RoundedCornerShape(999.dp),
                    ) {
                      Text(
                        text = "Odak: ${cat.shortTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                      )
                    }
                  }
                }
              }

              if (summary.recommendedTargetApplied) {
                Surface(
                  color = correctContainerColor(),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.CheckCircle,
                      contentDescription = null,
                      tint = correctContentColor(),
                    )
                    Text(
                      text = "Önerilen ${placementEval.recommendedTargetScore} puan hedefi uygulandı!",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = correctContentColor(),
                    )
                  }
                }
              } else {
                Button(
                  onClick = { onApplyRecommendedTargetScore(placementEval.recommendedTargetScore) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("apply_recommended_target_button"),
                ) {
                  Text("Önerilen Hedefi Uygula (${placementEval.recommendedTargetScore} Puan)")
                }
              }
            }
          }
        }
      }

      if (!saveMessage.isNullOrBlank()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = saveMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      item {
        Button(
          onClick = onClose,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("close_exam_result_button"),
        ) {
          Text("Ana Sayfaya Dön")
        }
      }

      item {
        Text("Soru Bazlı İnceleme", style = MaterialTheme.typography.titleMedium)
      }

      itemsIndexed(summary.questions) { idx, q ->
        val selected = summary.answers[idx]
        val isCorrect = selected == q.correctIndex
        val isBlank = selected == null
        val okBg = correctContainerColor().copy(alpha = 0.72f)
        val okFg = correctContentColor()
        val errBg = wrongContainerColor().copy(alpha = 0.72f)
        val errFg = wrongContentColor()
        val blankBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        val blankFg = MaterialTheme.colorScheme.onSurfaceVariant
        Card(
          colors = CardDefaults.cardColors(
            containerColor = when {
              isCorrect -> okBg
              isBlank -> blankBg
              else -> errBg
            },
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${idx + 1}. ${q.category.shortTitle} • ${if (isCorrect) "Doğru" else if (isBlank) "Boş" else "Yanlış"}",
                style = MaterialTheme.typography.labelMedium,
                color = when {
                  isCorrect -> okFg
                  isBlank -> blankFg
                  else -> errFg
                },
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = { onRequestRepair(idx) },
                enabled = repairStates[q.id] !is UiState.Loading,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("result_report_question_$idx"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.ReportProblem,
                  contentDescription = "Soruyu AI ile düzelt",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("AI Düzelt", style = MaterialTheme.typography.labelSmall)
              }
            }
            QuestionRepairStatusBanner(repairState = repairStates[q.id])
            Text(
              text = q.formattedStem(),
              style = QuestionOptionStyle,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Doğru: ${q.options.getOrElse(q.correctIndex) { "" }}",
              style = QuestionExplanationStyle,
              fontWeight = FontWeight.SemiBold,
              color = okFg,
            )
            if (selected != null && selected != q.correctIndex) {
              Text(
                text = "Seçiminiz: ${q.options.getOrElse(selected) { "" }}",
                style = QuestionExplanationStyle,
                color = errFg,
              )
            }
            val cleanExpl = q.cleanExplanation()
            if (cleanExpl.isNotBlank()) {
              Text(cleanExpl, style = QuestionExplanationStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

private enum class AnswerStatusFilter(val labelTr: String) {
  ALL("Tümü"),
  ANSWERED("Cevaplanan"),
  BLANK("Boş"),
  FLAGGED("İşaretli"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AnswerStatusModalSheet(
  state: ExamSessionUiState,
  onDismiss: () -> Unit,
  onJumpToQuestion: (Int) -> Unit,
) {
  var selectedFilter by remember { mutableStateOf(AnswerStatusFilter.ALL) }
  val totalCount = state.questions.size
  val answeredCount = state.answeredCount
  val blankCount = (totalCount - answeredCount).coerceAtLeast(0)
  val flaggedCount = state.flaggedIndices.size
  val optionLetters = listOf("A", "B", "C", "D", "E")

  val visibleIndices = remember(state.questions.size, state.answers, state.flaggedIndices, selectedFilter) {
    state.questions.indices.filter { idx ->
      when (selectedFilter) {
        AnswerStatusFilter.ALL -> true
        AnswerStatusFilter.ANSWERED -> state.answers.containsKey(idx)
        AnswerStatusFilter.BLANK -> !state.answers.containsKey(idx)
        AnswerStatusFilter.FLAGGED -> idx in state.flaggedIndices
      }
    }
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Cevap Durumu",
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Cevap durumunu kapat")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StatusCounterChip(
          label = "Cevaplanan",
          count = answeredCount,
          containerColor = correctContainerColor(),
          contentColor = correctContentColor(),
          modifier = Modifier.weight(1f),
        )
        StatusCounterChip(
          label = "Boş",
          count = blankCount,
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        StatusCounterChip(
          label = "İşaretli",
          count = flaggedCount,
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.weight(1f),
        )
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnswerStatusFilter.entries.forEach { filter ->
          val count = when (filter) {
            AnswerStatusFilter.ALL -> totalCount
            AnswerStatusFilter.ANSWERED -> answeredCount
            AnswerStatusFilter.BLANK -> blankCount
            AnswerStatusFilter.FLAGGED -> flaggedCount
          }
          FilterChip(
            selected = selectedFilter == filter,
            onClick = { selectedFilter = filter },
            label = { Text("${filter.labelTr} ($count)") },
            modifier = Modifier.testTag("answer_status_filter_${filter.name.lowercase()}"),
          )
        }
      }

      if (visibleIndices.isEmpty()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = when (selectedFilter) {
              AnswerStatusFilter.BLANK -> "Boş bırakılmış soru yok!"
              AnswerStatusFilter.ANSWERED -> "Henüz yanıtlanan soru yok."
              AnswerStatusFilter.FLAGGED -> "İşaretlenmiş soru yok."
              AnswerStatusFilter.ALL -> "Soru bulunamadı."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(18.dp),
          )
        }
      } else {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 340.dp)
            .verticalScroll(rememberScrollState()),
        ) {
          visibleIndices.forEach { idx ->
            val selectedOpt = state.answers[idx]
            val answered = selectedOpt != null
            val flagged = idx in state.flaggedIndices
            val isCurrent = idx == state.currentIndex
            val bg = when {
              isCurrent -> MaterialTheme.colorScheme.primary
              flagged -> MaterialTheme.colorScheme.secondaryContainer
              answered -> correctContainerColor()
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val fg = when {
              isCurrent -> MaterialTheme.colorScheme.onPrimary
              flagged -> MaterialTheme.colorScheme.onSecondaryContainer
              answered -> correctContentColor()
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
              color = bg,
              shape = RoundedCornerShape(12.dp),
              border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
              modifier = Modifier
                .size(width = 62.dp, height = 56.dp)
                .testTag("answer_status_cell_$idx")
                .clickable { onJumpToQuestion(idx) },
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = "${idx + 1}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = fg,
                )
                Text(
                  text = if (answered) optionLetters.getOrElse(selectedOpt) { "✓" } else "Boş",
                  style = MaterialTheme.typography.labelSmall,
                  color = fg.copy(alpha = 0.9f),
                )
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
    }
  }
}

@Composable
private fun StatusCounterChip(
  label: String,
  count: Int,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "$count",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = contentColor,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor.copy(alpha = 0.9f),
      )
    }
  }
}

@Composable
private fun ExamPreparingScreen(
  title: String,
  message: String,
  progress: Float?,
  errorMessage: String?,
  onCancel: () -> Unit,
) {
  Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(24.dp)
        .testTag("exam_preparing_screen"),
      contentAlignment = Alignment.Center,
    ) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.size(64.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
              )
            }
          }

          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          if (errorMessage != null) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = onCancel,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            ) {
              Text("Geri Dön")
            }
          } else {
            Text(
              text = message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            if (progress != null) {
              LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(999.dp)),
              )
            } else {
              CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.5.dp)
            }
            Text(
              text = "Hiç görmediğiniz sorular hazırlanır hazırlanmaz sınav ekranı otomatik açılır.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
              onClick = onCancel,
              modifier = Modifier
                .height(48.dp)
                .testTag("cancel_exam_prepare_button"),
            ) {
              Text("Vazgeç")
            }
          }
        }
      }
    }
  }
}

private fun formatSeconds(totalSeconds: Int): String {
  val hrs = totalSeconds / 3600
  val mins = (totalSeconds % 3600) / 60
  val secs = totalSeconds % 60
  return if (hrs > 0) {
    String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
  } else {
    String.format(Locale.US, "%02d:%02d", mins, secs)
  }
}

package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AiExplanationResult
import com.example.data.AiQuestionRepairResult
import com.example.model.MistakeRecord
import com.example.model.UiState
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import com.example.ui.theme.QuestionExplanationStyle
import com.example.ui.theme.QuestionOptionStyle
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.wrongContentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MistakesScreen(
  mistakesState: UiState<List<MistakeRecord>>,
  aiExplanations: Map<String, UiState<AiExplanationResult>>,
  repairStates: Map<String, UiState<AiQuestionRepairResult>>,
  onStartMistakesQuiz: (List<YdsQuestion>) -> Unit,
  onExplainWithAi: (MistakeRecord) -> Unit,
  onRepairWithAi: (MistakeRecord, String, String) -> Unit,
  onToggleResolved: (String, Boolean) -> Unit,
  onDeleteMistake: (String) -> Unit,
) {
  var showResolved by remember { mutableStateOf(false) }
  var selectedCategory by remember { mutableStateOf<YdsCategory?>(null) }
  var repairTargetRecord by remember { mutableStateOf<MistakeRecord?>(null) }

  val pendingRepair = repairTargetRecord
  if (pendingRepair != null) {
    QuestionRepairDialog(
      questionCategoryLabel = YdsCategory.fromNameSafe(pendingRepair.category).titleTr,
      onDismiss = { repairTargetRecord = null },
      onConfirm = { reason, note ->
        repairTargetRecord = null
        onRepairWithAi(pendingRepair, reason, note)
      },
    )
  }

  when (mistakesState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(mistakesState.message, color = MaterialTheme.colorScheme.error)
      }
    }
    is UiState.Success -> {
      val allMistakes = mistakesState.data
      val activeMistakes = allMistakes.filter { !it.resolved }
      val filtered = remember(allMistakes, showResolved, selectedCategory) {
        allMistakes.filter { record ->
          val statusMatch = if (showResolved) record.resolved else !record.resolved
          val catMatch = selectedCategory == null || YdsCategory.fromNameSafe(record.category) == selectedCategory
          statusMatch && catMatch
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Yanlış Soru Defteri",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "Denemelerde ve testlerde yanlış yaptığınız ${activeMistakes.size} soru burada toplanır. Tekrar testi çözerek doğru yaptıklarınızı otomatik olarak çözüldü işaretleyebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Button(
                onClick = { onStartMistakesQuiz(activeMistakes.map { it.toQuestion() }) },
                enabled = activeMistakes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("start_mistakes_quiz_button"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yanlışlarımdan Tekrar Testi Başlat (${activeMistakes.size})")
              }
            }
          }
        }

        item {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = !showResolved,
              onClick = { showResolved = false },
              label = { Text("Aktif (${activeMistakes.size})") },
            )
            FilterChip(
              selected = showResolved,
              onClick = { showResolved = true },
              label = { Text("Çözüldü (${allMistakes.count { it.resolved }})") },
            )
            FilterChip(
              selected = selectedCategory == null,
              onClick = { selectedCategory = null },
              label = { Text("Tüm Kategoriler") },
            )
            YdsCategory.entries.forEach { cat ->
              val countInCat = allMistakes.count {
                YdsCategory.fromNameSafe(it.category) == cat && it.resolved == showResolved
              }
              if (countInCat > 0) {
                FilterChip(
                  selected = selectedCategory == cat,
                  onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                  label = { Text("${cat.shortTitle} ($countInCat)") },
                )
              }
            }
          }
        }

        if (filtered.isEmpty()) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = correctContentColor(), modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = if (showResolved) "Arşivlenmiş yanlış soru yok." else "Harika! Bekleyen yanlış sorunuz bulunmuyor.",
                  style = MaterialTheme.typography.titleSmall,
                )
              }
            }
          }
        } else {
          items(filtered, key = { it.id.ifBlank { it.questionId } }) { record ->
            val key = record.id.ifBlank { record.questionId }
            MistakeItemCard(
              record = record,
              aiState = aiExplanations[key],
              repairState = repairStates[key],
              onExplain = { onExplainWithAi(record) },
              onRequestRepair = { repairTargetRecord = record },
              onToggleResolved = { onToggleResolved(key, !record.resolved) },
              onDelete = { onDeleteMistake(key) },
            )
          }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}

@Composable
private fun MistakeItemCard(
  record: MistakeRecord,
  aiState: UiState<AiExplanationResult>?,
  repairState: UiState<AiQuestionRepairResult>?,
  onExplain: () -> Unit,
  onRequestRepair: () -> Unit,
  onToggleResolved: () -> Unit,
  onDelete: () -> Unit,
) {
  val q = record.toQuestion()
  val cat = q.category
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = cat.shortTitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          val examTag = q.cleanExamTag()
          if (examTag.isNotBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = examTag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Text(
            text = "${record.wrongCount} kez yanlış",
            style = MaterialTheme.typography.labelSmall,
            color = wrongContentColor(),
          )
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = "Yanlış kaydını sil")
        }
      }

      val cleanPassageText = q.cleanPassage()
      if (!cleanPassageText.isNullOrBlank()) {
        Text(
          text = cleanPassageText.take(280) + if (cleanPassageText.length > 280) "..." else "",
          style = QuestionExplanationStyle,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(q.formattedStem(), style = QuestionOptionStyle, color = MaterialTheme.colorScheme.onSurface)

      val selectedText = q.options.getOrElse(record.selectedIndex.toInt()) { "-" }
      val correctText = q.options.getOrElse(q.correctIndex) { "-" }
      Text("Sizin cevabınız: $selectedText", style = QuestionExplanationStyle, color = wrongContentColor())
      Text("Doğru cevap: $correctText", style = QuestionExplanationStyle, color = correctContentColor())

      val cleanExpl = q.cleanExplanation()
      if (cleanExpl.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = cleanExpl,
            style = QuestionExplanationStyle,
            modifier = Modifier.padding(10.dp),
          )
        }
      }

      when (aiState) {
        is UiState.Loading -> {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Text("Yapay zeka açıklaması hazırlanıyor...", style = MaterialTheme.typography.bodySmall)
          }
        }
        is UiState.Success -> {
          AiExplanationBlock(aiState.data)
        }
        is UiState.Error -> {
          Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        null -> Unit
      }

      QuestionRepairStatusBanner(repairState = repairState)

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = onExplain,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("AI Çözüm", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
          onClick = onToggleResolved,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (record.resolved) "Aktife Al" else "Öğrendim",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      OutlinedButton(
        onClick = onRequestRepair,
        enabled = repairState !is UiState.Loading,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("repair_mistake_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.ReportProblem,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Soruda Hata Bildir / Yapay Zeka ile Düzelt",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }
    }
  }
}

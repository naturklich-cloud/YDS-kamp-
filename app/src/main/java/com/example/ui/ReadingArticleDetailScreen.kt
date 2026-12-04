package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiSentenceAnalysisResult
import com.example.model.ReadingArticle
import com.example.model.ReadingCheckQuestion
import com.example.model.ReadingSentence
import com.example.model.ReadingVocabItem
import com.example.model.SentenceChunkRole
import com.example.model.UiState
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.correctContainerColor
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
import com.example.ui.theme.wrongContainerColor
import com.example.ui.theme.wrongContentColor

private enum class WorkshopDetailTab(val labelTr: String) {
  READ_AND_ANALYZE("Okuma & Analiz"),
  VOCABULARY("Kelimeler"),
  COMPREHENSION("Anlama"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingArticleDetailScreen(
  article: ReadingArticle,
  isRead: Boolean,
  aiSentenceAnalyses: Map<String, UiState<AiSentenceAnalysisResult>>,
  snackbarHostState: SnackbarHostState? = null,
  onToggleRead: () -> Unit,
  onRequestAiSentenceAnalysis: (sentenceIndex: Int) -> Unit,
  onStartReadingPractice: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedTab by remember(article.id) { mutableStateOf(WorkshopDetailTab.READ_AND_ANALYZE) }
  var selectedSentenceIdx by remember(article.id) { mutableIntStateOf(0) }
  var showAllTranslations by remember(article.id) { mutableStateOf(false) }
  var fontScaleSp by remember(article.id) { mutableFloatStateOf(16.5f) }
  val checkAnswers = remember(article.id) { mutableStateMapOf<String, Int>() }
  val listState = rememberLazyListState()

  val safeSentenceIdx = selectedSentenceIdx.coerceIn(0, (article.sentences.size - 1).coerceAtLeast(0))
  val activeSentence = article.sentences.getOrNull(safeSentenceIdx)
  val (levelBg, levelFg) = readingLevelColors(article.level)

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
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("reading_detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Okuma atölyesine dön",
            )
          }
        },
        title = {
          Column {
            Text(
              text = "${article.level.code} • ${article.domain.labelTr}",
              style = MaterialTheme.typography.labelMedium,
              color = levelFg,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = article.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        actions = {
          TextButton(
            onClick = { fontScaleSp = if (fontScaleSp >= 19.5f) 15f else fontScaleSp + 1.5f },
            modifier = Modifier.testTag("reading_font_size_button"),
          ) {
            Text(
              text = "A+",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(
            onClick = onToggleRead,
            modifier = Modifier.testTag("reading_mark_read_button"),
          ) {
            Icon(
              imageVector = if (isRead) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
              contentDescription = if (isRead) "Okundu işaretini kaldır" else "Okundu işaretle",
              tint = if (isRead) correctContentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        state = listState,
        modifier = Modifier
          .widthIn(max = 840.dp)
          .fillMaxSize()
          .testTag("reading_detail_scroll"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // MODE SWITCHER
        item {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            WorkshopDetailTab.entries.forEachIndexed { idx, tab ->
              val label = when (tab) {
                WorkshopDetailTab.READ_AND_ANALYZE -> tab.labelTr
                WorkshopDetailTab.VOCABULARY -> "${tab.labelTr} (${article.allVocabulary.size})"
                WorkshopDetailTab.COMPREHENSION -> "${tab.labelTr} (${article.comprehensionQuestions.size})"
              }
              SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(idx, WorkshopDetailTab.entries.size),
                selected = selectedTab == tab,
                onClick = { selectedTab = tab },
                modifier = Modifier.testTag("reading_tab_${tab.name.lowercase()}"),
              ) {
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }

        when (selectedTab) {
          WorkshopDetailTab.READ_AND_ANALYZE -> {
            // YDS Strategy Tip
            item {
              Surface(
                color = levelBg,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = null,
                    tint = levelFg,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "YDS Okuma Stratejisi",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = levelFg,
                    )
                    Text(
                      text = article.ydsStrategyTipTr,
                      style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }

            // Translation toggle + tap hint
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "İnteraktif Metin",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Cümle ve kelime analizi için bir cümleye dokunun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "Çeviriler",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Switch(
                    checked = showAllTranslations,
                    onCheckedChange = { showAllTranslations = it },
                    modifier = Modifier.testTag("reading_show_translations_switch"),
                  )
                }
              }
            }

            // Interactive sentence blocks
            itemsIndexed(article.sentences, key = { _, s -> "${article.id}_s_${s.index}" }) { idx, sentence ->
              val isSelected = idx == safeSentenceIdx
              InteractiveSentenceCard(
                sentence = sentence,
                displayNumber = idx + 1,
                isSelected = isSelected,
                showInlineTranslation = showAllTranslations,
                fontScaleSp = fontScaleSp,
                onClick = { selectedSentenceIdx = idx },
              )
            }

            // Selected sentence detailed analysis studio
            if (activeSentence != null) {
              item {
                val aiKey = "${article.id}_$safeSentenceIdx"
                SentenceAnalysisStudioCard(
                  sentence = activeSentence,
                  sentenceNumber = safeSentenceIdx + 1,
                  totalSentences = article.sentences.size,
                  aiState = aiSentenceAnalyses[aiKey],
                  onPrevious = {
                    if (safeSentenceIdx > 0) selectedSentenceIdx = safeSentenceIdx - 1
                  },
                  onNext = {
                    if (safeSentenceIdx < article.sentences.lastIndex) selectedSentenceIdx = safeSentenceIdx + 1
                  },
                  onRequestAiAnalysis = { onRequestAiSentenceAnalysis(safeSentenceIdx) },
                )
              }
            }
          }

          WorkshopDetailTab.VOCABULARY -> {
            item {
              Text(
                text = "Bu metinde geçen ${article.allVocabulary.size} akademik kelime ve kalıp. Cümle içinde görmek için karta dokunabilirsin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            itemsIndexed(article.allVocabulary, key = { idx, item -> "${idx}_${item.word}" }) { _, vocab ->
              val sentenceIdx = remember(article.id, vocab.word) {
                article.sentences.indexOfFirst { s ->
                  s.keyTerms.any { it.word.equals(vocab.word, ignoreCase = true) } ||
                    s.english.contains(vocab.word, ignoreCase = true)
                }.coerceAtLeast(0)
              }
              VocabAnalysisCard(
                vocab = vocab,
                sentenceNumber = sentenceIdx + 1,
                onJumpToSentence = {
                  selectedSentenceIdx = sentenceIdx
                  selectedTab = WorkshopDetailTab.READ_AND_ANALYZE
                },
              )
            }
          }

          WorkshopDetailTab.COMPREHENSION -> {
            item {
              Text(
                text = "Metni ne kadar anladığını 2 YDS tarzı soruyla hemen kontrol et.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            itemsIndexed(article.comprehensionQuestions, key = { _, q -> q.id }) { idx, q ->
              MiniReadingCheckCard(
                index = idx,
                question = q,
                selectedOption = checkAnswers[q.id],
                onSelectOption = { opt -> checkAnswers[q.id] = opt },
              )
            }

            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = onToggleRead,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                ) {
                  Icon(
                    imageVector = if (isRead) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (isRead) "Okundu" else "Okundu İşaretle")
                }
                Button(
                  onClick = onStartReadingPractice,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("reading_detail_practice_button"),
                ) {
                  Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("8 Soru Test")
                }
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun InteractiveSentenceCard(
  sentence: ReadingSentence,
  displayNumber: Int,
  isSelected: Boolean,
  showInlineTranslation: Boolean,
  fontScaleSp: Float,
  onClick: () -> Unit,
) {
  val highlightColor = MaterialTheme.colorScheme.primary
  val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

  val highlightedEnglish = remember(sentence.english, sentence.keyTerms, highlightColor, highlightBg) {
    highlightKeywords(
      text = sentence.english,
      keywords = sentence.keyTerms.map { it.word },
      color = highlightColor,
      bg = highlightBg,
    )
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
    } else {
      MaterialTheme.colorScheme.surface
    },
    border = BorderStroke(
      width = if (isSelected) 2.dp else 1.dp,
      color = if (isSelected) MaterialTheme.colorScheme.primary else cardBorderColor(),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("reading_sentence_$displayNumber"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Surface(
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .padding(top = 2.dp)
            .size(24.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "$displayNumber",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Text(
          text = highlightedEnglish,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontScaleSp.sp,
            lineHeight = (fontScaleSp * 1.48f).sp,
          ),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
      }

      AnimatedVisibility(visible = showInlineTranslation) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = sentence.turkishTranslation,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceAnalysisStudioCard(
  sentence: ReadingSentence,
  sentenceNumber: Int,
  totalSentences: Int,
  aiState: UiState<AiSentenceAnalysisResult>?,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onRequestAiAnalysis: () -> Unit,
) {
  var selectedTerm by remember(sentence.index) { mutableStateOf(sentence.keyTerms.firstOrNull()) }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sentence_analysis_panel"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header + stepper
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            imageVector = Icons.Filled.Translate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Cümle $sentenceNumber / $totalSentences Analizi",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          IconButton(
            onClick = onPrevious,
            enabled = sentenceNumber > 1,
            modifier = Modifier.testTag("analysis_prev_sentence"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Önceki cümle")
          }
          IconButton(
            onClick = onNext,
            enabled = sentenceNumber < totalSentences,
            modifier = Modifier.testTag("analysis_next_sentence"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Sonraki cümle")
          }
        }
      }

      // 1) Turkish translation
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Türkçe Çeviri",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text = sentence.turkishTranslation,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      // 2) Grammar pattern
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Dilbilgisi & YDS Yapısı",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = sentence.grammarPattern,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      // 3) Color-coded grammatical clause breakdown
      if (sentence.chunks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Cümle Öğeleri Parçalaması",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          sentence.chunks.forEach { chunk ->
            val (roleBg, roleFg) = chunkRoleColors(chunk.role)
            Surface(
              color = roleBg.copy(alpha = 0.65f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                  text = chunk.role.labelTr,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = roleFg,
                )
                Text(
                  text = chunk.text,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = chunk.noteTr,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // 4) Academic vocabulary in this sentence
      if (sentence.keyTerms.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Bu Cümledeki Akademik Kelimeler",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            sentence.keyTerms.forEach { term ->
              val active = selectedTerm?.word == term.word
              Surface(
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                  .heightIn(min = 38.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .clickable { selectedTerm = term },
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text(
                    text = "${term.word} (${term.partOfSpeech})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
          }

          selectedTerm?.let { term ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "${term.word} (${term.partOfSpeech}) — ${term.meaningTr}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                if (term.synonyms.isNotEmpty()) {
                  Text(
                    text = "Eş anlamlılar: ${term.synonyms.joinToString(", ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                  )
                }
                Text(
                  text = term.academicNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      HorizontalDivider(color = cardBorderColor())

      // 5) Optional Gemini AI Deep Sentence Analysis
      when (aiState) {
        null -> {
          OutlinedButton(
            onClick = onRequestAiAnalysis,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("reading_ai_analyze_sentence_button"),
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Yapay Zeka ile Derin Cümle Analizi")
          }
        }
        is UiState.Loading -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
              text = "Cümle yapısı ve YDS çeviri taktiği hazırlanıyor...",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        is UiState.Error -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = aiState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
            OutlinedButton(
              onClick = onRequestAiAnalysis,
              modifier = Modifier.testTag("reading_ai_analyze_retry_button"),
            ) {
              Text("Tekrar Dene")
            }
          }
        }
        is UiState.Success -> {
          val data = aiState.data
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Yapay Zeka Derin Analizi",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
              Text("Çeviri Sırası: ${data.translationStrategy}", style = MaterialTheme.typography.bodySmall)
              Text("Sözdizimi: ${data.syntaxBreakdown}", style = MaterialTheme.typography.bodySmall)
              Text("YDS İpucu: ${data.ydsExamTip}", style = MaterialTheme.typography.bodySmall)
              Text("Kalıp & İfadeler: ${data.keyPhraseNotes}", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VocabAnalysisCard(
  vocab: ReadingVocabItem,
  sentenceNumber: Int,
  onJumpToSentence: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onJumpToSentence),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = vocab.word,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = vocab.partOfSpeech,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "Cümle $sentenceNumber",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Text(
        text = vocab.meaningTr,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
      )
      if (vocab.synonyms.isNotEmpty()) {
        Text(
          text = "Eş anlam: ${vocab.synonyms.joinToString(", ")}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }
      Text(
        text = vocab.academicNote,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MiniReadingCheckCard(
  index: Int,
  question: ReadingCheckQuestion,
  selectedOption: Int?,
  onSelectOption: (Int) -> Unit,
) {
  val answered = selectedOption != null
  val okBg = correctContainerColor()
  val okFg = correctContentColor()
  val errBg = wrongContainerColor()
  val errFg = wrongContentColor()

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(999.dp),
      ) {
        Text(
          text = "Soru ${index + 1} • ${question.questionTypeTr}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
      Text(
        text = question.stem,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )

      question.options.forEachIndexed { optIdx, optText ->
        val isCorrect = optIdx == question.correctIndex
        val isChosen = selectedOption == optIdx
        val bg = when {
          answered && isCorrect -> okBg
          answered && isChosen && !isCorrect -> errBg
          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        }
        val fg = when {
          answered && isCorrect -> okFg
          answered && isChosen && !isCorrect -> errFg
          else -> MaterialTheme.colorScheme.onSurface
        }
        Card(
          colors = CardDefaults.cardColors(containerColor = bg),
          border = BorderStroke(
            width = if (answered && (isCorrect || isChosen)) 1.5.dp else 1.dp,
            color = if (answered && isCorrect) okFg else if (answered && isChosen) errFg else cardBorderColor(),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectOption(optIdx) }
            .testTag("reading_check_${question.id}_opt_$optIdx"),
        ) {
          Text(
            text = optText,
            style = MaterialTheme.typography.bodyMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
          )
        }
      }

      AnimatedVisibility(visible = answered) {
        Surface(
          color = if (selectedOption == question.correctIndex) okBg else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = question.explanationTr,
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun chunkRoleColors(role: SentenceChunkRole): Pair<Color, Color> {
  return when (role) {
    SentenceChunkRole.CONNECTOR -> pastelPeachBg() to pastelPeachIcon()
    SentenceChunkRole.SUBJECT -> pastelSkyBg() to pastelSkyIcon()
    SentenceChunkRole.VERB -> pastelMintBg() to pastelMintIcon()
    SentenceChunkRole.CLAUSE -> pastelLavenderBg() to pastelLavenderIcon()
    SentenceChunkRole.MODIFIER -> pastelIndigoBg() to pastelIndigoIcon()
  }
}

private fun highlightKeywords(
  text: String,
  keywords: List<String>,
  color: Color,
  bg: Color,
) = buildAnnotatedString {
  val cleanedKeywords = keywords
    .map { it.trim() }
    .filter { it.length >= 3 }
    .sortedByDescending { it.length }
  if (cleanedKeywords.isEmpty()) {
    append(text)
    return@buildAnnotatedString
  }

  val pattern = cleanedKeywords.joinToString("|") { kw ->
    "\\b${Regex.escape(kw)}[a-z]*\\b"
  }
  val regex = Regex(pattern, RegexOption.IGNORE_CASE)
  var cursor = 0
  regex.findAll(text).forEach { match ->
    if (match.range.first > cursor) {
      append(text.substring(cursor, match.range.first))
    }
    withStyle(
      SpanStyle(
        color = color,
        background = bg,
        fontWeight = FontWeight.SemiBold,
        textDecoration = TextDecoration.Underline,
      )
    ) {
      append(match.value)
    }
    cursor = match.range.last + 1
  }
  if (cursor < text.length) {
    append(text.substring(cursor))
  }
}

package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VocabCard
import com.example.model.WORD_HUNT_ROUND_DURATION_MS
import com.example.model.WordHuntEngine
import com.example.model.WordHuntOutcome
import com.example.model.WordHuntState
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.wrongContainerColor
import com.example.ui.theme.wrongContentColor
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun WordHuntScreen(
  cards: List<VocabCard>,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }

  var state by remember(cards) {
    mutableStateOf(WordHuntEngine.startNewGame(cards))
  }

  // Smooth high-refresh 8-second countdown per round
  LaunchedEffect(state.roundNumber, state.lastOutcome, state.isFinished) {
    if (state.isFinished || state.currentRound == null) return@LaunchedEffect

    if (state.lastOutcome == WordHuntOutcome.NONE) {
      val startNanos = System.nanoTime()
      while (true) {
        val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
        val remaining = (WORD_HUNT_ROUND_DURATION_MS - elapsedMs).coerceAtLeast(0L)
        state = state.copy(remainingMs = remaining)
        if (remaining <= 0L) {
          state = WordHuntEngine.handleTimeout(state)
          break
        }
        delay(33L)
      }
    } else {
      val pauseMs = when (state.lastOutcome) {
        WordHuntOutcome.CORRECT -> 550L
        WordHuntOutcome.WRONG -> 900L
        WordHuntOutcome.TIMEOUT_SKIPPED -> 700L
        WordHuntOutcome.NONE -> 0L
      }
      delay(pauseMs)
      if (!state.isFinished) {
        state = WordHuntEngine.advanceToNextRound(state, cards)
      }
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (state.isFinished || state.currentRound == null) {
        WordHuntResultContent(
          state = state,
          onReplay = { state = WordHuntEngine.startNewGame(cards) },
          onClose = onClose,
        )
      } else {
        WordHuntActiveContent(
          state = state,
          onSelectOption = { idx ->
            state = WordHuntEngine.submitAnswer(state, idx)
          },
          onClose = onClose,
        )
      }
    }
  }
}

@Composable
private fun WordHuntActiveContent(
  state: WordHuntState,
  onSelectOption: (Int) -> Unit,
  onClose: () -> Unit,
) {
  val round = state.currentRound ?: return
  val progress = (state.remainingMs.toFloat() / WORD_HUNT_ROUND_DURATION_MS.toFloat()).coerceIn(0f, 1f)
  val secondsText = String.format(Locale.US, "%.1f sn", state.remainingMs / 1000f)
  val timerUrgent = state.remainingMs <= 2_000L && state.lastOutcome == WordHuntOutcome.NONE

  val okBg = correctContainerColor()
  val okFg = correctContentColor()
  val errBg = wrongContainerColor()
  val errFg = wrongContentColor()

  Column(
    modifier = Modifier
      .widthIn(max = 640.dp)
      .fillMaxSize()
      .padding(horizontal = 18.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Minimal top HUD: close, score, remaining hearts (3 wrongs max)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("word_hunt_exit_button"),
        ) {
          Icon(Icons.Filled.Close, contentDescription = "Kelime Avından çık")
        }
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Doğru: ${state.correctCount}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.testTag("word_hunt_score"),
            )
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.testTag("word_hunt_lives"),
      ) {
        repeat(state.maxWrongs) { idx ->
          val alive = idx < state.remainingLives
          Icon(
            imageVector = if (alive) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (alive) "Kalan hak" else "Kullanılan hak",
            tint = if (alive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    // 8-second countdown indicator
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(
            imageVector = Icons.Filled.Timer,
            contentDescription = null,
            tint = if (timerUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = when (state.lastOutcome) {
              WordHuntOutcome.TIMEOUT_SKIPPED -> "Süre doldu • Yanlış sayılmadı"
              WordHuntOutcome.CORRECT -> "Doğru!"
              WordHuntOutcome.WRONG -> "Yanlış (${state.wrongCount}/${state.maxWrongs})"
              WordHuntOutcome.NONE -> secondsText
            },
            style = MaterialTheme.typography.labelLarge,
            color = when (state.lastOutcome) {
              WordHuntOutcome.CORRECT -> okFg
              WordHuntOutcome.WRONG -> errFg
              WordHuntOutcome.TIMEOUT_SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
              WordHuntOutcome.NONE -> if (timerUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            },
          )
        }
        Text(
          text = "Yanlış: ${state.wrongCount} / ${state.maxWrongs}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      LinearProgressIndicator(
        progress = { progress },
        color = if (timerUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(999.dp)),
      )
    }

    // Center focus: ONLY the English word
    AnimatedContent(
      targetState = round.card.word,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "word_hunt_word",
    ) { word ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 148.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 148.dp)
            .padding(horizontal = 24.dp, vertical = 28.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = word,
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 42.sp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("word_hunt_target_word"),
          )
        }
      }
    }

    // Exactly 5 Turkish meaning choices directly underneath
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val optionLetters = listOf("A", "B", "C", "D", "E")
      round.options.forEachIndexed { idx, meaning ->
        val showResult = state.lastOutcome != WordHuntOutcome.NONE
        val isCorrectOption = idx == round.correctIndex
        val isSelected = idx == state.selectedOptionIndex

        val bg = when {
          showResult && isCorrectOption -> okBg
          showResult && isSelected && !isCorrectOption -> errBg
          else -> MaterialTheme.colorScheme.surface
        }
        val fg = when {
          showResult && isCorrectOption -> okFg
          showResult && isSelected && !isCorrectOption -> errFg
          else -> MaterialTheme.colorScheme.onSurface
        }
        val border = when {
          showResult && isCorrectOption -> okFg
          showResult && isSelected && !isCorrectOption -> errFg
          else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = bg),
          border = BorderStroke(if (showResult && (isCorrectOption || isSelected)) 2.dp else 1.dp, border),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("word_hunt_option_$idx")
            .clickable(enabled = state.lastOutcome == WordHuntOutcome.NONE) {
              onSelectOption(idx)
            },
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              color = if (showResult && isCorrectOption) okFg.copy(alpha = 0.15f)
              else MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.size(30.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = optionLetters.getOrElse(idx) { "${idx + 1}" },
                  style = MaterialTheme.typography.labelLarge,
                  color = fg,
                )
              }
            }
            Text(
              text = meaning,
              style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp),
              fontWeight = if (showResult && isCorrectOption) FontWeight.SemiBold else FontWeight.Medium,
              color = fg,
              modifier = Modifier.weight(1f),
            )
            if (showResult && isCorrectOption) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Doğru anlam",
                tint = okFg,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WordHuntResultContent(
  state: WordHuntState,
  onReplay: () -> Unit,
  onClose: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier
      .widthIn(max = 640.dp)
      .fillMaxSize(),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = HeroNavyStart),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Kelime Avı Tamamlandı",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
          )
          Text(
            text = "${state.correctCount}",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 48.sp),
            color = Color(0xFFFBBF24),
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Doğru Tahmin",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(
              text = "En İyi Seri: ${state.bestStreak}",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFF86EFAC),
            )
            Text(
              text = "Yanlış: ${state.wrongCount}/${state.maxWrongs}",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFFFCA5A5),
            )
          }
          if (state.timeoutCount > 0) {
            Text(
              text = "Süre dolup geçilen: ${state.timeoutCount} (yanlış sayılmadı)",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onReplay,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("word_hunt_replay_button"),
        ) {
          Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Tekrar Oyna")
        }
        OutlinedButton(
          onClick = onClose,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("word_hunt_close_button"),
        ) {
          Text("Kelimelere Dön")
        }
      }
    }

    if (state.missedCards.isNotEmpty()) {
      item {
        Text(
          text = "Yanlış Yapılan Kelimeler (${state.missedCards.size})",
          style = MaterialTheme.typography.titleMedium,
        )
      }
      itemsIndexed(state.missedCards, key = { idx, card -> "${idx}_${card.id}" }) { _, card ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = card.word,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = card.turkishMeaning,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

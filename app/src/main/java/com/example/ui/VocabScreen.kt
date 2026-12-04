package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.model.VocabCardWithProgress
import com.example.model.VocabDeck
import com.example.model.VocabStatus
import com.example.notifications.StudyReminderScheduler
import com.example.ui.theme.ButtonAmberSolid
import com.example.ui.theme.ButtonEmeraldSolid
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor

private enum class VocabViewMode(val labelTr: String) {
  FLASHCARDS("Kart Çalışması"),
  DATABASE("En Sık Çıkanlar Listesi"),
}

private enum class VocabFilter(val labelTr: String) {
  ALL("Tümü"),
  DUE_AND_REVIEW("Tekrar Edilecek"),
  LEARNED("Öğrenildi"),
  NEW("Yeni"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocabScreen(
  vocabState: UiState<List<VocabCardWithProgress>>,
  userProfile: UserProfile?,
  onSetStatus: (VocabCard, VocabStatus) -> Unit,
  onSaveReminderSettings: (Boolean, Int, Int, Int) -> Unit,
  onSendTestNotification: () -> Unit,
  onStartWordHunt: (List<VocabCard>) -> Unit,
) {
  val context = LocalContext.current
  var selectedDeck by remember { mutableStateOf(VocabDeck.CORE_200) }
  var selectedRangeIndex by remember(selectedDeck) { mutableIntStateOf(0) }
  var viewMode by remember { mutableStateOf(VocabViewMode.FLASHCARDS) }
  var filter by remember { mutableStateOf(VocabFilter.ALL) }
  var searchQuery by remember { mutableStateOf("") }
  var showReminderDialog by remember { mutableStateOf(false) }
  var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
  val reminderWorkState by remember(context) {
    StudyReminderScheduler.observePeriodicWorkState(context)
  }.collectAsStateWithLifecycle(initialValue = null)

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { granted ->
      val action = pendingNotificationAction
      pendingNotificationAction = null
      if (granted) {
        action?.invoke()
      }
    },
  )

  fun requestNotificationPermissionIfNeeded(onReady: () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        pendingNotificationAction = onReady
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        return
      }
    }
    onReady()
  }

  when (vocabState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(vocabState.message, color = MaterialTheme.colorScheme.error)
      }
    }
    is UiState.Success -> {
      val allCards = vocabState.data
      val now = System.currentTimeMillis()
      val totalLearnedCount = allCards.count { it.status == VocabStatus.LEARNED }
      val totalReviewCount = allCards.count { it.status == VocabStatus.REVIEW }
      val totalDueCount = allCards.count { it.isDue(now) }

      val deckCards = remember(allCards, selectedDeck) {
        allCards.filter { it.card.deck == selectedDeck }
      }
      val deckLearnedCount = deckCards.count { it.status == VocabStatus.LEARNED }
      val deckReviewCount = deckCards.count { it.status == VocabStatus.REVIEW }
      val deckDueCount = deckCards.count { it.isDue(now) }

      // 50-card chunks for large decks (200 Kelime -> 4 sets, 100 Phrasal -> 2 sets)
      val chunkRanges = remember(deckCards.size) {
        if (deckCards.size <= 50) {
          emptyList()
        } else {
          buildList {
            add(0 to "Tümü (${deckCards.size})")
            var start = 1
            while (start <= deckCards.size) {
              val end = (start + 49).coerceAtMost(deckCards.size)
              add(start to "$start–$end")
              start += 50
            }
          }
        }
      }

      val rangedDeckCards = remember(deckCards, chunkRanges, selectedRangeIndex) {
        if (chunkRanges.isEmpty() || selectedRangeIndex <= 0 || selectedRangeIndex > chunkRanges.lastIndex) {
          deckCards
        } else {
          val startRank = chunkRanges[selectedRangeIndex].first
          val endRank = startRank + 49
          deckCards.filter { it.card.frequencyRank in startRank..endRank }
        }
      }

      val rangeAllCount = rangedDeckCards.size
      val rangeReviewCount = rangedDeckCards.count { it.status == VocabStatus.REVIEW }
      val rangeLearnedCount = rangedDeckCards.count { it.status == VocabStatus.LEARNED }
      val rangeNewCount = rangedDeckCards.count { it.status == VocabStatus.NEW }

      val filteredCards = remember(rangedDeckCards, filter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        rangedDeckCards.filter { item ->
          val matchesFilter = when (filter) {
            VocabFilter.ALL -> true
            VocabFilter.DUE_AND_REVIEW -> item.status == VocabStatus.REVIEW
            VocabFilter.LEARNED -> item.status == VocabStatus.LEARNED
            VocabFilter.NEW -> item.status == VocabStatus.NEW
          }
          val matchesSearch = q.isEmpty() ||
            item.card.word.lowercase().contains(q) ||
            item.card.turkishMeaning.lowercase().contains(q) ||
            item.card.usageNote.lowercase().contains(q) ||
            item.card.synonyms.any { it.lowercase().contains(q) }
          matchesFilter && matchesSearch
        }
      }

      if (showReminderDialog) {
        ReminderSettingsDialog(
          profile = userProfile,
          onDismiss = { showReminderDialog = false },
          onSave = { enabled, hour, minute, interval ->
            showReminderDialog = false
            onSaveReminderSettings(enabled, hour, minute, interval)
            if (enabled) {
              requestNotificationPermissionIfNeeded {}
            }
          },
          onTestNow = {
            requestNotificationPermissionIfNeeded {
              onSendTestNotification()
            }
          },
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          ReminderSummaryCard(
            profile = userProfile,
            workState = reminderWorkState,
            deckTitle = selectedDeck.titleTr,
            deckLearnedCount = deckLearnedCount,
            deckTotalCount = deckCards.size,
            deckReviewCount = deckReviewCount,
            deckDueCount = deckDueCount,
            totalLearnedCount = totalLearnedCount,
            totalCardsCount = allCards.size,
            totalReviewCount = totalReviewCount,
            totalDueCount = totalDueCount,
            onOpenSettings = { showReminderDialog = true },
          )
        }

        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.secondary,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Bolt,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSecondary,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Kelime Avı (8 sn)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = "5 Türkçe seçenek • 3 yanlışta biter • Süre dolunca yanlış sayılmaz",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Button(
                onClick = { onStartWordHunt(allCards.map { it.card }) },
                enabled = allCards.size >= 5,
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("start_word_hunt_button"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Başla")
              }
            }
          }
        }

        item {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Çalışma Desteleri (${allCards.size} Kart)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(VocabDeck.entries, key = { it.name }) { deck ->
                val countInDeck = allCards.count { it.card.deck == deck }
                val learnedInDeck = allCards.count { it.card.deck == deck && it.status == VocabStatus.LEARNED }
                FilterChip(
                  selected = selectedDeck == deck,
                  onClick = {
                    selectedDeck = deck
                    selectedRangeIndex = 0
                  },
                  label = { Text("${deck.shortTitle} ($learnedInDeck/$countInDeck)") },
                  modifier = Modifier.testTag("vocab_deck_${deck.name.lowercase()}"),
                )
              }
            }
          }
        }

        item {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            VocabViewMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(idx, VocabViewMode.entries.size),
                selected = viewMode == mode,
                onClick = { viewMode = mode },
                icon = {
                  Icon(
                    imageVector = if (mode == VocabViewMode.FLASHCARDS) Icons.Filled.Style else Icons.AutoMirrored.Filled.ViewList,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                modifier = Modifier.testTag("vocab_mode_${mode.name.lowercase()}"),
              ) {
                Text(mode.labelTr, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }

        if (chunkRanges.isNotEmpty()) {
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(chunkRanges.indices.toList()) { idx ->
                val (_, rangeLabel) = chunkRanges[idx]
                FilterChip(
                  selected = selectedRangeIndex == idx,
                  onClick = { selectedRangeIndex = idx },
                  label = { Text(if (idx == 0) rangeLabel else "Set $rangeLabel") },
                  modifier = Modifier.testTag("vocab_range_$idx"),
                )
              }
            }
          }
        }

        item {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VocabFilter.entries.forEach { f ->
              val count = when (f) {
                VocabFilter.ALL -> rangeAllCount
                VocabFilter.DUE_AND_REVIEW -> rangeReviewCount
                VocabFilter.LEARNED -> rangeLearnedCount
                VocabFilter.NEW -> rangeNewCount
              }
              FilterChip(
                selected = filter == f,
                onClick = { filter = f },
                label = { Text("${f.labelTr} ($count)") },
              )
            }
          }
        }

        if (viewMode == VocabViewMode.FLASHCARDS) {
          item {
            FlashcardStudySection(
              cards = filteredCards,
              deckKey = "${selectedDeck.name}_${selectedRangeIndex}_${filter.name}",
              activeFilter = filter,
              onMarkStatus = onSetStatus,
            )
          }
        } else {
          item {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              placeholder = { Text("Kelime, bağlaç, preposition, eş anlam veya Türkçe anlam ara...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          if (filteredCards.isEmpty()) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Seçilen deste ve filtreye uygun kart bulunamadı.",
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(20.dp),
                )
              }
            }
          } else {
            items(filteredCards, key = { it.card.id }) { item ->
              VocabDatabaseRowCard(
                item = item,
                onMarkLearned = { onSetStatus(item.card, VocabStatus.LEARNED) },
                onMarkReview = { onSetStatus(item.card, VocabStatus.REVIEW) },
              )
            }
          }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}

@Composable
private fun ReminderSummaryCard(
  profile: UserProfile?,
  workState: WorkInfo.State?,
  deckTitle: String,
  deckLearnedCount: Int,
  deckTotalCount: Int,
  deckReviewCount: Int,
  deckDueCount: Int,
  totalLearnedCount: Int,
  totalCardsCount: Int,
  totalReviewCount: Int,
  totalDueCount: Int,
  onOpenSettings: () -> Unit,
) {
  val enabled = profile?.reminderEnabled ?: true
  val hour = (profile?.reminderHour ?: 20L).toInt().toString().padStart(2, '0')
  val minute = (profile?.reminderMinute ?: 0L).toInt().toString().padStart(2, '0')
  val interval = (profile?.reminderIntervalDays ?: 1L).toInt()
  val deckProgress = if (deckTotalCount > 0) deckLearnedCount.toFloat() / deckTotalCount.toFloat() else 0f

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = deckTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "$deckLearnedCount / $deckTotalCount öğrenildi • $deckReviewCount tekrar ($deckDueCount vadesi geldi)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("vocab_reminder_settings_button"),
        ) {
          Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (enabled) "$hour:$minute" else "Kapalı")
        }
      }
      LinearProgressIndicator(
        progress = { deckProgress.coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(999.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
      )
      Text(
        text = "Tüm Desteler: $totalLearnedCount / $totalCardsCount öğrenildi • $totalReviewCount tekrar ($totalDueCount vadesi geldi)",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
      )
      val isWorkScheduled = workState == WorkInfo.State.ENQUEUED || workState == WorkInfo.State.RUNNING
      Text(
        text = when {
          enabled && isWorkScheduled ->
            "Aralıklı tekrar zamanlayıcısı aktif (WorkManager) • Her $interval günde bir $hour:$minute saatinde bildirim gönderilir."
          enabled ->
            "Hatırlatıcı aktif: Her $interval günde bir $hour:$minute saatinde tekrar bildirimi gönderilir."
          else ->
            "Düzenli tekrar bildirimleri kapalı. Kalıcı öğrenme için hatırlatıcı açabilirsiniz."
        },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  }
}

@Composable
private fun FlashcardStudySection(
  cards: List<VocabCardWithProgress>,
  deckKey: String,
  activeFilter: VocabFilter,
  onMarkStatus: (VocabCard, VocabStatus) -> Unit,
) {
  if (cards.isEmpty()) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = correctContentColor(), modifier = Modifier.size(36.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text("Bu gruptaki tüm kartları tamamladınız!", style = MaterialTheme.typography.titleSmall)
        Text(
          "Farklı bir deste, set veya filtre seçerek çalışmaya devam edebilirsiniz.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
    return
  }

  var cardIndex by remember(deckKey) { mutableIntStateOf(0) }
  val safeIndex = cardIndex.coerceIn(0, cards.lastIndex)
  val item = cards[safeIndex]
  var flipped by remember(item.card.id) { mutableStateOf(false) }

  val rotation by animateFloatAsState(
    targetValue = if (flipped) 180f else 0f,
    animationSpec = tween(durationMillis = 280),
    label = "flashcard_flip",
  )

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Kart ${safeIndex + 1} / ${cards.size}",
        style = MaterialTheme.typography.labelLarge,
      )
      val okBg = correctContainerColor()
      val okFg = correctContentColor()
      Surface(
        color = when (item.status) {
          VocabStatus.LEARNED -> okBg
          VocabStatus.REVIEW -> MaterialTheme.colorScheme.secondaryContainer
          VocabStatus.NEW -> MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(999.dp),
      ) {
        Text(
          text = item.status.labelTr,
          style = MaterialTheme.typography.labelSmall,
          color = when (item.status) {
            VocabStatus.LEARNED -> okFg
            VocabStatus.REVIEW -> MaterialTheme.colorScheme.onSecondaryContainer
            VocabStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
      shape = MaterialTheme.shapes.extraLarge,
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 340.dp, max = 420.dp)
        .graphicsLayer {
          rotationY = rotation
          cameraDistance = 12f * density
        }
        .testTag("vocab_flashcard")
        .clickable { flipped = !flipped },
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 340.dp)
          .padding(22.dp),
        contentAlignment = Alignment.Center,
      ) {
        if (rotation <= 90f) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = "#${item.card.frequencyRank} • ${item.card.frequencyTier} Sıklık",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(999.dp),
              ) {
                Text(
                  text = item.card.partOfSpeech,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
              text = item.card.word,
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Flip,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = if (item.card.usageNote.isNotBlank()) {
                  "Anlam, kullanım alanı ve örnek için dokunun"
                } else {
                  "Anlamı ve örnek cümleyi görmek için dokunun"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          val synonymsLabel = when (item.card.deck) {
            VocabDeck.PREPOSITIONS -> "Sık Kalıplar"
            VocabDeck.CONJUNCTIONS_50 -> "Eş Değer Yapılar"
            else -> "Eş Anlamlılar"
          }
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .graphicsLayer { rotationY = 180f }
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column {
              Text(
                text = "${item.card.word} • ${item.card.partOfSpeech}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = item.card.turkishMeaning,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (item.card.usageNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = item.card.usageNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  )
                }
              }
              if (item.card.synonyms.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "$synonymsLabel: ${item.card.synonyms.joinToString(", ")}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.tertiary,
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              HorizontalDivider()
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = item.card.exampleEn,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = item.card.exampleTr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = {
          onMarkStatus(item.card, VocabStatus.REVIEW)
          flipped = false
          val staysInFilteredList = activeFilter == VocabFilter.ALL || activeFilter == VocabFilter.DUE_AND_REVIEW
          cardIndex = if (staysInFilteredList) {
            if (safeIndex < cards.lastIndex) safeIndex + 1 else 0
          } else {
            safeIndex
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = ButtonAmberSolid,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("vocab_mark_review_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Tekrar Edilecek")
      }

      Button(
        onClick = {
          onMarkStatus(item.card, VocabStatus.LEARNED)
          flipped = false
          val staysInFilteredList = activeFilter == VocabFilter.ALL || activeFilter == VocabFilter.LEARNED
          cardIndex = if (staysInFilteredList) {
            if (safeIndex < cards.lastIndex) safeIndex + 1 else 0
          } else {
            safeIndex
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = ButtonEmeraldSolid,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("vocab_mark_learned_button"),
      ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Öğrenildi")
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TextButton(
        onClick = {
          flipped = false
          cardIndex = if (safeIndex > 0) safeIndex - 1 else cards.lastIndex
        },
      ) {
        Text("Önceki Kart")
      }
      TextButton(
        onClick = {
          flipped = false
          cardIndex = if (safeIndex < cards.lastIndex) safeIndex + 1 else 0
        },
      ) {
        Text("Sonraki Kart")
      }
    }
  }
}

@Composable
private fun VocabDatabaseRowCard(
  item: VocabCardWithProgress,
  onMarkLearned: () -> Unit,
  onMarkReview: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "#${item.card.frequencyRank} ${item.card.word}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "${item.card.partOfSpeech} • ${item.card.frequencyTier} Sıklık",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        val okBg = correctContainerColor()
        val okFg = correctContentColor()
        Surface(
          color = when (item.status) {
            VocabStatus.LEARNED -> okBg
            VocabStatus.REVIEW -> MaterialTheme.colorScheme.secondaryContainer
            VocabStatus.NEW -> MaterialTheme.colorScheme.surfaceVariant
          },
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = item.status.labelTr,
            style = MaterialTheme.typography.labelSmall,
            color = when (item.status) {
              VocabStatus.LEARNED -> okFg
              VocabStatus.REVIEW -> MaterialTheme.colorScheme.onSecondaryContainer
              VocabStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
      Text(item.card.turkishMeaning, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      if (item.card.usageNote.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = item.card.usageNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
      val rowSynLabel = when (item.card.deck) {
        VocabDeck.PREPOSITIONS -> "Sık kalıplar"
        VocabDeck.CONJUNCTIONS_50 -> "Eş değer"
        else -> "Eş anlam"
      }
      Text(
        text = "$rowSynLabel: ${item.card.synonyms.joinToString(", ")}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.tertiary,
      )
      Text(item.card.exampleEn, style = MaterialTheme.typography.bodySmall)
      Text(
        text = item.card.exampleTr,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onMarkReview,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Tekrar Edilecek", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
          onClick = onMarkLearned,
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Öğrenildi", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderSettingsDialog(
  profile: UserProfile?,
  onDismiss: () -> Unit,
  onSave: (Boolean, Int, Int, Int) -> Unit,
  onTestNow: () -> Unit,
) {
  var enabled by remember { mutableStateOf(profile?.reminderEnabled ?: true) }
  var hour by remember { mutableIntStateOf((profile?.reminderHour ?: 20L).toInt()) }
  var minute by remember { mutableIntStateOf((profile?.reminderMinute ?: 0L).toInt()) }
  var intervalDays by remember { mutableIntStateOf((profile?.reminderIntervalDays ?: 1L).toInt()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Kelime Tekrar Hatırlatıcısı") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Düzenli Bildirimler", style = MaterialTheme.typography.titleSmall)
          Switch(checked = enabled, onCheckedChange = { enabled = it })
        }

        Text("Bildirim Saati", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(9 to 0, 13 to 0, 20 to 0, 21 to 30).forEach { (h, m) ->
            val label = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
            FilterChip(
              selected = hour == h && minute == m,
              onClick = {
                hour = h
                minute = m
              },
              label = { Text(label) },
            )
          }
        }

        Text("Tekrar Sıklığı", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          listOf(1 to "Her Gün", 2 to "2 Günde", 3 to "3 Günde").forEach { (days, label) ->
            FilterChip(
              selected = intervalDays == days,
              onClick = { intervalDays = days },
              label = { Text(label) },
            )
          }
        }

        OutlinedButton(
          onClick = onTestNow,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("vocab_reminder_test_button"),
        ) {
          Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Şimdi Örnek Bildirim Gönder")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(enabled, hour, minute, intervalDays) },
        modifier = Modifier.testTag("vocab_reminder_save_button"),
      ) {
        Text("Kaydet")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Kapat") }
    },
  )
}

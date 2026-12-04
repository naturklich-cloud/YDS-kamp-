package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReadingWorkshopCatalog
import com.example.model.ReadingArticle
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.ui.theme.HeroNavyEnd
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.pastelMintBg
import com.example.ui.theme.pastelMintIcon
import com.example.ui.theme.pastelPeachBg
import com.example.ui.theme.pastelPeachIcon
import com.example.ui.theme.pastelSkyBg
import com.example.ui.theme.pastelSkyIcon
import com.example.viewmodel.ReadingRefillState
import com.example.viewmodel.ReadingRefillStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingWorkshopScreen(
  articles: List<ReadingArticle>,
  readArticleIds: Set<String>,
  refillState: ReadingRefillState,
  snackbarHostState: SnackbarHostState? = null,
  onSelectArticle: (ReadingArticle) -> Unit,
  onStartRefillNow: () -> Unit,
  onPauseRefill: () -> Unit,
  onResumeRefill: () -> Unit,
  onStartReadingPractice: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val allArticles = articles
  var selectedLevel by remember { mutableStateOf<ReadingLevel?>(null) }
  var selectedDomain by remember { mutableStateOf<ReadingDomain?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  val filteredArticles = remember(allArticles, selectedLevel, selectedDomain, searchQuery) {
    ReadingWorkshopCatalog.filterArticles(
      level = selectedLevel,
      domain = selectedDomain,
      query = searchQuery,
      articles = allArticles,
    )
  }

  val readCount = remember(readArticleIds, allArticles) {
    allArticles.count { it.id in readArticleIds }
  }
  val readProgress = if (allArticles.isNotEmpty()) readCount.toFloat() / allArticles.size.toFloat() else 0f
  val allCompleted = allArticles.isNotEmpty() && readCount >= allArticles.size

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
            modifier = Modifier.testTag("reading_workshop_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Ana sayfaya dön",
            )
          }
        },
        title = {
          Text(
            text = "Okuma Atölyesi",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
            fontWeight = FontWeight.Bold,
          )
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
        modifier = Modifier
          .widthIn(max = 840.dp)
          .fillMaxSize()
          .testTag("reading_workshop_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1) HERO BANNER
        item {
          Surface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors = listOf(HeroNavyStart, HeroNavyEnd),
                  )
                )
                .padding(20.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(44.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        tint = Color(0xFF5EEAD4),
                        modifier = Modifier.size(24.dp),
                      )
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Seviyeli Akademik Metinler",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                    Text(
                      text = "Cümle öğeleri, bağlaçlar, Türkçe çeviri ve akademik kelime analizi",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color.White.copy(alpha = 0.84f),
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Okunan Metin: $readCount / ${allArticles.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF86EFAC),
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "B1 • B2 • C1",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                  )
                }

                LinearProgressIndicator(
                  progress = { readProgress.coerceIn(0f, 1f) },
                  color = Color(0xFF5EEAD4),
                  trackColor = Color.White.copy(alpha = 0.2f),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                )
              }
            }
          }
        }

        // 1B) AUTO-REFILL BANNER (RUNNING / PAUSED / COMPLETED / ALL READ)
        if (refillState.status != ReadingRefillStatus.IDLE || allCompleted) {
          item {
            ReadingRefillStatusBanner(
              refillState = refillState,
              allCompleted = allCompleted,
              onStartRefillNow = onStartRefillNow,
              onPauseRefill = onPauseRefill,
              onResumeRefill = onResumeRefill,
            )
          }
        }

        // 2) LEVEL FILTER CHIPS
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Seviye Seç",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              FilterChip(
                selected = selectedLevel == null,
                onClick = { selectedLevel = null },
                label = { Text("Tümü (${allArticles.size})") },
                modifier = Modifier.testTag("reading_level_all"),
              )
              ReadingLevel.entries.forEach { level ->
                val count = allArticles.count { it.level == level }
                FilterChip(
                  selected = selectedLevel == level,
                  onClick = { selectedLevel = if (selectedLevel == level) null else level },
                  label = { Text("${level.code} ${level.labelTr} ($count)") },
                  modifier = Modifier.testTag("reading_level_${level.code.lowercase()}"),
                )
              }
            }
            if (selectedLevel != null) {
              Text(
                text = "${selectedLevel!!.targetBandTr} • ${selectedLevel!!.descriptionTr}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // 3) DOMAIN FILTER ROW & SEARCH
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(
                  selected = selectedDomain == null,
                  onClick = { selectedDomain = null },
                  label = { Text("Tüm Alanlar") },
                )
              }
              items(ReadingDomain.entries) { domain ->
                FilterChip(
                  selected = selectedDomain == domain,
                  onClick = { selectedDomain = if (selectedDomain == domain) null else domain },
                  label = { Text(domain.labelTr) },
                )
              }
            }

            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              placeholder = { Text("Metin başlığı, konu veya akademik kelime ara...") },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reading_search_input"),
            )
          }
        }

        // 4) ARTICLE CARDS
        if (filteredArticles.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, cardBorderColor()),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.MenuBook,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(32.dp),
                )
                Text(
                  text = "Seçilen filtreye uygun metin bulunamadı.",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Seviye veya alan filtresini temizleyerek tüm akademik metinleri görebilirsin.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(filteredArticles, key = { it.id }) { article ->
            ReadingArticleCard(
              article = article,
              isRead = article.id in readArticleIds,
              onClick = { onSelectArticle(article) },
            )
          }
        }

        // 5) PURE YDS READING TEST CTA
        item {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, cardBorderColor()),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Sınav Pratiğine Geç",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Okuma analizi sonrası sadece Okuma Parçası kategorisinden 2 tam parçalık (8 soru) hızlı YDS pratiği çöz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = onStartReadingPractice,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("reading_workshop_start_practice_button"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Okuma Parçası Testi Çöz (8 Soru)")
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
      }
    }
  }
}

@Composable
internal fun readingLevelColors(level: ReadingLevel): Pair<Color, Color> {
  return when (level) {
    ReadingLevel.B1 -> pastelMintBg() to pastelMintIcon()
    ReadingLevel.B2 -> pastelSkyBg() to pastelSkyIcon()
    ReadingLevel.C1 -> pastelPeachBg() to pastelPeachIcon()
  }
}

@Composable
private fun ReadingArticleCard(
  article: ReadingArticle,
  isRead: Boolean,
  onClick: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val (levelBg, levelFg) = readingLevelColors(article.level)

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 1.5.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag("reading_article_card_${article.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(color = levelBg, shape = RoundedCornerShape(999.dp)) {
            Text(
              text = "${article.level.code} • ${article.level.labelTr}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = levelFg,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = article.domain.labelTr,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
          if (article.isAiGenerated) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoAwesome,
                  contentDescription = "Yapay zeka metni",
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "AI",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }

        if (isRead) {
          Surface(
            color = correctContainerColor(),
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Okundu",
                tint = correctContentColor(),
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Okundu",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = correctContentColor(),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = article.title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = article.subtitleTr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = "Metni aç",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(24.dp),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "${article.estimatedMinutes} dk • ${article.wordCount} kelime",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(
            imageVector = Icons.Filled.Translate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "${article.sentences.size} cümle • ${article.allVocabulary.size} akademik terim",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
  }
}

@Composable
private fun ReadingRefillStatusBanner(
  refillState: ReadingRefillState,
  allCompleted: Boolean,
  onStartRefillNow: () -> Unit,
  onPauseRefill: () -> Unit,
  onResumeRefill: () -> Unit,
) {
  val totalRemaining = refillState.remainingB1 + refillState.remainingB2 + refillState.remainingC1
  val progress = if (refillState.targetCount > 0) {
    (refillState.generatedCount.toFloat() / refillState.targetCount.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = if (refillState.status == ReadingRefillStatus.COMPLETED) {
      correctContainerColor()
    } else {
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    },
    border = BorderStroke(1.dp, cardBorderColor()),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("reading_refill_banner"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = if (refillState.status == ReadingRefillStatus.COMPLETED) {
            Icons.Filled.CheckCircle
          } else {
            Icons.Filled.AutoAwesome
          },
          contentDescription = null,
          tint = if (refillState.status == ReadingRefillStatus.COMPLETED) {
            correctContentColor()
          } else {
            MaterialTheme.colorScheme.primary
          },
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          val heading = when (refillState.status) {
            ReadingRefillStatus.RUNNING -> "Yeni Okuma Parçaları Üretiliyor (+30 Metin)"
            ReadingRefillStatus.PAUSED_BY_USER -> "Yeni Metin Üretimi Duraklatıldı"
            ReadingRefillStatus.PAUSED_BY_QUOTA -> "Üretim Geçici Olarak Beklemede"
            ReadingRefillStatus.COMPLETED -> "Yeni Okuma Paketi Hazır!"
            ReadingRefillStatus.IDLE -> "Tüm Metinleri Tamamladın!"
          }
          Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          val body = when {
            refillState.statusMessage.isNotBlank() -> refillState.statusMessage
            allCompleted -> "Bir sonraki girişinde her seviye (B1, B2, C1) için 10'ar yeni akademik metin (toplam 30 metin) otomatik üretilecek."
            else -> ""
          }
          if (body.isNotBlank()) {
            Text(
              text = body,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (refillState.status == ReadingRefillStatus.RUNNING ||
        refillState.status == ReadingRefillStatus.PAUSED_BY_USER ||
        refillState.status == ReadingRefillStatus.PAUSED_BY_QUOTA
      ) {
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp)),
        )
        Text(
          text = "Kalan: B1 (${refillState.remainingB1}) • B2 (${refillState.remainingB2}) • C1 (${refillState.remainingC1})  •  Toplam $totalRemaining",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      when (refillState.status) {
        ReadingRefillStatus.RUNNING -> {
          OutlinedButton(
            onClick = onPauseRefill,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("reading_refill_pause_button"),
          ) {
            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Üretimi Duraklat")
          }
        }
        ReadingRefillStatus.PAUSED_BY_USER,
        ReadingRefillStatus.PAUSED_BY_QUOTA -> {
          Button(
            onClick = onResumeRefill,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("reading_refill_resume_button"),
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Kaldığı Yerden Devam Et ($totalRemaining kaldı)")
          }
        }
        ReadingRefillStatus.IDLE -> {
          if (allCompleted) {
            Button(
              onClick = onStartRefillNow,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("reading_refill_start_now_button"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Şimdi +30 Yeni Metin Üret (Her Seviye 10)")
            }
          }
        }
        ReadingRefillStatus.COMPLETED -> Unit
      }
    }
  }
}

package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExamSubTopicOption
import com.example.data.ExamTopicQuizGroup
import com.example.data.TopicQuizCatalog
import com.example.model.FeedbackMode
import com.example.model.QuestionSourceFilter
import com.example.model.TopicAccentTone
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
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

@Composable
fun ExamHubScreen(
  unsolvedQuestions: List<YdsQuestion>,
  onStartPlacement20: () -> Unit,
  onStartMock80: (Int) -> Unit,
  onStartCustomQuiz: (Set<YdsCategory>, Int, FeedbackMode, QuestionSourceFilter) -> Unit,
  onStartSubTopicQuiz: (ExamSubTopicOption, FeedbackMode) -> Unit,
) {
  var showMockSheet by remember { mutableStateOf(false) }
  var showCustomSheet by remember { mutableStateOf(false) }
  var selectedTopicGroup by remember { mutableStateOf<ExamTopicQuizGroup?>(null) }
  var activeInfoDialog by remember { mutableStateOf<ExamOptionInfoContent?>(null) }

  val topicGroups = remember { TopicQuizCatalog.groups }

  val mintBg = pastelMintBg()
  val mintIcon = pastelMintIcon()
  val peachBg = pastelPeachBg()
  val peachIcon = pastelPeachIcon()
  val lavenderBg = pastelLavenderBg()
  val lavenderIcon = pastelLavenderIcon()
  val indigoBg = pastelIndigoBg()
  val indigoIcon = pastelIndigoIcon()

  val placementInfo = ExamOptionInfoContent(
    title = "Seviye Tespit Sınavı",
    summaryBadge = "20 Soru • 45 Dakika • Puan = Doğru × 5",
    description = "Tüm YDS kategorilerinden dengeli 20 soruyla mevcut seviyeni ölç. Sınav sonunda gerçekçi YDS puan hedefin otomatik önerilir.",
    icon = Icons.Filled.Speed,
    iconBg = mintBg,
    iconTint = mintIcon,
    actionLabel = "Sınavı Başlat",
    onAction = onStartPlacement20,
  )

  val mockInfo = ExamOptionInfoContent(
    title = "Deneme Sınavı",
    summaryBadge = "80 Soru • 120 / 150 / 180 Dakika",
    description = "6 Kelime, 10 Gramer, 10 Cloze Test, 10 Cümle Tamamlama, 6 Çeviri, 20 Okuma, 5 Diyalog, 4 Yakın Anlam, 4 Paragraf ve 5 Anlam Bozan sorusuyla tam sınav simülasyonu. Bitirmeden önce önceki sorulara geri dönebilirsiniz.",
    icon = Icons.Filled.Timer,
    iconBg = peachBg,
    iconTint = peachIcon,
    actionLabel = "Süre Seç & Başlat",
    onAction = { showMockSheet = true },
  )

  val customInfo = ExamOptionInfoContent(
    title = "Özelleştirilebilir Test",
    summaryBadge = "5–50 Soru • Kategori & Mod Seçimi",
    description = "Çalışmak istediğin YDS kategorilerini, soru sayısını ve geri bildirim modunu kendin belirle. Ayarlardan içe aktardığın PDF soruları da arka plandaki soru havuzundan otomatik olarak dâhil edilir.",
    icon = Icons.Filled.Tune,
    iconBg = lavenderBg,
    iconTint = lavenderIcon,
    actionLabel = "Testi Ayarla",
    onAction = { showCustomSheet = true },
  )

  if (showMockSheet) {
    MockExamConfigSheet(
      initialDurationMinutes = 180,
      onStartMock80 = onStartMock80,
      onShowInfo = { activeInfoDialog = mockInfo.copy(actionLabel = null, onAction = null) },
      onDismiss = { showMockSheet = false },
    )
  }

  if (showCustomSheet) {
    CustomQuizConfigSheet(
      unsolvedQuestions = unsolvedQuestions,
      onStartCustomQuiz = onStartCustomQuiz,
      onShowMainInfo = { activeInfoDialog = customInfo.copy(actionLabel = null, onAction = null) },
      onShowSubInfo = { title, desc ->
        activeInfoDialog = ExamOptionInfoContent(
          title = title,
          description = desc,
          icon = Icons.Outlined.Info,
          iconBg = indigoBg,
          iconTint = indigoIcon,
        )
      },
      onDismiss = { showCustomSheet = false },
    )
  }

  val activeGroup = selectedTopicGroup
  if (activeGroup != null) {
    val (gBg, gTint) = accentColorsForTone(activeGroup.accentTone)
    val gIcon = iconForCategory(activeGroup.category)
    TopicSubQuizSheet(
      topicGroup = activeGroup,
      topicIcon = gIcon,
      tileBackground = gBg,
      tileTint = gTint,
      onStartSubTopicQuiz = onStartSubTopicQuiz,
      onShowInfo = {
        activeInfoDialog = ExamOptionInfoContent(
          title = activeGroup.title,
          summaryBadge = activeGroup.infoSummary,
          description = activeGroup.infoDescription,
          icon = gIcon,
          iconBg = gBg,
          iconTint = gTint,
        )
      },
      onDismiss = { selectedTopicGroup = null },
    )
  }

  val dialogInfo = activeInfoDialog
  if (dialogInfo != null) {
    ExamInfoDialog(
      info = dialogInfo,
      onDismiss = { activeInfoDialog = null },
    )
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("exam_hub_list"),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1) SEVİYE TESPİT SINAVI
    item {
      ExamOptionTileCard(
        title = "Seviye Tespit Sınavı",
        icon = Icons.Filled.Speed,
        tileBackground = mintBg,
        tileTint = mintIcon,
        cardTestTag = "exam_hub_start_placement20_button",
        infoTestTag = "exam_info_placement_button",
        onClick = onStartPlacement20,
        onInfoClick = { activeInfoDialog = placementInfo },
      )
    }

    // 2) DENEME SINAVI
    item {
      ExamOptionTileCard(
        title = "Deneme Sınavı",
        icon = Icons.Filled.Timer,
        tileBackground = peachBg,
        tileTint = peachIcon,
        cardTestTag = "exam_hub_open_mock80_card",
        infoTestTag = "exam_info_mock_button",
        onClick = { showMockSheet = true },
        onInfoClick = { activeInfoDialog = mockInfo },
      )
    }

    // 3) ÖZELLEŞTİRİLEBİLİR TEST
    item {
      ExamOptionTileCard(
        title = "Özelleştirilebilir Test",
        icon = Icons.Filled.Tune,
        tileBackground = lavenderBg,
        tileTint = lavenderIcon,
        cardTestTag = "exam_hub_open_custom_card",
        infoTestTag = "exam_info_custom_button",
        onClick = { showCustomSheet = true },
        onInfoClick = { activeInfoDialog = customInfo },
      )
    }

    // 4) KONU TESTLERİ (Alt kırılımlı 10'ar soruluk testler)
    item {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Konu Testleri",
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = 20.sp,
          letterSpacing = (-0.2).sp,
        ),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 2.dp),
      )
    }

    items(topicGroups, key = { it.id }) { group ->
      val (gBg, gTint) = accentColorsForTone(group.accentTone)
      val gIcon = iconForCategory(group.category)
      ExamOptionTileCard(
        title = group.title,
        icon = gIcon,
        tileBackground = gBg,
        tileTint = gTint,
        cardTestTag = "exam_topic_card_${group.category.name.lowercase()}",
        infoTestTag = "exam_topic_info_${group.category.name.lowercase()}",
        onClick = { selectedTopicGroup = group },
        onInfoClick = {
          activeInfoDialog = ExamOptionInfoContent(
            title = group.title,
            summaryBadge = group.infoSummary,
            description = group.infoDescription,
            icon = gIcon,
            iconBg = gBg,
            iconTint = gTint,
            actionLabel = "Alt Konuları Gör",
            onAction = { selectedTopicGroup = group },
          )
        },
      )
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun ExamOptionTileCard(
  title: String,
  icon: ImageVector,
  tileBackground: Color,
  tileTint: Color,
  cardTestTag: String,
  infoTestTag: String,
  onClick: () -> Unit,
  onInfoClick: () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 2.5.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .clickable(onClick = onClick)
      .testTag(cardTestTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 96.dp)
        .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = tileBackground,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.size(58.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tileTint,
            modifier = Modifier.size(29.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(16.dp))

      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontSize = 21.sp,
          lineHeight = 26.sp,
          letterSpacing = (-0.3).sp,
        ),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      Spacer(modifier = Modifier.width(6.dp))

      InfoCircleButton(
        contentDescription = "$title açıklaması",
        testTag = infoTestTag,
        onClick = onInfoClick,
      )
    }
  }
}

@Composable
private fun accentColorsForTone(tone: TopicAccentTone): Pair<Color, Color> {
  return when (tone) {
    TopicAccentTone.LAVENDER -> pastelLavenderBg() to pastelLavenderIcon()
    TopicAccentTone.SKY -> pastelSkyBg() to pastelSkyIcon()
    TopicAccentTone.MINT -> pastelMintBg() to pastelMintIcon()
    TopicAccentTone.PEACH -> pastelPeachBg() to pastelPeachIcon()
    TopicAccentTone.INDIGO -> pastelIndigoBg() to pastelIndigoIcon()
    TopicAccentTone.ROSE -> pastelRoseBg() to pastelRoseIcon()
  }
}

private fun iconForCategory(category: YdsCategory): ImageVector {
  return when (category) {
    YdsCategory.VOCAB -> Icons.Filled.Style
    YdsCategory.GRAMMAR -> Icons.Filled.MenuBook
    YdsCategory.CLOZE_TEST -> Icons.Filled.Extension
    YdsCategory.SENTENCE_COMPLETION -> Icons.Filled.ShortText
    YdsCategory.TRANSLATION -> Icons.Filled.Translate
    YdsCategory.READING -> Icons.Filled.AutoStories
    YdsCategory.DIALOGUE -> Icons.Filled.Forum
    YdsCategory.RESTATEMENT -> Icons.Filled.CompareArrows
    YdsCategory.PARAGRAPH_COMPLETION -> Icons.Filled.Subject
    YdsCategory.IRRELEVANT_SENTENCE -> Icons.Filled.FindInPage
  }
}

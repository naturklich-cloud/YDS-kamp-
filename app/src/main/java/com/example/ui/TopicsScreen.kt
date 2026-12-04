package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.YdsStudyTopicsRepository
import com.example.model.StudyMainTopic
import com.example.model.StudySubTopic
import com.example.model.TopicAccentTone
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
fun TopicsScreen(
  onSelectSubTopic: (StudyMainTopic, StudySubTopic) -> Unit,
) {
  val allTopics = remember { YdsStudyTopicsRepository.allTopics }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var expandedTopicIds by remember { mutableStateOf(setOf(allTopics.firstOrNull()?.id.orEmpty())) }

  val normalizedQuery = searchQuery.trim().lowercase()
  val filteredTopics = remember(allTopics, normalizedQuery) {
    if (normalizedQuery.isBlank()) {
      allTopics
    } else {
      allTopics.mapNotNull { main ->
        val mainMatches = main.title.lowercase().contains(normalizedQuery) ||
          main.subtitle.lowercase().contains(normalizedQuery)
        val matchingSubs = if (mainMatches) {
          main.subTopics
        } else {
          main.subTopics.filter { sub ->
            sub.title.lowercase().contains(normalizedQuery) ||
              sub.badge.lowercase().contains(normalizedQuery) ||
              sub.summary.lowercase().contains(normalizedQuery)
          }
        }
        if (matchingSubs.isNotEmpty()) main.copy(subTopics = matchingSubs) else null
      }
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("topics_screen_list"),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Konu Anlatımları",
          style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = 23.sp,
            letterSpacing = (-0.3).sp,
          ),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Konu, soru tipi veya taktik ara...") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.testTag("topics_clear_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Aramayı temizle",
                )
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = cardBorderColor(),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("topics_search_input"),
        )
      }
    }

    if (filteredTopics.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, cardBorderColor()),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoStories,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = "Eşleşen konu bulunamadı",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    } else {
      items(filteredTopics, key = { it.id }) { mainTopic ->
        val isExpanded = normalizedQuery.isNotBlank() || mainTopic.id in expandedTopicIds
        MainTopicAccordionCard(
          mainTopic = mainTopic,
          isExpanded = isExpanded,
          onToggleExpand = {
            expandedTopicIds = if (mainTopic.id in expandedTopicIds) {
              expandedTopicIds - mainTopic.id
            } else {
              expandedTopicIds + mainTopic.id
            }
          },
          onSelectSubTopic = { sub -> onSelectSubTopic(mainTopic, sub) },
        )
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun MainTopicAccordionCard(
  mainTopic: StudyMainTopic,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  onSelectSubTopic: (StudySubTopic) -> Unit,
) {
  val isDark = LocalIsDarkTheme.current
  val (tileBg, tileTint, icon) = topicAccentVisuals(mainTopic.accentTone)
  val chevronRotation by animateFloatAsState(
    targetValue = if (isExpanded) 180f else 0f,
    animationSpec = tween(durationMillis = 220),
    label = "topicChevronRotation",
  )

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isExpanded) 1.4.dp else 1.dp,
      color = if (isExpanded) tileTint.copy(alpha = 0.45f) else cardBorderColor(),
    ),
    shadowElevation = if (isDark) 0.dp else 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .testTag("main_topic_card_${mainTopic.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Main Topic Header Row (Clickable to expand/collapse subtopics)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 86.dp)
          .clickable(onClick = onToggleExpand)
          .padding(horizontal = 16.dp, vertical = 16.dp)
          .testTag("main_topic_header_${mainTopic.id}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = tileBg,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.size(54.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = tileTint,
              modifier = Modifier.size(27.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = mainTopic.title,
            style = MaterialTheme.typography.titleLarge.copy(
              fontSize = 19.sp,
              lineHeight = 24.sp,
              letterSpacing = (-0.2).sp,
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Surface(
            color = tileBg,
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = "${mainTopic.subTopics.size} Alt Başlık",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = tileTint,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.size(40.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.ExpandMore,
            contentDescription = if (isExpanded) "Alt başlıkları gizle" else "Alt başlıkları göster",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .size(26.dp)
              .rotate(chevronRotation),
          )
        }
      }

      // Expandable Subtopics List underneath the Main Topic
      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(140)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
        ) {
          HorizontalDivider(
            color = cardBorderColor(),
            modifier = Modifier.padding(bottom = 8.dp),
          )

          mainTopic.subTopics.forEachIndexed { index, subTopic ->
            SubTopicRowItem(
              index = index + 1,
              subTopic = subTopic,
              accentBg = tileBg,
              accentTint = tileTint,
              onClick = { onSelectSubTopic(subTopic) },
            )
            if (index < mainTopic.subTopics.lastIndex) {
              Spacer(modifier = Modifier.height(6.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SubTopicRowItem(
  index: Int,
  subTopic: StudySubTopic,
  accentBg: Color,
  accentTint: Color,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("sub_topic_row_${subTopic.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 58.dp)
        .padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = accentBg,
        shape = CircleShape,
        modifier = Modifier.size(30.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "$index",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accentTint,
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Text(
        text = subTopic.title,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 15.5.sp,
          lineHeight = 20.sp,
        ),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      Spacer(modifier = Modifier.width(8.dp))

      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "${subTopic.title} konusunu aç",
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
internal fun topicAccentVisuals(tone: TopicAccentTone): Triple<Color, Color, ImageVector> {
  return when (tone) {
    TopicAccentTone.LAVENDER -> Triple(pastelLavenderBg(), pastelLavenderIcon(), Icons.Filled.MenuBook)
    TopicAccentTone.SKY -> Triple(pastelSkyBg(), pastelSkyIcon(), Icons.Filled.Style)
    TopicAccentTone.MINT -> Triple(pastelMintBg(), pastelMintIcon(), Icons.Filled.Extension)
    TopicAccentTone.PEACH -> Triple(pastelPeachBg(), pastelPeachIcon(), Icons.Filled.AutoStories)
    TopicAccentTone.INDIGO -> Triple(pastelIndigoBg(), pastelIndigoIcon(), Icons.Filled.Translate)
    TopicAccentTone.ROSE -> Triple(pastelRoseBg(), pastelRoseIcon(), Icons.Filled.Forum)
  }
}

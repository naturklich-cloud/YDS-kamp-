package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StudyMainTopic
import com.example.model.StudySubTopic
import com.example.model.TopicWorkedExample
import com.example.model.YdsCategory
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor
import com.example.ui.theme.pastelMintBg
import com.example.ui.theme.pastelMintIcon
import com.example.ui.theme.pastelPeachBg
import com.example.ui.theme.pastelPeachIcon
import com.example.ui.theme.wrongContainerColor
import com.example.ui.theme.wrongContentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailScreen(
  mainTopic: StudyMainTopic,
  subTopic: StudySubTopic,
  onStartTopicPractice: (YdsCategory) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val isDark = LocalIsDarkTheme.current
  val (accentBg, accentTint, topicIcon) = topicAccentVisuals(mainTopic.accentTone)

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("topic_detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Konulara geri dön",
            )
          }
        },
        title = {
          Column {
            Text(
              text = mainTopic.title,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = subTopic.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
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
        modifier = Modifier
          .widthIn(max = 840.dp)
          .fillMaxSize()
          .testTag("topic_detail_scroll"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // 1) HERO SUMMARY CARD
        item {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, cardBorderColor()),
            shadowElevation = if (isDark) 0.dp else 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  color = accentBg,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.size(48.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = topicIcon,
                      contentDescription = null,
                      tint = accentTint,
                      modifier = Modifier.size(25.dp),
                    )
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Surface(
                    color = accentBg,
                    shape = RoundedCornerShape(999.dp),
                  ) {
                    Text(
                      text = subTopic.badge,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = accentTint,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = subTopic.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              Text(
                text = subTopic.summary,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // 2) KEY RULES SECTION
        item {
          LessonSectionCard(
            title = "Temel Kurallar & Özet",
            icon = Icons.Filled.School,
            iconBg = accentBg,
            iconTint = accentTint,
          ) {
            subTopic.keyRules.forEach { rule ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = accentTint,
                  modifier = Modifier
                    .padding(top = 3.dp)
                    .size(18.dp),
                )
                Text(
                  text = rule,
                  style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        // 3) QUESTION TYPES SECTION
        item {
          LessonSectionCard(
            title = "Karşılaşacağın Soru Tipleri",
            icon = Icons.Filled.Rule,
            iconBg = pastelPeachBg(),
            iconTint = pastelPeachIcon(),
          ) {
            subTopic.questionTypes.forEachIndexed { idx, qType ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = CircleShape,
                    color = pastelPeachBg(),
                    modifier = Modifier.size(26.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = pastelPeachIcon(),
                      )
                    }
                  }
                  Text(
                    text = qType,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }

        // 4) SOLVING TACTICS SECTION
        item {
          LessonSectionCard(
            title = "Sınavda Çözüm Taktikleri",
            icon = Icons.Filled.Lightbulb,
            iconBg = pastelMintBg(),
            iconTint = pastelMintIcon(),
          ) {
            subTopic.solvingTactics.forEach { tactic ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = pastelMintBg().copy(alpha = 0.45f),
                border = BorderStroke(1.dp, pastelMintIcon().copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = tactic,
                  style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                )
              }
            }
          }
        }

        // 5) INTERACTIVE WORKED EXAMPLE & STEP-BY-STEP SOLUTION
        item {
          WorkedExampleCard(
            example = subTopic.example,
            accentBg = accentBg,
            accentTint = accentTint,
          )
        }

        // 6) PRACTICE CTA BUTTON
        item {
          Button(
            onClick = { onStartTopicPractice(subTopic.relatedCategory) },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("topic_detail_practice_button"),
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${subTopic.relatedCategory.shortTitle} Alanından 10 Soru Çöz",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun LessonSectionCard(
  title: String,
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  content: @Composable () -> Unit,
) {
  val isDark = LocalIsDarkTheme.current

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 1.5.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = iconBg,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = iconTint,
              modifier = Modifier.size(21.dp),
            )
          }
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      content()
    }
  }
}

@Composable
private fun WorkedExampleCard(
  example: TopicWorkedExample,
  accentBg: Color,
  accentTint: Color,
) {
  var selectedOption by remember(example.stem) { mutableStateOf<Int?>(null) }
  var showSolution by remember(example.stem) { mutableStateOf(false) }

  LessonSectionCard(
    title = "Örnek Soru & Taktiksel Çözüm",
    icon = Icons.Filled.Quiz,
    iconBg = accentBg,
    iconTint = accentTint,
  ) {
    if (!example.passage.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = example.passage,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(14.dp),
        )
      }
    }

    Text(
      text = example.stem,
      style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      example.options.forEachIndexed { idx, optionText ->
        val isPicked = selectedOption == idx
        val isCorrect = idx == example.correctIndex
        val revealColors = selectedOption != null || showSolution

        val containerColor = when {
          revealColors && isCorrect -> correctContainerColor()
          revealColors && isPicked && !isCorrect -> wrongContainerColor()
          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        }
        val contentColor = when {
          revealColors && isCorrect -> correctContentColor()
          revealColors && isPicked && !isCorrect -> wrongContentColor()
          else -> MaterialTheme.colorScheme.onSurface
        }
        val borderColor = when {
          revealColors && isCorrect -> correctContentColor().copy(alpha = 0.6f)
          revealColors && isPicked && !isCorrect -> wrongContentColor().copy(alpha = 0.6f)
          else -> cardBorderColor()
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = containerColor,
          border = BorderStroke(1.dp, borderColor),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              selectedOption = idx
              showSolution = true
            }
            .testTag("worked_example_option_$idx"),
        ) {
          Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
          ) {
            Text(
              text = optionText,
              style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
              fontWeight = if (revealColors && (isCorrect || isPicked)) FontWeight.SemiBold else FontWeight.Normal,
              color = contentColor,
            )
          }
        }
      }
    }

    OutlinedButton(
      onClick = { showSolution = !showSolution },
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("worked_example_toggle_solution_button"),
    ) {
      Icon(
        imageVector = if (showSolution) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(if (showSolution) "Çözümü Gizle" else "Adım Adım Çözümü Göster")
    }

    AnimatedVisibility(
      visible = showSolution,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = correctContainerColor().copy(alpha = 0.65f),
        border = BorderStroke(1.dp, correctContentColor().copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Taktiksel Çözüm",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = correctContentColor(),
          )
          Text(
            text = example.tacticalSolution,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

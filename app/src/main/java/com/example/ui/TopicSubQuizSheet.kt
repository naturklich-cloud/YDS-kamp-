package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.model.FeedbackMode
import com.example.ui.theme.cardBorderColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TopicSubQuizSheet(
  topicGroup: ExamTopicQuizGroup,
  topicIcon: ImageVector,
  tileBackground: Color,
  tileTint: Color,
  onStartSubTopicQuiz: (ExamSubTopicOption, FeedbackMode) -> Unit,
  onShowInfo: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var feedbackMode by remember { mutableStateOf(FeedbackMode.INSTANT) }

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
      ) {
        Surface(
          color = tileBackground,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(46.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = topicIcon,
              contentDescription = null,
              tint = tileTint,
              modifier = Modifier.size(24.dp),
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = topicGroup.title,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        InfoCircleButton(
          contentDescription = "${topicGroup.title} açıklaması",
          testTag = "topic_sub_sheet_info_${topicGroup.id}",
          onClick = onShowInfo,
        )
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        FeedbackMode.entries.forEachIndexed { idx, mode ->
          SegmentedButton(
            shape = SegmentedButtonDefaults.itemShape(idx, FeedbackMode.entries.size),
            selected = feedbackMode == mode,
            onClick = { feedbackMode = mode },
            modifier = Modifier.testTag("subtopic_feedback_${mode.name.lowercase()}"),
          ) {
            Text(
              text = if (mode == FeedbackMode.INSTANT) "Anında Kontrol" else "Test Sonu Kontrol",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        topicGroup.subTopics.forEachIndexed { idx, subTopic ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, cardBorderColor()),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(18.dp))
              .clickable {
                onDismiss()
                onStartSubTopicQuiz(subTopic, feedbackMode)
              }
              .testTag("subtopic_quiz_row_${subTopic.id}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = tileBackground,
                shape = CircleShape,
                modifier = Modifier.size(34.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tileTint,
                  )
                }
              }

              Spacer(modifier = Modifier.width(12.dp))

              Text(
                text = subTopic.title,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 16.sp,
                  lineHeight = 21.sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )

              Spacer(modifier = Modifier.width(8.dp))

              Surface(
                color = tileBackground,
                shape = RoundedCornerShape(999.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Text(
                    text = "${subTopic.questionCount} Soru",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tileTint,
                  )
                  Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "${subTopic.title} testini başlat",
                    tint = tileTint,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}

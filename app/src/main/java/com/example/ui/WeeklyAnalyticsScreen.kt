package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyAnalyticsPoint
import com.example.model.WeeklyAnalyticsSummary
import com.example.model.WeeklyCategoryStat
import com.example.ui.theme.HeroNavyEnd
import com.example.ui.theme.HeroNavyMid
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.correctContainerColor
import com.example.ui.theme.correctContentColor
import com.example.viewmodel.DashboardSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyAnalyticsScreen(
  summary: DashboardSummary,
  onBack: () -> Unit,
  onOpenStatistics: (() -> Unit)? = null,
) {
  BackHandler(onBack = onBack)

  val weekly = summary.weeklyAnalytics
  val targetScore = summary.profile.targetScore.toInt().coerceIn(50, 100)
  var selectedDayIndex by remember(weekly.days.size) {
    mutableIntStateOf((weekly.days.lastIndex).coerceAtLeast(0))
  }
  var animationPlayed by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { animationPlayed = true }

  val animProgress by animateFloatAsState(
    targetValue = if (animationPlayed) 1f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessLow,
    ),
    label = "weekly_charts_reveal",
  )

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "Haftalık Grafik Raporu",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("weekly_charts_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Geri dön",
            )
          }
        },
        actions = {
          if (onOpenStatistics != null) {
            androidx.compose.material3.TextButton(
              onClick = onOpenStatistics,
              modifier = Modifier.testTag("weekly_charts_open_history_button"),
            ) {
              Text(
                text = "Geçmiş",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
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
          .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // 1) WEEKLY OVERVIEW RING GAUGE HERO
        item {
          WeeklyOverviewHeroCard(
            weekly = weekly,
            animProgress = animProgress,
          )
        }

        // 2) 7-DAY SUCCESS ACCURACY LINE & AREA CHART
        item {
          WeeklyAccuracyLineChartCard(
            days = weekly.days,
            targetScore = targetScore,
            trendDelta = weekly.accuracyTrendDelta,
            selectedIndex = selectedDayIndex,
            animProgress = animProgress,
            onSelectDay = { selectedDayIndex = it },
          )
        }

        // 3) 7-DAY TASK COMPLETION BAR CHART
        item {
          WeeklyTaskCompletionBarChartCard(
            days = weekly.days,
            weeklyCompletionRate = weekly.weeklyTaskCompletionRate,
            weeklyTasksCompleted = weekly.weeklyTasksCompleted,
            weeklyTasksTotal = weekly.weeklyTasksTotal,
            selectedIndex = selectedDayIndex,
            animProgress = animProgress,
            onSelectDay = { selectedDayIndex = it },
          )
        }

        // 4) 7-DAY SOLVED QUESTION VOLUME CHART
        item {
          WeeklyQuestionVolumeCard(
            days = weekly.days,
            dailyTargetQuestions = summary.dailyPlan.targetQuestionCount,
            selectedIndex = selectedDayIndex,
            animProgress = animProgress,
            onSelectDay = { selectedDayIndex = it },
          )
        }

        // 5) WEEKLY CATEGORY PERFORMANCE SUMMARY
        if (weekly.categoryStats.isNotEmpty()) {
          item {
            WeeklyCategoryPerformanceCard(stats = weekly.categoryStats)
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun WeeklyOverviewHeroCard(
  weekly: WeeklyAnalyticsSummary,
  animProgress: Float,
) {
  val ringFraction = ((weekly.weeklyTaskCompletionRate / 100f) * animProgress).coerceIn(0f, 1f)
  val goldAccent = Color(0xFFFBBF24)
  val emeraldAccent = Color(0xFF34D399)

  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("weekly_overview_hero_card"),
  ) {
    Box(
      modifier = Modifier
        .background(
          Brush.linearGradient(colors = listOf(HeroNavyStart, HeroNavyMid, HeroNavyEnd))
        )
        .padding(20.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          // Animated Circular Progress Ring for Weekly Task Completion Rate
          Box(
            modifier = Modifier.size(116.dp),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val strokeWidth = 11.dp.toPx()
              val diameter = size.minDimension - strokeWidth
              val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f,
              )
              val arcSize = Size(diameter, diameter)

              drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
              drawArc(
                brush = Brush.sweepGradient(listOf(emeraldAccent, goldAccent, emeraldAccent)),
                startAngle = -90f,
                sweepAngle = 360f * ringFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "%${weekly.weeklyTaskCompletionRate}",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
              )
              Text(
                text = "Görev",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Son 7 Gün Özeti",
              style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = "${weekly.weeklyTasksCompleted}/${weekly.weeklyTasksTotal} günlük görev tamamlandı",
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
              color = Color.White.copy(alpha = 0.9f),
            )
            if (weekly.bestDayLabel != null) {
              Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = "En iyi gün: ${weekly.bestDayLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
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
          HeroSubMetric(
            modifier = Modifier.weight(1f),
            value = "%${weekly.weeklyAccuracyPercent}",
            label = "Haftalık Başarı",
          )
          HeroSubMetric(
            modifier = Modifier.weight(1f),
            value = "${weekly.weeklyQuestionsSolved}",
            label = "Çözülen Soru",
          )
          HeroSubMetric(
            modifier = Modifier.weight(1f),
            value = "${weekly.activeDaysCount}/7",
            label = "Aktif Gün",
          )
        }
      }
    }
  }
}

@Composable
private fun HeroSubMetric(
  modifier: Modifier = Modifier,
  value: String,
  label: String,
) {
  Surface(
    color = Color.White.copy(alpha = 0.12f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
        fontWeight = FontWeight.Bold,
        color = Color(0xFFFBBF24),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
        color = Color.White.copy(alpha = 0.88f),
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun WeeklyAccuracyLineChartCard(
  days: List<DailyAnalyticsPoint>,
  targetScore: Int,
  trendDelta: Int?,
  selectedIndex: Int,
  animProgress: Float,
  onSelectDay: (Int) -> Unit,
) {
  val selectedDay = days.getOrNull(selectedIndex)
  val hasAnyAccuracy = days.any { it.accuracyPercent != null }
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
  val surfaceColor = MaterialTheme.colorScheme.surface
  val okColor = correctContentColor()

  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("weekly_accuracy_chart_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.Insights,
            contentDescription = null,
            tint = primaryColor,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = "Haftalık Başarı Grafiği",
              style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Günlük doğruluk oranı (%) • Hedef çizgisi: %$targetScore",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (trendDelta != null) {
          val positive = trendDelta >= 0
          Surface(
            color = if (positive) correctContainerColor() else MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(999.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = if (positive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                contentDescription = null,
                tint = if (positive) okColor else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = if (positive) "+$trendDelta%" else "$trendDelta%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (positive) okColor else MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      if (selectedDay != null) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${selectedDay.dayShortLabel}, ${selectedDay.dayMonthLabel}" + if (selectedDay.isToday) " (Bugün)" else "",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = if (selectedDay.accuracyPercent != null) {
                "%${selectedDay.accuracyPercent} Başarı • ${selectedDay.correctCount}/${selectedDay.questionsSolved} D"
              } else {
                "Bu gün test çözülmedi"
              },
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      if (!hasAnyAccuracy) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Insights,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(30.dp),
            )
            Text(
              text = "Son 7 günde henüz tamamlanan test bulunmuyor.",
              style = MaterialTheme.typography.titleSmall,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Seviye tespiti veya konu testi çözdüğünüzde günlük başarı eğriniz burada otomatik çizilir.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        // Responsive Canvas Line + Area Chart
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        ) {
          Canvas(
            modifier = Modifier
              .fillMaxSize()
              .padding(top = 12.dp, bottom = 8.dp, start = 8.dp, end = 8.dp),
          ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f || days.isEmpty()) return@Canvas

            val slotCount = days.size
            val stepX = if (slotCount > 1) w / (slotCount - 1).toFloat() else w / 2f

            // Horizontal reference lines (0%, 50%, 100%)
            listOf(0f, 0.5f, 1f).forEach { frac ->
              val y = h * (1f - frac)
              drawLine(
                color = outlineColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
              )
            }

            // Target score dashed horizontal line
            val targetY = h * (1f - (targetScore / 100f).coerceIn(0f, 1f))
            drawLine(
              color = secondaryColor.copy(alpha = 0.75f),
              start = Offset(0f, targetY),
              end = Offset(w, targetY),
              strokeWidth = 1.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            )

            // Collect valid data points
            val validPoints = days.mapIndexedNotNull { idx, point ->
              val acc = point.accuracyPercent ?: return@mapIndexedNotNull null
              val x = if (slotCount > 1) idx * stepX else w / 2f
              val animatedAcc = (acc / 100f) * animProgress
              val y = h * (1f - animatedAcc.coerceIn(0f, 1f))
              idx to Offset(x, y)
            }

            if (validPoints.size >= 2) {
              val linePath = Path().apply {
                moveTo(validPoints.first().second.x, validPoints.first().second.y)
                for (i in 1 until validPoints.size) {
                  val prev = validPoints[i - 1].second
                  val curr = validPoints[i].second
                  val midX = (prev.x + curr.x) / 2f
                  cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
              }

              val areaPath = Path().apply {
                addPath(linePath)
                lineTo(validPoints.last().second.x, h)
                lineTo(validPoints.first().second.x, h)
                close()
              }

              drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                  colors = listOf(
                    primaryColor.copy(alpha = 0.28f),
                    primaryColor.copy(alpha = 0.02f),
                  ),
                  startY = 0f,
                  endY = h,
                ),
              )

              drawPath(
                path = linePath,
                color = primaryColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
              )
            }

            // Draw nodes
            validPoints.forEach { (idx, pt) ->
              val isSelected = idx == selectedIndex
              if (isSelected) {
                drawLine(
                  color = primaryColor.copy(alpha = 0.35f),
                  start = Offset(pt.x, pt.y),
                  end = Offset(pt.x, h),
                  strokeWidth = 1.5.dp.toPx(),
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                )
              }
              drawCircle(
                color = if (isSelected) secondaryColor else primaryColor,
                radius = if (isSelected) 7.5.dp.toPx() else 5.dp.toPx(),
                center = pt,
              )
              drawCircle(
                color = surfaceColor,
                radius = if (isSelected) 3.5.dp.toPx() else 2.2.dp.toPx(),
                center = pt,
              )
            }
          }
        }
      }

      // Interactive 7-day selector pills (>= 48dp touch targets)
      WeeklyDaySelectorRow(
        days = days,
        selectedIndex = selectedIndex,
        onSelectDay = onSelectDay,
        tagPrefix = "accuracy_day_pill",
      )
    }
  }
}

@Composable
private fun WeeklyTaskCompletionBarChartCard(
  days: List<DailyAnalyticsPoint>,
  weeklyCompletionRate: Int,
  weeklyTasksCompleted: Int,
  weeklyTasksTotal: Int,
  selectedIndex: Int,
  animProgress: Float,
  onSelectDay: (Int) -> Unit,
) {
  val okColor = correctContentColor()
  val primaryColor = MaterialTheme.colorScheme.primary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val selectedDay = days.getOrNull(selectedIndex)

  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("weekly_task_completion_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Filled.TaskAlt,
            contentDescription = null,
            tint = okColor,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = "Görev Tamamlama Oranları",
              style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Günlük 3 görev üzerinden haftalık disiplin (%$weeklyCompletionRate)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Surface(
          color = correctContainerColor(),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "$weeklyTasksCompleted/$weeklyTasksTotal",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = okColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      // 7-day rounded vertical bar chart
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(156.dp)
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        days.forEachIndexed { idx, day ->
          val isSelected = idx == selectedIndex
          val fillRatio = ((day.taskCompletionPercent / 100f) * animProgress).coerceIn(0f, 1f)
          val barColor = when {
            day.tasksCompleted >= day.totalTasks -> okColor
            day.tasksCompleted > 0 -> primaryColor
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
          }

          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectDay(idx) }
              .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
          ) {
            Text(
              text = "${day.tasksCompleted}/${day.totalTasks}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              color = if (day.tasksCompleted >= day.totalTasks) okColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
              modifier = Modifier
                .width(26.dp)
                .weight(1f),
              contentAlignment = Alignment.BottomCenter,
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                drawRoundRect(
                  color = trackColor,
                  topLeft = Offset.Zero,
                  size = size,
                  cornerRadius = radius,
                )
                val barHeight = (size.height * fillRatio).coerceAtLeast(
                  if (day.tasksCompleted > 0) 10.dp.toPx() else 4.dp.toPx()
                )
                drawRoundRect(
                  color = barColor,
                  topLeft = Offset(0f, size.height - barHeight),
                  size = Size(size.width, barHeight),
                  cornerRadius = radius,
                )
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = day.dayShortLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Normal,
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (selectedDay != null) {
        Surface(
          color = if (selectedDay.tasksCompleted >= selectedDay.totalTasks) {
            correctContainerColor().copy(alpha = 0.5f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (selectedDay.tasksCompleted >= selectedDay.totalTasks) okColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "${selectedDay.dayShortLabel} (${selectedDay.dayMonthLabel})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Text(
              text = "${selectedDay.tasksCompleted}/${selectedDay.totalTasks} görev (%${selectedDay.taskCompletionPercent})",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (selectedDay.tasksCompleted >= selectedDay.totalTasks) okColor else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WeeklyQuestionVolumeCard(
  days: List<DailyAnalyticsPoint>,
  dailyTargetQuestions: Int,
  selectedIndex: Int,
  animProgress: Float,
  onSelectDay: (Int) -> Unit,
) {
  val maxSolved = maxOf(
    days.maxOfOrNull { it.questionsSolved } ?: 0,
    dailyTargetQuestions.coerceAtLeast(10),
  )

  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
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
          text = "Günlük Çözülen Soru Hacmi",
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Hedef: $dailyTargetQuestions soru/gün",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      days.forEachIndexed { idx, day ->
        val fraction = ((day.questionsSolved.toFloat() / maxSolved.toFloat()) * animProgress).coerceIn(0f, 1f)
        val hitGoal = day.questionsSolved >= dailyTargetQuestions
        val isSelected = idx == selectedIndex

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
              if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              else Color.Transparent
            )
            .clickable { onSelectDay(idx) }
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = day.dayShortLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (day.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (day.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(34.dp),
          )
          LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
              .weight(1f)
              .height(9.dp)
              .clip(RoundedCornerShape(999.dp)),
            color = if (hitGoal) correctContentColor() else MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
          Text(
            text = "${day.questionsSolved} soru",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (hitGoal) correctContentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(56.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun WeeklyCategoryPerformanceCard(stats: List<WeeklyCategoryStat>) {
  Card(
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Bu Hafta Kategori Performansı",
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
        fontWeight = FontWeight.Bold,
      )
      stats.forEach { item ->
        val progress = (item.accuracyPercent / 100f).coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = item.category.titleTr,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "${item.correct}/${item.total} (%${item.accuracyPercent})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(999.dp)),
            color = if (item.accuracyPercent >= 70) correctContentColor() else MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun WeeklyDaySelectorRow(
  days: List<DailyAnalyticsPoint>,
  selectedIndex: Int,
  onSelectDay: (Int) -> Unit,
  tagPrefix: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    days.forEachIndexed { idx, day ->
      val isSelected = idx == selectedIndex
      Surface(
        color = when {
          isSelected -> MaterialTheme.colorScheme.primary
          day.isToday -> MaterialTheme.colorScheme.primaryContainer
          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("${tagPrefix}_$idx")
          .clickable { onSelectDay(idx) },
      ) {
        Column(
          modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = day.dayShortLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = when {
              isSelected -> MaterialTheme.colorScheme.onPrimary
              day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
              else -> MaterialTheme.colorScheme.onSurface
            },
          )
          Text(
            text = day.accuracyPercent?.let { "%$it" } ?: "—",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = when {
              isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
              day.isToday -> MaterialTheme.colorScheme.onPrimaryContainer
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }
    }
  }
}

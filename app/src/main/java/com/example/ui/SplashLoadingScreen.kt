package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun SplashLoadingScreen() {
  val isDark = LocalIsDarkTheme.current
  val context = LocalContext.current

  // Decode logo off the main thread so Frame 1 completes well under Android's 1000ms SurfaceSyncGroup budget
  val logoBitmap by produceState<ImageBitmap?>(initialValue = null, context) {
    value = withContext(Dispatchers.IO) {
      runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeResource(context.resources, R.drawable.app_icon_yds, opts)?.asImageBitmap()
      }.getOrNull()
    }
  }

  val logoScale = remember { Animatable(0.56f) }
  val logoAlpha = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }
  val titleOffsetY = remember { Animatable(28f) }
  val progressAnim = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    withFrameNanos {}
    withFrameNanos {}

    launch {
      logoAlpha.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
      )
    }
    launch {
      logoScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessLow,
        ),
      )
    }
    launch {
      delay(200L)
      launch {
        titleAlpha.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        )
      }
      launch {
        titleOffsetY.animateTo(
          targetValue = 0f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
          ),
        )
      }
    }
    launch {
      delay(150L)
      progressAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
      )
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
  val ringExpand by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "ring_expand",
  )
  val orbitAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "orbit_angle",
  )
  val shimmerShift by infiniteTransition.animateFloat(
    initialValue = -0.6f,
    targetValue = 1.8f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "logo_shimmer",
  )

  val backgroundBrush = if (isDark) {
    Brush.verticalGradient(
      colors = listOf(Color(0xFF0E1529), Color(0xFF151F3A), Color(0xFF10182E)),
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(Color(0xFFFCFBFF), Color(0xFFF6F3FF), Color(0xFFEDF6FF)),
    )
  }

  val titleColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF16192C)
  val subtitleColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF646A82)
  val accentIndigo = if (isDark) Color(0xFFA5B4FC) else Color(0xFF5B4CE6)
  val accentAmber = if (isDark) Color(0xFFFBBF24) else Color(0xFFF59E0B)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(backgroundBrush)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {},
      )
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .testTag("splash_loading_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width * 0.5f, size.height * 0.43f)
      val baseRadius = size.minDimension * 0.25f

      // Expanding luminous ripple ring 1
      val ring1Radius = baseRadius * (0.76f + ringExpand * 1.05f)
      val ring1Alpha = ((1f - ringExpand) * (if (isDark) 0.34f else 0.28f)).coerceIn(0f, 1f)
      drawCircle(
        color = accentIndigo.copy(alpha = ring1Alpha),
        radius = ring1Radius,
        center = center,
        style = Stroke(width = 2.2.dp.toPx()),
      )

      // Delayed expanding golden ring 2
      val shiftedExpand = (ringExpand + 0.48f) % 1f
      val ring2Radius = baseRadius * (0.76f + shiftedExpand * 1.05f)
      val ring2Alpha = ((1f - shiftedExpand) * (if (isDark) 0.26f else 0.22f)).coerceIn(0f, 1f)
      drawCircle(
        color = accentAmber.copy(alpha = ring2Alpha),
        radius = ring2Radius,
        center = center,
        style = Stroke(width = 1.8.dp.toPx()),
      )

      // Smooth orbital arc framing the logo medallion
      val orbitR = 88.dp.toPx()
      drawArc(
        color = accentIndigo.copy(alpha = 0.55f),
        startAngle = orbitAngle,
        sweepAngle = 105f,
        useCenter = false,
        topLeft = Offset(center.x - orbitR, center.y - orbitR),
        size = Size(orbitR * 2f, orbitR * 2f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
      )
      drawArc(
        color = accentAmber.copy(alpha = 0.72f),
        startAngle = (orbitAngle + 180f) % 360f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(center.x - orbitR, center.y - orbitR),
        size = Size(orbitR * 2f, orbitR * 2f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .padding(horizontal = 32.dp)
        .offset(y = (-22).dp),
    ) {
      Surface(
        shape = RoundedCornerShape(34.dp),
        color = if (isDark) Color(0xFF1E293B) else Color.White,
        border = BorderStroke(
          width = 3.dp,
          color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White,
        ),
        shadowElevation = 18.dp,
        modifier = Modifier
          .size(136.dp)
          .scale(logoScale.value)
          .alpha(logoAlpha.value),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .fillMaxSize()
            .padding(5.dp)
            .clip(RoundedCornerShape(29.dp))
            .background(Color(0xFF14213D)),
        ) {
          val bmp = logoBitmap
          if (bmp != null) {
            Image(
              bitmap = bmp,
              contentDescription = "YDS Kampı logosu",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Filled.MenuBook,
              contentDescription = "YDS Kampı logosu",
              tint = Color(0xFFF59E0B),
              modifier = Modifier.size(56.dp),
            )
          }

          Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = size.width * shimmerShift
            drawRect(
              brush = Brush.linearGradient(
                colors = listOf(
                  Color.Transparent,
                  Color.White.copy(alpha = 0.32f),
                  Color.Transparent,
                ),
                start = Offset(startX - size.width * 0.45f, 0f),
                end = Offset(startX + size.width * 0.25f, size.height),
              ),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .alpha(titleAlpha.value)
          .offset { IntOffset(0, titleOffsetY.value.roundToInt()) },
      ) {
        Text(
          text = "YDS Kampı",
          style = MaterialTheme.typography.displaySmall.copy(
            fontSize = 35.sp,
            letterSpacing = (-0.5).sp,
          ),
          color = titleColor,
          fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = "Akademik İngilizce & Sınav Hazırlık",
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
          color = subtitleColor,
          fontWeight = FontWeight.Medium,
        )

        Spacer(modifier = Modifier.height(30.dp))

        Box(
          modifier = Modifier
            .width(204.dp)
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
              if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE7E4F5),
            ),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(progressAnim.value.coerceIn(0f, 1f))
              .fillMaxHeight()
              .clip(RoundedCornerShape(999.dp))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(accentIndigo, Color(0xFF8B5CF6), accentAmber),
                ),
              ),
          )
        }
      }
    }
  }
}

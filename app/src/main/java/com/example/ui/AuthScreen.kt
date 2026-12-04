package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.firebase.GoogleSignInButton
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.cardBorderColor
import com.example.ui.theme.pastelIndigoBg
import com.example.ui.theme.pastelIndigoIcon
import com.example.ui.theme.pastelMintBg
import com.example.ui.theme.pastelMintIcon
import com.example.ui.theme.pastelPeachBg
import com.example.ui.theme.pastelPeachIcon
import com.example.ui.theme.pastelSkyBg
import com.example.ui.theme.pastelSkyIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val isDark = LocalIsDarkTheme.current
  val context = LocalContext.current

  // Decode 1376x768 JPEG off the UI thread with downsampling to prevent main-thread frame stalls
  val heroBitmap by produceState<ImageBitmap?>(initialValue = null, context) {
    value = withContext(Dispatchers.IO) {
      runCatching {
        val opts = BitmapFactory.Options().apply {
          inSampleSize = 2
          inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(context.resources, R.drawable.img_yds_library_hero, opts)?.asImageBitmap()
      }.getOrNull()
    }
  }

  val bgBrush = if (isDark) {
    Brush.verticalGradient(
      colors = listOf(Color(0xFF0F172A), Color(0xFF151F38)),
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(Color(0xFFFCFBFF), Color(0xFFF6F4FC)),
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1) FULL-WIDTH EDITORIAL WELCOME BANNER WITH LARGE TITLE
      Surface(
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, cardBorderColor()),
        shadowElevation = if (isDark) 0.dp else 6.dp,
        modifier = Modifier
          .fillMaxWidth()
          .height(216.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.linearGradient(
                colors = listOf(Color(0xFF3730A3), Color(0xFF5B4CE6), Color(0xFF7C3AED)),
              ),
            ),
        ) {
          val bmp = heroBitmap
          if (bmp != null) {
            Image(
              bitmap = bmp,
              contentDescription = "Modern akademik kütüphane karşılama afişi",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }

          // Smooth indigo bottom scrim preserving warm golden upper light while keeping title crisp
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color(0x081E1B4B),
                    Color(0x4A1E1B4B),
                    Color(0xCC1B1845),
                  ),
                ),
              ),
          )

          Column(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(horizontal = 22.dp, vertical = 20.dp),
          ) {
            Text(
              text = "YDS Kampı",
              style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 34.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.4).sp,
              ),
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Akademik İngilizce & Sınav Hazırlık",
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
              color = Color.White.copy(alpha = 0.9f),
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }

      // 2) FOUR LARGE FULL-WIDTH VERTICALLY STACKED PASTEL ICON CARDS
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AuthFeatureCard(
          icon = Icons.Filled.Timer,
          title = "Deneme & Seviye Tespiti",
          subtitle = "20 soru seviye ölçümü & 80 soru YDS",
          tileBg = pastelPeachBg(),
          tileTint = pastelPeachIcon(),
        )
        AuthFeatureCard(
          icon = Icons.Filled.Style,
          title = "Akıllı Kelime Kartları",
          subtitle = "Aralıklı tekrar & 8 sn Kelime Avı",
          tileBg = pastelSkyBg(),
          tileTint = pastelSkyIcon(),
        )
        AuthFeatureCard(
          icon = Icons.Filled.Insights,
          title = "Haftalık Grafik & Arşiv",
          subtitle = "7 günlük trend & tek tık test arşivi",
          tileBg = pastelIndigoBg(),
          tileTint = pastelIndigoIcon(),
        )
        AuthFeatureCard(
          icon = Icons.Filled.CloudDone,
          title = "Kişisel Plan & Bulut Senkron",
          subtitle = "Takvim destekli günlük çalışma planı",
          tileBg = pastelMintBg(),
          tileTint = pastelMintIcon(),
        )
      }

      Spacer(modifier = Modifier.weight(1f, fill = false))

      // 3) PROMINENT GOOGLE SIGN-IN FOOTER
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (errorMessage != null) {
          Card(
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 12.dp),
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        GoogleSignInButton(
          onAuthSuccess = {
            errorMessage = null
            onAuthSuccess()
          },
          onAuthError = { msg -> errorMessage = msg },
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "İlerlemen Google hesabında güvenle senkronize edilir.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun AuthFeatureCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tileBg: Color,
  tileTint: Color,
) {
  val isDark = LocalIsDarkTheme.current
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, cardBorderColor()),
    shadowElevation = if (isDark) 0.dp else 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 84.dp)
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = tileBg,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.size(58.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tileTint,
            modifier = Modifier.size(30.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(16.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

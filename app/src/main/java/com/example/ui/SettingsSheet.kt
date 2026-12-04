package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.model.AiTaskState
import com.example.model.UserProfile
import com.example.ui.theme.cardBorderColor
import com.example.viewmodel.BackgroundGenState
import com.example.viewmodel.BackgroundGenStatus
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
  totalQuestionCount: Int,
  unsolvedQuestionCount: Int,
  bundledQuestionCount: Int,
  customQuestionCount: Int,
  solvedQuestionCount: Int,
  backgroundGenState: BackgroundGenState,
  importState: AiTaskState,
  userProfile: UserProfile?,
  themeMode: AppThemeMode,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onPauseBackgroundGen: () -> Unit,
  onResumeBackgroundGen: () -> Unit,
  onImportPdfUri: (Uri) -> Unit,
  onImportPdfUrl: (String) -> Unit,
  onCancelImport: () -> Unit,
  onResetImportState: () -> Unit,
  onUpdateTargetScore: (Long) -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var targetSlider by remember(userProfile?.targetScore) {
    mutableFloatStateOf((userProfile?.targetScore ?: 80L).toFloat())
  }
  var showUrlInput by remember { mutableStateOf(false) }
  var pdfUrlText by remember { mutableStateOf("") }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri ->
      if (uri != null) {
        onImportPdfUri(uri)
      }
    },
  )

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
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Ayarlar",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Ayarları kapat")
        }
      }

      // 1) Görünüm Teması
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorderColor()),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Görünüm Teması",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AppThemeMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size),
                selected = themeMode == mode,
                onClick = { onSelectThemeMode(mode) },
                icon = {
                  Icon(
                    imageVector = if (mode == AppThemeMode.LIGHT) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
              ) {
                Text(mode.labelTr)
              }
            }
          }
        }
      }

      // 2) Sadeleştirilmiş Soru Havuzu, Yapay Zeka Üretimi & PDF İçe Aktarma
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorderColor()),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          val remainingCount = unsolvedQuestionCount.coerceAtLeast(0)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Soru Havuzu & PDF",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = "$totalQuestionCount Soru",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                  .padding(horizontal = 10.dp, vertical = 4.dp)
                  .testTag("settings_total_questions"),
              )
            }
          }

          Text(
            text = "Çözülmemiş: $remainingCount • Çözülen: $solvedQuestionCount • Arşiv: $bundledQuestionCount • AI/PDF: $customQuestionCount",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Yapay Zeka Arka Plan Üretimi (sade ilerleme çubuğu + kontrol)
          val progress = (backgroundGenState.generatedCount.toFloat() / backgroundGenState.targetCount.toFloat().coerceAtLeast(1f))
            .coerceIn(0f, 1f)
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Yapay Zeka Havuzu (${backgroundGenState.generatedCount}/${backgroundGenState.targetCount})",
                style = MaterialTheme.typography.labelLarge,
              )
              if (backgroundGenState.status != BackgroundGenStatus.COMPLETED) {
                TextButton(
                  onClick = {
                    if (backgroundGenState.status == BackgroundGenStatus.RUNNING) {
                      onPauseBackgroundGen()
                    } else {
                      onResumeBackgroundGen()
                    }
                  },
                  modifier = Modifier.testTag("settings_toggle_bg_gen_button"),
                ) {
                  Icon(
                    imageVector = if (backgroundGenState.status == BackgroundGenStatus.RUNNING) {
                      Icons.Filled.Pause
                    } else {
                      Icons.Filled.PlayArrow
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (backgroundGenState.status == BackgroundGenStatus.RUNNING) "Duraklat" else "Devam Et")
                }
              }
            }
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            )
            if (backgroundGenState.statusMessage.isNotBlank()) {
              Text(
                text = backgroundGenState.statusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          HorizontalDivider(color = cardBorderColor())

          // PDF İçe Aktarma (Sadece PDF Seç & PDF Linki; harici site linkleri yok)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                onResetImportState()
                pdfPickerLauncher.launch(arrayOf("application/pdf"))
              },
              enabled = importState !is AiTaskState.Loading,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("import_pdf_button"),
            ) {
              Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("PDF Seç")
            }

            OutlinedButton(
              onClick = { showUrlInput = !showUrlInput },
              enabled = importState !is AiTaskState.Loading,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("toggle_pdf_url_button"),
            ) {
              Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("PDF Linki")
            }
          }

          if (showUrlInput) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = pdfUrlText,
                onValueChange = { pdfUrlText = it },
                label = { Text("PDF bağlantısı (https://...)") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("pdf_url_input"),
              )
              Button(
                onClick = {
                  if (pdfUrlText.isNotBlank()) {
                    onResetImportState()
                    onImportPdfUrl(pdfUrlText.trim())
                  }
                },
                enabled = pdfUrlText.isNotBlank() && importState !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("import_pdf_url_submit_button"),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Havuza İçe Aktar")
              }
            }
          }

          when (importState) {
            is AiTaskState.Idle -> Unit
            is AiTaskState.Loading -> {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  Text(
                    text = importState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                  )
                  TextButton(onClick = onCancelImport) {
                    Icon(Icons.Filled.Close, contentDescription = "İçe aktarmayı iptal et", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("İptal")
                  }
                }
              }
            }
            is AiTaskState.Success -> {
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = importState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
            is AiTaskState.Error -> {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = importState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
          }
        }
      }

      // 3) Hedef YDS Puanı
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardBorderColor()),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val scoreInt = targetSlider.roundToInt()
          Text(
            text = "Hedef YDS Puanı: $scoreInt",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Slider(
            value = targetSlider,
            onValueChange = { targetSlider = it },
            valueRange = 50f..100f,
          )
          OutlinedButton(
            onClick = { onUpdateTargetScore(scoreInt.toLong()) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("Hedef Puanı Kaydet")
          }
        }
      }

      HorizontalDivider(color = cardBorderColor())

      // 4) Hesap ve Çıkış
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = userProfile?.displayName?.ifBlank { "YDS Adayı" } ?: "YDS Adayı",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Google hesabı ile bulut senkronizasyonu aktif",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = {
            onDismiss()
            onSignOut()
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
          ),
          modifier = Modifier.height(48.dp).testTag("settings_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Çıkış")
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

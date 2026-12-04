package com.example.service

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.FirestoreUserRepository
import com.example.data.GeminiAiRepository
import com.example.data.PdfExtractionHelper
import com.example.model.YdsQuestion
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "PdfIngestionService"

sealed interface PdfSource {
  data class ContentUri(val uri: Uri) : PdfSource
  data class RemoteUrl(val url: String) : PdfSource
  data class LocalFile(
    val file: File,
    val displayName: String,
    val deleteAfterProcessing: Boolean = false,
  ) : PdfSource
}

enum class PdfIngestionStage {
  PREPARING,
  ANALYZING_STRUCTURE,
  EXTRACTING_AND_SAVING,
  COMPLETED,
  FAILED,
}

data class PdfIngestionProgress(
  val stage: PdfIngestionStage,
  val message: String,
  val savedCount: Int = 0,
  val skippedDuplicateCount: Int = 0,
  val rejectedCount: Int = 0,
)

data class PdfIngestionSummary(
  val fileName: String,
  val sourceLabel: String,
  val totalPages: Int,
  val savedCount: Int,
  val skippedDuplicateCount: Int,
  val rejectedCount: Int,
  val failedPages: Int,
  val saveWarning: String? = null,
)

sealed interface PdfIngestionEvent {
  data class Progress(val progress: PdfIngestionProgress) : PdfIngestionEvent
  data class Completed(val summary: PdfIngestionSummary) : PdfIngestionEvent
  data class Failed(val message: String, val partialSavedCount: Int) : PdfIngestionEvent
}

/**
 * End-to-end PDF data processing service that ingests external PDF sources (device files, content
 * URIs, or direct HTTPS URLs), extracts questions page-by-page, normalizes them into a consistent
 * schema-validated format via [PdfQuestionNormalizer], deduplicates against existing Firestore
 * records, and persists them incrementally as question documents in Firestore.
 */
class PdfQuestionIngestionService(
  private val appContext: Context,
  private val aiRepo: GeminiAiRepository,
  private val userRepo: FirestoreUserRepository,
  private val aiMutex: Mutex = Mutex(),
) {

  fun ingestAsFlow(
    userId: String,
    source: PdfSource,
  ): Flow<PdfIngestionEvent> = channelFlow {
    val result = ingest(
      userId = userId,
      source = source,
      onProgress = { progress ->
        trySend(PdfIngestionEvent.Progress(progress))
      },
    )
    result.fold(
      onSuccess = { summary -> send(PdfIngestionEvent.Completed(summary)) },
      onFailure = { err ->
        val partial = (err as? PartialPdfIngestionException)?.savedCount ?: 0
        send(
          PdfIngestionEvent.Failed(
            message = err.localizedMessage ?: "PDF veri işleme başarısız oldu.",
            partialSavedCount = partial,
          )
        )
      },
    )
  }

  suspend fun ingest(
    userId: String,
    source: PdfSource,
    onProgress: (PdfIngestionProgress) -> Unit = {},
  ): Result<PdfIngestionSummary> {
    if (userId.isBlank()) {
      return Result.failure(IllegalStateException("Soruları kaydetmek için oturum açmalısınız."))
    }

    onProgress(
      PdfIngestionProgress(
        stage = PdfIngestionStage.PREPARING,
        message = when (source) {
          is PdfSource.RemoteUrl -> "Harici PDF bağlantısı indiriliyor..."
          is PdfSource.ContentUri -> "PDF dosyası hazırlanıyor..."
          is PdfSource.LocalFile -> "PDF belgesi doğrulanıyor..."
        },
      )
    )

    val preparedResult = preparePdfFile(source)
    val prepared = preparedResult.getOrElse { err ->
      onProgress(
        PdfIngestionProgress(
          stage = PdfIngestionStage.FAILED,
          message = err.localizedMessage ?: "PDF kaynağı açılamadı.",
        )
      )
      return Result.failure(err)
    }

    val (pdfFile, fileName, shouldDelete) = prepared
    val sourceLabel = PdfExtractionHelper.buildSourceLabel(fileName)

    var totalSaved = 0
    var totalSkippedDuplicates = 0
    var totalRejected = 0
    var lastSaveWarning: String? = null

    return try {
      onProgress(
        PdfIngestionProgress(
          stage = PdfIngestionStage.ANALYZING_STRUCTURE,
          message = "Mevcut kütüphane kontrol ediliyor ve PDF taranıyor...",
        )
      )

      // Fetch existing Firestore custom question IDs once to guarantee idempotent re-imports
      val knownDocIds = userRepo.fetchCustomQuestionIds(userId)
        .getOrElse { emptySet() }
        .toMutableSet()
      val seenFingerprints = HashSet<String>()

      val extractResult = aiMutex.withLock {
        aiRepo.extractQuestionsFromPdfFile(
          pdfFile = pdfFile,
          fileName = fileName,
          onProgress = { rawProgressMessage ->
            val stage = if (rawProgressMessage.contains("Kapak", ignoreCase = true)) {
              PdfIngestionStage.ANALYZING_STRUCTURE
            } else {
              PdfIngestionStage.EXTRACTING_AND_SAVING
            }
            val statsSuffix = buildStatsSuffix(totalSaved, totalSkippedDuplicates)
            onProgress(
              PdfIngestionProgress(
                stage = stage,
                message = if (statsSuffix.isNotEmpty() && !rawProgressMessage.contains("kaydedildi")) {
                  "$rawProgressMessage $statsSuffix"
                } else {
                  rawProgressMessage
                },
                savedCount = totalSaved,
                skippedDuplicateCount = totalSkippedDuplicates,
                rejectedCount = totalRejected,
              )
            )
          },
          onBatchExtracted = { rawBatch ->
            val normalized = PdfQuestionNormalizer.normalizeBatch(rawBatch, sourceLabel)
            totalRejected += normalized.rejectedCount

            val uniqueToSave = mutableListOf<YdsQuestion>()
            for (question in normalized.validQuestions) {
              val fp = PdfExtractionHelper.questionFingerprint(question)
              val isDuplicate = knownDocIds.contains(question.id) || !seenFingerprints.add(fp)
              if (isDuplicate) {
                totalSkippedDuplicates++
              } else {
                uniqueToSave.add(question)
              }
            }

            if (uniqueToSave.isNotEmpty()) {
              val saveRes = userRepo.saveImportedPdfQuestions(userId, uniqueToSave)
              saveRes.fold(
                onSuccess = { saved ->
                  totalSaved += saved
                  uniqueToSave.forEach { knownDocIds.add(it.id) }
                },
                onFailure = { err ->
                  Log.e(TAG, "Failed to persist PDF question batch to Firestore", err)
                  lastSaveWarning = err.localizedMessage ?: "Bazı sorular Firestore'a kaydedilemedi."
                },
              )
            }
          },
        )
      }

      extractResult.fold(
        onSuccess = { report ->
          val summary = PdfIngestionSummary(
            fileName = fileName,
            sourceLabel = sourceLabel,
            totalPages = report.totalPages,
            savedCount = totalSaved,
            skippedDuplicateCount = totalSkippedDuplicates,
            rejectedCount = totalRejected,
            failedPages = report.failedPages,
            saveWarning = lastSaveWarning,
          )
          onProgress(
            PdfIngestionProgress(
              stage = PdfIngestionStage.COMPLETED,
              message = formatSummaryMessage(summary),
              savedCount = totalSaved,
              skippedDuplicateCount = totalSkippedDuplicates,
              rejectedCount = totalRejected,
            )
          )
          Result.success(summary)
        },
        onFailure = { err ->
          if (totalSaved > 0 || totalSkippedDuplicates > 0) {
            val partialMsg = "'$fileName' işlenirken $totalSaved soru Firestore'a kaydedildi" +
              (if (totalSkippedDuplicates > 0) " ($totalSkippedDuplicates tekrar atlandı)" else "") +
              ", ancak kalan sayfalar tamamlanamadı: ${err.localizedMessage}"
            onProgress(
              PdfIngestionProgress(
                stage = PdfIngestionStage.FAILED,
                message = partialMsg,
                savedCount = totalSaved,
                skippedDuplicateCount = totalSkippedDuplicates,
                rejectedCount = totalRejected,
              )
            )
            Result.failure(PartialPdfIngestionException(partialMsg, totalSaved, err))
          } else {
            onProgress(
              PdfIngestionProgress(
                stage = PdfIngestionStage.FAILED,
                message = err.localizedMessage ?: "PDF ayrıştırma başarısız oldu.",
                savedCount = 0,
                skippedDuplicateCount = totalSkippedDuplicates,
                rejectedCount = totalRejected,
              )
            )
            Result.failure(err)
          }
        },
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Unexpected PDF ingestion error", e)
      Result.failure(e)
    } finally {
      if (shouldDelete) {
        pdfFile.delete()
      }
    }
  }

  private suspend fun preparePdfFile(source: PdfSource): Result<Triple<File, String, Boolean>> {
    return when (source) {
      is PdfSource.ContentUri -> PdfExtractionHelper.copyUriToTempPdf(appContext, source.uri)
        .map { (file, name) -> Triple(file, name, true) }
      is PdfSource.RemoteUrl -> PdfExtractionHelper.downloadPdfUrlToTempFile(appContext, source.url)
        .map { (file, name) -> Triple(file, name, true) }
      is PdfSource.LocalFile -> {
        if (!PdfExtractionHelper.isValidPdfFile(source.file)) {
          Result.failure(Exception("Belirtilen dosya geçerli bir PDF belgesi değil."))
        } else {
          Result.success(Triple(source.file, source.displayName, source.deleteAfterProcessing))
        }
      }
    }
  }

  private fun buildStatsSuffix(saved: Int, skipped: Int): String {
    return when {
      saved > 0 && skipped > 0 -> "($saved kaydedildi, $skipped tekrar atlandı)"
      saved > 0 -> "($saved kaydedildi)"
      skipped > 0 -> "($skipped tekrar atlandı)"
      else -> ""
    }
  }

  companion object {
    fun formatSummaryMessage(summary: PdfIngestionSummary, totalPoolCount: Int? = null): String {
      return buildString {
        append("'${summary.fileName}' (${summary.totalPages} sayfa) işlendi: ")
        if (summary.savedCount > 0) {
          append("${summary.savedCount} yeni soru Firestore veritabanına kaydedildi.")
        } else if (summary.skippedDuplicateCount > 0) {
          append("Tüm sorular (${summary.skippedDuplicateCount}) zaten veritabanında mevcut.")
        } else {
          append("Yeni soru kaydedilmedi.")
        }
        if (summary.savedCount > 0 && summary.skippedDuplicateCount > 0) {
          append(" ${summary.skippedDuplicateCount} mükerrer soru atlandı.")
        }
        if (totalPoolCount != null) {
          append(" Toplam havuz: $totalPoolCount soru.")
        }
        if (summary.failedPages > 0) {
          append(" (${summary.failedPages} sayfa okunamadı.)")
        }
        if (!summary.saveWarning.isNullOrBlank()) {
          append(" Uyarı: ${summary.saveWarning}")
        }
      }
    }
  }
}

class PartialPdfIngestionException(
  message: String,
  val savedCount: Int,
  cause: Throwable? = null,
) : Exception(message, cause)

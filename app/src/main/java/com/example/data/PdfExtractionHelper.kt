package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

const val MAX_PDF_FILE_BYTES = 80L * 1024L * 1024L

data class PdfImportReport(
  val totalPages: Int,
  val extractedCount: Int,
  val failedPages: Int,
  val sourceLabel: String,
)

data class ExtractedPdfItem(
  val questionNumber: Int,
  val answerFoundOnPage: Boolean,
  val question: YdsQuestion,
)

object PdfExtractionHelper {

  fun buildSourceLabel(fileName: String): String {
    val cleanBase = fileName
      .substringAfterLast('/')
      .substringBefore('?')
      .substringBeforeLast('.')
      .replace('_', ' ')
      .replace('-', ' ')
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(66)
      .ifBlank { "PDF Belgesi" }
    return "PDF: $cleanBase".take(80)
  }

  fun isValidPdfFile(file: File): Boolean {
    if (!file.exists() || file.length() < 5L) return false
    return try {
      FileInputStream(file).use { input ->
        val header = ByteArray(1024)
        val read = input.read(header)
        if (read < 5) return false
        val text = String(header, 0, read, Charsets.ISO_8859_1)
        text.contains("%PDF-")
      }
    } catch (_: Exception) {
      false
    }
  }

  suspend fun copyUriToTempPdf(context: Context, uri: Uri): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
    try {
      val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
      }?.takeIf { it.isNotBlank() } ?: "yds_kitapcik.pdf"

      val cacheDir = File(context.cacheDir, "pdf_imports").apply { mkdirs() }
      val tempFile = File(cacheDir, "picked_${System.currentTimeMillis()}.pdf")

      var copiedBytes = 0L
      val opened = context.contentResolver.openInputStream(uri)
        ?: return@withContext Result.failure(Exception("PDF dosyası açılamadı."))

      opened.use { input ->
        FileOutputStream(tempFile).use { output ->
          val buffer = ByteArray(16 * 1024)
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            copiedBytes += read
            if (copiedBytes > MAX_PDF_FILE_BYTES) {
              tempFile.delete()
              return@withContext Result.failure(Exception("PDF dosyası 80 MB sınırını aşıyor."))
            }
            output.write(buffer, 0, read)
          }
        }
      }

      if (!isValidPdfFile(tempFile)) {
        tempFile.delete()
        return@withContext Result.failure(Exception("Seçilen dosya geçerli bir PDF belgesi değil."))
      }

      Result.success(tempFile to displayName)
    } catch (e: Exception) {
      Result.failure(Exception(e.localizedMessage ?: "PDF dosyası okunamadı.", e))
    }
  }

  suspend fun downloadPdfUrlToTempFile(context: Context, rawUrl: String): Result<Pair<File, String>> =
    withContext(Dispatchers.IO) {
      val trimmed = rawUrl.trim()
      if (!trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.startsWith("http://", ignoreCase = true)
      ) {
        return@withContext Result.failure(Exception("Lütfen https:// ile başlayan geçerli bir PDF bağlantısı girin."))
      }

      var currentUrl = trimmed
      var connection: HttpURLConnection? = null
      try {
        var redirects = 0
        while (redirects < 5) {
          val url = URL(currentUrl)
          val conn = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 20_000
            readTimeout = 60_000
            requestMethod = "GET"
            setRequestProperty(
              "User-Agent",
              "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
            )
            setRequestProperty("Accept", "application/pdf,*/*;q=0.8")
          }
          val code = conn.responseCode
          if (code in listOf(301, 302, 303, 307, 308)) {
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (location.isNullOrBlank()) {
              return@withContext Result.failure(Exception("Bağlantı yönlendirmesi çözülemedi."))
            }
            currentUrl = URL(url, location).toString()
            redirects++
            continue
          }
          if (code == 403 || code == 401) {
            conn.disconnect()
            return@withContext Result.failure(
              Exception(
                "Bu web sitesi doğrudan indirmeyi engelliyor (HTTP $code). PDF dosyasını tarayıcıdan indirip 'PDF Dosyası Seç' ile yükleyebilirsiniz."
              )
            )
          }
          if (code !in 200..299) {
            conn.disconnect()
            return@withContext Result.failure(Exception("PDF indirilemedi (HTTP $code)."))
          }
          connection = conn
          break
        }

        val activeConn = connection
          ?: return@withContext Result.failure(Exception("Çok fazla yönlendirme nedeniyle PDF indirilemedi."))

        val contentType = activeConn.contentType.orEmpty().lowercase(Locale.US)
        val cacheDir = File(context.cacheDir, "pdf_imports").apply { mkdirs() }
        val tempFile = File(cacheDir, "url_${System.currentTimeMillis()}.pdf")

        var totalRead = 0L
        activeConn.inputStream.use { input ->
          FileOutputStream(tempFile).use { output ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
              val read = input.read(buffer)
              if (read == -1) break
              totalRead += read
              if (totalRead > MAX_PDF_FILE_BYTES) {
                tempFile.delete()
                return@withContext Result.failure(Exception("PDF dosyası 80 MB sınırını aşıyor."))
              }
              output.write(buffer, 0, read)
            }
          }
        }

        if (!isValidPdfFile(tempFile)) {
          tempFile.delete()
          val hint = if (contentType.contains("html")) {
            "Bu bağlantı doğrudan bir PDF dosyası değil (web sayfası veya koruma ekranı döndü). PDF dosyasını tarayıcıdan indirip 'PDF Dosyası Seç' ile yükleyebilirsiniz."
          } else {
            "İndirilen içerik geçerli bir PDF dosyası değil."
          }
          return@withContext Result.failure(Exception(hint))
        }

        val fileName = currentUrl
          .substringAfterLast('/')
          .substringBefore('?')
          .takeIf { it.lowercase(Locale.US).endsWith(".pdf") }
          ?: "web_kitapcik.pdf"

        Result.success(tempFile to fileName)
      } catch (e: Exception) {
        Result.failure(Exception(e.localizedMessage ?: "PDF bağlantısı indirilemedi.", e))
      } finally {
        connection?.disconnect()
      }
    }

  fun renderPageBitmap(renderer: PdfRenderer, pageIndex: Int, targetWidthPx: Int = 1480): Bitmap {
    return renderer.openPage(pageIndex).use { page ->
      val pageWidth = page.width.coerceAtLeast(1)
      val pageHeight = page.height.coerceAtLeast(1)
      val scale = (targetWidthPx.toFloat() / pageWidth.toFloat()).coerceIn(1.0f, 3.0f)
      val bmpWidth = (pageWidth * scale).roundToInt().coerceIn(600, 1800)
      val bmpHeight = (pageHeight * scale).roundToInt().coerceIn(600, 2600)
      val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      canvas.drawColor(Color.WHITE)
      page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
      bitmap
    }
  }

  fun normalizeOptionPrefix(raw: String, index: Int): String {
    val letter = ('A' + index)
    val cleaned = raw.trim()
    if (cleaned.isBlank()) return "$letter)"
    val prefixRegex = Regex("^\\(?[A-Ea-e]\\)?[\\)\\.\\-:]\\s*")
    val body = cleaned.replaceFirst(prefixRegex, "").trim()
    return if (body.isNotBlank()) "$letter) $body" else cleaned
  }

  fun questionFingerprint(q: YdsQuestion): String {
    val normStem = q.stem.lowercase(Locale.US).replace(Regex("[^a-z0-9çğıöşü]"), "")
    val normOpt0 = q.options.firstOrNull().orEmpty().lowercase(Locale.US).replace(Regex("[^a-z0-9çğıöşü]"), "")
    val normOpt1 = q.options.getOrNull(1).orEmpty().lowercase(Locale.US).replace(Regex("[^a-z0-9çğıöşü]"), "")
    return "${normStem.take(90)}|${normOpt0.take(35)}|${normOpt1.take(35)}"
  }

  fun parsePdfQuestionsLenient(
    jsonStr: String,
    sourceLabel: String,
    fallbackExamTag: String,
    fallbackRealOsym: Boolean,
    globalAnswerKey: Map<Int, Int>,
  ): List<ExtractedPdfItem> {
    val objects = extractQuestionObjects(jsonStr)
    if (objects.isEmpty()) return emptyList()

    val seed = System.nanoTime()
    return buildList {
      objects.forEachIndexed { i, obj ->
        val optsArr = obj.optJSONArray("options") ?: return@forEachIndexed
        if (optsArr.length() != 5) return@forEachIndexed
        val options = List(5) { idx ->
          normalizeOptionPrefix(optsArr.optString(idx, ""), idx)
        }
        if (options.count { it.length > 3 } < 5) return@forEachIndexed

        val qNum = obj.optInt("questionNumber", 0)
        val passage = obj.optCleanString("passage").takeIf { it.isNotBlank() }
        val rawStem = obj.optCleanString("stem")
        val category = com.example.model.YdsCategoryClassifier.resolveCategory(
          declaredRaw = obj.optCleanString("category"),
          passage = passage,
          stem = rawStem,
          options = options,
        )
        val itemTag = obj.optCleanString("examTag").ifBlank { fallbackExamTag }
        val itemRealOsym = (obj.optBoolean("realOsym", false) || fallbackRealOsym) && itemTag.isNotBlank()
        val answerFoundOnPage = obj.optBoolean("answerFoundOnPage", false)

        val modelCorrect = obj.optInt("correctIndex", 0).coerceIn(0, 4)
        val resolvedCorrect = if (!answerFoundOnPage && qNum > 0 && globalAnswerKey.containsKey(qNum)) {
          globalAnswerKey.getValue(qNum).coerceIn(0, 4)
        } else {
          modelCorrect
        }

        val tempQuestion = YdsQuestion(
          id = "pdf_${seed}_$i",
          category = category,
          passage = passage,
          stem = rawStem,
          examTag = itemTag,
          realOsym = itemRealOsym,
          options = options,
          correctIndex = resolvedCorrect,
          explanation = obj.optCleanString("explanation"),
          sourceLabel = sourceLabel,
        )
        val cleanStem = tempQuestion.displayStem()
        if (cleanStem.isBlank()) return@forEachIndexed
        add(
          ExtractedPdfItem(
            questionNumber = qNum,
            answerFoundOnPage = answerFoundOnPage,
            question = tempQuestion.copy(stem = cleanStem),
          )
        )
      }
    }
  }

  private fun extractQuestionObjects(jsonStr: String): List<JSONObject> {
    // 1. Standard fast path
    try {
      val root = JSONObject(jsonStr)
      val arr = root.optJSONArray("questions")
      if (arr != null) {
        return List(arr.length()) { arr.optJSONObject(it) }.filterNotNull()
      }
    } catch (_: Exception) {
      // Fall through to salvage mode for truncated responses
    }

    // 2. Lenient salvage path: locate the "questions" array start and parse every complete {...} object
    val qKeyIdx = jsonStr.indexOf("\"questions\"")
    val arrayStart = if (qKeyIdx >= 0) jsonStr.indexOf('[', qKeyIdx) else jsonStr.indexOf('[')
    if (arrayStart < 0) return emptyList()

    val salvaged = mutableListOf<JSONObject>()
    var inString = false
    var escaped = false
    var depth = 0
    var objStart = -1

    for (idx in (arrayStart + 1) until jsonStr.length) {
      val ch = jsonStr[idx]
      if (inString) {
        if (escaped) {
          escaped = false
        } else if (ch == '\\') {
          escaped = true
        } else if (ch == '"') {
          inString = false
        }
        continue
      }
      when (ch) {
        '"' -> inString = true
        '{' -> {
          if (depth == 0) objStart = idx
          depth++
        }
        '}' -> {
          if (depth > 0) {
            depth--
            if (depth == 0 && objStart >= 0) {
              val slice = jsonStr.substring(objStart, idx + 1)
              try {
                salvaged.add(JSONObject(slice))
              } catch (_: Exception) {
                // Skip malformed fragment
              }
              objStart = -1
            }
          }
        }
        ']' -> if (depth == 0) break
      }
    }
    return salvaged
  }

  private fun JSONObject.optCleanString(key: String): String {
    if (isNull(key)) return ""
    val value = optString(key, "").trim()
    return if (value.equals("null", ignoreCase = true)) "" else value
  }

  fun parseAnswerKeyJson(jsonStr: String): Triple<String, Boolean, Map<Int, Int>> {
    return try {
      val root = JSONObject(jsonStr)
      val examTag = root.optCleanString("examTag")
      val realOsym = root.optBoolean("realOsym", false) && examTag.isNotBlank()
      val arr: JSONArray? = root.optJSONArray("answers")
      val map = mutableMapOf<Int, Int>()
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val num = item.optInt("questionNumber", 0)
          val letter = item.optCleanString("correctLetter").uppercase(Locale.US)
          val idx = when {
            letter.startsWith("A") -> 0
            letter.startsWith("B") -> 1
            letter.startsWith("C") -> 2
            letter.startsWith("D") -> 3
            letter.startsWith("E") -> 4
            else -> -1
          }
          if (num > 0 && idx in 0..4) {
            map[num] = idx
          }
        }
      }
      Triple(examTag, realOsym, map)
    } catch (_: Exception) {
      Triple("", false, emptyMap())
    }
  }
}

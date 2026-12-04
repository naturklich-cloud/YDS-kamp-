package com.example.service

import com.example.data.PdfExtractionHelper
import com.example.model.YdsCategory
import com.example.model.YdsCategoryClassifier
import com.example.model.YdsQuestion
import java.security.MessageDigest
import java.util.Locale

data class NormalizationBatchResult(
  val validQuestions: List<YdsQuestion>,
  val rejectedCount: Int,
)

/**
 * Pure, deterministic normalizer that converts raw questions extracted from heterogeneous external
 * PDF sources into a consistent YDS question format fully aligned with Firestore security rules.
 */
object PdfQuestionNormalizer {

  const val MAX_PASSAGE_LEN = 6000
  const val MAX_STEM_LEN = 2000
  const val MAX_EXAM_TAG_LEN = 100
  const val MAX_EXPLANATION_LEN = 3000
  const val MAX_SOURCE_LABEL_LEN = 80
  private const val MAX_OPTION_LEN = 600

  private val CONTROL_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
  private val HYPHEN_LINEBREAK = Regex("([A-Za-zÇĞİÖŞÜçğıöşü])-\\s*\\r?\\n\\s*([A-Za-zÇĞİÖŞÜçğıöşü])")
  private val MULTI_NEWLINES = Regex("(\\r?\\n\\s*){3,}")
  private val HORIZONTAL_WHITESPACE = Regex("[ \\t\\u00A0]+")
  private val SINGLE_LINEBREAK_IN_SENTENCE = Regex("(?<![.?!:;])\\r?\\n(?![\\r\\n\\-•\\d])")
  private val OPTION_PREFIX = Regex("^\\(?[A-Ea-e]\\)?[\\)\\.\\-:]\\s*")

  fun normalizeBatch(
    rawQuestions: List<YdsQuestion>,
    sourceLabel: String,
  ): NormalizationBatchResult {
    val cleanSource = cleanSourceLabel(sourceLabel)
    val valid = mutableListOf<YdsQuestion>()
    var rejected = 0

    for (raw in rawQuestions) {
      val normalized = normalizeSingle(raw, cleanSource)
      if (normalized != null) {
        valid.add(normalized)
      } else {
        rejected++
      }
    }
    return NormalizationBatchResult(
      validQuestions = valid,
      rejectedCount = rejected,
    )
  }

  fun normalizeSingle(raw: YdsQuestion, sourceLabel: String): YdsQuestion? {
    val cleanSource = cleanSourceLabel(sourceLabel.ifBlank { raw.sourceLabel })
    val cleanPassage = raw.passage?.let { cleanBlockText(it) }?.take(MAX_PASSAGE_LEN)?.ifBlank { null }

    if (raw.options.size != 5) return null
    val normalizedOptions = raw.options.mapIndexed { index, opt ->
      normalizeOption(opt, index)
    }
    // Every option must carry actual text beyond the "A) " prefix
    val optionBodies = normalizedOptions.map { it.substringAfter(")").trim() }
    if (optionBodies.any { it.isBlank() }) return null
    // Reject hallucinated/corrupted items where all options collapsed into duplicates
    if (optionBodies.map { it.lowercase(Locale.US) }.distinct().size < 4) return null

    val cleanExamTag = cleanInlineText(raw.examTag).take(MAX_EXAM_TAG_LEN)
    val cleanRealOsym = raw.realOsym && cleanExamTag.isNotBlank()
    val cleanExplanation = cleanBlockText(raw.explanation).take(MAX_EXPLANATION_LEN)
    val cleanRawStem = cleanBlockText(raw.stem)
    val verifiedCategory = YdsCategoryClassifier.verifyOrCorrectCategory(
      declared = YdsCategory.fromNameSafe(raw.category.name),
      passage = cleanPassage,
      stem = cleanRawStem,
      options = normalizedOptions,
    )

    val candidate = YdsQuestion(
      id = "",
      category = verifiedCategory,
      passageGroupId = raw.passageGroupId,
      passage = cleanPassage,
      stem = cleanRawStem,
      examTag = cleanExamTag,
      realOsym = cleanRealOsym,
      options = normalizedOptions,
      correctIndex = raw.correctIndex.coerceIn(0, 4),
      explanation = cleanExplanation,
      sourceLabel = cleanSource,
    )

    val repaired = YdsCategoryClassifier.repairQuestionStructure(candidate)
    val resolvedStem = cleanBlockText(repaired.displayStem()).take(MAX_STEM_LEN)
    if (resolvedStem.length < 3) return null

    val finalQuestion = repaired.copy(
      passage = repaired.passage?.take(MAX_PASSAGE_LEN),
      stem = resolvedStem,
    )
    if (!YdsCategoryClassifier.isStructurallyValid(finalQuestion)) return null

    val deterministicId = buildDeterministicDocId(finalQuestion)
    return finalQuestion.copy(id = deterministicId)
  }

  fun cleanSourceLabel(raw: String): String {
    val cleaned = cleanInlineText(raw).take(MAX_SOURCE_LABEL_LEN)
    return cleaned.ifBlank { "PDF İçe Aktarma" }
  }

  fun cleanInlineText(raw: String?): String {
    if (raw == null) return ""
    val stripped = raw.replace(CONTROL_CHARS, "")
      .replace(HYPHEN_LINEBREAK, "$1$2")
      .replace(Regex("\\r?\\n"), " ")
      .replace(HORIZONTAL_WHITESPACE, " ")
      .trim()
    return if (stripped.equals("null", ignoreCase = true)) "" else stripped
  }

  fun cleanBlockText(raw: String?): String {
    if (raw == null) return ""
    val stripped = raw.replace(CONTROL_CHARS, "")
      .replace("\r\n", "\n")
      .replace(HYPHEN_LINEBREAK, "$1$2")
      .replace(MULTI_NEWLINES, "\n\n")
      .replace(SINGLE_LINEBREAK_IN_SENTENCE, " ")
      .lines()
      .joinToString("\n") { line -> line.replace(HORIZONTAL_WHITESPACE, " ").trim() }
      .trim()
    return if (stripped.equals("null", ignoreCase = true)) "" else stripped
  }

  fun normalizeOption(raw: String, index: Int): String {
    val letter = 'A' + index
    val cleaned = cleanInlineText(raw)
    if (cleaned.isBlank()) return "$letter)"
    val body = cleaned.replaceFirst(OPTION_PREFIX, "").trim().take(MAX_OPTION_LEN)
    return if (body.isNotBlank()) "$letter) $body" else "$letter)"
  }

  /**
   * Produces a Firestore-rule-compliant (`^[a-zA-Z0-9_\-]+$`, <= 128 chars) deterministic document
   * ID so re-importing the same PDF never creates duplicate records in Firestore.
   */
  fun buildDeterministicDocId(question: YdsQuestion): String {
    val canonicalKey = buildString {
      append(question.sourceLabel.lowercase(Locale.US).trim())
      append('|')
      append(PdfExtractionHelper.questionFingerprint(question))
    }
    val digest = MessageDigest.getInstance("SHA-256").digest(canonicalKey.toByteArray(Charsets.UTF_8))
    val hex = buildString(24) {
      for (i in 0 until 12) {
        val byteVal = digest[i].toInt() and 0xFF
        append(HEX_CHARS[byteVal ushr 4])
        append(HEX_CHARS[byteVal and 0x0F])
      }
    }
    return "pdf_$hex"
  }

  private const val HEX_CHARS = "0123456789abcdef"
}

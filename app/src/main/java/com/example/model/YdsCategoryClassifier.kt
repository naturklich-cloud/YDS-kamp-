package com.example.model

import java.util.Locale

/**
 * Deterministic structural classifier, repairer, and validator for all 10 YDS question categories.
 * Prevents misclassified or structurally broken PDF/AI questions (e.g., Irrelevant Sentence items
 * missing the (I)-(V) paragraph, Reading items missing a passage, or Translation/Paragraph items
 * accidentally tagged as VOCAB) from appearing in the wrong category or with missing context.
 */
object YdsCategoryClassifier {

  private val TURKISH_DIACRITICS = Regex("[çğıöşüÇĞİÖŞÜ]")
  private val TURKISH_WORDS = Regex(
    "\\b(bir|ve|için|olarak|ancak|fakat|çünkü|olan|olduğu|edilen|gerekmektedir|bulunmaktadır|tarafından|üzerinde|hakkında|göre|daha|çok|en|ile|veya|hem|ya|da|de|bu|şu)\\b",
    RegexOption.IGNORE_CASE,
  )
  private val BLANK_PATTERN = Regex("(-{3,}|_{3,}|\\.\\.\\.)")
  private val NUMBERED_CLOZE_BLANK = Regex("\\(\\s*\\d{1,2}\\s*\\)\\s*(-{2,}|_{2,}|…|\\.{3})")
  private val ROMAN_OPTION_BODY = Regex("^(I|II|III|IV|V)$", RegexOption.IGNORE_CASE)
  private val SPEAKER_LINE = Regex("(?m)^\\s*[A-Za-zÇĞİÖŞÜçğıöşü][A-Za-zÇĞİÖŞÜçğıöşü .]{0,24}:\\s+.+")
  private val OPTION_PREFIX = Regex("^\\(?[A-Ea-e]\\)?[\\)\\.\\-:]\\s*")
  private val LEADING_ROMAN_TAG = Regex("^\\(?([IVX]{1,3})\\)?[\\)\\.\\-:]?\\s*")
  private val TURKISH_META_STEM_PREFIX = Regex(
    "^(aşağıdaki|yukarıdaki|parçaya göre|parçadaki|bu parçada|verilen|boş bırakılan|soruda|metne göre)",
    RegexOption.IGNORE_CASE,
  )

  fun parseCategoryAlias(raw: String?): YdsCategory? {
    val norm = raw?.trim()?.uppercase(Locale.US)
      ?.replace('-', '_')
      ?.replace(' ', '_')
      ?: return null
    if (norm.isBlank() || norm == "NULL") return null

    YdsCategory.entries.firstOrNull { it.name == norm }?.let { return it }

    return when {
      norm.contains("CLOZE") -> YdsCategory.CLOZE_TEST
      norm.contains("IRRELEVANT") || norm.contains("ANLAM_BOZAN") || norm.contains("BOZAN") ->
        YdsCategory.IRRELEVANT_SENTENCE
      norm.contains("PARAGRAPH") || norm.contains("PARAGRAF") -> YdsCategory.PARAGRAPH_COMPLETION
      norm.contains("RESTATEMENT") || norm.contains("YAKIN_ANLAM") -> YdsCategory.RESTATEMENT
      norm.contains("DIALOG") || norm.contains("DIYALOG") || norm.contains("DİYALOG") ->
        YdsCategory.DIALOGUE
      norm.contains("TRANSLAT") || norm.contains("CEVIRI") || norm.contains("ÇEVİRİ") ->
        YdsCategory.TRANSLATION
      norm.contains("READING") || norm.contains("OKUMA") || norm.contains("PASSAGE") ->
        YdsCategory.READING
      norm.contains("SENTENCE") || norm.contains("CUMLE") || norm.contains("CÜMLE") ->
        YdsCategory.SENTENCE_COMPLETION
      norm.contains("GRAMMAR") || norm.contains("GRAMER") || norm.contains("DIL_BILGISI") || norm.contains("DİLBİLGİSİ") ->
        YdsCategory.GRAMMAR
      norm.contains("VOCAB") || norm.contains("KELIME") || norm.contains("KELİME") ->
        YdsCategory.VOCAB
      else -> null
    }
  }

  fun resolveCategory(
    declaredRaw: String?,
    passage: String?,
    stem: String,
    options: List<String>,
  ): YdsCategory {
    val declared = parseCategoryAlias(declaredRaw) ?: YdsCategory.VOCAB
    return verifyOrCorrectCategory(declared, passage, stem, options)
  }

  fun verifyOrCorrectCategory(
    declared: YdsCategory,
    passage: String?,
    stem: String,
    options: List<String>,
  ): YdsCategory {
    val cleanPassage = passage.cleanOptional().orEmpty()
    val cleanStem = stem.cleanOptional().orEmpty()
    val stemLower = cleanStem.lowercase(Locale.US)
    val bodies = options.map { stripOptionPrefix(it) }
    val avgWords = if (bodies.isNotEmpty()) {
      bodies.sumOf { countWords(it) }.toDouble() / bodies.size.toDouble()
    } else {
      0.0
    }

    // 1. Irrelevant sentence: (I)..(V) markers + Roman numeral options OR explicit stem keywords
    val combinedText = "$cleanPassage\n$cleanStem"
    val hasRomanMarkers = hasRomanParagraphMarkers(combinedText)
    val hasRomanOptions = bodies.size == 5 && bodies.all { ROMAN_OPTION_BODY.matches(it) }
    if (hasRomanOptions ||
      (hasRomanMarkers && (stemLower.contains("bozan") || stemLower.contains("akış") || stemLower.contains("irrelevant"))) ||
      stemLower.contains("anlam bütünlüğünü bozan") ||
      stemLower.contains("irrelevant sentence") ||
      stemLower.contains("disrupts the flow") ||
      stemLower.contains("does not fit")
    ) {
      return YdsCategory.IRRELEVANT_SENTENCE
    }

    // 2. Cloze test: numbered blank in passage/stem or explicit stem reference
    if ((cleanPassage.isNotBlank() && NUMBERED_CLOZE_BLANK.containsMatchIn(cleanPassage)) ||
      (NUMBERED_CLOZE_BLANK.containsMatchIn(cleanStem) && countWords(cleanStem) >= 25) ||
      stemLower.contains("numaralı boşluğa")
    ) {
      return YdsCategory.CLOZE_TEST
    }

    // 3. Dialogue: multiple speaker lines ("Name: ...") with a blank
    val speakerCount = SPEAKER_LINE.findAll(combinedText).count()
    if (speakerCount >= 2 && BLANK_PATTERN.containsMatchIn(combinedText)) {
      return YdsCategory.DIALOGUE
    }
    if (stemLower.contains("diyalog") || stemLower.contains("karşılıklı konuşma")) {
      return YdsCategory.DIALOGUE
    }

    // 4. Translation: explicit translation stem OR EN->TR / TR->EN full-sentence contrast
    if (stemLower.contains("türkçe çevirisi") ||
      stemLower.contains("ingilizce çevirisi") ||
      stemLower.contains("türkçe karşılığı") ||
      stemLower.contains("ingilizce karşılığı") ||
      stemLower.contains("en yakın türkçe") ||
      stemLower.contains("en yakın ingilizce")
    ) {
      return YdsCategory.TRANSLATION
    }

    val hasBlankInStem = BLANK_PATTERN.containsMatchIn(cleanStem)
    if (cleanPassage.isBlank() && !hasBlankInStem && bodies.size == 5 && avgWords >= 5.0) {
      val turkishOptionCount = bodies.count { looksTurkish(it) }
      val stemIsTurkish = looksTurkish(cleanStem)
      val stemIsMetaInstruction = TURKISH_META_STEM_PREFIX.containsMatchIn(cleanStem)

      if (!stemIsTurkish && countWords(cleanStem) >= 6 && turkishOptionCount >= 4) {
        return YdsCategory.TRANSLATION
      }
      if (stemIsTurkish && !stemIsMetaInstruction && countWords(cleanStem) >= 5 && turkishOptionCount == 0) {
        return YdsCategory.TRANSLATION
      }
    }

    // 5. Paragraph completion: multi-sentence paragraph with sentence-level blank & full-sentence options
    val hasBlankInCombined = BLANK_PATTERN.containsMatchIn(combinedText)
    if (stemLower.contains("parçada anlam bütünlüğünü") ||
      stemLower.contains("parçayı anlam bakımından") ||
      stemLower.contains("paragrafı")
    ) {
      return YdsCategory.PARAGRAPH_COMPLETION
    }
    if (hasBlankInCombined &&
      !NUMBERED_CLOZE_BLANK.containsMatchIn(combinedText) &&
      combinedText.length >= 200 &&
      avgWords >= 7.5
    ) {
      val sentenceStops = Regex("[.?!]").findAll(combinedText).count()
      if (sentenceStops >= 2 && declared != YdsCategory.READING) {
        return YdsCategory.PARAGRAPH_COMPLETION
      }
    }

    // 6. Reading passage: substantial passage without numbered Cloze blanks or sentence-completion blank
    if (cleanPassage.length >= 120 &&
      !NUMBERED_CLOZE_BLANK.containsMatchIn(cleanPassage) &&
      declared != YdsCategory.PARAGRAPH_COMPLETION &&
      declared != YdsCategory.IRRELEVANT_SENTENCE &&
      declared != YdsCategory.DIALOGUE
    ) {
      return YdsCategory.READING
    }

    // 7. Restatement: closest in meaning without a blank
    if (stemLower.contains("anlamca en yakın") || stemLower.contains("closest in meaning")) {
      return YdsCategory.RESTATEMENT
    }
    if ((declared == YdsCategory.VOCAB || declared == YdsCategory.GRAMMAR) &&
      cleanPassage.isBlank() &&
      !hasBlankInStem &&
      cleanStem.length >= 45 &&
      avgWords >= 8.0 &&
      bodies.none { looksTurkish(it) }
    ) {
      return YdsCategory.RESTATEMENT
    }

    // 8. Sentence completion: single-sentence blank with long clause options (never single-word VOCAB)
    if ((declared == YdsCategory.VOCAB || declared == YdsCategory.GRAMMAR) &&
      cleanPassage.isBlank() &&
      hasBlankInStem &&
      avgWords >= 6.5
    ) {
      return YdsCategory.SENTENCE_COMPLETION
    }

    return declared
  }

  /**
   * Automatically repairs common structural defects in AI-generated or PDF-extracted questions so
   * every category renders in authentic ÖSYM YDS format:
   * - IRRELEVANT_SENTENCE where the 5 sentences were placed inside A-E options with no paragraph
   *   above -> reconstructs the (I)...(V) paragraph in `passage`, sets the standard Turkish stem,
   *   and converts options to canonical `A) I` .. `E) V` (preserving `correctIndex` 1:1).
   * - CLOZE_TEST where the numbered paragraph was placed inside `stem` instead of `passage` ->
   *   moves the paragraph into `passage` and generates the clean Turkish blank stem.
   * - PARAGRAPH_COMPLETION where the paragraph is inside `passage` and `stem` is empty/duplicated ->
   *   sets the clean Turkish paragraph completion instruction in `stem`.
   */
  fun repairQuestionStructure(question: YdsQuestion): YdsQuestion {
    val verifiedCategory = verifyOrCorrectCategory(
      declared = question.category,
      passage = question.passage,
      stem = question.stem,
      options = question.options,
    )
    var q = question.copy(category = verifiedCategory)

    when (verifiedCategory) {
      YdsCategory.IRRELEVANT_SENTENCE -> {
        val combined = "${q.cleanPassage().orEmpty()}\n${q.stem}"
        val bodies = q.options.map { stripOptionPrefix(it) }
        val hasRomanMarkers = hasRomanParagraphMarkers(combined)
        val optionsAreFullSentences = bodies.size == 5 &&
          bodies.all { it.length >= 18 && countWords(it) >= 4 } &&
          bodies.none { ROMAN_OPTION_BODY.matches(it) }

        if (!hasRomanMarkers && optionsAreFullSentences) {
          val romanNumerals = listOf("I", "II", "III", "IV", "V")
          val reconstructedParagraph = bodies.mapIndexed { idx, rawSentence ->
            val cleanedSentence = rawSentence.replaceFirst(LEADING_ROMAN_TAG, "").trim()
            val withPeriod = if (cleanedSentence.lastOrNull() in listOf('.', '?', '!')) {
              cleanedSentence
            } else {
              "$cleanedSentence."
            }
            "(${romanNumerals[idx]}) $withPeriod"
          }.joinToString(" ")

          q = q.copy(
            passage = reconstructedParagraph,
            stem = "Yukarıdaki parçada cümleler sırasıyla okunduğunda anlam bütünlüğünü bozan cümleyi bulunuz.",
            options = listOf("A) I", "B) II", "C) III", "D) IV", "E) V"),
          )
        } else if (hasRomanMarkers && !bodies.all { ROMAN_OPTION_BODY.matches(it) } && bodies.size == 5) {
          // Ensure Roman options are standardized if paragraph already has (I)-(V)
          val romanized = bodies.mapIndexed { idx, body ->
            val cleaned = body.trim().uppercase(Locale.US)
            if (cleaned in listOf("I", "II", "III", "IV", "V")) {
              "${'A' + idx}) $cleaned"
            } else {
              q.options[idx]
            }
          }
          q = q.copy(options = romanized)
        }
      }

      YdsCategory.CLOZE_TEST -> {
        if (q.cleanPassage().isNullOrBlank() && NUMBERED_CLOZE_BLANK.containsMatchIn(q.stem)) {
          val match = NUMBERED_CLOZE_BLANK.find(q.stem)
          val num = Regex("\\d+").find(match?.value.orEmpty())?.value
          val newStem = if (num != null) {
            "Parçadaki $num numaralı boşluğa anlam ve dilbilgisi bakımından uygun düşen seçeneği bulunuz."
          } else {
            "Parçadaki boşluğa anlam ve dilbilgisi bakımından uygun düşen seçeneği bulunuz."
          }
          q = q.copy(passage = q.stem, stem = newStem)
        }
      }

      YdsCategory.PARAGRAPH_COMPLETION -> {
        val cleanP = q.cleanPassage()
        if (!cleanP.isNullOrBlank() && BLANK_PATTERN.containsMatchIn(cleanP)) {
          val normS = q.stem.trim()
          if (normS.isBlank() || normS.startsWith(cleanP.take(40), ignoreCase = true)) {
            q = q.copy(
              stem = "Yukarıdaki parçada boş bırakılan yere anlam bütünlüğünü sağlamak için getirilebilecek en uygun cümleyi bulunuz."
            )
          }
        }
      }

      else -> Unit
    }
    return q
  }

  /**
   * Verifies that a question (after [repairQuestionStructure]) contains all structural elements
   * required by its YDS category so broken/incomplete questions never enter tests.
   */
  fun isStructurallyValid(question: YdsQuestion): Boolean {
    if (question.options.size != 5) return false
    val bodies = question.options.map { stripOptionPrefix(it) }
    if (bodies.any { it.isBlank() }) return false

    val cleanPassage = question.cleanPassage().orEmpty()
    val cleanStem = question.stem.trim()
    val combined = "$cleanPassage\n$cleanStem".trim()
    if (cleanStem.length < 3) return false

    return when (question.category) {
      YdsCategory.IRRELEVANT_SENTENCE -> {
        hasRomanParagraphMarkers(combined) &&
          bodies.all { ROMAN_OPTION_BODY.matches(it) }
      }
      YdsCategory.PARAGRAPH_COMPLETION -> {
        BLANK_PATTERN.containsMatchIn(combined) &&
          combined.length >= 140 &&
          bodies.count { countWords(it) >= 4 } >= 4
      }
      YdsCategory.READING -> {
        cleanPassage.length >= 100
      }
      YdsCategory.CLOZE_TEST -> {
        cleanPassage.length >= 40 && BLANK_PATTERN.containsMatchIn(cleanPassage)
      }
      YdsCategory.DIALOGUE -> {
        BLANK_PATTERN.containsMatchIn(combined) &&
          (SPEAKER_LINE.findAll(combined).count() >= 2 || combined.count { it == ':' } >= 2)
      }
      YdsCategory.VOCAB, YdsCategory.GRAMMAR, YdsCategory.SENTENCE_COMPLETION -> {
        BLANK_PATTERN.containsMatchIn(cleanStem)
      }
      YdsCategory.TRANSLATION, YdsCategory.RESTATEMENT -> {
        cleanStem.length >= 20 && bodies.count { countWords(it) >= 3 } >= 4
      }
    }
  }

  private fun hasRomanParagraphMarkers(text: String): Boolean {
    return text.contains("(I)") &&
      text.contains("(II)") &&
      text.contains("(III)") &&
      text.contains("(IV)") &&
      text.contains("(V)")
  }

  private fun stripOptionPrefix(option: String): String {
    return option.trim().replaceFirst(OPTION_PREFIX, "").trim()
  }

  private fun countWords(text: String): Int {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    return trimmed.split(Regex("\\s+")).size
  }

  private fun looksTurkish(text: String): Boolean {
    if (TURKISH_DIACRITICS.containsMatchIn(text)) return true
    return TURKISH_WORDS.findAll(text).count() >= 2
  }
}

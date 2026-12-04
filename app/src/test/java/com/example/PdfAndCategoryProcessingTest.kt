package com.example

import com.example.model.YdsCategory
import com.example.model.YdsCategoryClassifier
import com.example.model.YdsQuestion
import com.example.service.PdfQuestionNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfAndCategoryProcessingTest {

  @Test
  fun normalizer_cleansPdfHyphenationOptionsAndGeneratesDeterministicFirestoreId() {
    val raw = YdsQuestion(
      id = "temp",
      category = YdsCategory.VOCAB,
      passage = "null",
      stem = "Prolonged exposure to envi-\nronmental noise can ---- sleep quality.",
      examTag = "null",
      realOsym = true,
      options = listOf("a. impair", "(B) enhance", "c: sustain", "D- promote", "e) validate"),
      correctIndex = 0,
      explanation = "null",
      sourceLabel = "  PDF: Ornek_Deneme_1  ",
    )

    val normalized = PdfQuestionNormalizer.normalizeSingle(raw, "PDF: Ornek Deneme 1")
    assertNotNull(normalized)
    val q = normalized!!

    assertEquals("Prolonged exposure to environmental noise can ---- sleep quality.", q.stem)
    assertNull(q.passage)
    assertEquals("", q.examTag)
    assertEquals(false, q.realOsym)
    assertEquals(listOf("A) impair", "B) enhance", "C) sustain", "D) promote", "E) validate"), q.options)
    assertEquals(YdsCategory.VOCAB, q.category)
    assertTrue("Doc ID must match Firestore rules", Regex("^pdf_[0-9a-f]{24}$").matches(q.id))

    val normalizedAgain = PdfQuestionNormalizer.normalizeSingle(raw, "PDF: Ornek Deneme 1")
    assertEquals(q.id, normalizedAgain?.id)
  }

  @Test
  fun normalizer_rejectsMalformedQuestionsWithBlankOrDuplicateOptions() {
    val bad = YdsQuestion(
      id = "bad",
      category = YdsCategory.VOCAB,
      stem = "Some sentence with ---- blank.",
      options = listOf("A) same", "B) same", "C) same", "D) ", "E) other"),
      correctIndex = 0,
    )
    assertNull(PdfQuestionNormalizer.normalizeSingle(bad, "PDF: Test"))
  }

  @Test
  fun classifier_fixesTranslationMislabeledAsVocab() {
    val enToTr = YdsQuestion(
      id = "t1",
      category = YdsCategory.VOCAB,
      stem = "Although renewable energy investments have increased rapidly, fossil fuels still supply most of the world's electricity.",
      options = listOf(
        "A) Yenilenebilir enerji yatırımları hızla artmış olsa da fosil yakıtlar hâlâ dünyanın elektriğinin çoğunu sağlamaktadır.",
        "B) Fosil yakıtlar dünyanın elektriğinin çoğunu sağladığı için yenilenebilir enerji yatırımları hızla artmıştır.",
        "C) Yenilenebilir enerji yatırımlarındaki hızlı artış, fosil yakıtların elektrik üretimindeki payını tamamen ortadan kaldırmıştır.",
        "D) Dünyanın elektriğinin çoğu yenilenebilir enerji kaynaklarından elde edilse de fosil yakıt yatırımları artmaktadır.",
        "E) Fosil yakıtlar yerine yenilenebilir enerjiye yapılan yatırımlar elektrik üretimini hızla artırmıştır.",
      ),
      correctIndex = 0,
    )
    val normalized = PdfQuestionNormalizer.normalizeSingle(enToTr, "PDF: Deneme")
    assertNotNull(normalized)
    assertEquals(YdsCategory.TRANSLATION, normalized!!.category)
  }

  @Test
  fun classifier_fixesParagraphCompletionMislabeledAsVocab() {
    val para = YdsQuestion(
      id = "p1",
      category = YdsCategory.VOCAB,
      stem = "Early astronomers relied primarily on naked-eye observations to chart planetary orbits. Over centuries, these careful records revealed subtle irregularities that existing geocentric models could not explain. ---- Consequently, the invention of the telescope accelerated a scientific revolution that reshaped humanity's view of the cosmos.",
      options = listOf(
        "A) This growing discrepancy eventually prompted scholars to test heliocentric explanations with greater mathematical precision.",
        "B) Marine navigation had already solved every geographical challenge across the Atlantic Ocean.",
        "C) Most ancient libraries stored agricultural ledgers rather than seasonal calendars.",
        "D) Modern radio telescopes now detect faint signals from distant galaxies billions of light-years away.",
        "E) Volcanic eruptions occasionally darkened European skies during the late Middle Ages.",
      ),
      correctIndex = 0,
    )
    val normalized = PdfQuestionNormalizer.normalizeSingle(para, "PDF: Deneme")
    assertNotNull(normalized)
    assertEquals(YdsCategory.PARAGRAPH_COMPLETION, normalized!!.category)
  }

  @Test
  fun classifier_fixesIrrelevantSentenceAndClozeMislabeledAsVocab() {
    val irrelevant = YdsCategoryClassifier.resolveCategory(
      declaredRaw = "VOCAB",
      passage = null,
      stem = "(I) Coral reefs support a remarkable variety of marine life. (II) Rising ocean temperatures cause coral bleaching. (III) Mountain goats are adapted to steep rocky terrain. (IV) Protecting reef ecosystems is therefore urgent. (V) Conservation programs focus on reducing coastal pollution.",
      options = listOf("A) I", "B) II", "C) III", "D) IV", "E) V"),
    )
    assertEquals(YdsCategory.IRRELEVANT_SENTENCE, irrelevant)

    val cloze = YdsCategoryClassifier.resolveCategory(
      declaredRaw = "VOCAB",
      passage = "Urban forests help cool city streets (17)---- absorbing solar radiation and releasing moisture into the air.",
      stem = "Parçadaki 17 numaralı boşluğa uygun seçeneği bulunuz.",
      options = listOf("A) by", "B) unless", "C) whereas", "D) despite", "E) until"),
    )
    assertEquals(YdsCategory.CLOZE_TEST, cloze)
  }

  @Test
  fun classifier_preservesGenuineVocabAndGrammarQuestions() {
    val vocab = YdsCategoryClassifier.resolveCategory(
      declaredRaw = "VOCAB",
      passage = null,
      stem = "The committee decided to ---- the proposal until further financial data became available.",
      options = listOf("A) postpone", "B) accelerate", "C) fabricate", "D) provoke", "E) abolish"),
    )
    assertEquals(YdsCategory.VOCAB, vocab)

    val grammar = YdsCategoryClassifier.resolveCategory(
      declaredRaw = "GRAMMAR",
      passage = null,
      stem = "---- the budget cuts were severe, the research team managed to finish the clinical trial on schedule.",
      options = listOf("A) Even though", "B) Because of", "C) In case of", "D) Provided that", "E) As a result of"),
    )
    assertEquals(YdsCategory.GRAMMAR, grammar)
  }

  @Test
  fun repair_reconstructsMissingParagraphForBrokenIrrelevantSentence() {
    val broken = YdsQuestion(
      id = "irr_broken",
      category = YdsCategory.IRRELEVANT_SENTENCE,
      passage = null,
      stem = "Which sentence disrupts the flow of the paragraph?",
      options = listOf(
        "A) Honeybees communicate the distance of rich flower patches through the waggle dance.",
        "B) Inside the dark hive, returning foragers trace a figure-eight pattern on the comb.",
        "C) Mountain goats possess split hooves adapted for climbing steep alpine cliffs.",
        "D) Nearby worker bees interpret the angle of this dance relative to gravity.",
        "E) This communication system enables colonies to exploit seasonal nectar sources efficiently.",
      ),
      correctIndex = 2,
    )

    val repaired = YdsCategoryClassifier.repairQuestionStructure(broken)
    assertEquals(YdsCategory.IRRELEVANT_SENTENCE, repaired.category)
    val passage = repaired.passage
    assertNotNull(passage)
    val nonNullPassage = requireNotNull(passage)
    assertTrue(nonNullPassage.contains("(I)"))
    assertTrue(nonNullPassage.contains("(III) Mountain goats"))
    assertTrue(nonNullPassage.contains("(V)"))
    assertEquals(listOf("A) I", "B) II", "C) III", "D) IV", "E) V"), repaired.options)
    assertEquals(2, repaired.correctIndex)
    assertTrue(YdsCategoryClassifier.isStructurallyValid(repaired))
  }

  @Test
  fun validator_rejectsReadingWithoutPassageAndShortParagraphWithoutBlank() {
    val brokenReading = YdsQuestion(
      id = "rdg_bad",
      category = YdsCategory.READING,
      passage = null,
      stem = "According to the passage, what caused the glacier to retreat?",
      options = listOf(
        "A) Rising summer temperatures",
        "B) Increased winter snowfall",
        "C) Volcanic ash deposits",
        "D) Shifts in ocean salinity",
        "E) Reduced solar radiation",
      ),
      correctIndex = 0,
    )
    assertEquals(false, YdsCategoryClassifier.isStructurallyValid(brokenReading))

    val brokenParagraph = YdsQuestion(
      id = "prg_bad",
      category = YdsCategory.PARAGRAPH_COMPLETION,
      passage = null,
      stem = "Choose the best sentence to complete the paragraph.",
      options = listOf(
        "A) Researchers analyzed the samples over three consecutive winters.",
        "B) Economic forecasts remained cautious throughout the third quarter.",
        "C) Public libraries expanded their digital archives last year.",
        "D) Coastal municipalities invested heavily in desalination facilities.",
        "E) Renewable power generation reached a new record in May.",
      ),
      correctIndex = 0,
    )
    assertEquals(false, YdsCategoryClassifier.isStructurallyValid(brokenParagraph))
  }
}

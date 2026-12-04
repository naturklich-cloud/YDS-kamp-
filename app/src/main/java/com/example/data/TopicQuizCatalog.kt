package com.example.data

import com.example.model.PassageGroupAssembler
import com.example.model.TopicAccentTone
import com.example.model.YdsCategory
import com.example.model.YdsQuestion
import java.util.Locale
import kotlin.random.Random

data class ExamSubTopicOption(
  val id: String,
  val title: String,
  val category: YdsCategory,
  val questionCount: Int = 10,
  val isGeneralMixed: Boolean = false,
  val matchKeywords: List<String> = emptyList(),
  val aiFocusInstruction: String? = null,
)

data class ExamTopicQuizGroup(
  val id: String,
  val title: String,
  val category: YdsCategory,
  val accentTone: TopicAccentTone,
  val infoSummary: String,
  val infoDescription: String,
  val subTopics: List<ExamSubTopicOption>,
)

object TopicQuizCatalog {

  val groups: List<ExamTopicQuizGroup> = listOf(
    ExamTopicQuizGroup(
      id = "topic_quiz_vocab",
      title = "Kelime Bilgisi",
      category = YdsCategory.VOCAB,
      accentTone = TopicAccentTone.SKY,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "Akademik isim, sıfat, fiil, zarf ve phrasal verb alt başlıklarından seçerek 10'ar soruluk odaklı kelime testleri çözebilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "vocab_mixed",
          title = "Karma Kelime Testi",
          category = YdsCategory.VOCAB,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "vocab_nouns_adjs",
          title = "İsim & Sıfat Soruları",
          category = YdsCategory.VOCAB,
          matchKeywords = listOf("isim", "sıfat", "noun", "adjective", "tion", "ment", "ity", "ive", "ous", "able"),
          aiFocusInstruction = "Focus exclusively on academic English NOUN and ADJECTIVE vocabulary blanks.",
        ),
        ExamSubTopicOption(
          id = "vocab_verbs_advs",
          title = "Fiil & Zarf Soruları",
          category = YdsCategory.VOCAB,
          matchKeywords = listOf("fiil", "zarf", "verb", "adverb", "ly", "severely", "rapidly", "significantly", "alleviate", "exacerbate"),
          aiFocusInstruction = "Focus exclusively on academic English VERB and ADVERB (-ly) vocabulary blanks.",
        ),
        ExamSubTopicOption(
          id = "vocab_phrasal",
          title = "Phrasal Verbs",
          category = YdsCategory.VOCAB,
          matchKeywords = listOf("phrasal", "carry out", "bring about", "account for", "stem from", "rule out", "put off", "give up", "turn down", "come across", "figure out", "make up"),
          aiFocusInstruction = "Focus EXCLUSIVELY on YDS-level English PHRASAL VERB options (e.g., carry out, bring about, stem from, rule out, account for, put off).",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_grammar",
      title = "Dil Bilgisi (Gramer)",
      category = YdsCategory.GRAMMAR,
      accentTone = TopicAccentTone.LAVENDER,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "Zamanlar, kipler, edilgen yapı, bağlaçlar, edatlar, cümlecikler ve kısaltmalar gibi gramer alt kırılımlarından 10 soruluk pratik yapabilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "grammar_mixed",
          title = "Karma Gramer Testi",
          category = YdsCategory.GRAMMAR,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "grammar_tenses",
          title = "Tenses (Zamanlar) & Zaman Uyumu",
          category = YdsCategory.GRAMMAR,
          matchKeywords = listOf("zaman", "tense", "past", "present", "future", "perfect", "since", "by the time", "had ", "have been", "will have"),
          aiFocusInstruction = "Focus EXCLUSIVELY on English TENSES and tense agreement (Past/Present/Future, Perfect tenses, time clauses).",
        ),
        ExamSubTopicOption(
          id = "grammar_modals_passive",
          title = "Modals (Kipler) & Edilgen Yapı",
          category = YdsCategory.GRAMMAR,
          matchKeywords = listOf("modal", "kip", "edilgen", "passive", "must have", "should have", "could have", "might have", "was ", "were ", "been "),
          aiFocusInstruction = "Focus EXCLUSIVELY on English MODALS (including modal perfects like must/should/could have V3) and PASSIVE VOICE / CAUSATIVES.",
        ),
        ExamSubTopicOption(
          id = "grammar_conjunctions",
          title = "Bağlaçlar (Conjunctions)",
          category = YdsCategory.GRAMMAR,
          matchKeywords = listOf("bağlaç", "zıtlık", "sebep", "although", "despite", "whereas", "however", "therefore", "unless", "in case", "because", "even though", "not only"),
          aiFocusInstruction = "Focus EXCLUSIVELY on English CONJUNCTIONS and transition words (although, despite, whereas, unless, in case, provided that, not only...but also, therefore).",
        ),
        ExamSubTopicOption(
          id = "grammar_prepositions",
          title = "Prepositions (Edatlar)",
          category = YdsCategory.GRAMMAR,
          matchKeywords = listOf("edat", "preposition", "through", "within", "across", "beyond", "throughout", "towards", "among", "between", " / "),
          aiFocusInstruction = "Focus EXCLUSIVELY on YDS double-blank PREPOSITION questions (e.g., 'in / through', 'to / within', 'for / across', 'on / between').",
        ),
        ExamSubTopicOption(
          id = "grammar_clauses_reductions",
          title = "Cümlecikler, If Clauses & Kısaltmalar",
          category = YdsCategory.GRAMMAR,
          matchKeywords = listOf("relative", "noun clause", "kısaltma", "participle", "gerund", "infinitive", "if ", "would have", "which", "whose", "where", "having "),
          aiFocusInstruction = "Focus EXCLUSIVELY on Relative Clauses, Noun Clauses, Conditionals (If Clauses / Inversion), and Participle/Gerund-Infinitive Reductions.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_cloze",
      title = "Cloze Test",
      category = YdsCategory.CLOZE_TEST,
      accentTone = TopicAccentTone.MINT,
      infoSummary = "2 Bütüncül Parça • 10 Soru",
      infoDescription = "Her alt konuda 5 boşluklu 2 bütüncül Cloze Test parçası sırasıyla (1'den 5'e) sunulur; aynı parçanın tüm boşlukları arka arkaya çözülür.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "cloze_mixed",
          title = "Karma Cloze Test (2 Parça)",
          category = YdsCategory.CLOZE_TEST,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "cloze_connectors",
          title = "Bağlaç & Geçiş Odaklı Cloze",
          category = YdsCategory.CLOZE_TEST,
          matchKeywords = listOf("bağlaç", "geçiş", "however", "although", "consequently", "therefore", "moreover", "yet", "whereas", "despite"),
          aiFocusInstruction = "Design the 5-blank Cloze passage with strong emphasis on discourse connectors, contrast/cause conjunctions, and sentence transitions alongside vocabulary/grammar.",
        ),
        ExamSubTopicOption(
          id = "cloze_tense_passive",
          title = "Zaman & Edilgen Yapı Odaklı Cloze",
          category = YdsCategory.CLOZE_TEST,
          matchKeywords = listOf("fiil", "zaman", "edilgen", "passive", "fiilimsi", "tense", "have been", "had ", "was ", "were "),
          aiFocusInstruction = "Design the 5-blank Cloze passage with strong emphasis on verb tenses, passive voice, modals, and participle reductions across the 5 blanks.",
        ),
        ExamSubTopicOption(
          id = "cloze_prep_vocab",
          title = "Edat & Kelime Odaklı Cloze",
          category = YdsCategory.CLOZE_TEST,
          matchKeywords = listOf("edat", "sözcüğ", "kelime", "preposition", "within", "through", "across", "from", "into"),
          aiFocusInstruction = "Design the 5-blank Cloze passage with strong emphasis on academic vocabulary collocations and fixed prepositions across the 5 blanks.",
        ),
        ExamSubTopicOption(
          id = "cloze_science_tech",
          title = "Fen, Sağlık & Teknoloji Parçaları",
          category = YdsCategory.CLOZE_TEST,
          matchKeywords = listOf("climate", "ocean", "cells", "bacteria", "energy", "brain", "medical", "virus", "satellite", "research", "species", "soil", "trees", "hydrothermal", "vaccine"),
          aiFocusInstruction = "Write the cohesive 5-blank Cloze passage on a SCIENCE, MEDICINE, ECOLOGY, or TECHNOLOGY topic.",
        ),
        ExamSubTopicOption(
          id = "cloze_social_history",
          title = "Sosyal Bilimler & Tarih Parçaları",
          category = YdsCategory.CLOZE_TEST,
          matchKeywords = listOf("ancient", "century", "economy", "society", "culture", "history", "civilization", "trade", "language", "education", "city", "urban", "art", "law"),
          aiFocusInstruction = "Write the cohesive 5-blank Cloze passage on a HISTORY, ARCHAEOLOGY, SOCIOLOGY, ECONOMICS, or CULTURE topic.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_sentence",
      title = "Cümle Tamamlama",
      category = YdsCategory.SENTENCE_COMPLETION,
      accentTone = TopicAccentTone.PEACH,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "Bağlaç yönü, zamir takibi ve zaman uyumu odaklı 10'ar soruluk cümle tamamlama testleri çözebilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "sentence_mixed",
          title = "Karma Cümle Tamamlama",
          category = YdsCategory.SENTENCE_COMPLETION,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "sentence_contrast",
          title = "Zıtlık Bağlaçlı (Although / Whereas)",
          category = YdsCategory.SENTENCE_COMPLETION,
          matchKeywords = listOf("although", "even though", "though", "whereas", "while", "despite", "in spite of", "zıtlık"),
          aiFocusInstruction = "Focus EXCLUSIVELY on Sentence Completion questions built around CONTRAST connectors (Although, Even though, Whereas, While, Despite).",
        ),
        ExamSubTopicOption(
          id = "sentence_cause_condition",
          title = "Sebep-Sonuç & Koşul Bağlaçlı",
          category = YdsCategory.SENTENCE_COMPLETION,
          matchKeywords = listOf("because", "since", "as ", "unless", "if ", "provided", "in case", "so that", "due to", "sebep", "koşul"),
          aiFocusInstruction = "Focus EXCLUSIVELY on Sentence Completion questions built around CAUSE-EFFECT and CONDITION connectors (Because, Since, Unless, If, Provided that, So that).",
        ),
        ExamSubTopicOption(
          id = "sentence_time_comparison",
          title = "Zaman & Kıyaslama Yapılı",
          category = YdsCategory.SENTENCE_COMPLETION,
          matchKeywords = listOf("when", "until", "before", "after", "once", "by the time", "as soon as", "just as", "more than", "zaman"),
          aiFocusInstruction = "Focus EXCLUSIVELY on Sentence Completion questions built around TIME and COMPARISON clauses (When, Until, By the time, Once, Just as, Rather than).",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_translation",
      title = "Çeviri",
      category = YdsCategory.TRANSLATION,
      accentTone = TopicAccentTone.INDIGO,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "İngilizce-Türkçe veya Türkçe-İngilizce çeviri yönünü seçerek 10 soruluk hızlı çeviri pratikleri yapabilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "trans_mixed",
          title = "Karma Çeviri Testi",
          category = YdsCategory.TRANSLATION,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "trans_en_tr",
          title = "İngilizce → Türkçe Çeviri",
          category = YdsCategory.TRANSLATION,
          matchKeywords = listOf("the ", "which ", "that ", "although ", "because ", "have ", "has "),
          aiFocusInstruction = "Generate ONLY English-to-Turkish translation questions: English academic sentence in stem, 5 Turkish sentence choices in options.",
        ),
        ExamSubTopicOption(
          id = "trans_tr_en",
          title = "Türkçe → İngilizce Çeviri",
          category = YdsCategory.TRANSLATION,
          matchKeywords = listOf("ğ", "ş", "ı", "ö", "ü", "ç", "için", "olduğu", "rağmen", "tarafından"),
          aiFocusInstruction = "Generate ONLY Turkish-to-English translation questions: Turkish academic sentence in stem, 5 English sentence choices in options.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_reading",
      title = "Okuma Parçaları",
      category = YdsCategory.READING,
      accentTone = TopicAccentTone.ROSE,
      infoSummary = "Bütüncül Okuma Parçaları • 10 Soru",
      infoDescription = "Aynı okuma parçasına bağlı soruları bozulmadan arka arkaya çözerek 10 soruluk okuma pratiği yapabilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "reading_mixed",
          title = "Karma Okuma Parçaları",
          category = YdsCategory.READING,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "reading_science",
          title = "Fen, Sağlık & Doğa Metinleri",
          category = YdsCategory.READING,
          matchKeywords = listOf("brain", "climate", "energy", "ocean", "species", "gene", "cell", "planet", "disease", "medical", "quantum", "ecosystem", "sleep"),
          aiFocusInstruction = "Write cohesive academic READING passages strictly on SCIENCE, MEDICINE, BIOLOGY, or TECHNOLOGY topics.",
        ),
        ExamSubTopicOption(
          id = "reading_social",
          title = "Sosyal Bilimler, Tarih & Kültür",
          category = YdsCategory.READING,
          matchKeywords = listOf("history", "ancient", "society", "economy", "culture", "art", "language", "education", "city", "empire", "trade", "psychology", "literature"),
          aiFocusInstruction = "Write cohesive academic READING passages strictly on HISTORY, SOCIOLOGY, ECONOMICS, PSYCHOLOGY, or CULTURE topics.",
        ),
        ExamSubTopicOption(
          id = "reading_inference_tone",
          title = "Çıkarım, Ana Fikir & Tutum Odaklı",
          category = YdsCategory.READING,
          matchKeywords = listOf("inferred", "attitude", "main", "purpose", "title", "tone", "concluded", "implies", "closest in meaning"),
          aiFocusInstruction = "Emphasize inference ('can be inferred'), main idea/best title, author's attitude/tone, and contextual vocabulary questions on cohesive academic passages.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_dialogue",
      title = "Diyalog Tamamlama",
      category = YdsCategory.DIALOGUE,
      accentTone = TopicAccentTone.SKY,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "Akademik tartışma veya röportaj formatında 10 soruluk diyalog tamamlama testleri çözebilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "dialogue_mixed",
          title = "Karma Diyalog Testi",
          category = YdsCategory.DIALOGUE,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "dialogue_academic",
          title = "Akademik & Bilimsel Tartışma",
          category = YdsCategory.DIALOGUE,
          matchKeywords = listOf("professor", "research", "study", "experiment", "scientist", "data", "theory", "climate", "patient", "doctor"),
          aiFocusInstruction = "Focus EXCLUSIVELY on academic, medical, or scientific dialogues between researchers, professors, doctors, or students.",
        ),
        ExamSubTopicOption(
          id = "dialogue_interview",
          title = "Röportaj & Günlük Yaşam",
          category = YdsCategory.DIALOGUE,
          matchKeywords = listOf("interviewer", "journalist", "reporter", "author", "travel", "book", "film", "work", "office", "city"),
          aiFocusInstruction = "Focus EXCLUSIVELY on interviewer-expert and thoughtful everyday intellectual dialogues.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_restatement",
      title = "Yakın Anlamlı Cümle",
      category = YdsCategory.RESTATEMENT,
      accentTone = TopicAccentTone.LAVENDER,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "Bağlaç, derece ve kip eşdeğerlerini ölçen 10 soruluk yakın anlamlı cümle (Restatement) testleri çözebilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "restatement_mixed",
          title = "Karma Yakın Anlam Testi",
          category = YdsCategory.RESTATEMENT,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "restatement_connectors",
          title = "Bağlaç & Koşul Dönüşümleri",
          category = YdsCategory.RESTATEMENT,
          matchKeywords = listOf("although", "despite", "unless", "if ", "because", "even though", "whereas", "only if"),
          aiFocusInstruction = "Focus EXCLUSIVELY on Restatement sentences built around contrast, cause-effect, and conditional paraphrases (Although<->Despite, Unless<->If not).",
        ),
        ExamSubTopicOption(
          id = "restatement_degree_modal",
          title = "Derece, Miktar & Kip Dönüşümleri",
          category = YdsCategory.RESTATEMENT,
          matchKeywords = listOf("more than", "as ", "only", "barely", "hardly", "must", "should", "might", "no other", "far more", "rarely"),
          aiFocusInstruction = "Focus EXCLUSIVELY on Restatement sentences built around comparatives/superlatives, quantifiers (barely, no other, solely), and modal paraphrases.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_paragraph",
      title = "Paragraf Tamamlama",
      category = YdsCategory.PARAGRAPH_COMPLETION,
      accentTone = TopicAccentTone.MINT,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "Referans zamirleri ve düşünce akışı köprülerini ölçen 10 soruluk paragraf tamamlama testleri çözebilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "paragraph_mixed",
          title = "Karma Paragraf Tamamlama",
          category = YdsCategory.PARAGRAPH_COMPLETION,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "paragraph_bridge",
          title = "Orta Köprü & Referans Cümlesi",
          category = YdsCategory.PARAGRAPH_COMPLETION,
          matchKeywords = listOf("however", "therefore", "this ", "these ", "such ", "for example", "as a result"),
          aiFocusInstruction = "Place the missing sentence blank in the MIDDLE of the paragraph, testing transition and pronoun-reference bridges.",
        ),
        ExamSubTopicOption(
          id = "paragraph_intro_concl",
          title = "Giriş & Sonuç Cümlesi Tamamlama",
          category = YdsCategory.PARAGRAPH_COMPLETION,
          matchKeywords = listOf("consequently", "in short", "overall", "thus", "ultimately", "conclusion"),
          aiFocusInstruction = "Place the missing sentence blank at the OPENING (topic sentence) or CLOSING (concluding sentence) of the paragraph.",
        ),
      ),
    ),
    ExamTopicQuizGroup(
      id = "topic_quiz_irrelevant",
      title = "Anlam Bütünlüğünü Bozan",
      category = YdsCategory.IRRELEVANT_SENTENCE,
      accentTone = TopicAccentTone.PEACH,
      infoSummary = "10 Soruluk Alt Konu Testleri",
      infoDescription = "5 cümlelik akademik paragraflarda odak kayması yaratan cümleyi yakalamaya yönelik 10 soruluk testler çözebilirsiniz.",
      subTopics = listOf(
        ExamSubTopicOption(
          id = "irrelevant_mixed",
          title = "Karma Anlam Bozan Testi",
          category = YdsCategory.IRRELEVANT_SENTENCE,
          isGeneralMixed = true,
        ),
        ExamSubTopicOption(
          id = "irrelevant_science",
          title = "Fen, Sağlık & Teknoloji Paragrafları",
          category = YdsCategory.IRRELEVANT_SENTENCE,
          matchKeywords = listOf("science", "planet", "energy", "brain", "ocean", "climate", "cell", "species", "medical", "space", "technology", "forest"),
          aiFocusInstruction = "Write all Irrelevant Sentence paragraphs on SCIENCE, MEDICINE, ECOLOGY, or TECHNOLOGY topics.",
        ),
        ExamSubTopicOption(
          id = "irrelevant_social",
          title = "Sosyal Bilimler & Tarih Paragrafları",
          category = YdsCategory.IRRELEVANT_SENTENCE,
          matchKeywords = listOf("history", "ancient", "culture", "society", "economy", "art", "music", "language", "education", "city", "trade", "empire"),
          aiFocusInstruction = "Write all Irrelevant Sentence paragraphs on HISTORY, ARCHAEOLOGY, CULTURE, ECONOMICS, or SOCIOLOGY topics.",
        ),
      ),
    ),
  )

  /**
   * Checks whether a single question matches the focus of [subTopic].
   */
  fun questionMatchesSubTopic(question: YdsQuestion, subTopic: ExamSubTopicOption): Boolean {
    if (question.category != subTopic.category) return false
    if (subTopic.isGeneralMixed || subTopic.matchKeywords.isEmpty()) return true

    // Translation direction detection is more accurate on stem language
    if (subTopic.id == "trans_tr_en") {
      val stemLower = question.stem.lowercase(Locale("tr", "TR"))
      return stemLower.any { it in "ğşşıöüç" } ||
        listOf("için", "olduğu", "olarak", "rağmen", "tarafından", "ancak", "birçok").any { stemLower.contains(it) }
    }
    if (subTopic.id == "trans_en_tr") {
      val stemLower = question.stem.lowercase(Locale("tr", "TR"))
      val hasTurkishChars = stemLower.any { it in "ğşöüçı" }
      return !hasTurkishChars
    }

    val haystack = buildString {
      append(question.cleanPassage().orEmpty())
      append(' ')
      append(question.stem)
      append(' ')
      append(question.options.joinToString(" "))
      append(' ')
      append(question.cleanExplanation())
    }.lowercase(Locale.US)

    return subTopic.matchKeywords.any { kw -> haystack.contains(kw.lowercase(Locale.US)) }
  }

  /**
   * Counts how many cohesive questions in [pool] directly match [subTopic].
   */
  fun countMatchingSubTopicQuestions(pool: List<YdsQuestion>, subTopic: ExamSubTopicOption): Int {
    val inCat = pool.filter { it.category == subTopic.category }
    if (subTopic.isGeneralMixed) {
      return PassageGroupAssembler.countCohesiveQuestions(inCat, subTopic.category)
    }
    if (PassageGroupAssembler.isPassageCategory(subTopic.category)) {
      return inCat
        .groupBy { PassageGroupAssembler.effectiveGroupKey(it) }
        .values
        .filter { group -> group.size >= 2 && group.any { questionMatchesSubTopic(it, subTopic) } }
        .sumOf { it.size }
    }
    return inCat.count { questionMatchesSubTopic(it, subTopic) }
  }

  /**
   * Assembles a [subTopic.questionCount]-question quiz prioritizing subtopic matches first,
   * while ALWAYS keeping Cloze Test and Reading passages cohesive & sequentially ordered.
   */
  fun assembleSubTopicQuiz(
    pool: List<YdsQuestion>,
    subTopic: ExamSubTopicOption,
    random: Random = Random.Default,
  ): List<YdsQuestion> {
    val target = subTopic.questionCount.coerceIn(1, 50)
    val inCat = pool.filter { it.category == subTopic.category }
    if (inCat.isEmpty()) return emptyList()

    if (PassageGroupAssembler.isPassageCategory(subTopic.category)) {
      if (subTopic.isGeneralMixed) {
        return PassageGroupAssembler.selectGroupedQuestions(inCat, subTopic.category, target, random)
      }
      val grouped = inCat.groupBy { PassageGroupAssembler.effectiveGroupKey(it) }
      val matchingQuestions = grouped.values
        .filter { grp -> grp.any { questionMatchesSubTopic(it, subTopic) } }
        .flatten()
      val selected = PassageGroupAssembler.selectGroupedQuestions(
        allQuestions = matchingQuestions,
        category = subTopic.category,
        targetCount = target,
        random = random,
      ).toMutableList()
      if (selected.size < target) {
        val usedIds = selected.map { it.id }.toSet()
        val remaining = inCat.filterNot { it.id in usedIds }
        selected.addAll(
          PassageGroupAssembler.selectGroupedQuestions(
            allQuestions = remaining,
            category = subTopic.category,
            targetCount = target - selected.size,
            random = random,
          )
        )
      }
      return selected.take(target)
    }

    // Standalone category: matching subtopic questions first, then fallback from same category
    val matching = inCat.filter { questionMatchesSubTopic(it, subTopic) }.shuffled(random)
    if (matching.size >= target) {
      return matching.take(target)
    }
    val usedIds = matching.map { it.id }.toSet()
    val fallback = inCat.filterNot { it.id in usedIds }.shuffled(random)
    return (matching + fallback).take(target)
  }
}

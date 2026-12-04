package com.example.data

import com.example.model.ReadingArticle
import com.example.model.ReadingCheckQuestion
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.model.ReadingSentence
import com.example.model.ReadingVocabItem
import com.example.model.SentenceChunk
import com.example.model.SentenceChunkRole

internal val B2_READING_ARTICLES: List<ReadingArticle> = listOf(
  ReadingArticle(
    id = "b2_ai_diagnostics",
    title = "Artificial Intelligence in Clinical Diagnostics",
    subtitleTr = "Klinik Tanıda Yapay Zekânın Rolü ve Sınırları",
    level = ReadingLevel.B2,
    domain = ReadingDomain.TECH,
    estimatedMinutes = 5,
    ydsStrategyTipTr = "B2 YDS metinlerinde 'despite / whereas / yet' bağlaçları teknolojinin hem avantajını hem sınırlılığını dengeli verir. 'Tamamen yerini alır' gibi aşırı uçlu şıkları eleyin.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Machine learning algorithms trained on hundreds of thousands of medical scans can now detect subtle abnormalities that occasionally escape the human eye.",
        turkishTranslation = "Yüz binlerce tıbbi tarama üzerinde eğitilmiş makine öğrenmesi algoritmaları, artık insan gözünden zaman zaman kaçabilen ince anormallikleri tespit edebilmektedir.",
        grammarPattern = "Past Participle Kısaltma (trained on...) + Relative Clause (that occasionally escape...)",
        chunks = listOf(
          SentenceChunk("Machine learning algorithms trained on hundreds of thousands of medical scans", SentenceChunkRole.SUBJECT, "Edilgen kısaltma ile genişletilmiş özne"),
          SentenceChunk("can now detect subtle abnormalities", SentenceChunkRole.VERB, "Ana yüklem ve nesne"),
          SentenceChunk("that occasionally escape the human eye", SentenceChunkRole.CLAUSE, "'abnormalities' ismini tanımlayan sıfat cümleciği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("detect", "v.", "tespit etmek, saptamak", listOf("identify", "spot"), "Tıp ve bilim metinlerinde en sık geçen fiillerdendir."),
          ReadingVocabItem("subtle", "adj.", "ince, kolay fark edilmeyen", listOf("slight", "delicate"), "YDS'de 'subtle difference/change' kalıbıyla çok çıkar."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "In radiology and dermatology, automated screening tools have notably shortened diagnostic waiting times, allowing physicians to prioritize urgent cases.",
        turkishTranslation = "Radyoloji ve dermatolojide otomatik tarama araçları tanı bekleme sürelerini belirgin biçimde kısaltmış ve hekimlerin acil vakalara öncelik vermesini sağlamıştır.",
        grammarPattern = "Present Perfect (have notably shortened) + Sonuç Participle (, allowing physicians to...)",
        chunks = listOf(
          SentenceChunk("In radiology and dermatology", SentenceChunkRole.MODIFIER, "Alan belirleyen edat öbeği"),
          SentenceChunk("automated screening tools", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("have notably shortened diagnostic waiting times", SentenceChunkRole.VERB, "Ana yüklem"),
          SentenceChunk("allowing physicians to prioritize urgent cases", SentenceChunkRole.CLAUSE, "Sonuç bildiren V-ing yan cümlesi"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("notably", "adv.", "özellikle, dikkate değer biçimde", listOf("remarkably", "markedly"), "Önemli etki vurgulayan zarftır."),
          ReadingVocabItem("prioritize", "v.", "önceliklendirmek", listOf("rank first", "give precedence to"), "Yönetim ve sağlık bağlamlarında yaygındır."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "Despite these promising advances, researchers caution that diagnostic models may underperform when deployed in hospitals whose patient populations differ from the original training data.",
        turkishTranslation = "Bu umut verici ilerlemelere rağmen araştırmacılar, tanı modellerinin hasta profili orijinal eğitim verilerinden farklı olan hastanelerde kullanıldığında düşük performans gösterebileceği konusunda uyarıyor.",
        grammarPattern = "Edat Zıtlığı (Despite + NP) + Kısaltılmış Zaman (when deployed) + İyelik Sıfat Cümlesi (whose...)",
        chunks = listOf(
          SentenceChunk("Despite these promising advances", SentenceChunkRole.CONNECTOR, "'Despite' isim öbeği alır; cümle almaz"),
          SentenceChunk("researchers caution", SentenceChunkRole.SUBJECT, "Özne + uyarı fiili"),
          SentenceChunk("that diagnostic models may underperform when deployed in hospitals", SentenceChunkRole.CLAUSE, "'when they are deployed' edilgen kısaltması"),
          SentenceChunk("whose patient populations differ from the original training data", SentenceChunkRole.CLAUSE, "'hospitals' için sahiplik bildiren 'whose' yan cümlesi"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("caution", "v.", "uyarmak, dikkat çekmek", listOf("warn", "advise"), "Akademik metinlerde 'warn' yerine sıklıkla tercih edilir."),
          ReadingVocabItem("deploy", "v.", "devreye almak, sahada kullanmak", listOf("implement", "utilize"), "Teknoloji ve sistemlerin kullanıma alınmasını anlatır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Furthermore, because many deep learning systems operate as opaque 'black boxes', clinicians sometimes struggle to verify the reasoning behind a given recommendation.",
        turkishTranslation = "Dahası, pek çok derin öğrenme sistemi şeffaf olmayan 'kara kutular' gibi çalıştığından, klinisyenler bazen belirli bir önerinin arkasındaki mantığı doğrulamakta zorlanırlar.",
        grammarPattern = "Ekleme Zarfı (Furthermore) + Sebep Cümlesi (because...) + 'struggle to V1'",
        chunks = listOf(
          SentenceChunk("Furthermore", SentenceChunkRole.CONNECTOR, "Önceki soruna ek bir sınırlılık ekleyen bağlaç"),
          SentenceChunk("because many deep learning systems operate as opaque 'black boxes'", SentenceChunkRole.CLAUSE, "Sebep yan cümlesi"),
          SentenceChunk("clinicians sometimes struggle to verify", SentenceChunkRole.VERB, "Ana özne ve yüklem"),
          SentenceChunk("the reasoning behind a given recommendation", SentenceChunkRole.MODIFIER, "Nesne öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("opaque", "adj.", "şeffaf olmayan, anlaşılması güç", listOf("obscure", "non-transparent"), "'transparent' sıfatının zıt anlamlısıdır."),
          ReadingVocabItem("verify", "v.", "doğrulamak, teyit etmek", listOf("confirm", "validate"), "Bilimsel yöntem sorularının çekirdek fiilidir."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Rather than replacing doctors, therefore, artificial intelligence is increasingly viewed as a collaborative assistant that augments clinical judgment.",
        turkishTranslation = "Bu nedenle yapay zekâ, doktorların yerini almaktan ziyade klinik muhakemeyi güçlendiren iş birlikçi bir asistan olarak giderek daha fazla görülmektedir.",
        grammarPattern = "Tercih/Karşıtlık (Rather than + V-ing) + Edilgen Yapı (is increasingly viewed as)",
        chunks = listOf(
          SentenceChunk("Rather than replacing doctors", SentenceChunkRole.CONNECTOR, "'... yapmaktansa / yerine' karşıtlık öbeği"),
          SentenceChunk("artificial intelligence", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("is increasingly viewed as a collaborative assistant", SentenceChunkRole.VERB, "Geniş zaman edilgen yapı"),
          SentenceChunk("that augments clinical judgment", SentenceChunkRole.CLAUSE, "'assistant' ismini niteleyen sıfat cümleciği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("collaborative", "adj.", "iş birlikçi, ortak çalışan", listOf("cooperative", "joint"), "İnsan-makine etkileşimi metinlerinde sık geçer."),
          ReadingVocabItem("augment", "v.", "artırmak, güçlendirmek", listOf("enhance", "boost"), "YDS üst düzey fiil sorularında sıkça sorulur."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "b2_ai_q1",
        questionTypeTr = "Detay Sorusu",
        stem = "According to the passage, why might an AI diagnostic model perform poorly in a new hospital?",
        options = listOf(
          "A) Because doctors refuse to review any automated screening results",
          "B) Because the new hospital's patient demographics may not match its training dataset",
          "C) Because medical scans take significantly longer to process than manual exams",
          "D) Because deep learning systems cannot be used in dermatology or radiology",
          "E) Because urgent cases are automatically removed from diagnostic queues",
        ),
        correctIndex = 1,
        explanationTr = "3. cümlede hasta popülasyonu orijinal eğitim verisinden farklı olan hastanelerde modellerin düşük performans gösterebileceği ('underperform') belirtilir (B).",
      ),
      ReadingCheckQuestion(
        id = "b2_ai_q2",
        questionTypeTr = "Ana Fikir / Tutum",
        stem = "What is the prevailing view of artificial intelligence in medicine presented at the end of the passage?",
        options = listOf(
          "A) It will completely replace human physicians within the next decade.",
          "B) It should be banned until all black-box systems become obsolete.",
          "C) It serves best as a supportive partner that enhances doctors' decision-making.",
          "D) It is only reliable for administrative scheduling rather than scan analysis.",
          "E) It eliminates the need for clinicians to verify diagnostic reasoning.",
        ),
        correctIndex = 2,
        explanationTr = "Son cümlede yapay zekânın doktorların yerini almak yerine klinik yargıyı güçlendiren ('augments clinical judgment') bir yardımcı olduğu vurgulanır (C).",
      ),
    ),
  ),

  ReadingArticle(
    id = "b2_cognitive_bias",
    title = "Confirmation Bias in Everyday Decision-Making",
    subtitleTr = "Günlük Karar Almada Doğrulama Yanlılığı",
    level = ReadingLevel.B2,
    domain = ReadingDomain.PSYCHOLOGY,
    estimatedMinutes = 5,
    ydsStrategyTipTr = "Psikoloji metinlerinde 'even when / regardless of / tend to' ifadeleri insan davranışının istisnasız değil eğilimsel olduğunu gösterir; şıklarda abartılı genellemelere dikkat edin.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Human beings rarely evaluate new evidence with complete objectivity; instead, we naturally gravitate toward information that reinforces our preexisting beliefs.",
        turkishTranslation = "İnsanlar yeni kanıtları nadiren tam bir nesnellikle değerlendirir; bunun yerine doğal olarak önceden var olan inançlarımızı pekiştiren bilgilere yöneliriz.",
        grammarPattern = "Olumsuz Sıklık Zarfı (rarely) + Karşıtlık Geçişi (; instead,) + Relative Clause",
        chunks = listOf(
          SentenceChunk("Human beings rarely evaluate new evidence with complete objectivity", SentenceChunkRole.CLAUSE, "1. ana yargı ('rarely' olumsuz anlam taşır)"),
          SentenceChunk("instead", SentenceChunkRole.CONNECTOR, "'bunun yerine' karşıtlık zarfı"),
          SentenceChunk("we naturally gravitate toward information", SentenceChunkRole.VERB, "'gravitate toward' = ...ya eğilim göstermek/çekilmek"),
          SentenceChunk("that reinforces our preexisting beliefs", SentenceChunkRole.CLAUSE, "Sıfat cümleciği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("reinforce", "v.", "pekiştirmek, güçlendirmek", listOf("strengthen", "bolster"), "Psikoloji ve eğitim metinlerinin temel fiilidir."),
          ReadingVocabItem("preexisting", "adj.", "önceden var olan", listOf("prior", "established"), "'pre-' ön eki zaman önceliği katar."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "Psychologists refer to this mental shortcut as confirmation bias, a tendency that operates largely beneath conscious awareness.",
        turkishTranslation = "Psikologlar bu zihinsel kısayolu, büyük ölçüde bilinçli farkındalığın altında işleyen bir eğilim olan doğrulama yanlılığı olarak adlandırır.",
        grammarPattern = "Fiil Kalıbı (refer to X as Y) + Appositive İsim Öbeği (a tendency that...)",
        chunks = listOf(
          SentenceChunk("Psychologists", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("refer to this mental shortcut as confirmation bias", SentenceChunkRole.VERB, "'refer to A as B' = A'yı B olarak adlandırmak"),
          SentenceChunk("a tendency that operates largely beneath conscious awareness", SentenceChunkRole.CLAUSE, "'confirmation bias' kavramını açıklayan ara öbek"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("tendency", "n.", "eğilim, yatkınlık", listOf("inclination", "propensity"), "'tend to' fiilinin isim halidir."),
          ReadingVocabItem("awareness", "n.", "farkındalık, bilinç", listOf("consciousness", "recognition"), "'raise awareness' kalıbıyla da sık çıkar."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "When confronted with contradictory data, individuals frequently scrutinize the opposing argument's flaws while accepting supportive claims with minimal skepticism.",
        turkishTranslation = "Çelişen verilerle karşılaştıklarında bireyler, destekleyici iddiaları asgari kuşkuculukla kabul ederken karşıt argümanın kusurlarını sıklıkla titizlikle incelerler.",
        grammarPattern = "Edilgen Zaman Kısaltması (When confronted with...) + Zıtlık (while + V-ing)",
        chunks = listOf(
          SentenceChunk("When confronted with contradictory data", SentenceChunkRole.CLAUSE, "'When they are confronted with' kısaltması"),
          SentenceChunk("individuals frequently scrutinize the opposing argument's flaws", SentenceChunkRole.VERB, "Ana özne ve fiil"),
          SentenceChunk("while accepting supportive claims with minimal skepticism", SentenceChunkRole.CLAUSE, "Aynı özneyle kurulan zıtlık kısaltması"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("contradictory", "adj.", "çelişkili, zıt", listOf("conflicting", "inconsistent"), "Akademik tartışmalarda anahtar sıfattır."),
          ReadingVocabItem("scrutinize", "v.", "titizlikle incelemek", listOf("examine closely", "inspect"), "YDS B2-C1 kelime sorularının gözde fiilidir."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Even highly educated experts are not immune to this distortion, especially when personal identity or professional reputation is at stake.",
        turkishTranslation = "Yüksek eğitimli uzmanlar dahi, özellikle kişisel kimlik veya mesleki itibar söz konusu olduğunda bu çarpıtmaya karşı bağışık değildir.",
        grammarPattern = "Vurgu Zarfı (Even) + Sıfat + Edat (immune to) + İdiomatik İfade (at stake)",
        chunks = listOf(
          SentenceChunk("Even highly educated experts", SentenceChunkRole.SUBJECT, "'Even' beklenmedik özneyi vurgular"),
          SentenceChunk("are not immune to this distortion", SentenceChunkRole.VERB, "'be immune to' = ...ya karşı bağışık/etkilenmez olmak"),
          SentenceChunk("especially when personal identity or professional reputation is at stake", SentenceChunkRole.CLAUSE, "'at stake' = risk altında / söz konusu"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("immune to", "adj. phr.", "...ya karşı bağışık, etkilenmez", listOf("unaffected by", "exempt from"), "Mecazi anlamda 'etkilenmez' olarak sık kullanılır."),
          ReadingVocabItem("distortion", "n.", "çarpıtma, bozulma", listOf("bias", "misrepresentation"), "'distort' fiilinden türeyen isimdir."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Actively seeking out well-reasoned counterarguments and debating in diverse teams can substantially mitigate the impact of biased thinking.",
        turkishTranslation = "İyi gerekçelendirilmiş karşı argümanları aktif biçimde aramak ve çeşitli bakış açılarına sahip ekiplerde tartışmak, yanlı düşüncenin etkisini önemli ölçüde hafifletebilir.",
        grammarPattern = "Bileşik Gerund Özne (Seeking ... and debating ...) + Modal Fiil (can substantially mitigate)",
        chunks = listOf(
          SentenceChunk("Actively seeking out well-reasoned counterarguments and debating in diverse teams", SentenceChunkRole.SUBJECT, "İki V-ing öbeğinden oluşan özne"),
          SentenceChunk("can substantially mitigate", SentenceChunkRole.VERB, "Olasılık ve çözüm bildiren yüklem"),
          SentenceChunk("the impact of biased thinking", SentenceChunkRole.MODIFIER, "Nesne öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("substantially", "adv.", "önemli ölçüde, kayda değer biçimde", listOf("significantly", "considerably"), "Etki derecesi bildirir."),
          ReadingVocabItem("mitigate", "v.", "hafifletmek, azaltmak", listOf("alleviate", "reduce"), "YDS'de en sık çıkan üst düzey fiillerden biridir."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "b2_bias_q1",
        questionTypeTr = "Çıkarım",
        stem = "What can be inferred about education and confirmation bias from the passage?",
        options = listOf(
          "A) Advanced academic degrees completely protect experts from biased judgment.",
          "B) High education alone does not prevent individuals from falling into confirmation bias.",
          "C) Only people with minimal skepticism experience confirmation bias.",
          "D) Experts are more objective specifically when their reputation is threatened.",
          "E) Confirmation bias disappears once a person becomes aware of its definition.",
        ),
        correctIndex = 1,
        explanationTr = "4. cümlede yüksek eğitimli uzmanların dahi bu çarpıtmaya karşı bağışık olmadığı ('not immune to') açıkça belirtilir (B).",
      ),
      ReadingCheckQuestion(
        id = "b2_bias_q2",
        questionTypeTr = "Detay Sorusu",
        stem = "Which strategy is recommended to lessen the effects of confirmation bias?",
        options = listOf(
          "A) Avoiding teams with different viewpoints to maintain harmony",
          "B) Relying exclusively on mental shortcuts during rapid decisions",
          "C) Deliberately examining strong counterarguments and discussing with diverse groups",
          "D) Ignoring supportive claims regardless of how strong their evidence is",
          "E) Hiding one's professional reputation during public debates",
        ),
        correctIndex = 2,
        explanationTr = "Son cümlede gerekçeli karşı argümanları aktif biçimde aramak ve çeşitli ekiplerde tartışmak çözüm olarak sunulur (C).",
      ),
    ),
  ),

  ReadingArticle(
    id = "b2_microplastics",
    title = "Microplastics in Marine Food Webs",
    subtitleTr = "Deniz Besin Ağlarında Mikroplastik Tehdidi",
    level = ReadingLevel.B2,
    domain = ReadingDomain.ENVIRONMENT,
    estimatedMinutes = 5,
    ydsStrategyTipTr = "Süreç anlatan fen metinlerinde 'once / over time / as they...' geçişleri olayların zincirleme sırasını gösterir. Parçadaki neden-sonuç zincirini adım adım izleyin.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Once discarded into oceans, conventional plastic waste does not biodegrade; rather, sunlight and wave action break it into microscopic fragments.",
        turkishTranslation = "Okyanuslara atıldıktan sonra geleneksel plastik atıklar biyolojik olarak çözünmez; aksine güneş ışığı ve dalga hareketi onları mikroskobik parçalara ayırır.",
        grammarPattern = "Zaman Kısaltması (Once discarded = Once it is discarded) + Karşıtlık (; rather,)",
        chunks = listOf(
          SentenceChunk("Once discarded into oceans", SentenceChunkRole.CLAUSE, "'Bir kez okyanuslara atıldığında' edilgen kısaltması"),
          SentenceChunk("conventional plastic waste does not biodegrade", SentenceChunkRole.VERB, "1. ana cümle"),
          SentenceChunk("rather", SentenceChunkRole.CONNECTOR, "'aksine' düzeltici bağlaç"),
          SentenceChunk("sunlight and wave action break it into microscopic fragments", SentenceChunkRole.CLAUSE, "Gerçekleşen fiziksel süreci anlatan 2. cümle"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("discard", "v.", "atmak, elden çıkarmak", listOf("dispose of", "throw away"), "Atık ve geri dönüşüm metinlerinde sık geçer."),
          ReadingVocabItem("conventional", "adj.", "geleneksel, alışılmış", listOf("traditional", "standard"), "Yeni alternatiflerle kıyaslama yaparken kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "Measuring less than five millimeters across, these microplastics are readily ingested by plankton and filter-feeding shellfish that mistake them for food.",
        turkishTranslation = "Çapı beş milimetreden küçük olan bu mikroplastikler, onları yiyecek sanan planktonlar ve suyu süzerek beslenen kabuklu deniz canlıları tarafından kolayca yutulur.",
        grammarPattern = "Participle Giriş (Measuring less than...) + Edilgen Yapı (are readily ingested by) + 'mistake A for B'",
        chunks = listOf(
          SentenceChunk("Measuring less than five millimeters across", SentenceChunkRole.CLAUSE, "Ölçü bildiren participle kısaltması"),
          SentenceChunk("these microplastics", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("are readily ingested by plankton and filter-feeding shellfish", SentenceChunkRole.VERB, "Edilgen yüklem"),
          SentenceChunk("that mistake them for food", SentenceChunkRole.CLAUSE, "'mistake A for B' = A'yı B sanmak"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("readily", "adv.", "kolayca, hiç zorlanmadan", listOf("easily", "effortlessly"), "YDS'de 'hemen/kolayca' anlamıyla sık çıkar."),
          ReadingVocabItem("ingest", "v.", "yutmak, sindirim yoluyla almak", listOf("consume", "swallow"), "Biyoloji ve toksikoloji metinlerinin standart fiilidir."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "As larger predators consume contaminated prey, toxic chemicals attached to plastic surfaces accumulate at progressively higher concentrations up the food chain.",
        turkishTranslation = "Daha büyük avcılar kirlenmiş avları tükettikçe, plastik yüzeylere tutunmuş zehirli kimyasallar besin zincirinde yukarı doğru giderek artan yoğunluklarda birikir.",
        grammarPattern = "Eşzamanlı Süreç Bağlacı (As...) + Past Participle (attached to...) + Artış Zarfı (progressively)",
        chunks = listOf(
          SentenceChunk("As larger predators consume contaminated prey", SentenceChunkRole.CLAUSE, "'...dıkça' anlamı veren 'As' yan cümlesi"),
          SentenceChunk("toxic chemicals attached to plastic surfaces", SentenceChunkRole.SUBJECT, "Kısaltılmış sıfat cümleciği içeren özne"),
          SentenceChunk("accumulate at progressively higher concentrations", SentenceChunkRole.VERB, "Ana yüklem ve zarf öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("contaminated", "adj.", "kirlenmiş, bulaşmış", listOf("polluted", "tainted"), "Su, gıda ve toprak kirliliği bağlamında geçer."),
          ReadingVocabItem("accumulate", "v.", "birikmek, toplanmak", listOf("build up", "amass"), "Fen ve ekonomi metinlerinde çok sık kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Because marine plastic pollution crosses national boundaries effortlessly, effective remediation depends on binding international agreements as well as upstream reductions in single-use packaging.",
        turkishTranslation = "Deniz plastik kirliliği ulusal sınırları zahmetsizce aştığından, etkili bir iyileştirme tek kullanımlık ambalajların kaynağında azaltılmasının yanı sıra bağlayıcı uluslararası anlaşmalara da bağlıdır.",
        grammarPattern = "Sebep Cümlesi (Because...) + 'depend on' + Ekleme Bağlacı (as well as)",
        chunks = listOf(
          SentenceChunk("Because marine plastic pollution crosses national boundaries effortlessly", SentenceChunkRole.CLAUSE, "Gerekçe yan cümlesi"),
          SentenceChunk("effective remediation", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("depends on binding international agreements", SentenceChunkRole.VERB, "'depend on' = ...ya bağlı olmak"),
          SentenceChunk("as well as upstream reductions in single-use packaging", SentenceChunkRole.CONNECTOR, "'as well as' = ...nın yanı sıra"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("remediation", "n.", "iyileştirme, kirliliği giderme", listOf("restoration", "cleanup"), "Çevre politikası metinlerinde sık geçen akademik isimdir."),
          ReadingVocabItem("binding", "adj.", "bağlayıcı, hukuken zorunlu", listOf("mandatory", "enforceable"), "'binding agreement/treaty' kalıbıyla kullanılır."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "b2_micro_q1",
        questionTypeTr = "Detay Sorusu",
        stem = "How do microplastics initially form in ocean environments according to the passage?",
        options = listOf(
          "A) Plankton manufacture microscopic plastics during photosynthesis.",
          "B) Conventional plastics biodegrade rapidly into harmless organic soil.",
          "C) Sunlight and waves break discarded plastics down into tiny fragments.",
          "D) Shellfish release chemical coatings that harden into plastic beads.",
          "E) International treaties require factories to shred packaging at sea.",
        ),
        correctIndex = 2,
        explanationTr = "İlk cümlede güneş ışığı ve dalga hareketinin ('sunlight and wave action') atık plastiği mikroskobik parçalara ayırdığı belirtilir (C).",
      ),
      ReadingCheckQuestion(
        id = "b2_micro_q2",
        questionTypeTr = "Çıkarım",
        stem = "Why does the author emphasize binding international agreements?",
        options = listOf(
          "A) Because single-use packaging is already banned in every coastal nation",
          "B) Because marine plastic waste does not stay within a single country's borders",
          "C) Because individual countries lack the sunlight needed for biodegradation",
          "D) Because predators only consume prey near international shipping ports",
          "E) Because upstream packaging reductions have proven completely ineffective",
        ),
        correctIndex = 1,
        explanationTr = "Son cümlede deniz kirliliğinin ulusal sınırları zahmetsizce aşması ('crosses national boundaries effortlessly') uluslararası anlaşmaların gerekçesi olarak gösterilir (B).",
      ),
    ),
  ),
)

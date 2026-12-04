package com.example.data

import com.example.model.ReadingArticle
import com.example.model.ReadingCheckQuestion
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.model.ReadingSentence
import com.example.model.ReadingVocabItem
import com.example.model.SentenceChunk
import com.example.model.SentenceChunkRole

internal val B1_READING_ARTICLES: List<ReadingArticle> = listOf(
  ReadingArticle(
    id = "b1_sleep_memory",
    title = "How Sleep Consolidates Human Memory",
    subtitleTr = "Uykunun İnsan Belleğini Pekiştirme Süreci",
    level = ReadingLevel.B1,
    domain = ReadingDomain.HEALTH,
    estimatedMinutes = 4,
    ydsStrategyTipTr = "B1 metinlerde sebep-sonuç (because, therefore) ve zıtlık (however, although) bağlaçlarının hemen ardındaki cümleler genellikle ana fikir sorusunun cevabını verir.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "For many decades, scientists viewed sleep merely as a passive period during which the brain shuts down to rest.",
        turkishTranslation = "Onlarca yıl boyunca bilim insanları uykuyu yalnızca beynin dinlenmek için kapandığı edilgen bir dönem olarak gördüler.",
        grammarPattern = "Zaman Zarfı (For many decades) + Relative Clause (during which = in which)",
        chunks = listOf(
          SentenceChunk("For many decades", SentenceChunkRole.MODIFIER, "Süre bildiren zarf öbeği: 'Onlarca yıl boyunca'"),
          SentenceChunk("scientists", SentenceChunkRole.SUBJECT, "Ana cümlenin öznesi"),
          SentenceChunk("viewed sleep merely as a passive period", SentenceChunkRole.VERB, "'view X as Y' = X'i Y olarak görmek"),
          SentenceChunk("during which the brain shuts down to rest", SentenceChunkRole.CLAUSE, "'period' ismini niteleyen sıfat cümleciği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("merely", "adv.", "sadece, yalnızca", listOf("simply", "solely"), "YDS'de sınırlandırıcı zarf olarak sık sorulur."),
          ReadingVocabItem("passive", "adj.", "edilgen, pasif", listOf("inactive", "dormant"), "Aktif süreçlerle karşıtlık kurarken kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "However, modern brain imaging has revealed that the sleeping mind remains remarkably active throughout the night.",
        turkishTranslation = "Ancak modern beyin görüntüleme teknikleri, uyuyan zihnin gece boyunca şaşırtıcı derecede aktif kaldığını ortaya koymuştur.",
        grammarPattern = "Zıtlık Bağlacı (However) + Present Perfect (has revealed) + Noun Clause (that...)",
        chunks = listOf(
          SentenceChunk("However", SentenceChunkRole.CONNECTOR, "Önceki eski görüşe karşıtlık kuran bağlaç"),
          SentenceChunk("modern brain imaging", SentenceChunkRole.SUBJECT, "Özne öbeği"),
          SentenceChunk("has revealed", SentenceChunkRole.VERB, "Yakın dönem bilimsel bulgularda Present Perfect kullanımı"),
          SentenceChunk("that the sleeping mind remains remarkably active", SentenceChunkRole.CLAUSE, "Fiilin nesnesi olan 'that' isim cümleciği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("reveal", "v.", "ortaya çıkarmak, göstermek", listOf("uncover", "demonstrate"), "Araştırma sonuçlarını aktaran en yaygın YDS fiillerindendir."),
          ReadingVocabItem("remarkably", "adv.", "şaşırtıcı derecede, dikkate değer biçimde", listOf("notably", "strikingly"), "Sıfatların derecesini güçlendirir."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "During deep sleep, neural networks replay newly acquired information and gradually transfer it from short-term storage to long-term memory.",
        turkishTranslation = "Derin uyku sırasında sinir ağları yeni edinilen bilgileri yeniden oynatır ve bunları kademeli olarak kısa süreli depodan uzun süreli belleğe aktarır.",
        grammarPattern = "Paralel Fiil Yapısı (replay ... and transfer ...) + Past Participle Sıfat (newly acquired)",
        chunks = listOf(
          SentenceChunk("During deep sleep", SentenceChunkRole.MODIFIER, "Zaman edat öbeği"),
          SentenceChunk("neural networks", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("replay newly acquired information", SentenceChunkRole.VERB, "1. yüklem öbeği"),
          SentenceChunk("and gradually transfer it to long-term memory", SentenceChunkRole.VERB, "'and' ile bağlanan 2. yüklem öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("acquire", "v.", "edinmek, kazanmak", listOf("obtain", "gain"), "Bilgi/beceri kazanımı bağlamında çok sık geçer."),
          ReadingVocabItem("gradually", "adv.", "kademeli olarak, yavaş yavaş", listOf("steadily", "progressively"), "Süreç anlatan paragraflarda belirleyicidir."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Consequently, students who obtain adequate sleep after studying tend to recall complex concepts far more accurately than those who stay awake all night.",
        turkishTranslation = "Sonuç olarak, ders çalıştıktan sonra yeterli uyku alan öğrenciler karmaşık kavramları bütün gece uyanık kalanlara kıyasla çok daha doğru hatırlama eğilimindedir.",
        grammarPattern = "Sonuç Bağlacı (Consequently) + Relative Clause (who obtain...) + Karşılaştırma (far more accurately than those who...)",
        chunks = listOf(
          SentenceChunk("Consequently", SentenceChunkRole.CONNECTOR, "Sebep-sonuç bağlacı: 'Sonuç olarak'"),
          SentenceChunk("students who obtain adequate sleep after studying", SentenceChunkRole.SUBJECT, "Sıfat cümleciğiyle genişletilmiş özne"),
          SentenceChunk("tend to recall complex concepts", SentenceChunkRole.VERB, "'tend to + V1' = ... eğiliminde olmak"),
          SentenceChunk("far more accurately than those who stay awake", SentenceChunkRole.MODIFIER, "'those who' = ... yapan kimseler (students yerine geçer)"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("adequate", "adj.", "yeterli, elverişli", listOf("sufficient", "satisfactory"), "YDS kelime sorularında en çok test edilen sıfatlardandır."),
          ReadingVocabItem("recall", "v.", "hatırlamak, anımsamak", listOf("remember", "recollect"), "Bellek ve psikoloji metinlerinin temel fiilidir."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Therefore, prioritizing consistent sleep habits is essential not only for physical recovery but also for academic performance.",
        turkishTranslation = "Bu nedenle düzenli uyku alışkanlıklarına öncelik vermek yalnızca fiziksel toparlanma için değil, akademik performans için de vazgeçilmezdir.",
        grammarPattern = "Gerund Özne (prioritizing...) + Korelatif Bağlaç (not only ... but also ...)",
        chunks = listOf(
          SentenceChunk("Therefore", SentenceChunkRole.CONNECTOR, "Özetleyici sonuç bağlacı"),
          SentenceChunk("prioritizing consistent sleep habits", SentenceChunkRole.SUBJECT, "V-ing ile kurulan özne (tekil fiil alır: 'is')"),
          SentenceChunk("is essential", SentenceChunkRole.VERB, "Ana yüklem"),
          SentenceChunk("not only for physical recovery but also for academic performance", SentenceChunkRole.MODIFIER, "Paralel 'for + isim' yapılı eşli bağlaç"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("consistent", "adj.", "tutarlı, düzenli", listOf("steady", "regular"), "'consistent with' kalıbıyla da sık çıkar."),
          ReadingVocabItem("essential", "adj.", "temel, vazgeçilmez", listOf("vital", "crucial"), "Önem bildiren sıfat grubunun çekirdek üyesidir."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "b1_sleep_q1",
        questionTypeTr = "Ana Fikir",
        stem = "What is the main purpose of the passage?",
        options = listOf(
          "A) To prove that studying at night is impossible without caffeine",
          "B) To explain why active brain processes during sleep strengthen memory and learning",
          "C) To compare different types of brain imaging machines used in hospitals",
          "D) To argue that physical exercise is more important than sleep for students",
          "E) To show that short-term memory disappears completely during deep sleep",
        ),
        correctIndex = 1,
        explanationTr = "Parça, uykunun pasif bir dönem olmadığını; derin uykuda beynin bilgileri uzun süreli belleğe aktararak öğrenmeyi güçlendirdiğini açıklar (B).",
      ),
      ReadingCheckQuestion(
        id = "b1_sleep_q2",
        questionTypeTr = "Detay Sorusu",
        stem = "According to the passage, what happens during deep sleep?",
        options = listOf(
          "A) The brain completely stops all neural activity to save energy.",
          "B) Students forget complex concepts learned earlier in the day.",
          "C) Newly learned information is replayed and moved into long-term memory.",
          "D) Brain imaging devices cannot detect any electrical signals.",
          "E) Physical recovery slows down compared to staying awake.",
        ),
        correctIndex = 2,
        explanationTr = "3. cümlede derin uyku sırasında sinir ağlarının yeni bilgileri yeniden oynatıp uzun süreli belleğe aktardığı açıkça belirtilir (C).",
      ),
    ),
  ),

  ReadingArticle(
    id = "b1_urban_trees",
    title = "Cooling Cities with Urban Forests",
    subtitleTr = "Kent Ormanlarıyla Şehirleri Serinletmek",
    level = ReadingLevel.B1,
    domain = ReadingDomain.ENVIRONMENT,
    estimatedMinutes = 4,
    ydsStrategyTipTr = "Çevre metinlerinde 'because of / due to' gibi neden yapıları ile 'reduce / absorb / lower' gibi etki fiillerine dikkat edin; detaylı sorular bu fiillerin eş anlamlılarıyla sorulur.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Rapidly expanding cities often experience significantly higher temperatures than surrounding rural areas due to dense concrete surfaces.",
        turkishTranslation = "Hızla büyüyen şehirler, yoğun beton yüzeyler nedeniyle çevredeki kırsal alanlara kıyasla çoğunlukla belirgin biçimde daha yüksek sıcaklıklar yaşar.",
        grammarPattern = "Present Participle Sıfat (Rapidly expanding) + Edat Bağlacı (due to + noun phrase)",
        chunks = listOf(
          SentenceChunk("Rapidly expanding cities", SentenceChunkRole.SUBJECT, "'Hızla genişleyen şehirler' özne öbeği"),
          SentenceChunk("often experience significantly higher temperatures", SentenceChunkRole.VERB, "Ana yüklem ve karşılaştırmalı nesne"),
          SentenceChunk("than surrounding rural areas", SentenceChunkRole.MODIFIER, "Karşılaştırma grubu"),
          SentenceChunk("due to dense concrete surfaces", SentenceChunkRole.CONNECTOR, "'due to' + isim öbeği (cümle almaz)"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("expand", "v.", "genişlemek, büyümek", listOf("grow", "extend"), "Ekonomi ve kentleşme metinlerinde sık geçer."),
          ReadingVocabItem("significantly", "adv.", "önemli ölçüde, belirgin biçimde", listOf("considerably", "substantially"), "Karşılaştırma sıfatlarını (higher) pekiştirir."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "This phenomenon, widely known as the urban heat island effect, increases energy demand for air conditioning during summer months.",
        turkishTranslation = "Yaygın olarak kentsel ısı adası etkisi şeklinde bilinen bu olgu, yaz aylarında klima için enerji talebini artırır.",
        grammarPattern = "İki Virgül Arası Past Participle Kısaltması (widely known as... = which is widely known as...)",
        chunks = listOf(
          SentenceChunk("This phenomenon", SentenceChunkRole.SUBJECT, "Önceki cümleye gönderme yapan özne"),
          SentenceChunk("widely known as the urban heat island effect", SentenceChunkRole.CLAUSE, "Kısaltılmış sıfat cümleciği (ara söz)"),
          SentenceChunk("increases energy demand for air conditioning", SentenceChunkRole.VERB, "Ana fiil ve nesne"),
          SentenceChunk("during summer months", SentenceChunkRole.MODIFIER, "Zaman öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("phenomenon", "n.", "olgu, doğa olayı", listOf("occurrence", "event"), "Çoğulu 'phenomena'dır; YDS'de tekil-çoğul uyumunda dikkat ister."),
          ReadingVocabItem("demand", "n.", "talep, ihtiyaç", listOf("requirement", "need"), "'demand for' edatıyla birlikte kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "Planting native trees along streets and parks offers a practical solution because tree canopies provide shade and release moisture into the air.",
        turkishTranslation = "Caddeler ve parklar boyunca yerli ağaçlar dikmek pratik bir çözüm sunar; çünkü ağaç tepeleri gölge sağlar ve havaya nem salar.",
        grammarPattern = "Gerund Özne (Planting...) + Neden Cümlesi (because + S + V)",
        chunks = listOf(
          SentenceChunk("Planting native trees along streets and parks", SentenceChunkRole.SUBJECT, "Gerund özne öbeği"),
          SentenceChunk("offers a practical solution", SentenceChunkRole.VERB, "Ana yüklem"),
          SentenceChunk("because tree canopies provide shade and release moisture", SentenceChunkRole.CLAUSE, "Gerekçe bildiren yan cümle"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("native", "adj.", "yerli, o bölgeye özgü", listOf("indigenous", "local"), "'native to' edatıyla sık kullanılır."),
          ReadingVocabItem("release", "v.", "salmak, serbest bırakmak", listOf("emit", "discharge"), "Gaz, ısı veya nem salınımında kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "In addition to lowering local temperatures, urban greenery absorbs air pollutants and reduces stormwater runoff after heavy rainfall.",
        turkishTranslation = "Yerel sıcaklıkları düşürmenin yanı sıra kentsel yeşillik hava kirleticilerini emer ve şiddetli yağış sonrası yağmur suyu akışını azaltır.",
        grammarPattern = "Ekleme Edatı (In addition to + V-ing) + Paralel Fiiller (absorbs ... and reduces ...)",
        chunks = listOf(
          SentenceChunk("In addition to lowering local temperatures", SentenceChunkRole.CONNECTOR, "'In addition to' ardından isim veya V-ing alır"),
          SentenceChunk("urban greenery", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("absorbs air pollutants and reduces stormwater runoff", SentenceChunkRole.VERB, "İki ek faydayı sıralayan paralel yüklem"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("absorb", "v.", "emmek, soğurmak", listOf("soak up", "take in"), "Karbon, ısı ve kirletici metinlerinde çok yaygındır."),
          ReadingVocabItem("pollutant", "n.", "kirletici madde", listOf("contaminant", "toxin"), "'pollute' fiilinden türeyen akademik isimdir."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Although establishing green corridors requires initial municipal funding, their long-term health and economic benefits far outweigh the cost.",
        turkishTranslation = "Yeşil koridorlar oluşturmak başlangıçta belediye finansmanı gerektirse de bunların uzun vadeli sağlık ve ekonomik faydaları maliyete fazlasıyla ağır basar.",
        grammarPattern = "Zıtlık Yan Cümlesi (Although + S + V) + Ana Cümle (far outweigh)",
        chunks = listOf(
          SentenceChunk("Although establishing green corridors requires initial municipal funding", SentenceChunkRole.CLAUSE, "'Although' ile kurulan ödün/zıtlık yan cümlesi"),
          SentenceChunk("their long-term health and economic benefits", SentenceChunkRole.SUBJECT, "Ana cümle öznesi"),
          SentenceChunk("far outweigh the cost", SentenceChunkRole.VERB, "'outweigh' = ...dan daha ağır basmak / değerce üstün olmak"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("initial", "adj.", "başlangıçtaki, ilk", listOf("preliminary", "original"), "'initially' zarf haliyle de sık çıkar."),
          ReadingVocabItem("outweigh", "v.", "ağır basmak, üstün gelmek", listOf("exceed", "surpass"), "YDS paragraflarında 'benefits outweigh costs' kalıbı klasiktir."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "b1_urban_q1",
        questionTypeTr = "Neden-Sonuç",
        stem = "Why do cities tend to be warmer than nearby rural areas?",
        options = listOf(
          "A) Because rural areas receive far more rainfall every month",
          "B) Because dense concrete surfaces trap heat in expanding urban centers",
          "C) Because municipal budgets refuse to fund public transportation",
          "D) Because native trees absorb too much sunlight during winter",
          "E) Because air conditioning units are banned in suburban districts",
        ),
        correctIndex = 1,
        explanationTr = "İlk cümlede şehirlerin çevredeki kırsal alanlardan daha sıcak olmasının nedeni 'due to dense concrete surfaces' (yoğun beton yüzeyler) olarak verilmiştir (B).",
      ),
      ReadingCheckQuestion(
        id = "b1_urban_q2",
        questionTypeTr = "Yazarın Tutumu",
        stem = "What does the author imply about the financial cost of creating green corridors?",
        options = listOf(
          "A) It is too high for any city to justify in the long run.",
          "B) It only benefits private companies rather than local residents.",
          "C) It is worthwhile because long-term gains are much greater than initial expenses.",
          "D) It completely eliminates the need for municipal funding in parks.",
          "E) It is impossible to calculate accurately without satellite imagery.",
        ),
        correctIndex = 2,
        explanationTr = "Son cümlede 'their long-term health and economic benefits far outweigh the cost' ifadesi yatırımın karşılığını fazlasıyla verdiğini vurgular (C).",
      ),
    ),
  ),

  ReadingArticle(
    id = "b1_silk_road",
    title = "Beyond Silk: Ideas Along Ancient Trade Routes",
    subtitleTr = "İpeğin Ötesinde: Antik Ticaret Yollarında Fikir Alışverişi",
    level = ReadingLevel.B1,
    domain = ReadingDomain.HISTORY,
    estimatedMinutes = 4,
    ydsStrategyTipTr = "Tarih metinlerinde 'not merely ... but also ...' ve 'far more than' gibi kalıplar yaygın bir yanlış kanıyı düzeltir; YDS bu düzeltmeleri çıkarım sorusuna dönüştürür.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "The Silk Road was not a single paved highway, but rather a vast network of overland and maritime routes connecting East Asia with the Mediterranean.",
        turkishTranslation = "İpek Yolu tek bir taş döşeli anayol değil, Doğu Asya'yı Akdeniz'e bağlayan geniş bir kara ve deniz yolları ağıydı.",
        grammarPattern = "Düzeltici Zıtlık (not X, but rather Y) + Present Participle Kısaltma (connecting...)",
        chunks = listOf(
          SentenceChunk("The Silk Road", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("was not a single paved highway, but rather a vast network", SentenceChunkRole.VERB, "'not A, but rather B' = A değil, aksine B"),
          SentenceChunk("connecting East Asia with the Mediterranean", SentenceChunkRole.CLAUSE, "'routes' ismini niteleyen etkin kısaltma"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("vast", "adj.", "çok geniş, engin", listOf("immense", "extensive"), "Coğrafi ve tarihsel ölçek bildirir."),
          ReadingVocabItem("maritime", "adj.", "denizcilikle ilgili, deniz yolu", listOf("naval", "seafaring"), "Kara (overland) ile karşıtlık kurar."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "While luxury goods such as silk, spices, and glassware generated immense wealth, merchants also carried paper-making techniques and astronomical knowledge.",
        turkishTranslation = "İpek, baharat ve cam eşya gibi lüks mallar muazzam bir zenginlik yaratırken, tüccarlar aynı zamanda kağıt yapım tekniklerini ve astronomi bilgisini de taşıdılar.",
        grammarPattern = "Zıtlık/Eşzamanlılık Bağlacı (While) + Örnekleme (such as)",
        chunks = listOf(
          SentenceChunk("While luxury goods such as silk, spices, and glassware generated immense wealth", SentenceChunkRole.CLAUSE, "'While' yan cümlesi"),
          SentenceChunk("merchants", SentenceChunkRole.SUBJECT, "Ana cümle öznesi"),
          SentenceChunk("also carried paper-making techniques and astronomical knowledge", SentenceChunkRole.VERB, "Ana yüklem ve nesne"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("generate", "v.", "üretmek, meydana getirmek", listOf("produce", "create"), "Gelir, enerji veya fikir üretimi için kullanılır."),
          ReadingVocabItem("immense", "adj.", "muazzam, devasa", listOf("enormous", "huge"), "Büyüklük ve miktar vurgular."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "Caravanserais built along desert crossings served as safe shelters where travelers from diverse cultures exchanged both stories and languages.",
        turkishTranslation = "Çöl geçişleri boyunca inşa edilen kervansaraylar, farklı kültürlerden gezginlerin hem hikâyelerini hem de dillerini paylaştığı güvenli barınaklar olarak hizmet verdi.",
        grammarPattern = "Past Participle Kısaltma (built along...) + Yer Sıfat Cümleciği (where...)",
        chunks = listOf(
          SentenceChunk("Caravanserais built along desert crossings", SentenceChunkRole.SUBJECT, "'which were built' kısaltmalı özne"),
          SentenceChunk("served as safe shelters", SentenceChunkRole.VERB, "'serve as' = ... olarak işlev görmek"),
          SentenceChunk("where travelers from diverse cultures exchanged both stories and languages", SentenceChunkRole.CLAUSE, "'shelters' ismini yer yönünden niteleyen yan cümle"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("diverse", "adj.", "çeşitli, farklı", listOf("varied", "distinct"), "'cultural diversity' kavramının temel sıfatıdır."),
          ReadingVocabItem("shelter", "n.", "barınak, sığınak", listOf("refuge", "haven"), "Koruma ve barınma anlamı taşır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "As a result, artistic styles and medical practices gradually blended across continents, leaving lasting traces in architecture and literature.",
        turkishTranslation = "Sonuç olarak, sanatsal üsluplar ve tıbbi uygulamalar kıtalar boyunca kademeli olarak harmanlandı ve mimari ile edebiyatta kalıcı izler bıraktı.",
        grammarPattern = "Sonuç Bağlacı (As a result) + Sonuç Bildiren V-ing Kısaltması (, leaving...)",
        chunks = listOf(
          SentenceChunk("As a result", SentenceChunkRole.CONNECTOR, "Sonuç geçiş ifadesi"),
          SentenceChunk("artistic styles and medical practices", SentenceChunkRole.SUBJECT, "Bileşik özne"),
          SentenceChunk("gradually blended across continents", SentenceChunkRole.VERB, "Ana fiil"),
          SentenceChunk("leaving lasting traces in architecture and literature", SentenceChunkRole.CLAUSE, "Önceki eylemin sonucunu ekleyen participle yapısı"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("blend", "v.", "harmanlamak, kaynaşmak", listOf("merge", "combine"), "Kültür ve tarz etkileşimlerinde sık geçer."),
          ReadingVocabItem("lasting", "adj.", "kalıcı, uzun ömürlü", listOf("enduring", "permanent"), "Tarihsel etki sorularında anahtar sıfattır."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "b1_silk_q1",
        questionTypeTr = "Çıkarım",
        stem = "It can be understood from the passage that the Silk Road ----.",
        options = listOf(
          "A) consisted exclusively of a single stone road constructed by Roman engineers",
          "B) facilitated cultural and scientific exchange in addition to commercial trade",
          "C) prevented travelers from different regions from communicating with one another",
          "D) was used strictly for transporting spices across the Mediterranean Sea",
          "E) left very little influence on literature outside East Asia",
        ),
        correctIndex = 1,
        explanationTr = "Parça İpek Yolu'nun yalnızca ticaret değil; kağıt yapımı, astronomi, sanat, tıp ve dil alışverişini de sağladığını vurgular (B).",
      ),
      ReadingCheckQuestion(
        id = "b1_silk_q2",
        questionTypeTr = "Detay Sorusu",
        stem = "What role did caravanserais play along desert crossings?",
        options = listOf(
          "A) They acted as military fortresses that taxed maritime ships.",
          "B) They functioned as protected resting places that encouraged cultural interaction.",
          "C) They were factories dedicated solely to producing silk fabrics.",
          "D) They blocked merchants from sharing medical knowledge across borders.",
          "E) They served as ancient observatories built only in the Mediterranean.",
        ),
        correctIndex = 1,
        explanationTr = "3. cümlede kervansarayların farklı kültürlerden yolcuların hikâye ve dil paylaştığı güvenli barınaklar ('safe shelters') olduğu belirtilir (B).",
      ),
    ),
  ),
)

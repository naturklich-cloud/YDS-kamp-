package com.example.data

import com.example.model.ReadingArticle
import com.example.model.ReadingCheckQuestion
import com.example.model.ReadingDomain
import com.example.model.ReadingLevel
import com.example.model.ReadingSentence
import com.example.model.ReadingVocabItem
import com.example.model.SentenceChunk
import com.example.model.SentenceChunkRole

internal val C1_READING_ARTICLES: List<ReadingArticle> = listOf(
  ReadingArticle(
    id = "c1_antibiotic_resistance",
    title = "The Escalating Threat of Antimicrobial Resistance",
    subtitleTr = "Antimikrobiyal Direncin Tırmanan Küresel Tehdidi",
    level = ReadingLevel.C1,
    domain = ReadingDomain.HEALTH,
    estimatedMinutes = 6,
    ydsStrategyTipTr = "C1 metinlerde devrik yapılar (Not only has..., Rarely do...) ve uzun isimleştirmeler (nominalization) cümlenin ana fiilini gizler. Önce ana özne ile ana fiili bulup yan cümleleri paranteze alın.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Widely regarded as one of the greatest triumphs of twentieth-century medicine, antibiotics transformed once-fatal bacterial infections into routinely treatable conditions.",
        turkishTranslation = "Yirminci yüzyıl tıbbının en büyük zaferlerinden biri olarak yaygın biçimde kabul edilen antibiyotikler, bir zamanlar ölümcül olan bakteriyel enfeksiyonları olağan şekilde tedavi edilebilir durumlara dönüştürdü.",
        grammarPattern = "Cümle Başı Past Participle Kısaltma (Widely regarded as...) + 'transform A into B'",
        chunks = listOf(
          SentenceChunk("Widely regarded as one of the greatest triumphs of twentieth-century medicine", SentenceChunkRole.CLAUSE, "'Antibiotics' öznesini niteleyen başlangıç kısaltması"),
          SentenceChunk("antibiotics", SentenceChunkRole.SUBJECT, "Ana özne"),
          SentenceChunk("transformed once-fatal bacterial infections into routinely treatable conditions", SentenceChunkRole.VERB, "'transform A into B' = A'yı B'ye dönüştürmek"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("triumph", "n.", "büyük zafer, üstün başarı", listOf("achievement", "breakthrough"), "Bilim tarihi anlatılarında sık geçer."),
          ReadingVocabItem("fatal", "adj.", "ölümcül", listOf("lethal", "deadly"), "Tıp metinlerinde 'lethal' ile eş anlamlı kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "Yet the indiscriminate overuse of these drugs in both healthcare and intensive livestock farming has accelerated the evolution of multidrug-resistant pathogens.",
        turkishTranslation = "Ne var ki bu ilaçların hem sağlık hizmetlerinde hem de yoğun hayvancılıkta ayrım gözetmeksizin aşırı kullanımı, çoklu ilaca dirençli patojenlerin evrimini hızlandırmıştır.",
        grammarPattern = "Zıtlık Bağlacı (Yet) + Korelatif Yapı (both ... and ...) + Present Perfect (has accelerated)",
        chunks = listOf(
          SentenceChunk("Yet", SentenceChunkRole.CONNECTOR, "Cümle başında 'Ancak / Ne var ki' anlamı verir"),
          SentenceChunk("the indiscriminate overuse of these drugs in both healthcare and intensive livestock farming", SentenceChunkRole.SUBJECT, "Uzun isim öbeği öznesi (çekirdek isim: 'overuse')"),
          SentenceChunk("has accelerated the evolution of multidrug-resistant pathogens", SentenceChunkRole.VERB, "Tekil özneyle uyumlu yüklem"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("indiscriminate", "adj.", "ayrım gözetmeyen, gelişigüzel", listOf("unselective", "reckless"), "C1 seviyesinde çok değerli akademik sıfattır."),
          ReadingVocabItem("accelerate", "v.", "hızlandırmak, ivmelendirmek", listOf("hasten", "expedite"), "Süreç ve değişim fiillerinin başında gelir."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "Compounding the crisis is the stark economic reality that pharmaceutical companies have little financial incentive to develop novel antibiotics meant to be prescribed sparingly.",
        turkishTranslation = "Krizi daha da ağırlaştıran şey, ilaç şirketlerinin tasarruflu reçete edilmesi gereken yeni antibiyotikler geliştirmek için çok az mali teşvike sahip olması şeklindeki çarpıcı ekonomik gerçektir.",
        grammarPattern = "Participle Devrik Yapı (Compounding the crisis is [Subject]) + Appositive 'that' Cümlesi",
        chunks = listOf(
          SentenceChunk("Compounding the crisis is", SentenceChunkRole.VERB, "Devrik yapı: 'The stark economic reality is compounding the crisis'"),
          SentenceChunk("the stark economic reality", SentenceChunkRole.SUBJECT, "Gerçek özne (fiilden sonra gelir)"),
          SentenceChunk("that pharmaceutical companies have little financial incentive to develop novel antibiotics", SentenceChunkRole.CLAUSE, "'reality' ismini açan noun clause"),
          SentenceChunk("meant to be prescribed sparingly", SentenceChunkRole.CLAUSE, "'which are meant to be...' kısaltması"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("compound", "v.", "ağırlaştırmak, daha da kötüleştirmek", listOf("exacerbate", "worsen"), "Fiil anlamı ('kötüleştirmek') YDS'de sıkça tuzak olur."),
          ReadingVocabItem("incentive", "n.", "teşvik, güdüleyici etken", listOf("motivation", "stimulus"), "Ekonomi ve politika metinlerinde temel isimdir."),
          ReadingVocabItem("sparingly", "adv.", "tasarruflu biçimde, azar azar", listOf("economically", "cautiously"), "Kısıtlı kullanım anlamı taşır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Should effective antimicrobials continue to lose potency, routine surgical procedures and cancer chemotherapy could once again carry unacceptable risks of fatal infection.",
        turkishTranslation = "Etkili antimikrobiyaller güçlerini yitirmeye devam edecek olursa, rutin cerrahi işlemler ve kanser kemoterapisi bir kez daha kabul edilemez ölümcül enfeksiyon riskleri taşıyabilir.",
        grammarPattern = "If-Clause Devrik Yapı (Should + S + V1 = If ... should continue) + Olasılık (could carry)",
        chunks = listOf(
          SentenceChunk("Should effective antimicrobials continue to lose potency", SentenceChunkRole.CLAUSE, "'If effective antimicrobials should continue...' devrik koşul cümlesi"),
          SentenceChunk("routine surgical procedures and cancer chemotherapy", SentenceChunkRole.SUBJECT, "Ana cümle öznesi"),
          SentenceChunk("could once again carry unacceptable risks of fatal infection", SentenceChunkRole.VERB, "Sonuç yüklemi"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("potency", "n.", "etkililik, güç", listOf("efficacy", "strength"), "İlaç ve kimyasal etki bağlamında kullanılır."),
          ReadingVocabItem("unacceptable", "adj.", "kabul edilemez", listOf("intolerable", "untenable"), "Risk değerlendirme cümlelerinde sık görülür."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Averting such a post-antibiotic era will therefore demand coordinated public funding models that decouple research profitability from sales volume.",
        turkishTranslation = "Dolayısıyla böyle bir antibiyotik sonrası dönemi önlemek, araştırma kârlılığını satış hacminden ayıran eşgüdümlü kamu finansmanı modellerini gerektirecektir.",
        grammarPattern = "Gerund Özne (Averting...) + Gelecek Zorunluluk (will demand) + Relative Clause (that decouple...)",
        chunks = listOf(
          SentenceChunk("Averting such a post-antibiotic era", SentenceChunkRole.SUBJECT, "V-ing ile kurulan ana özne"),
          SentenceChunk("will therefore demand coordinated public funding models", SentenceChunkRole.VERB, "Ana yüklem"),
          SentenceChunk("that decouple research profitability from sales volume", SentenceChunkRole.CLAUSE, "'decouple A from B' = A'yı B'den ayırmak"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("avert", "v.", "önlemek, savuşturmak", listOf("prevent", "ward off"), "Kriz veya felaketi engelleme bağlamında C1 favorisidir."),
          ReadingVocabItem("decouple", "v.", "birbirinden ayırmak, bağını koparmak", listOf("separate", "detach"), "Ekonomi ve politika analizlerinde sık kullanılır."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "c1_amr_q1",
        questionTypeTr = "Neden-Sonuç",
        stem = "Why are pharmaceutical firms reluctant to invest heavily in new antibiotics?",
        options = listOf(
          "A) Because bacterial infections are no longer considered medically serious",
          "B) Because new antibiotics must be used sparingly, limiting sales-based profits",
          "C) Because public funding models already cover all laboratory expenses",
          "D) Because livestock farmers refuse to purchase any new veterinary medicines",
          "E) Because surgical procedures no longer require infection prevention",
        ),
        correctIndex = 1,
        explanationTr = "3. cümlede tasarruflu reçete edilmesi gereken ('prescribed sparingly') yeni antibiyotiklerin ilaç şirketlerine yeterli mali teşvik sunmadığı açıklanır (B).",
      ),
      ReadingCheckQuestion(
        id = "c1_amr_q2",
        questionTypeTr = "Çıkarım",
        stem = "What does the author suggest would happen if antimicrobial drugs keep losing effectiveness?",
        options = listOf(
          "A) Only intensive livestock farming would be affected economically.",
          "B) Standard medical treatments like surgery and chemotherapy could become dangerously risky.",
          "C) Pharmaceutical companies would automatically lower drug prices worldwide.",
          "D) Multidrug-resistant pathogens would stop evolving due to lack of exposure.",
          "E) Twentieth-century antibiotics would regain their original potency.",
        ),
        correctIndex = 1,
        explanationTr = "4. cümledeki devrik koşul cümlesi ('Should effective antimicrobials continue to lose potency'), rutin ameliyat ve kemoterapinin yeniden ölümcül enfeksiyon riski taşıyabileceğini belirtir (B).",
      ),
    ),
  ),

  ReadingArticle(
    id = "c1_behavioral_econ",
    title = "Nudge Theory and the Architecture of Choice",
    subtitleTr = "Dürtme Kuramı ve Seçim Mimarisi",
    level = ReadingLevel.C1,
    domain = ReadingDomain.ECONOMICS,
    estimatedMinutes = 6,
    ydsStrategyTipTr = "Ekonomi ve sosyal politika metinlerinde yazarlar bir kuramı hem savunur hem de etik eleştirilerini aktarır. 'Critics, however, contend that...' gibi karşıt görüş geçişlerini mutlaka ayırın.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Classical economic models long assumed that individuals consistently make rational choices aimed at maximizing personal utility.",
        turkishTranslation = "Klasik ekonomi modelleri, bireylerin kişisel faydayı en üst düzeye çıkarmayı amaçlayan rasyonel seçimleri tutarlı biçimde yaptığını uzun süre varsaymıştır.",
        grammarPattern = "Noun Clause (assumed that...) + Past Participle Kısaltma (aimed at + V-ing)",
        chunks = listOf(
          SentenceChunk("Classical economic models", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("long assumed", SentenceChunkRole.VERB, "Geçmiş yaygın varsayım ('long' = uzun süre)"),
          SentenceChunk("that individuals consistently make rational choices", SentenceChunkRole.CLAUSE, "Nesne isim cümleciği"),
          SentenceChunk("aimed at maximizing personal utility", SentenceChunkRole.CLAUSE, "'choices' ismini niteleyen edilgen kısaltma"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("assume", "v.", "varsaymak", listOf("presume", "suppose"), "Kuramsal başlangıç cümlelerinin en yaygın fiilidir."),
          ReadingVocabItem("utility", "n.", "fayda, yararlılık", listOf("usefulness", "benefit"), "Ekonomi literatüründe teknik terimdir."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "Behavioral economists, however, demonstrated that subtle alterations in how options are presented—known as choice architecture—can profoundly steer public behavior without restricting freedom.",
        turkishTranslation = "Buna karşın davranışsal iktisatçılar, seçeneklerin sunulma biçimindeki ince değişikliklerin—seçim mimarisi olarak bilinen yaklaşımın—özgürlüğü kısıtlamaksızın kamusal davranışı derinden yönlendirebileceğini göstermiştir.",
        grammarPattern = "Ara Zıtlık (, however,) + İki Tire Arası Açıklama (—known as...—) + 'without + V-ing'",
        chunks = listOf(
          SentenceChunk("Behavioral economists, however, demonstrated", SentenceChunkRole.VERB, "Özne + zıtlık geçişi + ana fiil"),
          SentenceChunk("that subtle alterations in how options are presented", SentenceChunkRole.SUBJECT, "Yan cümlenin öznesi ('alterations')"),
          SentenceChunk("known as choice architecture", SentenceChunkRole.CLAUSE, "Kavram tanımı yapan ara öbek"),
          SentenceChunk("can profoundly steer public behavior without restricting freedom", SentenceChunkRole.VERB, "Yan cümle yüklemi ve tarz öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("alteration", "n.", "değişiklik, tadilat", listOf("modification", "adjustment"), "'alter' fiilinin isim biçimidir."),
          ReadingVocabItem("profoundly", "adv.", "derinden, köklü biçimde", listOf("deeply", "significantly"), "Güçlü etki bildiren C1 zarfıdır."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "Automatically enrolling employees in retirement savings plans while allowing them to opt out at any time, for instance, has dramatically boosted participation rates across several nations.",
        turkishTranslation = "Örneğin, çalışanları istedikleri zaman ayrılmalarına olanak tanıyarak emeklilik tasarruf planlarına otomatik olarak kaydetmek, birçok ülkede katılım oranlarını çarpıcı biçimde artırmıştır.",
        grammarPattern = "Uzun Gerund Özne (Automatically enrolling ... while allowing ...) + Ara Örnekleme (, for instance,)",
        chunks = listOf(
          SentenceChunk("Automatically enrolling employees in retirement savings plans", SentenceChunkRole.SUBJECT, "Gerund öznenin ana kısmı"),
          SentenceChunk("while allowing them to opt out at any time", SentenceChunkRole.CLAUSE, "Koşul/esneklik ekleyen kısaltma"),
          SentenceChunk("for instance", SentenceChunkRole.CONNECTOR, "Örnek geçişi"),
          SentenceChunk("has dramatically boosted participation rates across several nations", SentenceChunkRole.VERB, "Tekil gerund özneyle uyumlu fiil ('has boosted')"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("opt out", "phr. v.", "ayrılmayı seçmek, sistemden çıkmak", listOf("withdraw", "decline"), "Varsayılan (default) politika metinlerinde temel phrasal verb'dür."),
          ReadingVocabItem("boost", "v.", "artırmak, yükseltmek", listOf("increase", "elevate"), "Oran ve performans artışlarında sık kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Critics, nonetheless, contend that poorly designed nudges risk becoming paternalistic manipulation if policymakers prioritize institutional convenience over transparent citizen consent.",
        turkishTranslation = "Bununla birlikte eleştirmenler, politika yapıcıların şeffaf yurttaş rızası yerine kurumsal kolaylığa öncelik vermesi halinde kötü tasarlanmış dürtmelerin himayeci bir manipülasyona dönüşme riski taşıdığını ileri sürmektedir.",
        grammarPattern = "Zıtlık Zarfı (, nonetheless,) + 'risk + V-ing' + Koşul Cümlesi (if...)",
        chunks = listOf(
          SentenceChunk("Critics, nonetheless, contend", SentenceChunkRole.VERB, "'contend that' = ... olduğunu ileri sürmek"),
          SentenceChunk("that poorly designed nudges risk becoming paternalistic manipulation", SentenceChunkRole.CLAUSE, "'risk' fiili ardından V-ing alır"),
          SentenceChunk("if policymakers prioritize institutional convenience over transparent citizen consent", SentenceChunkRole.CLAUSE, "Şart cümleciği ('prioritize A over B')"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("contend", "v.", "ileri sürmek, savunmak", listOf("argue", "assert"), "Akademik karşıt görüş cümlelerinin favori fiilidir."),
          ReadingVocabItem("consent", "n.", "rıza, onay", listOf("approval", "permission"), "Etik ve hukuk metinlerinde çok sık çıkar."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Consequently, scholars advocate combining light-touch behavioral interventions with rigorous democratic oversight rather than treating nudges as a substitute for structural reform.",
        turkishTranslation = "Sonuç olarak akademisyenler, dürtmeleri yapısal reformun yerine koymak yerine, hafif dokunuşlu davranışsal müdahaleleri sıkı demokratik denetimle birleştirmeyi savunmaktadır.",
        grammarPattern = "'advocate + V-ing' + 'combine A with B' + 'rather than + V-ing'",
        chunks = listOf(
          SentenceChunk("Consequently", SentenceChunkRole.CONNECTOR, "Sonuç bağlacı"),
          SentenceChunk("scholars advocate combining light-touch behavioral interventions with rigorous democratic oversight", SentenceChunkRole.VERB, "'advocate' ardından gerund (V-ing) alır"),
          SentenceChunk("rather than treating nudges as a substitute for structural reform", SentenceChunkRole.CONNECTOR, "'substitute for' = ...nın yerine geçen şey"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("advocate", "v.", "savunmak, desteklemek", listOf("support", "champion"), "Hem fiil hem isim ('savunucu') olarak YDS'de sık geçer."),
          ReadingVocabItem("rigorous", "adj.", "titiz, sıkı, tavizsiz", listOf("strict", "thorough"), "Denetim ve bilimsel yöntem bağlamında kullanılır."),
          ReadingVocabItem("substitute", "n.", "yerine geçen şey, ikame", listOf("replacement", "alternative"), "'substitute for' edatıyla eşleşir."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "c1_nudge_q1",
        questionTypeTr = "Detay Sorusu",
        stem = "According to the passage, how does automatic retirement enrollment illustrate nudge theory?",
        options = listOf(
          "A) It forces employees to save money by removing their right to withdraw.",
          "B) It increases participation by changing the default option while preserving freedom of choice.",
          "C) It proves that classical economic models accurately predict every savings decision.",
          "D) It reduces institutional convenience for employers in multiple countries.",
          "E) It eliminates the need for any democratic oversight in financial regulations.",
        ),
        correctIndex = 1,
        explanationTr = "2. ve 3. cümlelerde çalışanların istedikleri zaman çıkabilme özgürlüğünü ('opt out at any time') koruyarak otomatik kayıtla katılımın artırıldığı vurgulanır (B).",
      ),
      ReadingCheckQuestion(
        id = "c1_nudge_q2",
        questionTypeTr = "Yazarın/Akademisyenlerin Görüşü",
        stem = "What position do scholars take in the final sentence of the passage?",
        options = listOf(
          "A) Behavioral nudges should completely replace long-term structural reforms.",
          "B) Nudges are always manipulative and should be prohibited by policymakers.",
          "C) Behavioral interventions work best alongside strict democratic accountability and structural reforms.",
          "D) Citizen consent is unnecessary when institutional convenience is achieved.",
          "E) Only classical economists should design public choice architecture.",
        ),
        correctIndex = 2,
        explanationTr = "Son cümlede dürtmelerin yapısal reformun yerine geçmek yerine sıkı demokratik denetimle birlikte kullanılması savunulur (C).",
      ),
    ),
  ),

  ReadingArticle(
    id = "c1_deep_sea_vents",
    title = "Life Without Sunlight: Hydrothermal Vent Ecosystems",
    subtitleTr = "Güneş Işığı Olmadan Yaşam: Hidrotermal Baca Ekosistemleri",
    level = ReadingLevel.C1,
    domain = ReadingDomain.TECH,
    estimatedMinutes = 6,
    ydsStrategyTipTr = "C1 bilim metinlerinde 'Not until... did...' gibi devrik zaman yapıları ve 'shed light on / overturn' gibi keşif fiilleri, eski bilimsel kabulün yıkıldığını gösterir.",
    sentences = listOf(
      ReadingSentence(
        index = 0,
        english = "Not until deep-sea submersibles explored the Galápagos Rift in 1977 did biologists realize that complex ecosystems could thrive entirely independently of solar energy.",
        turkishTranslation = "Biyologlar, karmaşık ekosistemlerin güneş enerjisinden tamamen bağımsız biçimde gelişebileceğini ancak 1977'de derin deniz denizaltıları Galápagos Çatlağı'nı keşfettikten sonra fark ettiler.",
        grammarPattern = "Olumsuz Zaman Devrik Yapısı (Not until + clause + did + S + V1)",
        chunks = listOf(
          SentenceChunk("Not until deep-sea submersibles explored the Galápagos Rift in 1977", SentenceChunkRole.CLAUSE, "Cümle başında 'Not until' kullanımı ana cümleyi devrik yapar"),
          SentenceChunk("did biologists realize", SentenceChunkRole.VERB, "Devrik ana yüklem ('biologists did realize')"),
          SentenceChunk("that complex ecosystems could thrive entirely independently of solar energy", SentenceChunkRole.CLAUSE, "Keşfedilen bulguyu veren noun clause"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("thrive", "v.", "serpilmek, gelişmek, gürbüz biçimde yaşamak", listOf("flourish", "prosper"), "Ekoloji ve ekonomi metinlerinin gözde fiilidir."),
          ReadingVocabItem("entirely", "adv.", "tamamen, bütünüyle", listOf("completely", "wholly"), "Kesinlik bildiren zarftır."),
        ),
      ),
      ReadingSentence(
        index = 1,
        english = "Clustered around superheated hydrothermal vents on the ocean floor, specialized bacteria harness chemical energy from hydrogen sulfide through a process called chemosynthesis.",
        turkishTranslation = "Okyanus tabanındaki aşırı ısınmış hidrotermal bacaların etrafında kümelenen özelleşmiş bakteriler, kemosentez adı verilen bir süreçle hidrojen sülfürden kimyasal enerji elde eder.",
        grammarPattern = "Past Participle Başlangıç (Clustered around...) + 'harness A from B' + Kısaltma (called...)",
        chunks = listOf(
          SentenceChunk("Clustered around superheated hydrothermal vents on the ocean floor", SentenceChunkRole.CLAUSE, "Özne konumunu anlatan edilgen participle öbeği"),
          SentenceChunk("specialized bacteria", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("harness chemical energy from hydrogen sulfide", SentenceChunkRole.VERB, "'harness' = enerjiyi kontrol altına alıp kullanmak"),
          SentenceChunk("through a process called chemosynthesis", SentenceChunkRole.MODIFIER, "Yöntem bildiren edat öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("harness", "v.", "dizginleyip yararlanmak, enerji elde etmek", listOf("utilize", "exploit"), "Güneş/rüzgar/kimyasal enerji metinlerinde klasik YDS fiilidir."),
          ReadingVocabItem("cluster", "v.", "kümelenmek, bir arada toplanmak", listOf("gather", "congregate"), "Coğrafi veya biyolojik dağılımlarda kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 2,
        english = "These microbes form the foundation of an astonishing food web supporting giant tube worms, blind shrimp, and clams adapted to crushing pressures.",
        turkishTranslation = "Bu mikroplar; ezici basınçlara uyum sağlamış dev tüp kurtlarını, kör karidesleri ve istiridyeleri destekleyen şaşırtıcı bir besin ağının temelini oluşturur.",
        grammarPattern = "Present Participle (supporting...) + Past Participle (adapted to...)",
        chunks = listOf(
          SentenceChunk("These microbes", SentenceChunkRole.SUBJECT, "Özne"),
          SentenceChunk("form the foundation of an astonishing food web", SentenceChunkRole.VERB, "Ana yüklem"),
          SentenceChunk("supporting giant tube worms, blind shrimp, and clams", SentenceChunkRole.CLAUSE, "'food web' ismini niteleyen etkin kısaltma"),
          SentenceChunk("adapted to crushing pressures", SentenceChunkRole.CLAUSE, "Canlıları niteleyen edilgen kısaltma ('adapt to')"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("astonishing", "adj.", "şaşırtıcı, hayret verici", listOf("remarkable", "astounding"), "Bilimsel keşif vurgusu yapar."),
          ReadingVocabItem("adapt to", "v. phr.", "...ya uyum sağlamak", listOf("adjust to", "acclimatize to"), "'to' edatıyla sabit kullanılır."),
        ),
      ),
      ReadingSentence(
        index = 3,
        english = "Beyond overturning textbook assumptions about terrestrial biology, hydrothermal vent ecosystems have profoundly reshaped astrobiology by broadening the criteria for habitable worlds.",
        turkishTranslation = "Karasal biyolojiye dair ders kitabı varsayımlarını altüst etmenin ötesinde, hidrotermal baca ekosistemleri yaşanabilir dünyalar için ölçütleri genişleterek astrobiyolojiyi de köklü biçimde yeniden şekillendirmiştir.",
        grammarPattern = "Kapsam Genişletici Edat (Beyond + V-ing) + Yöntem (by + V-ing)",
        chunks = listOf(
          SentenceChunk("Beyond overturning textbook assumptions about terrestrial biology", SentenceChunkRole.CONNECTOR, "'Beyond + V-ing' = ... yapmanın ötesinde"),
          SentenceChunk("hydrothermal vent ecosystems", SentenceChunkRole.SUBJECT, "Ana özne"),
          SentenceChunk("have profoundly reshaped astrobiology", SentenceChunkRole.VERB, "Ana yüklem"),
          SentenceChunk("by broadening the criteria for habitable worlds", SentenceChunkRole.MODIFIER, "Nasıl gerçekleştiğini gösteren 'by + V-ing' öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("overturn", "v.", "altüst etmek, geçersiz kılmak", listOf("upend", "refute"), "Eski kuramların çürütülmesini anlatır."),
          ReadingVocabItem("habitable", "adj.", "yaşanabilir, yaşama elverişli", listOf("livable", "inhabitable"), "Uzay ve gezegen araştırmaları metinlerinde sık geçer."),
        ),
      ),
      ReadingSentence(
        index = 4,
        english = "Consequently, planetary scientists now regard ice-covered moons such as Europa and Enceladus, which harbor subsurface oceans, as prime candidates in the search for extraterrestrial life.",
        turkishTranslation = "Sonuç olarak gezegen bilimcileri, yüzey altı okyanuslar barındıran Europa ve Enceladus gibi buzla kaplı uyduları artık dünya dışı yaşam arayışında başlıca adaylar olarak görmektedir.",
        grammarPattern = "'regard A as B' + Non-defining Relative Clause (, which harbor...)",
        chunks = listOf(
          SentenceChunk("Consequently", SentenceChunkRole.CONNECTOR, "Sonuç geçiş zarfı"),
          SentenceChunk("planetary scientists now regard ice-covered moons such as Europa and Enceladus", SentenceChunkRole.VERB, "'regard A as B' = A'yı B olarak görmek"),
          SentenceChunk("which harbor subsurface oceans", SentenceChunkRole.CLAUSE, "Ek bilgi veren virgüllü sıfat cümleciği"),
          SentenceChunk("as prime candidates in the search for extraterrestrial life", SentenceChunkRole.MODIFIER, "'as + isim' tamamlayıcı öbeği"),
        ),
        keyTerms = listOf(
          ReadingVocabItem("harbor", "v.", "barındırmak, içinde tutmak", listOf("contain", "host"), "Fiil olarak 'barındırmak' anlamı YDS'de sık sorulur."),
          ReadingVocabItem("prime", "adj.", "başlıca, en önde gelen", listOf("chief", "leading"), "'prime candidate/example' kalıplarıyla geçer."),
        ),
      ),
    ),
    comprehensionQuestions = listOf(
      ReadingCheckQuestion(
        id = "c1_vents_q1",
        questionTypeTr = "Ana Bulgu",
        stem = "Why was the 1977 exploration of the Galápagos Rift historically significant for biology?",
        options = listOf(
          "A) It proved that sunlight reaches the deepest parts of the Pacific Ocean.",
          "B) It revealed that complex life can exist without relying on solar energy.",
          "C) It demonstrated that clams and shrimp can perform photosynthesis directly.",
          "D) It confirmed that hydrothermal vents contain no chemical energy sources.",
          "E) It showed that crushing ocean pressures destroy all bacterial populations.",
        ),
        correctIndex = 1,
        explanationTr = "İlk cümlede 1977 keşfiyle biyologların karmaşık ekosistemlerin güneş enerjisinden tamamen bağımsız gelişebileceğini fark ettiği belirtilir (B).",
      ),
      ReadingCheckQuestion(
        id = "c1_vents_q2",
        questionTypeTr = "Çıkarım",
        stem = "Why are moons like Europa and Enceladus now considered promising places to look for life?",
        options = listOf(
          "A) Because their thick ice crusts receive stronger sunlight than Earth",
          "B) Because hydrothermal vent discoveries showed life can thrive in dark underwater environments",
          "C) Because giant tube worms were already detected beneath Europa's surface",
          "D) Because textbook terrestrial biology prohibits subsurface oceans on icy moons",
          "E) Because submersibles have already landed on Enceladus to study shrimp",
        ),
        correctIndex = 1,
        explanationTr = "4. ve 5. cümlelerde hidrotermal baca keşiflerinin yaşanabilirlik ölçütlerini genişlettiği ve bu yüzden yüzey altı okyanuslara sahip buzlu uyduların başlıca aday görüldüğü anlatılır (B).",
      ),
    ),
  ),
)

package com.example.data

import com.example.model.StudyMainTopic
import com.example.model.StudySubTopic
import com.example.model.TopicAccentTone
import com.example.model.TopicWorkedExample
import com.example.model.YdsCategory

object YdsStudyTopicsRepository {

  private val questionTypeTopics: List<StudyMainTopic> = listOf(
    StudyMainTopic(
      id = "main_cloze_sentence",
      title = "Cloze Test & Cümle Tamamlama",
      subtitle = "Boşluk Bağlamı, Referans Takibi ve Hızlı Eleme Teknikleri",
      accentTone = TopicAccentTone.MINT,
      subTopics = listOf(
        StudySubTopic(
          id = "type_cloze",
          title = "Cloze Test Çözüm Taktikleri",
          badge = "Cloze",
          summary = "YDS'de her biri 5 soruluk 2 Cloze Test (toplam 10 soru) yer alır. Genellikle her 5'li grupta 1 kelime, 1 edat, 1 bağlaç, 1 tense/modal ve 1 kısaltma/cümlecik sorulur.",
          keyRules = listOf(
            "Her boşluk kendi cümlesi içinde %80 çözülür; ancak bağlaç ve zaman sorularında bir önceki cümle mutlaka okunmalıdır.",
            "Parçanın genel zamanı (Present mı Past mı?) tüm tense boşluklarının anahtarıdır.",
            "Edat veya sabit kalıp boşluklarında tüm paragrafı çevirmeye çalışmadan doğrudan boşluğun sağ-sol kelimesine odaklan.",
          ),
          questionTypes = listOf(
            "Paragraf içi kelime / phrasal verb sorusu",
            "Paragraf içi bağlaç (however, therefore, although) sorusu",
            "Paragraf içi Tense / Passive / Preposition sorusu",
          ),
          solvingTactics = listOf(
            "Adım 1: Önce tüm parçayı hızlıca gözden geçirip konusunu ve genel zamanını (Present/Past) 15 saniyede kavra.",
            "Adım 2: Her soruda şıkların türüne bak — şıklar edatsa lokal kalıba, bağlaçsa önceki ve sonraki cümlenin anlam yönüne bak.",
            "Adım 3: Bir boşlukta takılırsan sonraki soruları çöz; bazen 4. boşluğun cümlesi 3. boşluk için ipucu verir.",
          ),
          example = TopicWorkedExample(
            passage = "Bioluminescent organisms produce light through chemical reactions inside their cells. (1) ---- many people associate this phenomenon solely with fireflies, over 75 percent of deep-sea creatures actually emit their own light to attract prey or deter predators.",
            stem = "Parçadaki (1) numaralı boşluğa anlam ve dilbilgisi bakımından en uygun seçeneği bulunuz.",
            options = listOf(
              "A) Because",
              "B) Despite",
              "C) Although",
              "D) Therefore",
              "E) Unless",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Yapı: Boşluktan sonra 'many people associate...' tam cümle var → 'Despite' (B) ve 'Therefore' (D) elenir. 2) Anlam: 'Birçok kişi bunu sadece ateş böcekleriyle ilişkilendirir' ↔ 'Aslında derin deniz canlılarının %75'inden fazlası ışık yayar'. Net bir zıtlık/beklenti kırılması var → 'Although' (C).",
          ),
          relatedCategory = YdsCategory.CLOZE_TEST,
        ),
        StudySubTopic(
          id = "type_sentence_completion",
          title = "Cümle Tamamlama (Sentence Completion)",
          badge = "Cümle Tam.",
          summary = "10 soruluk bu bölüm, bağlaç yönü + özne/zamir referansı + zaman uyumu üçlüsüyle çok yüksek doğruluk oranına ulaşabileceğiniz bir bölümdür.",
          keyRules = listOf(
            "Zamir Kontrolü: Şıkta geçen 'they, it, this, these, such, their' zamirlerinin soru kökünde mutlaka net bir karşılığı (tekil-çoğul uyumlu) olmalıdır.",
            "Bağlaç Yönü: Soru kökünde 'Although / Even though / Whereas' varsa şıkta zıt fikir; 'Because / Since' varsa mantıklı sebep-sonuç olmalıdır.",
            "Konu ve Zaman Uyumu: Soru kökü geçmişte belirli bir olayı anlatıyorsa şıkkın zamanı ve öznesi konuyla kopuk olamaz.",
          ),
          questionTypes = listOf(
            "Bağlaç soru kökünde verilen (yan cümle → ana cümle tamamlama)",
            "Ana cümle soru kökünde verilen (bağlaçlı yan cümle seçme)",
          ),
          solvingTactics = listOf(
            "Adım 1: Soru kökündeki bağlacı ve ana özneyi çiz (ör. 'Even though' → zıtlık bekle).",
            "Adım 2: Zaman uyumsuz şıkları ve karşılığı olmayan zamir ('they' var ama kökte çoğul isim yok) içeren şıkları ilk turda ele.",
            "Adım 3: Kalan 2 şık arasında bağlacın kurduğu mantığı Türkçe tek cümle olarak test et.",
          ),
          example = TopicWorkedExample(
            stem = "Even though electric vehicles produce zero tailpipe emissions during operation, ----.",
            options = listOf(
              "A) their popularity has increased dramatically thanks to lower fuel expenses",
              "B) governments should encourage drivers to switch to cleaner transport",
              "C) manufacturing their batteries still requires energy-intensive mining processes",
              "D) they were first invented in the late nineteenth century",
              "E) urban air quality improves rapidly when diesel buses are replaced",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Bağlaç yönü: 'Even though' (+ olumlu: sıfır egzoz emisyonu) → devamında mutlaka OLUMSUZ / sınırlayıcı bir zıtlık gelmeli. 2) A, B, E olumlu/paralel olduğu için elenir. D geçmişe kopuk bir tarih bilgisi verir (zıtlık kurmaz). 3) C şıkkı 'bataryalarının üretimi hâlâ yoğun enerji gerektiren madencilik süreçleri gerektirir' diyerek tam zıtlık ve 'their' zamir uyumunu sağlar. Doğru cevap C.",
          ),
          relatedCategory = YdsCategory.SENTENCE_COMPLETION,
        ),
      ),
    ),
    StudyMainTopic(
      id = "main_reading",
      title = "Okuma Parçaları (Reading)",
      subtitle = "Detay, Çıkarım, Ana Fikir ve Yazarın Tutumu Taktikleri",
      accentTone = TopicAccentTone.PEACH,
      subTopics = listOf(
        StudySubTopic(
          id = "reading_detail_inference",
          title = "Detay & Çıkarım Soruları (Detail & Inference)",
          badge = "Okuma",
          summary = "YDS'de 5 parçadan toplam 20 soru gelir — sınavın dörtte biri! Doğru cevap metindeki cümlenin birebir kopyası değil, eş anlamlı yeniden ifadesidir (paraphrase).",
          keyRules = listOf(
            "Aşırı Genelleme Tuzağı: Metinde 'some / often / may' varken şıkta 'only / always / never / all / solely' geçiyorsa o şık çok büyük ihtimalle YANLIŞTIR.",
            "Paraphrase Kuralı: Metindeki kelimeleri birebir tekrarlayıp anlamı büken şıklar çeldiricidir; doğru şık aynı fikri farklı eş anlamlılarla kurar.",
            "Çıkarım (It can be inferred / understood): Kendi genel kültürünü değil, YALNIZCA parçada kanıtı bulunan mantıksal sonucu seç.",
          ),
          questionTypes = listOf(
            "According to the passage / It is clearly stated in the passage... (Doğrudan detay)",
            "It can be inferred / concluded from the passage... (Çıkarım)",
            "Which of the following is TRUE / NOT mentioned...? (Doğru-Yanlış tarama)",
          ),
          solvingTactics = listOf(
            "Adım 1: Parçayı okumadan önce 4 sorunun kökündeki anahtar isim/tarih/kavramları (scanning hedeflerini) 10 saniyede gözden geçir.",
            "Adım 2: Detay sorusunun metindeki yerini bul ve o cümleyi + hemen bir üst/alt cümleyi dikkatle oku.",
            "Adım 3: Şıklardaki kesinlik bildiren kelimeleri ('only, completely, impossible, every') kırmızı alarm olarak işaretle ve metinle birebir doğrula.",
          ),
          example = TopicWorkedExample(
            passage = "Sleep researchers have long observed that brief afternoon naps of 15 to 20 minutes can enhance alertness and memory consolidation without causing deep sleep inertia. However, naps exceeding an hour often push the brain into slow-wave sleep, leaving individuals feeling groggy upon waking and potentially disrupting nighttime sleep schedules.",
            stem = "According to the passage, taking a nap that lasts longer than sixty minutes ----.",
            options = listOf(
              "A) is the only effective way to strengthen memory consolidation",
              "B) completely eliminates daytime fatigue for all adults",
              "C) may result in post-nap drowsiness and interfere with sleep at night",
              "D) prevents the brain from entering slow-wave sleep stages",
              "E) is strongly recommended by sleep researchers for shift workers",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Anahtar ifade 'longer than sixty minutes' = metindeki 'exceeding an hour'. 2) Metinde: 'leaving individuals feeling groggy' (sersemlemiş/uykulu = post-nap drowsiness) ve 'potentially disrupting nighttime sleep' (= may interfere with sleep at night). 3) A ('only'), B ('completely / all') aşırı genelleme; D metnin tam tersi; E metinde hiç geçmiyor (shift workers yok). Doğru cevap C.",
          ),
          relatedCategory = YdsCategory.READING,
        ),
        StudySubTopic(
          id = "reading_main_idea_tone",
          title = "Ana Fikir, Başlık & Yazarın Tutumu",
          badge = "Okuma",
          summary = "Her okuma parçasının son sorusu genellikle parçanın ana fikrini, en uygun başlığını veya yazarın tutumunu sorar.",
          keyRules = listOf(
            "En İyi Başlık / Ana Fikir: Parçanın tamamını kapsamalıdır. Sadece 1 örneğe odaklanan şık 'çok dar', parçada olmayan büyük genellemeler yapan şık 'çok geniş' olduğu için elenir.",
            "Tutum (Attitude / Tone) Kelimeleri: objective/neutral (nesnel), cautious/skeptical (temkinli/şüpheci), optimistic (iyimser), critical (eleştirel), appreciative (takdir eden), concerned (endişeli).",
            "Parçanın ilk cümlesi konuyu tanıtır; 'However / Yet' sonrası gelen cümleler ve son cümle yazarın asıl tezini verir.",
          ),
          questionTypes = listOf(
            "What is the main purpose / primary focus of the passage?",
            "Which of the following could be the best title for the passage?",
            "What is the author's attitude towards ...?",
          ),
          solvingTactics = listOf(
            "Adım 1: Ana fikir / başlık sorusunu o parçanın EN SONUNDA çöz; böylece tüm detaylara hâkim olursun.",
            "Adım 2: Parçada en sık tekrarlanan ana kavramı şıklarda ara.",
            "Adım 3: Tutum sorularında yazarın sıfatlarına bak: 'promising yet unproven' → cautious/balanced; 'alarming threat' → concerned.",
          ),
          example = TopicWorkedExample(
            passage = "While vertical farming promises year-round crop production using up to 95 percent less water than traditional agriculture, high electricity costs for artificial lighting still limit its economic viability. For now, experts view it not as a full replacement for open-field farming, but as a valuable supplement for urban leafy greens.",
            stem = "What is the author's overall attitude towards vertical farming?",
            options = listOf(
              "A) Completely dismissive and hostile",
              "B) Blindly enthusiastic without reservations",
              "C) Balanced and realistic about both benefits and limits",
              "D) Deeply confused about how the technology works",
              "E) Indifferent to its environmental impact",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Yazar hem avantajları ('95% less water', 'valuable supplement') hem de kısıtları ('high electricity costs', 'not a full replacement') dengeli biçimde sunuyor. 2) Aşırı uçlardaki A (tamamen reddedici) ve B (körlemesine coşkulu) anında elenir. 3) 'Balanced and realistic' (C) metnin tonunu birebir yansıtır.",
          ),
          relatedCategory = YdsCategory.READING,
        ),
        StudySubTopic(
          id = "reading_reference_vocab",
          title = "Bağlamdan Kelime & Referans Soruları",
          badge = "Okuma",
          summary = "Bazı okuma sorularında parçada altı çizili bir kelimenin eş anlamlısı veya bir ifadenin neye gönderme yaptığı sorulur.",
          keyRules = listOf(
            "Sözcüğün sözlükteki ilk anlamı değil, o cümledeki BAĞLAMSAL anlamı sorulur.",
            "Cümle içinde 'that is, namely, such as, or' veya iki virgül arası açıklamalar kelimenin tanımını doğrudan verir.",
            "Zıtlık bağlacı (unlike, whereas, instead of) kelimenin zıt anlamlısını ele verir.",
          ),
          questionTypes = listOf(
            "The underlined word '...' is closest in meaning to...",
            "It is pointed out that '...' refers to...",
          ),
          solvingTactics = listOf(
            "Adım 1: Altı çizili kelimeyi gizleyip yerine kendi kafandan bir Türkçe anlam koy.",
            "Adım 2: Şıklardaki kelimeleri o boşluğa sırayla yerleştirip cümleyi yeniden oku.",
            "Adım 3: Kök/ek bilgisinden yararlan (re- tekrar, un-/in-/dis- olumsuz, -less yokluk, bio- yaşam, geo- yer).",
          ),
          example = TopicWorkedExample(
            passage = "Unlike ephemeral social media trends that fade within days, classical literary works continue to resonate with readers across centuries.",
            stem = "The word 'ephemeral' in the passage is closest in meaning to ----.",
            options = listOf(
              "A) permanent",
              "B) short-lived",
              "C) controversial",
              "D) profitable",
              "E) complex",
            ),
            correctIndex = 1,
            tacticalSolution = "1) İki güçlü ipucu var: 'Unlike' (zıtlık: yüzyıllarca yaşayan klasik eserlerin aksine) ve 'that fade within days' (günler içinde sönüp giden). 2) Bu doğrudan 'kısa ömürlü' = 'short-lived' (B) anlamına gelir. 'permanent' (A) tam zıttıdır.",
          ),
          relatedCategory = YdsCategory.READING,
        ),
      ),
    ),
    StudyMainTopic(
      id = "main_translation_restatement",
      title = "Çeviri & Yakın Anlamlı Cümle",
      subtitle = "Yüklem-Özne Eşleştirme ve Eşdeğer Yapı Kurma",
      accentTone = TopicAccentTone.INDIGO,
      subTopics = listOf(
        StudySubTopic(
          id = "type_translation",
          title = "Çeviri Soruları (İng-Tür & Tür-İng)",
          badge = "Çeviri",
          summary = "6 soruluk Çeviri bölümü YDS'nin en hızlı ve en garantili puan alanıdır. Tüm cümleyi baştan sona çevirmek yerine yapısal eşleştirme yapılır.",
          keyRules = listOf(
            "Altın Kural: Önce ANA ÖZNE ve ANA YÜKLEMİ bul! Türkçe cümlede ana yüklem en sondadır; İngilizcede öznenin hemen ardından gelir.",
            "Bağlaç Eşleştirme: 'Although / -mesine rağmen', 'Because / -dığı için', 'Unless / -medikçe' birebir korunmalıdır.",
            "Zaman, Pasif ve Kip Uyumu: 'has been shown' = 'gösterilmiştir' (pasif); 'may cause' = 'neden olabilir' (olasılık). Kesinlikle anlam kayması olamaz.",
          ),
          questionTypes = listOf(
            "3 adet İngilizce → Türkçe çeviri sorusu",
            "3 adet Türkçe → İngilizce çeviri sorusu",
          ),
          solvingTactics = listOf(
            "Adım 1: Ana yüklemi ve kipini tespit et (ör. 'neden olabilir' → 'may/can cause'). Farklı yüklem/zaman kullanan şıkları 5 saniyede ele.",
            "Adım 2: Ana özneyi kontrol et. Özne ile nesnenin yerini değiştiren şıkları ele.",
            "Adım 3: Kalan 2 şık arasında sadece FARKLI olan 1-2 kelimeyi (zarf, bağlaç, sıfat eksikliği/fazlalığı) karşılaştır.",
          ),
          example = TopicWorkedExample(
            stem = "Although regular physical exercise is widely known to reduce stress, many office workers struggle to find sufficient time for it.",
            options = listOf(
              "A) Düzenli fiziksel egzersiz stresi azalttığı için birçok ofis çalışanı buna yeterli zaman ayırmaya çalışmaktadır.",
              "B) Düzenli fiziksel egzersizin stresi azalttığı yaygın olarak bilinmesine rağmen, birçok ofis çalışanı bunun için yeterli zaman bulmakta zorlanmaktadır.",
              "C) Birçok ofis çalışanı yeterli zaman bulamadığından düzenli fiziksel egzersizin stresi azalttığını bilmemektedir.",
              "D) Stresi azaltan düzenli fiziksel egzersiz, zaman bulmakta zorlanan ofis çalışanları tarafından yaygın olarak bilinmektedir.",
              "E) Düzenli fiziksel egzersizin stresi tamamen ortadan kaldırdığı bilinse de, ofis çalışanları buna hiç zaman ayıramamaktadır.",
            ),
            correctIndex = 1,
            tacticalSolution = "1) Bağlaç: 'Although' = '-mesine rağmen / -se de' → sebep bildiren A ve C elenir; bağlaçsız D elenir. 2) Yüklem & detay kontrolü: 'reduce stress' (stresi azaltmak) ↔ E'de 'tamamen ortadan kaldırdığı' ve 'hiç' aşırı eklemeleri var → E elenir. 3) B şıkkı özne, bağlaç, pasif ('bilinmesine') ve ana yüklem ('zorlanmaktadır') bakımından birebirdir. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.TRANSLATION,
        ),
        StudySubTopic(
          id = "type_restatement",
          title = "Yakın Anlamlı Cümle (Restatement)",
          badge = "Yakın Anlam",
          summary = "4 soruluk bu bölümde verilen İngilizce cümlenin anlamını değiştirmeden farklı dilbilgisi ve eş anlamlı kelimelerle ifade eden şık aranır.",
          keyRules = listOf(
            "Bağlaç Dönüşümleri: Although ↔ Despite / Even though / Yet; Because ↔ Due to / Since; Unless ↔ If ... not.",
            "Derece & Miktar Dönüşümleri: not as ... as ↔ less ... than; barely / hardly ↔ almost not; the only ↔ no other; far more ↔ considerably greater.",
            "Kip Dönüşümleri: must / have to ↔ it is essential/necessary; might ↔ there is a possibility; should have V3 ↔ it was a mistake not to.",
            "Bilgi Ekleme / Çıkarma Yasağı: Orijinal cümlede olmayan yeni bir iddia ekleyen veya önemli bir koşulu silen şık yanlıştır.",
          ),
          questionTypes = listOf(
            "Bağlaç ve yapı dönüşümlü Yakın Anlam soruları",
            "Karşılaştırma (Comparative / Superlative) ve Kip (Modal) dönüşümlü sorular",
          ),
          solvingTactics = listOf(
            "Adım 1: Orijinal cümleyi 2-3 anlam parçasına böl (Özne/Durum + Bağlaç/Derece + Sonuç).",
            "Adım 2: Derece zarflarına ('nearly, solely, far more, rarely') dikkat et; miktarı değiştiren şıkları hemen ele.",
            "Adım 3: Zamanı (Past ↔ Present) veya özne-nesne ilişkisini ters çeviren çeldiricileri ele.",
          ),
          example = TopicWorkedExample(
            stem = "No other renewable source has grown as rapidly in installed capacity over the past five years as solar energy.",
            options = listOf(
              "A) Over the last five years, solar energy has expanded its installed capacity faster than any other renewable source.",
              "B) Solar energy was the only renewable energy source used across the world during the past five years.",
              "C) Other renewable sources have grown almost as quickly as solar energy in the last five years.",
              "D) Five years ago, solar energy had a much smaller installed capacity than wind and hydroelectric power.",
              "E) Solar energy is expected to grow faster than all fossil fuels over the next five years.",
            ),
            correctIndex = 0,
            tacticalSolution = "1) Yapı dönüşümü: 'No other X has grown as rapidly as Y' = 'Y has expanded faster than any other X'. 2) B ('the only source used') bilgiyi çarpıtır; C ('almost as quickly') üstünlüğü bozar; D ve E zaman/içerik ekler ('wind', 'next five years'). 3) A şıkkı zamanı ('over the last five years'), karşılaştırmayı ('faster than any other') ve özneyi eksiksiz korur. Doğru cevap A.",
          ),
          relatedCategory = YdsCategory.RESTATEMENT,
        ),
      ),
    ),
    StudyMainTopic(
      id = "main_paragraph_dialogue_irrelevant",
      title = "Paragraf, Diyalog & Anlam Bozan",
      subtitle = "Referans Köprüleri, Konuşma Akışı ve Odak Kayması Avı",
      accentTone = TopicAccentTone.ROSE,
      subTopics = listOf(
        StudySubTopic(
          id = "type_paragraph_completion",
          title = "Paragraf Tamamlama (Paragraph Completion)",
          badge = "Paragraf",
          summary = "4 soruluk bu bölümde boşluk bir köprüdür: Boşluğa gelecek cümle hem bir önceki cümleyi bağlamalı hem de bir sonraki cümleye zemin hazırlamalıdır.",
          keyRules = listOf(
            "Referans Köprüsü: Boşluktan SONRAKİ cümle 'This / These / Such / They / However / For example' ile başlıyorsa, boşluktaki cümle bu ifadelerin tam karşılığını içermelidir!",
            "Akış Yönü: Boşluktan önce olumlu, boşluktan sonra olumsuz bir durum varsa ve sonraki cümlede zıtlık bağlacı yoksa zıtlık bağlacı boşluğun içinde olmalıdır.",
            "Boşluk ilk cümledeyse genel giriş cümlesi (referans zamiri içermeyen); son cümledeyse toparlayıcı/sonuç cümlesi olmalıdır.",
          ),
          questionTypes = listOf(
            "Paragrafın ortasında köprü cümle tamamlama",
            "Paragrafın ilk (giriş) veya son (sonuç) cümlesini tamamlama",
          ),
          solvingTactics = listOf(
            "Adım 1: Önce boşluğun HEMEN ÖNCESİNİ ve HEMEN SONRASINI iki kez oku.",
            "Adım 2: Boşluktan sonraki cümlede 'these methods, this discovery, however, as a result' gibi bağlayıcı ipuçlarını işaretle.",
            "Adım 3: Paragrafın ana öznesinden kopan veya sonraki cümledeki zamiri havada bırakan şıkları ele.",
          ),
          example = TopicWorkedExample(
            passage = "Urban trees do far more than make city streets look attractive. ----. Thanks to this natural cooling effect, neighborhoods with dense tree canopies can be up to four degrees Celsius cooler than treeless districts during summer heatwaves.",
            stem = "Parçadaki boşluğu anlam bütünlüğüne göre en uygun şekilde tamamlayan seçeneği bulunuz.",
            options = listOf(
              "A) Municipal budgets often prioritize road repairs over planting new saplings",
              "B) By providing shade and releasing moisture through their leaves, they significantly lower surrounding air temperatures",
              "C) Many ancient forests have been cleared to create farmland over the centuries",
              "D) Certain tree roots can occasionally damage underground water pipes if planted too close",
              "E) City planners are also exploring solar-powered streetlights to cut energy bills",
            ),
            correctIndex = 1,
            tacticalSolution = "1) Boşluktan sonraki cümlenin başına bak: 'Thanks to this natural cooling effect...' ('Bu doğal soğutma etkisi sayesinde'). Demek ki boşlukta ağaçların havayı DOĞAL YOLLA SOĞUTMASINDAN bahsedilmeli! 2) A, C, D, E soğutma etkisinden hiç söz etmiyor. 3) B şıkkı 'gölge sağlayarak ve yapraklarından nem salarak çevre hava sıcaklığını önemli ölçüde düşürürler' diyerek köprüyü kusursuz kurar. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.PARAGRAPH_COMPLETION,
        ),
        StudySubTopic(
          id = "type_dialogue",
          title = "Diyalog Tamamlama (Dialogue Completion)",
          badge = "Diyalog",
          summary = "5 soruluk Diyalog bölümünün en büyük sırrı boşluktan ÖNCEKİ değil, boşluktan SONRAKİ konuşmacının verdiği tepkidir!",
          keyRules = listOf(
            "Sonraki Replik Kuralı: Boşluktan sonra 'I wouldn't say that / Not necessarily' varsa boşlukta keskin bir iddia; 'That's a great idea' varsa boşlukta bir öneri; 'Actually, the study found...' varsa boşlukta bir soru veya yanlış varsayım vardır.",
            "Soru-Cevap Uyumu: Boşluktan sonra 'Yes / No / Exactly / Probably' gibi yanıt varsa boşlukta evet-hayır sorusu veya onay bekleyen bir ifade aranır.",
            "Konuşma Dili & Ton: İki kişi arasındaki üslubu (akademik tartışma, günlük tavsiye, röportaj) koru.",
          ),
          questionTypes = listOf(
            "Akademik / bilimsel konuda iki kişinin görüş alışverişi",
            "Röportajcı – Uzman soru/cevap diyaloğu",
          ),
          solvingTactics = listOf(
            "Adım 1: Diyaloğun konusunu ilk replikten al, ardından gözünü boşluktan HEMEN SONRAKİ repliğe kilitle.",
            "Adım 2: Sonraki replikteki referansları ('that factor', 'those side effects', 'your point') boşluktaki şıkta ara.",
            "Adım 3: Bir önceki soruyu cevapsız bırakan veya sonraki tepkiyle çelişen şıkları ele.",
          ),
          example = TopicWorkedExample(
            passage = "Mark: I've noticed that our new smart thermostat has already reduced our monthly heating bill.\nLena: ----\nMark: Not at all. It only took about twenty minutes to pair it with the app, and it adjusts the schedule automatically.",
            stem = "Diyalogda boş bırakılan yeri en uygun şekilde tamamlayan ifadeyi bulunuz.",
            options = listOf(
              "A) Did you have to replace all the radiators in the house as well?",
              "B) Was it difficult to install and program the temperature settings?",
              "C) How much money do you expect to save by the end of winter?",
              "D) I think traditional thermostats are much more reliable in cold weather.",
              "E) Which brand did the electrician recommend when he visited?",
            ),
            correctIndex = 1,
            tacticalSolution = "1) Boşluktan sonraki tepkiye bak: 'Not at all. It only took about twenty minutes to pair it with the app...' ('Hiç de değil. Uygulamayla eşleştirmek sadece 20 dakika sürdü...'). 2) 'Not at all' olumsuz/zorluk sorusuna ('Was it difficult...?') verilen doğal bir cevaptır. 3) C ve E açık uçlu 'How much / Which' sorularına 'Not at all' denmez; A radyatörlerden bahseder. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.DIALOGUE,
        ),
        StudySubTopic(
          id = "type_irrelevant",
          title = "Anlam Bütünlüğünü Bozan Cümle (Irrelevant)",
          badge = "Anlam Bozan",
          summary = "5 soruluk bu bölümde 5 cümlenin 4'ü aynı dar odak etrafında birbirine zincir gibi bağlıdır; 1 cümle ise aynı genel kelimeleri kullansa bile ODAĞI kaydırır.",
          keyRules = listOf(
            "Aynı Kelime Tuzağı: Yabancı cümle genellikle aynı ana konudan (ör. 'kahve' veya 'Mars') bahseder ama odak açısını bozar (ör. sağlık etkilerini anlatırken bir anda kahve ihracat fiyatlarına geçmek).",
            "Zincir Testi: 3. cümle şüpheliyse 2. cümleden doğrudan 4. cümleye geçip oku. Akış pürüzsüz birleşiyorsa 3 kesinlikle anlamı bozuyordur!",
            "1. Cümle Kontrolü: 1. cümlenin bozucu olması için 2-3-4-5'in kendi içinde tamamen tutarlı bir konu başlatıp sürdürmesi gerekir.",
          ),
          questionTypes = listOf(
            "Konu içi alt-odak (angle) kayması yapan cümleyi bulma",
            "Zaman veya bakış açısı kopukluğu yaratan cümleyi bulma",
          ),
          solvingTactics = listOf(
            "Adım 1: Her cümlenin yanına 2-3 kelimelik özetini zihninden koy (ör. '1: tanım, 2: faydaları, 3: üretim maliyeti, 4: diğer fayda, 5: fayda sonucu').",
            "Adım 2: Zamir ve bağlaç zincirlerini işaretle ('This process', 'Moreover', 'As a result'). Birbirine kilitlenen cümleleri koru.",
            "Adım 3: Şüphelendiğin cümleyi çıkarıp bir önceki ile bir sonrakini peş peşe oku — akış tamamlanıyorsa doğru şıkkı buldun!",
          ),
          example = TopicWorkedExample(
            passage = "(I) Honeybees communicate the exact location of nectar-rich flowers through a remarkable behavior known as the waggle dance. (II) By adjusting the angle and duration of this figure-eight movement, a scout bee indicates both the direction and distance of the food source relative to the sun. (III) Commercial beekeeping has become a multi-billion-dollar industry supplying honey and beeswax to global supermarkets. (IV) Other worker bees observe these vibrations closely inside the dark hive and decode the spatial information. (V) Armed with these coordinates, they fly directly to the newly discovered blossoms.",
            stem = "Parçanın anlam bütünlüğünü bozan cümleyi bulunuz.",
            options = listOf(
              "A) I",
              "B) II",
              "C) III",
              "D) IV",
              "E) V",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Parçanın dar odağı: Bal arılarının 'waggle dance' ile iletişim kurması (I → II 'this movement' → IV 'these vibrations' → V 'these coordinates'). 2) III. cümle genel olarak arılarla ilgili olsa da 'ticari arıcılık sektörünün milyar dolarlık hacmi'ne saparak odak kayması yapar. 3) III'ü çıkarıp II → IV okuyunca akış mükemmel birleşir. Doğru cevap C (III).",
          ),
          relatedCategory = YdsCategory.IRRELEVANT_SENTENCE,
        ),
      ),
    ),
  )

  val allTopics: List<StudyMainTopic> =
    YdsGrammarTopicsData.grammarAndVocabTopics + questionTypeTopics
}

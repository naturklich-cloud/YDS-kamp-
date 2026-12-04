package com.example.data

import com.example.model.StudyMainTopic
import com.example.model.StudySubTopic
import com.example.model.TopicAccentTone
import com.example.model.TopicWorkedExample
import com.example.model.YdsCategory

internal object YdsGrammarTopicsData {

  val grammarAndVocabTopics: List<StudyMainTopic> = listOf(
    StudyMainTopic(
      id = "main_grammar",
      title = "Dil Bilgisi (Gramer)",
      subtitle = "Zamanlar, Kipler, Edilgen, Cümlecikler ve Kısaltmalar",
      accentTone = TopicAccentTone.LAVENDER,
      subTopics = listOf(
        StudySubTopic(
          id = "grammar_tenses",
          title = "Tenses (Zamanlar) & Zaman Uyumu",
          badge = "Gramer",
          summary = "YDS gramer sorularının bel kemiği zaman uyumudur. Bir cümlede iki boşluk varsa önce zaman zarflarına, sonra ana cümle ile yan cümle arasındaki zaman uyumuna bakılır.",
          keyRules = listOf(
            "Past - Past Uyumu: Bir tarafta Past Simple (V2) veya Past Continuous varsa, diğer tarafta genellikle Past Simple, Past Continuous veya Past Perfect (had V3) bulunur.",
            "Present - Future Uyumu: Zaman bağlaçlarının (when, after, before, until, as soon as, by the time) hemen içine 'will / would' gelmez; bu yan cümlede Present Simple kullanılır, ana cümlede Future (will / will have V3) gelir.",
            "Since / For / So far / Over the last ... years ifadeleri Present Perfect (have/has V3) veya Present Perfect Continuous (have/has been V-ing) ister.",
            "By + Geçmiş Tarih (by 1950) → Past Perfect (had V3); By + Gelecek Tarih (by 2050) → Future Perfect (will have V3).",
          ),
          questionTypes = listOf(
            "Tek veya çift boşluklu Tense + Aktif/Pasif karma soruları",
            "Zaman bağlacı (when, while, since, by the time) içeren zaman uyumu soruları",
            "Bilimsel gerçekleri anlatan genel geçer Present Simple ifadeleri",
          ),
          solvingTactics = listOf(
            "Adım 1: Cümlede tarih, 'since', 'by the time', 'for decades', 'recently' gibi zaman ipuçlarını daire içine al.",
            "Adım 2: Zaman uyumu kuralını uygula; Past ile Present/Future'ı aynı şıkta birleştiren seçenekleri (özel 'since' yapısı hariç) anında ele.",
            "Adım 3: Zaman bağlacının içinde 'will / would' bulunan şıkları doğrudan ele.",
            "Adım 4: İki olaydan daha önce gerçekleşeni Past Perfect (had V3), daha sonra gerçekleşeni Past Simple (V2) ile eşleştir.",
          ),
          example = TopicWorkedExample(
            stem = "By the time the rescue team ---- the remote mountain village, the heavy snowfall ---- all main access roads for nearly twelve hours.",
            options = listOf(
              "A) reached / had blocked",
              "B) reaches / blocked",
              "C) had reached / will have blocked",
              "D) has reached / was blocking",
              "E) would reach / blocks",
            ),
            correctIndex = 0,
            tacticalSolution = "1) 'By the time' bir zaman bağlacıdır; içine 'would' gelemez (E elenir). 2) Zaman uyumu gereği Past + Future (C) ve Present + Past (B, D) elenir. 3) Kurtarma ekibi köye vardığında (reached - V2), yoğun kar yolları zaten 12 saattir kapatmış durumdaydı (had blocked - daha önceki eylem). Doğru cevap A.",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "grammar_modals",
          title = "Modals (Kipler) & Modal Perfect",
          badge = "Gramer",
          summary = "YDS'de kipler en çok geçmişe yönelik çıkarım, pişmanlık ve olasılık anlamlarıyla (Modal + have V3) test edilir.",
          keyRules = listOf(
            "must have V3: Geçmişe dair güçlü olumlu çıkarım ('...mış olmalı'). Olumsuzu 'can't have V3'tür ('...mış olamaz').",
            "should have V3 / ought to have V3: Geçmişte yapılması gerekip yapılmamış durum / eleştiri ('...malıydı ama yapmadı').",
            "could have V3: Geçmişte imkânı vardı ama gerçekleşmedi ('...abilirdi ama olmadı').",
            "might / may / could have V3: Geçmişe dair düşük veya orta olasılık ('...mış olabilir').",
            "used to V1: Geçmişteki alışkanlık (artık yok); be used to V-ing: Bir şeye alışkın olmak.",
          ),
          questionTypes = listOf(
            "Anlama göre Modal seçimi (zorunluluk, olasılık, tavsiye, çıkarım)",
            "Zaman farkına dayalı Present Modal (modal + V1) vs Past Modal (modal + have V3) soruları",
          ),
          solvingTactics = listOf(
            "Adım 1: Cümlenin zamanını belirle. Geçmiş zaman ipucu (yesterday, ancient, in 1920, V2) varsa Present Modalları (must V1, may V1) ele, 'have V3' veya 'could/had to' yapılarına odaklan.",
            "Adım 2: Cümlede 'but / however / unfortunately' varsa eleştiri/pişmanlık (should have V3) veya gerçekleşmemiş olasılık (could have V3) ara.",
            "Adım 3: 'Evidence suggests / signs indicate' gibi kanıt ifadeleri güçlü çıkarım (must have V3) veya olasılık (may/might have V3) işaretidir.",
          ),
          example = TopicWorkedExample(
            stem = "Although the ancient civilization left behind no written records, archaeologists believe its engineers ---- advanced irrigation techniques to sustain such a large population.",
            options = listOf(
              "A) should use",
              "B) must have developed",
              "C) can't develop",
              "D) needn't have developed",
              "E) would rather develop",
            ),
            correctIndex = 1,
            tacticalSolution = "1) 'ancient civilization' ve 'left behind' cümlenin geçmişte geçtiğini gösterir; Present Modallar (A, C, E) elenir. 2) Böylesine büyük bir nüfusu besleyebilmek için ileri sulama teknikleri 'geliştirmiş olmalılar' anlamı güçlü geçmiş çıkarım gerektirir. 'needn't have developed' (geliştirmelerine gerek yoktu) anlamca terstir. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "grammar_passive",
          title = "Passive Voice (Edilgen Yapı) & Causatives",
          badge = "Gramer",
          summary = "Aktif-Pasif ayrımı neredeyse her YDS gramer ve kısaltma sorusunun yarısını tek başına çözer.",
          keyRules = listOf(
            "Aktif fiilden sonra genellikle doğrudan nesne (noun/pronoun) gelir. Boşluktan hemen sonra edat (in, by, to, with, for) veya bağlaç geliyorsa fiil çok büyük ihtimalle PASİFTİR (be + V3).",
            "Geçişsiz fiiller (occur, happen, emerge, disappear, remain, consist of) ASLA pasif yapılamaz.",
            "Causatives (Ettirgen): have + kişi + V1 / get + kişi + to V1; nesne gelirse have/get + şey + V3.",
            "Reporting Passive: 'It is believed that...' = 'He is believed to have V3 / to V1'.",
          ),
          questionTypes = listOf(
            "Tense ile birleştirilmiş Aktif / Pasif soruları",
            "Pasif mastar ve kısaltmalar (to be V3, having been V3)",
            "Causative (have/get/make) yapıları",
          ),
          solvingTactics = listOf(
            "Adım 1: Özne işi yapan mı, işten etkilenen mi? (Örn. 'The manuscript' kendi kendini yazamaz → Pasif).",
            "Adım 2: Boşluktan hemen sonraki kelimeye bak. Nesne yoksa ve 'by / in / to / during' gibi bir edat varsa Aktif şıkları ele.",
            "Adım 3: 'occur, happen, rise, fall, exist' gibi geçişsiz fiiller pasif şıkta verilmişse doğrudan ele.",
          ),
          example = TopicWorkedExample(
            stem = "Until a comprehensive vaccine program ---- in the mid-20th century, polio ---- thousands of children worldwide every year.",
            options = listOf(
              "A) introduced / was affecting",
              "B) was introduced / affected",
              "C) has been introduced / had affected",
              "D) was introducing / was affected",
              "E) is introduced / affects",
            ),
            correctIndex = 1,
            tacticalSolution = "1) İlk boşlukta özne 'a comprehensive vaccine program' (kendi kendini başlatamaz) ve ardından 'in the mid-20th century' edatı var → Pasif şart (A ve D elenir). 2) 'mid-20th century' net geçmiş zaman verir → Present şıklar (C ve E) elenir. 3) İkinci boşlukta 'thousands of children' nesnesi olduğu için aktif 'affected' gerekir. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "grammar_clauses",
          title = "Relative & Noun Clauses (Sıfat & İsim Cümlecikleri)",
          badge = "Gramer",
          summary = "Cümledeki boşluğun bir ismi mi nitelediğini (Relative Clause) yoksa fiilin öznesi/nesnesi mi olduğunu (Noun Clause) ayırt etmek temel stratejidir.",
          keyRules = listOf(
            "Virgülden sonra ve edattan (in, on, for, with) hemen sonra ASLA 'that' gelmez.",
            "where = in/on/at which (ardından tam cümle gelir). Eğer yer isminin ardından fiil geliyorsa 'where' değil 'which' kullanılır.",
            "whose + İsim (sahiplik bildirir; hem insan hem cansız varlıklar için kullanılır).",
            "what = the thing(s) that: Önünde nitelediği bir isim YOKTUR (Noun Clause); kendinden sonra eksik cümle alır.",
            "whether ... or not: Edatlardan sonra veya cümle başında 'if' yerine 'whether' tercih edilir.",
          ),
          questionTypes = listOf(
            "who / whom / which / that / whose / where / when boşluk doldurma",
            "Edat + Relative Pronoun (in which, by which, through which, during which)",
            "that / what / whether / how / why Noun Clause ayrımı",
          ),
          solvingTactics = listOf(
            "Adım 1: Boşluğun hemen soluna bak. Virgül veya edat varsa 'that' ve 'who' (edat sonrası) şıklarını hemen ele.",
            "Adım 2: Boşluktan hemen sonra yalın bir isim ve arkasından fiil varsa 'whose + noun' olasılığını kontrol et.",
            "Adım 3: Yer adı gördüğünde hemen 'where' işaretleme! Sağdaki cümle tam mı (S+V+O)? Tam ise 'where / in which'; özne veya nesne eksikse 'which' seç.",
            "Adım 4: Boşluk fiilin hemen sağındaysa (know, understand, wonder) ve önünde isim yoksa bu bir Noun Clause'dur ('what / that / whether').",
          ),
          example = TopicWorkedExample(
            stem = "Coral reefs provide a complex marine habitat ---- nearly a quarter of all known ocean species depend for shelter and food.",
            options = listOf(
              "A) that",
              "B) where",
              "C) on which",
              "D) what",
              "E) whose",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Cümledeki fiile dikkat et: 'depend ON something'. 'depend' fiilinin edatı boşlukta taşınmış: 'habitat on which ... depend'. 2) 'where' (= in/at which) 'depend on' edatını karşılamaz. 3) Önünde 'habitat' ismi olduğu için 'what' (D) elenir; sahiplik olmadığı için 'whose' (E) elenir. Doğru cevap C.",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "grammar_conditionals_reductions",
          title = "Conditionals (If) & Reductions (Kısaltmalar)",
          badge = "Gramer",
          summary = "Koşul cümlelerindeki zaman eşleşmeleri ve cümlecik kısaltmaları (Participles / Gerund-Infinitive) YDS'de yüksek puan getiren düzenli soru alanlarıdır.",
          keyRules = listOf(
            "Type 2 (Şu anki hayali): If + V2, ... would / could / might + V1.",
            "Type 3 (Geçmiş pişmanlık): If + had V3, ... would / could / might + have V3.",
            "Mixed Type: If + had V3 (geçmiş koşul), ... would V1 + now/today (şimdiki sonuç).",
            "Devrik If (Inversion): Should + S + V1 (Type 1) | Were + S + to V1 (Type 2) | Had + S + V3 (Type 3).",
            "Kısaltma Altın Kuralı: Cümle başında 'V-ing' (aktif) veya 'V3' (pasif) varsa, virgülden sonraki ana özne o eylemi yapan/etkilenen olmalıdır.",
            "Sıra sayıları ve üstünlük sıfatları (the first, the only, the best, the last) ardından 'to V1 / to be V3' alır.",
          ),
          questionTypes = listOf(
            "Type 1-2-3 ve Mixed Type If Clause soruları",
            "Devrik koşul (Had / Were / Should) ve 'But for / Without' soruları",
            "Gerund / Infinitive ve Participle (V-ing / V3 / Having V3) kısaltma soruları",
          ),
          solvingTactics = listOf(
            "Adım 1: If cümlesinde 'now / today' varsa Mixed Type (had V3 → would V1) kontrol et.",
            "Adım 2: Cümle başında kısaltma soruluyorsa virgülden hemen sonraki ÖZNEYİ oku; özne eylemi yapıyorsa V-ing / Having V3, etkileniyorsa V3 / Having been V3 seç.",
            "Adım 3: Kısaltmada zaman farkı varsa (önce bitmiş bir olay) 'Having V3' veya 'Having been V3' önceliklidir.",
          ),
          example = TopicWorkedExample(
            stem = "---- extensively in coastal wetlands, mangrove forests act as natural barriers that protect shorelines from storm surges.",
            options = listOf(
              "A) Finding",
              "B) Having found",
              "C) Found",
              "D) To find",
              "E) Find",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Virgülden sonraki özne: 'mangrove forests'. 2) Mangrov ormanları bir şeyi 'bulan' değil, kıyı sulak alanlarında 'bulunan'dır (pasif) ve boşluktan hemen sonra nesne yoktur ('extensively in...' zarf+edat var). 3) Aktif seçenekler (A, B, D) ve çekimli fiil (E) elenir; pasif kısaltma 'Found' (C) doğru cevaptır.",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
      ),
    ),
    StudyMainTopic(
      id = "main_vocab_connectors",
      title = "Bağlaçlar, Edatlar & Kelime",
      subtitle = "Bağlaç Mantığı, Preposition Kalıpları ve Akademik Kelime Stratejileri",
      accentTone = TopicAccentTone.SKY,
      subTopics = listOf(
        StudySubTopic(
          id = "conn_contrast_cause",
          title = "Zıtlık & Sebep-Sonuç Bağlaçları",
          badge = "Bağlaç",
          summary = "YDS'de bağlaç soruları iki aşamada çözülür: Önce DİLBİLGİSİ YAPISI (cümle mi isim mi alıyor?), sonra ANLAM İLİŞKİSİ (zıtlık mı sebep-sonuç mu?).",
          keyRules = listOf(
            "Zıtlık (+ Cümle S+V): Although, Even though, Though, Whereas, While.",
            "Zıtlık (+ İsim / V-ing): Despite, In spite of, Regardless of, Unlike, Contrary to.",
            "Sebep (+ Cümle S+V): Because, Since, As, Given that, Now that.",
            "Sebep (+ İsim / V-ing): Because of, Due to, Owing to, On account of, Thanks to.",
            "Sonuç (Geçiş Zarfları - nokta/noktalı virgül sonrası): Therefore, Thus, Hence, Consequently, As a result.",
          ),
          questionTypes = listOf(
            "Cümle başı veya cümle ortası tekli bağlaç soruları",
            "Zıtlık vs Sebep-Sonuç anlam yönü belirleme soruları",
          ),
          solvingTactics = listOf(
            "Adım 1 (Yapı Elemesi): Boşluktan sonraki kısım tam cümle mi (Özne + Fiil) yoksa isim öbeği mi (Noun Phrase)? İsim öbeğiyse 'Although, Because, Since' anında elenir; tam cümleyse 'Despite, Because of, Due to' elenir.",
            "Adım 2 (Artı / Eksi İşaretleme): İki parçayı olumlu (+) / olumsuz (-) diye kodla. (+) ile (-) yan yanaysa ZITLIK; (+)+(+) veya (-)+(-) ise SEBEP-SONUÇ / EKLEME ara.",
            "Adım 3: Aynı gruptan ve aynı yapıdan iki bağlaç (ör. 'Because' ve 'Since') aynı anda şıklarda varsa ikisi de genellikle çeldiricidir.",
          ),
          example = TopicWorkedExample(
            stem = "---- significant investments in renewable energy over the past decade, fossil fuels still account for the majority of global electricity production.",
            options = listOf(
              "A) Although",
              "B) Because of",
              "C) Despite",
              "D) Whereas",
              "E) Therefore",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Yapı kontrolü: Boşluktan sonra 'significant investments in renewable energy...' bir isim öbeğidir (fiil yok!). Tam cümle isteyen 'Although' (A), 'Whereas' (D) ve geçiş zarfı 'Therefore' (E) elenir. 2) Anlam kontrolü: Yenilenebilir enerjiye büyük yatırım (+) ↔ fosil yakıtlar hâlâ çoğunlukta (-). Zıtlık gerektirir → 'Despite' (C).",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "conn_condition_correlative",
          title = "Koşul, Amaç & Paralellik Bağlaçları",
          badge = "Bağlaç",
          summary = "Koşul (unless, in case, provided that), amaç (so that, in order to) ve ikili bağlaçlar (not only...but also, neither...nor) YDS'nin sık tekrarlayan kalıplarıdır.",
          keyRules = listOf(
            "Unless = If ... not ('...medikçe / ...mazsa'). Kendi içinde olumsuzluk taşır; ardından genelde olumlu fiil gelir.",
            "In case = '...olur diye / ihtimaline karşı' (önlem bildirir: 'Take an umbrella in case it rains').",
            "So that / In order that + Cümle (genellikle can/could/may/might/will) ↔ In order to / So as to + V1.",
            "İkili (Correlative) Bağlaçlar: both ... and, either ... or, neither ... nor, not only ... but also, whether ... or. Her iki taraf dilbilgisel olarak PARALEL olmalıdır.",
            "So + sıfat/zarf + that ↔ Such + (a/an) + sıfat + isim + that.",
          ),
          questionTypes = listOf(
            "İkili bağlaç (Correlative Conjunction) boşluk soruları",
            "So...that / Such...that ve Unless / In case anlam soruları",
          ),
          solvingTactics = listOf(
            "Adım 1: İki boşluk varsa iki boşluğun hemen sağındaki kelime türlerine bak (isim-isim, sıfat-sıfat, edat-edat paralelliği).",
            "Adım 2: 'so ... that' ile 'such ... that' arasında kaldıysan ismin varlığına bak: tekil/çoğul isim öbeği varsa 'such', sadece sıfat/zarf varsa 'so'.",
            "Adım 3: 'In case' önlem senaryolarında (backup, emergency, precaution, insurance) öne çıkar.",
          ),
          example = TopicWorkedExample(
            stem = "Chronic sleep deprivation affects ---- cognitive performance ---- the body's ability to regulate immune responses.",
            options = listOf(
              "A) neither / or",
              "B) so / that",
              "C) not only / but also",
              "D) whether / nor",
              "E) as / than",
            ),
            correctIndex = 2,
            tacticalSolution = "1) Yanlış eşleşmeleri doğrudan ele: 'neither' 'nor' ile, 'whether' 'or' ile, 'as' 'as' ile kullanılır (A, D, E elenir). 2) 'cognitive performance' bir isim öbeğidir, 'so + isim' kullanılmaz (B elenir). 3) Kronik uykusuzluk 'sadece bilişsel performansı değil, aynı zamanda bağışıklık yanıtını da' etkiler → 'not only ... but also' (C).",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "conn_prepositions",
          title = "Prepositions (Edatlar) & Sabit Kalıplar",
          badge = "Edat",
          summary = "YDS'de her sınavda 2-3 adet çift boşluklu edat (preposition) sorusu çıkar. Çoğu soru tek bir sabit fiil/sıfat kalıbıyla kesinleşir.",
          keyRules = listOf(
            "Sık Çıkan Fiil + Edat: rely/depend ON, result IN (sonuçlanmak) / result FROM (kaynaklanmak), contribute TO, consist OF, deprive OF, cope WITH, lead TO.",
            "Sık Çıkan Sıfat + Edat: susceptible/vulnerable TO, aware/capable OF, responsible FOR, associated/compatible WITH, distinct/different FROM.",
            "Mekân/Süreç Edatları: throughout (boyunca / her yerinde), within (sınırlar içinde), beyond (ötesinde), across (karşıdan karşıya / genelinde), via / through (aracılığıyla).",
          ),
          questionTypes = listOf(
            "Çift boşluklu Preposition soruları (ör. ---- / ----)",
            "Cloze test içinde sabit edat soruları",
          ),
          solvingTactics = listOf(
            "Adım 1: Çift boşluklu soruda HER ZAMAN daha emin olduğun (genelde sabit kalıp içeren) boşluktan başla.",
            "Adım 2: Boşluğun hemen solundaki fiil/sıfatı (vulnerable, consist, impact, insight) ve hemen sağındaki ismi (centuries, range, extent, pressure) kontrol et.",
            "Adım 3: 'from ... to ...', 'between ... and ...', 'by + V-ing' gibi güçlü ikilileri ilk bakışta yakala.",
          ),
          example = TopicWorkedExample(
            stem = "Elderly patients are particularly vulnerable ---- respiratory infections, which can spread rapidly ---- crowded indoor environments.",
            options = listOf(
              "A) for / over",
              "B) to / within",
              "C) with / onto",
              "D) from / among",
              "E) at / beyond",
            ),
            correctIndex = 1,
            tacticalSolution = "1) İlk boşlukta sabit kalıp var: 'vulnerable TO something' (bir şeye karşı savunmasız). Bu tek başına A, C, D, E şıklarını eler! 2) İkinci boşlukta 'kapalı ortamların içinde' anlamını 'within' kusursuz tamamlar. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.GRAMMAR,
        ),
        StudySubTopic(
          id = "vocab_academic",
          title = "Akademik Kelime & Phrasal Verb Stratejileri",
          badge = "Kelime",
          summary = "YDS ilk 6 soruda 1 isim, 1 sıfat, 1 zarf, 1 fiil ve 1-2 phrasal verb sorar. Kelimeyi ezberlemek kadar bağlamdaki olumlu/olumsuz yükü okumak da kritiktir.",
          keyRules = listOf(
            "Tür Tanıma: -tion/-ment/-ity (İsim), -ive/-al/-ous/-able (Sıfat), -ly (Zarf), -ize/-ify/-ate (Fiil).",
            "Collocation (Eşdizimlilik): Bazı kelimeler çift gezer — 'pose a threat', 'alleviate pain', 'exacerbate a problem', 'conduct research', 'draw a conclusion'.",
            "Phrasal Verbs: carry out (yürütmek), bring about (sebep olmak), rule out (elemek), account for (açıklamak / oluşturmak), stem from (-den kaynaklanmak), put off (ertelemek).",
          ),
          questionTypes = listOf(
            "İsim, Sıfat, Zarf, Fiil boşluk doldurma (İlk 5 soru)",
            "Phrasal Verb anlam sorusu (Genellikle 6. soru)",
          ),
          solvingTactics = listOf(
            "Adım 1: Cümledeki bağlacı ve ipucu kelimeleri bul ('although' zıt anlamlı kelime, 'and / similarly' eş anlamlı kelime ister).",
            "Adım 2: Boşluğa gelecek kelimenin YÜKÜNÜ (+ olumlu / - olumsuz / nötr) belirle. Örneğin 'problem / crisis / symptoms' kelimesini artıran mı azaltan mı bekleniyor?",
            "Adım 3: Phrasal Verb'lerde edat ipucunu kullan: 'out' (ortaya çıkarma/bitirme: find out, carry out, run out), 'down' (azaltma: cut down, break down), 'off' (erteleme/ayırma: put off, call off).",
          ),
          example = TopicWorkedExample(
            stem = "Prolonged drought and poor soil management have severely ---- the food shortage across the region, forcing aid agencies to expand emergency relief.",
            options = listOf(
              "A) alleviated",
              "B) exacerbated",
              "C) compensated",
              "D) facilitated",
              "E) justified",
            ),
            correctIndex = 1,
            tacticalSolution = "1) Bağlam analizi: 'Prolonged drought' (uzun kuraklık) ve 'poor soil management' (kötü toprak yönetimi) olumsuz etkenlerdir; sonuçta yardım kuruluşları acil yardımı artırmak zorunda kalmış → boşluk 'gıda kıtlığını KÖTÜLEŞTİRMİŞ' anlamında olumsuz bir fiil ister. 2) alleviated (hafifletti +), compensated (telafi etti +), facilitated (kolaylaştırdı +), justified (haklı çıkardı) elenir. 'exacerbated' (daha da kötüleştirdi) tam uyar. Doğru cevap B.",
          ),
          relatedCategory = YdsCategory.VOCAB,
        ),
      ),
    ),
  )
}

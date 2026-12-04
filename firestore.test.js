const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("examAttempts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        displayName: "Anonim",
        targetScore: 80,
        reminderEnabled: true,
        reminderHour: 20,
        reminderMinute: 0,
        reminderIntervalDays: 1,
        dailyStreak: 0,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("UserProfile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahmet Yılmaz",
      targetScore: 85,
      reminderEnabled: true,
      reminderHour: 21,
      reminderMinute: 30,
      reminderIntervalDays: 1,
      dailyStreak: 3,
      lastStudyDay: "2026-11-26",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt & userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      targetScore: 90,
      dailyStreak: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc("tampered_uid").set({
      userId: "tampered_uid",
      displayName: "Test",
      targetScore: 80,
      reminderEnabled: false,
      reminderHour: 9,
      reminderMinute: 0,
      reminderIntervalDays: 1,
      dailyStreak: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write denial & top-level /users list denial
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ targetScore: 55 })
  );
  await assertFails(aliceDb.collection("users").get());
});

test("ExamAttempt create & list succeed for owner, fail for others or invalid payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Empty subcollection list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examAttempts").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("attempt_1")
      .set({
        userId: ALICE_UID,
        mode: "MOCK_80",
        title: "Tam 80 Soruluk YDS Denemesi",
        totalQuestions: 80,
        correctCount: 64,
        wrongCount: 12,
        blankCount: 4,
        score: 80.0,
        durationSeconds: 7450,
        categoryCorrect: { VOCAB: 5, GRAMMAR: 8 },
        categoryTotal: { VOCAB: 6, GRAMMAR: 10 },
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("attempt_2")
      .set({
        id: "attempt_2",
        userId: ALICE_UID,
        mode: "CUSTOM",
        title: "Özel Test",
        totalQuestions: 10,
        correctCount: 8,
        wrongCount: 2,
        blankCount: 0,
        score: 80.0,
        durationSeconds: 300,
        categoryCorrect: { GRAMMAR: 8 },
        categoryTotal: { GRAMMAR: 10 },
        createdAt: now,
        updatedAt: now,
      })
  );

  // Owner can recall/pin and unpin an exam attempt (pinnedToActive + updatedAt only)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("attempt_1")
      .update({
        pinnedToActive: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("attempt_1")
      .update({
        pinnedToActive: false,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject tampering with score during update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("attempt_1")
      .update({
        score: 100.0,
        pinnedToActive: true,
        updatedAt: new Date(Date.now() - 200),
      })
  );

  // Cross-user list and update denial
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("examAttempts").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("attempt_1")
      .update({
        pinnedToActive: true,
        updatedAt: new Date(Date.now() - 200),
      })
  );
});

test("MistakeRecord create, partial update, and delete follow Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mistakes")
      .doc("q_2025_yds_1")
      .set({
        userId: ALICE_UID,
        questionId: "q_2025_yds_1",
        category: "VOCAB",
        stem: "The committee reached a unanimous decision ---- the budget proposal. (2025 İlkbahar YDS)",
        examTag: "2025 İlkbahar YDS",
        options: ["A) regarding", "B) despite", "C) unless", "D) whereas", "E) lest"],
        correctIndex: 0,
        selectedIndex: 2,
        explanation: "'regarding' (-e ilişkin, hakkında) anlamına gelir.",
        wrongCount: 1,
        resolved: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mistakes")
      .doc("q_2025_yds_1")
      .update({
        resolved: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mistakes")
      .doc("q_2025_yds_1")
      .delete()
  );
});

test("VocabProgress & CustomQuestion create and update work for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabProgress")
      .doc("v_001")
      .set({
        userId: ALICE_UID,
        cardId: "v_001",
        word: "mitigate",
        status: "REVIEW",
        reviewCount: 1,
        intervalDays: 1,
        nextReviewEpochMs: Date.now() + 86400000,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabProgress")
      .doc("v_001")
      .update({
        status: "LEARNED",
        reviewCount: 2,
        intervalDays: 30,
        nextReviewEpochMs: Date.now() + 2592000000,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .doc("cq_1")
      .set({
        userId: ALICE_UID,
        category: "GRAMMAR",
        stem: "Had he studied harder, he ---- the exam. (2024 Sonbahar YDS)",
        examTag: "2024 Sonbahar YDS",
        realOsym: true,
        options: [
          "A) would pass",
          "B) would have passed",
          "C) will pass",
          "D) had passed",
          "E) passes",
        ],
        correctIndex: 1,
        sourceLabel: "PDF İçe Aktarma",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("vocabProgress")
      .doc("v_001")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customQuestions")
      .get()
  );
});

test("Study plan fields, PLACEMENT_20 exam attempt, and DailyTaskLog CRUD & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  // Create profile & update with study plan + placement results
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Zeynep Kaya",
      targetScore: 80,
      reminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 0,
      reminderIntervalDays: 1,
      dailyStreak: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      examDateEpochMs: Date.now() + 45 * 86400000,
      dailyPlanEnabled: true,
      dailyPlanHour: 19,
      dailyPlanMinute: 30,
      lastPlacementScore: 65,
      recommendedTargetScore: 80,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range placement score
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastPlacementScore: 105,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // PLACEMENT_20 exam attempt succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("examAttempts")
      .doc("placement_1")
      .set({
        userId: ALICE_UID,
        mode: "PLACEMENT_20",
        title: "Seviye Tespit Sınavı (20 Soru)",
        totalQuestions: 20,
        correctCount: 13,
        wrongCount: 5,
        blankCount: 2,
        score: 65.0,
        durationSeconds: 1850,
        categoryCorrect: { VOCAB: 2, GRAMMAR: 2 },
        categoryTotal: { VOCAB: 3, GRAMMAR: 3 },
        createdAt: now,
        updatedAt: now,
      })
  );

  // DailyTaskLog create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyTaskLogs")
      .doc("2026-11-29")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-11-29",
        completedTaskIds: ["quiz"],
        targetQuestionCount: 25,
        targetVocabCount: 15,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyTaskLogs")
      .doc("2026-11-29")
      .update({
        completedTaskIds: ["quiz", "vocab"],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject mismatched dateKey
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyTaskLogs")
      .doc("2026-11-30")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-11-29",
        completedTaskIds: [],
        targetQuestionCount: 20,
        targetVocabCount: 10,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user isolation on dailyTaskLogs
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyTaskLogs")
      .doc("2026-11-29")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyTaskLogs")
      .get()
  );
});

test("ReadingArticle create, list, validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  const validArticle = {
    userId: ALICE_UID,
    level: "B2",
    domain: "TECH",
    title: "Quantum Sensing in Modern Navigation",
    subtitleTr: "Modern Navigasyonda Kuantum Algılama",
    estimatedMinutes: 5,
    ydsStrategyTipTr: "Bağlaç geçişlerini takip ederek ana fikri bulun.",
    payloadJson: JSON.stringify({ sentences: [], comprehensionQuestions: [] }),
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .doc("ai_b2_001")
      .set(validArticle)
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .get()
  );

  // Reject invalid level
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .doc("ai_bad_level")
      .set({ ...validArticle, level: "A1" })
  );

  // Reject unauthenticated & cross-user access
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .doc("ai_b2_001")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .doc("ai_bob_inject")
      .set({ ...validArticle, userId: BOB_UID })
  );

  // Owner can delete
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("readingArticles")
      .doc("ai_b2_001")
      .delete()
  );
});

test("UserProfile readArticleIds syncs across devices with owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayşe",
      targetScore: 80,
      reminderEnabled: true,
      reminderHour: 20,
      reminderMinute: 0,
      reminderIntervalDays: 1,
      dailyStreak: 0,
      readArticleIds: ["b1_sleep_memory"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      readArticleIds: ["b1_sleep_memory", "b2_cognitive_bias"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user modification of readArticleIds
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      readArticleIds: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("SharedQuestions and SharedReadingArticles allow signed-in read/list, creator write, and prevent spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  const validSharedQuestion = {
    userId: ALICE_UID,
    category: "CLOZE_TEST",
    passageGroupId: "ai_clz_1001",
    passage: "Modern ecosystems (1)---- complex climate pressures.",
    stem: "Parçadaki 1 numaralı boşluğa uygun düşen ifadeyi bulunuz.",
    realOsym: false,
    options: ["A) face", "B) faced", "C) facing", "D) had faced", "E) to face"],
    correctIndex: 0,
    explanation: "Genel bilimsel ifade için Present Simple kullanılır.",
    sourceLabel: "Yapay Zeka Pratiği",
    createdAt: now,
    updatedAt: now,
  };

  // Alice creates a shared question
  await assertSucceeds(
    aliceDb.collection("sharedQuestions").doc("sq_001").set(validSharedQuestion)
  );

  // Bob (another authenticated user) can list and read Alice's shared question
  await assertSucceeds(bobDb.collection("sharedQuestions").get());
  await assertSucceeds(bobDb.collection("sharedQuestions").doc("sq_001").get());

  // Unauthenticated users are strictly blocked
  await assertFails(unauthDb.collection("sharedQuestions").get());
  await assertFails(unauthDb.collection("sharedQuestions").doc("sq_001").get());

  // Bob cannot spoof Alice's userId on create
  await assertFails(
    bobDb.collection("sharedQuestions").doc("sq_spoof").set(validSharedQuestion)
  );

  // Bob can repair explanation without changing userId or createdAt
  await assertSucceeds(
    bobDb.collection("sharedQuestions").doc("sq_001").update({
      explanation: "Düzeltilmiş Türkçe açıklama.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot hijack userId or delete Alice's shared question
  await assertFails(
    bobDb.collection("sharedQuestions").doc("sq_001").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("sharedQuestions").doc("sq_001").delete());

  // Original creator Alice can delete
  await assertSucceeds(aliceDb.collection("sharedQuestions").doc("sq_001").delete());

  // SharedReadingArticles: Alice creates, Bob reads/lists, unauth blocked, Bob cannot delete
  const validSharedArticle = {
    userId: ALICE_UID,
    level: "C1",
    domain: "ECONOMICS",
    title: "Central Bank Digital Currencies and Monetary Transmission",
    subtitleTr: "Merkez Bankası Dijital Paraları ve Para Politikası Aktarımı",
    estimatedMinutes: 7,
    ydsStrategyTipTr: "Bağlaçlarla kurulan neden-sonuç zincirini izleyin.",
    payloadJson: JSON.stringify({ sentences: [], comprehensionQuestions: [] }),
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("sharedReadingArticles").doc("sra_001").set(validSharedArticle)
  );
  await assertSucceeds(bobDb.collection("sharedReadingArticles").get());
  await assertFails(unauthDb.collection("sharedReadingArticles").get());
  await assertFails(
    bobDb.collection("sharedReadingArticles").doc("sra_001").delete()
  );
  await assertSucceeds(
    aliceDb.collection("sharedReadingArticles").doc("sra_001").delete()
  );
});




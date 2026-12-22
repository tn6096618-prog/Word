const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const ADMIN_UID = "admin_uid_03";
const ADMIN_EMAIL = "tn6096618@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users cannot read or write student data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("vocab").get());
  await assertFails(unauth.collection("supportTickets").get());
  await assertFails(unauth.collection("curricula").where("published", "==", true).get());
});

test("User profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      email: "alice@example.com",
      avatarIndex: 0,
      xp: 0,
      level: 1,
      coins: 50,
      streak: 1,
      longestStreak: 1,
      lastActiveDate: "2026-12-22",
      voiceAccent: "en-US",
      voiceSpeed: 1.0,
      equippedHair: "hair_default",
      equippedOutfit: "outfit_explorer",
      equippedAccessory: "acc_none",
      equippedAura: "aura_none",
      unlockedItems: ["hair_default", "outfit_explorer"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      level: 2,
      coins: 90,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 150,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack", updatedAt: now }));
});

test("Vocabulary and stages are strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocab").doc("word_1").set({
      userId: ALICE_UID,
      englishWord: "Adventure",
      arabicMeaning: "مغامرة",
      exampleSentence: "We started a new adventure.",
      stageNumber: 1,
      starterSample: false,
      correctCount: 0,
      incorrectCount: 0,
      masteryLevel: "NEW",
      nextReviewAtMs: Date.now(),
      lastReviewedAtMs: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("vocab").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vocab").get());

  // Reject extra @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vocab").doc("word_2").set({
      id: "word_2",
      userId: ALICE_UID,
      englishWord: "Journey",
      arabicMeaning: "رحلة",
      stageNumber: 1,
      masteryLevel: "NEW",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stages").doc("stage_1").set({
      userId: ALICE_UID,
      stageNumber: 1,
      titleAr: "غابة المفردات",
      worldKey: "FOREST",
      wordIds: ["word_1"],
      completedLessons: [],
      assessmentPassed: false,
      assessmentScore: 0,
      unlocked: true,
      rewardClaimed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stages").doc("stage_1").get());
});

test("Support tickets isolate students and allow verified admin replies only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("ticket_1").set({
      userId: ALICE_UID,
      studentName: "أحمد",
      subject: "مشكلة في رفع الملف",
      message: "لم أتمكن من قراءة ملف PDF.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("supportTickets").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("supportTickets").get());
  await assertFails(bobDb.collection("supportTickets").doc("ticket_1").get());
  await assertFails(spoofAdminDb.collection("supportTickets").doc("ticket_1").update({
    status: "REPLIED",
    adminReply: "Fake reply",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(adminDb.collection("supportTickets").doc("ticket_1").update({
    status: "REPLIED",
    adminReply: "تم التحقق من المشكلة، يرجى المحاولة مرة أخرى.",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Curricula can only be modified by verified admin and students read published only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("curricula").doc("curr_1").set({
      title: "الوحدة الأولى",
      description: "كلمات أساسية",
      published: true,
      wordsCount: 10,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("curricula").doc("curr_2").set({
      title: "منهج غير مصرح",
      published: true,
      wordsCount: 5,
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("curricula").where("published", "==", true).get());
  await assertFails(aliceDb.collection("curricula").get());
});

const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("practiceRecords").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      targetRole: "Software Engineer",
      dailyGoal: 5,
      currentStreak: 0,
      longestStreak: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update profile; ghost fields and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      targetRole: "Backend Engineer",
      dailyGoal: 10,
      currentStreak: 1,
      longestStreak: 1,
      lastPracticeDate: "2026-12-26",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      targetRole: "Full Stack Developer",
      dailyGoal: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create, list, and delete practiceRecords; invalid scores or cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceRecords").doc("rec_1").set({
      userId: ALICE_UID,
      recordType: "APTITUDE",
      category: "Quantitative",
      topicTitle: "Quantitative Quick Quiz",
      score: 80,
      totalItems: 5,
      correctItems: 4,
      durationSeconds: 120,
      feedbackSummary: "Strong speed on time-distance questions.",
      createdAt: now,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceRecords").get()
  );

  // Cross-user denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("practiceRecords").get()
  );

  // Ghost @DocumentId field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceRecords").doc("rec_bad_id").set({
      id: "rec_bad_id",
      userId: ALICE_UID,
      recordType: "INTERVIEW",
      category: "Java",
      topicTitle: "Bad",
      score: 50,
      totalItems: 1,
      correctItems: 1,
      durationSeconds: 10,
      createdAt: now,
    })
  );

  // Score out of bounds rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceRecords").doc("rec_bad_score").set({
      userId: ALICE_UID,
      recordType: "MOCK",
      category: "HR",
      topicTitle: "Bad Score",
      score: 120,
      totalItems: 1,
      correctItems: 1,
      durationSeconds: 10,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("practiceRecords").doc("rec_1").delete()
  );
});

test("Owner can manage bookmarks and coachMessages; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("int_java_01").set({
      userId: ALICE_UID,
      questionId: "int_java_01",
      questionType: "INTERVIEW",
      category: "Java",
      prompt: "Explain OOP pillars in Java.",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "Create a 7-day placement study plan for Java and SQL.",
      createdAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("coachMessages").get()
  );
});

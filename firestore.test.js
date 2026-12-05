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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wrong_questions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quiz_sessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chapter_stats").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("wrong_questions").doc("ch0_q0").set({
      userId: ALICE_UID,
      questionId: "ch0_q0",
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      questionIndex: 0,
      stem: "Test stem",
      lastSelectedIndex: 0,
      correctIndex: 1,
      wrongCount: 1,
      mastered: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid wrong_questions create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("wrong_questions").doc("ch0_q0");

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      questionId: "ch0_q0",
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      questionIndex: 0,
      stem: "细胞学说的创始人是",
      lastSelectedIndex: 0,
      correctIndex: 1,
      wrongCount: 1,
      mastered: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection (matches Kotlin repository observeWrongQuestions)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wrong_questions").get()
  );

  // Partial update when answered wrong again
  await assertSucceeds(
    docRef.update({
      lastSelectedIndex: 2,
      wrongCount: 2,
      mastered: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update when marked mastered
  await assertSucceeds(
    docRef.update({
      mastered: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field or immutable createdAt mutation
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wrong_questions").doc("ch0_q1").set({
      id: "ch0_q1",
      userId: ALICE_UID,
      questionId: "ch0_q1",
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      questionIndex: 1,
      stem: "Ghost id field",
      lastSelectedIndex: 0,
      correctIndex: 1,
      wrongCount: 1,
      mastered: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wrong_questions").doc("ch0_q2").set({
      userId: ALICE_UID,
      questionId: "ch0_q2",
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      questionIndex: 2,
      stem: "Future timestamp",
      lastSelectedIndex: 0,
      correctIndex: 1,
      wrongCount: 1,
      mastered: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Authenticated owner: valid quiz_sessions and chapter_stats succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const sessionRef = aliceDb.collection("users").doc(ALICE_UID).collection("quiz_sessions").doc("sess_1");
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      mode: "chapter",
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      totalCount: 11,
      correctCount: 9,
      accuracyPercent: 82,
      durationSeconds: 120,
      createdAt: now,
    })
  );

  // Sessions are immutable once created
  await assertFails(sessionRef.update({ correctCount: 11 }));

  // List sessions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_sessions").get()
  );

  const statRef = aliceDb.collection("users").doc(ALICE_UID).collection("chapter_stats").doc("ch_0");
  await assertSucceeds(
    statRef.set({
      userId: ALICE_UID,
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      answeredTotal: 11,
      correctTotal: 9,
      bestAccuracy: 82,
      lastAccuracy: 82,
      attemptCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    statRef.update({
      chapterTitle: "第一章 绪论",
      answeredTotal: 22,
      correctTotal: 19,
      bestAccuracy: 91,
      lastAccuracy: 91,
      attemptCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-bounds accuracy
  await assertFails(
    statRef.update({
      bestAccuracy: 105,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).collection("wrong_questions").doc("ch0_q0").set({
      userId: BOB_UID,
      questionId: "ch0_q0",
      chapterIndex: 0,
      chapterTitle: "第一章 绪论",
      questionIndex: 0,
      stem: "Bob's mistake",
      lastSelectedIndex: 0,
      correctIndex: 1,
      wrongCount: 1,
      mastered: false,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wrong_questions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wrong_questions").doc("ch0_q0").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wrong_questions").doc("ch0_q0").update({
    mastered: true,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("quiz_sessions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chapter_stats").get());
});

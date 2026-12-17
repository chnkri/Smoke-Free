const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_clearair_123";
const BOB_UID = "bob_clearair_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    quitStartEpochMs: Date.now() - 86400000,
    lastSmokeEpochMs: Date.now() - 3600000,
    baselineCigsPerDay: 15,
    dailyTargetCigs: 0,
    cigarettesPerPack: 20,
    packPriceCents: 1200,
    currencySymbol: "$",
    cravingsDefeated: 0,
    bestMiniGameScore: 0,
    motivationReason: "Breathe easier and feel stronger every day",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDailyLogPayload(dateKey, count = 2, ts = new Date(Date.now() - 2000)) {
  return {
    dateKey,
    count,
    lastTrigger: "Stress",
    createdAt: ts,
    updatedAt: ts,
  };
}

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

test("Unauthenticated user cannot read or write profiles, dailyLogs, or cravingWins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyLogs").doc("2026-12-16").set(
      validDailyLogPayload("2026-12-16")
    )
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cravingWins").get());
});

test("Owner can create and partially update QuitProfile while immutable and ghost fields are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Action 1: Update settings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      baselineCigsPerDay: 20,
      dailyTargetCigs: 5,
      packPriceCents: 1450,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Record latest smoke timestamp
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSmokeEpochMs: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action 3: Toolkit progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cravingsDefeated: 3,
      bestMiniGameScore: 42,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cravingsDefeated: 4,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("Owner can create, list, and update DailyLogs; invalid date keys and out-of-range counts fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs");

  // List empty subcollection succeeds
  await assertSucceeds(logsRef.get());

  // Valid create
  await assertSucceeds(
    logsRef.doc("2026-12-16").set(validDailyLogPayload("2026-12-16", 3, created))
  );

  // Valid partial update
  await assertSucceeds(
    logsRef.doc("2026-12-16").update({
      count: 4,
      lastTrigger: "Coffee",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mismatched dateKey vs document ID
  await assertFails(
    logsRef.doc("2026-12-15").set(validDailyLogPayload("2026-12-16", 1, created))
  );

  // Reject invalid date key format
  await assertFails(
    logsRef.doc("bad-date").set(validDailyLogPayload("bad-date", 1, created))
  );

  // Reject negative count
  await assertFails(
    logsRef.doc("2026-12-16").update({
      count: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    logsRef.doc("2026-12-14").set({
      id: "2026-12-14",
      ...validDailyLogPayload("2026-12-14", 0, created),
    })
  );
});

test("Owner can create and list CravingWins; updates are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const winsRef = aliceDb.collection("users").doc(ALICE_UID).collection("cravingWins");

  await assertSucceeds(
    winsRef.doc("win_1").set({
      toolUsed: "BREATHING",
      trigger: "Stress",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(winsRef.get());

  // Append-only: updates denied
  await assertFails(
    winsRef.doc("win_1").update({ trigger: "Tampered" })
  );

  // Invalid enum denied
  await assertFails(
    winsRef.doc("win_2").set({
      toolUsed: "UNKNOWN_TOOL",
      trigger: "Stress",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's profile, dailyLogs, or cravingWins", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("dailyLogs").doc("2026-12-16").set(
      validDailyLogPayload("2026-12-16", 5)
    );
    await db.collection("users").doc(BOB_UID).collection("cravingWins").doc("win_bob").set({
      toolUsed: "MINI_GAME",
      trigger: "After Meal",
      createdAt: new Date(Date.now() - 1000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      cravingsDefeated: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("dailyLogs").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("dailyLogs").doc("2026-12-16").get()
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("cravingWins").get());
});

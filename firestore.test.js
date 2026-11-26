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

test("Unauthenticated user: cannot read or write tier_progress or sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tier_progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").set({
      userId: ALICE_UID,
      tierId: "AGES_3_5",
      unlockedLevel: 1,
      highScore: 0,
      bestStreak: 0,
      l1Stars: 0,
      l2Stars: 0,
      l3Stars: 0,
      l4Stars: 0,
      l5Stars: 0,
      gamesPlayed: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid TierProgress create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_6_13").set({
      userId: ALICE_UID,
      tierId: "AGES_6_13",
      unlockedLevel: 1,
      highScore: 120,
      bestStreak: 5,
      l1Stars: 2,
      l2Stars: 0,
      l3Stars: 0,
      l4Stars: 0,
      l5Stars: 0,
      gamesPlayed: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_6_13").update({
      unlockedLevel: 2,
      highScore: 240,
      bestStreak: 8,
      l1Stars: 3,
      gamesPlayed: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List subcollection succeeds for owner even when empty or populated
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tier_progress").get()
  );
});

test("Rejects ghost fields, @DocumentId id key, future timestamp, and invalid bounds on TierProgress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject unexpected @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").set({
      id: "AGES_3_5",
      userId: ALICE_UID,
      tierId: "AGES_3_5",
      unlockedLevel: 1,
      highScore: 0,
      bestStreak: 0,
      l1Stars: 0,
      l2Stars: 0,
      l3Stars: 0,
      l4Stars: 0,
      l5Stars: 0,
      gamesPlayed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range unlockedLevel (6)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").set({
      userId: ALICE_UID,
      tierId: "AGES_3_5",
      unlockedLevel: 6,
      highScore: 0,
      bestStreak: 0,
      l1Stars: 0,
      l2Stars: 0,
      l3Stars: 0,
      l4Stars: 0,
      l5Stars: 0,
      gamesPlayed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").set({
      userId: ALICE_UID,
      tierId: "AGES_3_5",
      unlockedLevel: 1,
      highScore: 0,
      bestStreak: 0,
      l1Stars: 0,
      l2Stars: 0,
      l3Stars: 0,
      l4Stars: 0,
      l5Stars: 0,
      gamesPlayed: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner: valid GameSession create succeeds and update is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_001").set({
      userId: ALICE_UID,
      tierId: "AGES_13_18",
      level: 3,
      score: 420,
      correctCount: 14,
      totalAnswered: 16,
      bestStreak: 7,
      starsEarned: 3,
      createdAt: created,
    })
  );

  // Sessions are immutable
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_001").update({
      score: 9999,
    })
  );

  // Owner query matching Kotlin repository (.orderBy("createdAt", DESCENDING).limit(20))
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").orderBy("createdAt", "desc").limit(20).get()
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's progress or sessions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").set({
      userId: ALICE_UID,
      tierId: "AGES_3_5",
      unlockedLevel: 2,
      highScore: 180,
      bestStreak: 6,
      l1Stars: 3,
      l2Stars: 1,
      l3Stars: 0,
      l4Stars: 0,
      l5Stars: 0,
      gamesPlayed: 3,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tier_progress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tier_progress").doc("AGES_3_5").update({
      highScore: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("hijack_1").set({
      userId: ALICE_UID,
      tierId: "AGES_3_5",
      level: 1,
      score: 100,
      correctCount: 5,
      totalAnswered: 5,
      bestStreak: 5,
      starsEarned: 2,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

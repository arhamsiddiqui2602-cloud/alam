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

function validUserProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Jewel Master",
    highestUnlockedLevel: 1,
    totalScore: 0,
    bestClassicScore: 0,
    bestBlitzScore: 0,
    bestZenScore: 0,
    totalGemsCleared: 0,
    bestCombo: 0,
    coins: 50,
    soundEnabled: true,
    hapticsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write profiles, levels, or runs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("levelProgress").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("gameRuns").get()
  );
});

test("Authenticated owner: valid UserProfile create & partial update succeed; ghost/immutable writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      highestUnlockedLevel: 2,
      totalScore: 3821,
      bestClassicScore: 3821,
      totalGemsCleared: 74,
      bestCombo: 4,
      coins: 90,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 100,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated user: cannot read, create, or update another user's profile or subcollections", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID, created));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("levelProgress")
      .doc("level_1")
      .set({
        levelNumber: 1,
        bestScore: 1500,
        stars: 2,
        completed: true,
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ coins: 9999, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("levelProgress").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("gameRuns").get()
  );
});

test("Authenticated owner: levelProgress & gameRuns create, query, and immutability rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create levelProgress
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("levelProgress")
      .doc("level_1")
      .set({
        levelNumber: 1,
        bestScore: 2200,
        stars: 3,
        completed: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Update levelProgress mutable fields
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("levelProgress")
      .doc("level_1")
      .update({
        bestScore: 3100,
        stars: 3,
        completed: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject levelNumber > 15 or stars > 3
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("levelProgress")
      .doc("level_99")
      .set({
        levelNumber: 99,
        bestScore: 100,
        stars: 4,
        completed: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List own levelProgress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelProgress").get()
  );

  // Create immutable gameRun (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameRuns").doc("run_001").set({
      mode: "CLASSIC",
      levelNumber: 1,
      score: 3821,
      starsEarned: 3,
      gemsCleared: 82,
      maxCombo: 4,
      specialGemsCreated: 3,
      createdAt: created,
    })
  );

  // Reject extra `id` field in gameRun
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameRuns").doc("run_002").set({
      id: "run_002",
      mode: "CLASSIC",
      levelNumber: 1,
      score: 1200,
      starsEarned: 1,
      gemsCleared: 30,
      maxCombo: 2,
      specialGemsCreated: 0,
      createdAt: created,
    })
  );

  // Reject updating an immutable gameRun
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRuns")
      .doc("run_001")
      .update({ score: 999999 })
  );

  // List own gameRuns ordered by createdAt desc
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gameRuns")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );
});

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

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Alice",
    coins: 150,
    bestRogueScore: 0,
    bestRogueFloor: 0,
    totalWins: 0,
    totalGames: 0,
    unlockedBoardSkins: ["obsidian_slate"],
    unlockedPieceSkins: ["tournament_disc"],
    equippedBoardSkin: "obsidian_slate",
    equippedPieceSkin: "tournament_disc",
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user denied on all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("leaderboard").where("mode", "==", "ROGUELIKE").get());
});

test("Owner can create and partially update profile; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 400,
      unlockedBoardSkins: ["obsidian_slate", "classic_walnut"],
      equippedBoardSkin: "classic_walnut",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp & ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 500,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 0, updatedAt: ts }));
});

test("Owner match history is create-only and isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set({
      userId: ALICE_UID,
      mode: "ROGUELIKE",
      outcome: "WIN",
      score: 1200,
      floor: 2,
      coinsEarned: 110,
      captures: 8,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").update({ score: 99999 })
  );
});

test("Leaderboard enforces mode query, owner writes, and monotonic score updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const entryId = `${ALICE_UID}_ROGUELIKE`;

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(entryId).set({
      userId: ALICE_UID,
      displayName: "Alice",
      mode: "ROGUELIKE",
      score: 1000,
      floor: 2,
      wins: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid higher-score update
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(entryId).update({
      displayName: "Alice",
      score: 2500,
      floor: 4,
      wins: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject lower score tampering
  await assertFails(
    aliceDb.collection("leaderboard").doc(entryId).update({
      score: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject spoofing another user's entry
  await assertFails(
    bobDb.collection("leaderboard").doc(entryId).update({
      score: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mismatched entryId
  await assertFails(
    bobDb.collection("leaderboard").doc("spoofed_id").set({
      userId: BOB_UID,
      displayName: "Bob",
      mode: "ROGUELIKE",
      score: 500,
      floor: 1,
      wins: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matching Kotlin client succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("leaderboard").where("mode", "==", "ROGUELIKE").get());
  await assertFails(bobDb.collection("leaderboard").get());

  // Display name-only sync update keeps score intact and succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(entryId).update({
      displayName: "Alice the Undying",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Account deletion allows owners to erase all data and denies cross-user deletes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const entryId = `${ALICE_UID}_ROGUELIKE`;

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_del").set({
      userId: ALICE_UID,
      mode: "ROGUELIKE",
      outcome: "WIN",
      score: 900,
      floor: 1,
      coinsEarned: 60,
      captures: 6,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(entryId).set({
      userId: ALICE_UID,
      displayName: "Alice",
      mode: "ROGUELIKE",
      score: 900,
      floor: 1,
      wins: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user deletion must be denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_del").delete());
  await assertFails(bobDb.collection("leaderboard").doc(entryId).delete());

  // Owner deletion succeeds across all collections
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_del").delete());
  await assertSucceeds(aliceDb.collection("leaderboard").doc(entryId).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Cloud save snapshot enforces strict owner isolation, fixed doc ID, and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 5000);
  const saveRef = (db) => db.collection("users").doc(ALICE_UID).collection("cloudSave").doc("latest");

  const validPayload = {
    userId: ALICE_UID,
    savedAtMillis: Date.now() - 5000,
    displayName: "Alice",
    coins: 250,
    bestRogueFloor: 6,
    totalWins: 12,
    payloadJson: JSON.stringify({ format: "rogue_checkers_account_cache", version: 1, stores: {} }),
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated and cross-user reads/writes denied
  await assertFails(saveRef(unauthDb).get());
  await assertFails(saveRef(unauthDb).set(validPayload));
  await assertFails(saveRef(bobDb).get());
  await assertFails(saveRef(bobDb).set(validPayload));

  // Owner create and get succeed
  await assertSucceeds(saveRef(aliceDb).set(validPayload));
  await assertSucceeds(saveRef(aliceDb).get());

  // List denied and non-'latest' doc ID denied
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("cloudSave").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudSave").doc("other").set(validPayload)
  );

  // Partial update preserving immutable createdAt & userId succeeds
  await assertSucceeds(
    saveRef(aliceDb).update({
      savedAtMillis: Date.now() - 1000,
      coins: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost fields, future timestamps, and immutable field mutation
  await assertFails(
    saveRef(aliceDb).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    saveRef(aliceDb).update({
      coins: 999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    saveRef(aliceDb).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user delete denied; owner delete succeeds
  await assertFails(saveRef(bobDb).delete());
  await assertSucceeds(saveRef(aliceDb).delete());
});



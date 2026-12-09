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

function validProfilePayload(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    hunterName: "Shadow Rookie",
    level: 1,
    currentXp: 40,
    totalXp: 40,
    weeklyXp: 40,
    coins: 20,
    streakDays: 1,
    strength: 10,
    agility: 10,
    vitality: 10,
    endurance: 10,
    perception: 10,
    availableStatPoints: 0,
    equippedTitle: "Awakened Novice",
    unlockedTitlesCsv: "Awakened Novice",
    weeklyGoalDays: 4,
    todaySteps: 1200,
    weeklySteps: 5400,
    characterClass: "MONARCH",
    auraKey: "CYAN",
    hairStyle: "SPIKED",
    hairColorKey: "MIDNIGHT",
    skinToneKey: "FAIR",
    weaponKey: "FISTS",
    unlockedGearCsv: "FISTS,DAGGERS",
    hasChosenHero: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validCardPayload(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    hunterName: "Shadow Rookie",
    level: 3,
    rank: "D",
    weeklyXp: 350,
    totalXp: 700,
    streakDays: 2,
    weeklyWorkouts: 3,
    todaySteps: 4500,
    characterClass: "MONARCH",
    auraKey: "CYAN",
    hairStyle: "SPIKED",
    hairColorKey: "MIDNIGHT",
    skinToneKey: "FAIR",
    weaponKey: "DAGGERS",
    createdAt: now,
    updatedAt: now,
  };
}

function validWorkoutPayload(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    exerciseName: "Bench Press",
    category: "Strength (Push)",
    sets: 3,
    reps: 10,
    weightLbs: 135,
    durationMinutes: 25,
    notes: "Felt strong",
    xpEarned: 136,
    coinsEarned: 40,
    statType: "STR",
    statGain: 2,
    dateKey: "2026-12-08",
    weekKey: "2026-W50",
    createdAt: now,
    updatedAt: now,
  };
}

function validRivalPayload(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    name: "Wife",
    relationshipTag: "Wife",
    hunterCode: "SOLOFIT1:abc",
    rivalUid: BOB_UID,
    level: 4,
    rank: "D",
    weeklyXp: 500,
    totalXp: 900,
    streakDays: 3,
    weeklyWorkouts: 3,
    questsCompleted: 2,
    challengeGoalXp: 1000,
    pinned: true,
    characterClass: "VALKYRIE",
    auraKey: "VIOLET",
    hairStyle: "TWINTAILS",
    hairColorKey: "SILVER",
    skinToneKey: "FAIR",
    weaponKey: "DAGGERS",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("hunter_cards").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rivals").get());
});

test("Owner can create, read, and update HunterCloudProfile; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: 2,
      weeklyXp: 180,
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

  // Reject cross-user access & list scraping
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Workouts and Rivals subcollections enforce strict owner isolation and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceWorkouts = aliceDb.collection("users").doc(ALICE_UID).collection("workouts");
  const aliceRivals = aliceDb.collection("users").doc(ALICE_UID).collection("rivals");

  await assertSucceeds(aliceWorkouts.doc("w_1").set(validWorkoutPayload(ALICE_UID)));
  await assertSucceeds(aliceWorkouts.get());

  await assertSucceeds(aliceRivals.doc("r_1").set(validRivalPayload(ALICE_UID)));
  await assertSucceeds(aliceRivals.get());
  await assertSucceeds(
    aliceRivals.doc("r_1").update({
      weeklyXp: 650,
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId "id" key injection
  await assertFails(
    aliceWorkouts.doc("w_2").set({
      ...validWorkoutPayload(ALICE_UID),
      id: "w_2",
    })
  );

  // Reject Bob reading/writing Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rivals").doc("r_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rivals").doc("r_2").set(validRivalPayload(BOB_UID))
  );
});

test("PublicHunterCard allows exact-UID get for rival sync but forbids list scraping & cross-user writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("hunter_cards").doc(ALICE_UID).set(validCardPayload(ALICE_UID)));
  // Bob can read Alice's specific card by exact UID
  await assertSucceeds(bobDb.collection("hunter_cards").doc(ALICE_UID).get());
  // Bob cannot list/scrape all hunter_cards
  await assertFails(bobDb.collection("hunter_cards").get());
  // Bob cannot modify Alice's card
  await assertFails(
    bobDb.collection("hunter_cards").doc(ALICE_UID).update({
      weeklyXp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Future timestamp rejected
  await assertFails(
    bobDb.collection("hunter_cards").doc(BOB_UID).set(
      validCardPayload(BOB_UID, new Date(Date.now() + 60000))
    )
  );
});

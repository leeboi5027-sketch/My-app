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
const CHARLIE_UID = "charlie_789";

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
    bodyType: "BOY",
    headgearKey: "VISOR",
    auraKey: "CYAN",
    hairStyle: "SPIKED",
    hairColorKey: "MIDNIGHT",
    skinToneKey: "FAIR",
    weaponKey: "FISTS",
    unlockedGearCsv: "FISTS,DAGGERS",
    hasChosenHero: true,
    lastClassChangeAtMs: 0,
    myFriendCode: "SOLO-A1B2-C3D4-E5F6-G7H8",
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
    weeklySteps: 28500,
    friendCode: "SOLO-A1B2-C3D4-E5F6-G7H8",
    characterClass: "MONARCH",
    bodyType: "BOY",
    headgearKey: "NONE",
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
    name: "Alex",
    relationshipTag: "Friend",
    hunterCode: "SOLO-B2C3-D4E5-F6G7-H8J9",
    rivalUid: BOB_UID,
    level: 4,
    rank: "D",
    weeklyXp: 500,
    totalXp: 900,
    streakDays: 3,
    weeklyWorkouts: 3,
    todaySteps: 6200,
    weeklySteps: 34100,
    questsCompleted: 2,
    challengeGoalXp: 1000,
    pinned: true,
    characterClass: "VALKYRIE",
    bodyType: "GIRL",
    headgearKey: "HEADBAND",
    auraKey: "VIOLET",
    hairStyle: "TWINTAILS",
    hairColorKey: "SILVER",
    skinToneKey: "FAIR",
    weaponKey: "DAGGERS",
    createdAt: now,
    updatedAt: now,
  };
}

function validFriendRequestPayload(senderUid, recipientUid, now = new Date(Date.now() - 5000)) {
  return {
    senderUid,
    recipientUid,
    senderName: "Shadow Rookie",
    senderLevel: 3,
    senderRank: "D",
    senderCharacterClass: "MONARCH",
    senderAuraKey: "CYAN",
    senderFriendCode: "SOLO-A1B2-C3D4-E5F6-G7H8",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  };
}

function validGroupPayload(creatorUid, memberUids, now = new Date(Date.now() - 5000)) {
  return {
    creatorUid,
    name: "Morning Step Squad",
    description: "Weekly 50k steps challenge crew",
    inviteCode: "GRP-8K4M-P2X9-Q7W3",
    memberUids,
    createdAt: now,
    updatedAt: now,
  };
}

function validCompetitionPayload(creatorUid, memberUids, now = new Date(Date.now() - 5000)) {
  const start = Date.now() - 10000;
  return {
    creatorUid,
    title: "Weekly Steps Showdown",
    metricType: "MOST_STEPS",
    timeframe: "WEEKLY",
    targetValue: 70000,
    groupId: "grp_1",
    groupName: "Morning Step Squad",
    inviteCode: "CMP-7M3N-K9P2-X4R8",
    memberUids,
    startsAtMs: start,
    endsAtMs: start + 7 * 24 * 3600 * 1000,
    status: "ACTIVE",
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
  await assertFails(unauthDb.collection("friend_codes").doc("SOLO-A1B2-C3D4-E5F6-G7H8").get());
  await assertFails(unauthDb.collection("friend_requests").get());
  await assertFails(unauthDb.collection("groups").get());
  await assertFails(unauthDb.collection("competitions").get());
});

test("Owner can create, read, and update HunterCloudProfile; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      level: 2,
      weeklyXp: 180,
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
      weeklySteps: 41000,
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rivals").doc("r_1").get());
});

test("PublicHunterCard and FriendCodeLookup enforce exact-key lookup and block scraping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(aliceDb.collection("hunter_cards").doc(ALICE_UID).set(validCardPayload(ALICE_UID, now)));
  await assertSucceeds(bobDb.collection("hunter_cards").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("hunter_cards").get());

  await assertSucceeds(
    aliceDb.collection("friend_codes").doc("SOLO-A1B2-C3D4-E5F6-G7H8").set({
      userId: ALICE_UID,
      hunterName: "Shadow Rookie",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("friend_codes").doc("SOLO-A1B2-C3D4-E5F6-G7H8").get());
  await assertFails(bobDb.collection("friend_codes").get());
  await assertFails(
    bobDb.collection("friend_codes").doc("SOLO-A1B2-C3D4-E5F6-G7H8").update({
      hunterName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Mutual FriendRequests let sender invite and recipient accept while blocking third parties", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const reqId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set(validFriendRequestPayload(ALICE_UID, BOB_UID))
  );

  // Bob queries his incoming requests and sees Alice!
  await assertSucceeds(
    bobDb.collection("friend_requests").where("recipientUid", "==", BOB_UID).get()
  );

  // Charlie cannot read or list Alice->Bob request
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());
  await assertFails(charlieDb.collection("friend_requests").get());

  // Bob accepts the request
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Groups and Competitions allow member queries, self-join, and block non-member/terminal tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set(validGroupPayload(ALICE_UID, [ALICE_UID, BOB_UID], now))
  );
  await assertSucceeds(
    aliceDb.collection("group_invites").doc("GRP-8K4M-P2X9-Q7W3").set({
      groupId: "grp_1",
      groupName: "Morning Step Squad",
      creatorUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob is a member and sees the group immediately via array-contains query
  await assertSucceeds(
    bobDb.collection("groups").where("memberUids", "array-contains", BOB_UID).get()
  );
  // Charlie cannot list groups or invites without exact code
  await assertFails(charlieDb.collection("groups").get());
  await assertFails(charlieDb.collection("group_invites").get());

  // Charlie looks up invite code and adds ONLY himself to the group
  await assertSucceeds(charlieDb.collection("group_invites").doc("GRP-8K4M-P2X9-Q7W3").get());
  await assertSucceeds(
    charlieDb.collection("groups").doc("grp_1").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Charlie cannot rename the group
  await assertFails(
    charlieDb.collection("groups").doc("grp_1").update({
      name: "Hijacked Squad",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice creates a Weekly Steps Competition for the squad
  await assertSucceeds(
    aliceDb.collection("competitions").doc("cmp_1").set(
      validCompetitionPayload(ALICE_UID, [ALICE_UID, BOB_UID], now)
    )
  );
  await assertSucceeds(
    bobDb.collection("competitions").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Creator marks competition COMPLETED; terminal state locks further edits
  await assertSucceeds(
    aliceDb.collection("competitions").doc("cmp_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("competitions").doc("cmp_1").update({
      title: "Mutated After Finish",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Legacy profile and rival docs without bodyType/headgearKey can be updated safely", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const legacyProfile = validProfilePayload(ALICE_UID, now);
    delete legacyProfile.bodyType;
    delete legacyProfile.headgearKey;
    await db.collection("users").doc(ALICE_UID).set(legacyProfile);

    const legacyRival = validRivalPayload(ALICE_UID, now);
    delete legacyRival.bodyType;
    delete legacyRival.headgearKey;
    await db.collection("users").doc(ALICE_UID).collection("rivals").doc("r_1").set(legacyRival);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bodyType: "GIRL",
      headgearKey: "VISOR",
      todaySteps: 4200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rivals").doc("r_1").update({
      bodyType: "BOY",
      headgearKey: "HEADBAND",
      weeklyXp: 820,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Life goals enforce strict owner isolation and field validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const validGoal = {
    userId: ALICE_UID,
    title: "Quit Drinking",
    category: "Sobriety",
    goalType: "ABSTINENCE",
    motivationNote: "Sharper mind and better mornings",
    streakDays: 14,
    bestStreakDays: 14,
    totalCleanDays: 20,
    cravingsResisted: 5,
    lastCheckInDateKey: "2026-12-09",
    lastSlipDateKey: "",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("life_goals").doc("lg_1").set(validGoal));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("life_goals").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("life_goals").doc("lg_1").update({
      streakDays: 15,
      bestStreakDays: 15,
      totalCleanDays: 21,
      cravingsResisted: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("life_goals").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("life_goals").doc("lg_bad").set({
      ...validGoal,
      streakDays: 99999,
    })
  );
});

test("Duel channels, leader emotes, and group messages isolate non-participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const channelId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("duel_channels").doc(channelId).set({
      participantUids: [ALICE_UID, BOB_UID],
      lastMessage: "Crown emote sent! Try to catch up!",
      lastSenderUid: ALICE_UID,
      lastSenderName: "Shadow Rookie",
      lastType: "EMOTE",
      lastEmoteKey: "CROWN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("duel_channels").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("duel_channels").doc(channelId).collection("messages").doc("m_1").set({
      senderUid: BOB_UID,
      senderName: "Alex",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Respect! Coming for #1 tonight!",
      messageType: "TRASH_TALK",
      emoteKey: "",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("duel_channels").doc(channelId).collection("messages")
      .where("participantUids", "array-contains", ALICE_UID)
      .get()
  );

  // Charlie cannot read or write to Alice & Bob's duel channel or group messages
  await assertFails(charlieDb.collection("duel_channels").doc(channelId).get());
  await assertFails(charlieDb.collection("duel_channels").doc(channelId).collection("messages").get());
  await assertFails(
    charlieDb.collection("duel_channels").doc(channelId).collection("messages").doc("m_hack").set({
      senderUid: CHARLIE_UID,
      senderName: "Charlie",
      participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      text: "Intruder",
      messageType: "CHAT",
      emoteKey: "",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_chat").set(validGroupPayload(ALICE_UID, [ALICE_UID, BOB_UID], now))
  );
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_chat").collection("messages").doc("gm_1").set({
      senderUid: ALICE_UID,
      senderName: "Shadow Rookie",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Squad run at 6 PM!",
      messageType: "MOTIVATE",
      emoteKey: "FLEX",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_chat").collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
});


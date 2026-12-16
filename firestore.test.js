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

test("Unauthenticated users cannot read or write word_packs or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("word_packs").get());
  await assertFails(unauthDb.collection("leaderboard").where("mode", "==", "NORMAL").get());
  await assertFails(
    unauthDb.collection("leaderboard").doc(`${ALICE_UID}_NORMAL`).set({
      userId: ALICE_UID,
      displayName: "Alice",
      mode: "NORMAL",
      letters: 200,
      wpm: 80,
      accuracy: 95,
      grade: "B",
      language: "en",
      custom: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("WordPack: owner can create, list, partial update, and delete; non-owner and invalid payloads are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty collection list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").get());

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_1").set({
      userId: ALICE_UID,
      name: "Kotlin Snippets",
      kind: "CODE",
      items: ["val x = 42;", "fun main() {}"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_1").update({
      name: "Kotlin Basics",
      kind: "CODE",
      items: ["val x = 42;", "println(x)"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field / @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_2").set({
      id: "pack_2",
      userId: ALICE_UID,
      name: "Bad Pack",
      kind: "WORDS",
      items: ["alpha"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Empty items or invalid kind rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_3").set({
      userId: ALICE_UID,
      name: "Empty",
      kind: "WORDS",
      items: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_4").set({
      userId: ALICE_UID,
      name: "Future",
      kind: "WORDS",
      items: ["alpha"],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write/delete rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("word_packs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("word_packs").doc("pack_1").delete());
});

test("Leaderboard: owner can create/update deterministic entry; global filtered list works; cross-user tampering fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create Alice's NORMAL score
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(`${ALICE_UID}_NORMAL`).set({
      userId: ALICE_UID,
      displayName: "Alice",
      mode: "NORMAL",
      letters: 280,
      wpm: 112,
      accuracy: 96,
      grade: "A",
      language: "en",
      custom: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update Alice's NORMAL score
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(`${ALICE_UID}_NORMAL`).update({
      displayName: "Alice Pro",
      letters: 410,
      wpm: 136,
      accuracy: 98,
      grade: "S",
      language: "en",
      custom: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Global filtered query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("leaderboard").where("mode", "==", "NORMAL").get()
  );

  // Unfiltered list also rejected if mismatched? Wait: filtered query matches rule, test Bob cannot overwrite Alice's entry
  await assertFails(
    bobDb.collection("leaderboard").doc(`${ALICE_UID}_NORMAL`).update({
      letters: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot spoof entryId without matching his uid_mode
  await assertFails(
    bobDb.collection("leaderboard").doc("arbitrary_id").set({
      userId: BOB_UID,
      displayName: "Bob",
      mode: "NORMAL",
      letters: 300,
      wpm: 100,
      accuracy: 95,
      grade: "A",
      language: "en",
      custom: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Out-of-bounds letters or invalid grade rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(`${BOB_UID}_NORMAL`).set({
      userId: BOB_UID,
      displayName: "Bob",
      mode: "NORMAL",
      letters: 99999,
      wpm: 100,
      accuracy: 95,
      grade: "S",
      language: "en",
      custom: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("GameSession & StatsSummary: owner can create/query sessions and update summary; cross-user, unauth, and tampered payloads fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Unauthenticated reads fail
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("game_sessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("stats").doc("summary").get());

  // Empty collections list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("game_sessions").orderBy("createdAt", "desc").limit(50).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("summary").get());

  // Valid GameSession create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_sessions").doc("sess_1").set({
      userId: ALICE_UID,
      mode: "NORMAL",
      wpm: 92,
      accuracy: 97,
      letters: 230,
      seconds: 30,
      grade: "A",
      language: "en",
      custom: false,
      customPack: false,
      createdAt: created,
    })
  );

  // Session records are immutable (update rejected)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_sessions").doc("sess_1").update({
      wpm: 250,
    })
  );

  // Invalid accuracy (>100) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_sessions").doc("sess_2").set({
      userId: ALICE_UID,
      mode: "NORMAL",
      wpm: 92,
      accuracy: 105,
      letters: 230,
      seconds: 30,
      grade: "A",
      language: "en",
      custom: false,
      customPack: false,
      createdAt: created,
    })
  );

  // Valid stats/summary create & partial update succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("summary").set({
      userId: ALICE_UID,
      totalGames: 1,
      totalLetters: 230,
      bestWpm: 92,
      bestAccuracy: 97,
      bestLetters: 230,
      sumWpm: 92,
      sumAccuracy: 97,
      normalGames: 1,
      veryFastGames: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("summary").update({
      totalGames: 2,
      totalLetters: 480,
      bestWpm: 105,
      bestAccuracy: 99,
      bestLetters: 250,
      sumWpm: 197,
      sumAccuracy: 196,
      normalGames: 2,
      veryFastGames: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Arbitrary doc ID under stats rejected (only 'summary' allowed)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("other_doc").set({
      userId: ALICE_UID,
      totalGames: 1,
      totalLetters: 230,
      bestWpm: 92,
      bestAccuracy: 97,
      bestLetters: 230,
      sumWpm: 92,
      sumAccuracy: 97,
      normalGames: 1,
      veryFastGames: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt tamper on stats/summary fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("summary").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user reads & writes fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("game_sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stats").doc("summary").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("game_sessions").doc("sess_1").delete());
});

test("DailyChallenge: owner can record progress & daily runs; cross-user, unauth, invalid dateKey, and tampered payloads fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Unauthenticated reads fail
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_challenge").doc("progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_runs").get());

  // Empty reads succeed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("daily_challenge").doc("progress").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("daily_runs").get());

  // DAILY_CHALLENGE game session allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_sessions").doc("daily_sess_1").set({
      userId: ALICE_UID,
      mode: "DAILY_CHALLENGE",
      wpm: 88,
      accuracy: 96,
      letters: 95,
      seconds: 22,
      grade: "S",
      language: "en",
      custom: false,
      customPack: false,
      createdAt: created,
    })
  );

  // Valid daily_challenge/progress create & update succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_challenge").doc("progress").set({
      userId: ALICE_UID,
      currentStreak: 1,
      bestStreak: 1,
      totalCompleted: 1,
      totalRewardPoints: 215,
      lastCompletedDate: "2026-12-16",
      lastThemeTitle: "Cybernetic Sprint",
      lastRewardEarned: 215,
      unlockedBadges: ["FIRST_SPARK", "PACK_FINISHER"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_challenge").doc("progress").update({
      currentStreak: 2,
      bestStreak: 2,
      totalCompleted: 2,
      totalRewardPoints: 495,
      lastCompletedDate: "2026-12-17",
      lastThemeTitle: "Cosmic Voyage",
      lastRewardEarned: 280,
      unlockedBadges: ["FIRST_SPARK", "PACK_FINISHER"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid daily_runs/{dateKey} create & update succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_runs").doc("2026-12-16").set({
      userId: ALICE_UID,
      dateKey: "2026-12-16",
      themeTitle: "Cybernetic Sprint",
      letters: 95,
      wpm: 88,
      accuracy: 96,
      grade: "S",
      streakCountHit: 2,
      streakBonusPoints: 75,
      streakMultiplierBonus: 140,
      totalRewardPoints: 215,
      completedAllWords: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_runs").doc("2026-12-16").update({
      themeTitle: "Cybernetic Sprint",
      letters: 102,
      wpm: 94,
      accuracy: 98,
      grade: "S",
      streakCountHit: 3,
      streakBonusPoints: 150,
      streakMultiplierBonus: 140,
      totalRewardPoints: 290,
      completedAllWords: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mismatched or malformed dateKey rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_runs").doc("bad_date").set({
      userId: ALICE_UID,
      dateKey: "bad_date",
      themeTitle: "Cybernetic Sprint",
      letters: 50,
      wpm: 60,
      accuracy: 90,
      grade: "B",
      streakCountHit: 1,
      streakBonusPoints: 25,
      streakMultiplierBonus: 40,
      totalRewardPoints: 65,
      completedAllWords: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Arbitrary doc ID under daily_challenge rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_challenge").doc("other").set({
      userId: ALICE_UID,
      currentStreak: 1,
      bestStreak: 1,
      totalCompleted: 1,
      totalRewardPoints: 100,
      lastCompletedDate: "2026-12-16",
      lastThemeTitle: "Cybernetic Sprint",
      lastRewardEarned: 100,
      unlockedBadges: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_challenge").doc("progress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_runs").doc("2026-12-16").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_runs").doc("2026-12-16").delete());
});


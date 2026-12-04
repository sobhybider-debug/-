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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard").where("banned", "==", false).get());
  await assertFails(unauthDb.collection("rooms").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("questions").where("approved", "==", true).get());
  await assertFails(unauthDb.collection("announcements").where("active", "==", true).get());
});

test("User profile creation, partial update, cross-user isolation, and anti-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "أحمد_الذكي",
      avatarId: "avatar_brain",
      country: "EG",
      xp: 0,
      level: 1,
      totalPoints: 0,
      weeklyPoints: 0,
      monthlyPoints: 0,
      wins: 0,
      losses: 0,
      matchesPlayed: 0,
      correctAnswers: 0,
      totalAnswers: 0,
      bestStreak: 0,
      dailyStreak: 1,
      lastLoginDay: "2026-12-04",
      banned: false,
      blockedUids: [],
      unlockedBadges: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      level: 2,
      totalPoints: 450,
      updatedAt: pastTime(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ xp: 9999, updatedAt: pastTime(500) }));

  // Match history subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set({
      mode: "solo",
      score: 450,
      correctCount: 9,
      totalQuestions: 10,
      maxStreak: 5,
      won: true,
      xpEarned: 120,
      createdAt: pastTime(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
});

test("Leaderboard filtered query succeeds; unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "أحمد_الذكي",
      avatarId: "avatar_brain",
      country: "EG",
      xp: 120,
      level: 2,
      totalPoints: 450,
      weeklyPoints: 450,
      monthlyPoints: 450,
      wins: 3,
      losses: 1,
      matchesPlayed: 4,
      correctAnswers: 32,
      totalAnswers: 40,
      bestStreak: 7,
      online: true,
      banned: false,
      updatedAt: pastTime(1000),
    })
  );

  await assertSucceeds(bobDb.collection("leaderboard").where("banned", "==", false).get());
  await assertFails(bobDb.collection("leaderboard").get());
});

test("Multiplayer rooms, join, player sync, chat, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_abc").set({
      hostUid: ALICE_UID,
      roomCode: "IQ8842",
      mode: "group",
      isPublic: true,
      allowJoin: true,
      status: "waiting",
      maxPlayers: 8,
      questionCount: 10,
      categories: ["science", "logic"],
      difficulties: ["easy", "medium"],
      timeLimitSec: 20,
      pointsMode: "speed",
      currentQuestionIndex: 0,
      questionIds: ["q_1", "q_2"],
      memberUids: [ALICE_UID],
      spectatorUids: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob queries public rooms
  await assertSucceeds(bobDb.collection("rooms").where("isPublic", "==", true).get());
  // Unfiltered rooms list fails
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_abc").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTime(5000),
    })
  );

  // Bob creates player doc
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_abc").collection("players").doc(BOB_UID).set({
      roomId: "room_abc",
      userId: BOB_UID,
      username: "سارة",
      avatarId: "avatar_star",
      ready: true,
      score: 0,
      currentAnswerIndex: -1,
      lastQuestionAnswered: -1,
      streak: 0,
      correctCount: 0,
      kicked: false,
      joinedAt: pastTime(4000),
      updatedAt: pastTime(4000),
    })
  );

  // Bob queries players aligned with rule
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_abc").collection("players").where("roomId", "==", "room_abc").get()
  );

  // Bob sends chat message
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_abc").collection("messages").doc("msg_1").set({
      roomId: "room_abc",
      senderId: BOB_UID,
      senderName: "سارة",
      senderAvatar: "avatar_star",
      text: "بالتوفيق للجميع!",
      reaction: "🔥",
      createdAt: pastTime(3000),
    })
  );

  // Host finishes room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_abc").update({
      status: "finished",
      winnerUid: ALICE_UID,
      updatedAt: pastTime(2000),
    })
  );

  // Terminal state lock: non-admin cannot mutate finished room
  await assertFails(
    aliceDb.collection("rooms").doc("room_abc").update({
      status: "playing",
      updatedAt: pastTime(1000),
    })
  );
});

test("Friend requests and matchmaking queue isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("req_1").set({
      fromUid: ALICE_UID,
      fromUsername: "أحمد",
      fromAvatarId: "avatar_brain",
      toUid: BOB_UID,
      toUsername: "سارة",
      status: "pending",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    })
  );

  await assertSucceeds(
    bobDb.collection("friend_requests").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("friend_requests").get());

  await assertSucceeds(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: pastTime(2000),
    })
  );

  // Matchmaking queue
  await assertSucceeds(
    aliceDb.collection("matchmaking_queue").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "أحمد",
      avatarId: "avatar_brain",
      level: 2,
      totalPoints: 450,
      status: "waiting",
      createdAt: pastTime(4000),
      updatedAt: pastTime(4000),
    })
  );
  await assertSucceeds(bobDb.collection("matchmaking_queue").where("status", "==", "waiting").get());
  await assertSucceeds(
    bobDb.collection("matchmaking_queue").doc(ALICE_UID).update({
      status: "matched",
      roomId: "room_duel_1",
      opponentUid: BOB_UID,
      updatedAt: pastTime(1000),
    })
  );
});

test("Admin role enforcement blocks spoofed unverified email and allows verified admin", async () => {
  const spoofAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sobhybider@gmail.com",
    email_verified: false,
  }).firestore();

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sobhybider@gmail.com",
    email_verified: true,
  }).firestore();

  const questionPayload = {
    categoryId: "science",
    difficulty: "medium",
    type: "mcq",
    promptAr: "ما هو الرمز الكيميائي للذهب؟",
    optionsAr: ["Ag", "Au", "Fe", "Cu"],
    correctIndex: 1,
    explanationAr: "يرمز للذهب بالرمز Au نسبة إلى الاسم اللاتيني Aurum.",
    approved: true,
    createdBy: ADMIN_UID,
    createdAt: pastTime(2000),
    updatedAt: pastTime(2000),
  };

  // Unverified email spoof must fail
  await assertFails(spoofAdminDb.collection("questions").doc("q_gold").set(questionPayload));

  // Verified admin succeeds
  await assertSucceeds(realAdminDb.collection("questions").doc("q_gold").set(questionPayload));

  // Normal player can list approved questions
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("questions").where("approved", "==", true).get());
  await assertFails(aliceDb.collection("questions").get());
});

const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hunter_01";
const BOB_UID = "bob_hunter_02";
const CHARLIE_UID = "charlie_hunter_03";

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

function buildUserSave(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    uid,
    name: "Hrewick",
    avatarPreset: "hunter",
    level: 2,
    xp: 20,
    gold: 79,
    guildHonor: 0,
    points: 0,
    stats: { FOR: 11, AGI: 10, VIT: 10, SEN: 10, INT: 15 },
    hasDumbbells: true,
    dumbbellKg: 50,
    equipment: {
      bodyweight: true,
      dumbbells: true,
      pullupBar: false,
      dipBars: false,
      bands: false,
      grip: false,
      running: false,
    },
    streak: 1,
    lastDailyDateBr: "2026-12-30",
    workoutVersion: 1,
    dailyCompleted: false,
    dailyChecks: [false, false, false, false],
    penaltyMode: false,
    consumables: { potion: 0, purified_water: 0, mana_stone: 0, crystal_shard: 0 },
    portalRotation: 1,
    redPortalRotation: 0,
    nextPortalUnlockTs: 0,
    inventory: [],
    equipped: {},
    promoProgress: 2,
    hunterClass: "Nenhuma",
    castleFloor: 1,
    keyCastle: false,
    keyGate: false,
    keyCartenon: false,
    shadows: [],
    friendUids: [],
    muted: false,
    alarmTime: "19:00",
    activeRaidRoom: "AHJIN",
    dailyBossTracker: { dateBr: "2026-12-30", attacksUsed: 0, bonusAttacksEarned: 0 },
    bossTrial: { dateBr: "2026-12-30", unlockedAttacksToday: 0, selectedOptionIdx: 0, lastCompletedTitle: "" },
    strArmState: {
      schemaVersion: 1,
      bodyWeightKg: 75.0,
      mesoWeek: 1,
      sessionsInWeek: 0,
      rpeTarget: 7.0,
      fatigueAccum: 0.0,
      enduranceBonusMeters: 0,
      enduranceBonusSec: 0,
      penaltySeverity: "moderate",
      nextSessionRecovery: false,
      recoveryUntilMs: 0,
      heldXpBonus: 0,
      heldPoints: 0,
      anchorLoads: { push: 40.0, pull: 40.0, squat: 60.0, hinge: 70.0, accessory: 12.0 },
    },
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildHunterCard(uid, code = "ERG10001", overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    uid,
    name: "Hrewick",
    avatarPreset: "hunter",
    rank: "Rank E",
    level: 2,
    hunterClass: "Nenhuma",
    power: 11,
    streak: 1,
    shadowsCount: 0,
    friendCode: code,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users are denied on all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("hunters").get());
  await assertFails(db.collection("friendCodes").doc("ERG10001").get());
  await assertFails(db.collection("raids").get());
  await assertFails(db.collection("challenges").where("participants", "array-contains", ALICE_UID).get());
});

test("Private users/{uid} allows owner only and blocks cross-user reads/writes and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(buildUserSave(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cannot list /users
  await assertFails(aliceDb.collection("users").get());
  // Bob cannot read or overwrite Alice's save
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ gold: 999999, updatedAt: new Date(Date.now() - 500) }));
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 100,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject invalid non-map strArmState
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      strArmState: "invalid",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Public non-PII hunters directory allows discovery across signed-in friends but blocks PII and spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("hunters").doc(ALICE_UID).set(buildHunterCard(ALICE_UID, "ERG10001")));
  await assertSucceeds(bobDb.collection("hunters").doc(BOB_UID).set(buildHunterCard(BOB_UID, "ERG20002", { name: "Marcos" })));

  // Bob can discover Alice via the filtered/public directory query
  await assertSucceeds(bobDb.collection("hunters").where("power", ">=", 0).orderBy("power", "desc").get());
  // Bob cannot spoof or overwrite Alice's Hunter Card
  await assertFails(bobDb.collection("hunters").doc(ALICE_UID).set(buildHunterCard(ALICE_UID, "ERG10001", { power: 9999 })));
  // Cannot store email/PII on public Hunter Card
  await assertFails(
    aliceDb.collection("hunters").doc(ALICE_UID).set(
      buildHunterCard(ALICE_UID, "ERG10001", { email: "leak@example.com" })
    )
  );
});

test("Friend code lookup allows exact get, denies list scraping, and validates owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("friendCodes").doc("ERG10001").set({ uid: ALICE_UID, name: "Hrewick", updatedAt: now })
  );
  await assertSucceeds(bobDb.collection("friendCodes").doc("ERG10001").get());
  await assertFails(bobDb.collection("friendCodes").get());
  await assertFails(
    bobDb.collection("friendCodes").doc("ERG10001").set({ uid: BOB_UID, name: "Spoofer", updatedAt: now })
  );
});

test("Cooperative raid creation, attacks, and contribution isolation work cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const raidId = "AHJIN_2026_W53";

  await assertSucceeds(
    aliceDb.collection("raids").doc(raidId).set({
      weekKey: "2026-W53",
      roomCode: "AHJIN",
      bossIndex: 0,
      templateId: "igris_crimson",
      name: "Igris, o Cavaleiro Carmesim",
      title: "Comandante da Sala do Trono Vermelho",
      rankLabel: "RANK C · CICLO #1",
      maxHp: 1200,
      hp: 1200,
      defeated: false,
      awaitingAllyFinisher: false,
      contributorCount: 0,
      totalDamage: 0,
      createdBy: ALICE_UID,
      rewardPool: { xp: 420, gold: 260, honor: 80 },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice contributes and damages boss
  await assertSucceeds(
    aliceDb.collection("raids").doc(raidId).collection("contributions").doc(ALICE_UID).set({
      playerId: ALICE_UID,
      playerName: "Hrewick",
      damage: 320,
      attacks: 1,
      claimed: false,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("raids").doc(raidId).update({
      hp: 880,
      contributorCount: 1,
      totalDamage: 320,
      lastAttackerId: ALICE_UID,
      lastAttackerName: "Hrewick",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot forge Alice's contribution
  await assertFails(
    bobDb.collection("raids").doc(raidId).collection("contributions").doc(ALICE_UID).update({
      damage: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob can read the raid and list contributions
  await assertSucceeds(bobDb.collection("raids").doc(raidId).get());
  await assertSucceeds(bobDb.collection("raids").doc(raidId).collection("contributions").get());
});

test("Guild challenges are strictly scoped to the two participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("challenges").doc("duel_01").set({
      fromUid: ALICE_UID,
      fromName: "Hrewick",
      toUid: BOB_UID,
      toName: "Marcos",
      participants: [ALICE_UID, BOB_UID],
      typeKey: "pushups",
      title: "Duelo de Força: 50 Flexões + 2 min Prancha",
      xp: 120,
      gold: 60,
      honor: 15,
      status: "active",
      winnerUid: "",
      rewardedUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("challenges").where("participants", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("challenges").doc("duel_01").get());
  await assertFails(charlieDb.collection("challenges").get());
  await assertSucceeds(
    bobDb.collection("challenges").doc("duel_01").update({
      status: "completed",
      winnerUid: BOB_UID,
      rewardedUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("app_config/version allows public get and denies list or writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("app_config").doc("version").set({
      latestVersionCode: 5,
      latestVersionName: "1.0.5",
      notes: "Melhorias de desempenho",
      downloadUrl: "https://example.com/releases",
      forceUpdate: false,
    });
  });

  const anonDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(anonDb.collection("app_config").doc("version").get());
  await assertSucceeds(aliceDb.collection("app_config").doc("version").get());
  await assertFails(anonDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(
    aliceDb.collection("app_config").doc("version").set({
      latestVersionCode: 99,
    })
  );
  await assertFails(aliceDb.collection("app_config").doc("version").delete());
});

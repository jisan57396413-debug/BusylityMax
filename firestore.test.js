const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    email: "alice@gmail.com",
    nickname: "MAX_HERO",
    level: 1,
    xp: 0,
    gold: 3500,
    diamonds: 0,
    brRankPoints: 1000,
    csRankStars: 2,
    totalKills: 0,
    totalBooyahs: 0,
    totalMatches: 0,
    equippedCharacterId: "char_spiderman",
    equippedBundleId: "bundle_rookie",
    equippedWeaponId: "wpn_scar_titan",
    selectedMode: "BR_RANKED",
    selectedSquadSize: "SOLO",
    luckPoints: 0,
    lastDailyClaimDay: 0,
    soundEnabled: true,
    topUpDiamondsTotal: 0,
    weeklyMemberActive: false,
    monthlyMemberActive: false,
    unlockedItemIds: ["char_kairo", "char_spiderman", "bundle_rookie"],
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

test("Unauthenticated users cannot read or write any user profile, match, or mission", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("missions").get());
});

test("Authenticated owner can create, read, and partially update their profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 4200,
      diamonds: 310,
      topUpDiamondsTotal: 310,
      unlockedItemIds: ["char_kairo", "char_spiderman", "bundle_rookie", "bundle_spider_symbiote"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gold: 9999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access and UID spoofing are strictly rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, past))
  );

  // Alice cannot read or update Bob's profile
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ gold: 0, updatedAt: new Date() }));

  // Alice cannot spoof userId inside her own doc
  const spoofed = validProfilePayload(BOB_UID, past);
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(spoofed));
});

test("Subcollections matches and missions enforce owner isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Owner lists empty subcollections cleanly
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("missions").get());

  // Create valid match log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set({
      userId: ALICE_UID,
      mode: "BR_RANKED",
      placement: 1,
      totalTeams: 25,
      kills: 7,
      damage: 1450,
      goldEarned: 520,
      diamondsEarned: 0,
      rankDelta: 95,
      createdAt: past,
    })
  );

  // Match logs are immutable (no update/delete)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").update({ kills: 99 })
  );

  // Mission create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("m_play_any").set({
      userId: ALICE_UID,
      missionId: "m_play_any",
      progress: 1,
      target: 1,
      claimed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("m_play_any").update({
      claimed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user subcollection read fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("missions").get());
});

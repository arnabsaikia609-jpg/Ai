const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice";
const PLAYER_UID = "player_bob";
const OUTSIDER_UID = "outsider_charlie";
const ADMIN_EMAIL = "arnabsaikia900@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(HOST_UID).get());
  await assertFails(unauthDb.collection("player_stats").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("tournaments").doc("t1").collection("room_vault").doc("credentials").get());
});

test("User profiles are strictly isolated to owner and block coin inflation or extra fields", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PLAYER_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(HOST_UID).set({
      userId: HOST_UID,
      displayName: "AlicePro",
      pubgIgn: "AliceBGMI",
      pubgUid: "5123456789",
      arenaCoins: 500,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-assign inflated starting coins
  await assertFails(
    bobDb.collection("users").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      displayName: "BobCheat",
      arenaCoins: 99999,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & list denied
  await assertFails(bobDb.collection("users").doc(HOST_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Valid partial update by owner succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(HOST_UID).update({
      freeFireIgn: "AliceFF",
      freeFireUid: "99887766",
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot modify arenaCoins or add ghost field
  await assertFails(
    aliceDb.collection("users").doc(HOST_UID).update({
      arenaCoins: 5000,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(HOST_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Player stats allow aligned public leaderboard queries and block self-inflation", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("player_stats").doc(HOST_UID).set({
      userId: HOST_UID,
      displayName: "AlicePro",
      favoriteGame: "PUBG",
      visibility: "PUBLIC",
      wins: 0,
      matchesPlayed: 0,
      points: 0,
      pubgPoints: 0,
      freeFirePoints: 0,
      ludoPoints: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot fake wins on create or update
  await assertFails(
    aliceDb.collection("player_stats").doc(HOST_UID).update({
      wins: 50,
      updatedAt: pastDate(1000),
    })
  );

  // Aligned query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("player_stats").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(aliceDb.collection("player_stats").get());

  // Verified admin can update stats
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("player_stats").doc(HOST_UID).update({
      wins: 1,
      matchesPlayed: 2,
      points: 120,
      pubgPoints: 120,
      updatedAt: pastDate(500),
    })
  );
});

test("Tournament creation, atomic player join, and aligned queries", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const playerDb = testEnv.authenticatedContext(PLAYER_UID).firestore();
  const now = pastDate(10000);
  const startMs = Date.now() + 3600000;

  await assertSucceeds(
    hostDb.collection("tournaments").doc("pubg_cup_1").set({
      hostUserId: HOST_UID,
      hostName: "AlicePro",
      game: "PUBG",
      title: "Midnight Erangel Squads",
      mapName: "Erangel",
      mode: "Squad",
      rules: "No emulators. Slot strictly enforced.",
      status: "OPEN",
      roomState: "PENDING",
      visibility: "PUBLIC",
      maxSlots: 24,
      slotsFilled: 0,
      entryCoins: 0,
      prizeCoins: 5000,
      startTimeEpochMs: startMs,
      participantUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra @DocumentId 'id' field in write payload
  await assertFails(
    hostDb.collection("tournaments").doc("pubg_cup_2").set({
      id: "pubg_cup_2",
      hostUserId: HOST_UID,
      hostName: "AlicePro",
      game: "FREE_FIRE",
      title: "Bermuda Rush",
      mapName: "Bermuda",
      mode: "Squad",
      rules: "Fair play.",
      status: "OPEN",
      roomState: "PENDING",
      visibility: "PUBLIC",
      maxSlots: 12,
      slotsFilled: 0,
      entryCoins: 0,
      prizeCoins: 2000,
      startTimeEpochMs: startMs,
      participantUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned queries succeed; unfiltered fails
  await assertSucceeds(playerDb.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(hostDb.collection("tournaments").where("hostUserId", "==", HOST_UID).get());
  await assertFails(playerDb.collection("tournaments").get());

  // Join WITHOUT registration doc in batch fails (atomicity guarantee!)
  await assertFails(
    playerDb.collection("tournaments").doc("pubg_cup_1").update({
      participantUids: [PLAYER_UID],
      slotsFilled: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Atomic batched join with registration doc succeeds!
  const batch = playerDb.batch();
  const tRef = playerDb.collection("tournaments").doc("pubg_cup_1");
  const rRef = tRef.collection("registrations").doc(PLAYER_UID);
  batch.set(rRef, {
    userId: PLAYER_UID,
    hostUserId: HOST_UID,
    tournamentId: "pubg_cup_1",
    ign: "BobSniper",
    gameUid: "599887766",
    teamName: "Alpha",
    slotNumber: 1,
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  batch.update(tRef, {
    participantUids: [PLAYER_UID],
    slotsFilled: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Joined query succeeds for player
  await assertSucceeds(
    playerDb.collection("tournaments").where("participantUids", "array-contains", PLAYER_UID).get()
  );

  // Non-host cannot read other players' registrations
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  await assertFails(tRef.withConverter(null).get().then(() =>
    outsiderDb.collection("tournaments").doc("pubg_cup_1").collection("registrations").doc(PLAYER_UID).get()
  ));

  // Host can list registrations filtered by hostUserId
  await assertSucceeds(
    hostDb.collection("tournaments").doc("pubg_cup_1").collection("registrations")
      .where("hostUserId", "==", HOST_UID).get()
  );
});

test("Custom Room Vault strictly gates draft and released credentials to authorized users", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const playerDb = testEnv.authenticatedContext(PLAYER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tournaments").doc("ff_room_1").set({
      hostUserId: HOST_UID,
      hostName: "AlicePro",
      game: "FREE_FIRE",
      title: "Bermuda Pro Scrims",
      mapName: "Bermuda",
      mode: "Squad",
      rules: "No hacks.",
      status: "OPEN",
      roomState: "PENDING",
      visibility: "PUBLIC",
      maxSlots: 48,
      slotsFilled: 1,
      entryCoins: 0,
      prizeCoins: 3000,
      startTimeEpochMs: Date.now() + 1800000,
      participantUids: [PLAYER_UID],
      createdAt: now,
      updatedAt: now,
    });
  });

  const hostVaultRef = hostDb.collection("tournaments").doc("ff_room_1").collection("room_vault").doc("credentials");
  const playerVaultRef = playerDb.collection("tournaments").doc("ff_room_1").collection("room_vault").doc("credentials");
  const outsiderVaultRef = outsiderDb.collection("tournaments").doc("ff_room_1").collection("room_vault").doc("credentials");

  // Non-host cannot create room credentials
  await assertFails(
    playerVaultRef.set({
      tournamentId: "ff_room_1",
      hostUserId: HOST_UID,
      roomId: "1234567",
      roomPassword: "999",
      serverRegion: "Asia",
      hostNotes: "Spoofed",
      released: true,
      releasedAt: pastDate(1000),
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Host saves DRAFT (released: false)
  await assertSucceeds(
    hostVaultRef.set({
      tournamentId: "ff_room_1",
      hostUserId: HOST_UID,
      roomId: "8492017",
      roomPassword: "4321",
      serverRegion: "Asia",
      hostNotes: "Will release 15 mins prior.",
      released: false,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Host CAN read draft; registered player and outsider CANNOT!
  await assertSucceeds(hostVaultRef.get());
  await assertFails(playerVaultRef.get());
  await assertFails(outsiderVaultRef.get());

  // Listing room_vault is always forbidden
  await assertFails(
    hostDb.collection("tournaments").doc("ff_room_1").collection("room_vault").get()
  );

  // Host RELEASES credentials (released: true) atomically with tournament roomState
  const releaseBatch = hostDb.batch();
  releaseBatch.update(hostVaultRef, {
    released: true,
    releasedAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  releaseBatch.update(hostDb.collection("tournaments").doc("ff_room_1"), {
    roomState: "RELEASED",
    updatedAt: pastDate(500),
  });
  await assertSucceeds(releaseBatch.commit());

  // NOW registered player CAN read room credentials; outsider STILL CANNOT!
  await assertSucceeds(playerVaultRef.get());
  await assertFails(outsiderVaultRef.get());

  // Spoofed unverified admin email CANNOT read outsider vault
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofAdminDb.collection("tournaments").doc("ff_room_1").collection("room_vault").doc("credentials").get()
  );

  // Verified admin CAN read vault
  const realAdminDb = testEnv.authenticatedContext("real_admin", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdminDb.collection("tournaments").doc("ff_room_1").collection("room_vault").doc("credentials").get()
  );
});

test("Tampered future timestamp is rejected by rules", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const future = new Date(Date.now() + 60000);
  await assertFails(
    hostDb.collection("users").doc(HOST_UID).set({
      userId: HOST_UID,
      displayName: "FutureUser",
      arenaCoins: 500,
      createdAt: future,
      updatedAt: future,
    })
  );
});

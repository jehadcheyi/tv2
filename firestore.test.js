const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_tv_123";
const BOB_UID = "bob_mobile_456";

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

test("Unauthenticated user cannot read or write any KurdVision TV collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Guest",
      language: "SORANI",
      preferredQuality: "AUTO",
      subtitlesEnabled: false,
      subtitleLanguage: "ckb",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update UserProfile; rejects ghost fields and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Azad Kurdish",
      email: "azad@example.com",
      language: "SORANI",
      preferredQuality: "AUTO",
      subtitlesEnabled: true,
      subtitleLanguage: "ckb",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update of language & quality succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "KURMANJI",
      preferredQuality: "1080P",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / invalid language enum / immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "FRENCH",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage favorites, watch history, devices, and custom channels; Bob is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Favorites
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("rudaw").set({
      channelId: "rudaw",
      channelName: "Rudaw",
      category: "News",
      logoUrl: "https://api.hdbox.net/assets/8c6f778b-c3ed-41bc-9a50-ce05ff673843",
      streamUrl: "https://live.rudaw.net/hls/rudaw-tv/master.m3u8",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  // History
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("rudaw").set({
      channelId: "rudaw",
      channelName: "Rudaw",
      category: "News",
      logoUrl: "https://api.hdbox.net/assets/8c6f778b-c3ed-41bc-9a50-ce05ff673843",
      streamUrl: "https://live.rudaw.net/hls/rudaw-tv/master.m3u8",
      lastWatchedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Devices
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("shield_tv_1").set({
      deviceId: "shield_tv_1",
      deviceName: "Living Room Google TV",
      platform: "GOOGLE_TV",
      appVersion: "1.0.0",
      active: true,
      lastSeenAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Custom channels (no `id` field written because @DocumentId is used in Kotlin)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_channels").doc("custom_1").set({
      name: "KurdVision Test Stream",
      streamUrl: "https://example.com/live/master.m3u8",
      logoUrl: "",
      category: "General",
      streamType: "HLS",
      enabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject extra `id` field in custom_channels
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_channels").doc("custom_2").set({
      id: "custom_2",
      name: "Bad Payload",
      streamUrl: "https://example.com/live/master.m3u8",
      logoUrl: "",
      category: "General",
      streamType: "HLS",
      enabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

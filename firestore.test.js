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

test("Unauthenticated users cannot read or write any PlayTube collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("history").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      channelName: "",
      channelHandle: "",
      channelDescription: "",
      avatarUrl: "",
      channelCreated: false,
      subscriberCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile & channel creation, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      channelName: "",
      channelHandle: "",
      channelDescription: "",
      avatarUrl: "https://example.com/a.jpg",
      channelCreated: false,
      subscriberCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create channel via partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      channelName: "Alice Tech",
      channelHandle: "@alicetech",
      channelDescription: "Tech & Music",
      channelCreated: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      channelName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      channelName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Subscriptions, History, Playlists, LikedVideos, Uploads, and Comments CRUD & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // 1. Subscription
  const subRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subscriptions")
    .doc("ch_desi_records");
  await assertSucceeds(
    subRef.set({
      channelId: "ch_desi_records",
      channelName: "Desi Records Bhojpuri",
      handle: "@desirecords",
      avatarUrl: "https://example.com/ch.jpg",
      subscriberText: "4.2M",
      notificationLevel: "ALL",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    subRef.update({ notificationLevel: "PERSONALIZED", updatedAt: updated })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );

  // 2. History
  const histRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("history")
    .doc("vid_1");
  await assertSucceeds(
    histRef.set({
      videoId: "vid_1",
      title: "Sample Video",
      channelName: "Desi Records Bhojpuri",
      channelId: "ch_desi_records",
      thumbnailUrl: "https://example.com/t.jpg",
      durationText: "3:05",
      positionMs: 12000,
      durationMs: 185000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    histRef.update({ positionMs: 45000, updatedAt: updated })
  );

  // 3. Playlist
  const plRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("playlists")
    .doc("pl_watch_later");
  await assertSucceeds(
    plRef.set({
      name: "Watch Later",
      description: "Saved videos",
      visibility: "PRIVATE",
      videoIds: ["vid_1"],
      thumbnailUrl: "https://example.com/t.jpg",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    plRef.update({
      name: "My Favorites",
      videoIds: ["vid_1", "vid_2"],
      updatedAt: updated,
    })
  );
  // Reject invalid visibility enum
  await assertFails(
    plRef.update({ visibility: "INVALID", updatedAt: updated })
  );

  // 4. Liked Video
  const likeRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("likedVideos")
    .doc("vid_1");
  await assertSucceeds(
    likeRef.set({
      videoId: "vid_1",
      title: "Sample Video",
      channelName: "Desi Records Bhojpuri",
      thumbnailUrl: "https://example.com/t.jpg",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 5. Upload
  const upRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("uploads")
    .doc("up_1");
  await assertSucceeds(
    upRef.set({
      title: "My First Vlog",
      description: "Welcome to my channel!",
      category: "Travel",
      videoUri: "https://example.com/v.mp4",
      thumbnailUrl: "https://example.com/t.jpg",
      shortVideo: false,
      visibility: "PUBLIC",
      views: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 6. Comment
  const cmtRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("comments")
    .doc("cmt_1");
  await assertSucceeds(
    cmtRef.set({
      videoId: "vid_1",
      authorName: "Alice",
      authorAvatar: "",
      text: "Amazing song!",
      likes: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(cmtRef.update({ likes: 2, updatedAt: updated }));
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("comments")
      .doc("cmt_1")
      .delete()
  );
});

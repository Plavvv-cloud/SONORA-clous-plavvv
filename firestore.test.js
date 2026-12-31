const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sonora_123";
const BOB_UID = "bob_sonora_456";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validUserProfile(uid) {
  const ts = pastDate();
  return {
    userId: uid,
    displayName: "Nova Vega",
    artistHandle: "novavega",
    bio: "Synthwave producer crafting late-night soundscapes.",
    favoriteGenres: ["Synthwave", "Lo-Fi"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPrivateTrack(uid, overrides = {}) {
  const ts = pastDate();
  return {
    userId: uid,
    title: "Midnight Meridian",
    artistName: "Nova Vega",
    albumTitle: "Neon Drift",
    genre: "Synthwave",
    mood: "Dreamy",
    durationSec: 185,
    bpm: 118,
    musicalKey: "Am",
    synthStyle: "synthwave",
    chords: ["Am", "F", "C", "G"],
    sourceType: "ai_studio",
    artworkKey: "neon",
    lyrics: ["00:00|Neon lights reflect on glass", "00:12|Midnight hums beneath our feet"],
    favorite: false,
    published: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPublicTrack(uid, overrides = {}) {
  const ts = pastDate();
  return {
    userId: uid,
    visibility: "public",
    title: "Midnight Meridian",
    artistName: "Nova Vega",
    albumTitle: "Neon Drift",
    genre: "Synthwave",
    mood: "Dreamy",
    durationSec: 185,
    bpm: 118,
    musicalKey: "Am",
    synthStyle: "synthwave",
    chords: ["Am", "F", "C", "G"],
    sourceType: "ai_studio",
    artworkKey: "neon",
    lyrics: ["00:00|Neon lights reflect on glass"],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot access any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("tracks").get());
  await assertFails(unauth.collection("public_tracks").where("visibility", "==", "public").get());
  await assertFails(
    unauth.collection("public_tracks").doc("track_1").set(validPublicTrack(ALICE_UID))
  );
});

test("User profile: owner CRUD works, cross-user and extra keys denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Nova V.",
      bio: "Updated bio",
      updatedAt: pastDate(1000),
    })
  );

  // Reject cross-user read & update
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" })
  );

  // Reject shadow field injection
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: pastDate(1000) })
  );

  // Reject future timestamp
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      ...validUserProfile(BOB_UID),
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );
});

test("Private user tracks: owner CRUD, empty list, partial updates, and isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty subcollection list succeeds for owner
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tracks").get()
  );

  // Valid create (no `id` field)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tracks").doc("trk_1").set(
      validPrivateTrack(ALICE_UID)
    )
  );

  // Reject @DocumentId `id` field in body
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tracks").doc("trk_2").set(
      validPrivateTrack(ALICE_UID, { id: "trk_2" })
    )
  );

  // Partial update allowed fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("tracks").doc("trk_1").update({
      favorite: true,
      published: true,
      publicTrackId: "pub_1",
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("tracks").doc("trk_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user access
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("tracks").doc("trk_1").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("tracks").get()
  );
});

test("Playlists & likes: owner isolation and bounded validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set({
      userId: ALICE_UID,
      name: "Midnight Drive",
      description: "Late night synth cuts",
      artworkKey: "neon",
      trackIds: ["cat_01", "cat_02"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").update({
      trackIds: ["cat_01", "cat_02", "cat_03"],
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").get()
  );

  // Likes
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("likes").doc("cat_01").set({
      userId: ALICE_UID,
      trackId: "cat_01",
      createdAt: ts,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("likes").doc("cat_01").update({
      trackId: "cat_02",
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("likes").doc("cat_01").delete()
  );
});

test("Public community tracks: filtered query succeeds, unfiltered denied, owner-only mutate", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("public_tracks").doc("pub_1").set(validPublicTrack(ALICE_UID))
  );

  // Bob can query with explicit visibility filter
  await assertSucceeds(
    bob.collection("public_tracks").where("visibility", "==", "public").get()
  );

  // Unfiltered query on top-level collection fails
  await assertFails(bob.collection("public_tracks").get());

  // Bob cannot hijack or delete Alice's public track
  await assertFails(
    bob.collection("public_tracks").doc("pub_1").update({
      title: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bob.collection("public_tracks").doc("pub_1").delete());

  // Alice can update and delete her own public track
  await assertSucceeds(
    alice.collection("public_tracks").doc("pub_1").update({
      title: "Midnight Meridian (Remastered)",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(alice.collection("public_tracks").doc("pub_1").delete());
});

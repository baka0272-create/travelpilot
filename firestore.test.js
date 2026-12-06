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

const pastTimestamp = () => new Date(Date.now() - 2000);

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
  await assertFails(unauthDb.collection("place_transitions").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("visit_logs").doc("log_1").get()
  );
});

test("Owner can create and update UserProfile; cross-user and ghost-field writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTimestamp();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Traveler",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      isAdmin: true,
      updatedAt: pastTimestamp(),
    })
  );

  // Cross-user read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("User visit_logs and search_logs enforce strict ownership and append-only immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp();

  const visitRef = aliceDb.collection("users").doc(ALICE_UID).collection("visit_logs").doc("v_1");
  await assertSucceeds(
    visitRef.set({
      userId: ALICE_UID,
      city: "도쿄",
      fromPlaceKey: "pl_sensoji",
      fromPlaceName: "센소지",
      toPlaceKey: "pl_skytree",
      toPlaceName: "도쿄 스카이트리",
      category: "관광지",
      latitude: 35.71,
      longitude: 139.81,
      createdAt: ts,
    })
  );

  // Update rejected (append-only)
  await assertFails(visitRef.update({ toPlaceName: "시부야 스카이" }));

  // Bob cannot list Alice's private logs
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("visit_logs").get());

  // Alice can list her own search_logs
  const searchRef = aliceDb.collection("users").doc(ALICE_UID).collection("search_logs").doc("s_1");
  await assertSucceeds(
    searchRef.set({
      userId: ALICE_UID,
      city: "도쿄",
      anchorPlaceKey: "pl_sensoji",
      anchorPlaceName: "센소지",
      searchedPlaceKey: "pl_nakamise",
      searchedPlaceName: "나카미세 거리",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("search_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("search_logs").get());
});

test("place_transitions enforces count==1 on create, +1 monotonic increments, and aligned queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const edgeId = "tokyo_NEXT_VISIT_pl_sensoji_pl_skytree";
  const ts1 = pastTimestamp();

  const basePayload = {
    city: "도쿄",
    transitionType: "NEXT_VISIT",
    fromPlaceKey: "pl_sensoji",
    fromPlaceName: "센소지",
    toPlaceKey: "pl_skytree",
    toPlaceName: "도쿄 스카이트리",
    toCategory: "관광지",
    toDistrict: "스미다구",
    toSummary: "아사쿠사에서 도보 또는 스미다강 산책로로 이어지는 전망대",
    toLatitude: 35.71,
    toLongitude: 139.8107,
    count: 1,
    isPublic: true,
    lastContributorUid: ALICE_UID,
    createdAt: ts1,
    updatedAt: ts1,
  };

  // Creating with count != 1 fails
  await assertFails(
    aliceDb.collection("place_transitions").doc("bad_edge_1").set({
      ...basePayload,
      count: 5,
    })
  );

  // Creating valid edge succeeds
  await assertSucceeds(aliceDb.collection("place_transitions").doc(edgeId).set(basePayload));

  // Bob can increment count by exactly +1 and update contributor metadata
  await assertSucceeds(
    bobDb.collection("place_transitions").doc(edgeId).update({
      count: 2,
      lastContributorUid: BOB_UID,
      updatedAt: pastTimestamp(),
    })
  );

  // Jumping count by > 1 fails
  await assertFails(
    bobDb.collection("place_transitions").doc(edgeId).update({
      count: 10,
      lastContributorUid: BOB_UID,
      updatedAt: pastTimestamp(),
    })
  );

  // Mutating immutable fromPlaceKey fails
  await assertFails(
    bobDb.collection("place_transitions").doc(edgeId).update({
      count: 3,
      fromPlaceKey: "pl_other",
      lastContributorUid: BOB_UID,
      updatedAt: pastTimestamp(),
    })
  );

  // Client-aligned query with isPublic == true succeeds
  await assertSucceeds(
    aliceDb
      .collection("place_transitions")
      .where("isPublic", "==", true)
      .where("fromPlaceKey", "==", "pl_sensoji")
      .get()
  );

  // Reading a non-existent edge (like inside a create transaction) succeeds
  await assertSucceeds(aliceDb.collection("place_transitions").doc("non_existent_edge_1").get());

  // Delete is disallowed
  await assertFails(aliceDb.collection("place_transitions").doc(edgeId).delete());
});

test("User etiquette_progress enforces ownership, roomId match, and strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTimestamp();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("etiquette_progress").doc("ryokan");

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      roomId: "ryokan",
      passedScenarioIds: ["ryokan_1", "ryokan_2"],
      mannerScore: 40,
      badgeUnlocked: false,
      updatedAt: ts,
    })
  );

  // Update badgeUnlocked succeeds for owner
  await assertSucceeds(
    docRef.update({
      passedScenarioIds: ["ryokan_1", "ryokan_2", "ryokan_3"],
      mannerScore: 60,
      badgeUnlocked: true,
      updatedAt: pastTimestamp(),
    })
  );

  // Ghost field rejected
  await assertFails(
    docRef.update({
      mannerScore: 80,
      hackField: true,
      updatedAt: pastTimestamp(),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("etiquette_progress").doc("ryokan").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("etiquette_progress").doc("onsen").set({
      userId: BOB_UID,
      roomId: "onsen",
      passedScenarioIds: ["onsen_1"],
      mannerScore: 20,
      badgeUnlocked: false,
      updatedAt: pastTimestamp(),
    })
  );
});


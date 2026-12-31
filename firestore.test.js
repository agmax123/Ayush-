const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mariner_123";
const BOB_UID = "bob_mariner_456";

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

test("Unauthenticated user: cannot read or write profiles or chat messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("chat_messages").where("roomId", "==", "mariners_den").get()
  );
  await assertFails(
    unauthDb.collection("chat_messages").doc("msg_1").set({
      roomId: "mariners_den",
      senderId: ALICE_UID,
      authorName: "MarinerAlice",
      authorType: "fan",
      text: "Joy Mohun Bagan!",
      chantJoyCount: 0,
      chantSabujCount: 0,
      chantMarinersCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("SupporterProfile: owner can create and update username; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Bagan Ultras",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "SaltLakeMariner",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      username: "Hijacked",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("ChatMessage: valid fan and pundit creates, filtered query, chant increment, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create valid fan message (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("chat_messages").doc("msg_1").set({
      roomId: "mariners_den",
      senderId: ALICE_UID,
      authorName: "BaganUltras",
      authorType: "fan",
      text: "Ready for tonight's derby at Salt Lake!",
      chantJoyCount: 0,
      chantSabujCount: 0,
      chantMarinersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create valid AI pundit reply triggered by Alice
  await assertSucceeds(
    aliceDb.collection("chat_messages").doc("msg_2").set({
      roomId: "mariners_den",
      senderId: ALICE_UID,
      authorName: "Mariners Pundit AI",
      authorType: "pundit",
      text: "Mohun Bagan won the 1911 IFA Shield, becoming the first Indian club to lift the trophy.",
      chantJoyCount: 0,
      chantSabujCount: 0,
      chantMarinersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matching Kotlin repository succeeds
  await assertSucceeds(
    bobDb.collection("chat_messages").where("roomId", "==", "mariners_den").get()
  );

  // Unfiltered query must fail
  await assertFails(bobDb.collection("chat_messages").get());

  // Bob can react with +1 chant on Alice's message
  await assertSucceeds(
    bobDb.collection("chat_messages").doc("msg_1").update({
      chantJoyCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot jump chant count by +5 or edit message text
  await assertFails(
    bobDb.collection("chat_messages").doc("msg_1").update({
      chantJoyCount: 6,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("chat_messages").doc("msg_1").update({
      text: "Tampered text",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot delete Alice's message, Alice can delete her own
  await assertFails(bobDb.collection("chat_messages").doc("msg_1").delete());
  await assertSucceeds(aliceDb.collection("chat_messages").doc("msg_1").delete());

  // Reject ghost `id` field, spoofed senderId, and future timestamp
  await assertFails(
    aliceDb.collection("chat_messages").doc("msg_bad_id").set({
      id: "msg_bad_id",
      roomId: "mariners_den",
      senderId: ALICE_UID,
      authorName: "BaganUltras",
      authorType: "fan",
      text: "Bad payload",
      chantJoyCount: 0,
      chantSabujCount: 0,
      chantMarinersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("chat_messages").doc("msg_spoof").set({
      roomId: "mariners_den",
      senderId: BOB_UID,
      authorName: "Spoofer",
      authorType: "fan",
      text: "Spoofed sender",
      chantJoyCount: 0,
      chantSabujCount: 0,
      chantMarinersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("chat_messages").doc("msg_future").set({
      roomId: "mariners_den",
      senderId: ALICE_UID,
      authorName: "BaganUltras",
      authorType: "fan",
      text: "Future timestamp",
      chantJoyCount: 0,
      chantSabujCount: 0,
      chantMarinersCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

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
const EVE_UID = "eve_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Users PII: owner can create/read/update own profile; others and unauth denied", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      email: "ahmed@example.com",
      about: "متاح الآن على وصل",
      waslCode: "WSL-AB12CD",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      about: "في اجتماع",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/list/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());

  // Shadow field & email mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "spoof@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User codes directory: get by exact code succeeds, list denied, spoofing denied", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("user_codes").doc("WSL-ALICE1").set({
      userId: ALICE_UID,
      displayName: "سارة",
      about: "مرحباً",
      waslCode: "WSL-ALICE1",
      updatedAt: now,
    })
  );

  // Bob can fetch by exact code
  await assertSucceeds(bobDb.collection("user_codes").doc("WSL-ALICE1").get());
  // Blanket listing forbidden
  await assertFails(bobDb.collection("user_codes").get());
  // Bob cannot overwrite Alice's code
  await assertFails(
    bobDb.collection("user_codes").doc("WSL-ALICE1").update({
      displayName: "مخترق",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Chats & Messages: member CRUD, poll voting, reactions, parent verification, non-member denied", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  // Create chat between Alice and Bob
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").set({
      title: "مجموعة السفر",
      description: "تنظيم الرحلة القادمة",
      chatType: "group",
      creatorId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "أحمد", [BOB_UID]: "خالد" },
      lastMessageText: "أهلاً بكم",
      lastMessageSenderId: ALICE_UID,
      lastMessageAt: now,
      disappearingSeconds: 3600,
      pinned: true,
      locked: false,
      unreadCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("chats").get());
  await assertFails(eveDb.collection("chats").doc("chat_1").get());

  // Create poll message inside chat_1
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").collection("messages").doc("msg_1").set({
      chatId: "chat_1",
      senderId: ALICE_UID,
      senderName: "أحمد",
      memberUids: [ALICE_UID, BOB_UID],
      text: "أين نسافر هذا الأسبوع؟",
      messageType: "poll",
      reactions: {},
      pollQuestion: "أين نسافر؟",
      pollOptions: ["دبي", "مسقط", "الرياض"],
      pollVotes: {},
      starred: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member Eve cannot send messages or read
  await assertFails(
    eveDb.collection("chats").doc("chat_1").collection("messages").doc("msg_eve").set({
      chatId: "chat_1",
      senderId: EVE_UID,
      senderName: "Eve",
      memberUids: [EVE_UID],
      text: "Intrusion",
      messageType: "text",
      reactions: {},
      starred: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Eve cannot list unfiltered, cannot get Alice's doc, and cannot filter by Alice's UID
  await assertFails(
    eveDb.collection("chats").doc("chat_1").collection("messages").get()
  );
  await assertFails(
    eveDb.collection("chats").doc("chat_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    eveDb.collection("chats").doc("chat_1").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob can read with aligned query and vote/react
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_1").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_1").collection("messages").doc("msg_1").update({
      pollVotes: { [BOB_UID]: 1 },
      reactions: { "🔥": [BOB_UID] },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot edit Alice's text
  await assertFails(
    bobDb.collection("chats").doc("chat_1").collection("messages").doc("msg_1").update({
      text: "تم تعديل النص",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can update ONLY his own key in memberNames & memberPhotos
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_1").update({
      memberNames: { [ALICE_UID]: "أحمد", [BOB_UID]: "خالد المحدث" },
      memberPhotos: { [BOB_UID]: "https://firebasestorage.googleapis.com/v0/b/demo/o/bob.jpg" },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT modify Alice's display name in memberNames
  await assertFails(
    bobDb.collection("chats").doc("chat_1").update({
      memberNames: { [ALICE_UID]: "اسم مزور", [BOB_UID]: "خالد المحدث" },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT inject Alice's photo URL into memberPhotos
  await assertFails(
    bobDb.collection("chats").doc("chat_1").update({
      memberPhotos: { [ALICE_UID]: "https://evil.example/fake.jpg", [BOB_UID]: "https://firebasestorage.googleapis.com/v0/b/demo/o/bob.jpg" },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("chats").doc("chat_1").update({
      pinned: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Statuses: visible only to viewerUids; viewers can mark viewed; owner can sync profile", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_1").set({
      ownerId: ALICE_UID,
      ownerName: "أحمد",
      text: "يوم جميل!",
      bgPaletteIndex: 2,
      moodEmoji: "✨",
      viewerUids: [ALICE_UID, BOB_UID],
      viewedByUids: [ALICE_UID],
      expiresAtEpochMs: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("statuses").where("viewerUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("statuses").doc("st_1").update({
      viewedByUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Owner can sync updated name & avatar URL
  await assertSucceeds(
    aliceDb.collection("statuses").doc("st_1").update({
      ownerName: "أحمد سالم",
      ownerPhotoUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/alice.jpg?alt=media",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Viewer cannot spoof ownerName or ownerPhotoUrl
  await assertFails(
    bobDb.collection("statuses").doc("st_1").update({
      ownerName: "مخترق",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(eveDb.collection("statuses").doc("st_1").get());
  await assertFails(bobDb.collection("statuses").get());
});

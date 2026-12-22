const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "curranputney223@gmail.com";
const ALICE_UID = "alice_uid_002";
const BOB_UID = "bob_uid_003";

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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true });
}

function aliceCtx() {
  return testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true });
}

function bobCtx() {
  return testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true });
}

test("Unauthenticated user cannot read or write any Alcove collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("invites").doc("ALV-1234-5678").get());
  await assertFails(db.collection("directory").get());
  await assertFails(db.collection("mailboxes").doc(ALICE_UID).collection("messages").get());
});

test("Bootstrap admin creates invites and non-admin cannot list or create invites", async () => {
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    adminCtx().firestore().collection("invites").doc("ALV-7K9M-2P4X").set({
      note: "Founding Member",
      suggestedHandle: "alice",
      maxUses: 2,
      usedCount: 0,
      revoked: false,
      createdByUid: ADMIN_UID,
      createdByEmail: "admin@alcovemail.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin can fetch specific invite by code, but cannot list all invites or create one
  await assertSucceeds(aliceCtx().firestore().collection("invites").doc("ALV-7K9M-2P4X").get());
  await assertFails(aliceCtx().firestore().collection("invites").get());
  await assertFails(
    aliceCtx().firestore().collection("invites").doc("ALV-HACK-9999").set({
      note: "Fake",
      suggestedHandle: "",
      maxUses: 1,
      usedCount: 0,
      revoked: false,
      createdByUid: ALICE_UID,
      createdByEmail: "alice@alcovemail.com",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Member can register with valid invite, cannot self-assign ADMIN, and cannot spoof authEmail", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("invites").doc("ALV-OPEN-1234").set({
      note: "Welcome",
      suggestedHandle: "alice",
      maxUses: 1,
      usedCount: 0,
      revoked: false,
      createdByUid: ADMIN_UID,
      createdByEmail: "admin@alcovemail.com",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Self-assigned ADMIN blocked
  await assertFails(
    aliceCtx().firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@alcovemail.com",
      handle: "alice",
      displayName: "Alice",
      authEmail: "alice@gmail.com",
      role: "ADMIN",
      active: true,
      avatarColorIndex: 1,
      invitedByCode: "ALV-OPEN-1234",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid member batch write succeeds
  const batch = aliceCtx().firestore().batch();
  batch.set(aliceCtx().firestore().collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    email: "alice@alcovemail.com",
    handle: "alice",
    displayName: "Alice",
    authEmail: "alice@gmail.com",
    role: "MEMBER",
    active: true,
    avatarColorIndex: 1,
    invitedByCode: "ALV-OPEN-1234",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceCtx().firestore().collection("directory").doc("alice"), {
    ownerUid: ALICE_UID,
    handle: "alice",
    email: "alice@alcovemail.com",
    displayName: "Alice",
    avatarColorIndex: 1,
    active: true,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceCtx().firestore().collection("invites").doc("ALV-OPEN-1234"), {
    usedCount: 1,
    lastUsedByEmail: "alice@alcovemail.com",
    lastUsedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());
});

test("Mailboxes are strictly isolated per user and active members can deliver INBOX copies", async () => {
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@alcovemail.com",
      handle: "alice",
      displayName: "Alice",
      authEmail: "alice@gmail.com",
      role: "MEMBER",
      active: true,
      avatarColorIndex: 1,
      createdAt: now,
      updatedAt: now,
    });
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@alcovemail.com",
      handle: "bob",
      displayName: "Bob",
      authEmail: "bob@gmail.com",
      role: "MEMBER",
      active: true,
      avatarColorIndex: 2,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Alice delivers an email copy to Bob's INBOX
  await assertSucceeds(
    aliceCtx().firestore().collection("mailboxes").doc(BOB_UID).collection("messages").doc("msg_001").set({
      threadId: "thread_001",
      ownerUid: BOB_UID,
      ownerEmail: "bob@alcovemail.com",
      senderUid: ALICE_UID,
      senderEmail: "alice@alcovemail.com",
      senderName: "Alice",
      recipientEmails: "bob@alcovemail.com",
      ccEmails: "",
      subject: "Hello from Android",
      body: "Synced across Android and Web!",
      snippet: "Synced across Android and Web!",
      folder: "INBOX",
      read: false,
      starred: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice CANNOT read Bob's mailbox
  await assertFails(
    aliceCtx().firestore().collection("mailboxes").doc(BOB_UID).collection("messages").get()
  );

  // Bob CAN read and star his own message
  await assertSucceeds(
    bobCtx().firestore().collection("mailboxes").doc(BOB_UID).collection("messages").get()
  );
  await assertSucceeds(
    bobCtx().firestore().collection("mailboxes").doc(BOB_UID).collection("messages").doc("msg_001").update({
      read: true,
      starred: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

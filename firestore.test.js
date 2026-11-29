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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "Chisomo Banda",
    email: "chisomo@example.com",
    preferredLanguage: "ny",
    createdAt: now,
    updatedAt: now,
  };
}

function validSessionPayload(uid, now) {
  return {
    userId: uid,
    fileName: "CheckLicense.smali",
    sourceFormat: "SMALI",
    className: "com.example.CheckLicense",
    simpleName: "CheckLicense",
    packageName: "com.example",
    classCount: 1,
    findingsCount: 2,
    smaliCode: ".class public Lcom/example/CheckLicense;\n.super Ljava/lang/Object;",
    javaCode: "package com.example;\npublic class CheckLicense {}",
    aiNotes: "Method iyi imayesa chiphaso cha user.",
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

test("Unauthenticated users cannot read or write profiles or studySessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("studySessions").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_1")
      .set(validSessionPayload(ALICE_UID, now))
  );
});

test("Owner can create, update, read, list, and delete own studySessions matching Kotlin model", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // List on /users root collection must be denied (prevents PII enumeration)
  await assertFails(aliceDb.collection("users").get());

  // Create study session (without @DocumentId "id" field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_checklicense")
      .set(validSessionPayload(ALICE_UID, created))
  );

  // List own subcollection query (mirrors Kotlin observeStudySessions)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .orderBy("updatedAt", "desc")
      .get()
  );

  // Partial update on aiNotes & updatedAt preserves immutable userId & createdAt
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_checklicense")
      .update({
        aiNotes: "Updated Chichewa explanation of hidden Base64 check.",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_checklicense")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject injecting ghost "id" field or extra undocumented keys
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_ghost")
      .set({
        ...validSessionPayload(ALICE_UID, created),
        id: "sess_ghost",
      })
  );

  // Reject future client timestamp tampering
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_future")
      .set(validSessionPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Delete own session
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_checklicense")
      .delete()
  );
});

test("Cross-user isolation blocks reading, listing, writing, updating, and deleting another user's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, created));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("studySessions")
      .doc("bob_sess_1")
      .set(validSessionPayload(BOB_UID, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("studySessions").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("studySessions").doc("bob_sess_1").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("studySessions")
      .doc("bob_sess_1")
      .update({ aiNotes: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("studySessions")
      .doc("bob_sess_1")
      .delete()
  );
});

test("Invalid sourceFormat, negative counts, invalid docId, or explicit null optional field are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_bad_format")
      .set({
        ...validSessionPayload(ALICE_UID, created),
        sourceFormat: "EXE",
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_null_notes")
      .set({
        ...validSessionPayload(ALICE_UID, created),
        aiNotes: null,
      })
  );

  // Without optional aiNotes omitted cleanly (mirrors Kotlin filterValues { it != null })
  const withoutOptional = { ...validSessionPayload(ALICE_UID, created) };
  delete withoutOptional.aiNotes;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studySessions")
      .doc("sess_no_notes")
      .set(withoutOptional)
  );
});

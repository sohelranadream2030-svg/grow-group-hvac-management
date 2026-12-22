const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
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

test("Unauthenticated users cannot read or write Grow Group data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("transactions").doc("tx1").set({
    txCode: "GG-EXP-1",
    txType: "EXPENSE",
    amountLaari: 15000,
    direction: "OUT",
    paymentMethod: "CASH",
    category: "Transportation",
    partyName: "Driver",
    description: "Trip",
    txDate: "2026-12-22",
    txTime: "10:00:00",
    status: "ACTIVE",
    createdByName: "Operator",
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Owner can create valid profile; non-bootstrap user cannot self-assign SUPER_ADMIN", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "user@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Unauthorized Admin",
      email: "user@example.com",
      designation: "ADMIN",
      role: "SUPER_ADMIN",
      pinConfigured: true,
      themeMode: "SYSTEM",
      backupSchedule: "DAILY",
      openingCashLaari: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Head Operator",
      email: "user@example.com",
      designation: "HEAD OF OPERATION",
      role: "HEAD_OF_OPERATION",
      pinConfigured: true,
      themeMode: "SYSTEM",
      backupSchedule: "DAILY",
      openingCashLaari: 500000,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Transactions allow create & soft reversal, forbid hard delete and cross-user read", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001");
  await assertSucceeds(
    txRef.set({
      txCode: "GG-RCV-20261222-001",
      txType: "FUND_RECEIVED",
      amountLaari: 1250000,
      direction: "IN",
      paymentMethod: "CASH",
      category: "Company Fund",
      partyName: "Finance Office",
      description: "Weekly HVAC float",
      txDate: "2026-12-22",
      txTime: "09:30:00",
      status: "ACTIVE",
      createdByName: "Head of Operation",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001").get());
  await assertSucceeds(txRef.update({ status: "REVERSED", reversalReason: "Duplicate entry", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(txRef.delete());
});

test("Audit logs and backups are append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_001");
  await assertSucceeds(
    logRef.set({
      txId: "tx_001",
      txCode: "GG-RCV-20261222-001",
      action: "CREATE",
      reason: "Initial entry",
      beforeSummary: "None",
      afterSummary: "MVR 12,500.00",
      actorName: "Head of Operation",
      timestampLabel: "2026-12-22 09:30 MVT",
      createdAt: now,
    })
  );
  await assertFails(logRef.update({ reason: "Tampered" }));
  await assertFails(logRef.delete());
});

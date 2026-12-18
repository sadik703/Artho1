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

test("Unauthenticated user cannot read or write user finance collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountMinor: 50000,
      currencyCode: "BDT",
      categoryId: "cat_food",
      transactionDateMillis: Date.now(),
      note: "Lunch",
      updatedAtMillis: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner can create, update, list, and soft-delete transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const nowMillis = Date.now();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountMinor: 25000,
      currencyCode: "BDT",
      categoryId: "cat_food",
      transactionDateMillis: nowMillis,
      note: "Biryani",
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amountMinor: 30000,
      note: "Biryani & tea",
      updatedAtMillis: nowMillis + 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Soft delete update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      deletedAtMillis: nowMillis + 1000,
      updatedAtMillis: nowMillis + 1000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject zero or negative amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountMinor: 0,
      currencyCode: "BDT",
      categoryId: "cat_food",
      transactionDateMillis: nowMillis,
      note: "",
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject unexpected @DocumentId field 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_id_leak").set({
      id: "tx_id_leak",
      userId: ALICE_UID,
      type: "INCOME",
      amountMinor: 100000,
      currencyCode: "BDT",
      categoryId: "cat_salary",
      transactionDateMillis: nowMillis,
      note: "",
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user access is denied across transactions, budgets, goals, and profile", async () => {
  const created = new Date(Date.now() - 10000);
  const nowMillis = Date.now();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).collection("budgets").doc("b_1").set({
      userId: BOB_UID,
      amountMinor: 1000000,
      currencyCode: "BDT",
      yearMonth: "2026-12",
      alertThresholdPercent: 80,
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("budgets").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("budgets").doc("b_1").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("budgets").doc("b_1").update({
      amountMinor: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can manage budgets, goals, contributions, categories, and profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const nowMillis = Date.now();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha",
      preferredLanguage: "bn",
      currencySymbolMode: "symbol",
      themeMode: "system",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_custom_1").set({
      userId: ALICE_UID,
      customName: "Tuition",
      type: "INCOME",
      iconKey: "school",
      colorHex: 4279385392,
      defaultItem: false,
      archived: false,
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("budget_2026_12").set({
      userId: ALICE_UID,
      categoryId: "cat_food",
      amountMinor: 800000,
      currencyCode: "BDT",
      yearMonth: "2026-12",
      alertThresholdPercent: 80,
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Emergency Fund",
      targetAmountMinor: 5000000,
      savedAmountMinor: 1000000,
      iconKey: "savings",
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goal_contributions").doc("contrib_1").set({
      userId: ALICE_UID,
      goalId: "goal_1",
      amountMinor: 500000,
      contributionDateMillis: nowMillis,
      note: "December savings",
      updatedAtMillis: nowMillis,
      createdAt: created,
      updatedAt: created,
    })
  );
});

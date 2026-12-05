const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seller_123";
const BOB_UID = "bob_seller_456";
const OWNER_ADMIN_UID = "owner_admin_001";
const PROMOTED_ADMIN_UID = "promoted_admin_002";
const OWNER_EMAIL = "blackmatta2006@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function validUserPayload(uid, email = "alice@example.com", overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    fullName: "Aarav Kumar",
    email,
    phone: "+919876543210",
    kycStatus: "PENDING",
    accountStatus: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validUpiPayoutPayload(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    methodType: "UPI",
    label: "Primary GPay",
    holderName: "Aarav Kumar",
    upiId: "aarav@okhdfcbank",
    primaryMethod: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validSellOrderPayload(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    userName: "Aarav Kumar",
    userPhone: "+919876543210",
    userEmail: "alice@example.com",
    amountUsdt: 150.0,
    rateInr: 89.5,
    totalInr: 13425.0,
    network: "TRC20",
    depositAddress: "TXYZopYRdj2D9XRtbG411XZZ3kM5VkAeBf",
    txHash: "8f3c2e1b9a7d6c5e4f3a2b1c0d9e8f7a6b5c4d3e",
    payoutType: "UPI",
    payoutSummary: "aarav@okhdfcbank",
    payoutHolderName: "Aarav Kumar",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPlatformConfigPayload(adminUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    usdtSellRateInr: 89.5,
    minUsdt: 10.0,
    maxUsdt: 50000.0,
    trc20Address: "TXYZopYRdj2D9XRtbG411XZZ3kM5VkAeBf",
    bep20Address: "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
    polygonAddress: "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
    deskActive: true,
    announcement: "Instant INR payouts active 24x7 via UPI & IMPS.",
    updatedBy: adminUid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("platform_config").doc("exchange_rates").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(db.collection("sell_orders").get());
  await assertFails(db.collection("admins").get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofedAdminDb
      .collection("platform_config")
      .doc("exchange_rates")
      .set(validPlatformConfigPayload("spoof_uid"))
  );
  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(spoofedAdminDb.collection("sell_orders").get());
});

test("User registration, PII isolation, and shadow-update protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid Kotlin sign-up profile create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Reject ghost field / role escalation on create
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(validUserPayload(BOB_UID, "bob@example.com", { role: "admin" }))
  );

  // Reject self-verifying KYC on create
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(validUserPayload(BOB_UID, "bob@example.com", { kycStatus: "VERIFIED" }))
  );

  // Reject future timestamp
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(validUserPayload(BOB_UID, "bob@example.com", { createdAt: futureDate() }))
  );

  // PII isolation: Bob cannot read or modify Alice's profile or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hijacked", updatedAt: pastDate() })
  );

  // Alice can update allowed contact fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Aarav K.",
      phone: "+919999888877",
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot self-approve KYC or mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "VERIFIED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("User payout methods subcollection: owner CRUD and cross-user isolation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const alicePayouts = aliceDb.collection("users").doc(ALICE_UID).collection("payout_methods");
  await assertSucceeds(alicePayouts.doc("pm_1").set(validUpiPayoutPayload(ALICE_UID)));
  await assertSucceeds(alicePayouts.get());

  // Partial update on own payout method succeeds
  await assertSucceeds(
    alicePayouts.doc("pm_1").update({
      label: "Updated UPI",
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot list, read, or delete Alice's payout methods
  const bobViewAlicePayouts = bobDb.collection("users").doc(ALICE_UID).collection("payout_methods");
  await assertFails(bobViewAlicePayouts.get());
  await assertFails(bobViewAlicePayouts.doc("pm_1").get());
  await assertFails(bobViewAlicePayouts.doc("pm_1").delete());

  // Alice can delete her own payout method
  await assertSucceeds(alicePayouts.doc("pm_1").delete());
});

test("Sell orders: Kotlin create/query alignment, cancellation, and frozen-account guard", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminCtxDb = ctx.firestore();
    await adminCtxDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
    await adminCtxDb
      .collection("users")
      .doc(BOB_UID)
      .set(validUserPayload(BOB_UID, "bob@example.com", { accountStatus: "FROZEN" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Active user creates valid PENDING sell order (no id field, no admin fields)
  await assertSucceeds(
    aliceDb.collection("sell_orders").doc("order_1").set(validSellOrderPayload(ALICE_UID))
  );

  // Reject creating order with PAID status or utrNumber
  await assertFails(
    aliceDb
      .collection("sell_orders")
      .doc("order_bad_1")
      .set(validSellOrderPayload(ALICE_UID, { status: "PAID" }))
  );
  await assertFails(
    aliceDb
      .collection("sell_orders")
      .doc("order_bad_2")
      .set(validSellOrderPayload(ALICE_UID, { utrNumber: "FAKEUTR12345" }))
  );

  // Reject frozen account creating sell order
  await assertFails(
    bobDb.collection("sell_orders").doc("order_frozen").set(validSellOrderPayload(BOB_UID))
  );

  // Query alignment: scoped query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(
    aliceDb.collection("sell_orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("sell_orders").get());
  await assertFails(bobDb.collection("sell_orders").doc("order_1").get());

  // Seller can cancel own PENDING order
  await assertSucceeds(
    aliceDb.collection("sell_orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal lock: seller cannot modify CANCELLED order back to PENDING or PAID
  await assertFails(
    aliceDb.collection("sell_orders").doc("order_1").update({
      status: "PAID",
      updatedAt: pastDate(200),
    })
  );
});

test("Bootstrapped Admin & Promoted Admin: config, user KYC, and order settlement", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
    await db.collection("sell_orders").doc("order_1").set(validSellOrderPayload(ALICE_UID));
  });

  const ownerAdminDb = testEnv
    .authenticatedContext(OWNER_ADMIN_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Admin creates & updates live exchange rate config; regular user can get (not list/write)
  await assertSucceeds(
    ownerAdminDb
      .collection("platform_config")
      .doc("exchange_rates")
      .set(validPlatformConfigPayload(OWNER_ADMIN_UID))
  );
  await assertSucceeds(aliceDb.collection("platform_config").doc("exchange_rates").get());
  await assertFails(aliceDb.collection("platform_config").get());
  await assertFails(
    aliceDb.collection("platform_config").doc("exchange_rates").update({
      usdtSellRateInr: 999.0,
      updatedAt: pastDate(500),
    })
  );

  // Admin lists all users and verifies Alice KYC
  await assertSucceeds(ownerAdminDb.collection("users").get());
  await assertSucceeds(
    ownerAdminDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "VERIFIED",
      updatedAt: pastDate(500),
    })
  );

  // Admin lists all sell orders and marks order PAID with UTR
  await assertSucceeds(ownerAdminDb.collection("sell_orders").get());
  await assertSucceeds(
    ownerAdminDb.collection("sell_orders").doc("order_1").update({
      status: "PAID",
      utrNumber: "UTR429384719283",
      adminNote: "IMPS settled to UPI",
      processedBy: OWNER_ADMIN_UID,
      updatedAt: pastDate(400),
    })
  );

  // Admin cannot tamper with immutable amountUsdt during order processing
  await assertFails(
    ownerAdminDb.collection("sell_orders").doc("order_1").update({
      amountUsdt: 1.0,
      status: "PAID",
      processedBy: OWNER_ADMIN_UID,
      updatedAt: pastDate(300),
    })
  );

  // Admin promotes a second admin via /admins/{uid}
  const ts = pastDate(500);
  await assertSucceeds(
    ownerAdminDb.collection("admins").doc(PROMOTED_ADMIN_UID).set({
      email: "ops@swapdesk.in",
      displayName: "Ops Manager",
      grantedBy: OWNER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Promoted admin can now list orders and update rates
  const promotedDb = testEnv.authenticatedContext(PROMOTED_ADMIN_UID).firestore();
  await assertSucceeds(promotedDb.collection("sell_orders").get());
  await assertSucceeds(
    promotedDb.collection("platform_config").doc("exchange_rates").update({
      usdtSellRateInr: 90.25,
      updatedBy: PROMOTED_ADMIN_UID,
      updatedAt: pastDate(200),
    })
  );
});

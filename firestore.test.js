const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "Bg1roNmoIRYTHGpHBdPHCpWu8Ao1";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("blood_donors").get());
  await assertFails(db.collection("blood_requests").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("notices").get());
});

test("User profile: owner creates USER, cannot self-promote to ADMIN, cannot read other user PII", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      fullName: "Alice Rahman",
      photoUri: "",
      phone: "01711111111",
      email: "alice@example.com",
      bloodGroup: "O+",
      district: "ঢাকা (Dhaka)",
      upazila: "ধানমন্ডি",
      address: "",
      dateOfBirth: "",
      availability: "AVAILABLE",
      role: "USER",
      isSuspended: false,
      shareContactConsent: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot read another user's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Cannot self-promote role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Valid partial update preserving createdAt and role
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice K. Rahman",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Cannot list all users as non-admin
  await assertFails(aliceDb.collection("users").get());
});

test("Super Admin UID can list users, assign ADMIN role, and manage app_settings", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      fullName: "Alice Rahman",
      bloodGroup: "O+",
      role: "USER",
      isSuspended: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(superDb.collection("users").get());
  await assertSucceeds(
    superDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    superDb.collection("app_settings").doc("helpline").set({
      value: "999",
      updatedByUid: SUPER_ADMIN_UID,
      updatedAt: now,
    })
  );
  // Regular user cannot write app_settings
  await assertFails(
    aliceDb.collection("app_settings").doc("helpline").set({
      value: "000",
      updatedByUid: ALICE_UID,
      updatedAt: now,
    })
  );
});

test("Donation history: donor cannot self-verify, filtered query succeeds, admin can verify", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();

  await assertFails(
    aliceDb.collection("donation_history").doc("hist_1").set({
      donorUserId: ALICE_UID,
      donorName: "Alice",
      requestId: "req_1",
      bloodGroup: "O+",
      hospitalOrLocation: "DMCH",
      donationDate: "31 Dec 2026",
      isVerified: true,
      verifiedByUid: ALICE_UID,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("donation_history").doc("hist_1").set({
      donorUserId: ALICE_UID,
      donorName: "Alice",
      requestId: "req_1",
      bloodGroup: "O+",
      hospitalOrLocation: "DMCH",
      donationDate: "31 Dec 2026",
      isVerified: false,
      verifiedByUid: "",
      createdAt: now,
    })
  );

  // Scoped query matches rule
  await assertSucceeds(
    aliceDb.collection("donation_history").where("donorUserId", "==", ALICE_UID).get()
  );
  // Unfiltered query denied for non-admin
  await assertFails(aliceDb.collection("donation_history").get());
  // Super Admin verifies donation
  await assertSucceeds(
    superDb.collection("donation_history").doc("hist_1").update({
      isVerified: true,
      verifiedByUid: SUPER_ADMIN_UID,
    })
  );
});

test("Blood requests, donor responses, and query-aligned contributions/notifications", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("blood_requests").doc("req_1").set({
      requesterId: ALICE_UID,
      requesterName: "Alice",
      patientName: "Patient X",
      bloodGroup: "B+",
      hospitalName: "DMCH",
      hospitalAddress: "Dhaka",
      district: "ঢাকা (Dhaka)",
      upazila: "ধানমন্ডি",
      unitsNeeded: 2,
      unitsFulfilled: 0,
      requiredDateTime: "Today 5 PM",
      contactNumber: "01711111111",
      emergencyPriority: "CRITICAL",
      details: "",
      status: "SEARCHING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("blood_requests").doc("req_1").collection("responses").doc(BOB_UID).set({
      requestId: "req_1",
      donorUserId: BOB_UID,
      donorName: "Bob",
      donorBloodGroup: "B+",
      donorPhone: "01811111111",
      contactShared: true,
      responseStatus: "ACCEPTED",
      note: "",
      respondedAt: now,
    })
  );

  // Contributions: must start PENDING; public query only sees VERIFIED
  await assertSucceeds(
    aliceDb.collection("contributions").doc("con_1").set({
      contributorUserId: ALICE_UID,
      contributorName: "Alice",
      hideNamePublicly: false,
      amountBdt: 500,
      purpose: "Campaign",
      paymentReference: "TXN12345",
      verificationStatus: "PENDING",
      verifiedByUid: "",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("contributions").where("verificationStatus", "==", "VERIFIED").get()
  );
  await assertFails(bobDb.collection("contributions").get());

  // Notifications: scoped query succeeds
  await assertSucceeds(
    bobDb.collection("notifications").where("recipientUid", "in", ["", BOB_UID]).get()
  );
  await assertFails(bobDb.collection("notifications").get());

  // Blood request: requester CANNOT accept/respond to their own request
  await assertFails(
    aliceDb.collection("blood_requests").doc("req_1").collection("responses").doc(ALICE_UID).set({
      requestId: "req_1",
      donorUserId: ALICE_UID,
      donorName: "Alice",
      donorBloodGroup: "O+",
      donorPhone: "01711111111",
      contactShared: true,
      responseStatus: "ACCEPTED",
      note: "",
      respondedAt: now,
    })
  );

  // Blood request: other non-owner user CANNOT delete Alice's request
  await assertFails(bobDb.collection("blood_requests").doc("req_1").delete());

  // Blood request: owner (Alice) CAN delete her own request
  await assertSucceeds(aliceDb.collection("blood_requests").doc("req_1").delete());
});

test("Admin can manage donation payment settings, regular user cannot, non-donation keys remain Super Admin only", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      fullName: "Admin Alice",
      bloodGroup: "O+",
      role: "ADMIN",
      isSuspended: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Admin can update bKash/Nagad donation payment numbers
  await assertSucceeds(
    adminDb.collection("app_settings").doc("donation_bkash_number").set({
      value: "01700000000",
      updatedByUid: ALICE_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_settings").doc("donation_nagad_number").set({
      value: "01800000000",
      updatedByUid: ALICE_UID,
      updatedAt: now,
    })
  );

  // Admin cannot update non-donation system keys (e.g., latest_version_code)
  await assertFails(
    adminDb.collection("app_settings").doc("latest_version_code").set({
      value: "2",
      updatedByUid: ALICE_UID,
      updatedAt: now,
    })
  );

  // Regular user cannot update donation payment numbers
  await assertFails(
    bobDb.collection("app_settings").doc("donation_bkash_number").set({
      value: "01900000000",
      updatedByUid: BOB_UID,
      updatedAt: now,
    })
  );
});

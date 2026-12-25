const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_virk_1";
const ADMIN_EMAIL = "sardari1319@gmail.com";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function userDb(uid, email = `${uid}@example.com`) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: true })
    .firestore();
}

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("photos").get());
  await assertFails(db.collection("photoAssets").doc("p1").get());
  await assertFails(db.collection("payments").get());
  await assertFails(db.collection("unlocks").get());
  await assertFails(db.collection("settings").doc("paymentConfig").get());
});

test("Email spoofing with email_verified=false is denied admin access", async () => {
  const spoof = unverifiedAdminDb();
  const now = pastDate();
  await assertFails(
    spoof.collection("photos").doc("photo_spoof").set({
      title: "Spoof",
      area: "Nowhere",
      priceAed: 100,
      published: true,
      createdBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoof.collection("users").get());
});

test("Users can self-register as inactive only; admin links them with one click", async () => {
  const alice = userDb(ALICE_UID, "alice@gmail.com");
  const bob = userDb(BOB_UID, "bob@gmail.com");
  const admin = adminDb();
  const now = pastDate();

  // Self-register as active=true must FAIL
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@gmail.com",
      referenceCode: "PL-ALICE1",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-register as active=false succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@gmail.com",
      referenceCode: "PL-ALICE1",
      active: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read & list denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // User cannot self-activate
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      active: true,
      updatedAt: pastDate(1000),
    })
  );

  // User can update own name
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      name: "Alice Updated",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list and approve/link user with one click
  await assertSucceeds(admin.collection("users").get());
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).update({
      active: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Locked photoAssets cannot be read until admin creates unlock record", async () => {
  const admin = adminDb();
  const alice = userDb(ALICE_UID, "alice@gmail.com");
  const bob = userDb(BOB_UID, "bob@gmail.com");
  const now = pastDate();

  // Admin creates listing + protected asset
  await assertSucceeds(
    admin.collection("photos").doc("photo_1").set({
      title: "Al Gheil Plot",
      area: "Ras Al Khaimah",
      priceAed: 100,
      published: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("photoAssets").doc("photo_1").set({
      photoId: "photo_1",
      imageBase64: "dGVzdGltYWdl",
      locationDetails: "Near main road, gate 4",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin can read published listing metadata (matching Kotlin query)
  await assertSucceeds(
    alice.collection("photos").where("published", "==", true).get()
  );

  // Non-admin cannot read locked asset before unlock
  await assertFails(alice.collection("photoAssets").doc("photo_1").get());
  await assertFails(alice.collection("photoAssets").get());

  // Customer submits Botim payment proof (status must be 'pending')
  await assertFails(
    alice.collection("payments").doc("pay_bad").set({
      userId: ALICE_UID,
      userName: "Alice",
      referenceCode: "PL-ALICE1",
      photoId: "photo_1",
      photoTitle: "Al Gheil Plot",
      amountAed: 100,
      method: "botim",
      proofBase64: "cHJvb2Y=",
      note: "TXN 123",
      status: "approved",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("payments").doc("pay_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      referenceCode: "PL-ALICE1",
      photoId: "photo_1",
      photoTitle: "Al Gheil Plot",
      amountAed: 100,
      method: "botim",
      proofBase64: "cHJvb2Y=",
      note: "TXN 123",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot see Alice's payment
  await assertFails(bob.collection("payments").doc("pay_1").get());
  await assertFails(alice.collection("payments").get()); // unfiltered denied
  await assertSucceeds(
    alice.collection("payments").where("userId", "==", ALICE_UID).get()
  );

  // Admin approves payment and creates deterministic unlock record
  await assertSucceeds(
    admin.collection("payments").doc("pay_1").update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    admin.collection("unlocks").doc(`${ALICE_UID}_photo_1`).set({
      userId: ALICE_UID,
      photoId: "photo_1",
      unlocked: true,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Now Alice CAN read photoAssets/photo_1, while Bob still CANNOT
  await assertSucceeds(alice.collection("photoAssets").doc("photo_1").get());
  await assertFails(bob.collection("photoAssets").doc("photo_1").get());
});

test("Only admin can write Botim & e& money paymentConfig; signed-in users can read it", async () => {
  const admin = adminDb();
  const alice = userDb(ALICE_UID);
  const now = pastDate();

  await assertFails(
    alice.collection("settings").doc("paymentConfig").set({
      botimNumber: "+971500000000",
      botimName: "Hacker",
      eMoneyNumber: "+971500000000",
      eMoneyName: "Hacker",
      instructions: "Pay me",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("settings").doc("paymentConfig").set({
      botimNumber: "+971501234567",
      botimName: "Virk",
      eMoneyNumber: "+971501234567",
      eMoneyName: "Virk",
      instructions: "Send AED via Botim or e& money then upload screenshot.",
      updatedAt: now,
    })
  );

  await assertSucceeds(alice.collection("settings").doc("paymentConfig").get());
  await assertFails(alice.collection("settings").get());
});

test("Locked video, audio, and extra photos inside folder stay locked until approved", async () => {
  const admin = adminDb();
  const alice = userDb(ALICE_UID, "alice@gmail.com");
  const bob = userDb(BOB_UID, "bob@gmail.com");
  const now = pastDate();

  await assertSucceeds(
    admin.collection("photos").doc("folder_1").set({
      title: "Full Media Folder",
      area: "Dubai",
      priceAed: 150,
      published: true,
      createdBy: ADMIN_UID,
      photoCount: 2,
      videoCount: 1,
      audioCount: 1,
      hasLocation: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("photoAssets").doc("folder_1").collection("media").doc("vid_1").set({
      photoId: "folder_1",
      type: "video",
      title: "Walkthrough Video",
      mimeType: "video/mp4",
      inlineBase64: "",
      chunkCount: 1,
      externalUrl: "",
      durationSec: 12,
      sizeBytes: 2048,
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    admin.collection("photoAssets").doc("folder_1").collection("media").doc("vid_1").collection("chunks").doc("c_0").set({
      index: 0,
      data: "dmlkZW9jaHVuaw==",
      createdAt: now,
    })
  );

  // Alice cannot read locked video or chunk before unlock
  await assertFails(alice.collection("photoAssets").doc("folder_1").collection("media").get());
  await assertFails(alice.collection("photoAssets").doc("folder_1").collection("media").doc("vid_1").collection("chunks").get());

  // Non-admin cannot upload media into folder
  await assertFails(
    alice.collection("photoAssets").doc("folder_1").collection("media").doc("evil").set({
      photoId: "folder_1",
      type: "audio",
      title: "Injected",
      mimeType: "audio/mp4",
      inlineBase64: "YWJj",
      chunkCount: 0,
      externalUrl: "",
      durationSec: 1,
      sizeBytes: 3,
      sortOrder: 9,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin unlocks folder_1 for Alice
  await assertSucceeds(
    admin.collection("unlocks").doc(`${ALICE_UID}_folder_1`).set({
      userId: ALICE_UID,
      photoId: "folder_1",
      unlocked: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice CAN now read media and chunks; Bob still CANNOT
  await assertSucceeds(alice.collection("photoAssets").doc("folder_1").collection("media").get());
  await assertSucceeds(alice.collection("photoAssets").doc("folder_1").collection("media").doc("vid_1").collection("chunks").get());
  await assertFails(bob.collection("photoAssets").doc("folder_1").collection("media").get());
  await assertFails(bob.collection("photoAssets").doc("folder_1").collection("media").doc("vid_1").collection("chunks").get());
});

test("Sold folder belongs exclusively to buyer and is removed from all other users", async () => {
  const admin = adminDb();
  const alice = userDb(ALICE_UID, "alice@gmail.com");
  const bob = userDb(BOB_UID, "bob@gmail.com");
  const now = pastDate();

  await assertSucceeds(
    admin.collection("photos").doc("excl_1").set({
      title: "Exclusive Folder",
      area: "Sharjah",
      priceAed: 200,
      published: true,
      createdBy: ADMIN_UID,
      photoCount: 1,
      videoCount: 0,
      audioCount: 0,
      hasLocation: true,
      soldToUserId: "",
      soldToUserName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Before sale both Alice & Bob can see published listing
  await assertSucceeds(alice.collection("photos").where("published", "==", true).get());
  await assertSucceeds(bob.collection("photos").where("published", "==", true).get());

  // Admin approves Alice's purchase -> published=false, soldToUserId=ALICE_UID
  await assertSucceeds(
    admin.collection("photos").doc("excl_1").update({
      published: false,
      soldToUserId: ALICE_UID,
      soldToUserName: "Alice",
      soldAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Alice CAN read her purchased folder; Bob is DENIED direct read!
  await assertSucceeds(alice.collection("photos").where("soldToUserId", "==", ALICE_UID).get());
  await assertSucceeds(alice.collection("photos").doc("excl_1").get());
  await assertFails(bob.collection("photos").doc("excl_1").get());
  await assertFails(bob.collection("photos").where("soldToUserId", "==", ALICE_UID).get());
});



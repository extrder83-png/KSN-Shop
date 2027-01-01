const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "extrder83@gmail.com";
const USER_UID = "regular_user_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function unverifiedAdminSpoofContext() {
  return testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function regularUserContext() {
  return testEnv.authenticatedContext(USER_UID, {
    email: "viewer@example.com",
    email_verified: true,
  });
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

test("Public users can read categories and captions, but cannot write", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("categories").doc("love").set({
      name: "ভালোবাসা",
      emoji: "❤️",
      order: 0,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("captions").doc("cap_1").set({
      categoryId: "love",
      categoryName: "ভালোবাসা",
      categoryEmoji: "❤️",
      text: "ভালোবাসা মানেই পাশে থাকা।",
      gradientId: "sunset_glow",
      userId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("categories").orderBy("order").get());
  await assertSucceeds(unauthDb.collection("captions").orderBy("createdAt", "desc").get());
  await assertFails(
    unauthDb.collection("categories").doc("hack").set({
      name: "হ্যাক",
      emoji: "⚠️",
      order: 9,
      createdBy: "anon",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("captions").doc("cap_1").delete());
});

test("Regular signed-in user and unverified spoof email cannot write or escalate admin", async () => {
  const now = new Date(Date.now() - 2000);
  const userDb = regularUserContext().firestore();
  const spoofDb = unverifiedAdminSpoofContext().firestore();

  await assertFails(
    userDb.collection("admins").doc(USER_UID).set({ role: "admin" })
  );
  await assertFails(
    userDb.collection("categories").doc("love").set({
      name: "ভালোবাসা",
      emoji: "❤️",
      order: 0,
      createdBy: USER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    spoofDb.collection("categories").doc("love").set({
      name: "ভালোবাসা",
      emoji: "❤️",
      order: 0,
      createdBy: "spoof_999",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified admin can create, update, and delete categories and captions matching Kotlin payloads", async () => {
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const db = adminContext().firestore();

  await assertSucceeds(
    db.collection("categories").doc("love").set({
      name: "ভালোবাসা",
      emoji: "❤️",
      order: 0,
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Caption create with optional imageUrl omitted (matches .filterValues { it != null })
  await assertSucceeds(
    db.collection("captions").doc("cap_1").set({
      categoryId: "love",
      categoryName: "ভালোবাসা",
      categoryEmoji: "❤️",
      text: "তুমি পাশে থাকলে প্রতিটি দিন সুন্দর।",
      gradientId: "rose_velvet",
      userId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Caption create with valid HTTPS imageUrl
  await assertSucceeds(
    db.collection("captions").doc("cap_2").set({
      categoryId: "love",
      categoryName: "ভালোবাসা",
      categoryEmoji: "❤️",
      text: "নীরব ভালোবাসাও কথা বলে।",
      gradientId: "midnight_aurora",
      imageUrl: "https://example.com/bg.jpg",
      userId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves createdAt and userId
  await assertSucceeds(
    db.collection("captions").doc("cap_1").update({
      text: "আপডেট করা বাংলা ক্যাপশন।",
      gradientId: "emerald_noor",
      updatedAt: updated,
    })
  );

  // Reject ghost field, invalid gradient, non-HTTPS imageUrl, and @DocumentId `id`
  await assertFails(
    db.collection("captions").doc("cap_bad_1").set({
      id: "cap_bad_1",
      categoryId: "love",
      categoryName: "ভালোবাসা",
      categoryEmoji: "❤️",
      text: "Bad id field",
      gradientId: "sunset_glow",
      userId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    db.collection("captions").doc("cap_bad_2").set({
      categoryId: "love",
      categoryName: "ভালোবাসা",
      categoryEmoji: "❤️",
      text: "Bad url",
      gradientId: "sunset_glow",
      imageUrl: "http://insecure.example.com/a.jpg",
      userId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    db.collection("captions").doc("cap_bad_3").set({
      categoryId: "nonexistent_cat",
      categoryName: "অজানা",
      categoryEmoji: "❓",
      text: "Orphaned caption",
      gradientId: "sunset_glow",
      userId: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    db.collection("captions").doc("cap_1").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    db.collection("captions").doc("cap_1").update({
      gradientId: "unknown_gradient",
      updatedAt: updated,
    })
  );
  await assertFails(
    db.collection("captions").doc("cap_1").update({
      text: "Future timestamp",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(db.collection("captions").doc("cap_1").delete());
  await assertSucceeds(db.collection("categories").doc("love").delete());
});

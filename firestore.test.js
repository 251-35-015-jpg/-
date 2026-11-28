const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "abidabone2020@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

function buildUserPayload(uid, name, username) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    fullName: name,
    username,
    usernameLower: username.toLowerCase(),
    fullNameLower: name.toLowerCase(),
    bio: "ঢাকা থেকে বলছি",
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    accountStatus: "active",
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildPrivateInfoPayload(uid, email) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    email,
    profileVisibility: "public",
    darkMode: false,
    notifyLikes: true,
    notifyComments: true,
    notifyFollows: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildPostPayload(authorId, authorName, authorUsername) {
  const ts = pastDate(4000);
  return {
    authorId,
    authorName,
    authorUsername,
    content: "বন্ধুমেলায় আমার প্রথম বাংলা পোস্ট!",
    category: "general",
    visibility: "public",
    likeCount: 0,
    loveCount: 0,
    commentCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").where("accountStatus", "==", "active").get());
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildUserPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );
});

test("User profile creation, PII isolation, and shadow update prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Alice creates her own profile and private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserPayload(ALICE_UID, "আলিয়া রহমান", "aliya_bd"))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info")
      .set(buildPrivateInfoPayload(ALICE_UID, "alice@example.com"))
  );

  // Alice can update her own bio
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "বই পড়তে ভালোবাসি",
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot self-suspend or inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "suspended",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Bob can query active users (matching Kotlin query) and read public profile,
  // but CANNOT read Alice's private PII doc
  await assertSucceeds(
    bobDb.collection("users").where("accountStatus", "==", "active").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
  // Unfiltered users list fails
  await assertFails(bobDb.collection("users").get());
});

test("Posts, reactions, and comments lifecycle + query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(buildUserPayload(BOB_UID, "বব", "bob_dhaka"))
  );

  const postId = "post_101";
  await assertSucceeds(
    aliceDb.collection("posts").doc(postId).set(buildPostPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );

  // Reject post with extra @DocumentId 'id' key
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      ...buildPostPayload(ALICE_UID, "আলিয়া", "aliya_bd"),
    })
  );

  // Aligned public feed query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob reacts with love and increments loveCount by 1
  const ts = pastDate(1000);
  await assertSucceeds(
    bobDb.collection("posts").doc(postId).collection("reactions").doc(BOB_UID).set({
      postId,
      userId: BOB_UID,
      reactionType: "love",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc(postId).update({
      loveCount: 1,
      updatedAt: ts,
    })
  );

  // Bob cannot jump loveCount by +5
  await assertFails(
    bobDb.collection("posts").doc(postId).update({
      loveCount: 6,
      updatedAt: ts,
    })
  );

  // Bob creates a comment and reads active comments
  await assertSucceeds(
    bobDb.collection("posts").doc(postId).collection("comments").doc("cmt_1").set({
      postId,
      authorId: BOB_UID,
      authorName: "বব",
      authorUsername: "bob_dhaka",
      text: "দারুণ লিখেছেন!",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc(postId).collection("comments").where("status", "==", "active").get()
  );

  // Bob cannot edit Alice's post content
  await assertFails(
    bobDb.collection("posts").doc(postId).update({
      content: "হ্যাক করা পোস্ট",
      updatedAt: ts,
    })
  );
});

test("Blocking prevents follow, reaction, comment, and notification from blocked user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(buildUserPayload(BOB_UID, "বব", "bob_dhaka"))
  );
  const postId = "post_alice_1";
  await assertSucceeds(
    aliceDb.collection("posts").doc(postId).set(buildPostPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );

  // Alice blocks Bob
  const ts = pastDate(1000);
  await assertSucceeds(
    aliceDb.collection("blocks").doc(`${ALICE_UID}_${BOB_UID}`).set({
      blockerId: ALICE_UID,
      blockedId: BOB_UID,
      blockedName: "বব",
      blockedUsername: "bob_dhaka",
      createdAt: ts,
    })
  );

  // Bob is now blocked by Alice: follow, reaction, comment, and notification must FAIL
  await assertFails(
    bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerId: BOB_UID,
      followingId: ALICE_UID,
      followerName: "বব",
      followerUsername: "bob_dhaka",
      followingName: "আলিয়া",
      followingUsername: "aliya_bd",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("posts").doc(postId).collection("reactions").doc(BOB_UID).set({
      postId,
      userId: BOB_UID,
      reactionType: "like",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("posts").doc(postId).collection("comments").doc("cmt_blocked").set({
      postId,
      authorId: BOB_UID,
      authorName: "বব",
      authorUsername: "bob_dhaka",
      text: "হ্যালো",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("notifications").doc("notif_blocked").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "বব",
      type: "follow",
      message: "আপনাকে অনুসরণ করেছে",
      readState: false,
      createdAt: ts,
    })
  );
});

test("Admin RBAC, email spoofing protection, report terminal state lock, and audit logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false, // Spoofed unverified email!
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = pastDate(2000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );

  // Alice submits a Bangla report
  const reportId = "rep_1";
  await assertSucceeds(
    aliceDb.collection("reports").doc(reportId).set({
      reporterId: ALICE_UID,
      targetType: "post",
      targetId: "post_99",
      targetOwnerId: BOB_UID,
      targetPreview: "স্প্যাম কনটেন্ট",
      reason: "স্প্যাম",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-admin and spoofed-email admin CANNOT write /admins, resolve reports, publish announcements, or write adminLogs
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "admin" }));
  await assertFails(
    spoofedAdminDb.collection("reports").doc(reportId).update({
      status: "resolved",
      reviewedBy: "spoof_uid",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("announcements").doc("ann_1").set({
      title: "নকল নোটিশ",
      body: "টেস্ট",
      authorId: ALICE_UID,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(realAdminDb.collection("adminLogs").doc("log_bad").delete());

  // Real verified admin CAN resolve report once (terminal lock!), publish announcement, and log audit entry
  await assertSucceeds(
    realAdminDb.collection("reports").doc(reportId).update({
      status: "resolved",
      reviewedBy: ADMIN_UID,
      reviewNote: "পোস্টটি মুছে ফেলা হয়েছে",
      updatedAt: pastDate(500),
    })
  );
  // Terminal state lock: cannot flip resolved report back to pending/ignored
  await assertFails(
    realAdminDb.collection("reports").doc(reportId).update({
      status: "ignored",
      reviewedBy: ADMIN_UID,
      updatedAt: pastDate(200),
    })
  );

  await assertSucceeds(
    realAdminDb.collection("announcements").doc("ann_1").set({
      title: "স্বাগতম বন্ধুমেলায়",
      body: "সকল ব্যবহারকারীর জন্য গুরুত্বপূর্ণ ঘোষণা।",
      authorId: ADMIN_UID,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("announcements").where("published", "==", true).get()
  );

  await assertSucceeds(
    realAdminDb.collection("adminLogs").doc("log_1").set({
      adminId: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      action: "RESOLVE_REPORT",
      targetType: "report",
      targetId: reportId,
      summary: "স্প্যাম রিপোর্ট সমাধান করা হয়েছে",
      createdAt: pastDate(500),
    })
  );
  // Immutable audit logs cannot be updated or deleted even by admin
  await assertFails(
    realAdminDb.collection("adminLogs").doc("log_1").update({ summary: "edited" })
  );
});

test("Reels and video posts allow valid media metadata and enforce duration/content rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserPayload(ALICE_UID, "আলিয়া", "aliya_bd"))
  );

  // Valid Reel post with videoUrl (empty text caption allowed when videoUrl present)
  await assertSucceeds(
    aliceDb.collection("posts").doc("reel_1").set({
      authorId: ALICE_UID,
      authorName: "আলিয়া",
      authorUsername: "aliya_bd",
      content: "",
      videoUrl: "https://example.com/reels/dhaka_sunset.mp4",
      videoDurationSec: 32,
      category: "reel",
      visibility: "public",
      likeCount: 0,
      loveCount: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can query public posts containing the Reel
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );

  // Invalid excessive duration (> 3600s) and invalid category must fail
  await assertFails(
    aliceDb.collection("posts").doc("reel_bad_dur").set({
      authorId: ALICE_UID,
      authorName: "আলিয়া",
      authorUsername: "aliya_bd",
      content: "টেস্ট ভিডিও",
      videoUrl: "https://example.com/long.mp4",
      videoDurationSec: 9000,
      category: "video",
      visibility: "public",
      likeCount: 0,
      loveCount: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("reel_bad_cat").set({
      authorId: ALICE_UID,
      authorName: "আলিয়া",
      authorUsername: "aliya_bd",
      content: "টেস্ট",
      videoUrl: "https://example.com/test.mp4",
      category: "podcast",
      visibility: "public",
      likeCount: 0,
      loveCount: 0,
      commentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

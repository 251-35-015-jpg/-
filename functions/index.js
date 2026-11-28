/**
 * Bondhumela (বন্ধুমেলা) — Reference Firebase Cloud Functions (Gen 2)
 *
 * NOTE: Deploying Cloud Functions and sending FCM pushes requires upgrading
 * the Firebase project to the Blaze (Pay-as-you-go) plan and running:
 *   firebase deploy --only functions
 *
 * Target Enterprise Firestore Database ID:
 *   ai-studio-android-cf71e693-629b-4ec7-b2bf-48a82555fc62
 */

const { onDocumentCreated, onDocumentDeleted } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

const DATABASE_ID = "ai-studio-android-cf71e693-629b-4ec7-b2bf-48a82555fc62";
const db = getFirestore(DATABASE_ID);

/**
 * 1. Send FCM push notification when a new in-app notification document is created,
 *    respecting the recipient's notification preference flags stored in /users/{uid}/private/info.
 */
exports.onNotificationCreated = onDocumentCreated(
  {
    document: "notifications/{notificationId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const notif = snap.data();
    const recipientId = notif.recipientId;
    if (!recipientId) return;

    const privateSnap = await db
      .collection("users")
      .doc(recipientId)
      .collection("private")
      .doc("info")
      .get();

    if (!privateSnap.exists) return;
    const prefs = privateSnap.data() || {};

    if (notif.type === "like" || notif.type === "love") {
      if (prefs.notifyLikes === false) return;
    } else if (notif.type === "comment") {
      if (prefs.notifyComments === false) return;
    } else if (notif.type === "follow") {
      if (prefs.notifyFollows === false) return;
    }

    const fcmToken = prefs.fcmToken;
    if (!fcmToken) return;

    await getMessaging().send({
      token: fcmToken,
      notification: {
        title: "বন্ধুমেলা",
        body: notif.message || "নতুন একটি আপডেট রয়েছে।",
      },
      data: {
        type: String(notif.type || ""),
        postId: String(notif.postId || ""),
        actorId: String(notif.actorId || ""),
      },
    });
  }
);

/**
 * 2. Cascade cleanup when a user profile document is deleted:
 *    removes remaining posts, follows, blocks, and notifications.
 */
exports.onUserDeleted = onDocumentDeleted(
  {
    document: "users/{userId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const userId = event.params.userId;
    const batch = db.batch();

    const [postsSnap, followerSnap, followingSnap, blocksSnap, notifsSnap] = await Promise.all([
      db.collection("posts").where("authorId", "==", userId).limit(200).get(),
      db.collection("follows").where("followerId", "==", userId).limit(200).get(),
      db.collection("follows").where("followingId", "==", userId).limit(200).get(),
      db.collection("blocks").where("blockerId", "==", userId).limit(200).get(),
      db.collection("notifications").where("recipientId", "==", userId).limit(200).get(),
    ]);

    for (const snap of [postsSnap, followerSnap, followingSnap, blocksSnap, notifsSnap]) {
      snap.forEach((doc) => batch.delete(doc.ref));
    }

    batch.delete(db.collection("users").doc(userId).collection("private").doc("info"));
    await batch.commit();
  }
);

/**
 * 3. Audit trail + auto-escalation helper when multiple distinct users report the same post.
 */
exports.onReportCreated = onDocumentCreated(
  {
    document: "reports/{reportId}",
    database: DATABASE_ID,
    region: "asia-south1",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const report = snap.data();
    if (report.targetType !== "post" || !report.targetId) return;

    const sameTargetReports = await db
      .collection("reports")
      .where("targetType", "==", "post")
      .where("targetId", "==", report.targetId)
      .where("status", "==", "pending")
      .get();

    const uniqueReporters = new Set(sameTargetReports.docs.map((d) => d.data().reporterId));
    if (uniqueReporters.size >= 5) {
      await db.collection("posts").doc(report.targetId).update({
        visibility: "removed",
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
  }
);

package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BlockItem
import com.example.data.model.FollowItem
import com.example.data.model.NotificationItem
import com.example.data.model.ReportItem
import com.example.data.model.ReportReason
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী গুগল দিয়ে সাইন ইন করা নেই।")

    fun observeMyFollowing(userId: String): Flow<List<FollowItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "follows")
                    }
                    throw error
                }
        )
    }

    fun observeMyFollowers(userId: String): Flow<List<FollowItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("follows")
                .whereEqualTo("followingId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "follows")
                    }
                    throw error
                }
        )
    }

    fun observeBlockedUsers(userId: String): Flow<List<BlockItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("blocks")
                .whereEqualTo("blockerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "blocks")
                    }
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", uid)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "notifications")
                    }
                    throw error
                }
        )
    }

    suspend fun toggleFollow(
        me: UserProfile,
        target: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Boolean> =
        try {
            val uid = requireUserId()
            require(uid != target.userId) { "নিজেকে অনুসরণ করা যাবে না।" }
            val followId = "${uid}_${target.userId}"
            val followRef = db.collection("follows").document(followId)
            val meRef = db.collection("users").document(uid)
            val targetRef = db.collection("users").document(target.userId)

            val nowFollowing = db.runTransaction { tx ->
                val followSnap = tx.get(followRef)
                val meSnap = tx.get(meRef)
                val targetSnap = tx.get(targetRef)
                val meFollowing = meSnap.getLong("followingCount") ?: 0L
                val targetFollowers = targetSnap.getLong("followersCount") ?: 0L

                if (followSnap.exists() || currentlyFollowing) {
                    if (followSnap.exists()) {
                        tx.delete(followRef)
                        tx.update(
                            meRef,
                            mapOf(
                                "followingCount" to (meFollowing - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            targetRef,
                            mapOf(
                                "followersCount" to (targetFollowers - 1L).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    false
                } else {
                    val followItem = FollowItem(
                        followerId = uid,
                        followingId = target.userId,
                        followerName = me.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                        followerUsername = me.username.ifBlank { "member" },
                        followerPhotoData = me.photoData,
                        followingName = target.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                        followingUsername = target.username.ifBlank { "member" },
                        followingPhotoData = target.photoData
                    )
                    tx.set(followRef, followItem.toCreateMap())
                    tx.update(
                        meRef,
                        mapOf(
                            "followingCount" to (meFollowing + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        targetRef,
                        mapOf(
                            "followersCount" to (targetFollowers + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    true
                }
            }.await()

            if (nowFollowing) {
                val notif = NotificationItem(
                    recipientId = target.userId,
                    actorId = uid,
                    actorName = me.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                    actorPhotoData = me.photoData,
                    type = "follow",
                    message = "${me.fullName} আপনাকে অনুসরণ করা শুরু করেছেন।"
                )
                runCatching {
                    db.collection("notifications").document().set(notif.toCreateMap()).await()
                }
            }
            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows/${auth.currentUser?.uid}_${target.userId}")
            Result.failure(e)
        }

    suspend fun blockUser(meUid: String, target: UserProfile): Result<Unit> =
        try {
            val uid = requireUserId()
            check(uid == meUid && uid != target.userId)
            val blockId = "${uid}_${target.userId}"
            val blockItem = BlockItem(
                blockerId = uid,
                blockedId = target.userId,
                blockedName = target.fullName.ifBlank { "ব্যবহারকারী" },
                blockedUsername = target.username.ifBlank { "user" }
            )
            db.collection("blocks").document(blockId).set(blockItem.toCreateMap()).await()

            // Remove follow link if present
            val followA = db.collection("follows").document("${uid}_${target.userId}")
            if (followA.get().await().exists()) {
                followA.delete().await()
            }
            val followB = db.collection("follows").document("${target.userId}_$uid")
            if (followB.get().await().exists()) {
                followB.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "blocks/${meUid}_${target.userId}")
            Result.failure(e)
        }

    suspend fun unblockUser(blockedId: String): Result<Unit> =
        try {
            val uid = requireUserId()
            val blockId = "${uid}_$blockedId"
            db.collection("blocks").document(blockId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "blocks/${auth.currentUser?.uid}_$blockedId")
            Result.failure(e)
        }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update("readState", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }

    suspend fun markAllNotificationsRead(notifications: List<NotificationItem>): Result<Unit> =
        try {
            requireUserId()
            val unread = notifications.filter { !it.readState && it.id.isNotBlank() }
            if (unread.isNotEmpty()) {
                val batch = db.batch()
                for (item in unread) {
                    batch.update(db.collection("notifications").document(item.id), "readState", true)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetOwnerId: String,
        targetPreview: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            val report = ReportItem(
                reporterId = uid,
                targetType = targetType,
                targetId = targetId,
                targetOwnerId = targetOwnerId,
                targetPreview = targetPreview,
                reason = reason.banglaText,
                details = details.trim()
            )
            db.collection("reports").document().set(report.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
}

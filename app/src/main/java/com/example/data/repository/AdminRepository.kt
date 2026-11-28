package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminLogItem
import com.example.data.model.AnnouncementItem
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.data.model.ReportItem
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

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val BOOTSTRAPPED_ADMIN_EMAIL = "abidabone2020@gmail.com"
    }

    private fun requireAdminIdentity(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("লগইন করা নেই।")
        return user.uid to (user.email ?: "admin")
    }

    suspend fun verifyIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email == BOOTSTRAPPED_ADMIN_EMAIL) {
            return true
        }
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("users").limit(200).snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    }
                    throw error
                }
        )
    }

    fun observeAllPosts(): Flow<List<PostItem>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("posts").limit(200).snapshots()
                .map { snap ->
                    snap.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "posts")
                    }
                    throw error
                }
        )
    }

    fun observeAllReports(): Flow<List<ReportItem>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("reports").limit(200).snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "reports")
                    }
                    throw error
                }
        )
    }

    fun observeAllAnnouncements(): Flow<List<AnnouncementItem>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("announcements").limit(50).snapshots()
                .map { snap ->
                    snap.toObjects(AnnouncementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "announcements")
                    }
                    throw error
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLogItem>> = flow {
        requireAdminIdentity()
        emitAll(
            db.collection("adminLogs").limit(100).snapshots()
                .map { snap ->
                    snap.toObjects(AdminLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "adminLogs")
                    }
                    throw error
                }
        )
    }

    suspend fun getCommentsForPostAdmin(postId: String): Result<List<CommentItem>> =
        try {
            requireAdminIdentity()
            val snap = db.collection("posts").document(postId)
                .collection("comments").limit(100).get().await()
            val list = snap.toObjects(CommentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "posts/$postId/comments")
            Result.failure(e)
        }

    private suspend fun writeAuditLog(action: String, targetType: String, targetId: String, summary: String) {
        val (uid, email) = requireAdminIdentity()
        val payload = mapOf(
            "adminId" to uid,
            "adminEmail" to email,
            "action" to action.take(100),
            "targetType" to targetType.take(40),
            "targetId" to targetId.take(128),
            "summary" to summary.take(300),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("adminLogs").document().set(payload).await()
    }

    suspend fun setUserStatus(userId: String, suspendUser: Boolean): Result<Unit> =
        try {
            requireAdminIdentity()
            val newStatus = if (suspendUser) "suspended" else "active"
            db.collection("users").document(userId).update(
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                action = if (suspendUser) "SUSPEND_USER" else "RESTORE_USER",
                targetType = "user",
                targetId = userId,
                summary = if (suspendUser) "ব্যবহারকারী সাসপেন্ড করা হয়েছে" else "ব্যবহারকারী পুনরুদ্ধার করা হয়েছে"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }

    suspend fun deleteUserByAdmin(userId: String): Result<Unit> =
        try {
            requireAdminIdentity()
            db.collection("users").document(userId).delete().await()
            writeAuditLog("DELETE_USER", "user", userId, "অ্যাডমিন দ্বারা অ্যাকাউন্ট মুছে ফেলা হয়েছে")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId")
            Result.failure(e)
        }

    suspend fun deletePostByAdmin(postId: String): Result<Unit> =
        try {
            requireAdminIdentity()
            db.collection("posts").document(postId).delete().await()
            writeAuditLog("DELETE_POST", "post", postId, "নীতিমালা ভঙ্গের কারণে পোস্ট মুছে ফেলা হয়েছে")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }

    suspend fun deleteCommentByAdmin(postId: String, commentId: String): Result<Unit> =
        try {
            requireAdminIdentity()
            db.collection("posts").document(postId).collection("comments").document(commentId)
                .delete().await()
            writeAuditLog("DELETE_COMMENT", "comment", commentId, "অসংগত মন্তব্য অপসারণ করা হয়েছে")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId/comments/$commentId")
            Result.failure(e)
        }

    suspend fun resolveOrIgnoreReport(
        reportId: String,
        resolve: Boolean,
        reviewNote: String
    ): Result<Unit> =
        try {
            val (adminUid, _) = requireAdminIdentity()
            val status = if (resolve) "resolved" else "ignored"
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "reviewedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reviewNote.isNotBlank()) {
                updates["reviewNote"] = reviewNote.trim().take(300)
            }
            db.collection("reports").document(reportId).update(updates).await()
            writeAuditLog(
                action = if (resolve) "RESOLVE_REPORT" else "IGNORE_REPORT",
                targetType = "report",
                targetId = reportId,
                summary = if (resolve) "রিপোর্ট সমাধান করা হয়েছে" else "রিপোর্ট উপেক্ষা করা হয়েছে"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }

    suspend fun saveAnnouncement(
        announcementId: String?,
        title: String,
        body: String,
        published: Boolean
    ): Result<Unit> =
        try {
            val (adminUid, _) = requireAdminIdentity()
            val cleanTitle = title.trim().take(120)
            val cleanBody = body.trim().take(1000)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) {
                "ঘোষণার শিরোনাম ও বিবরণ উভয়ই প্রয়োজন।"
            }
            if (announcementId.isNullOrBlank()) {
                val item = AnnouncementItem(
                    title = cleanTitle,
                    body = cleanBody,
                    authorId = adminUid,
                    published = published
                )
                val ref = db.collection("announcements").document()
                ref.set(item.toCreateMap()).await()
                writeAuditLog("CREATE_ANNOUNCEMENT", "announcement", ref.id, "নতুন ঘোষণা প্রকাশিত: $cleanTitle")
            } else {
                db.collection("announcements").document(announcementId).update(
                    mapOf(
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                writeAuditLog("UPDATE_ANNOUNCEMENT", "announcement", announcementId, "ঘোষণা হালনাগাদ: $cleanTitle")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "announcements")
            Result.failure(e)
        }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> =
        try {
            requireAdminIdentity()
            db.collection("announcements").document(announcementId).delete().await()
            writeAuditLog("DELETE_ANNOUNCEMENT", "announcement", announcementId, "ঘোষণা মুছে ফেলা হয়েছে")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "announcements/$announcementId")
            Result.failure(e)
        }
}

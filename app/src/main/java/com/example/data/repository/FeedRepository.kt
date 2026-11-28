package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AnnouncementItem
import com.example.data.model.CommentItem
import com.example.data.model.NotificationItem
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.data.model.ReactionItem
import com.example.data.model.ReactionType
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

class FeedRepository(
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

    fun observePublicPosts(limitCount: Long): Flow<List<PostItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .limit(limitCount)
                .snapshots()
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

    fun observeUserPosts(userId: String): Flow<List<PostItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", userId)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.visibility == "public" }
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

    fun observePublishedAnnouncements(): Flow<List<AnnouncementItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("announcements")
                .whereEqualTo("published", true)
                .limit(10)
                .snapshots()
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

    fun observePost(postId: String): Flow<PostItem?> = flow {
        requireUserId()
        emitAll(
            db.collection("posts").document(postId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "posts/$postId")
                    }
                    throw error
                }
        )
    }

    fun observeMyReaction(postId: String): Flow<ReactionType?> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/reactions/$uid"
        emitAll(
            db.collection("posts").document(postId)
                .collection("reactions").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        ReactionType.fromWire(snap.getString("reactionType"))
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeComments(postId: String, limitCount: Long): Flow<List<CommentItem>> = flow {
        requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId)
                .collection("comments")
                .whereEqualTo("status", "active")
                .limit(limitCount)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPost(
        author: UserProfile,
        content: String,
        imageData: String?,
        videoUrl: String? = null,
        videoThumbnailData: String? = null,
        videoDurationSec: Long = 0L,
        category: PostCategory,
        groupName: String?,
        eventLocation: String?,
        eventTimeText: String?
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            check(author.userId == uid)
            val cleanContent = content.trim().take(2000)
            val cleanImage = imageData?.trim().orEmpty()
            val cleanVideoUrl = videoUrl?.trim()?.take(2000).orEmpty()
            val cleanThumb = videoThumbnailData?.trim().orEmpty()
            val cleanDuration = videoDurationSec.coerceIn(0L, 3600L)
            require(cleanContent.isNotEmpty() || cleanImage.isNotEmpty() || cleanVideoUrl.isNotEmpty()) {
                "অনুগ্রহ করে কিছু লিখুন অথবা একটি ছবি বা ভিডিও যোগ করুন।"
            }

            val postRef = db.collection("posts").document()
            val post = PostItem(
                authorId = uid,
                authorName = author.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                authorUsername = author.username.ifBlank { "member" },
                authorPhotoData = author.photoData,
                content = cleanContent,
                imageData = cleanImage,
                videoUrl = cleanVideoUrl,
                videoThumbnailData = cleanThumb,
                videoDurationSec = cleanDuration,
                category = category.wireValue,
                groupName = groupName?.trim()?.take(80).orEmpty(),
                eventLocation = eventLocation?.trim()?.take(120).orEmpty(),
                eventTimeText = eventTimeText?.trim()?.take(80).orEmpty()
            )

            db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val userSnap = tx.get(userRef)
                val currentPosts = userSnap.getLong("postsCount") ?: 0L
                tx.set(postRef, post.toCreateMap())
                if (userSnap.exists()) {
                    tx.update(
                        userRef,
                        mapOf(
                            "postsCount" to (currentPosts + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }

    suspend fun updatePost(
        postId: String,
        content: String,
        imageData: String?,
        videoUrl: String? = null,
        videoThumbnailData: String? = null,
        videoDurationSec: Long = 0L,
        category: PostCategory,
        groupName: String?,
        eventLocation: String?,
        eventTimeText: String?
    ): Result<Unit> =
        try {
            requireUserId()
            val cleanContent = content.trim().take(2000)
            val cleanImage = imageData?.trim().orEmpty()
            val cleanVideoUrl = videoUrl?.trim()?.take(2000).orEmpty()
            val cleanThumb = videoThumbnailData?.trim().orEmpty()
            val cleanDuration = videoDurationSec.coerceIn(0L, 3600L)
            require(cleanContent.isNotEmpty() || cleanImage.isNotEmpty() || cleanVideoUrl.isNotEmpty()) {
                "পোস্ট খালি রাখা যাবে না।"
            }
            val updates = mutableMapOf<String, Any>(
                "content" to cleanContent,
                "category" to category.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["imageData"] = if (cleanImage.isNotEmpty()) cleanImage else FieldValue.delete()
            updates["videoUrl"] = if (cleanVideoUrl.isNotEmpty()) cleanVideoUrl else FieldValue.delete()
            updates["videoThumbnailData"] = if (cleanThumb.isNotEmpty()) cleanThumb else FieldValue.delete()
            updates["videoDurationSec"] = if (cleanDuration > 0L) cleanDuration else FieldValue.delete()
            updates["groupName"] = if (!groupName.isNullOrBlank()) groupName.trim().take(80) else FieldValue.delete()
            updates["eventLocation"] = if (!eventLocation.isNullOrBlank()) eventLocation.trim().take(120) else FieldValue.delete()
            updates["eventTimeText"] = if (!eventTimeText.isNullOrBlank()) eventTimeText.trim().take(80) else FieldValue.delete()

            db.collection("posts").document(postId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }

    suspend fun deletePost(postId: String): Result<Unit> =
        try {
            val uid = requireUserId()
            db.runTransaction { tx ->
                val postRef = db.collection("posts").document(postId)
                val postSnap = tx.get(postRef)
                val authorId = postSnap.getString("authorId")
                val userRef = db.collection("users").document(uid)
                val userSnap = tx.get(userRef)
                tx.delete(postRef)
                if (authorId == uid && userSnap.exists()) {
                    val count = userSnap.getLong("postsCount") ?: 0L
                    tx.update(
                        userRef,
                        mapOf(
                            "postsCount" to (count - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }

    suspend fun toggleReaction(
        post: PostItem,
        targetType: ReactionType,
        actor: UserProfile
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(post.id)
            val reactRef = postRef.collection("reactions").document(uid)

            val addedOrChanged = db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) error("পোস্টটি পাওয়া যায়নি।")
                val currentLikes = postSnap.getLong("likeCount") ?: 0L
                val currentLoves = postSnap.getLong("loveCount") ?: 0L

                val reactSnap = tx.get(reactRef)
                val existingType = if (reactSnap.exists()) {
                    ReactionType.fromWire(reactSnap.getString("reactionType"))
                } else null

                when {
                    existingType == null -> {
                        val newLikes = if (targetType == ReactionType.LIKE) currentLikes + 1L else currentLikes
                        val newLoves = if (targetType == ReactionType.LOVE) currentLoves + 1L else currentLoves
                        tx.set(
                            reactRef,
                            mapOf(
                                "postId" to post.id,
                                "userId" to uid,
                                "reactionType" to targetType.wireValue,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            postRef,
                            mapOf(
                                "likeCount" to newLikes,
                                "loveCount" to newLoves,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        true
                    }
                    existingType == targetType -> {
                        val newLikes = if (targetType == ReactionType.LIKE) (currentLikes - 1L).coerceAtLeast(0L) else currentLikes
                        val newLoves = if (targetType == ReactionType.LOVE) (currentLoves - 1L).coerceAtLeast(0L) else currentLoves
                        tx.delete(reactRef)
                        tx.update(
                            postRef,
                            mapOf(
                                "likeCount" to newLikes,
                                "loveCount" to newLoves,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        false
                    }
                    else -> {
                        val newLikes = if (targetType == ReactionType.LIKE) currentLikes + 1L else (currentLikes - 1L).coerceAtLeast(0L)
                        val newLoves = if (targetType == ReactionType.LOVE) currentLoves + 1L else (currentLoves - 1L).coerceAtLeast(0L)
                        tx.update(
                            reactRef,
                            mapOf(
                                "reactionType" to targetType.wireValue,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            postRef,
                            mapOf(
                                "likeCount" to newLikes,
                                "loveCount" to newLoves,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        true
                    }
                }
            }.await()

            if (addedOrChanged && post.authorId != uid) {
                val msg = if (targetType == ReactionType.LOVE) {
                    "${actor.fullName} আপনার পোস্টে ভালোবাসা ❤️ দিয়েছেন।"
                } else {
                    "${actor.fullName} আপনার পোস্টে লাইক দিয়েছেন।"
                }
                val notif = NotificationItem(
                    recipientId = post.authorId,
                    actorId = uid,
                    actorName = actor.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                    actorPhotoData = actor.photoData,
                    type = targetType.wireValue,
                    postId = post.id,
                    message = msg
                )
                runCatching {
                    db.collection("notifications").document().set(notif.toCreateMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/reactions")
            Result.failure(e)
        }

    suspend fun addComment(
        post: PostItem,
        actor: UserProfile,
        text: String
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty()) { "মন্তব্য খালি রাখা যাবে না।" }

            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val comment = CommentItem(
                postId = post.id,
                authorId = uid,
                authorName = actor.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                authorUsername = actor.username.ifBlank { "member" },
                authorPhotoData = actor.photoData,
                text = cleanText
            )

            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                if (!postSnap.exists()) error("পোস্টটি পাওয়া যায়নি।")
                val count = postSnap.getLong("commentCount") ?: 0L
                tx.set(commentRef, comment.toCreateMap())
                tx.update(
                    postRef,
                    mapOf(
                        "commentCount" to (count + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            if (post.authorId != uid) {
                val notif = NotificationItem(
                    recipientId = post.authorId,
                    actorId = uid,
                    actorName = actor.fullName.ifBlank { "বন্ধুমেলা সদস্য" },
                    actorPhotoData = actor.photoData,
                    type = "comment",
                    postId = post.id,
                    message = "${actor.fullName} আপনার পোস্টে মন্তব্য করেছেন: \"${cleanText.take(40)}\""
                )
                runCatching {
                    db.collection("notifications").document().set(notif.toCreateMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/${post.id}/comments")
            Result.failure(e)
        }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> =
        try {
            requireUserId()
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)
            db.runTransaction { tx ->
                val postSnap = tx.get(postRef)
                val count = postSnap.getLong("commentCount") ?: 0L
                tx.delete(commentRef)
                if (postSnap.exists()) {
                    tx.update(
                        postRef,
                        mapOf(
                            "commentCount" to (count - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId/comments/$commentId")
            Result.failure(e)
        }
}

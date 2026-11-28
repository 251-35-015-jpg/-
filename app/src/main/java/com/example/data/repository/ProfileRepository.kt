package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.PrivateUserInfo
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.util.Locale

class ProfileRepository(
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

    suspend fun ensureUserProfileOnSignIn(firebaseUser: FirebaseUser): Result<Unit> =
        try {
            val uid = firebaseUser.uid
            val userDocRef = db.collection("users").document(uid)
            val snapshot = userDocRef.get().await()
            if (!snapshot.exists()) {
                val rawName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "বন্ধুমেলা সদস্য"
                val safeName = rawName.take(60)
                val emailPrefix = firebaseUser.email?.substringBefore('@')
                    ?.replace(Regex("[^a-zA-Z0-9_]"), "_")
                    ?.lowercase(Locale.US)
                    ?.take(18)
                    .orEmpty()
                val suffix = uid.take(6).replace(Regex("[^a-zA-Z0-9_]"), "x")
                val baseUsername = (if (emailPrefix.length >= 3) "${emailPrefix}_$suffix" else "bondhu_$suffix")
                    .take(30)

                val profile = UserProfile(
                    userId = uid,
                    fullName = safeName,
                    username = baseUsername,
                    usernameLower = baseUsername.lowercase(Locale.US),
                    fullNameLower = safeName.lowercase(Locale.US),
                    bio = "বন্ধুমেলায় নতুন যুক্ত হয়েছি।",
                    photoData = firebaseUser.photoUrl?.toString().orEmpty()
                )
                userDocRef.set(profile.toCreateMap()).await()
            }

            val privateRef = userDocRef.collection("private").document("info")
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val info = PrivateUserInfo(
                    userId = uid,
                    email = firebaseUser.email.orEmpty(),
                    profileVisibility = "public",
                    darkMode = false,
                    notifyLikes = true,
                    notifyComments = true,
                    notifyFollows = true
                )
                privateRef.set(info.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${firebaseUser.uid}")
            Result.failure(e)
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePrivateInfo(userId: String): Flow<PrivateUserInfo?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "অন্য ব্যবহারকারীর ব্যক্তিগত তথ্য দেখা অনুমোদিত নয়।" }
        val path = "users/$userId/private/info"
        emitAll(
            db.collection("users").document(userId).collection("private").document("info")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PrivateUserInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun getUserProfileOnce(userId: String): Result<UserProfile?> =
        try {
            requireUserId()
            val snap = db.collection("users").document(userId).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$userId")
            Result.failure(e)
        }

    fun observeActiveUsers(): Flow<List<UserProfile>> = flow {
        requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("accountStatus", "active")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun updateProfile(
        userId: String,
        fullName: String,
        username: String,
        bio: String,
        photoData: String?,
        coverData: String?
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = fullName.trim().take(60)
            val cleanUser = username.trim().replace(Regex("[^a-zA-Z0-9_]"), "_").take(30)
            require(cleanName.isNotEmpty()) { "নাম খালি রাখা যাবে না।" }
            require(cleanUser.length >= 3) { "ইউজারনেম কমপক্ষে ৩ অক্ষরের হতে হবে।" }

            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "fullNameLower" to cleanName.lowercase(Locale.US),
                "username" to cleanUser,
                "usernameLower" to cleanUser.lowercase(Locale.US),
                "bio" to bio.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoData.isNullOrBlank()) updates["photoData"] = photoData
            if (!coverData.isNullOrBlank()) updates["coverData"] = coverData

            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }

    suspend fun updatePrivateSettings(
        userId: String,
        profileVisibility: String,
        darkMode: Boolean,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("private").document("info")
                .update(
                    mapOf(
                        "profileVisibility" to profileVisibility,
                        "darkMode" to darkMode,
                        "notifyLikes" to notifyLikes,
                        "notifyComments" to notifyComments,
                        "notifyFollows" to notifyFollows,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId/private/info")
            Result.failure(e)
        }

    suspend fun deleteAccountCompletely(): Result<Unit> =
        try {
            val user = auth.currentUser ?: error("লগইন সেশন পাওয়া যায়নি।")
            val uid = user.uid

            // Clean up user's posts
            val myPosts = db.collection("posts").whereEqualTo("authorId", uid).get().await()
            for (doc in myPosts.documents) {
                doc.reference.delete().await()
            }

            // Clean up user's follows (both sides)
            val myFollowing = db.collection("follows").whereEqualTo("followerId", uid).get().await()
            for (doc in myFollowing.documents) {
                doc.reference.delete().await()
            }
            val myFollowers = db.collection("follows").whereEqualTo("followingId", uid).get().await()
            for (doc in myFollowers.documents) {
                doc.reference.delete().await()
            }

            // Clean up blocks & notifications
            val myBlocks = db.collection("blocks").whereEqualTo("blockerId", uid).get().await()
            for (doc in myBlocks.documents) {
                doc.reference.delete().await()
            }
            val myNotifs = db.collection("notifications").whereEqualTo("recipientId", uid).get().await()
            for (doc in myNotifs.documents) {
                doc.reference.delete().await()
            }

            // Delete private doc & public profile
            db.collection("users").document(uid).collection("private").document("info").delete().await()
            db.collection("users").document(uid).delete().await()

            // Delete Firebase Auth account
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
}

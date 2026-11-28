package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PostCategory(val wireValue: String, val banglaLabel: String) {
    GENERAL("general", "সাধারণ পোস্ট"),
    REEL("reel", "রিলস"),
    VIDEO("video", "ভিডিও"),
    GROUP("group", "আগ্রহের গ্রুপ"),
    EVENT("event", "লোকাল ইভেন্ট");

    companion object {
        fun fromWire(raw: String?): PostCategory =
            entries.firstOrNull { it.wireValue == raw } ?: GENERAL
    }
}

enum class ReactionType(val wireValue: String, val banglaLabel: String) {
    LIKE("like", "লাইক"),
    LOVE("love", "ভালোবাসা");

    companion object {
        fun fromWire(raw: String?): ReactionType? =
            entries.firstOrNull { it.wireValue == raw }
    }
}

enum class ReportReason(val banglaText: String) {
    HARASSMENT("হয়রানি"),
    SPAM("স্প্যাম"),
    MISINFORMATION("ভুয়া তথ্য"),
    HATE_SPEECH("ঘৃণামূলক বক্তব্য"),
    INAPPROPRIATE("অনুপযুক্ত কনটেন্ট"),
    THREAT("হুমকি"),
    OTHER("অন্যান্য")
}

object InterestGroups {
    val defaultGroups = listOf(
        "বইপোকা আড্ডা",
        "ঢাকা ফটোগ্রাফি",
        "ভ্রমণ ও গল্প",
        "প্রযুক্তি ও কোডিং",
        "ক্রিকেট ও খেলাধুলা",
        "রান্না ও খাবার"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val fullNameLower: String = "",
    val bio: String = "",
    val photoData: String = "",
    val coverData: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val accountStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("fullName", fullName)
        put("username", username)
        put("usernameLower", usernameLower)
        put("fullNameLower", fullNameLower)
        if (bio.isNotBlank()) put("bio", bio)
        if (photoData.isNotBlank()) put("photoData", photoData)
        if (coverData.isNotBlank()) put("coverData", coverData)
        put("followersCount", 0L)
        put("followingCount", 0L)
        put("postsCount", 0L)
        put("accountStatus", "active")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PrivateUserInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val profileVisibility: String = "public",
    val darkMode: Boolean = false,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollows: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "email" to email,
        "profileVisibility" to profileVisibility,
        "darkMode" to darkMode,
        "notifyLikes" to notifyLikes,
        "notifyComments" to notifyComments,
        "notifyFollows" to notifyFollows,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorPhotoData: String = "",
    val content: String = "",
    val imageData: String = "",
    val videoUrl: String = "",
    val videoThumbnailData: String = "",
    val videoDurationSec: Long = 0L,
    val category: String = "general",
    val groupName: String = "",
    val eventLocation: String = "",
    val eventTimeText: String = "",
    val visibility: String = "public",
    val likeCount: Long = 0L,
    val loveCount: Long = 0L,
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasVideo: Boolean
        get() = videoUrl.isNotBlank()

    val isReel: Boolean
        get() = category == PostCategory.REEL.wireValue

    fun toCreateMap(): Map<String, Any> = buildMap {
        put("authorId", authorId)
        put("authorName", authorName)
        put("authorUsername", authorUsername)
        if (authorPhotoData.isNotBlank()) put("authorPhotoData", authorPhotoData)
        put("content", content)
        if (imageData.isNotBlank()) put("imageData", imageData)
        if (videoUrl.isNotBlank()) put("videoUrl", videoUrl)
        if (videoThumbnailData.isNotBlank()) put("videoThumbnailData", videoThumbnailData)
        if (videoDurationSec > 0L) put("videoDurationSec", videoDurationSec)
        put("category", category)
        if (groupName.isNotBlank()) put("groupName", groupName)
        if (eventLocation.isNotBlank()) put("eventLocation", eventLocation)
        if (eventTimeText.isNotBlank()) put("eventTimeText", eventTimeText)
        put("visibility", "public")
        put("likeCount", 0L)
        put("loveCount", 0L)
        put("commentCount", 0L)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class ReactionItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val reactionType: String = "like",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommentItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorPhotoData: String = "",
    val text: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("postId", postId)
        put("authorId", authorId)
        put("authorName", authorName)
        put("authorUsername", authorUsername)
        if (authorPhotoData.isNotBlank()) put("authorPhotoData", authorPhotoData)
        put("text", text)
        put("status", "active")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class FollowItem(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val followerName: String = "",
    val followerUsername: String = "",
    val followerPhotoData: String = "",
    val followingName: String = "",
    val followingUsername: String = "",
    val followingPhotoData: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("followerId", followerId)
        put("followingId", followingId)
        put("followerName", followerName)
        put("followerUsername", followerUsername)
        if (followerPhotoData.isNotBlank()) put("followerPhotoData", followerPhotoData)
        put("followingName", followingName)
        put("followingUsername", followingUsername)
        if (followingPhotoData.isNotBlank()) put("followingPhotoData", followingPhotoData)
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorPhotoData: String = "",
    val type: String = "like",
    val postId: String = "",
    val message: String = "",
    val readState: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("recipientId", recipientId)
        put("actorId", actorId)
        put("actorName", actorName)
        if (actorPhotoData.isNotBlank()) put("actorPhotoData", actorPhotoData)
        put("type", type)
        if (postId.isNotBlank()) put("postId", postId)
        put("message", message)
        put("readState", false)
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class BlockItem(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedId: String = "",
    val blockedName: String = "",
    val blockedUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "blockerId" to blockerId,
        "blockedId" to blockedId,
        "blockedName" to blockedName,
        "blockedUsername" to blockedUsername,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val targetOwnerId: String = "",
    val targetPreview: String = "",
    val reason: String = ReportReason.SPAM.banglaText,
    val details: String = "",
    val status: String = "pending",
    val reviewedBy: String = "",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("reporterId", reporterId)
        put("targetType", targetType)
        put("targetId", targetId)
        put("targetOwnerId", targetOwnerId)
        put("targetPreview", targetPreview.take(200))
        put("reason", reason)
        if (details.isNotBlank()) put("details", details.take(500))
        put("status", "pending")
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val authorId: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "title" to title,
        "body" to body,
        "authorId" to authorId,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AdminLogItem(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

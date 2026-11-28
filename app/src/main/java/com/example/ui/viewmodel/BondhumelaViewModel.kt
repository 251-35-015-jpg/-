package com.example.ui.viewmodel

import android.app.Activity
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.reauthenticateWithGoogle
import com.example.data.firebase.UiState
import com.example.data.firebase.toBanglaErrorMessage
import com.example.data.model.AnnouncementItem
import com.example.data.model.BlockItem
import com.example.data.model.FollowItem
import com.example.data.model.NotificationItem
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.data.model.PrivateUserInfo
import com.example.data.model.ReactionType
import com.example.data.model.ReportReason
import com.example.data.model.UserProfile
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.AdminRepository
import com.example.data.repository.FeedRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.SocialRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

@OptIn(ExperimentalCoroutinesApi::class)
class BondhumelaViewModel(
    private val currentUserId: String,
    private val profileRepository: ProfileRepository,
    private val feedRepository: FeedRepository,
    private val socialRepository: SocialRepository,
    private val adminRepository: AdminRepository,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private companion object {
        const val TAG = "BondhumelaVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val PAGE_SIZE = 20L
    }

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isActionLoading = MutableStateFlow(false)
    val isActionLoading: StateFlow<Boolean> = _isActionLoading.asStateFlow()

    private val _feedLimit = MutableStateFlow(PAGE_SIZE)
    private val _selectedCategory = MutableStateFlow<PostCategory?>(null)
    val selectedCategory: StateFlow<PostCategory?> = _selectedCategory.asStateFlow()

    private val _selectedGroup = MutableStateFlow<String?>(null)
    val selectedGroup: StateFlow<String?> = _selectedGroup.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val reactionFlows = ConcurrentHashMap<String, StateFlow<ReactionType?>>()

    private fun <T> Flow<T>.toUiStateFlow(errorFallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, errorFallback, root)
                emit(UiState.Error(root.toBanglaErrorMessage()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        profileRepository.observeUserProfile(currentUserId)
            .toUiStateFlow("প্রোফাইল লোড করতে সমস্যা হয়েছে")

    val privateInfoState: StateFlow<UiState<PrivateUserInfo?>> =
        profileRepository.observePrivateInfo(currentUserId)
            .toUiStateFlow("সেটিংস লোড করতে সমস্যা হয়েছে")

    val announcementsState: StateFlow<UiState<List<AnnouncementItem>>> =
        feedRepository.observePublishedAnnouncements()
            .toUiStateFlow("ঘোষণা লোড করতে সমস্যা হয়েছে")

    val blockedUsersState: StateFlow<UiState<List<BlockItem>>> =
        socialRepository.observeBlockedUsers(currentUserId)
            .toUiStateFlow("ব্লক তালিকা লোড করতে সমস্যা হয়েছে")

    val myFollowingState: StateFlow<UiState<List<FollowItem>>> =
        socialRepository.observeMyFollowing(currentUserId)
            .toUiStateFlow("ফলোয়িং তালিকা লোড করতে সমস্যা হয়েছে")

    val myFollowersState: StateFlow<UiState<List<FollowItem>>> =
        socialRepository.observeMyFollowers(currentUserId)
            .toUiStateFlow("অনুসারী তালিকা লোড করতে সমস্যা হয়েছে")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        socialRepository.observeNotifications(currentUserId)
            .toUiStateFlow("নোটিফিকেশন লোড করতে সমস্যা হয়েছে")

    val unreadNotificationsCount: StateFlow<Int> = notificationsState
        .map { state ->
            (state as? UiState.Success)?.data?.count { !it.readState } ?: 0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val rawFeedPostsState: StateFlow<UiState<List<PostItem>>> =
        _feedLimit.flatMapLatest { limit ->
            feedRepository.observePublicPosts(limit)
        }.toUiStateFlow("ফিড লোড করতে সমস্যা হয়েছে")

    val filteredFeedPostsState: StateFlow<UiState<List<PostItem>>> = combine(
        rawFeedPostsState,
        blockedUsersState,
        _selectedCategory,
        _selectedGroup
    ) { feedState, blocksState, catFilter, groupFilter ->
        when (feedState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> feedState
            is UiState.Success -> {
                val blockedIds = (blocksState as? UiState.Success)
                    ?.data?.map { it.blockedId }?.toSet().orEmpty()
                val filtered = feedState.data.filter { post ->
                    post.authorId !in blockedIds &&
                        (catFilter == null || post.category == catFilter.wireValue) &&
                        (groupFilter.isNullOrBlank() || post.groupName == groupFilter)
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val reelsAndVideosState: StateFlow<UiState<List<PostItem>>> = combine(
        rawFeedPostsState,
        blockedUsersState
    ) { feedState, blocksState ->
        when (feedState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> feedState
            is UiState.Success -> {
                val blockedIds = (blocksState as? UiState.Success)
                    ?.data?.map { it.blockedId }?.toSet().orEmpty()
                val videos = feedState.data.filter { post ->
                    post.authorId !in blockedIds &&
                        post.videoUrl.isNotBlank() &&
                        (post.category == PostCategory.REEL.wireValue || post.category == PostCategory.VIDEO.wireValue)
                }
                UiState.Success(videos)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myPostsState: StateFlow<UiState<List<PostItem>>> =
        feedRepository.observeUserPosts(currentUserId)
            .toUiStateFlow("আপনার পোস্ট লোড করতে সমস্যা হয়েছে")

    private val activeUsersState: StateFlow<UiState<List<UserProfile>>> =
        profileRepository.observeActiveUsers()
            .toUiStateFlow("ব্যবহারকারী খুঁজতে সমস্যা হয়েছে")

    val searchResultsState: StateFlow<UiState<List<UserProfile>>> = combine(
        activeUsersState,
        blockedUsersState,
        _searchQuery
    ) { usersState, blocksState, query ->
        when (usersState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> usersState
            is UiState.Success -> {
                val blockedIds = (blocksState as? UiState.Success)
                    ?.data?.map { it.blockedId }?.toSet().orEmpty()
                val q = query.trim().lowercase()
                val list = usersState.data.filter { user ->
                    user.userId != currentUserId &&
                        user.userId !in blockedIds &&
                        (q.isEmpty() ||
                            user.fullNameLower.contains(q) ||
                            user.usernameLower.contains(q) ||
                            user.fullName.lowercase().contains(q))
                }
                UiState.Success(list)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    init {
        bootstrapSignedInProfile()
    }

    private fun bootstrapSignedInProfile() {
        viewModelScope.launch {
            val firebaseUser = Firebase.auth.currentUser
            if (firebaseUser != null && firebaseUser.uid == currentUserId) {
                profileRepository.ensureUserProfileOnSignIn(firebaseUser)
                _isAdmin.value = adminRepository.verifyIsAdmin()
            }
        }
    }

    fun emitToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    fun selectCategoryFilter(category: PostCategory?) {
        _selectedCategory.value = category
        if (category != PostCategory.GROUP) {
            _selectedGroup.value = null
        }
    }

    fun selectGroupFilter(groupName: String?) {
        _selectedGroup.value = groupName
        if (!groupName.isNullOrBlank()) {
            _selectedCategory.value = PostCategory.GROUP
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun loadMoreFeedPosts() {
        _feedLimit.value += PAGE_SIZE
    }

    fun refreshFeed() {
        _feedLimit.value = _feedLimit.value
        emitToast("ফিড রিফ্রেশ করা হয়েছে")
    }

    fun reactionFlowFor(postId: String): StateFlow<ReactionType?> =
        reactionFlows.getOrPut(postId) {
            feedRepository.observeMyReaction(postId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(null)
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)
        }

    fun toggleReaction(post: PostItem, type: ReactionType) {
        val me = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = feedRepository.toggleReaction(post, type, me)
            if (res.isFailure) {
                emitToast(res.exceptionOrNull()?.toBanglaErrorMessage() ?: "রিয়্যাকশন দেওয়া যায়নি।")
            }
        }
    }

    fun createPost(
        content: String,
        imageData: String?,
        videoUrl: String? = null,
        videoThumbnailData: String? = null,
        videoDurationSec: Long = 0L,
        category: PostCategory,
        groupName: String?,
        eventLocation: String?,
        eventTimeText: String?,
        onSuccess: () -> Unit
    ) {
        val me = (myProfileState.value as? UiState.Success)?.data
        if (me == null) {
            emitToast("প্রোফাইল লোড হচ্ছে, একটু অপেক্ষা করুন।")
            return
        }
        if (me.accountStatus == "suspended") {
            emitToast("আপনার অ্যাকাউন্ট সাময়িকভাবে স্থগিত রয়েছে।")
            return
        }
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = feedRepository.createPost(
                author = me,
                content = content,
                imageData = imageData,
                videoUrl = videoUrl,
                videoThumbnailData = videoThumbnailData,
                videoDurationSec = videoDurationSec,
                category = category,
                groupName = groupName,
                eventLocation = eventLocation,
                eventTimeText = eventTimeText
            )
            _isActionLoading.value = false
            res.onSuccess {
                val successMsg = when (category) {
                    PostCategory.REEL -> "রিলস প্রকাশিত হয়েছে!"
                    PostCategory.VIDEO -> "ভিডিও পোস্ট প্রকাশিত হয়েছে!"
                    else -> "পোস্ট প্রকাশিত হয়েছে!"
                }
                emitToast(successMsg)
                onSuccess()
            }.onFailure { err ->
                emitToast(err.toBanglaErrorMessage())
            }
        }
    }

    fun updatePost(
        postId: String,
        content: String,
        imageData: String?,
        videoUrl: String? = null,
        videoThumbnailData: String? = null,
        videoDurationSec: Long = 0L,
        category: PostCategory,
        groupName: String?,
        eventLocation: String?,
        eventTimeText: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = feedRepository.updatePost(
                postId = postId,
                content = content,
                imageData = imageData,
                videoUrl = videoUrl,
                videoThumbnailData = videoThumbnailData,
                videoDurationSec = videoDurationSec,
                category = category,
                groupName = groupName,
                eventLocation = eventLocation,
                eventTimeText = eventTimeText
            )
            _isActionLoading.value = false
            res.onSuccess {
                emitToast("পোস্ট আপডেট করা হয়েছে।")
                onSuccess()
            }.onFailure { err ->
                emitToast(err.toBanglaErrorMessage())
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = feedRepository.deletePost(postId)
            res.onSuccess { emitToast("পোস্ট মুছে ফেলা হয়েছে।") }
                .onFailure { emitToast(it.toBanglaErrorMessage()) }
        }
    }

    fun toggleFollow(target: UserProfile, currentlyFollowing: Boolean) {
        val me = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = socialRepository.toggleFollow(me, target, currentlyFollowing)
            res.onSuccess { nowFollowing ->
                emitToast(if (nowFollowing) "${target.fullName}-কে ফলো করা হয়েছে।" else "আনফলো করা হয়েছে।")
            }.onFailure { err ->
                emitToast(err.toBanglaErrorMessage())
            }
        }
    }

    fun blockUser(target: UserProfile, onBlocked: () -> Unit = {}) {
        viewModelScope.launch {
            val res = socialRepository.blockUser(currentUserId, target)
            res.onSuccess {
                emitToast("${target.fullName}-কে ব্লক করা হয়েছে।")
                onBlocked()
            }.onFailure { emitToast(it.toBanglaErrorMessage()) }
        }
    }

    fun unblockUser(blockedId: String) {
        viewModelScope.launch {
            val res = socialRepository.unblockUser(blockedId)
            res.onSuccess { emitToast("আনব্লক করা হয়েছে।") }
                .onFailure { emitToast(it.toBanglaErrorMessage()) }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetOwnerId: String,
        targetPreview: String,
        reason: ReportReason,
        details: String
    ) {
        viewModelScope.launch {
            val res = socialRepository.submitReport(targetType, targetId, targetOwnerId, targetPreview, reason, details)
            res.onSuccess { emitToast("আপনার রিপোর্ট জমা নেওয়া হয়েছে। ধন্যবাদ।") }
                .onFailure { emitToast(it.toBanglaErrorMessage()) }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            socialRepository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val list = (notificationsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            socialRepository.markAllNotificationsRead(list)
            emitToast("সব নোটিফিকেশন পঠিত হিসেবে চিহ্নিত হয়েছে।")
        }
    }

    fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        photoData: String?,
        coverData: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val res = profileRepository.updateProfile(currentUserId, fullName, username, bio, photoData, coverData)
            _isActionLoading.value = false
            res.onSuccess {
                emitToast("প্রোফাইল সফলভাবে হালনাগাদ হয়েছে।")
                onSuccess()
            }.onFailure { err ->
                emitToast(err.toBanglaErrorMessage())
            }
        }
    }

    fun updateSettings(
        profileVisibility: String,
        darkMode: Boolean,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean
    ) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(darkMode)
            val res = profileRepository.updatePrivateSettings(
                currentUserId, profileVisibility, darkMode, notifyLikes, notifyComments, notifyFollows
            )
            res.onFailure { emitToast(it.toBanglaErrorMessage()) }
        }
    }

    suspend fun loadUserProfile(userId: String): UserProfile? =
        profileRepository.getUserProfileOnce(userId).getOrNull()

    fun observeOtherUserPosts(userId: String): Flow<List<PostItem>> =
        feedRepository.observeUserPosts(userId)

    fun deleteAccountWithReauth(
        activity: Activity,
        credentialManager: CredentialManager,
        onDeleted: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionLoading.value = true
            val reauthRes = reauthenticateWithGoogle(activity, credentialManager)
            if (reauthRes.isFailure) {
                _isActionLoading.value = false
                emitToast(reauthRes.exceptionOrNull()?.localizedMessage ?: "পুনরায় যাচাইকরণ ব্যর্থ হয়েছে।")
                return@launch
            }
            val deleteRes = profileRepository.deleteAccountCompletely()
            _isActionLoading.value = false
            deleteRes.onSuccess {
                emitToast("আপনার অ্যাকাউন্ট এবং ডেটা মুছে ফেলা হয়েছে।")
                onDeleted()
            }.onFailure { err ->
                emitToast(err.toBanglaErrorMessage())
            }
        }
    }
}

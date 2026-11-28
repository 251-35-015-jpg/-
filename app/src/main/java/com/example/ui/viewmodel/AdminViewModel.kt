package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UiState
import com.example.data.firebase.toBanglaErrorMessage
import com.example.data.model.AdminLogItem
import com.example.data.model.AnnouncementItem
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.data.model.ReportItem
import com.example.data.model.UserProfile
import com.example.data.repository.AdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val totalPosts: Int = 0,
    val todayNewUsers: Int = 0,
    val todayPosts: Int = 0,
    val totalReports: Int = 0,
    val pendingReports: Int = 0
)

class AdminViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    private companion object {
        const val TAG = "AdminVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private val _isVerifiedAdmin = MutableStateFlow<Boolean?>(null)
    val isVerifiedAdmin: StateFlow<Boolean?> = _isVerifiedAdmin.asStateFlow()

    private val _userSearch = MutableStateFlow("")
    val userSearch: StateFlow<String> = _userSearch.asStateFlow()

    private val _selectedPostComments = MutableStateFlow<List<CommentItem>>(emptyList())
    val selectedPostComments: StateFlow<List<CommentItem>> = _selectedPostComments.asStateFlow()

    init {
        viewModelScope.launch {
            _isVerifiedAdmin.value = adminRepository.verifyIsAdmin()
        }
    }

    private fun <T> Flow<T>.toAdminState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w(TAG, label, fsErr ?: error)
                emit(UiState.Error((fsErr ?: error).toBanglaErrorMessage()))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        adminRepository.observeAllUsers().toAdminState("ব্যবহারকারী লোড ব্যর্থ")

    val filteredUsersState: StateFlow<UiState<List<UserProfile>>> = combine(
        allUsersState,
        _userSearch
    ) { state, q ->
        if (state is UiState.Success) {
            val clean = q.trim().lowercase()
            if (clean.isEmpty()) state
            else UiState.Success(
                state.data.filter {
                    it.fullNameLower.contains(clean) || it.usernameLower.contains(clean)
                }
            )
        } else state
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allPostsState: StateFlow<UiState<List<PostItem>>> =
        adminRepository.observeAllPosts().toAdminState("পোস্ট লোড ব্যর্থ")

    val allReportsState: StateFlow<UiState<List<ReportItem>>> =
        adminRepository.observeAllReports().toAdminState("রিপোর্ট লোড ব্যর্থ")

    val allAnnouncementsState: StateFlow<UiState<List<AnnouncementItem>>> =
        adminRepository.observeAllAnnouncements().toAdminState("ঘোষণা লোড ব্যর্থ")

    val adminLogsState: StateFlow<UiState<List<AdminLogItem>>> =
        adminRepository.observeAdminLogs().toAdminState("লগ লোড ব্যর্থ")

    val dashboardStats: StateFlow<AdminDashboardStats> = combine(
        allUsersState,
        allPostsState,
        allReportsState
    ) { usersState, postsState, reportsState ->
        val startOfDayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val users = (usersState as? UiState.Success)?.data.orEmpty()
        val posts = (postsState as? UiState.Success)?.data.orEmpty()
        val reports = (reportsState as? UiState.Success)?.data.orEmpty()

        AdminDashboardStats(
            totalUsers = users.size,
            totalPosts = posts.size,
            todayNewUsers = users.count { (it.createdAt?.toDate()?.time ?: 0L) >= startOfDayMs },
            todayPosts = posts.count { (it.createdAt?.toDate()?.time ?: 0L) >= startOfDayMs },
            totalReports = reports.size,
            pendingReports = reports.count { it.status == "pending" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AdminDashboardStats())

    fun updateUserSearch(query: String) {
        _userSearch.value = query
    }

    fun toggleUserSuspension(userId: String, suspendUser: Boolean) {
        viewModelScope.launch {
            adminRepository.setUserStatus(userId, suspendUser)
                .onSuccess {
                    _toast.tryEmit(if (suspendUser) "ব্যবহারকারী সাসপেন্ড করা হয়েছে।" else "ব্যবহারকারী পুনরুদ্ধার করা হয়েছে।")
                }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            adminRepository.deleteUserByAdmin(userId)
                .onSuccess { _toast.tryEmit("ব্যবহারকারী মুছে ফেলা হয়েছে।") }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            adminRepository.deletePostByAdmin(postId)
                .onSuccess { _toast.tryEmit("পোস্ট অপসারণ করা হয়েছে।") }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun loadCommentsForPost(postId: String) {
        viewModelScope.launch {
            adminRepository.getCommentsForPostAdmin(postId)
                .onSuccess { _selectedPostComments.value = it }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            adminRepository.deleteCommentByAdmin(postId, commentId)
                .onSuccess {
                    _selectedPostComments.value = _selectedPostComments.value.filterNot { it.id == commentId }
                    _toast.tryEmit("মন্তব্য অপসারণ করা হয়েছে।")
                }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun resolveOrIgnoreReport(reportId: String, resolve: Boolean, note: String) {
        viewModelScope.launch {
            adminRepository.resolveOrIgnoreReport(reportId, resolve, note)
                .onSuccess {
                    _toast.tryEmit(if (resolve) "রিপোর্ট সমাধান করা হয়েছে।" else "রিপোর্ট উপেক্ষা করা হয়েছে।")
                }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun saveAnnouncement(id: String?, title: String, body: String, published: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            adminRepository.saveAnnouncement(id, title, body, published)
                .onSuccess {
                    _toast.tryEmit("ঘোষণা সংরক্ষিত হয়েছে।")
                    onDone()
                }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            adminRepository.deleteAnnouncement(id)
                .onSuccess { _toast.tryEmit("ঘোষণা মুছে ফেলা হয়েছে।") }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }
}

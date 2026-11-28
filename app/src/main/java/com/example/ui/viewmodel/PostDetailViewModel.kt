package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UiState
import com.example.data.firebase.toBanglaErrorMessage
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.data.model.ReactionType
import com.example.data.model.UserProfile
import com.example.data.repository.FeedRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PostDetailViewModel(
    private val postId: String,
    private val feedRepository: FeedRepository
) : ViewModel() {

    private companion object {
        const val TAG = "PostDetailVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val COMMENT_PAGE_SIZE = 25L
    }

    private val _commentLimit = MutableStateFlow(COMMENT_PAGE_SIZE)
    private val _isSendingComment = MutableStateFlow(false)
    val isSendingComment: StateFlow<Boolean> = _isSendingComment.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    val postState: StateFlow<UiState<PostItem?>> = feedRepository.observePost(postId)
        .map<PostItem?, UiState<PostItem?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Failed to observe post $postId", fsErr ?: error)
            emit(UiState.Error((fsErr ?: error).toBanglaErrorMessage()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myReaction: StateFlow<ReactionType?> = feedRepository.observeMyReaction(postId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val commentsState: StateFlow<UiState<List<CommentItem>>> = _commentLimit
        .flatMapLatest { limit -> feedRepository.observeComments(postId, limit) }
        .map<List<CommentItem>, UiState<List<CommentItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Failed to observe comments for $postId", fsErr ?: error)
            emit(UiState.Error((fsErr ?: error).toBanglaErrorMessage()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun loadMoreComments() {
        _commentLimit.value += COMMENT_PAGE_SIZE
    }

    fun addComment(actor: UserProfile, text: String, onSuccess: () -> Unit) {
        val post = (postState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isSendingComment.value = true
            val res = feedRepository.addComment(post, actor, text)
            _isSendingComment.value = false
            res.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _toast.tryEmit(err.toBanglaErrorMessage())
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            val res = feedRepository.deleteComment(postId, commentId)
            res.onSuccess { _toast.tryEmit("মন্তব্য মুছে ফেলা হয়েছে।") }
                .onFailure { _toast.tryEmit(it.toBanglaErrorMessage()) }
        }
    }

    fun toggleReaction(actor: UserProfile, targetType: ReactionType) {
        val post = (postState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = feedRepository.toggleReaction(post, targetType, actor)
            if (res.isFailure) {
                _toast.tryEmit(res.exceptionOrNull()?.toBanglaErrorMessage() ?: "রিয়্যাকশন ব্যর্থ হয়েছে।")
            }
        }
    }
}

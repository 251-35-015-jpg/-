package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.UiState
import com.example.data.model.CommentItem
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.data.repository.FeedRepository
import com.example.ui.components.BanglaErrorState
import com.example.ui.components.BondhumelaAvatar
import com.example.ui.components.ReelsVerticalVideoFeed
import com.example.ui.components.ReportDialog
import com.example.ui.components.sharePostWithAndroidChooser
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.util.formatBanglaRelativeTime
import com.example.util.toBanglaDigits
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class ReelsFilterMode(val label: String) {
    ALL("সব ভিডিও"),
    REELS_ONLY("রিলস"),
    VIDEOS_ONLY("লং ভিডিও")
}

@Composable
fun ReelsScreen(
    viewModel: BondhumelaViewModel,
    currentUserId: String,
    startPostId: String? = null,
    onBack: () -> Unit,
    onCreateReel: () -> Unit,
    onEditPost: (PostItem) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenPostDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val videosState by viewModel.reelsAndVideosState.collectAsStateWithLifecycle()
    val followingList by viewModel.myFollowingState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()

    val followingIds = remember(followingList) {
        (followingList as? UiState.Success)?.data?.map { it.followingId }?.toSet().orEmpty()
    }
    val myProfile = (myProfileState as? UiState.Success)?.data

    var filterMode by remember { mutableStateOf(ReelsFilterMode.ALL) }
    var commentsPost by remember { mutableStateOf<PostItem?>(null) }
    var postToDelete by remember { mutableStateOf<PostItem?>(null) }
    var postToReport by remember { mutableStateOf<PostItem?>(null) }
    var userToBlock by remember { mutableStateOf<PostItem?>(null) }

    val allVideos = (videosState as? UiState.Success)?.data.orEmpty()
    val displayedVideos = remember(allVideos, filterMode) {
        when (filterMode) {
            ReelsFilterMode.ALL -> allVideos
            ReelsFilterMode.REELS_ONLY -> allVideos.filter { it.category == PostCategory.REEL.wireValue }
            ReelsFilterMode.VIDEOS_ONLY -> allVideos.filter { it.category == PostCategory.VIDEO.wireValue }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
    ) {
        when (val state = videosState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "রিলস লোড হচ্ছে...",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        BanglaErrorState(
                            message = state.message,
                            onRetry = { viewModel.refreshFeed() }
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (displayedVideos.isEmpty()) {
                    ReelsEmptyView(
                        filterMode = filterMode,
                        onShowAll = { filterMode = ReelsFilterMode.ALL },
                        onCreateReel = onCreateReel
                    )
                } else {
                    val initialIndex = remember(startPostId, displayedVideos) {
                        if (startPostId.isNullOrBlank()) 0
                        else displayedVideos.indexOfFirst { it.id == startPostId }.coerceAtLeast(0)
                    }
                    val hasModalOpen = commentsPost != null ||
                        postToDelete != null ||
                        postToReport != null ||
                        userToBlock != null

                    ReelsVerticalVideoFeed(
                        reels = displayedVideos,
                        currentUserId = currentUserId,
                        initialIndex = initialIndex,
                        isPlaybackSuppressed = hasModalOpen,
                        followingIds = followingIds,
                        reactionForPost = { postId ->
                            val reaction by viewModel.reactionFlowFor(postId).collectAsStateWithLifecycle()
                            reaction
                        },
                        onToggleReaction = { post, type -> viewModel.toggleReaction(post, type) },
                        onToggleFollow = { post, currentlyFollowing ->
                            viewModel.toggleFollow(
                                target = UserProfile(
                                    userId = post.authorId,
                                    fullName = post.authorName,
                                    username = post.authorUsername,
                                    photoData = post.authorPhotoData
                                ),
                                currentlyFollowing = currentlyFollowing
                            )
                        },
                        onOpenComments = { commentsPost = it },
                        onShareReel = { sharePostWithAndroidChooser(context, it) },
                        onOpenUserProfile = onOpenUserProfile,
                        onOpenPostDetail = onOpenPostDetail,
                        onEditPost = onEditPost,
                        onDeletePost = { postToDelete = it },
                        onReportPost = { postToReport = it },
                        onBlockAuthor = { userToBlock = it }
                    )
                }
            }
        }

        // Top Floating Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "রিলস ও ভিডিও",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                onClick = onCreateReel,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("reels_create_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "রিলস দিন",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Filter Chips Bar directly under header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 64.dp, start = 14.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReelsFilterMode.entries.forEach { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Black.copy(alpha = 0.45f),
                        labelColor = Color.White,
                        selectedContainerColor = Color.White,
                        selectedLabelColor = Color(0xFF0A1628)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filterMode == mode,
                        borderColor = Color.White.copy(alpha = 0.3f)
                    )
                )
            }
        }
    }

    commentsPost?.let { activeCommentPost ->
        ReelCommentsSheet(
            post = activeCommentPost,
            currentUserId = currentUserId,
            myProfile = myProfile,
            onDismiss = { commentsPost = null },
            onOpenUserProfile = { uid ->
                commentsPost = null
                onOpenUserProfile(uid)
            },
            onToast = { viewModel.emitToast(it) }
        )
    }

    postToDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("ভিডিওটি মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("আপনি কি নিশ্চিতভাবে এই রিলস/ভিডিও পোস্টটি স্থায়ীভাবে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePost(post.id)
                        postToDelete = null
                    }
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) { Text("বাতিল") }
            }
        )
    }

    postToReport?.let { post ->
        ReportDialog(
            targetLabel = if (post.isReel) "রিলস" else "ভিডিও",
            onDismiss = { postToReport = null },
            onSubmit = { reason, details ->
                viewModel.submitReport(
                    targetType = "post",
                    targetId = post.id,
                    targetOwnerId = post.authorId,
                    targetPreview = post.content.ifBlank { "ভিডিও পোস্ট" },
                    reason = reason,
                    details = details
                )
                postToReport = null
            }
        )
    }

    userToBlock?.let { post ->
        AlertDialog(
            onDismissRequest = { userToBlock = null },
            title = { Text("${post.authorName}-কে ব্লক করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("ব্লক করলে এই ব্যবহারকারীর কোনো রিলস বা পোস্ট আপনার ফিডে দেখাবে না।") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.blockUser(
                            UserProfile(
                                userId = post.authorId,
                                fullName = post.authorName,
                                username = post.authorUsername
                            )
                        )
                        userToBlock = null
                    }
                ) {
                    Text("ব্লক করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToBlock = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
fun ReelsEmptyView(
    filterMode: ReelsFilterMode = ReelsFilterMode.ALL,
    onShowAll: () -> Unit = {},
    onCreateReel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(28.dp)
            .testTag("reels_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.size(84.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Movie,
                    contentDescription = null,
                    tint = Color(0xFF90CAF9),
                    modifier = Modifier.size(42.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (filterMode == ReelsFilterMode.ALL) {
                "এখনো কোনো রিলস বা ভিডিও নেই"
            } else {
                "এই বিভাগে এখনো কোনো ভিডিও নেই"
            },
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "আপনার গ্যালারি থেকে ছোট ভিডিও বেছে নিন অথবা HTTPS ভিডিও লিংক দিয়ে বন্ধুমেলায় প্রথম রিলস শেয়ার করুন!",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onCreateReel,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .height(50.dp)
                .testTag("create_first_reel_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "রিলস বা ভিডিও আপলোড করুন",
                fontWeight = FontWeight.Bold
            )
        }
        if (filterMode != ReelsFilterMode.ALL) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onShowAll,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
            ) {
                Text("সব ভিডিও দেখুন", color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReelCommentsSheet(
    post: PostItem,
    currentUserId: String,
    myProfile: UserProfile?,
    onDismiss: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) {
        val dbId = context.getString(R.string.firestore_database_id)
        FeedRepository(FirebaseFirestore.getInstance(dbId))
    }
    val comments by repo.observeComments(post.id, 40L)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 560.dp)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "মন্তব্যসমূহ (${post.commentCount.toBanglaDigits()})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "এখনো কোনো মন্তব্য নেই। প্রথম মন্তব্যটি লিখুন!",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(comments, key = { it.id }) { comment: CommentItem ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            BondhumelaAvatar(
                                name = comment.authorName,
                                photoData = comment.authorPhotoData,
                                size = 34.dp,
                                modifier = Modifier.clickable { onOpenUserProfile(comment.authorId) }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { onOpenUserProfile(comment.authorId) }
                                    )
                                    Text(
                                        text = formatBanglaRelativeTime(comment.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (comment.authorId == currentUserId) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            repo.deleteComment(post.id, comment.id)
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "মন্তব্য মুছুন",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 500) commentText = it },
                    placeholder = { Text("বাংলায় মন্তব্য লিখুন...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val actor = myProfile ?: return@IconButton
                        if (commentText.isBlank()) return@IconButton
                        scope.launch {
                            isSending = true
                            val res = repo.addComment(post, actor, commentText)
                            isSending = false
                            res.onSuccess { commentText = "" }
                                .onFailure { onToast("মন্তব্য পাঠানো যায়নি।") }
                        }
                    },
                    enabled = !isSending && commentText.isNotBlank() && myProfile != null,
                    modifier = Modifier.size(48.dp)
                ) {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "মন্তব্য পাঠান",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

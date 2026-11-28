package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.UiState
import com.example.data.model.CommentItem
import com.example.ui.components.BanglaEmptyState
import com.example.ui.components.BanglaErrorState
import com.example.ui.components.BondhumelaAvatar
import com.example.ui.components.FeedSkeletonLoader
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.util.formatBanglaRelativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: String,
    mainViewModel: BondhumelaViewModel,
    detailViewModel: PostDetailViewModel,
    currentUserId: String,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenVideo: ((com.example.data.model.PostItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val postState by detailViewModel.postState.collectAsStateWithLifecycle()
    val commentsState by detailViewModel.commentsState.collectAsStateWithLifecycle()
    val myReaction by detailViewModel.myReaction.collectAsStateWithLifecycle()
    val isSending by detailViewModel.isSendingComment.collectAsStateWithLifecycle()
    val myProfileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    var commentText by remember { mutableStateOf("") }
    var commentToReport by remember { mutableStateOf<CommentItem?>(null) }

    LaunchedEffect(Unit) {
        detailViewModel.toast.collect { msg ->
            mainViewModel.emitToast(msg)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = { Text("পোস্ট ও মন্তব্য", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { if (it.length <= 500) commentText = it },
                            placeholder = { Text("বাংলায় মন্তব্য লিখুন...") },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("comment_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val actor = myProfile ?: return@IconButton
                                detailViewModel.addComment(actor, commentText) {
                                    commentText = ""
                                }
                            },
                            enabled = !isSending && commentText.isNotBlank() && myProfile != null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_comment_button")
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (val pState = postState) {
                    is UiState.Loading -> item { FeedSkeletonLoader() }
                    is UiState.Error -> item { BanglaErrorState(message = pState.message) }
                    is UiState.Success -> {
                        val post = pState.data
                        if (post == null) {
                            item {
                                BanglaEmptyState(
                                    title = "পোস্ট পাওয়া যায়নি",
                                    subtitle = "পোস্টটি মুছে ফেলা হয়ে থাকতে পারে।"
                                )
                            }
                        } else {
                            item(key = "detail_post") {
                                PostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    activeReaction = myReaction,
                                    onAuthorClick = onOpenUserProfile,
                                    onPostClick = {},
                                    onOpenVideo = onOpenVideo,
                                    onToggleReaction = { type ->
                                        myProfile?.let { detailViewModel.toggleReaction(it, type) }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "comments_header") {
                    Text(
                        text = "মন্তব্যসমূহ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                when (val cState = commentsState) {
                    is UiState.Loading -> item { FeedSkeletonLoader() }
                    is UiState.Error -> item { BanglaErrorState(message = cState.message) }
                    is UiState.Success -> {
                        if (cState.data.isEmpty()) {
                            item {
                                BanglaEmptyState(
                                    title = "এখনো কোনো মন্তব্য নেই",
                                    subtitle = "প্রথম মন্তব্যটি আপনি লিখুন!"
                                )
                            }
                        } else {
                            items(cState.data, key = { it.id }) { comment ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        BondhumelaAvatar(
                                            name = comment.authorName,
                                            photoData = comment.authorPhotoData,
                                            size = 36.dp,
                                            modifier = Modifier.clickable { onOpenUserProfile(comment.authorId) }
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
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
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        if (comment.authorId == currentUserId) {
                                            IconButton(
                                                onClick = { detailViewModel.deleteComment(comment.id) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Delete,
                                                    contentDescription = "মন্তব্য মুছুন",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { commentToReport = comment },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Flag,
                                                    contentDescription = "মন্তব্য রিপোর্ট করুন",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "load_more_comments") {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(onClick = { detailViewModel.loadMoreComments() }) {
                                        Text("আরও মন্তব্য দেখুন")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    commentToReport?.let { cmt ->
        ReportDialog(
            targetLabel = "মন্তব্য",
            onDismiss = { commentToReport = null },
            onSubmit = { reason, details ->
                mainViewModel.submitReport(
                    targetType = "comment",
                    targetId = "$postId/${cmt.id}",
                    targetOwnerId = cmt.authorId,
                    targetPreview = cmt.text,
                    reason = reason,
                    details = details
                )
                commentToReport = null
            }
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.UiState
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.ui.components.BanglaEmptyState
import com.example.ui.components.BondhumelaAvatar
import com.example.ui.components.BondhumelaContentImage
import com.example.ui.components.FeedSkeletonLoader
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.util.toBanglaDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: BondhumelaViewModel,
    currentUserId: String,
    targetUserId: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenPostDetail: (String) -> Unit,
    onOpenVideo: (PostItem) -> Unit = {},
    onEditPost: (PostItem) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isOwnProfile = targetUserId == currentUserId
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPostsState.collectAsStateWithLifecycle()
    val myFollowingState by viewModel.myFollowingState.collectAsStateWithLifecycle()
    val myFollowersState by viewModel.myFollowersState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    var otherUserProfile by remember(targetUserId) { mutableStateOf<UserProfile?>(null) }
    var isLoadingOther by remember(targetUserId) { mutableStateOf(!isOwnProfile) }

    val otherPostsFlow = remember(targetUserId, isOwnProfile) {
        if (isOwnProfile) null else viewModel.observeOtherUserPosts(targetUserId)
    }
    val otherPosts by (otherPostsFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
        ?: remember { mutableStateOf(emptyList()) })

    LaunchedEffect(targetUserId, isOwnProfile) {
        if (!isOwnProfile) {
            isLoadingOther = true
            otherUserProfile = viewModel.loadUserProfile(targetUserId)
            isLoadingOther = false
        }
    }

    val profile: UserProfile? = if (isOwnProfile) {
        (myProfileState as? UiState.Success)?.data
    } else {
        otherUserProfile
    }

    val followingList = (myFollowingState as? UiState.Success)?.data.orEmpty()
    val followersList = (myFollowersState as? UiState.Success)?.data.orEmpty()
    val isFollowingTarget = followingList.any { it.followingId == targetUserId }

    var showFollowSheet by remember { mutableStateOf<String?>(null) } // "followers" or "following"
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<PostItem?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = if (isOwnProfile) "প্রোফাইল" else (profile?.fullName ?: "প্রোফাইল"),
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                if (showBackButton) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            },
            actions = {
                if (isOwnProfile) {
                    if (isAdmin) {
                        IconButton(onClick = onOpenAdminDashboard) {
                            Icon(
                                Icons.Outlined.AdminPanelSettings,
                                contentDescription = "অ্যাডমিন ড্যাশবোর্ড",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "সেটিংস")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        if ((isOwnProfile && myProfileState is UiState.Loading) || (!isOwnProfile && isLoadingOther)) {
            FeedSkeletonLoader(modifier = Modifier.padding(top = 16.dp))
        } else if (profile == null) {
            BanglaEmptyState(
                title = "প্রোফাইল পাওয়া যায়নি",
                subtitle = "এই ব্যবহারকারীর প্রোফাইলটি বর্তমানে অনুপলব্ধ।"
            )
        } else {
            val posts = if (isOwnProfile) {
                (myPostsState as? UiState.Success)?.data.orEmpty()
            } else {
                otherPosts
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "profile_header") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column {
                                // Cover Banner + Overlapping Avatar
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (profile.coverData.isNotBlank()) {
                                        BondhumelaContentImage(
                                            imageData = profile.coverData,
                                            contentDescription = "কভার ছবি",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_default_cover),
                                            contentDescription = "ডিফল্ট কভার ছবি",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(160.dp),
                                            contentScale = ContentScale.Crop
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .offset(x = 18.dp, y = 42.dp)
                                            .size(90.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            .padding(3.dp)
                                    ) {
                                        BondhumelaAvatar(
                                            name = profile.fullName,
                                            photoData = profile.photoData,
                                            size = 84.dp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(50.dp))

                                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                                    Text(
                                        text = profile.fullName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "@${profile.username}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (profile.bio.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = profile.bio,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Stats Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        StatPill(
                                            count = posts.size.toLong().coerceAtLeast(profile.postsCount),
                                            label = "পোস্ট",
                                            onClick = null
                                        )
                                        StatPill(
                                            count = profile.followersCount,
                                            label = "অনুসারী",
                                            onClick = if (isOwnProfile) {
                                                { showFollowSheet = "followers" }
                                            } else null
                                        )
                                        StatPill(
                                            count = profile.followingCount,
                                            label = "অনুসরণ",
                                            onClick = if (isOwnProfile) {
                                                { showFollowSheet = "following" }
                                            } else null
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    if (isOwnProfile) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = onEditProfile,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("edit_profile_button")
                                            ) {
                                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("প্রোফাইল সম্পাদনা")
                                            }
                                            OutlinedButton(
                                                onClick = onOpenSettings,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("সেটিংস")
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { viewModel.toggleFollow(profile, isFollowingTarget) },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("profile_follow_button")
                                            ) {
                                                Text(if (isFollowingTarget) "অনুসরণ করছেন" else "অনুসরণ করুন")
                                            }
                                            OutlinedButton(
                                                onClick = { showReportDialog = true },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Flag, contentDescription = "রিপোর্ট", modifier = Modifier.size(18.dp))
                                            }
                                            OutlinedButton(
                                                onClick = { showBlockDialog = true },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Block,
                                                    contentDescription = "ব্লক",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }

                    item(key = "posts_section_title") {
                        Text(
                            text = "পোস্টসমূহ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (posts.isEmpty()) {
                        item(key = "no_user_posts") {
                            BanglaEmptyState(
                                title = "কোনো পোস্ট পাওয়া যায়নি",
                                subtitle = if (isOwnProfile) "আপনি এখনো কোনো পোস্ট প্রকাশ করেননি।" else "এই ব্যবহারকারী এখনো কোনো পোস্ট করেননি।"
                            )
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            val reaction by viewModel.reactionFlowFor(post.id).collectAsStateWithLifecycle()
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                PostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    activeReaction = reaction,
                                    onAuthorClick = onOpenUserProfile,
                                    onPostClick = onOpenPostDetail,
                                    onOpenVideo = onOpenVideo,
                                    onToggleReaction = { type -> viewModel.toggleReaction(post, type) },
                                    onEditPost = if (isOwnProfile) { { onEditPost(post) } } else null,
                                    onDeletePost = if (isOwnProfile) { { postToDelete = post } } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Followers / Following Modal
    showFollowSheet?.let { mode ->
        val isFollowersMode = mode == "followers"
        AlertDialog(
            onDismissRequest = { showFollowSheet = null },
            title = {
                Text(
                    text = if (isFollowersMode) "আপনার অনুসারী (${followersList.size.toBanglaDigits()})"
                    else "আপনি অনুসরণ করছেন (${followingList.size.toBanglaDigits()})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val itemsList = if (isFollowersMode) followersList else followingList
                if (itemsList.isEmpty()) {
                    Text("এখনো এই তালিকায় কেউ নেই।")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsList.take(25).forEach { f ->
                            val uid = if (isFollowersMode) f.followerId else f.followingId
                            val name = if (isFollowersMode) f.followerName else f.followingName
                            val uname = if (isFollowersMode) f.followerUsername else f.followingUsername
                            val photo = if (isFollowersMode) f.followerPhotoData else f.followingPhotoData
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        showFollowSheet = null
                                        onOpenUserProfile(uid)
                                    }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BondhumelaAvatar(name = name, photoData = photo, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(name, fontWeight = FontWeight.SemiBold)
                                    Text("@$uname", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFollowSheet = null }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showReportDialog && profile != null) {
        ReportDialog(
            targetLabel = "অ্যাকাউন্ট",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                viewModel.submitReport(
                    targetType = "user",
                    targetId = profile.userId,
                    targetOwnerId = profile.userId,
                    targetPreview = "${profile.fullName} (@${profile.username})",
                    reason = reason,
                    details = details
                )
                showReportDialog = false
            }
        )
    }

    if (showBlockDialog && profile != null) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text("${profile.fullName}-কে ব্লক করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("ব্লক করলে এই ব্যবহারকারী আপনাকে অনুসরণ বা আপনার পোস্টে প্রতিক্রিয়া জানাতে পারবেন না।") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.blockUser(profile) {
                            showBlockDialog = false
                            if (showBackButton) onBack()
                        }
                    }
                ) { Text("ব্লক করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text("বাতিল") }
            }
        )
    }

    postToDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("পোস্ট মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("আপনি কি নিশ্চিতভাবে এই পোস্টটি স্থায়ীভাবে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deletePost(post.id)
                    postToDelete = null
                }) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun StatPill(
    count: Long,
    label: String,
    onClick: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toBanglaDigits(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

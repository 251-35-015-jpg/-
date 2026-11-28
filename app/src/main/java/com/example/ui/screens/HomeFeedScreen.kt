package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.UiState
import com.example.data.model.AnnouncementItem
import com.example.data.model.InterestGroups
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.data.model.ReactionType
import com.example.data.model.UserProfile
import com.example.ui.components.AnnouncementBannerCard
import com.example.ui.components.BanglaEmptyState
import com.example.ui.components.BanglaErrorState
import com.example.ui.components.FeedSkeletonLoader
import com.example.ui.components.PostCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.SponsoredAdCard
import com.example.ui.viewmodel.BondhumelaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: BondhumelaViewModel,
    currentUserId: String,
    onOpenCreatePost: () -> Unit,
    onOpenReels: (String?) -> Unit,
    onOpenVideoPlayer: (String) -> Unit,
    onEditPost: (PostItem) -> Unit,
    onOpenPostDetail: (String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedState by viewModel.filteredFeedPostsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    HomeFeedContent(
        feedState = feedState,
        announcements = (announcementsState as? UiState.Success)?.data.orEmpty(),
        selectedCategory = selectedCategory,
        selectedGroup = selectedGroup,
        isAdmin = isAdmin,
        currentUserId = currentUserId,
        reactionForPost = { postId ->
            val reaction by viewModel.reactionFlowFor(postId).collectAsStateWithLifecycle()
            reaction
        },
        onSelectCategory = { viewModel.selectCategoryFilter(it) },
        onSelectGroup = { viewModel.selectGroupFilter(it) },
        onRefreshFeed = { viewModel.refreshFeed() },
        onLoadMoreFeedPosts = { viewModel.loadMoreFeedPosts() },
        onToggleReaction = { post, type -> viewModel.toggleReaction(post, type) },
        onDeletePost = { postId -> viewModel.deletePost(postId) },
        onSubmitReport = { post, reason, details ->
            viewModel.submitReport(
                targetType = "post",
                targetId = post.id,
                targetOwnerId = post.authorId,
                targetPreview = post.content.ifBlank { "ছবিসহ পোস্ট" },
                reason = reason,
                details = details
            )
        },
        onBlockAuthor = { post ->
            viewModel.blockUser(
                UserProfile(
                    userId = post.authorId,
                    fullName = post.authorName,
                    username = post.authorUsername
                )
            )
        },
        onOpenCreatePost = onOpenCreatePost,
        onOpenReels = onOpenReels,
        onOpenVideoPlayer = onOpenVideoPlayer,
        onEditPost = onEditPost,
        onOpenPostDetail = onOpenPostDetail,
        onOpenUserProfile = onOpenUserProfile,
        onOpenAdminDashboard = onOpenAdminDashboard,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedContent(
    feedState: UiState<List<PostItem>>,
    announcements: List<AnnouncementItem> = emptyList(),
    selectedCategory: PostCategory? = null,
    selectedGroup: String? = null,
    isAdmin: Boolean = false,
    currentUserId: String,
    reactionForPost: @Composable (String) -> ReactionType? = { null },
    onSelectCategory: (PostCategory?) -> Unit = {},
    onSelectGroup: (String?) -> Unit = {},
    onRefreshFeed: () -> Unit = {},
    onLoadMoreFeedPosts: () -> Unit = {},
    onToggleReaction: (PostItem, ReactionType) -> Unit = { _, _ -> },
    onDeletePost: (String) -> Unit = {},
    onSubmitReport: (PostItem, com.example.data.model.ReportReason, String) -> Unit = { _, _, _ -> },
    onBlockAuthor: (PostItem) -> Unit = {},
    onOpenCreatePost: () -> Unit = {},
    onOpenReels: (String?) -> Unit = {},
    onOpenVideoPlayer: (String) -> Unit = {},
    onEditPost: (PostItem) -> Unit = {},
    onOpenPostDetail: (String) -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var postToDelete by remember { mutableStateOf<PostItem?>(null) }
    var postToReport by remember { mutableStateOf<PostItem?>(null) }
    var userToBlock by remember { mutableStateOf<PostItem?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val shouldLoadMore by remember(feedState) {
        derivedStateOf {
            val hasPosts = feedState is UiState.Success && feedState.data.isNotEmpty()
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            hasPosts && total > 5 && lastVisible >= total - 2
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMoreFeedPosts()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.bondhumela_icon_fg),
                        contentDescription = "বন্ধুমেলা লোগো",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "বন্ধুমেলা",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "বন্ধুদের সাথে, জীবনের গল্প।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            actions = {
                Surface(
                    onClick = { onOpenReels(null) },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("home_open_reels_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = "রিলস দেখুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "রিলস",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdminDashboard,
                        modifier = Modifier.testTag("open_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "অ্যাডমিন ড্যাশবোর্ড",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshFeed,
                    modifier = Modifier.testTag("refresh_feed_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "ফিড রিফ্রেশ"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    onRefreshFeed()
                    delay(450)
                    isRefreshing = false
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .testTag("home_feed_lazy_column"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Category Filter Row
                    item(key = "filter_chips") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedCategory == null,
                                        onClick = { onSelectCategory(null) },
                                        label = { Text("সব পোস্ট") }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = selectedCategory == PostCategory.REEL,
                                        onClick = { onSelectCategory(PostCategory.REEL) },
                                        label = { Text("রিলস") },
                                        modifier = Modifier.testTag("chip_filter_reel")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = selectedCategory == PostCategory.VIDEO,
                                        onClick = { onSelectCategory(PostCategory.VIDEO) },
                                        label = { Text("ভিডিও") },
                                        modifier = Modifier.testTag("chip_filter_video")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = selectedCategory == PostCategory.GROUP,
                                        onClick = { onSelectCategory(PostCategory.GROUP) },
                                        label = { Text("আগ্রহের গ্রুপ") }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = selectedCategory == PostCategory.EVENT,
                                        onClick = { onSelectCategory(PostCategory.EVENT) },
                                        label = { Text("লোকাল ইভেন্ট") }
                                    )
                                }
                            }

                            if (selectedCategory == PostCategory.GROUP) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = selectedGroup == null,
                                            onClick = { onSelectGroup(null) },
                                            label = { Text("সকল গ্রুপ") }
                                        )
                                    }
                                    items(InterestGroups.defaultGroups) { grp ->
                                        FilterChip(
                                            selected = selectedGroup == grp,
                                            onClick = { onSelectGroup(grp) },
                                            label = { Text(grp) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick Post Prompt Card
                    item(key = "quick_compose_prompt") {
                        Surface(
                            onClick = onOpenCreatePost,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_post_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "আপনার মনের কথা বা ইভেন্ট শেয়ার করুন...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "পোস্ট করুন",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Admin Announcements Banner
                    items(announcements, key = { "ann_${it.id}" }) { ann ->
                        AnnouncementBannerCard(announcement = ann)
                    }

                    // Feed Content
                    when (feedState) {
                        is UiState.Loading -> {
                            item(key = "skeleton") {
                                FeedSkeletonLoader()
                            }
                        }
                        is UiState.Error -> {
                            item(key = "error") {
                                BanglaErrorState(
                                    message = feedState.message,
                                    onRetry = onRefreshFeed
                                )
                            }
                        }
                        is UiState.Success -> {
                            if (feedState.data.isEmpty()) {
                                item(key = "empty") {
                                    BanglaEmptyState(
                                        title = "এখনো কোনো পোস্ট নেই",
                                        subtitle = "প্রথম বাংলা পোস্ট লিখে বন্ধুমেলায় গল্প শুরু করুন!",
                                        actionLabel = "প্রথম পোস্ট লিখুন",
                                        onAction = onOpenCreatePost
                                    )
                                }
                            } else {
                                itemsIndexed(
                                    items = feedState.data,
                                    key = { _, item -> item.id }
                                ) { index, post ->
                                    val reaction = reactionForPost(post.id)

                                    PostCard(
                                        post = post,
                                        currentUserId = currentUserId,
                                        activeReaction = reaction,
                                        onAuthorClick = onOpenUserProfile,
                                        onPostClick = onOpenPostDetail,
                                        onOpenVideo = { clicked ->
                                            if (clicked.isReel) onOpenReels(clicked.id)
                                            else onOpenVideoPlayer(clicked.id)
                                        },
                                        onToggleReaction = { type -> onToggleReaction(post, type) },
                                        onEditPost = if (post.authorId == currentUserId) {
                                            { onEditPost(post) }
                                        } else null,
                                        onDeletePost = if (post.authorId == currentUserId) {
                                            { postToDelete = post }
                                        } else null,
                                        onReportPost = if (post.authorId != currentUserId) {
                                            { postToReport = post }
                                        } else null,
                                        onBlockAuthor = if (post.authorId != currentUserId) {
                                            { userToBlock = post }
                                        } else null
                                    )

                                    if ((index + 1) % 5 == 0) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        SponsoredAdCard()
                                    }
                                }

                                item(key = "load_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(onClick = onLoadMoreFeedPosts) {
                                            Text("আরও পোস্ট দেখুন")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    postToDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            title = { Text("পোস্ট মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("আপনি কি নিশ্চিতভাবে এই পোস্টটি স্থায়ীভাবে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(post.id)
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
            targetLabel = "পোস্ট",
            onDismiss = { postToReport = null },
            onSubmit = { reason, details ->
                onSubmitReport(post, reason, details)
                postToReport = null
            }
        )
    }

    userToBlock?.let { post ->
        AlertDialog(
            onDismissRequest = { userToBlock = null },
            title = { Text("${post.authorName}-কে ব্লক করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("ব্লক করলে এই ব্যবহারকারী আপনার পোস্টে মন্তব্য বা লাইক দিতে পারবেন না এবং তাঁর পোস্ট ফিডে দেখাবে না।") },
            confirmButton = {
                Button(
                    onClick = {
                        onBlockAuthor(post)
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

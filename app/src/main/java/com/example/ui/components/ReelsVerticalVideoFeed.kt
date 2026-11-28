package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.example.data.model.PostItem
import com.example.data.model.ReactionType
import com.example.ui.theme.LoveCoral
import com.example.util.VideoMediaUtil
import com.example.util.formatBanglaRelativeTime
import com.example.util.toBanglaDigits
import kotlinx.coroutines.delay

/**
 * Full-screen vertical video feed component powered by Jetpack Media3 [ExoPlayer]
 * and [VerticalPager], supporting swipe-to-scroll, active-page auto-play,
 * tap & button pause/resume, seek bar, mute/speed controls, and engagement overlay.
 */
@OptIn(UnstableApi::class)
@Composable
fun ReelsVerticalVideoFeed(
    reels: List<PostItem>,
    currentUserId: String,
    initialIndex: Int = 0,
    isPlaybackSuppressed: Boolean = false,
    followingIds: Set<String> = emptySet(),
    reactionForPost: @Composable (String) -> ReactionType? = { null },
    onToggleReaction: (PostItem, ReactionType) -> Unit = { _, _ -> },
    onToggleFollow: (PostItem, Boolean) -> Unit = { _, _ -> },
    onOpenComments: (PostItem) -> Unit = {},
    onShareReel: (PostItem) -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {},
    onOpenPostDetail: (String) -> Unit = {},
    onEditPost: (PostItem) -> Unit = {},
    onDeletePost: (PostItem) -> Unit = {},
    onReportPost: (PostItem) -> Unit = {},
    onBlockAuthor: (PostItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (reels.isEmpty()) return

    val context = LocalContext.current
    val safeInitial = initialIndex.coerceIn(0, reels.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { reels.size }
    )

    val activePost = reels.getOrNull(pagerState.currentPage)
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isLifecycleResumed by remember { mutableStateOf(true) }
    var userPaused by remember(activePost?.id) { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember(activePost?.id) { mutableStateOf<String?>(null) }
    var currentPosMs by remember(activePost?.id) { mutableLongStateOf(0L) }
    var totalDurMs by remember(activePost?.id) {
        mutableLongStateOf((activePost?.videoDurationSec ?: 0L) * 1000L)
    }

    // Load media item whenever the active page changes
    LaunchedEffect(activePost?.id, activePost?.videoUrl) {
        val url = activePost?.videoUrl.orEmpty()
        playerError = null
        userPaused = false
        if (url.isNotBlank()) {
            isBuffering = true
            player.setMediaItem(MediaItem.fromUri(url))
            player.prepare()
        } else {
            player.stop()
            player.clearMediaItems()
            isBuffering = false
        }
    }

    // Auto-play active settled page; pause during scroll, explicit user pause, modal overlay, or lifecycle pause
    val shouldAutoPlay = activePost != null &&
        activePost.videoUrl.isNotBlank() &&
        !pagerState.isScrollInProgress &&
        !userPaused &&
        !isPlaybackSuppressed &&
        isLifecycleResumed

    LaunchedEffect(shouldAutoPlay, activePost?.id) {
        player.playWhenReady = shouldAutoPlay
        if (shouldAutoPlay) {
            player.play()
        } else {
            player.pause()
        }
    }

    LaunchedEffect(isMuted, playbackSpeed) {
        player.volume = if (isMuted) 0f else 1f
        player.setPlaybackSpeed(playbackSpeed)
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (player.duration > 0L) {
                    totalDurMs = player.duration
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = "ভিডিওটি প্লে করা যায়নি। সংযোগ বা ফাইলের উৎস পরীক্ষা করুন।"
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        isLifecycleResumed = false
        player.pause()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isLifecycleResumed = true
    }

    LaunchedEffect(player, activePost?.id, isPlaying) {
        while (true) {
            currentPosMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0L) totalDurMs = player.duration
            delay(250)
        }
    }

    fun togglePlayPause() {
        if (userPaused) {
            userPaused = false
            player.playWhenReady = true
            player.play()
        } else {
            userPaused = true
            player.playWhenReady = false
            player.pause()
        }
    }

    VerticalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        flingBehavior = PagerDefaults.flingBehavior(state = pagerState),
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
            .testTag("reels_vertical_pager")
    ) { pageIndex ->
        val post = reels[pageIndex]
        val isCurrentPage = pageIndex == pagerState.currentPage
        val reaction = reactionForPost(post.id)

        var showTapFeedback by remember { mutableStateOf(false) }
        var showHeartBurst by remember { mutableStateOf(false) }
        var captionExpanded by remember(post.id) { mutableStateOf(false) }
        var menuExpanded by remember(post.id) { mutableStateOf(false) }

        LaunchedEffect(showHeartBurst) {
            if (showHeartBurst) {
                delay(650)
                showHeartBurst = false
            }
        }
        LaunchedEffect(showTapFeedback) {
            if (showTapFeedback) {
                delay(550)
                showTapFeedback = false
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
                .testTag("reels_video_stage_${post.id}")
                .pointerInput(isCurrentPage, post.id, reaction) {
                    detectTapGestures(
                        onTap = {
                            if (isCurrentPage) {
                                togglePlayPause()
                                showTapFeedback = true
                            }
                        },
                        onDoubleTap = {
                            showHeartBurst = true
                            if (reaction != ReactionType.LOVE) {
                                onToggleReaction(post, ReactionType.LOVE)
                            }
                        }
                    )
                }
        ) {
            if (isCurrentPage) {
                ContentFrame(
                    player = player,
                    surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                    contentScale = if (post.isReel) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (post.videoThumbnailData.isNotBlank()) {
                BondhumelaContentImage(
                    imageData = post.videoThumbnailData,
                    contentDescription = "${post.authorName} এর ভিডিও প্রিভিউ",
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top & bottom scrims
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                        )
                    )
            )

            // Buffering indicator
            if (isCurrentPage && isBuffering && !userPaused && playerError == null) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("reels_buffering_${post.id}")
                )
            }

            // Playback error overlay with Bangla retry
            if (isCurrentPage && playerError != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = playerError.orEmpty(),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            playerError = null
                            userPaused = false
                            player.setMediaItem(MediaItem.fromUri(post.videoUrl))
                            player.prepare()
                            player.play()
                        }
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আবার চেষ্টা করুন")
                    }
                }
            }

            // Center Play/Pause status badge (persists while paused so user can resume)
            AnimatedVisibility(
                visible = isCurrentPage && (showTapFeedback || (userPaused && playerError == null)),
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.12f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    onClick = {
                        togglePlayPause()
                        showTapFeedback = true
                    },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .size(70.dp)
                        .testTag("reels_center_play_pause_${post.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (userPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (userPaused) "ভিডিও চালান" else "ভিডিও বিরতি",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }

            // Double-tap ❤️ Burst
            AnimatedVisibility(
                visible = showHeartBurst,
                enter = scaleIn(initialScale = 0.4f) + fadeIn(),
                exit = scaleOut(targetScale = 1.4f) + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = LoveCoral,
                    modifier = Modifier.size(96.dp)
                )
            }

            // Right-Side Engagement Action Rail
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 12.dp, bottom = 78.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable { onOpenUserProfile(post.authorId) }
                    ) {
                        BondhumelaAvatar(
                            name = post.authorName,
                            photoData = post.authorPhotoData,
                            size = 48.dp
                        )
                    }
                    if (post.authorId != currentUserId) {
                        val isFollowing = post.authorId in followingIds
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            onClick = { onToggleFollow(post, isFollowing) },
                            shape = RoundedCornerShape(50),
                            color = if (isFollowing) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = if (isFollowing) "ফলোয়িং" else "+ ফলো",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                val isLiked = reaction == ReactionType.LIKE
                ReelActionRailButton(
                    icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    label = post.likeCount.toBanglaDigits(),
                    contentDescription = "লাইক",
                    tint = if (isLiked) Color(0xFF42A5F5) else Color.White,
                    onClick = { onToggleReaction(post, ReactionType.LIKE) }
                )

                val isLoved = reaction == ReactionType.LOVE
                ReelActionRailButton(
                    icon = if (isLoved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = post.loveCount.toBanglaDigits(),
                    contentDescription = "ভালোবাসা",
                    tint = if (isLoved) LoveCoral else Color.White,
                    onClick = { onToggleReaction(post, ReactionType.LOVE) }
                )

                ReelActionRailButton(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = post.commentCount.toBanglaDigits(),
                    contentDescription = "মন্তব্য",
                    tint = Color.White,
                    onClick = { onOpenComments(post) }
                )

                ReelActionRailButton(
                    icon = Icons.Outlined.Share,
                    label = "শেয়ার",
                    contentDescription = "শেয়ার",
                    tint = Color.White,
                    onClick = { onShareReel(post) }
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "আরও অপশন",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("পোস্ট বিস্তারিত দেখুন") },
                            onClick = {
                                menuExpanded = false
                                onOpenPostDetail(post.id)
                            }
                        )
                        if (post.authorId == currentUserId) {
                            DropdownMenuItem(
                                text = { Text("সম্পাদনা করুন") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEditPost(post)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeletePost(post)
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("রিপোর্ট করুন") },
                                leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onReportPost(post)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("ব্লক করুন", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Block,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onBlockAuthor(post)
                                }
                            )
                        }
                    }
                }
            }

            // Bottom-Left Caption, Progress Scrubber & Playback Controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 80.dp, bottom = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onOpenUserProfile(post.authorId) }
                ) {
                    Text(
                        text = post.authorName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (post.isReel) "রিলস" else "ভিডিও",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "@${post.authorUsername} • ${formatBanglaRelativeTime(post.createdAt)}",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )

                if (post.content.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = post.content,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (captionExpanded) 8 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { captionExpanded = !captionExpanded }
                    )
                }

                if (isCurrentPage) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = if (totalDurMs > 0L) (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction ->
                                if (totalDurMs > 0L) {
                                    val seekPos = (fraction * totalDurMs).toLong()
                                    currentPosMs = seekPos
                                    player.seekTo(seekPos)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF42A5F5),
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${VideoMediaUtil.formatMillisToBanglaTime(currentPosMs)}/${VideoMediaUtil.formatMillisToBanglaTime(totalDurMs)}",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                togglePlayPause()
                                showTapFeedback = true
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.testTag("reels_play_pause_button_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (userPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (userPaused) "চালান" else "বিরতি",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (userPaused) "চালান" else "বিরতি",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Surface(
                            onClick = { isMuted = !isMuted },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.testTag("reels_mute_button_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "শব্দ চালু করুন" else "নিঃশব্দ করুন",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMuted) "নিঃশব্দ" else "শব্দ চালু",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                playbackSpeed = when (playbackSpeed) {
                                    1.0f -> 1.5f
                                    1.5f -> 2.0f
                                    else -> 1.0f
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            val speedLabel = when (playbackSpeed) {
                                1.5f -> "১.৫x গতি"
                                2.0f -> "২x গতি"
                                else -> "১x গতি"
                            }
                            Text(
                                text = speedLabel,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelActionRailButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.35f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

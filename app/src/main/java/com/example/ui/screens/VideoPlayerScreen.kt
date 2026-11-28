package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.example.data.firebase.UiState
import com.example.data.model.PostItem
import com.example.data.model.ReactionType
import com.example.data.model.UserProfile
import com.example.ui.components.BanglaEmptyState
import com.example.ui.components.BanglaErrorState
import com.example.ui.components.BondhumelaAvatar
import com.example.ui.components.sharePostWithAndroidChooser
import com.example.ui.theme.LoveCoral
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.ui.viewmodel.PostDetailViewModel
import com.example.util.VideoMediaUtil
import com.example.util.formatBanglaRelativeTime
import com.example.util.toBanglaDigits
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    postId: String,
    mainViewModel: BondhumelaViewModel,
    detailViewModel: PostDetailViewModel,
    currentUserId: String,
    onBack: () -> Unit,
    onOpenPostDetail: (String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val postState by detailViewModel.postState.collectAsStateWithLifecycle()
    val myReaction by detailViewModel.myReaction.collectAsStateWithLifecycle()
    val myProfileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val followingList by mainViewModel.myFollowingState.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    val followingIds = remember(followingList) {
        (followingList as? UiState.Success)?.data?.map { it.followingId }?.toSet().orEmpty()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val state = postState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BanglaErrorState(message = state.message, onRetry = onBack)
                }
            }

            is UiState.Success -> {
                val post = state.data
                if (post == null || post.videoUrl.isBlank()) {
                    BanglaEmptyState(
                        title = "ভিডিওটি পাওয়া যায়নি",
                        subtitle = "এই ভিডিও পোস্টটি মুছে ফেলা হয়ে থাকতে পারে।",
                        actionLabel = "ফিরে যান",
                        onAction = onBack
                    )
                } else {
                    VideoTheaterLayout(
                        post = post,
                        currentUserId = currentUserId,
                        myReaction = myReaction,
                        isFollowing = post.authorId in followingIds,
                        onBack = onBack,
                        onToggleReaction = { type ->
                            myProfile?.let { detailViewModel.toggleReaction(it, type) }
                        },
                        onToggleFollow = {
                            mainViewModel.toggleFollow(
                                target = UserProfile(
                                    userId = post.authorId,
                                    fullName = post.authorName,
                                    username = post.authorUsername,
                                    photoData = post.authorPhotoData
                                ),
                                currentlyFollowing = post.authorId in followingIds
                            )
                        },
                        onOpenPostDetail = { onOpenPostDetail(post.id) },
                        onOpenUserProfile = { onOpenUserProfile(post.authorId) }
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoTheaterLayout(
    post: PostItem,
    currentUserId: String,
    myReaction: ReactionType?,
    isFollowing: Boolean,
    onBack: () -> Unit,
    onToggleReaction: (ReactionType) -> Unit,
    onToggleFollow: () -> Unit,
    onOpenPostDetail: () -> Unit,
    onOpenUserProfile: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(post.id, post.videoUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(post.videoUrl))
            prepare()
            playWhenReady = true
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var fillCrop by remember { mutableStateOf(false) }
    var showHud by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(post.videoDurationSec * 1000L) }

    LaunchedEffect(isMuted, speed) {
        player.volume = if (isMuted) 0f else 1f
        player.setPlaybackSpeed(speed)
    }

    LaunchedEffect(showHud, isPlaying) {
        if (showHud && isPlaying) {
            delay(4000)
            showHud = false
        }
    }

    LaunchedEffect(player, isPlaying) {
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0L) durationMs = player.duration
            delay(250)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (player.duration > 0L) durationMs = player.duration
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = "ভিডিওটি প্লে করা যায়নি।"
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        player.pause()
    }

    val videoStage: @Composable (Modifier) -> Unit = { stageModifier ->
        Box(
            modifier = stageModifier
                .background(Color.Black)
                .clickable { showHud = !showHud }
                .testTag("video_theater_stage")
        ) {
            ContentFrame(
                player = player,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                contentScale = if (fillCrop) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            if (isBuffering && errorMessage == null) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            errorMessage?.let { err ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(err, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            errorMessage = null
                            player.setMediaItem(MediaItem.fromUri(post.videoUrl))
                            player.prepare()
                            player.play()
                        }
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("পুনরায় চেষ্টা করুন")
                    }
                }
            }

            AnimatedVisibility(
                visible = showHud && errorMessage == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Black.copy(alpha = 0.2f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ফিরে যান",
                                tint = Color.White
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = {
                                    speed = when (speed) {
                                        1.0f -> 1.25f
                                        1.25f -> 1.5f
                                        1.5f -> 2.0f
                                        2.0f -> 0.75f
                                        else -> 1.0f
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                val label = when (speed) {
                                    0.75f -> "০.৭৫x"
                                    1.25f -> "১.২৫x"
                                    1.5f -> "১.৫x"
                                    2.0f -> "২x"
                                    else -> "১x"
                                }
                                Text(
                                    text = label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(onClick = { fillCrop = !fillCrop }) {
                                Icon(
                                    imageVector = Icons.Filled.AspectRatio,
                                    contentDescription = "স্ক্রিন ফিট পরিবর্তন",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = { isMuted = !isMuted }) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "শব্দ চালু" else "নিঃশব্দ",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Center transport controls (-10s, Play/Pause, +10s)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay10,
                                contentDescription = "১০ সেকেন্ড পেছনে",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Surface(
                            onClick = { if (player.isPlaying) player.pause() else player.play() },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "বিরতি" else "চালান",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val maxDur = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                                player.seekTo((player.currentPosition + 10_000L).coerceAtMost(maxDur))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forward10,
                                contentDescription = "১০ সেকেন্ড সামনে",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Bottom seek bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = VideoMediaUtil.formatMillisToBanglaTime(positionMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction ->
                                if (durationMs > 0L) {
                                    val seekPos = (fraction * durationMs).toLong()
                                    positionMs = seekPos
                                    player.seekTo(seekPos)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color(0xFF42A5F5),
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text(
                            text = VideoMediaUtil.formatMillisToBanglaTime(durationMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }

    val detailsColumn: @Composable (Modifier) -> Unit = { colModifier ->
        Column(
            modifier = colModifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenUserProfile),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BondhumelaAvatar(
                        name = post.authorName,
                        photoData = post.authorPhotoData,
                        size = 46.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${post.authorUsername} • ${formatBanglaRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (post.authorId != currentUserId) {
                    Surface(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(50),
                        color = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (isFollowing) "ফলোয়িং" else "ফলো করুন",
                            color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (post.content.isNotBlank()) {
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val isLiked = myReaction == ReactionType.LIKE
                val isLoved = myReaction == ReactionType.LOVE

                Surface(
                    onClick = { onToggleReaction(ReactionType.LIKE) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLiked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "লাইক",
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("লাইক (${post.likeCount.toBanglaDigits()})")
                    }
                }

                Surface(
                    onClick = { onToggleReaction(ReactionType.LOVE) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLoved) LoveCoral.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLoved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "ভালোবাসা",
                            tint = if (isLoved) LoveCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ভালোবাসা (${post.loveCount.toBanglaDigits()})")
                    }
                }

                Surface(
                    onClick = { sharePostWithAndroidChooser(context, post) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "শেয়ার", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("শেয়ার")
                    }
                }
            }

            Button(
                onClick = onOpenPostDetail,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("মন্তব্য দেখুন ও লিখুন (${post.commentCount.toBanglaDigits()})")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp) {
            Row(modifier = Modifier.fillMaxSize()) {
                videoStage(
                    Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                )
                detailsColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                videoStage(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
                detailsColumn(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

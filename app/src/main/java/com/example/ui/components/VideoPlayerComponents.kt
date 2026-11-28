package com.example.ui.components

import android.content.Intent
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.util.VideoMediaUtil
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun InlineFeedVideoCard(
    post: PostItem,
    onOpenFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isReel = PostCategory.fromWire(post.category) == PostCategory.REEL
    val aspect = if (isReel) 4f / 5f else 16f / 9f

    var isPlayerActive by remember(post.id) { mutableStateOf(false) }
    var isPlaying by remember(post.id) { mutableStateOf(false) }
    var isMuted by remember(post.id) { mutableStateOf(false) }
    var isBuffering by remember(post.id) { mutableStateOf(false) }
    var playbackError by remember(post.id) { mutableStateOf<String?>(null) }
    var positionMs by remember(post.id) { mutableLongStateOf(0L) }
    var durationMs by remember(post.id) { mutableLongStateOf(post.videoDurationSec * 1000L) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B1324))
            .testTag("video_post_card_${post.id}")
    ) {
        if (!isPlayerActive) {
            // Thumbnail Preview Layer
            if (post.videoThumbnailData.isNotBlank()) {
                BondhumelaContentImage(
                    imageData = post.videoThumbnailData,
                    contentDescription = "${post.authorName} এর ভিডিও থাম্বনেইল",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0D284D),
                                    Color(0xFF1565C0),
                                    Color(0xFF0A1628)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isReel) Icons.Outlined.Movie else Icons.Outlined.VideoLibrary,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            // Subtle dark scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .clickable {
                        playbackError = null
                        isPlayerActive = true
                    }
            )

            // Center Play CTA
            Surface(
                onClick = {
                    playbackError = null
                    isPlayerActive = true
                },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.58f),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .testTag("play_inline_video_${post.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "ভিডিও চালান",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        } else {
            val player = remember(post.id, post.videoUrl) {
                ExoPlayer.Builder(context).build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    setMediaItem(MediaItem.fromUri(post.videoUrl))
                    prepare()
                    playWhenReady = true
                }
            }

            LaunchedEffect(isMuted, player) {
                player.volume = if (isMuted) 0f else 1f
            }

            DisposableEffect(player) {
                val listener = object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isBuffering = playbackState == Player.STATE_BUFFERING
                        if (player.duration > 0L) {
                            durationMs = player.duration
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        playbackError = "ভিডিওটি চালু করা যায়নি। সংযোগ বা ফাইলের উৎস পরীক্ষা করুন।"
                        isBuffering = false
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

            LaunchedEffect(player, isPlaying) {
                while (true) {
                    positionMs = player.currentPosition.coerceAtLeast(0L)
                    if (player.duration > 0L) durationMs = player.duration
                    delay(350)
                }
            }

            ContentFrame(
                player = player,
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                contentScale = if (isReel) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        if (player.isPlaying) player.pause() else player.play()
                    }
            )

            if (isBuffering && playbackError == null) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                )
            }

            playbackError?.let { errText ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = errText,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            playbackError = null
                            player.setMediaItem(MediaItem.fromUri(post.videoUrl))
                            player.prepare()
                            player.play()
                        }
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("আবার চেষ্টা করুন")
                    }
                }
            }

            // Bottom Inline Player Controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    color = Color(0xFF42A5F5),
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (player.isPlaying) player.pause() else player.play() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "বিরতি" else "চালান",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "শব্দ চালু করুন" else "নিঃশব্দ করুন",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = "${VideoMediaUtil.formatMillisToBanglaTime(positionMs)} / ${VideoMediaUtil.formatMillisToBanglaTime(durationMs)}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Surface(
                        onClick = {
                            player.pause()
                            onOpenFullscreen()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "পূর্ণ স্ক্রিনে দেখুন",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "পূর্ণ স্ক্রিন",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Top Overlay Badges (Category & Duration / Fullscreen Trigger)
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isReel) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isReel) "রিলস" else "ভিডিও",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (post.videoDurationSec > 0L && !isPlayerActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = VideoMediaUtil.formatBanglaDuration(post.videoDurationSec),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (!isPlayerActive) {
                    Surface(
                        onClick = onOpenFullscreen,
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.testTag("open_fullscreen_video_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "পূর্ণ স্ক্রিনে দেখুন",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isReel) "রিলস দেখুন" else "বড় পর্দায়",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

fun sharePostWithAndroidChooser(context: android.content.Context, post: PostItem) {
    val label = if (post.isReel) "বন্ধুমেলার রিলস" else "বন্ধুমেলার ভিডিও"
    val body = buildString {
        append("$label — ${post.authorName}")
        if (post.content.isNotBlank()) {
            append("\n\n${post.content}")
        }
        if (post.videoUrl.startsWith("https://")) {
            append("\n\nভিডিও লিংক: ${post.videoUrl}")
        }
        append("\n\nবন্ধুমেলা — বন্ধুদের সাথে, জীবনের গল্প।")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, label)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
}

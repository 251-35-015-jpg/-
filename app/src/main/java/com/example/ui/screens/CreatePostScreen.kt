package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color
import com.example.data.model.InterestGroups
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.ui.components.BondhumelaContentImage
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.util.ImageCompressionUtil
import com.example.util.VideoMediaUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    viewModel: BondhumelaViewModel,
    editingPost: PostItem? = null,
    initialCategory: PostCategory? = null,
    onBack: (() -> Unit)? = null,
    onPostSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLoading by viewModel.isActionLoading.collectAsStateWithLifecycle()

    var content by remember(editingPost?.id) { mutableStateOf(editingPost?.content.orEmpty()) }
    var imageData by remember(editingPost?.id) { mutableStateOf(editingPost?.imageData?.takeIf { it.isNotBlank() }) }
    var videoUrl by remember(editingPost?.id) { mutableStateOf(editingPost?.videoUrl.orEmpty()) }
    var videoThumbnailData by remember(editingPost?.id) { mutableStateOf(editingPost?.videoThumbnailData.orEmpty()) }
    var videoDurationSec by remember(editingPost?.id) { mutableStateOf(editingPost?.videoDurationSec ?: 0L) }
    var category by remember(editingPost?.id, initialCategory) {
        mutableStateOf(
            if (editingPost != null) PostCategory.fromWire(editingPost.category)
            else initialCategory ?: PostCategory.GENERAL
        )
    }
    var groupName by remember(editingPost?.id) {
        mutableStateOf(editingPost?.groupName?.takeIf { it.isNotBlank() } ?: InterestGroups.defaultGroups.first())
    }
    var eventLocation by remember(editingPost?.id) { mutableStateOf(editingPost?.eventLocation.orEmpty()) }
    var eventTimeText by remember(editingPost?.id) { mutableStateOf(editingPost?.eventTimeText.orEmpty()) }
    var isCompressing by remember { mutableStateOf(false) }
    var isProcessingVideo by remember { mutableStateOf(false) }
    var showVideoUrlField by remember(editingPost?.id) {
        mutableStateOf(editingPost?.videoUrl?.startsWith("https://") == true)
    }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    fun handlePickedUri(uri: Uri) {
        scope.launch {
            isCompressing = true
            val res = ImageCompressionUtil.compressImageToDataUri(context, uri)
            isCompressing = false
            res.onSuccess { encoded ->
                imageData = encoded
                viewModel.emitToast("ছবি যুক্ত করা হয়েছে।")
            }.onFailure { err ->
                viewModel.emitToast(err.message ?: "ছবি প্রক্রিয়াকরণ ব্যর্থ হয়েছে।")
            }
        }
    }

    fun handlePickedVideoUri(uri: Uri) {
        scope.launch {
            isProcessingVideo = true
            val res = VideoMediaUtil.importPickedVideoAndExtractMeta(context, uri)
            isProcessingVideo = false
            res.onSuccess { processed ->
                videoUrl = processed.playableUri
                videoThumbnailData = processed.thumbnailDataUri
                videoDurationSec = processed.durationSec
                if (category != PostCategory.REEL && category != PostCategory.VIDEO) {
                    category = if (processed.durationSec in 1L..60L) PostCategory.REEL else PostCategory.VIDEO
                }
                viewModel.emitToast("ভিডিও যুক্ত করা হয়েছে।")
            }.onFailure { err ->
                viewModel.emitToast(err.message ?: "ভিডিও প্রক্রিয়াকরণ ব্যর্থ হয়েছে।")
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { handlePickedUri(it) }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { handlePickedVideoUri(it) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCaptureUri?.let { handlePickedUri(it) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val captureUri = ImageCompressionUtil.createCameraCaptureUri(context)
            pendingCaptureUri = captureUri
            cameraLauncher.launch(captureUri)
        } else {
            viewModel.emitToast("ছবি তোলার জন্য ক্যামেরার অনুমতি প্রয়োজন।")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = if (editingPost != null) "পোস্ট সম্পাদনা" else "নতুন পোস্ট",
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Category Selection
                Text(
                    text = "পোস্টের ধরন",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PostCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.banglaLabel) }
                        )
                    }
                }

                if (category == PostCategory.GROUP) {
                    Text(
                        text = "আগ্রহের গ্রুপ নির্বাচন করুন",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(InterestGroups.defaultGroups) { grp ->
                            FilterChip(
                                selected = groupName == grp,
                                onClick = { groupName = grp },
                                label = { Text(grp) }
                            )
                        }
                    }
                }

                if (category == PostCategory.EVENT) {
                    OutlinedTextField(
                        value = eventLocation,
                        onValueChange = { if (it.length <= 120) eventLocation = it },
                        label = { Text("ইভেন্টের স্থান (যেমন: ধানমন্ডি লেক, ঢাকা)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = eventTimeText,
                        onValueChange = { if (it.length <= 80) eventTimeText = it },
                        label = { Text("তারিখ ও সময় (যেমন: শুক্রবার বিকেল ৪টা)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 2000) content = it },
                    label = { Text("বাংলায় আপনার গল্প বা ভাবনা লিখুন...") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_content_input")
                )

                // Media Pickers: Photo, Camera, Reel/Video
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isCompressing && !isProcessingVideo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_gallery_image_button")
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ছবি")
                    }

                    OutlinedButton(
                        onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                val captureUri = ImageCompressionUtil.createCameraCaptureUri(context)
                                pendingCaptureUri = captureUri
                                cameraLauncher.launch(captureUri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = !isCompressing && !isProcessingVideo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("capture_camera_image_button")
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ক্যামেরা")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !isCompressing && !isProcessingVideo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pick_gallery_video_button")
                    ) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ভিডিও / রিলস")
                    }

                    OutlinedButton(
                        onClick = {
                            showVideoUrlField = !showVideoUrlField
                            if (showVideoUrlField && category != PostCategory.REEL && category != PostCategory.VIDEO) {
                                category = PostCategory.VIDEO
                            }
                        },
                        enabled = !isCompressing && !isProcessingVideo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_video_url_button")
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ভিডিও লিংক")
                    }
                }

                if (showVideoUrlField || category == PostCategory.REEL || category == PostCategory.VIDEO) {
                    OutlinedTextField(
                        value = if (videoUrl.startsWith("file://")) "" else videoUrl,
                        onValueChange = { entered ->
                            videoUrl = entered.trim()
                            videoThumbnailData = ""
                            videoDurationSec = 0L
                        },
                        label = { Text("HTTPS ভিডিও লিংক (যেমন: https://.../video.mp4)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_url_input")
                    )
                }

                if (isCompressing || isProcessingVideo) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isProcessingVideo) "ভিডিও ও থাম্বনেইল প্রস্তুত হচ্ছে..." else "ছবি অপ্টিমাইজ করা হচ্ছে...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Selected Video Preview
                if (videoUrl.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (videoThumbnailData.isNotBlank()) {
                                    BondhumelaContentImage(
                                        imageData = videoThumbnailData,
                                        contentDescription = "নির্বাচিত ভিডিও প্রিভিউ",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 160.dp, max = 240.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF0E2342)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Outlined.Movie,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(38.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "স্ট্রিমিং ভিডিও লিংক যুক্ত হয়েছে",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                                if (videoDurationSec > 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.Black.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = "দৈর্ঘ্য: ${VideoMediaUtil.formatBanglaDuration(videoDurationSec)}",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        videoUrl = ""
                                        videoThumbnailData = ""
                                        videoDurationSec = 0L
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .testTag("remove_selected_video_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "ভিডিও সরান", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ভিডিও সরান", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (videoUrl.startsWith("file://")) {
                                Text(
                                    text = "নোট: গ্যালারির ভিডিও এই ডিভাইসে সরাসরি চলবে। সব ডিভাইসে স্ট্রিম করতে HTTPS লিংক ব্যবহার করুন।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Image Preview
                imageData?.let { img ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        BondhumelaContentImage(
                            imageData = img,
                            contentDescription = "নির্বাচিত ছবির প্রিভিউ",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 300.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Surface(
                            onClick = { imageData = null },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .testTag("remove_selected_image_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "ছবি সরান", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ছবি সরান", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                val hasValidVideo = videoUrl.isBlank() ||
                    videoUrl.startsWith("file://") ||
                    VideoMediaUtil.isValidHttpsVideoUrl(videoUrl)

                if (!hasValidVideo) {
                    Text(
                        text = "অনুগ্রহ করে https:// দিয়ে শুরু হওয়া বৈধ ভিডিও লিংক দিন।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val grp = if (category == PostCategory.GROUP) groupName else null
                        val loc = if (category == PostCategory.EVENT) eventLocation else null
                        val time = if (category == PostCategory.EVENT) eventTimeText else null
                        val cleanVideo = videoUrl.trim().takeIf { it.isNotEmpty() }
                        val cleanThumb = videoThumbnailData.takeIf { it.isNotBlank() }
                        if (editingPost != null) {
                            viewModel.updatePost(
                                postId = editingPost.id,
                                content = content,
                                imageData = imageData,
                                videoUrl = cleanVideo,
                                videoThumbnailData = cleanThumb,
                                videoDurationSec = videoDurationSec,
                                category = category,
                                groupName = grp,
                                eventLocation = loc,
                                eventTimeText = time,
                                onSuccess = onPostSaved
                            )
                        } else {
                            viewModel.createPost(
                                content = content,
                                imageData = imageData,
                                videoUrl = cleanVideo,
                                videoThumbnailData = cleanThumb,
                                videoDurationSec = videoDurationSec,
                                category = category,
                                groupName = grp,
                                eventLocation = loc,
                                eventTimeText = time,
                                onSuccess = {
                                    content = ""
                                    imageData = null
                                    videoUrl = ""
                                    videoThumbnailData = ""
                                    videoDurationSec = 0L
                                    eventLocation = ""
                                    eventTimeText = ""
                                    onPostSaved()
                                }
                            )
                        }
                    },
                    enabled = !isLoading && !isCompressing && !isProcessingVideo &&
                        hasValidVideo &&
                        (content.isNotBlank() || !imageData.isNullOrBlank() || videoUrl.isNotBlank()),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("publish_post_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = if (editingPost != null) "পোস্ট আপডেট করুন" else "প্রকাশ করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

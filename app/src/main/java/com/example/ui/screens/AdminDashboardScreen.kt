package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.AnnouncementItem
import com.example.data.model.PostItem
import com.example.data.model.ReportItem
import com.example.ui.components.BanglaEmptyState
import com.example.ui.components.BanglaErrorState
import com.example.ui.components.FeedSkeletonLoader
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.BondhumelaViewModel
import com.example.util.formatBanglaRelativeTime
import com.example.util.toBanglaDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    mainViewModel: BondhumelaViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isVerifiedAdmin by adminViewModel.isVerifiedAdmin.collectAsStateWithLifecycle()
    val stats by adminViewModel.dashboardStats.collectAsStateWithLifecycle()
    val usersState by adminViewModel.filteredUsersState.collectAsStateWithLifecycle()
    val userSearch by adminViewModel.userSearch.collectAsStateWithLifecycle()
    val postsState by adminViewModel.allPostsState.collectAsStateWithLifecycle()
    val reportsState by adminViewModel.allReportsState.collectAsStateWithLifecycle()
    val announcementsState by adminViewModel.allAnnouncementsState.collectAsStateWithLifecycle()
    val logsState by adminViewModel.adminLogsState.collectAsStateWithLifecycle()
    val selectedComments by adminViewModel.selectedPostComments.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var reportToReview by remember { mutableStateOf<ReportItem?>(null) }
    var postCommentsModal by remember { mutableStateOf<PostItem?>(null) }
    var editingAnnouncement by remember { mutableStateOf<AnnouncementItem?>(null) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        adminViewModel.toast.collect { msg -> mainViewModel.emitToast(msg) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("অ্যাডমিন ড্যাশবোর্ড", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        if (isVerifiedAdmin == null) {
            FeedSkeletonLoader(modifier = Modifier.padding(top = 16.dp))
            return
        }
        if (isVerifiedAdmin == false) {
            BanglaErrorState(
                message = "অননুমোদিত প্রবেশ: শুধুমাত্র যাচাইকৃত অ্যাডমিনিস্ট্রেটরগণ এই ড্যাশবোর্ডে প্রবেশ করতে পারবেন।",
                onRetry = onBack
            )
            return
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                // 6 Dashboard KPI Cards
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminStatCard("মোট ব্যবহারকারী", stats.totalUsers.toBanglaDigits(), Modifier.weight(1f))
                        AdminStatCard("মোট পোস্ট", stats.totalPosts.toBanglaDigits(), Modifier.weight(1f))
                        AdminStatCard("আজকের নতুন ব্যবহারকারী", stats.todayNewUsers.toBanglaDigits(), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminStatCard("আজকের পোস্ট", stats.todayPosts.toBanglaDigits(), Modifier.weight(1f))
                        AdminStatCard("মোট রিপোর্ট", stats.totalReports.toBanglaDigits(), Modifier.weight(1f))
                        AdminStatCard("অপেক্ষমাণ রিপোর্ট", stats.pendingReports.toBanglaDigits(), Modifier.weight(1f), highlight = stats.pendingReports > 0)
                    }
                }

                val tabs = listOf("রিপোর্ট", "ব্যবহারকারী", "পোস্ট ও মন্তব্য", "ঘোষণা", "অডিট লগ")
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        when (val state = reportsState) {
                            is UiState.Loading -> FeedSkeletonLoader(Modifier.padding(top = 12.dp))
                            is UiState.Error -> BanglaErrorState(state.message)
                            is UiState.Success -> {
                                if (state.data.isEmpty()) {
                                    BanglaEmptyState("কোনো রিপোর্ট নেই", "সবকিছু নিরাপদ ও স্বাভাবিক রয়েছে।")
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(state.data, key = { it.id }) { report ->
                                            Card(
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "${report.targetType.uppercase()} • ${report.reason}",
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = when (report.status) {
                                                                "resolved" -> "সমাধানকৃত"
                                                                "ignored" -> "উপেক্ষিত"
                                                                else -> "অপেক্ষমাণ"
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (report.status == "pending") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    Text(report.targetPreview, style = MaterialTheme.typography.bodyMedium)
                                                    if (report.details.isNotBlank()) {
                                                        Text("বিস্তারিত: ${report.details}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                    if (report.reviewNote.isNotBlank()) {
                                                        Text("অ্যাডমিন নোট: ${report.reviewNote}", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    if (report.status == "pending") {
                                                        Button(
                                                            onClick = { reportToReview = report },
                                                            modifier = Modifier.testTag("review_report_${report.id}")
                                                        ) {
                                                            Text("পর্যালোচনা করুন")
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

                    1 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            OutlinedTextField(
                                value = userSearch,
                                onValueChange = { adminViewModel.updateUserSearch(it) },
                                placeholder = { Text("ব্যবহারকারী খুঁজুন...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            )
                            when (val state = usersState) {
                                is UiState.Loading -> FeedSkeletonLoader()
                                is UiState.Error -> BanglaErrorState(state.message)
                                is UiState.Success -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(state.data, key = { it.userId }) { user ->
                                            val isSuspended = user.accountStatus == "suspended"
                                            Card(
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column {
                                                            Text(user.fullName, fontWeight = FontWeight.Bold)
                                                            Text("@${user.username}", style = MaterialTheme.typography.bodySmall)
                                                        }
                                                        Text(
                                                            text = if (isSuspended) "সাসপেন্ডেড" else "সক্রিয়",
                                                            color = if (isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        OutlinedButton(
                                                            onClick = { adminViewModel.toggleUserSuspension(user.userId, !isSuspended) }
                                                        ) {
                                                            Text(if (isSuspended) "পুনরুদ্ধার" else "সাসপেন্ড")
                                                        }
                                                        OutlinedButton(
                                                            onClick = { adminViewModel.deleteUser(user.userId) },
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                        ) {
                                                            Text("মুছুন")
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

                    2 -> {
                        when (val state = postsState) {
                            is UiState.Loading -> FeedSkeletonLoader(Modifier.padding(top = 12.dp))
                            is UiState.Error -> BanglaErrorState(state.message)
                            is UiState.Success -> {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(state.data, key = { it.id }) { post ->
                                        Card(
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("${post.authorName} (@${post.authorUsername})", fontWeight = FontWeight.Bold)
                                                Text(post.content.ifBlank { "[ছবিসহ পোস্ট]" }, maxLines = 3)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(onClick = {
                                                        postCommentsModal = post
                                                        adminViewModel.loadCommentsForPost(post.id)
                                                    }) {
                                                        Text("মন্তব্য দেখুন (${post.commentCount.toBanglaDigits()})")
                                                    }
                                                    OutlinedButton(
                                                        onClick = { adminViewModel.deletePost(post.id) },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                    ) {
                                                        Text("পোস্ট মুছুন")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Button(
                                onClick = {
                                    editingAnnouncement = null
                                    showAnnouncementDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                                    .testTag("create_announcement_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("নতুন নোটিশ তৈরি করুন")
                            }
                            when (val state = announcementsState) {
                                is UiState.Loading -> FeedSkeletonLoader()
                                is UiState.Error -> BanglaErrorState(state.message)
                                is UiState.Success -> {
                                    LazyColumn(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(state.data, key = { it.id }) { ann ->
                                            Card(
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(ann.title, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            if (ann.published) "প্রকাশিত" else "খসড়া",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(ann.body, style = MaterialTheme.typography.bodyMedium)
                                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                                        IconButton(onClick = {
                                                            editingAnnouncement = ann
                                                            showAnnouncementDialog = true
                                                        }) {
                                                            Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা")
                                                        }
                                                        IconButton(onClick = { adminViewModel.deleteAnnouncement(ann.id) }) {
                                                            Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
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

                    4 -> {
                        when (val state = logsState) {
                            is UiState.Loading -> FeedSkeletonLoader(Modifier.padding(top = 12.dp))
                            is UiState.Error -> BanglaErrorState(state.message)
                            is UiState.Success -> {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(state.data, key = { it.id }) { log ->
                                        Card(shape = RoundedCornerShape(14.dp)) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text("${log.action} • ${log.targetType}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                                Text("${log.adminEmail} • ${formatBanglaRelativeTime(log.createdAt)}", style = MaterialTheme.typography.labelSmall)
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
    }

    reportToReview?.let { report ->
        var note by remember(report.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportToReview = null },
            title = { Text("রিপোর্ট পর্যালোচনা", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("কারণ: ${report.reason}")
                    Text("বিষয়: ${report.targetPreview}")
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 280) note = it },
                        label = { Text("পর্যালোচনা নোট (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.resolveOrIgnoreReport(report.id, resolve = true, note = note)
                    reportToReview = null
                }) { Text("সমাধান করুন") }
            },
            dismissButton = {
                TextButton(onClick = {
                    adminViewModel.resolveOrIgnoreReport(report.id, resolve = false, note = note)
                    reportToReview = null
                }) { Text("উপেক্ষা করুন") }
            }
        )
    }

    postCommentsModal?.let { post ->
        AlertDialog(
            onDismissRequest = { postCommentsModal = null },
            title = { Text("পোস্টের মন্তব্যসমূহ", fontWeight = FontWeight.Bold) },
            text = {
                if (selectedComments.isEmpty()) {
                    Text("এই পোস্টে কোনো মন্তব্য নেই।")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedComments.take(20).forEach { cmt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cmt.authorName, fontWeight = FontWeight.SemiBold)
                                    Text(cmt.text, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { adminViewModel.deleteComment(post.id, cmt.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "মন্তব্য মুছুন", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { postCommentsModal = null }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showAnnouncementDialog) {
        var title by remember(editingAnnouncement) { mutableStateOf(editingAnnouncement?.title.orEmpty()) }
        var body by remember(editingAnnouncement) { mutableStateOf(editingAnnouncement?.body.orEmpty()) }
        var published by remember(editingAnnouncement) { mutableStateOf(editingAnnouncement?.published ?: true) }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text(if (editingAnnouncement == null) "নতুন ঘোষণা" else "ঘোষণা সম্পাদনা", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 120) title = it },
                        label = { Text("শিরোনাম") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { if (it.length <= 1000) body = it },
                        label = { Text("বিস্তারিত বার্তা") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("হোম ফিডে প্রকাশ করুন", modifier = Modifier.weight(1f))
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.saveAnnouncement(editingAnnouncement?.id, title, body, published) {
                            showAnnouncementDialog = false
                        }
                    },
                    enabled = title.isNotBlank() && body.isNotBlank()
                ) { Text("সংরক্ষণ") }
            },
            dismissButton = {
                TextButton(onClick = { showAnnouncementDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

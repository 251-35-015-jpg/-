package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.auth.signOut
import com.example.data.firebase.UiState
import com.example.data.model.BlockItem
import com.example.data.model.PrivateUserInfo
import com.example.ui.viewmodel.BondhumelaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: BondhumelaViewModel,
    darkModeEnabled: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenCommunityGuidelines: () -> Unit,
    onOpenAboutAndHelp: () -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMonetizationGuide: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val privateState by viewModel.privateInfoState.collectAsStateWithLifecycle()
    val blockedState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val privateInfo = (privateState as? UiState.Success)?.data
    val blockedList = (blockedState as? UiState.Success)?.data.orEmpty()

    SettingsContent(
        privateInfo = privateInfo,
        blockedList = blockedList,
        darkModeEnabled = darkModeEnabled,
        onToggleDarkMode = { enabled ->
            onToggleDarkMode(enabled)
            viewModel.updateSettings(
                profileVisibility = privateInfo?.profileVisibility ?: "public",
                darkMode = enabled,
                notifyLikes = privateInfo?.notifyLikes ?: true,
                notifyComments = privateInfo?.notifyComments ?: true,
                notifyFollows = privateInfo?.notifyFollows ?: true
            )
        },
        onSaveNotificationSettings = { likes, comments, follows ->
            viewModel.updateSettings(
                profileVisibility = privateInfo?.profileVisibility ?: "public",
                darkMode = darkModeEnabled,
                notifyLikes = likes,
                notifyComments = comments,
                notifyFollows = follows
            )
        },
        onUpdateVisibility = { visibility ->
            viewModel.updateSettings(
                profileVisibility = visibility,
                darkMode = darkModeEnabled,
                notifyLikes = privateInfo?.notifyLikes ?: true,
                notifyComments = privateInfo?.notifyComments ?: true,
                notifyFollows = privateInfo?.notifyFollows ?: true
            )
        },
        onUnblockUser = { blockedId -> viewModel.unblockUser(blockedId) },
        onConfirmLogout = {
            signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
        },
        onConfirmDeleteAccount = {
            val activity = context as? Activity ?: return@SettingsContent
            viewModel.deleteAccountWithReauth(activity, credentialManager, onDeleted = onSignedOut)
        },
        onBack = onBack,
        onOpenEditProfile = onOpenEditProfile,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onOpenCommunityGuidelines = onOpenCommunityGuidelines,
        onOpenAboutAndHelp = onOpenAboutAndHelp,
        onOpenMonetizationGuide = onOpenMonetizationGuide,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    privateInfo: PrivateUserInfo?,
    blockedList: List<BlockItem>,
    darkModeEnabled: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSaveNotificationSettings: (Boolean, Boolean, Boolean) -> Unit,
    onUpdateVisibility: (String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onConfirmLogout: () -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenCommunityGuidelines: () -> Unit,
    onOpenAboutAndHelp: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMonetizationGuide: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var showNotifDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("সেটিংস", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.Edit,
                            title = "প্রোফাইল সম্পাদনা",
                            subtitle = "নাম, ইউজারনেম, বায়ো ও ছবি পরিবর্তন করুন",
                            onClick = onOpenEditProfile,
                            testTag = "settings_edit_profile"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ডার্ক মোড", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (darkModeEnabled) "চালু রয়েছে" else "বন্ধ রয়েছে",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = darkModeEnabled,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.Notifications,
                            title = "নোটিফিকেশন সেটিংস",
                            subtitle = "লাইক, মন্তব্য ও ফলো অ্যালার্ট নিয়ন্ত্রণ করুন",
                            onClick = { showNotifDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.PrivacyTip,
                            title = "গোপনীয়তা",
                            subtitle = if (privateInfo?.profileVisibility == "followers") "শুধুমাত্র অনুসারীরা" else "সবার জন্য উন্মুক্ত",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.Block,
                            title = "ব্লক করা ব্যবহারকারী",
                            subtitle = "ব্লক করা অ্যাকাউন্ট দেখুন বা আনব্লক করুন",
                            onClick = { showBlockedDialog = true }
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.MonetizationOn,
                            title = "বিজ্ঞাপন ও আয় সেটআপ",
                            subtitle = "AdMob বিজ্ঞাপন সংযোগ ও পেমেন্ট প্রক্রিয়া গাইড",
                            testTag = "settings_monetization_row",
                            onClick = onOpenMonetizationGuide
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.Gavel,
                            title = "কমিউনিটি নির্দেশিকা",
                            subtitle = "বন্ধুমেলার নিরাপদ ও ভদ্র আচরণের নিয়মাবলি",
                            testTag = "settings_community_guidelines_row",
                            onClick = onOpenCommunityGuidelines
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.Description,
                            title = "গোপনীয়তা নীতি",
                            subtitle = "আপনার ডেটা ও নিরাপত্তার পূর্ণাঙ্গ নীতি",
                            testTag = "settings_privacy_policy_row",
                            onClick = onOpenPrivacyPolicy
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.Info,
                            title = "আমাদের সম্পর্কে",
                            subtitle = "বন্ধুমেলা (Bondhumela) পরিচিতি",
                            testTag = "settings_about_row",
                            onClick = onOpenAboutAndHelp
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            title = "সাহায্য ও যোগাযোগ",
                            subtitle = "সহায়তা কেন্দ্র ও অ্যাকাউন্ট মুছে ফেলার তথ্য",
                            testTag = "settings_help_row",
                            onClick = onOpenAboutAndHelp
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            title = "লগআউট",
                            subtitle = "আপনার বর্তমান সেশন থেকে প্রস্থান করুন",
                            onClick = { showLogoutDialog = true },
                            testTag = "logout_button"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsActionRow(
                            icon = Icons.Outlined.DeleteForever,
                            title = "অ্যাকাউন্ট ডিলিট করুন",
                            subtitle = "আপনার অ্যাকাউন্ট ও সকল ডেটা স্থায়ীভাবে মুছুন",
                            isDestructive = true,
                            onClick = { showDeleteAccountDialog = true },
                            testTag = "delete_account_button"
                        )
                    }
                }
            }
        }
    }

    if (showNotifDialog) {
        var likes by remember(privateInfo) { mutableStateOf(privateInfo?.notifyLikes ?: true) }
        var comments by remember(privateInfo) { mutableStateOf(privateInfo?.notifyComments ?: true) }
        var follows by remember(privateInfo) { mutableStateOf(privateInfo?.notifyFollows ?: true) }

        AlertDialog(
            onDismissRequest = { showNotifDialog = false },
            title = { Text("নোটিফিকেশন সেটিংস", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("লাইক ও ভালোবাসা", modifier = Modifier.weight(1f))
                        Switch(checked = likes, onCheckedChange = { likes = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("পোস্টে মন্তব্য", modifier = Modifier.weight(1f))
                        Switch(checked = comments, onCheckedChange = { comments = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("নতুন অনুসারী", modifier = Modifier.weight(1f))
                        Switch(checked = follows, onCheckedChange = { follows = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveNotificationSettings(likes, comments, follows)
                    showNotifDialog = false
                }) { Text("সংরক্ষণ করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showNotifDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showPrivacyDialog) {
        val currentVis = privateInfo?.profileVisibility ?: "public"
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("গোপনীয়তা সেটিংস", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("প্রোফাইল দৃশ্যমানতা নির্বাচন করুন:")
                    OutlinedButton(
                        onClick = {
                            onUpdateVisibility("public")
                            showPrivacyDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (currentVis == "public") "✓ সবার জন্য উন্মুক্ত" else "সবার জন্য উন্মুক্ত")
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateVisibility("followers")
                            showPrivacyDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (currentVis == "followers") "✓ শুধুমাত্র অনুসারীরা" else "শুধুমাত্র অনুসারীরা")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text("ব্লক করা ব্যবহারকারী", fontWeight = FontWeight.Bold) },
            text = {
                if (blockedList.isEmpty()) {
                    Text("আপনি এখনো কাউকে ব্লক করেননি।")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blockedList.forEach { block ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(block.blockedName, fontWeight = FontWeight.SemiBold)
                                    Text("@${block.blockedUsername}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = { onUnblockUser(block.blockedId) }) {
                                    Text("আনব্লক")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("লগআউট করবেন?", fontWeight = FontWeight.Bold) },
            text = { Text("আপনি কি নিশ্চিতভাবে বন্ধুমেলা থেকে লগআউট করতে চান?") },
            confirmButton = {
                Button(onClick = {
                    showLogoutDialog = false
                    onConfirmLogout()
                }) { Text("লগআউট") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("অ্যাকাউন্ট ডিলিট করবেন?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = {
                Text(
                    "সতর্কতা: এই কাজটি পূর্বাবস্থায় ফেরানো যাবে না। আপনার প্রোফাইল, পোস্ট, ফলো সম্পর্ক, ব্লক তালিকা এবং ব্যক্তিগত তথ্য স্থায়ীভাবে মুছে ফেলা হবে। নিরাপত্তার জন্য আপনার গুগল অ্যাকাউন্ট পুনরায় যাচাই করা হবে।"
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAccountDialog = false
                        onConfirmDeleteAccount()
                    }
                ) { Text("হ্যাঁ, অ্যাকাউন্ট মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val titleColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = titleColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAndHelpScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("আমাদের সম্পর্কে ও সহায়তা", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("বন্ধুমেলা (Bondhumela)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("বন্ধুদের সাথে, জীবনের গল্প।", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "বাংলাদেশের মানুষের জন্য নির্মিত একটি পরিচ্ছন্ন, নিরাপদ এবং বন্ধুত্বপূর্ণ বাংলা সামাজিক যোগাযোগ মাধ্যম—যেখানে আগ্রহের গ্রুপ ও স্থানীয় ইভেন্টের মাধ্যমে সবাই সহজে সংযুক্ত হতে পারেন।",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("সাহায্য ও যোগাযোগ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("• ইমেইল সহায়তা: support@bondhumela.example", style = MaterialTheme.typography.bodyMedium)
                        Text("• রিপোর্ট পর্যালোচনা: প্রতিটি পোস্ট বা প্রোফাইল রিপোর্ট আমাদের মডারেশন টিম যাচাই করে।", style = MaterialTheme.typography.bodyMedium)
                        Text("• অ্যাকাউন্ট মুছে ফেলার অনুরোধ: অ্যাপের সেটিংস থেকে সরাসরি অথবা আমাদের ডকুমেন্টেড ওয়েব ডিলিশন গাইডের মাধ্যমে অ্যাকাউন্ট মুছতে পারবেন।", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

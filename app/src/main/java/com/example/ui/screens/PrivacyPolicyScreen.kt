package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBright

private data class PolicySectionItem(
    val icon: ImageVector,
    val title: String,
    val body: String
)

private val privacyPolicySections = listOf(
    PolicySectionItem(
        icon = Icons.Outlined.PrivacyTip,
        title = "১. আমরা কী তথ্য সংগ্রহ করি (Data Collection)",
        body = "বন্ধুমেলা (Bondhumela) গুগল সাইন-ইন (Google Sign-In) এর মাধ্যমে আপনার নাম, প্রোফাইল ছবি ও ইমেইল ঠিকানা সংগ্রহ করে। এছাড়া আপনার তৈরি করা বাংলা পোস্ট, রিলস ও ভিডিও, ছবি, মন্তব্য, রিয়্যাকশন (লাইক ও ভালোবাসা) এবং ফলো/ব্লক তালিকা নিরাপদভাবে সংরক্ষিত হয়। আমরা কখনোই কোনো প্লেইনটেক্সট পাসওয়ার্ড সংরক্ষণ করি না।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.Shield,
        title = "২. তথ্যের ব্যবহার (How We Use Information)",
        body = "সংগৃহীত তথ্য শুধুমাত্র আপনার প্রোফাইল প্রদর্শন, বাংলা সোশ্যাল ফিড ও রিলস পরিচালনা, বন্ধু ও গ্রুপ খোঁজা, ফলোয়ার/মন্তব্য নোটিফিকেশন প্রদান, স্প্যাম প্রতিরোধ এবং কমিউনিটির নিরাপত্তা নিশ্চিত করতে ব্যবহৃত হয়।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.CloudDone,
        title = "৩. Firebase ও ক্লাউড নিরাপত্তা",
        body = "নিরাপদ অথেনটিকেশন ও ডেটাবেস পরিচালনার জন্য বন্ধুমেলা Google Firebase Authentication, Cloud Firestore এবং Firebase App Check ব্যবহার করে। প্রতিটি ডেটাবেস অনুরোধ কঠোর Firebase Security Rules দ্বারা যাচাইকৃত।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.Visibility,
        title = "৪. প্রোফাইল দৃশ্যমানতা ও প্রাইভেসি নিয়ন্ত্রণ",
        body = "আপনার পাবলিক প্রোফাইল (নাম, ইউজারনেম, বায়ো ও পোস্ট) আপনার নির্বাচিত দৃশ্যমানতা অনুযায়ী ('সবার জন্য উন্মুক্ত' অথবা 'শুধুমাত্র অনুসারীরা') প্রদর্শিত হয়। আপনার ইমেইল, নোটিফিকেশন পছন্দ এবং ব্যক্তিগত সেটিংস সম্পূর্ণ আলাদা প্রাইভেট ডকুমেন্টে সুরক্ষিত থাকে। ব্লক করা ব্যবহারকারী আপনার সাথে কোনো ইন্টারঅ্যাকশন করতে পারেন না।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.PermMedia,
        title = "৫. ছবি, রিলস ও ভিডিও মিডিয়া",
        body = "পোস্ট, প্রোফাইল, কভার ছবি ও রিলসের জন্য মিডিয়া নির্বাচনে Android Photo Picker ব্যবহৃত হয়—অতিরিক্ত ব্রড স্টোরেজ পারমিশন নেওয়া হয় না। নির্বাচিত ছবি ডিভাইসে অপ্টিমাইজ ও কমপ্রেস করে সংরক্ষণ করা হয় এবং ভিডিও লিংক HTTPS নিরাপত্তা যাচাইয়ের মাধ্যমে প্রদর্শিত হয়।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.AdsClick,
        title = "৬. বিজ্ঞাপন ও স্বচ্ছতা",
        body = "ফিডের মধ্যে প্রদর্শিত স্পনসরড কার্ডে স্পষ্টভাবে 'বিজ্ঞাপন • AdMob টেস্ট প্লেসমেন্ট' লেবেল দেখানো হয়। বন্ধুমেলা আপনার ব্যক্তিগত বার্তা বা প্রাইভেট প্রোফাইল তথ্য কোনো তৃতীয় পক্ষের কাছে বিক্রি করে না।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.DeleteForever,
        title = "৭. অ্যাকাউন্ট ও ডেটা মুছে ফেলা (Account Deletion)",
        body = "আপনি যেকোনো সময় 'সেটিংস > অ্যাকাউন্ট ডিলিট করুন' অপশন ব্যবহার করে আপনার গুগল অ্যাকাউন্ট পুনরায় যাচাইয়ের মাধ্যমে আপনার প্রোফাইল, পোস্ট, ফলো সম্পর্ক, ব্লক তালিকা এবং প্রাইভেট সেটিংস স্থায়ীভাবে মুছে ফেলতে পারবেন।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.History,
        title = "৮. ডেটা সংরক্ষণ সময়কাল ও আপনার অধিকার",
        body = "আপনার অ্যাকাউন্ট সক্রিয় থাকা পর্যন্ত তথ্য সংরক্ষিত থাকে। আপনি যেকোনো সময় প্রোফাইল সম্পাদনা, নিজস্ব পোস্ট বা মন্তব্য মুছে ফেলা এবং ডার্ক মোড ও নোটিফিকেশন সেটিংস পরিবর্তন করতে পারবেন।"
    ),
    PolicySectionItem(
        icon = Icons.Outlined.MailOutline,
        title = "৯. নীতি পরিবর্তন ও যোগাযোগ",
        body = "গোপনীয়তা নীতি হালনাগাদ হলে অ্যাপে জানানো হবে। গোপনীয়তা, ডেটা সুরক্ষা বা অ্যাকাউন্ট মুছে ফেলার অনুরোধ সংক্রান্ত যেকোনো প্রশ্নে যোগাযোগ করুন: support@bondhumela.example"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    onOpenCommunityGuidelines: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("privacy_policy_screen"),
        topBar = {
            TopAppBar(
                title = { Text("গোপনীয়তা নীতি", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("privacy_policy_back_button")
                    ) {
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
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag("privacy_policy_scroll"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(BrandBlue, BrandBlueBright)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "বন্ধুমেলা গোপনীয়তা নীতি",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "আপনার ব্যক্তিগত তথ্যের সুরক্ষা আমাদের সর্বোচ্চ অঙ্গীকার • সর্বশেষ হালনাগাদ: নভেম্বর ২০২৬",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                privacyPolicySections.forEach { section ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = section.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (onOpenCommunityGuidelines != null) {
                    OutlinedButton(
                        onClick = onOpenCommunityGuidelines,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("privacy_to_guidelines_button")
                    ) {
                        Icon(Icons.Outlined.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("কমিউনিটি নির্দেশিকা পড়ুন", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

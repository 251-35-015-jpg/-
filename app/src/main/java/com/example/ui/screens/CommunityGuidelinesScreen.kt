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
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.VerifiedUser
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

private data class GuidelineSectionItem(
    val icon: ImageVector,
    val title: String,
    val body: String
)

private val communityGuidelineSections = listOf(
    GuidelineSectionItem(
        icon = Icons.Outlined.FavoriteBorder,
        title = "১. পারস্পরিক শ্রদ্ধা ও বাংলাদেশি মূল্যবোধ",
        body = "বন্ধুমেলা বাংলাদেশের মানুষের জন্য একটি সৌহার্দ্যপূর্ণ ও ইতিবাচক ডিজিটাল আড্ডা। সকল অঞ্চল, ধর্ম, পেশা ও মতের মানুষের প্রতি ভদ্রতা ও সম্মান বজায় রাখুন। সুস্থ আলোচনা ও গঠনমূলক মতামতকে উৎসাহিত করুন।"
    ),
    GuidelineSectionItem(
        icon = Icons.Outlined.Block,
        title = "২. হয়রানি, উত্ত্যক্ত ও হুমকি শূন্য-সহনশীলতা",
        body = "কাউকে উত্ত্যক্ত করা, গালিগালাজ, ব্যক্তিগত আক্রমণ, অনুমতি ছাড়া ব্যক্তিগত তথ্য প্রকাশ বা কোনো ধরনের ভয়ভীতি ও হুমকি প্রদান কঠোরভাবে নিষিদ্ধ।"
    ),
    GuidelineSectionItem(
        icon = Icons.Outlined.ReportProblem,
        title = "৩. ভুয়া তথ্য, গুজব ও স্প্যাম বর্জন",
        body = "বিভ্রান্তিকর গুজব, যাচাইহীন মিথ্যা সংবাদ, প্রতারণামূলক বা ফিশিং লিংক এবং বারবার একই অপ্রাসঙ্গিক প্রচারণামূলক স্প্যাম পোস্ট বা মন্তব্য করা থেকে বিরত থাকুন।"
    ),
    GuidelineSectionItem(
        icon = Icons.Outlined.Gavel,
        title = "৪. ঘৃণামূলক বক্তব্য ও অনুপযুক্ত কনটেন্ট নিষিদ্ধ",
        body = "কোনো গোষ্ঠী বা ব্যক্তির বিরুদ্ধে বিদ্বেষমূলক বক্তব্য, সহিংসতা উসকে দেওয়া, বিপজ্জনক কর্মকাণ্ড বা অশ্লীল ও অনুপযুক্ত ছবি/লেখা প্রকাশ করা যাবে না।"
    ),
    GuidelineSectionItem(
        icon = Icons.Outlined.Movie,
        title = "৫. রিলস, ভিডিও ও কপিরাইট দায়বদ্ধতা",
        body = "রিলস বা ভিডিও আপলোডের সময় শুধুমাত্র নিজের ধারণকৃত বা বৈধভাবে অনুমোদিত নিরাপদ কনটেন্ট শেয়ার করুন। অন্যের কপিরাইট বা গোপনীয়তা লঙ্ঘন করে এমন ভিডিও পোস্ট করা নিষিদ্ধ।"
    ),
    GuidelineSectionItem(
        icon = Icons.Outlined.Flag,
        title = "৬. রিপোর্ট ও ব্লক ফিচারের দায়িত্বশীল ব্যবহার",
        body = "কোনো পোস্ট, রিলস, মন্তব্য বা প্রোফাইল নীতিমালা ভঙ্গ করলে তাৎক্ষণিক 'রিপোর্ট করুন' (হয়রানি, স্প্যাম, ভুয়া তথ্য, ঘৃণামূলক বক্তব্য, অনুপযুক্ত কনটেন্ট, হুমকি বা অন্যান্য কারণসহ) এবং 'ব্লক করুন' অপশন ব্যবহার করুন।"
    ),
    GuidelineSectionItem(
        icon = Icons.Outlined.Balance,
        title = "৭. মডারেশন, শাস্তিমূলক ব্যবস্থা ও আপিল",
        body = "রিপোর্টকৃত কনটেন্ট আমাদের মডারেশন টিম পর্যালোচনা করে। নীতিমালা ভঙ্গ করলে কনটেন্ট অপসারণ, সতর্কবার্তা কিংবা অ্যাকাউন্ট স্থগিত বা স্থায়ীভাবে নিষিদ্ধ করা হতে পারে। যেকোনো সহায়তা বা আপিলের জন্য যোগাযোগ করুন: support@bondhumela.example"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityGuidelinesScreen(
    onBack: () -> Unit,
    onOpenPrivacyPolicy: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("community_guidelines_screen"),
        topBar = {
            TopAppBar(
                title = { Text("কমিউনিটি নির্দেশিকা", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("community_guidelines_back_button")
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
                    .testTag("community_guidelines_scroll"),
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
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "বন্ধুমেলা কমিউনিটি নির্দেশিকা",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "বন্ধুদের সাথে, জীবনের গল্প — সবার জন্য নিরাপদ, সম্মানজনক ও আনন্দময় পরিবেশ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                communityGuidelineSections.forEach { section ->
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

                if (onOpenPrivacyPolicy != null) {
                    OutlinedButton(
                        onClick = onOpenPrivacyPolicy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guidelines_to_privacy_button")
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("গোপনীয়তা নীতি পড়ুন", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

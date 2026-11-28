package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ads.AdMobConfig
import com.example.data.ads.AdMobManager
import com.example.ui.components.SponsoredAdCard
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBright

private data class MonetizationStep(
    val icon: ImageVector,
    val title: String,
    val details: String
)

private val monetizationSteps = listOf(
    MonetizationStep(
        icon = Icons.Outlined.AdsClick,
        title = "ধাপ ১: Google AdMob অ্যাকাউন্ট ও অ্যাপ যুক্ত করুন",
        details = "admob.google.com-এ গিয়ে আপনার Google অ্যাকাউন্ট দিয়ে সাইন আপ করুন। এরপর 'Apps -> Add App' থেকে Android সিলেক্ট করে 'বন্ধুমেলা' যুক্ত করুন এবং Banner (ব্যানার) ও Interstitial (ইন্টারস্টিশিয়াল) Ad Unit তৈরি করুন।"
    ),
    MonetizationStep(
        icon = Icons.Outlined.Key,
        title = "ধাপ ২: AI Studio Secrets প্যানেলে আসল AdMob ID বসান",
        details = "কোনো কোড পরিবর্তন ছাড়াই AI Studio Secrets প্যানেলে নিচের ৪টি কী (Key) যোগ করুন:\n• ADMOB_APP_ID\n• ADMOB_BANNER_AD_UNIT_ID\n• ADMOB_INTERSTITIAL_AD_UNIT_ID\n• ADMOB_NATIVE_AD_UNIT_ID\nডিবাগ বিল্ডে স্বয়ংক্রিয়ভাবে Google টেস্ট আইডি চালু থাকে এবং রিলিজ (APK/AAB) বিল্ডে আপনার আসল আইডি কার্যকর হয়।"
    ),
    MonetizationStep(
        icon = Icons.Outlined.Public,
        title = "ধাপ ৩: Google Play প্রকাশনা ও app-ads.txt যাচাই",
        details = "বন্ধুমেলার রিলিজ AAB ফাইল Google Play Console-এ প্রকাশ করুন। এরপর AdMob ড্যাশবোর্ডে Play Store লিংক সংযুক্ত করুন এবং আপনার ওয়েবসাইটে app-ads.txt ফাইল যোগ করুন—এতে বিজ্ঞাপনদাতাদের আস্থা ও আয় (eCPM) বাড়ে।"
    ),
    MonetizationStep(
        icon = Icons.Outlined.AccountBalance,
        title = "ধাপ ৪: বাংলাদেশ থেকে আয়ের প্রসেস ও ব্যাংক পেমেন্ট",
        details = "১) AdMob Payments-এ আপনার সঠিক নাম, ঠিকানা ও ট্যাক্স তথ্য (W-8BEN / TIN) জমা দিন।\n২) আয়ে $১০ পূর্ণ হলে ডাকযোগে ৬ সংখ্যার PIN ভেরিফিকেশন সম্পন্ন করুন।\n৩) বাংলাদেশের বৈধ ব্যাংক অ্যাকাউন্ট ও SWIFT কোড দিয়ে Wire Transfer মেথড সেট করুন।\n৪) মোট ব্যালেন্স $১০০ পূর্ণ হলে প্রতি মাসের ২১–২৬ তারিখের মধ্যে সরাসরি ব্যাংকে টাকা পাঠানো হয়।"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonetizationGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val sdkReady by AdMobManager.isSdkInitialized.collectAsStateWithLifecycle()
    val interstitialStatus by AdMobManager.interstitialStatus.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("monetization_guide_screen"),
        topBar = {
            TopAppBar(
                title = { Text("বিজ্ঞাপন ও আয় সেটআপ", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("monetization_back_button")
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
                    .testTag("monetization_guide_scroll"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(BrandBlue, BrandBlueBright)))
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
                                        imageVector = Icons.Outlined.MonetizationOn,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AdMob বিজ্ঞাপন ও আয় ব্যবস্থা",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (AdMobConfig.IS_TEST_MODE) {
                                        "বর্তমান অবস্থা: নিরাপদ টেস্ট মোড চালু রয়েছে"
                                    } else {
                                        "বর্তমান অবস্থা: লাইভ প্রোডাকশন বিজ্ঞাপন সক্রিয়"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }

                // Active AdMob Configuration Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "বর্তমান SDK ও ইউনিট অবস্থা",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "SDK স্ট্যাটাস: ${if (sdkReady) "চালু ও সংযুক্ত" else "প্রস্তুত (টেস্ট/প্রিভিউ)"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "App ID: ${AdMobConfig.activeAppId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Banner Unit: ${AdMobConfig.activeBannerAdUnitId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Interstitial Unit: ${AdMobConfig.activeInterstitialAdUnitId} ($interstitialStatus)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { AdMobManager.loadInterstitial(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("load_test_interstitial_button")
                            ) {
                                Text("টেস্ট অ্যাড লোড করুন", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val activity = context as? Activity ?: return@Button
                                    AdMobManager.showInterstitialIfReady(activity, bypassCooldown = true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("show_test_interstitial_button")
                            ) {
                                Text("টেস্ট অ্যাড দেখুন", maxLines = 1)
                            }
                        }
                    }
                }

                // Live Banner Ad Preview
                Text(
                    text = "ফিড ব্যানার বিজ্ঞাপন প্রিভিউ (প্রতি ৫ পোস্ট পর পর):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SponsoredAdCard()

                monetizationSteps.forEach { step ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = step.details,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "জরুরি নীতি সতর্কতা: কখনোই নিজের অ্যাপের লাইভ বিজ্ঞাপনে নিজে ক্লিক করবেন না বা ব্যবহারকারীদের ক্লিক করতে বলবেন না। এতে AdMob অ্যাকাউন্ট স্থায়ীভাবে বাতিল হতে পারে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.UiState
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.ui.components.ReelsVerticalVideoFeed
import com.example.ui.components.ReportDialog
import com.example.ui.components.SponsoredAdCard
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityGuidelinesScreen
import com.example.ui.screens.HomeFeedContent
import com.example.ui.screens.MonetizationGuideScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ReelsEmptyView
import com.example.ui.screens.SettingsContent
import com.example.ui.theme.BondhumelaTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app resources contain Bondhumela Bangla branding and database id`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("বন্ধুমেলা", context.getString(R.string.app_name))
        assertEquals("বন্ধুদের সাথে, জীবনের গল্প।", context.getString(R.string.app_tagline))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `onboarding screen renders Bangla pages and next button`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                OnboardingScreen(onFinishOnboarding = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("বন্ধুদের সাথে, জীবনের গল্প").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_next_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("skip_onboarding_button").assertIsDisplayed()
    }

    @Test
    fun `auth screen renders Bangla login and registration tabs with Google Sign-In`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onOpenPrivacyPolicy = {},
                    onOpenCommunityGuidelines = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("auth_tab_login").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_tab_register").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("গোপনীয়তা নীতি").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("কমিউনিটি নির্দেশিকা").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_tab_register").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_register_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("নতুন অ্যাকাউন্ট নিবন্ধন করুন").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `sponsored ad card clearly marks AdMob test placement`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                SponsoredAdCard()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admob_test_banner_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("বিজ্ঞাপন • AdMob টেস্ট প্লেসমেন্ট").assertIsDisplayed()
    }

    @Test
    fun `report dialog renders all seven Bangla report reasons`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                ReportDialog(targetLabel = "পোস্ট", onDismiss = {}, onSubmit = { _, _ -> })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("হয়রানি").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("স্প্যাম").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("ভুয়া তথ্য").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("ঘৃণামূলক বক্তব্য").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("অনুপযুক্ত কনটেন্ট").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("হুমকি").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("অন্যান্য").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `reels empty view renders Bangla message and upload CTA`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                ReelsEmptyView(onCreateReel = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reels_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithText("এখনো কোনো রিলস বা ভিডিও নেই").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_first_reel_button").assertIsDisplayed()
    }

    @Test
    fun `reels vertical video feed supports pause resume toggle and swipe to next reel`() {
        val sampleReels = listOf(
            PostItem(
                id = "r1",
                authorId = "u1",
                authorName = "তানভীর আহমেদ",
                authorUsername = "tanvir",
                content = "প্রথম রিলস ভিডিও ক্যাপশন",
                category = PostCategory.REEL.wireValue,
                videoUrl = "https://example.com/reel1.mp4",
                videoDurationSec = 15L
            ),
            PostItem(
                id = "r2",
                authorId = "u2",
                authorName = "মিথিলা রহমান",
                authorUsername = "mithila",
                content = "দ্বিতীয় রিলস ভিডিও ক্যাপশন",
                category = PostCategory.REEL.wireValue,
                videoUrl = "https://example.com/reel2.mp4",
                videoDurationSec = 22L
            )
        )

        composeTestRule.setContent {
            BondhumelaTheme {
                ReelsVerticalVideoFeed(
                    reels = sampleReels,
                    currentUserId = "viewer_1"
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("reels_vertical_pager").assertIsDisplayed()
        composeTestRule.onNodeWithText("তানভীর আহমেদ").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("রিলস").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("প্রথম রিলস ভিডিও ক্যাপশন").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reels_play_pause_button_r1").assertIsDisplayed()
        composeTestRule.onNodeWithText("বিরতি").assertIsDisplayed()

        // Pause active reel
        composeTestRule.onNodeWithTag("reels_play_pause_button_r1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("চালান").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reels_center_play_pause_r1").assertIsDisplayed()

        // Resume active reel
        composeTestRule.onNodeWithTag("reels_play_pause_button_r1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("বিরতি").assertIsDisplayed()

        // Swipe up to second reel
        composeTestRule.onNodeWithTag("reels_vertical_pager").performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reels_video_stage_r2").assertIsDisplayed()
        composeTestRule.onNodeWithText("মিথিলা রহমান").assertIsDisplayed()
        composeTestRule.onNodeWithText("দ্বিতীয় রিলস ভিডিও ক্যাপশন").assertIsDisplayed()
    }

    @Test
    fun `privacy policy screen renders Bangla sections and cross-link`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                PrivacyPolicyScreen(
                    onBack = {},
                    onOpenCommunityGuidelines = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("privacy_policy_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("বন্ধুমেলা গোপনীয়তা নীতি").assertIsDisplayed()
        composeTestRule.onNodeWithText("১. আমরা কী তথ্য সংগ্রহ করি (Data Collection)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("৩. Firebase ও ক্লাউড নিরাপত্তা").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("৭. অ্যাকাউন্ট ও ডেটা মুছে ফেলা (Account Deletion)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("privacy_to_guidelines_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `community guidelines screen renders Bangla rules and cross-link`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                CommunityGuidelinesScreen(
                    onBack = {},
                    onOpenPrivacyPolicy = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("community_guidelines_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("বন্ধুমেলা কমিউনিটি নির্দেশিকা").assertIsDisplayed()
        composeTestRule.onNodeWithText("১. পারস্পরিক শ্রদ্ধা ও বাংলাদেশি মূল্যবোধ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("৬. রিপোর্ট ও ব্লক ফিচারের দায়িত্বশীল ব্যবহার").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("guidelines_to_privacy_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `settings screen links to Bangla privacy policy and community guidelines pages`() {
        composeTestRule.setContent {
            BondhumelaTheme {
                var activePage by remember { mutableStateOf("settings") }
                when (activePage) {
                    "settings" -> SettingsContent(
                        privateInfo = null,
                        blockedList = emptyList(),
                        darkModeEnabled = false,
                        onToggleDarkMode = {},
                        onSaveNotificationSettings = { _, _, _ -> },
                        onUpdateVisibility = {},
                        onUnblockUser = {},
                        onConfirmLogout = {},
                        onConfirmDeleteAccount = {},
                        onBack = {},
                        onOpenEditProfile = {},
                        onOpenPrivacyPolicy = { activePage = "privacy" },
                        onOpenCommunityGuidelines = { activePage = "guidelines" },
                        onOpenAboutAndHelp = {},
                        onOpenMonetizationGuide = { activePage = "monetization" }
                    )
                    "privacy" -> PrivacyPolicyScreen(
                        onBack = { activePage = "settings" },
                        onOpenCommunityGuidelines = { activePage = "guidelines" }
                    )
                    "guidelines" -> CommunityGuidelinesScreen(
                        onBack = { activePage = "settings" },
                        onOpenPrivacyPolicy = { activePage = "privacy" }
                    )
                    "monetization" -> MonetizationGuideScreen(
                        onBack = { activePage = "settings" }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Open Community Guidelines from Settings
        composeTestRule.onNodeWithTag("settings_community_guidelines_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("community_guidelines_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("বন্ধুমেলা কমিউনিটি নির্দেশিকা").assertIsDisplayed()

        // Navigate back to Settings
        composeTestRule.onNodeWithTag("community_guidelines_back_button").performClick()
        composeTestRule.waitForIdle()

        // Open Privacy Policy from Settings
        composeTestRule.onNodeWithTag("settings_privacy_policy_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("privacy_policy_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("বন্ধুমেলা গোপনীয়তা নীতি").assertIsDisplayed()

        // Navigate back to Settings and open Monetization & Ad Setup Guide
        composeTestRule.onNodeWithTag("privacy_policy_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_monetization_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("monetization_guide_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("AdMob বিজ্ঞাপন ও আয় ব্যবস্থা").assertIsDisplayed()
        composeTestRule.onNodeWithText("ধাপ ৪: বাংলাদেশ থেকে আয়ের প্রসেস ও ব্যাংক পেমেন্ট").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `home feed renders Firestore posts with user names timestamps and media in scrollable column`() {
        val samplePosts = listOf(
            PostItem(
                id = "post_img_1",
                authorId = "u1",
                authorName = "আরিফ হাসান",
                authorUsername = "arif_hasan",
                content = "ঢাকার বিকেলের সুন্দর ছবি",
                category = PostCategory.GENERAL.wireValue,
                imageData = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
                createdAt = Timestamp(Date(System.currentTimeMillis() - 300_000L))
            ),
            PostItem(
                id = "post_vid_2",
                authorId = "u2",
                authorName = "নুসরাত জাহান",
                authorUsername = "nusrat",
                content = "নতুন ভ্লগ ভিডিও দেখুন",
                category = PostCategory.VIDEO.wireValue,
                videoUrl = "https://example.com/vlog.mp4",
                videoDurationSec = 45L,
                createdAt = Timestamp(Date(System.currentTimeMillis() - 7_200_000L))
            )
        )

        composeTestRule.setContent {
            BondhumelaTheme {
                HomeFeedContent(
                    feedState = UiState.Success(samplePosts),
                    currentUserId = "viewer_1"
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_feed_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_feed_lazy_column")
            .performScrollToNode(hasTestTag("post_card_post_img_1"))
        composeTestRule.onNodeWithText("আরিফ হাসান").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_timestamp_post_img_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_image_post_img_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_feed_lazy_column")
            .performScrollToNode(hasTestTag("post_card_post_vid_2"))
        composeTestRule.onNodeWithText("নুসরাত জাহান").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_timestamp_post_vid_2", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_post_card_post_vid_2").assertIsDisplayed()
    }
}

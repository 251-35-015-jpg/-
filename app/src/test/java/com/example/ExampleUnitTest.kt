package com.example

import com.example.data.ads.AdMobConfig
import com.example.data.model.PostCategory
import com.example.data.model.PostItem
import com.example.data.model.ReactionType
import com.example.data.model.ReportReason
import com.example.data.model.UserProfile
import com.example.util.toBanglaDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `bangla digits conversion handles numbers properly`() {
        assertEquals("১২৩৪৫৬৭৮৯০", 1234567890L.toBanglaDigits())
        assertEquals("৪২", 42.toBanglaDigits())
    }

    @Test
    fun `post and user create maps never include DocumentId id field`() {
        val user = UserProfile(
            id = "doc_id",
            userId = "uid_1",
            fullName = "রাফিক",
            username = "rafiq_bd",
            usernameLower = "rafiq_bd",
            fullNameLower = "রাফিক"
        ).toCreateMap()
        assertFalse(user.containsKey("id"))
        assertEquals("active", user["accountStatus"])

        val post = PostItem(
            id = "post_id",
            authorId = "uid_1",
            authorName = "রাফিক",
            authorUsername = "rafiq_bd",
            content = "হ্যালো বন্ধুমেলা",
            category = PostCategory.EVENT.wireValue,
            eventLocation = "ঢাকা"
        ).toCreateMap()
        assertFalse(post.containsKey("id"))
        assertEquals("public", post["visibility"])
        assertEquals(0L, post["likeCount"])
    }

    @Test
    fun `report reasons match firestore security rule list`() {
        val expected = listOf(
            "হয়রানি",
            "স্প্যাম",
            "ভুয়া তথ্য",
            "ঘৃণামূলক বক্তব্য",
            "অনুপযুক্ত কনটেন্ট",
            "হুমকি",
            "অন্যান্য"
        )
        assertEquals(expected, ReportReason.entries.map { it.banglaText })
    }

    @Test
    fun `admob uses official Google test IDs only`() {
        assertTrue(AdMobConfig.IS_TEST_MODE)
        assertEquals("ca-app-pub-3940256099942544/6300978111", AdMobConfig.TEST_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/2247696110", AdMobConfig.TEST_NATIVE_AD_UNIT_ID)
    }

    @Test
    fun `reaction enum wire parsing falls back safely`() {
        assertEquals(ReactionType.LIKE, ReactionType.fromWire("like"))
        assertEquals(ReactionType.LOVE, ReactionType.fromWire("love"))
        assertEquals(null, ReactionType.fromWire("unknown"))
    }

    @Test
    fun `reel and video posts serialize valid fields and format bangla durations`() {
        val reel = PostItem(
            id = "reel_99",
            authorId = "uid_1",
            authorName = "নাদিয়া",
            authorUsername = "nadia_bd",
            content = "ঢাকার বিকাল",
            videoUrl = "https://example.com/reels/sunset.mp4",
            videoDurationSec = 45L,
            category = PostCategory.REEL.wireValue
        )
        val map = reel.toCreateMap()
        assertFalse(map.containsKey("id"))
        assertEquals("reel", map["category"])
        assertEquals("https://example.com/reels/sunset.mp4", map["videoUrl"])
        assertEquals(45L, map["videoDurationSec"])
        assertEquals("০:৪৫", com.example.util.VideoMediaUtil.formatBanglaDuration(45L))
        assertEquals("২:০৫", com.example.util.VideoMediaUtil.formatBanglaDuration(125L))
        assertTrue(com.example.util.VideoMediaUtil.isValidHttpsVideoUrl("https://cdn.example.com/v.mp4"))
        assertFalse(com.example.util.VideoMediaUtil.isValidHttpsVideoUrl("http://insecure.example.com/v.mp4"))
    }
}

package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkRulesTest {

    @Test
    fun `global parameters removed on any domain and fragments kept`() {
        val input =
            "https://example.org/article?id=42&utm_source=newsletter&utm_medium=email&utm_campaign=spring" +
                "&fbclid=IwAR123&gclid=Cj0KC&dclid=abc&msclkid=xyz&mc_cid=11&mc_eid=22&keep=yes#section-2"
        val expected = "https://example.org/article?id=42&keep=yes#section-2"
        assertEquals(expected, LinkRules.cleanUrl(input))
    }

    @Test
    fun `instagram removes igsh igshid ig_rid`() {
        val input = "https://www.instagram.com/reel/C9abc123/?igsh=MzRlODBiNWFlZA==&igshid=YmMyMTA2M2Y=&ig_rid=99&foo=bar#top"
        assertEquals("https://www.instagram.com/reel/C9abc123/?foo=bar#top", LinkRules.cleanUrl(input))
    }

    @Test
    fun `threads removes xmt slof igshid on threads net and threads com`() {
        val netInput = "https://www.threads.net/@user/post/ABC?xmt=AQF1&slof=1&igshid=2&keep=1"
        assertEquals("https://www.threads.net/@user/post/ABC?keep=1", LinkRules.cleanUrl(netInput))

        val comInput = "https://threads.com/@user/post/ABC?xmt=AQF1&slof=1#reply"
        assertEquals("https://threads.com/@user/post/ABC#reply", LinkRules.cleanUrl(comInput))
    }

    @Test
    fun `tiktok removes tracking params and keeps non-tracking`() {
        val input = "https://www.tiktok.com/@creator/video/739000?_r=1&_t=8oABC&is_from_webapp=1" +
            "&sender_device=pc&share_app_id=1233&share_link_id=abc-def&lang=en"
        assertEquals("https://www.tiktok.com/@creator/video/739000?lang=en", LinkRules.cleanUrl(input))
    }

    @Test
    fun `facebook and messenger remove tracking params including encoded __cft__`() {
        val input = "https://www.facebook.com/watch/?v=12345&mibextid=ZbWKwL&rdid=abc&share_url=https%3A%2F%2Ffb.com" +
            "&sfnsn=mo&__cft__%5B0%5D=AZX1&__cft__[1]=AZX2&__tn__=R%5D-R"
        assertEquals("https://www.facebook.com/watch/?v=12345", LinkRules.cleanUrl(input))

        val messenger = "https://www.messenger.com/t/123?mibextid=abc&__tn__=H-R&tab=1"
        assertEquals("https://www.messenger.com/t/123?tab=1", LinkRules.cleanUrl(messenger))
    }

    @Test
    fun `youtube removes si feature pp and keeps v t list and fragment`() {
        val input = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s&list=PL123&si=abc123&feature=shared&pp=ygUI#comments"
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=42s&list=PL123#comments",
            LinkRules.cleanUrl(input)
        )

        val shortYt = "https://youtu.be/dQw4w9WgXcQ?si=xyz789&t=90"
        assertEquals("https://youtu.be/dQw4w9WgXcQ?t=90", LinkRules.cleanUrl(shortYt))
    }

    @Test
    fun `x and twitter remove s t ref_src ref_url`() {
        val xInput = "https://x.com/jack/status/20?s=46&t=abcdef&ref_src=twsrc%5Etfw&ref_url=https%3A%2F%2Fexample.com"
        assertEquals("https://x.com/jack/status/20", LinkRules.cleanUrl(xInput))

        val twInput = "https://twitter.com/user/status/99?s=20&t=xyz&photo=1"
        assertEquals("https://twitter.com/user/status/99?photo=1", LinkRules.cleanUrl(twInput))
    }

    @Test
    fun `reddit removes share_id ref ref_source rdt`() {
        val input = "https://www.reddit.com/r/androiddev/comments/1abc/title/?share_id=xyz&ref=share&ref_source=link&rdt=555&context=3#t1_abc"
        assertEquals(
            "https://www.reddit.com/r/androiddev/comments/1abc/title/?context=3#t1_abc",
            LinkRules.cleanUrl(input)
        )
    }

    @Test
    fun `snapchat removes share_id sid`() {
        val input = "https://www.snapchat.com/spotlight/W7_abc?share_id=123&sid=456&locale=en-US"
        assertEquals("https://www.snapchat.com/spotlight/W7_abc?locale=en-US", LinkRules.cleanUrl(input))
    }

    @Test
    fun `linkedin removes trk trackingId refId rcm`() {
        val input = "https://www.linkedin.com/posts/someone_activity-123?trk=public_post&trackingId=abc%3D%3D&refId=def&rcm=ACoAA&view=full"
        assertEquals("https://www.linkedin.com/posts/someone_activity-123?view=full", LinkRules.cleanUrl(input))
    }

    @Test
    fun `pinterest removes invite_code sender sfo`() {
        val input = "https://www.pinterest.co.uk/pin/123456/?invite_code=aaa&sender=bbb&sfo=1&board=design"
        assertEquals("https://www.pinterest.co.uk/pin/123456/?board=design", LinkRules.cleanUrl(input))
    }

    @Test
    fun `spotify removes si and keeps other params`() {
        val input = "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?si=9f8e7d6c&context=spotify%3Aplaylist%3A123"
        assertEquals(
            "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?context=spotify%3Aplaylist%3A123",
            LinkRules.cleanUrl(input)
        )
    }

    @Test
    fun `amazon removes ref ref_ pd_rd pf_rd tag and keeps product params`() {
        val input = "https://www.amazon.com/dp/B08N5WRWNW?ref=nosim&ref_=as_li_ss_tl" +
            "&pd_rd_w=abc&pd_rd_r=def&pf_rd_p=ghi&pf_rd_r=jkl&tag=affiliate-20&psc=1&th=1#customerReviews"
        assertEquals(
            "https://www.amazon.com/dp/B08N5WRWNW?psc=1&th=1#customerReviews",
            LinkRules.cleanUrl(input)
        )
    }

    @Test
    fun `site rules apply only to their own domains`() {
        // 's' and 't' are stripped on x.com, NOT on example.com or youtube.com
        val generic = "https://example.com/search?s=query&t=10&si=abc&tag=news&ref=home&trk=1&sid=2"
        assertEquals(generic, LinkRules.cleanUrl(generic))

        // 'igsh' is stripped on instagram.com, NOT on reddit.com
        val reddit = "https://www.reddit.com/r/test?igsh=keepme&rdt=1"
        assertEquals("https://www.reddit.com/r/test?igsh=keepme", LinkRules.cleanUrl(reddit))
    }

    @Test
    fun `cleanTextOffline handles multiple links and preserves surrounding text`() {
        val input = "Hey! Watch https://youtu.be/abc?si=111&t=30, and check (https://x.com/user/status/1?s=20&t=99).\n" +
            "Also see https://open.spotify.com/track/xyz?si=secret!"
        val expected = "Hey! Watch https://youtu.be/abc?t=30, and check (https://x.com/user/status/1).\n" +
            "Also see https://open.spotify.com/track/xyz!"
        assertEquals(expected, LinkRules.cleanTextOffline(input))
    }

    @Test
    fun `short link detection matches only supported shortener domains and paths`() {
        assertTrue(LinkRules.isShortLink("https://vm.tiktok.com/ZM123abc/"))
        assertTrue(LinkRules.isShortLink("https://vt.tiktok.com/ZS123abc/"))
        assertTrue(LinkRules.isShortLink("https://www.tiktok.com/t/ZTR123abc/"))
        assertTrue(LinkRules.isShortLink("https://www.facebook.com/share/p/12345/"))
        assertTrue(LinkRules.isShortLink("https://fb.watch/abc123/"))
        assertTrue(LinkRules.isShortLink("https://www.reddit.com/r/kotlin/s/AbCdEf123"))
        assertTrue(LinkRules.isShortLink("https://pin.it/123abc"))
        assertTrue(LinkRules.isShortLink("https://bit.ly/3xyz"))
        assertTrue(LinkRules.isShortLink("https://tinyurl.com/yck123"))

        // Non-shortened links must NOT trigger network expansion
        assertFalse(LinkRules.isShortLink("https://www.tiktok.com/@user/video/123?_r=1"))
        assertFalse(LinkRules.isShortLink("https://www.facebook.com/watch/?v=123&mibextid=abc"))
        assertFalse(LinkRules.isShortLink("https://www.reddit.com/r/kotlin/comments/123/post/?share_id=1"))
        assertFalse(LinkRules.isShortLink("https://www.pinterest.com/pin/123/?sfo=1"))
        assertFalse(LinkRules.isShortLink("https://youtu.be/dQw4w9WgXcQ?si=123"))
        assertFalse(LinkRules.isShortLink("https://t.co/abc123"))
    }
}

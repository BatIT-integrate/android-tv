package app.universalmedia.androidtv

import app.universalmedia.androidtv.data.AppDeepLinkParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDeepLinkParserTest {
    @Test
    fun parsesOpenDeepLink() {
        val deepLink = AppDeepLinkParser.parse("universalmedia://open?contentId=demo-hls")

        assertEquals("demo-hls", deepLink?.contentId)
        assertFalse(deepLink?.autoPlay ?: true)
    }

    @Test
    fun parsesPlayDeepLink() {
        val deepLink = AppDeepLinkParser.parse("universalmedia://play?contentId=demo-hls")

        assertEquals("demo-hls", deepLink?.contentId)
        assertTrue(deepLink?.autoPlay ?: false)
    }

    @Test
    fun ignoresUnknownSchemeOrMissingContentId() {
        assertNull(AppDeepLinkParser.parse("https://example.com/open?contentId=demo-hls"))
        assertNull(AppDeepLinkParser.parse("universalmedia://open"))
    }

    @Test
    fun parsesHttpsWatchAndPlayLinks() {
        val watch = AppDeepLinkParser.parse(
            "https://apps.example.com/watch/demo-hls",
            allowedHttpsHost = "apps.example.com",
        )
        val play = AppDeepLinkParser.parse(
            "https://apps.example.com/play/demo-hls",
            allowedHttpsHost = "apps.example.com",
        )

        assertEquals("demo-hls", watch?.contentId)
        assertFalse(watch?.autoPlay ?: true)
        assertEquals("demo-hls", play?.contentId)
        assertTrue(play?.autoPlay ?: false)
    }

    @Test
    fun rejectsHttpsLinksForUnexpectedHostWhenHostPolicyIsProvided() {
        assertNull(
            AppDeepLinkParser.parse(
                "https://evil.example/watch/demo-hls",
                allowedHttpsHost = "apps.example.com",
            ),
        )
    }
}

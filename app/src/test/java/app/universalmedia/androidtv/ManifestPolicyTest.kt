package app.universalmedia.androidtv

import app.universalmedia.androidtv.data.ManifestPolicy
import app.universalmedia.androidtv.data.ManifestSource
import app.universalmedia.androidtv.model.ContentPlayback
import app.universalmedia.androidtv.model.ManifestApp
import app.universalmedia.androidtv.model.ManifestColors
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.ManifestNavigation
import app.universalmedia.androidtv.model.ManifestRoute
import app.universalmedia.androidtv.model.ManifestTheme
import app.universalmedia.androidtv.model.StreamFormat
import app.universalmedia.androidtv.model.UniversalManifest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestPolicyTest {
    @Test
    fun acceptsYouTubeExternalRoutingForYouTubeHosts() {
        val content = ManifestContentItem(
            id = "yt-1",
            type = "clip",
            title = "YouTube Clip",
            playback = ContentPlayback(
                url = "https://www.youtube.com/watch?v=abc123",
                streamFormat = StreamFormat.Youtube,
            ),
        )

        assertTrue(ManifestPolicy.canOpenExternal(content))
        assertTrue(ManifestPolicy.validateManifest(baseManifest(content), ManifestSource.Remote).isEmpty())
    }

    @Test
    fun rejectsYouTubeFormatPointingAtNonYouTubeHost() {
        val content = ManifestContentItem(
            id = "yt-1",
            type = "clip",
            title = "Spoofed Clip",
            playback = ContentPlayback(
                url = "https://example.com/watch?v=abc123",
                streamFormat = StreamFormat.Youtube,
            ),
        )

        assertFalse(ManifestPolicy.canOpenExternal(content))
        assertTrue(
            ManifestPolicy.validateManifest(baseManifest(content), ManifestSource.Remote)
                .any { it.contains("YouTube item must use a YouTube URL") },
        )
    }

    @Test
    fun rejectsRemoteHttpDirectPlaybackOutsideLocalDevelopmentHosts() {
        val content = ManifestContentItem(
            id = "clip-1",
            type = "clip",
            title = "Insecure Clip",
            playback = ContentPlayback(
                url = "http://media.example.com/video.mp4",
                streamFormat = StreamFormat.Mp4,
            ),
        )

        assertTrue(
            ManifestPolicy.validateManifest(baseManifest(content), ManifestSource.Remote)
                .any { it.contains("Remote direct playback must use HTTPS") },
        )
    }

    @Test
    fun rejectsTelemetryEndpointThatIsNotHttpsForRemoteManifest() {
        assertFalse(
            ManifestPolicy.isAllowedTelemetryEndpoint(
                "http://analytics.example.com/events",
                ManifestSource.Remote,
            ),
        )
    }

    private fun baseManifest(content: ManifestContentItem): UniversalManifest =
        UniversalManifest(
            schemaVersion = "0.1",
            app = ManifestApp(
                id = "demo",
                title = "Demo",
                version = "1.0.0",
                defaultLocale = "uk-UA",
            ),
            theme = ManifestTheme(
                colors = ManifestColors(
                    background = "#101418",
                    surface = "#1B2229",
                    text = "#F4F7FA",
                    accent = "#2FBF71",
                    focus = "#F2C94C",
                ),
            ),
            navigation = ManifestNavigation(rootRoute = ManifestRoute("home")),
            content = listOf(content),
        )
}

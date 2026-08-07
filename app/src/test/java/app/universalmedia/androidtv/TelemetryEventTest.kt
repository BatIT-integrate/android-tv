package app.universalmedia.androidtv

import app.universalmedia.androidtv.data.ManifestRepository
import app.universalmedia.androidtv.data.TelemetryEvent
import app.universalmedia.androidtv.model.ManifestApp
import app.universalmedia.androidtv.model.ManifestColors
import app.universalmedia.androidtv.model.ManifestNavigation
import app.universalmedia.androidtv.model.ManifestRoute
import app.universalmedia.androidtv.model.ManifestTheme
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryEventTest {
    @Test
    fun serializesPlaybackEventWithoutSecrets() {
        val manifest = UniversalManifest(
            schemaVersion = "0.1",
            app = ManifestApp(
                id = "demo-app",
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
        )

        val event = TelemetryEvent.contentEvent(
            manifest = manifest,
            event = "play_progress",
            contentId = "clip-1",
            screenId = "home",
            positionMs = 15_000,
            durationMs = 60_000,
            streamFormat = "hls",
        )

        val raw = ManifestRepository.defaultJson.encodeToString(TelemetryEvent.serializer(), event)
        val decoded = ManifestRepository.defaultJson.decodeFromString(JsonObject.serializer(), raw)

        assertEquals("play_progress", decoded.getValue("event").jsonPrimitive.content)
        assertEquals("demo-app", decoded.getValue("appId").jsonPrimitive.content)
        assertEquals("clip-1", decoded.getValue("contentId").jsonPrimitive.content)
        assertTrue(raw.contains("playbackPositionMs"))
        assertFalse(raw.contains("api_secret"))
        assertFalse(raw.contains("token"))
    }
}

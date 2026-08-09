package app.universalmedia.androidtv

import app.universalmedia.androidtv.data.ManifestRepository
import app.universalmedia.androidtv.model.StreamFormat
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManifestParsingTest {
    @Test
    fun parsesForwardCompatibleManifest() {
        val raw = """
            {
              "schemaVersion": "0.1",
              "futureTopLevel": true,
              "app": {
                "id": "demo",
                "title": "Demo",
                "version": "1.0.0",
                "defaultLocale": "uk-UA"
              },
              "theme": {
                "colors": {
                  "background": "#101418",
                  "surface": "#1B2229",
                  "text": "#F4F7FA",
                  "accent": "#2FBF71",
                  "focus": "#F2C94C"
                },
                "posterAspectRatio": "16:9"
              },
              "navigation": { "rootRoute": { "name": "home" } },
              "screens": [
                {
                  "id": "home",
                  "type": "home",
                  "title": "Home",
                  "blocks": [
                    { "id": "latest", "type": "rail", "contentIds": ["clip-1"] }
                  ]
                }
              ],
              "content": [
                {
                  "id": "clip-1",
                  "type": "clip",
                  "title": "Clip",
                  "playback": {
                    "url": "https://example.com/video.m3u8",
                    "streamFormat": "hls"
                  }
                }
              ],
              "capabilities": { "remoteFocus": true }
            }
        """.trimIndent()

        val manifest = ManifestRepository.defaultJson.decodeFromString(
            UniversalManifest.serializer(),
            raw,
        )

        assertEquals("demo", manifest.app.id)
        assertEquals("latest", manifest.screens.single().blocks.single().id)
        assertEquals(StreamFormat.Hls, manifest.content.single().playback?.streamFormat)
        assertTrue(manifest.capabilities.remoteFocus)
    }

    @Test
    fun parsesBundledShowcaseManifests() {
        val universal = parseAsset("universal-showcase.manifest.json")
        val riverCity = parseAsset("river-city-public-media.manifest.json")

        assertEquals("universal-showcase-all-features", universal.app.id)
        assertTrue(universal.screens.any { it.layoutPreset == "showcaseHub" })
        assertTrue(universal.screens.any { it.layoutPreset == "liveNowGuide" })
        assertTrue(universal.screens.any { it.layoutPreset == "appLauncher" })
        assertTrue(universal.screens.any { it.layoutPreset == "searchKeyboardResults" })
        assertTrue(universal.screens.any { it.layoutPreset == "bundleOffer" })
        assertTrue(universal.content.any { it.type == "cameraStream" })
        assertTrue(universal.content.any { it.playback?.streamFormat == StreamFormat.WebRtc })
        assertTrue(universal.capabilities.captions)
        assertTrue(universal.capabilities.drm)
        assertTrue(universal.capabilities.offlineCache)
        assertTrue(universal.capabilities.auth)
        assertTrue(universal.capabilities.iap)
        assertTrue(universal.capabilities.appShortcuts)
        assertTrue(universal.content.any { it.captions.isNotEmpty() })
        assertTrue(universal.content.any { it.drm?.scheme == "widevine" })
        assertTrue(universal.content.any { it.entitlement?.required == true })
        assertTrue(universal.content.any { it.appShortcut?.webUrl != null })

        assertEquals("river-city-public-media", riverCity.app.id)
        assertTrue(riverCity.content.isNotEmpty())
    }

    @Test
    fun resolvesManifestRelativeTelemetryEndpointAgainstManifestOrigin() {
        val endpoint = ManifestRepository.resolveManifestRelativeUrl(
            value = "/api/telemetry/events",
            manifestUrl = "https://apps.example.com/universal-media/android-tv/stable/manifest.json",
        )

        assertEquals("https://apps.example.com/api/telemetry/events", endpoint)
    }

    @Test
    fun parsesPortalGeneratedManifestSurfaceUsedByAndroidFallbacks() {
        val raw = """
            {
              "schemaVersion": "0.1",
              "app": {
                "id": "portal-demo",
                "title": "Portal Demo",
                "version": "1.0.0",
                "defaultLocale": "uk-UA"
              },
              "theme": {
                "colors": {
                  "background": "#101418",
                  "surface": "#1B2229",
                  "text": "#F4F7FA",
                  "accent": "#2FBF71",
                  "focus": "#F2C94C"
                }
              },
              "navigation": { "rootRoute": { "name": "home" } },
              "screens": [
                {
                  "id": "subscription",
                  "type": "subscription",
                  "title": "Subscribe",
                  "statusText": "Premium catalog",
                  "topTabs": [
                    {
                      "id": "home-tab",
                      "label": "Home",
                      "route": { "name": "screen", "params": { "screenId": "home" } }
                    }
                  ],
                  "blocks": [
                    {
                      "id": "offer",
                      "type": "bundleOffer",
                      "title": "Upgrade"
                    },
                    {
                      "id": "map",
                      "type": "embed",
                      "title": "Coverage map",
                      "embed": {
                        "url": "https://www.openstreetmap.org/export/embed.html",
                        "title": "Coverage map",
                        "sandboxPreset": "strict"
                      }
                    },
                    {
                      "id": "filters",
                      "type": "actions",
                      "title": "Filters",
                      "actionItems": [
                        {
                          "label": "Movies",
                          "selected": true,
                          "action": {
                            "type": "openCollection",
                            "route": { "name": "screen", "params": { "screenId": "movies" } }
                          }
                        }
                      ]
                    }
                  ]
                }
              ],
              "content": [],
              "analytics": {
                "enabled": true,
                "provider": "internal",
                "eventEndpoint": "/api/telemetry/events"
              },
              "subscription": {
                "enabled": true,
                "entitlementMode": "required",
                "paymentProvider": "iap",
                "plans": [
                  {
                    "id": "bundle-basic",
                    "name": "Bundle Basic",
                    "priceLabel": "EUR 5.99",
                    "billingPeriod": "monthly",
                    "trialDays": 7,
                    "features": ["Live", "Archive"]
                  }
                ]
              }
            }
        """.trimIndent()

        val manifest = ManifestRepository.defaultJson.decodeFromString(
            UniversalManifest.serializer(),
            raw,
        )
        val screen = manifest.screens.single()

        assertEquals("Premium catalog", screen.statusText)
        assertEquals("home-tab", screen.topTabs.single().jsonObject["id"]?.jsonPrimitive?.content)
        assertEquals("https://www.openstreetmap.org/export/embed.html", screen.blocks[1].embed?.url)
        assertEquals("Movies", screen.blocks[2].actionItems.single().label)
        assertEquals("bundle-basic", manifest.subscription?.plans?.single()?.id)
    }

    @Test
    fun parsesImmersiveHeroRailsManifestSurface() {
        val raw = """
            {
              "schemaVersion": "0.1",
              "app": {
                "id": "immersive-demo",
                "title": "Immersive Demo",
                "version": "1.0.0",
                "defaultLocale": "uk-UA"
              },
              "theme": {
                "colors": {
                  "background": "#101418",
                  "surface": "#1B2229",
                  "text": "#F4F7FA",
                  "accent": "#2FBF71",
                  "focus": "#F2C94C"
                }
              },
              "navigation": { "rootRoute": { "name": "home" } },
              "screens": [
                {
                  "id": "home",
                  "type": "home",
                  "title": "Home",
                  "layoutPreset": "immersiveHeroRails",
                  "heroContentId": "movie-1",
                  "blocks": [
                    {
                      "id": "hero",
                      "type": "hero",
                      "contentIds": ["movie-1"],
                      "presentation": {
                        "variant": "immersiveBackdrop",
                        "tileSize": "large",
                        "showMetadata": true
                      }
                    },
                    {
                      "id": "top-picks",
                      "type": "posterList",
                      "title": "Top picks for you",
                      "contentIds": ["movie-1"]
                    }
                  ]
                }
              ],
              "content": [
                {
                  "id": "movie-1",
                  "type": "movie",
                  "title": "Mysterious Circumstance",
                  "description": "A messenger investigates a mysterious death.",
                  "posterUrl": "https://example.com/poster.jpg",
                  "backgroundUrl": "https://example.com/backdrop.jpg",
                  "providerName": "Rakuten TV",
                  "rating": { "source": "IMDb", "value": "4.6" },
                  "moods": ["Compelling", "Suspenseful", "Mysterious"]
                }
              ]
            }
        """.trimIndent()

        val manifest = ManifestRepository.defaultJson.decodeFromString(
            UniversalManifest.serializer(),
            raw,
        )
        val hero = manifest.content.single()

        assertEquals("immersiveHeroRails", manifest.screens.single().layoutPreset)
        assertEquals("immersiveBackdrop", manifest.screens.single().blocks.first().presentation?.variant)
        assertEquals("Rakuten TV", hero.providerName)
        assertEquals("IMDb", hero.rating?.source)
        assertEquals("4.6", hero.rating?.value)
        assertEquals(listOf("Compelling", "Suspenseful", "Mysterious"), hero.moods)
    }

    @Test
    fun parsesGeneratedStableHostingManifestWhenProvided() {
        val path = System.getProperty("HOSTING_MANIFEST_UNDER_TEST")
            ?: return
        val manifest = parseFile(path)

        assertFalse(manifest.app.id.isBlank())
        assertFalse(manifest.app.version.isBlank())
        assertTrue(manifest.navigation.tabs.isNotEmpty())
        assertTrue(manifest.screens.isNotEmpty())
        assertTrue(manifest.content.isNotEmpty())
    }

    private fun parseAsset(fileName: String): UniversalManifest {
        return parseFile("src/main/assets/$fileName")
    }

    private fun parseFile(path: String): UniversalManifest {
        val raw = File(path).readText()
        return ManifestRepository.defaultJson.decodeFromString(
            UniversalManifest.serializer(),
            raw,
        )
    }
}

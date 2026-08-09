package app.universalmedia.androidtv.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class UniversalManifest(
    val schemaVersion: String,
    val app: ManifestApp,
    val theme: ManifestTheme,
    val navigation: ManifestNavigation,
    val screens: List<ManifestScreen> = emptyList(),
    val content: List<ManifestContentItem> = emptyList(),
    val playback: ManifestPlayback? = null,
    val analytics: ManifestAnalytics? = null,
    val subscription: ManifestSubscription? = null,
    val capabilities: ManifestCapabilities = ManifestCapabilities(),
    val platformOverrides: Map<String, JsonElement> = emptyMap(),
)

@Serializable
data class ManifestApp(
    val id: String,
    val title: String,
    val version: String,
    val defaultLocale: String,
    val logoUrl: String? = null,
    val splashUrl: String? = null,
)

@Serializable
data class ManifestTheme(
    val colors: ManifestColors,
    val posterAspectRatio: String = "16:9",
)

@Serializable
data class ManifestColors(
    val background: String,
    val surface: String,
    val text: String,
    val mutedText: String? = null,
    val accent: String,
    val focus: String,
)

@Serializable
data class ManifestNavigation(
    val rootRoute: ManifestRoute,
    val tabs: List<ManifestTab> = emptyList(),
)

@Serializable
data class ManifestRoute(
    val name: String,
    val params: Map<String, JsonElement> = emptyMap(),
)

@Serializable
data class ManifestTab(
    val id: String,
    val label: String,
    val route: ManifestRoute,
)

@Serializable
data class ManifestScreen(
    val id: String,
    val type: String,
    val title: String,
    val layoutPreset: String? = null,
    val backgroundUrl: String? = null,
    val heroContentId: String? = null,
    val topTabs: List<JsonElement> = emptyList(),
    val statusText: String? = null,
    val blocks: List<ManifestBlock> = emptyList(),
)

@Serializable
data class ManifestBlock(
    val id: String,
    val type: String,
    val title: String? = null,
    val contentIds: List<String> = emptyList(),
    val presentation: ManifestPresentation? = null,
    val embed: ManifestEmbed? = null,
    val actionItems: List<ManifestActionItem> = emptyList(),
    val action: ManifestAction? = null,
)

@Serializable
data class ManifestPresentation(
    val variant: String? = null,
    val tileSize: String? = null,
    val showTitle: Boolean? = null,
    val showMetadata: Boolean? = null,
    val itemLimit: Int? = null,
)

@Serializable
data class ManifestAction(
    val type: String,
    val route: ManifestRoute? = null,
    val url: String? = null,
)

@Serializable
data class ManifestActionItem(
    val label: String,
    val value: String? = null,
    val selected: Boolean = false,
    val action: ManifestAction? = null,
)

@Serializable
data class ManifestEmbed(
    val url: String,
    val title: String? = null,
    val sandboxPreset: String? = null,
    val allowFullScreen: Boolean? = null,
    val heightPx: Int? = null,
)

@Serializable
data class ManifestContentItem(
    val id: String,
    val type: String,
    val title: String,
    val description: String? = null,
    val durationSeconds: Int? = null,
    val posterUrl: String? = null,
    val backgroundUrl: String? = null,
    val providerName: String? = null,
    val rating: ContentRating? = null,
    val moods: List<String> = emptyList(),
    val playback: ContentPlayback? = null,
    val captions: List<CaptionTrack> = emptyList(),
    val drm: DrmConfig? = null,
    val entitlement: EntitlementConfig? = null,
    val appShortcut: AppShortcutConfig? = null,
    val tags: List<String> = emptyList(),
)

@Serializable
data class ContentRating(
    val source: String,
    val value: String,
)

@Serializable
data class ContentPlayback(
    val url: String,
    val streamFormat: StreamFormat,
    val isLive: Boolean = false,
)

@Serializable
data class CaptionTrack(
    val url: String,
    val language: String,
    val label: String? = null,
    val mimeType: String = "text/vtt",
)

@Serializable
data class DrmConfig(
    val scheme: String,
    val licenseUrl: String,
    val requestHeaders: Map<String, String> = emptyMap(),
)

@Serializable
data class EntitlementConfig(
    val required: Boolean = false,
    val authRequired: Boolean = false,
    val productId: String? = null,
    val reason: String? = null,
)

@Serializable
data class AppShortcutConfig(
    val packageName: String? = null,
    val deepLinkUrl: String? = null,
    val webUrl: String? = null,
)

@Serializable
enum class StreamFormat {
    @SerialName("hls")
    Hls,

    @SerialName("dash")
    Dash,

    @SerialName("mp4")
    Mp4,

    @SerialName("youtube")
    Youtube,

    @SerialName("webrtc")
    WebRtc,

    @SerialName("external")
    External,
}

@Serializable
data class ManifestPlayback(
    val resumePolicy: String? = null,
    val bookmarkIntervalSeconds: Int? = null,
)

@Serializable
data class ManifestAnalytics(
    val enabled: Boolean = false,
    val provider: String? = null,
    val eventEndpoint: String? = null,
)

@Serializable
data class ManifestSubscription(
    val enabled: Boolean = false,
    val entitlementMode: String = "none",
    val paymentProvider: String? = null,
    val restoreUrl: String? = null,
    val supportUrl: String? = null,
    val plans: List<ManifestSubscriptionPlan> = emptyList(),
)

@Serializable
data class ManifestSubscriptionPlan(
    val id: String,
    val name: String,
    val priceLabel: String? = null,
    val billingPeriod: String? = null,
    val trialDays: Int? = null,
    val features: List<String> = emptyList(),
)

@Serializable
data class ManifestCapabilities(
    val remoteFocus: Boolean = true,
    val search: Boolean = false,
    val deepLinking: Boolean = false,
    val captions: Boolean = false,
    val drm: Boolean = false,
    val livePlayback: Boolean = false,
    val offlineCache: Boolean = false,
    val auth: Boolean = false,
    val iap: Boolean = false,
    val appShortcuts: Boolean = false,
)

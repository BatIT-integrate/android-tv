package app.universalmedia.androidtv.data

import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.StreamFormat
import app.universalmedia.androidtv.model.UniversalManifest
import java.net.URI

data class ManifestValidationResult(
    val manifest: UniversalManifest,
    val contentHash: String,
    val source: ManifestSource,
    val warnings: List<String> = emptyList(),
)

enum class ManifestSource {
    Remote,
    LastKnownGood,
    Asset,
}

object ManifestPolicy {
    private val supportedSchemaVersions = setOf("0.1")
    private val directPlaybackSchemes = setOf("https", "http", "file", "content")
    private val externalSchemes = setOf("https", "http")
    private val youtubeHosts = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
    )

    fun validateManifest(manifest: UniversalManifest, source: ManifestSource): List<String> {
        val errors = mutableListOf<String>()

        if (manifest.schemaVersion !in supportedSchemaVersions) {
            errors += "Unsupported schemaVersion: ${manifest.schemaVersion}"
        }
        if (manifest.app.id.isBlank()) errors += "app.id is required"
        if (manifest.app.title.isBlank()) errors += "app.title is required"
        if (manifest.app.version.isBlank()) errors += "app.version is required"

        val contentIds = manifest.content.map { it.id }
        contentIds.filter { it.isBlank() }.forEach { _ -> errors += "content.id must not be blank" }
        contentIds.groupingBy { it }.eachCount()
            .filter { (id, count) -> id.isNotBlank() && count > 1 }
            .keys
            .forEach { id -> errors += "Duplicate content.id: $id" }

        manifest.content.forEach { item ->
            validateContentItem(item, source, errors)
        }

        manifest.analytics?.eventEndpoint?.let { endpoint ->
            if (manifest.analytics.enabled && !isAllowedTelemetryEndpoint(endpoint, source)) {
                errors += "Blocked telemetry endpoint: $endpoint"
            }
        }

        return errors
    }

    fun canOpenExternal(content: ManifestContentItem): Boolean {
        val playback = content.playback
        val candidateUrl = when {
            content.type == "appShortcut" -> content.appShortcut?.deepLinkUrl ?: content.appShortcut?.webUrl
            playback?.streamFormat == StreamFormat.Youtube -> playback.url
            playback?.streamFormat == StreamFormat.External -> playback.url
            else -> content.appShortcut?.deepLinkUrl ?: content.appShortcut?.webUrl
        }
        val uri = parseUri(candidateUrl) ?: return false
        return when (playback?.streamFormat) {
            StreamFormat.Youtube -> isYoutubeUrl(uri)
            StreamFormat.External, null -> uri.scheme?.lowercase() in externalSchemes
            else -> false
        }
    }

    fun isAllowedTelemetryEndpoint(endpoint: String, source: ManifestSource = ManifestSource.Remote): Boolean {
        val uri = parseUri(endpoint) ?: return false
        return isHttps(uri) || source != ManifestSource.Remote && isLocalHttp(uri)
    }

    private fun validateContentItem(
        item: ManifestContentItem,
        source: ManifestSource,
        errors: MutableList<String>,
    ) {
        val playback = item.playback
        if (playback != null) {
            val uri = parseUri(playback.url)
            if (uri == null) {
                errors += "Invalid playback URL for ${item.id}: ${playback.url}"
            } else {
                when (playback.streamFormat) {
                    StreamFormat.Mp4,
                    StreamFormat.Hls,
                    StreamFormat.Dash -> {
                        if (uri.scheme?.lowercase() !in directPlaybackSchemes) {
                            errors += "Blocked direct playback scheme for ${item.id}: ${uri.scheme}"
                        }
                        if (source == ManifestSource.Remote && uri.scheme?.lowercase() == "http" && !isLocalHttp(uri)) {
                            errors += "Remote direct playback must use HTTPS for ${item.id}: ${playback.url}"
                        }
                    }

                    StreamFormat.Youtube -> {
                        if (!isYoutubeUrl(uri)) {
                            errors += "YouTube item must use a YouTube URL for ${item.id}: ${playback.url}"
                        }
                    }

                    StreamFormat.External -> {
                        if (uri.scheme?.lowercase() !in externalSchemes) {
                            errors += "Blocked external playback scheme for ${item.id}: ${uri.scheme}"
                        }
                    }

                    StreamFormat.WebRtc -> Unit
                }
            }
        }

        item.captions.forEach { caption ->
            val uri = parseUri(caption.url)
            if (uri == null || uri.scheme?.lowercase() !in directPlaybackSchemes) {
                errors += "Blocked caption URL for ${item.id}: ${caption.url}"
            }
        }

        item.drm?.let { drm ->
            val uri = parseUri(drm.licenseUrl)
            if (uri == null || !isHttps(uri)) {
                errors += "DRM licenseUrl must be HTTPS for ${item.id}: ${drm.licenseUrl}"
            }
            if (drm.requestHeaders.keys.any { key -> key.contains("authorization", ignoreCase = true) }) {
                errors += "DRM requestHeaders must not contain Authorization for ${item.id}"
            }
        }

        item.appShortcut?.let { shortcut ->
            listOfNotNull(shortcut.deepLinkUrl, shortcut.webUrl).forEach { url ->
                val uri = parseUri(url)
                if (uri == null || uri.scheme?.lowercase() !in externalSchemes) {
                    errors += "Blocked appShortcut URL for ${item.id}: $url"
                }
            }
            shortcut.packageName?.let { packageName ->
                if (!packageName.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+"))) {
                    errors += "Invalid appShortcut packageName for ${item.id}: $packageName"
                }
            }
        }
    }

    private fun parseUri(value: String?): URI? =
        if (value.isNullOrBlank()) null else runCatching { URI(value) }.getOrNull()

    private fun isYoutubeUrl(uri: URI): Boolean {
        val host = uri.host?.lowercase() ?: return false
        return host in youtubeHosts || youtubeHosts.any { host.endsWith(".$it") }
    }

    private fun isHttps(uri: URI): Boolean = uri.scheme?.lowercase() == "https"

    private fun isLocalHttp(uri: URI): Boolean {
        if (uri.scheme?.lowercase() != "http") return false
        val host = uri.host?.lowercase() ?: return false
        return host == "localhost" || host == "127.0.0.1" || host.startsWith("10.") || host.startsWith("192.168.")
    }
}

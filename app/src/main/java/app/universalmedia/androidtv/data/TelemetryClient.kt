package app.universalmedia.androidtv.data

import app.universalmedia.androidtv.model.ManifestAnalytics
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

class TelemetryClient(
    private val json: Json = ManifestRepository.defaultJson,
) {
    suspend fun send(event: TelemetryEvent, analytics: ManifestAnalytics?) {
        val endpoint = analytics?.eventEndpoint
        if (analytics?.enabled != true || endpoint.isNullOrBlank()) return
        if (!ManifestPolicy.isAllowedTelemetryEndpoint(endpoint)) return

        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.encodeToString(TelemetryEvent.serializer(), event)
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 3_000
                    readTimeout = 3_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    connection.responseCode
                } finally {
                    connection.disconnect()
                }
            }
        }
    }
}

@Serializable
data class TelemetryEvent(
    val event: String,
    val appId: String,
    val appVersion: String,
    val schemaVersion: String,
    val contentId: String? = null,
    val screenId: String? = null,
    val playbackPositionMs: Long? = null,
    val playbackDurationMs: Long? = null,
    val streamFormat: String? = null,
    val createdAt: String = Instant.now().toString(),
    @EncodeDefault
    val properties: JsonObject = buildJsonObject {},
) {
    companion object {
        fun appEvent(manifest: UniversalManifest, event: String, screenId: String? = null): TelemetryEvent =
            TelemetryEvent(
                event = event,
                appId = manifest.app.id,
                appVersion = manifest.app.version,
                schemaVersion = manifest.schemaVersion,
                screenId = screenId,
            )

        fun contentEvent(
            manifest: UniversalManifest,
            event: String,
            contentId: String,
            screenId: String? = null,
            positionMs: Long? = null,
            durationMs: Long? = null,
            streamFormat: String? = null,
            errorMessage: String? = null,
        ): TelemetryEvent =
            TelemetryEvent(
                event = event,
                appId = manifest.app.id,
                appVersion = manifest.app.version,
                schemaVersion = manifest.schemaVersion,
                contentId = contentId,
                screenId = screenId,
                playbackPositionMs = positionMs,
                playbackDurationMs = durationMs,
                streamFormat = streamFormat,
                properties = buildJsonObject {
                    if (!errorMessage.isNullOrBlank()) put("errorMessage", errorMessage.take(180))
                },
            )
    }
}

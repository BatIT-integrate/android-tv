package app.universalmedia.androidtv.data

import android.content.Context
import app.universalmedia.androidtv.BuildConfig
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

class ManifestRepository(
    private val context: Context,
    private val manifestUrl: String = BuildConfig.MANIFEST_URL,
    private val assetManifestName: String = BuildConfig.ASSET_MANIFEST,
    private val json: Json = defaultJson,
) {
    suspend fun loadManifest(): UniversalManifest = withContext(Dispatchers.IO) {
        val rawManifest = if (manifestUrl.isNotBlank()) {
            fetchManifest(manifestUrl)
        } else {
            context.assets.open(assetManifestName).bufferedReader().use { it.readText() }
        }
        json.decodeFromString(UniversalManifest.serializer(), rawManifest)
    }

    private fun fetchManifest(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }

        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (status !in 200..299) error("Manifest endpoint returned HTTP $status")
            body
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        val defaultJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    }
}

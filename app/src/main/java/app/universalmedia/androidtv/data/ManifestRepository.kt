package app.universalmedia.androidtv.data

import android.content.Context
import app.universalmedia.androidtv.BuildConfig
import app.universalmedia.androidtv.model.ManifestAnalytics
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class ManifestRepository(
    private val context: Context,
    private val manifestUrl: String = BuildConfig.MANIFEST_URL,
    private val assetManifestName: String = BuildConfig.ASSET_MANIFEST,
    private val json: Json = defaultJson,
) {
    private val prefs = context.getSharedPreferences("manifest_repository", Context.MODE_PRIVATE)

    suspend fun loadManifest(): UniversalManifest = loadManifestWithValidation().manifest

    suspend fun loadManifestWithValidation(): ManifestValidationResult = withContext(Dispatchers.IO) {
        if (manifestUrl.isNotBlank()) {
            loadRemoteManifest()
        } else {
            loadAssetManifest()
        }
    }

    private fun loadRemoteManifest(): ManifestValidationResult {
        val remoteFailure = runCatching {
            val rawManifest = fetchManifest(manifestUrl)
            decodeAndValidate(rawManifest, ManifestSource.Remote)
                .also { saveLastKnownGood(rawManifest, it.contentHash) }
        }

        return remoteFailure.getOrElse { remoteError ->
            loadLastKnownGood()
                ?: runCatching { loadAssetManifest(remoteError.message) }
                    .getOrElse { assetError ->
                        error(
                            "Manifest load failed. remote=${remoteError.message}; " +
                                "lastKnownGood=missing; asset=${assetError.message}",
                        )
                    }
        }
    }

    private fun loadAssetManifest(remoteWarning: String? = null): ManifestValidationResult {
        val rawManifest = context.assets.open(assetManifestName).bufferedReader().use { it.readText() }
        val result = decodeAndValidate(rawManifest, ManifestSource.Asset)
        return if (remoteWarning.isNullOrBlank()) {
            result
        } else {
            result.copy(warnings = result.warnings + "Remote manifest fallback used: $remoteWarning")
        }
    }

    private fun loadLastKnownGood(): ManifestValidationResult? {
        val rawManifest = prefs.getString(KEY_LAST_KNOWN_GOOD, null) ?: return null
        return runCatching { decodeAndValidate(rawManifest, ManifestSource.LastKnownGood) }.getOrNull()
    }

    private fun decodeAndValidate(rawManifest: String, source: ManifestSource): ManifestValidationResult {
        val manifest = json.decodeFromString(UniversalManifest.serializer(), rawManifest)
            .withManifestRelativeUrls(manifestUrl)
        val errors = ManifestPolicy.validateManifest(manifest, source)
        if (errors.isNotEmpty()) {
            error("Manifest validation failed: ${errors.joinToString("; ")}")
        }
        return ManifestValidationResult(
            manifest = manifest,
            contentHash = sha256(rawManifest),
            source = source,
        )
    }

    private fun saveLastKnownGood(rawManifest: String, contentHash: String) {
        prefs.edit()
            .putString(KEY_LAST_KNOWN_GOOD, rawManifest)
            .putString(KEY_LAST_KNOWN_GOOD_HASH, contentHash)
            .apply()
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
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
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

        fun resolveManifestRelativeUrl(value: String?, manifestUrl: String): String? {
            if (value.isNullOrBlank() || manifestUrl.isBlank()) return value
            return runCatching {
                URL(URL(manifestUrl), value).toString()
            }.getOrElse { value }
        }

        private const val KEY_LAST_KNOWN_GOOD = "last_known_good_manifest"
        private const val KEY_LAST_KNOWN_GOOD_HASH = "last_known_good_manifest_hash"
    }
}

private fun sha256(value: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

private fun UniversalManifest.withManifestRelativeUrls(manifestUrl: String): UniversalManifest {
    if (manifestUrl.isBlank()) return this
    return copy(
        analytics = analytics?.withManifestRelativeUrls(manifestUrl),
    )
}

private fun ManifestAnalytics.withManifestRelativeUrls(manifestUrl: String): ManifestAnalytics =
    copy(eventEndpoint = ManifestRepository.resolveManifestRelativeUrl(eventEndpoint, manifestUrl))

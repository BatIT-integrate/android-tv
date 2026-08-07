package app.universalmedia.androidtv.data

import android.content.Context
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.StreamFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class CachedMedia(
    val contentId: String,
    val fileUri: String,
    val sizeBytes: Long,
)

data class OfflineCacheSummary(
    val itemCount: Int,
    val sizeBytes: Long,
    val quotaBytes: Long,
)

class OfflineCacheStore(private val context: Context) {
    private val quotaBytes = 750L * 1024L * 1024L

    private val cacheRoot: File
        get() = File(context.filesDir, "media-cache").apply { mkdirs() }

    fun isCacheable(content: ManifestContentItem): Boolean {
        val playback = content.playback ?: return false
        return !playback.isLive && playback.streamFormat in setOf(StreamFormat.Mp4, StreamFormat.Hls, StreamFormat.Dash)
    }

    fun cachedMedia(contentId: String): CachedMedia? {
        val file = cacheFile(contentId)
        return if (file.exists() && file.length() > 0L) {
            CachedMedia(contentId = contentId, fileUri = android.net.Uri.fromFile(file).toString(), sizeBytes = file.length())
        } else {
            null
        }
    }

    suspend fun cache(content: ManifestContentItem): CachedMedia = withContext(Dispatchers.IO) {
        val playback = content.playback ?: error("No playback URL")
        if (!isCacheable(content)) error("This format is not cacheable")
        val target = cacheFile(content.id)
        val partial = File(target.parentFile, "${target.name}.partial")

        val connection = (URL(playback.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 30_000
            setRequestProperty("Accept", "*/*")
        }

        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Cache download returned HTTP $status")
            val contentLength = connection.contentLengthLong.coerceAtLeast(0L)
            if (contentLength > 0L && summary().sizeBytes + contentLength > quotaBytes) {
                error("Offline cache quota exceeded")
            }
            connection.inputStream.use { input ->
                partial.outputStream().use { output -> input.copyTo(output) }
            }
            if (summary().sizeBytes + partial.length() > quotaBytes) {
                error("Offline cache quota exceeded")
            }
            if (target.exists()) target.delete()
            check(partial.renameTo(target)) { "Unable to move cached media into place" }
            CachedMedia(contentId = content.id, fileUri = android.net.Uri.fromFile(target).toString(), sizeBytes = target.length())
        } finally {
            connection.disconnect()
            if (partial.exists()) partial.delete()
        }
    }

    fun delete(contentId: String): Boolean = cacheFile(contentId).delete()

    fun deleteAll(): Int {
        val files = cacheRoot.listFiles()?.filter { it.isFile } ?: return 0
        return files.count { it.delete() }
    }

    fun summary(): OfflineCacheSummary {
        val files = cacheRoot.listFiles()?.filter { it.isFile && it.extension == "media" }.orEmpty()
        return OfflineCacheSummary(
            itemCount = files.size,
            sizeBytes = files.sumOf { it.length() },
            quotaBytes = quotaBytes,
        )
    }

    private fun cacheFile(contentId: String): File =
        File(cacheRoot, "${contentId.replace(Regex("[^A-Za-z0-9._-]"), "_")}.media")
}

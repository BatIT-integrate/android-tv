package app.universalmedia.androidtv.data

import java.net.URLDecoder
import java.net.URI
import java.nio.charset.StandardCharsets

data class AppDeepLink(
    val contentId: String,
    val autoPlay: Boolean,
)

object AppDeepLinkParser {
    fun parse(rawUri: String?, allowedHttpsHost: String? = null): AppDeepLink? {
        if (rawUri.isNullOrBlank()) return null
        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return null

        if (uri.scheme == "https") return parseHttps(uri, allowedHttpsHost)
        if (uri.scheme != "universalmedia") return null

        val action = uri.host.orEmpty()
        val query = parseQuery(uri.rawQuery.orEmpty())
        val contentId = query["contentId"]?.takeIf { it.isNotBlank() } ?: return null

        return when (action) {
            "open" -> AppDeepLink(contentId = contentId, autoPlay = false)
            "play" -> AppDeepLink(contentId = contentId, autoPlay = true)
            else -> null
        }
    }

    private fun parseHttps(uri: URI, allowedHttpsHost: String?): AppDeepLink? {
        if (!allowedHttpsHost.isNullOrBlank() && uri.host != allowedHttpsHost) return null
        val segments = uri.path.orEmpty().trim('/').split("/").filter { it.isNotBlank() }
        if (segments.size < 2) return null
        val action = segments[0]
        val contentId = decode(segments[1]).takeIf { it.isNotBlank() } ?: return null
        return when (action) {
            "watch" -> AppDeepLink(contentId = contentId, autoPlay = false)
            "play" -> AppDeepLink(contentId = contentId, autoPlay = true)
            else -> null
        }
    }

    private fun parseQuery(rawQuery: String): Map<String, String> =
        rawQuery
            .split("&")
            .filter { it.contains("=") }
            .associate { part ->
                val key = part.substringBefore("=")
                val value = decode(part.substringAfter("="))
                key to value
            }

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}

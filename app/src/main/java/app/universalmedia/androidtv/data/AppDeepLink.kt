package app.universalmedia.androidtv.data

import java.net.URI

data class AppDeepLink(
    val contentId: String,
    val autoPlay: Boolean,
)

object AppDeepLinkParser {
    fun parse(rawUri: String?): AppDeepLink? {
        if (rawUri.isNullOrBlank()) return null
        val uri = runCatching { URI(rawUri) }.getOrNull() ?: return null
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

    private fun parseQuery(rawQuery: String): Map<String, String> =
        rawQuery
            .split("&")
            .filter { it.contains("=") }
            .associate { part ->
                val key = part.substringBefore("=")
                val value = part.substringAfter("=")
                key to value
            }
}

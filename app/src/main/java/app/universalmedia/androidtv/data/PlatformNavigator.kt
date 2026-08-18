package app.universalmedia.androidtv.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.StreamFormat

class PlatformNavigator(private val context: Context) {
    fun openExternal(content: ManifestContentItem): Boolean {
        if (!ManifestPolicy.canOpenExternal(content)) return false

        val playback = content.playback
        val url = when {
            content.type == "appShortcut" -> content.appShortcut?.deepLinkUrl ?: content.appShortcut?.webUrl
            playback?.streamFormat == StreamFormat.Youtube -> playback.url
            playback?.streamFormat == StreamFormat.External -> playback.url
            else -> content.appShortcut?.deepLinkUrl ?: content.appShortcut?.webUrl
        } ?: return false

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            content.appShortcut?.packageName?.let { setPackage(it) }
        }

        return runCatching {
            context.startActivity(intent)
            true
        }.recoverCatching {
            if (intent.`package` == null) throw it
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            true
        }.getOrElse { error ->
            if (error is ActivityNotFoundException) false else false
        }
    }
}

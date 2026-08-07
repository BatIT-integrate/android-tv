package app.universalmedia.androidtv.player

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.StreamFormat
import kotlinx.coroutines.delay

@Composable
fun MediaPlayerScreen(
    content: ManifestContentItem,
    initialPositionMs: Long,
    cachedPlaybackUrl: String?,
    onProgress: (positionMs: Long, durationMs: Long, streamFormat: String) -> Unit,
    onComplete: (durationMs: Long, streamFormat: String) -> Unit,
    onError: (message: String, streamFormat: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playback = content.playback
    if (
        playback == null ||
        playback.streamFormat == StreamFormat.Youtube ||
        playback.streamFormat == StreamFormat.External ||
        playback.streamFormat == StreamFormat.WebRtc
    ) {
        ExternalPlaybackMessage(content = content, modifier = modifier)
        return
    }

    VideoPlayer(
        content = content,
        url = cachedPlaybackUrl ?: playback.url,
        streamFormat = playback.streamFormat.name.lowercase(),
        initialPositionMs = initialPositionMs,
        onProgress = onProgress,
        onComplete = onComplete,
        onError = onError,
        modifier = modifier,
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayer(
    content: ManifestContentItem,
    url: String,
    streamFormat: String,
    initialPositionMs: Long,
    onProgress: (positionMs: Long, durationMs: Long, streamFormat: String) -> Unit,
    onComplete: (durationMs: Long, streamFormat: String) -> Unit,
    onError: (message: String, streamFormat: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(content.toMediaItem(url))
            prepare()
            if (initialPositionMs > 0L) seekTo(initialPositionMs)
            playWhenReady = true
        }
    }

    DisposableEffect(player, content.id) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    onComplete(player.duration.coerceAtLeast(0L), streamFormat)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                onError(error.message ?: "Playback error", streamFormat)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, content.id) {
        while (true) {
            delay(15_000)
            if (player.isPlaying) {
                onProgress(
                    player.currentPosition.coerceAtLeast(0L),
                    player.duration.coerceAtLeast(0L),
                    streamFormat,
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onProgress(
                player.currentPosition.coerceAtLeast(0L),
                player.duration.coerceAtLeast(0L),
                streamFormat,
            )
            player.release()
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = {
            PlayerView(it).apply {
                this.player = player
                useController = true
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
    )
}

private fun ManifestContentItem.toMediaItem(url: String): MediaItem {
    val builder = MediaItem.Builder()
        .setUri(url)
        .setMediaId(id)

    if (captions.isNotEmpty()) {
        builder.setSubtitleConfigurations(
            captions.map { caption ->
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(caption.url))
                    .setMimeType(caption.mimeType.toMedia3MimeType())
                    .setLanguage(caption.language)
                    .setLabel(caption.label ?: caption.language)
                    .build()
            },
        )
    }

    drm?.toUuid()?.let { uuid ->
        builder.setDrmConfiguration(
            MediaItem.DrmConfiguration.Builder(uuid)
                .setLicenseUri(drm.licenseUrl)
                .setLicenseRequestHeaders(drm.requestHeaders)
                .build(),
        )
    }

    return builder.build()
}

private fun String.toMedia3MimeType(): String =
    when (lowercase()) {
        "text/vtt", "vtt", "webvtt" -> MimeTypes.TEXT_VTT
        "application/ttml+xml", "ttml" -> MimeTypes.APPLICATION_TTML
        "application/x-subrip", "srt" -> MimeTypes.APPLICATION_SUBRIP
        else -> this
    }

private fun app.universalmedia.androidtv.model.DrmConfig.toUuid() =
    when (scheme.lowercase()) {
        "widevine", "com.widevine.alpha" -> C.WIDEVINE_UUID
        "playready", "com.microsoft.playready" -> C.PLAYREADY_UUID
        "clearkey", "org.w3.clearkey" -> C.CLEARKEY_UUID
        else -> null
    }

@Composable
private fun ExternalPlaybackMessage(
    content: ManifestContentItem,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${content.title}\n\nЦей формат відкривається зовнішнім player-ом або платформним SDK.",
            color = Color.White,
            fontSize = 24.sp,
        )
    }
}

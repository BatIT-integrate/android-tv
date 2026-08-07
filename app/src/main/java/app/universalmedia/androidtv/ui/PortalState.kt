package app.universalmedia.androidtv.ui

import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.ManifestScreen
import app.universalmedia.androidtv.model.UniversalManifest

sealed interface PortalUiState {
    data object Loading : PortalUiState
    data class Ready(
        val manifest: UniversalManifest,
        val currentScreen: ManifestScreen,
        val selectedContent: ManifestContentItem? = null,
        val isPlayerOpen: Boolean = false,
        val errorMessage: String? = null,
        val searchQuery: String = "",
        val signedIn: Boolean = false,
        val cachedContentIds: Set<String> = emptySet(),
        val cacheInProgressContentIds: Set<String> = emptySet(),
        val offlineCacheSizeBytes: Long = 0L,
        val offlineCacheQuotaBytes: Long = 0L,
    ) : PortalUiState

    data class Error(val message: String) : PortalUiState
}

sealed interface PortalAction {
    data class OpenScreen(val screenId: String) : PortalAction
    data class OpenDetails(val contentId: String) : PortalAction
    data class Play(val contentId: String) : PortalAction
    data class CacheContent(val contentId: String) : PortalAction
    data class DeleteCachedContent(val contentId: String) : PortalAction
    data class UnlockContent(val contentId: String) : PortalAction
    data class OpenExternal(val contentId: String) : PortalAction
    data class OpenDeepLink(val contentId: String, val autoPlay: Boolean) : PortalAction
    data class SearchAppend(val value: String) : PortalAction
    data class PlaybackProgress(
        val contentId: String,
        val positionMs: Long,
        val durationMs: Long,
        val streamFormat: String,
    ) : PortalAction

    data class PlaybackComplete(val contentId: String, val durationMs: Long, val streamFormat: String) : PortalAction
    data class PlaybackError(val contentId: String, val message: String, val streamFormat: String) : PortalAction
    data object SearchBackspace : PortalAction
    data object SearchClear : PortalAction
    data object SignInDemo : PortalAction
    data object SignOut : PortalAction
    data object DeleteAllCachedContent : PortalAction
    data object ClosePlayer : PortalAction
    data object Back : PortalAction
}

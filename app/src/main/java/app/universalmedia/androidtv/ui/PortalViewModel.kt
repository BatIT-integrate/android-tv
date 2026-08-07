package app.universalmedia.androidtv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.universalmedia.androidtv.data.EntitlementStore
import app.universalmedia.androidtv.data.ManifestRepository
import app.universalmedia.androidtv.data.OfflineCacheStore
import app.universalmedia.androidtv.data.PlatformNavigator
import app.universalmedia.androidtv.data.ResumeStore
import app.universalmedia.androidtv.data.TelemetryClient
import app.universalmedia.androidtv.data.TelemetryEvent
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.ManifestScreen
import app.universalmedia.androidtv.model.StreamFormat
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PortalViewModel(
    private val repository: ManifestRepository,
    private val telemetryClient: TelemetryClient,
    private val resumeStore: ResumeStore,
    private val offlineCacheStore: OfflineCacheStore,
    private val entitlementStore: EntitlementStore,
    private val platformNavigator: PlatformNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow<PortalUiState>(PortalUiState.Loading)
    val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()
    private var pendingDeepLink: PortalAction.OpenDeepLink? = null

    init {
        reload()
    }

    fun reload() {
        _uiState.value = PortalUiState.Loading
        viewModelScope.launch {
            runCatching { repository.loadManifest() }
                .onSuccess { manifest ->
                    sendTelemetry(TelemetryEvent.appEvent(manifest, event = "app_start"), manifest)
                    _uiState.value = PortalUiState.Ready(
                        manifest = manifest,
                        currentScreen = manifest.homeScreen(),
                        signedIn = entitlementStore.isSignedIn(),
                        cachedContentIds = manifest.cachedContentIds(),
                        offlineCacheSizeBytes = offlineCacheStore.summary().sizeBytes,
                        offlineCacheQuotaBytes = offlineCacheStore.summary().quotaBytes,
                    )
                    sendTelemetry(
                        TelemetryEvent.appEvent(manifest, event = "screen_view", screenId = manifest.homeScreen().id),
                        manifest,
                    )
                    pendingDeepLink?.let {
                        pendingDeepLink = null
                        onAction(it)
                    }
                }
                .onFailure { error ->
                    _uiState.value = PortalUiState.Error(error.message ?: "Manifest load failed")
                }
        }
    }

    fun onAction(action: PortalAction) {
        val ready = _uiState.value as? PortalUiState.Ready ?: return
        _uiState.value = when (action) {
            is PortalAction.OpenScreen -> {
                val screen = ready.manifest.findScreen(action.screenId) ?: ready.currentScreen
                sendTelemetry(TelemetryEvent.appEvent(ready.manifest, event = "screen_view", screenId = screen.id))
                ready.copy(currentScreen = screen, selectedContent = null, isPlayerOpen = false, errorMessage = null)
            }

            is PortalAction.OpenDetails -> ready.copy(
                selectedContent = ready.manifest.findContent(action.contentId),
                isPlayerOpen = false,
                errorMessage = null,
            ).also {
                sendTelemetry(
                    TelemetryEvent.contentEvent(
                        manifest = ready.manifest,
                        event = "select_item",
                        contentId = action.contentId,
                        screenId = ready.currentScreen.id,
                    ),
                )
            }

            is PortalAction.Play -> playContent(ready, action.contentId)

            is PortalAction.OpenDeepLink -> {
                val content = ready.manifest.findContent(action.contentId)
                if (content == null) {
                    ready.copy(errorMessage = "Deep link content не знайдено: ${action.contentId}")
                } else if (action.autoPlay && content.playback != null) {
                    playContent(ready, action.contentId)
                } else {
                    ready.copy(selectedContent = content, isPlayerOpen = false, errorMessage = null)
                }
            }

            is PortalAction.CacheContent -> {
                val content = ready.manifest.findContent(action.contentId)
                if (content == null || !offlineCacheStore.isCacheable(content)) {
                    ready.copy(errorMessage = "Цей формат не підтримує offline cache.")
                } else {
                    cacheContent(ready, content)
                    ready.copy(
                        cacheInProgressContentIds = ready.cacheInProgressContentIds + content.id,
                        errorMessage = null,
                    )
                }
            }

            is PortalAction.DeleteCachedContent -> {
                offlineCacheStore.delete(action.contentId)
                ready.copy(
                    cachedContentIds = ready.cachedContentIds - action.contentId,
                    cacheInProgressContentIds = ready.cacheInProgressContentIds - action.contentId,
                    offlineCacheSizeBytes = offlineCacheStore.summary().sizeBytes,
                    offlineCacheQuotaBytes = offlineCacheStore.summary().quotaBytes,
                    errorMessage = null,
                )
            }

            is PortalAction.UnlockContent -> {
                val content = ready.manifest.findContent(action.contentId)
                val productId = content?.entitlement?.productId
                entitlementStore.setSignedIn(true)
                if (productId != null) entitlementStore.unlockProduct(productId)
                ready.copy(
                    selectedContent = content,
                    signedIn = entitlementStore.isSignedIn(),
                    errorMessage = "Доступ відкрито для цього тестового runtime.",
                )
            }

            is PortalAction.OpenExternal -> {
                val content = ready.manifest.findContent(action.contentId)
                val opened = content?.let { platformNavigator.openExternal(it) } ?: false
                ready.copy(
                    selectedContent = content,
                    errorMessage = if (opened) null else "Не вдалося відкрити зовнішній app/link.",
                )
            }

            is PortalAction.SearchAppend -> ready.copy(
                searchQuery = (ready.searchQuery + action.value).take(48),
                errorMessage = null,
            )

            is PortalAction.PlaybackProgress -> {
                resumeStore.savePositionMs(ready.manifest.app.id, action.contentId, action.positionMs)
                sendTelemetry(
                    TelemetryEvent.contentEvent(
                        manifest = ready.manifest,
                        event = "play_progress",
                        contentId = action.contentId,
                        screenId = ready.currentScreen.id,
                        positionMs = action.positionMs,
                        durationMs = action.durationMs,
                        streamFormat = action.streamFormat,
                    ),
                )
                ready
            }

            is PortalAction.PlaybackComplete -> {
                resumeStore.clear(ready.manifest.app.id, action.contentId)
                sendTelemetry(
                    TelemetryEvent.contentEvent(
                        manifest = ready.manifest,
                        event = "play_complete",
                        contentId = action.contentId,
                        screenId = ready.currentScreen.id,
                        durationMs = action.durationMs,
                        streamFormat = action.streamFormat,
                    ),
                )
                ready
            }

            is PortalAction.PlaybackError -> {
                sendTelemetry(
                    TelemetryEvent.contentEvent(
                        manifest = ready.manifest,
                        event = "error",
                        contentId = action.contentId,
                        screenId = ready.currentScreen.id,
                        streamFormat = action.streamFormat,
                        errorMessage = action.message,
                    ),
                )
                ready.copy(errorMessage = action.message)
            }

            PortalAction.SearchBackspace -> ready.copy(
                searchQuery = ready.searchQuery.dropLast(1),
                errorMessage = null,
            )

            PortalAction.SearchClear -> ready.copy(searchQuery = "", errorMessage = null)
            PortalAction.SignInDemo -> {
                entitlementStore.setSignedIn(true)
                ready.copy(signedIn = true, errorMessage = "Demo auth увімкнено.")
            }

            PortalAction.SignOut -> {
                entitlementStore.setSignedIn(false)
                ready.copy(signedIn = false, errorMessage = "Demo auth вимкнено.")
            }

            PortalAction.DeleteAllCachedContent -> {
                offlineCacheStore.deleteAll()
                ready.copy(
                    cachedContentIds = emptySet(),
                    cacheInProgressContentIds = emptySet(),
                    offlineCacheSizeBytes = offlineCacheStore.summary().sizeBytes,
                    offlineCacheQuotaBytes = offlineCacheStore.summary().quotaBytes,
                    errorMessage = "Offline cache очищено.",
                )
            }

            PortalAction.ClosePlayer -> ready.copy(isPlayerOpen = false)
            PortalAction.Back -> when {
                ready.isPlayerOpen -> ready.copy(isPlayerOpen = false)
                ready.selectedContent != null -> ready.copy(selectedContent = null, errorMessage = null)
                else -> ready
            }
        }
    }

    fun resumePositionMs(appId: String, contentId: String): Long =
        resumeStore.getPositionMs(appId, contentId)

    fun cachedPlaybackUrl(contentId: String): String? =
        offlineCacheStore.cachedMedia(contentId)?.fileUri

    fun openDeepLink(contentId: String, autoPlay: Boolean) {
        val action = PortalAction.OpenDeepLink(contentId, autoPlay)
        if (_uiState.value is PortalUiState.Ready) {
            onAction(action)
        } else {
            pendingDeepLink = action
        }
    }

    private fun sendTelemetry(event: TelemetryEvent, manifest: UniversalManifest? = null) {
        val readyManifest = manifest ?: (_uiState.value as? PortalUiState.Ready)?.manifest
        val analytics = readyManifest?.analytics
        viewModelScope.launch {
            telemetryClient.send(event, analytics)
        }
    }

    private fun cacheContent(ready: PortalUiState.Ready, content: ManifestContentItem) {
        viewModelScope.launch {
            runCatching { offlineCacheStore.cache(content) }
                .onSuccess {
                    val current = _uiState.value as? PortalUiState.Ready ?: return@onSuccess
                    _uiState.value = current.copy(
                        cachedContentIds = current.cachedContentIds + content.id,
                        cacheInProgressContentIds = current.cacheInProgressContentIds - content.id,
                        offlineCacheSizeBytes = offlineCacheStore.summary().sizeBytes,
                        offlineCacheQuotaBytes = offlineCacheStore.summary().quotaBytes,
                        errorMessage = "Offline cache готовий: ${content.title}",
                    )
                }
                .onFailure { error ->
                    val current = _uiState.value as? PortalUiState.Ready ?: return@onFailure
                    _uiState.value = current.copy(
                        cacheInProgressContentIds = current.cacheInProgressContentIds - content.id,
                        errorMessage = error.message ?: "Offline cache failed",
                    )
                }
        }
    }

    private fun playContent(ready: PortalUiState.Ready, contentId: String): PortalUiState.Ready {
        val content = ready.manifest.findContent(contentId)
        if (content?.playback == null) {
            return ready.copy(selectedContent = content, errorMessage = "Для цього медіа немає playback URL.")
        }
        if (!entitlementStore.canAccess(content)) {
            return ready.copy(
                selectedContent = content,
                isPlayerOpen = false,
                signedIn = entitlementStore.isSignedIn(),
                errorMessage = entitlementStore.denialReason(content),
            )
        }
        if (content.shouldOpenExternally()) {
            val opened = platformNavigator.openExternal(content)
            return if (opened) {
                sendTelemetry(
                    TelemetryEvent.contentEvent(
                        manifest = ready.manifest,
                        event = "external_open",
                        contentId = contentId,
                        screenId = ready.currentScreen.id,
                        streamFormat = content.playback.streamFormat.name.lowercase(),
                    ),
                )
                ready.copy(selectedContent = content, isPlayerOpen = false, errorMessage = null)
            } else {
                ready.copy(
                    selectedContent = content,
                    isPlayerOpen = false,
                    errorMessage = "На пристрої немає handler для цього зовнішнього формату.",
                )
            }
        }
        if (content.playback.streamFormat == StreamFormat.WebRtc) {
            return ready.copy(
                selectedContent = content,
                isPlayerOpen = false,
                errorMessage = "WebRTC потребує окремого platform adapter.",
            )
        }

        sendTelemetry(
            TelemetryEvent.contentEvent(
                manifest = ready.manifest,
                event = "play_start",
                contentId = contentId,
                screenId = ready.currentScreen.id,
                streamFormat = content.playback.streamFormat.name.lowercase(),
            ),
        )
        return ready.copy(selectedContent = content, isPlayerOpen = true, errorMessage = null)
    }

    private fun UniversalManifest.cachedContentIds(): Set<String> =
        content.mapNotNull { item -> offlineCacheStore.cachedMedia(item.id)?.contentId }.toSet()
}

private fun UniversalManifest.homeScreen(): ManifestScreen =
    screens.firstOrNull { it.type == "home" }
        ?: screens.firstOrNull()
        ?: ManifestScreen(id = "empty", type = "home", title = app.title)

private fun UniversalManifest.findContent(contentId: String): ManifestContentItem? =
    content.firstOrNull { it.id == contentId }

private fun UniversalManifest.findScreen(screenId: String): ManifestScreen? =
    screens.firstOrNull { it.id == screenId }

private fun ManifestContentItem.shouldOpenExternally(): Boolean {
    if (type == "appShortcut") return true
    val format = playback?.streamFormat ?: return false
    return format == StreamFormat.Youtube || format == StreamFormat.External
}

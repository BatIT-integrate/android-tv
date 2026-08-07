package app.universalmedia.androidtv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.universalmedia.androidtv.data.ManifestRepository
import app.universalmedia.androidtv.data.ResumeStore
import app.universalmedia.androidtv.data.TelemetryClient
import app.universalmedia.androidtv.data.TelemetryEvent
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.ManifestScreen
import app.universalmedia.androidtv.model.UniversalManifest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PortalViewModel(
    private val repository: ManifestRepository,
    private val telemetryClient: TelemetryClient,
    private val resumeStore: ResumeStore,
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

            is PortalAction.Play -> {
                val content = ready.manifest.findContent(action.contentId)
                if (content?.playback == null) {
                    ready.copy(selectedContent = content, errorMessage = "Для цього медіа немає playback URL.")
                } else {
                    sendTelemetry(
                        TelemetryEvent.contentEvent(
                            manifest = ready.manifest,
                            event = "play_start",
                            contentId = action.contentId,
                            screenId = ready.currentScreen.id,
                            streamFormat = content.playback.streamFormat.name.lowercase(),
                        ),
                    )
                    ready.copy(selectedContent = content, isPlayerOpen = true, errorMessage = null)
                }
            }

            is PortalAction.OpenDeepLink -> {
                val content = ready.manifest.findContent(action.contentId)
                if (content == null) {
                    ready.copy(errorMessage = "Deep link content не знайдено: ${action.contentId}")
                } else if (action.autoPlay && content.playback != null) {
                    sendTelemetry(
                        TelemetryEvent.contentEvent(
                            manifest = ready.manifest,
                            event = "select_item",
                            contentId = action.contentId,
                            screenId = ready.currentScreen.id,
                        ),
                    )
                    ready.copy(selectedContent = content, isPlayerOpen = true, errorMessage = null)
                } else {
                    ready.copy(selectedContent = content, isPlayerOpen = false, errorMessage = null)
                }
            }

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
}

private fun UniversalManifest.homeScreen(): ManifestScreen =
    screens.firstOrNull { it.type == "home" }
        ?: screens.firstOrNull()
        ?: ManifestScreen(id = "empty", type = "home", title = app.title)

private fun UniversalManifest.findContent(contentId: String): ManifestContentItem? =
    content.firstOrNull { it.id == contentId }

private fun UniversalManifest.findScreen(screenId: String): ManifestScreen? =
    screens.firstOrNull { it.id == screenId }

package app.universalmedia.androidtv

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import app.universalmedia.androidtv.data.AppDeepLinkParser
import app.universalmedia.androidtv.data.EntitlementStore
import app.universalmedia.androidtv.data.ManifestRepository
import app.universalmedia.androidtv.data.OfflineCacheStore
import app.universalmedia.androidtv.data.PlatformNavigator
import app.universalmedia.androidtv.data.ResumeStore
import app.universalmedia.androidtv.data.TelemetryClient
import app.universalmedia.androidtv.ui.PortalAction
import app.universalmedia.androidtv.ui.PortalScreen
import app.universalmedia.androidtv.ui.PortalViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PortalViewModel by viewModels {
        PortalViewModelFactory(
            ManifestRepository(applicationContext),
            TelemetryClient(),
            ResumeStore(applicationContext),
            OfflineCacheStore(applicationContext),
            EntitlementStore(applicationContext),
            PlatformNavigator(applicationContext),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    viewModel.onAction(PortalAction.Back)
                }
            },
        )
        setContent {
            val state by viewModel.uiState.collectAsState()
            PortalScreen(
                state = state,
                onAction = viewModel::onAction,
                getResumePositionMs = viewModel::resumePositionMs,
                getCachedPlaybackUrl = viewModel::cachedPlaybackUrl,
            )
        }
        handleDeepLink(intent?.dataString)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent.dataString)
    }

    private fun handleDeepLink(rawUri: String?) {
        val deepLink = AppDeepLinkParser.parse(rawUri, BuildConfig.APP_LINK_HOST) ?: return
        viewModel.openDeepLink(deepLink.contentId, deepLink.autoPlay)
    }
}

private class PortalViewModelFactory(
    private val repository: ManifestRepository,
    private val telemetryClient: TelemetryClient,
    private val resumeStore: ResumeStore,
    private val offlineCacheStore: OfflineCacheStore,
    private val entitlementStore: EntitlementStore,
    private val platformNavigator: PlatformNavigator,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PortalViewModel(
            repository,
            telemetryClient,
            resumeStore,
            offlineCacheStore,
            entitlementStore,
            platformNavigator,
        ) as T
    }
}

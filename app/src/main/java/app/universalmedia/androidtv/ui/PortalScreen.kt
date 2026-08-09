package app.universalmedia.androidtv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.universalmedia.androidtv.model.ManifestAction
import app.universalmedia.androidtv.model.ManifestBlock
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.ManifestSubscriptionPlan
import app.universalmedia.androidtv.model.ManifestTab
import app.universalmedia.androidtv.model.StreamFormat
import app.universalmedia.androidtv.model.UniversalManifest
import app.universalmedia.androidtv.player.MediaPlayerScreen
import coil3.compose.AsyncImage
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun PortalScreen(
    state: PortalUiState,
    onAction: (PortalAction) -> Unit,
    getResumePositionMs: (appId: String, contentId: String) -> Long,
    getCachedPlaybackUrl: (contentId: String) -> String?,
    modifier: Modifier = Modifier,
) {
    when (state) {
        PortalUiState.Loading -> LoadingScreen(modifier)
        is PortalUiState.Error -> ErrorScreen(state.message, modifier)
        is PortalUiState.Ready -> ReadyPortal(state, onAction, getResumePositionMs, getCachedPlaybackUrl, modifier)
    }
}

@Composable
private fun ReadyPortal(
    state: PortalUiState.Ready,
    onAction: (PortalAction) -> Unit,
    getResumePositionMs: (appId: String, contentId: String) -> Long,
    getCachedPlaybackUrl: (contentId: String) -> String?,
    modifier: Modifier = Modifier,
) {
    val colors = state.manifest.theme.colors.toPortalColors()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val compact = maxWidth < 700.dp
        if (state.isPlayerOpen && state.selectedContent != null) {
            val selectedContent = state.selectedContent
            MediaPlayerScreen(
                content = selectedContent,
                initialPositionMs = getResumePositionMs(state.manifest.app.id, selectedContent.id),
                cachedPlaybackUrl = getCachedPlaybackUrl(selectedContent.id),
                onProgress = { positionMs, durationMs, streamFormat ->
                    onAction(PortalAction.PlaybackProgress(selectedContent.id, positionMs, durationMs, streamFormat))
                },
                onComplete = { durationMs, streamFormat ->
                    onAction(PortalAction.PlaybackComplete(selectedContent.id, durationMs, streamFormat))
                },
                onError = { message, streamFormat ->
                    onAction(PortalAction.PlaybackError(selectedContent.id, message, streamFormat))
                },
            )
        } else if (state.currentScreen.layoutPreset == "immersiveHeroRails") {
            Box(modifier = Modifier.fillMaxSize()) {
                ImmersiveHeroRailsContent(state.manifest, state.currentScreen, colors, state.searchQuery, onAction, compact)
                if (state.selectedContent != null) {
                    DetailsPanel(
                        content = state.selectedContent,
                        colors = colors,
                        errorMessage = state.errorMessage,
                        onPlay = { onAction(PortalAction.Play(it)) },
                        onCache = { onAction(PortalAction.CacheContent(it)) },
                        onDeleteCache = { onAction(PortalAction.DeleteCachedContent(it)) },
                        onUnlock = { onAction(PortalAction.UnlockContent(it)) },
                        cached = state.selectedContent.id in state.cachedContentIds,
                        cacheInProgress = state.selectedContent.id in state.cacheInProgressContentIds,
                        signedIn = state.signedIn,
                        offlineCacheSizeBytes = state.offlineCacheSizeBytes,
                        offlineCacheQuotaBytes = state.offlineCacheQuotaBytes,
                        onDeleteAllCache = { onAction(PortalAction.DeleteAllCachedContent) },
                        compact = compact,
                        modifier = if (compact) Modifier.align(Alignment.Center) else Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        } else if (compact) {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeContent(state.manifest, state.currentScreen, colors, state.searchQuery, onAction, compact)
                if (state.selectedContent != null) {
                    DetailsPanel(
                        content = state.selectedContent,
                        colors = colors,
                        errorMessage = state.errorMessage,
                        onPlay = { onAction(PortalAction.Play(it)) },
                        onCache = { onAction(PortalAction.CacheContent(it)) },
                        onDeleteCache = { onAction(PortalAction.DeleteCachedContent(it)) },
                        onUnlock = { onAction(PortalAction.UnlockContent(it)) },
                        cached = state.selectedContent.id in state.cachedContentIds,
                        cacheInProgress = state.selectedContent.id in state.cacheInProgressContentIds,
                        signedIn = state.signedIn,
                        offlineCacheSizeBytes = state.offlineCacheSizeBytes,
                        offlineCacheQuotaBytes = state.offlineCacheQuotaBytes,
                        onDeleteAllCache = { onAction(PortalAction.DeleteAllCachedContent) },
                        compact = true,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                SideNav(state.manifest, state.currentScreen.id, colors, onAction)
                Box(modifier = Modifier.weight(1f)) {
                    HomeContent(state.manifest, state.currentScreen, colors, state.searchQuery, onAction, compact = false)
                    if (state.selectedContent != null) {
                        DetailsPanel(
                            content = state.selectedContent,
                            colors = colors,
                            errorMessage = state.errorMessage,
                            onPlay = { onAction(PortalAction.Play(it)) },
                            onCache = { onAction(PortalAction.CacheContent(it)) },
                            onDeleteCache = { onAction(PortalAction.DeleteCachedContent(it)) },
                            onUnlock = { onAction(PortalAction.UnlockContent(it)) },
                            cached = state.selectedContent.id in state.cachedContentIds,
                            cacheInProgress = state.selectedContent.id in state.cacheInProgressContentIds,
                            signedIn = state.signedIn,
                            offlineCacheSizeBytes = state.offlineCacheSizeBytes,
                            offlineCacheQuotaBytes = state.offlineCacheQuotaBytes,
                            onDeleteAllCache = { onAction(PortalAction.DeleteAllCachedContent) },
                            compact = false,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SideNav(
    manifest: UniversalManifest,
    currentScreenId: String,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(220.dp)
            .background(colors.surface)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = manifest.app.title,
            color = colors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        manifest.navigation.tabs.take(6).forEach { tab ->
            val screenId = tab.screenId()
            val active = screenId == currentScreenId
            FocusableText(
                text = tab.label,
                colors = colors,
                active = active,
                onClick = {
                    if (screenId != null) onAction(PortalAction.OpenScreen(screenId))
                },
            )
        }
    }
}

@Composable
private fun FocusableText(
    text: String,
    colors: PortalColors,
    active: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Text(
        text = text,
        color = when {
            focused -> colors.focus
            active -> colors.text
            else -> colors.mutedText
        },
        fontSize = 15.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .wrapContentWidth()
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick),
    )
}

@Composable
private fun ImmersiveHeroRailsContent(
    manifest: UniversalManifest,
    screen: app.universalmedia.androidtv.model.ManifestScreen,
    colors: PortalColors,
    searchQuery: String,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val heroBlock = screen.blocks.firstOrNull { it.type == "hero" }
    val hero = screen.heroContentId
        ?.let { id -> manifest.content.firstOrNull { it.id == id } }
        ?: heroBlock?.contentItems(manifest)?.firstOrNull()
        ?: manifest.content.firstOrNull()
    val railBlocks = screen.blocks.filter { it.id != heroBlock?.id }

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = hero?.backgroundUrl ?: hero?.posterUrl ?: screen.backgroundUrl,
            contentDescription = hero?.title ?: screen.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to colors.background.copy(alpha = 0.96f),
                        0.42f to colors.background.copy(alpha = 0.64f),
                        0.78f to colors.background.copy(alpha = 0.12f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.62f to colors.background.copy(alpha = 0.12f),
                        1f to colors.background.copy(alpha = 0.94f),
                    ),
                ),
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (compact) 28.dp else 58.dp,
                    top = if (compact) 34.dp else 48.dp,
                    end = if (compact) 24.dp else 36.dp,
                    bottom = 28.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 22.dp else 28.dp),
        ) {
            item {
                ImmersiveHeroHeader(manifest, screen, hero, colors, onAction, compact)
            }
            railBlocks.forEach { block ->
                item {
                    when (block.type) {
                        "grid", "promoMosaic" -> GridBlock(block, manifest, colors, onAction, compact)
                        "providerLogoRail" -> RailBlock(block, manifest, colors, searchQuery, onAction, compact)
                        "text", "banner" -> TextLikeBlock(block, colors, compact)
                        "actions" -> ActionItemsBlock(block, colors, onAction, compact)
                        "embed" -> EmbedFallbackBlock(block, colors, compact)
                        "bundleOffer" -> BundleOfferBlock(block, manifest, colors, onAction, compact)
                        else -> RailBlock(block, manifest, colors, searchQuery, onAction, compact)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersiveHeroHeader(
    manifest: UniversalManifest,
    screen: app.universalmedia.androidtv.model.ManifestScreen,
    hero: ManifestContentItem?,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val heroTitle = hero?.title?.takeIf { it.isNotBlank() } ?: screen.title
    val providerLabel = hero?.providerName?.takeIf { it.isNotBlank() }
        ?: manifest.app.title.takeIf { it.isNotBlank() && it != heroTitle }

    Column(
        modifier = Modifier
            .fillMaxWidth(if (compact) 0.94f else 0.62f)
            .padding(top = if (compact) 28.dp else 28.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
    ) {
        if (providerLabel != null) {
            Text(
                text = providerLabel,
                color = colors.text,
                fontSize = if (compact) 15.sp else 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = heroTitle,
            color = colors.text,
            fontSize = if (compact) 32.sp else 40.sp,
            lineHeight = if (compact) 38.sp else 46.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!hero?.description.isNullOrBlank()) {
            Text(
                text = hero.description.orEmpty(),
                color = colors.mutedText,
                fontSize = if (compact) 15.sp else 18.sp,
                maxLines = if (compact) 3 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ImmersiveMetadataRow(hero, colors, compact)
        if (hero != null) {
            FocusableBox(
                colors = colors,
                modifier = Modifier
                    .width(if (compact) 160.dp else 190.dp)
                    .height(if (compact) 48.dp else 54.dp),
                autoFocus = true,
                onClick = { onAction(PortalAction.OpenDetails(hero.id)) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = hero.primaryActionLabel(),
                        color = colors.background,
                        fontSize = if (compact) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ImmersiveMetadataRow(
    hero: ManifestContentItem?,
    colors: PortalColors,
    compact: Boolean,
) {
    val rating = hero?.rating
    val labels = buildList {
        if (rating != null) add("${rating.source} ${rating.value}")
        addAll(hero?.moods.orEmpty().take(3))
    }
    if (labels.isEmpty()) return

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(labels, key = { it }) { label ->
            Text(
                text = label,
                color = colors.text,
                fontSize = if (compact) 13.sp else 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(colors.background.copy(alpha = 0.58f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun HomeContent(
    manifest: UniversalManifest,
    screen: app.universalmedia.androidtv.model.ManifestScreen,
    colors: PortalColors,
    searchQuery: String,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = if (compact) 20.dp else 32.dp,
                top = if (compact) 28.dp else 24.dp,
                end = if (compact) 20.dp else 32.dp,
                bottom = 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (compact) 20.dp else 28.dp),
    ) {
        item {
            Text(
                text = manifest.app.title,
                color = colors.text,
                fontSize = if (compact) 24.sp else 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = screen.title,
                    color = colors.mutedText,
                    fontSize = if (compact) 16.sp else 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!screen.statusText.isNullOrBlank()) {
                    Text(
                        text = screen.statusText,
                        color = colors.focus,
                        fontSize = if (compact) 13.sp else 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (screen.topTabs.isNotEmpty()) {
                    ManifestTopTabs(screen.topTabs, colors, onAction, compact)
                }
            }
        }

        screen.blocks.forEach { block ->
            item {
                when (block.type) {
                    "hero" -> HeroBlock(block, manifest, colors, onAction, compact)
                    "liveGuide" -> LiveGuideBlock(block, manifest, colors, onAction, compact)
                    "grid", "promoMosaic" -> GridBlock(block, manifest, colors, onAction, compact)
                    "searchKeyboard" -> SearchKeyboardBlock(block, colors, searchQuery, onAction, compact)
                    "bundleOffer" -> BundleOfferBlock(block, manifest, colors, onAction, compact)
                    "text", "banner" -> TextLikeBlock(block, colors, compact)
                    "actions" -> ActionItemsBlock(block, colors, onAction, compact)
                    "embed" -> EmbedFallbackBlock(block, colors, compact)
                    else -> RailBlock(block, manifest, colors, searchQuery, onAction, compact)
                }
            }
        }
    }
}

@Composable
private fun ManifestTopTabs(
    tabs: List<JsonElement>,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(tabs.withIndex().toList(), key = { it.value.topTabId(it.index) }) { indexedTab ->
            val tab = indexedTab.value
            FocusableBox(
                colors = colors,
                modifier = Modifier
                    .height(if (compact) 40.dp else 44.dp)
                    .wrapContentWidth(),
                onClick = { tab.screenId()?.let { onAction(PortalAction.OpenScreen(it)) } },
            ) {
                Box(
                    modifier = Modifier
                        .background(colors.surface)
                        .padding(horizontal = 16.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.topTabLabel(indexedTab.index),
                        color = colors.text,
                        fontSize = if (compact) 14.sp else 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBlock(
    block: ManifestBlock,
    manifest: UniversalManifest,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val content = block.contentIds.firstNotNullOfOrNull { id -> manifest.content.firstOrNull { it.id == id } }
    if (content == null) return

    FocusableBox(
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 220.dp else 320.dp),
        autoFocus = true,
        onClick = { onAction(PortalAction.OpenDetails(content.id)) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface),
        )
        AsyncImage(
            model = content.backgroundUrl ?: content.posterUrl,
            contentDescription = content.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to colors.background.copy(alpha = 0.98f),
                        0.55f to colors.background.copy(alpha = 0.35f),
                        1f to Color.Transparent,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(if (compact) 20.dp else 32.dp)
                .fillMaxWidth(if (compact) 0.9f else 0.55f),
        ) {
            Text(
                text = content.title,
                color = colors.text,
                fontSize = if (compact) 26.sp else 34.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = content.description.orEmpty(),
                color = colors.mutedText,
                fontSize = if (compact) 14.sp else 16.sp,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiveGuideBlock(
    block: ManifestBlock,
    manifest: UniversalManifest,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val items = block.contentItems(manifest)
    if (items.isEmpty()) {
        UnsupportedBlock(block, colors)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.take(if (compact) 4 else 6).forEach { item ->
                FocusableBox(
                    colors = colors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 82.dp else 92.dp),
                    onClick = { onAction(PortalAction.OpenDetails(item.id)) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.surface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AsyncImage(
                            model = item.posterUrl ?: item.backgroundUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = if (compact) 92.dp else 120.dp, height = if (compact) 54.dp else 64.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.cardTitle(block),
                                color = colors.text,
                                fontSize = if (compact) 16.sp else 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.description ?: "Live stream",
                                color = colors.mutedText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "ON AIR",
                            color = colors.focus,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridBlock(
    block: ManifestBlock,
    manifest: UniversalManifest,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val items = block.contentItems(manifest)
    if (items.isEmpty()) {
        UnsupportedBlock(block, colors)
        return
    }

    val columns = if (compact) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items.chunked(columns).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { item ->
                        ContentCard(
                            content = item,
                            block = block,
                            colors = colors,
                            compact = compact,
                            modifier = Modifier
                                .weight(1f)
                                .height(if (compact) 132.dp else 154.dp),
                        ) {
                            onAction(PortalAction.OpenDetails(item.id))
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchKeyboardBlock(
    block: ManifestBlock,
    colors: PortalColors,
    searchQuery: String,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val keys = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "Back", "Clear")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (searchQuery.isBlank()) "Search query: ..." else "Search query: $searchQuery",
            color = colors.mutedText,
            fontSize = if (compact) 14.sp else 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(keys, key = { it }) { key ->
                FocusableBox(
                    colors = colors,
                    modifier = Modifier.size(
                        width = if (key.length > 1) if (compact) 72.dp else 86.dp else if (compact) 46.dp else 54.dp,
                        height = if (compact) 46.dp else 54.dp,
                    ),
                    onClick = {
                        when (key) {
                            "Back" -> onAction(PortalAction.SearchBackspace)
                            "Clear" -> onAction(PortalAction.SearchClear)
                            else -> onAction(PortalAction.SearchAppend(key))
                        }
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = key,
                            color = colors.text,
                            fontSize = if (compact) 18.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BundleOfferBlock(
    block: ManifestBlock,
    manifest: UniversalManifest,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val planContent = block.contentItems(manifest).firstOrNull()
    val subscriptionPlan = manifest.subscription
        ?.takeIf { it.enabled }
        ?.plans
        ?.firstOrNull()

    if (planContent == null && subscriptionPlan == null) {
        UnsupportedBlock(block, colors)
        return
    }

    FocusableBox(
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 190.dp else 220.dp),
        onClick = {
            if (planContent != null) {
                onAction(PortalAction.OpenDetails(planContent.id))
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
                .padding(if (compact) 20.dp else 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            AsyncImage(
                model = planContent?.posterUrl ?: planContent?.backgroundUrl,
                contentDescription = planContent?.title ?: subscriptionPlan?.name ?: block.displayTitle(),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = if (compact) 120.dp else 180.dp, height = if (compact) 120.dp else 150.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = block.displayTitle(),
                    color = colors.focus,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = planContent?.title ?: subscriptionPlan?.displayName().orEmpty(),
                    color = colors.text,
                    fontSize = if (compact) 23.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = planContent?.description ?: subscriptionPlan?.displayDescription() ?: "Subscription offer",
                    color = colors.mutedText,
                    fontSize = if (compact) 14.sp else 16.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TextLikeBlock(
    block: ManifestBlock,
    colors: PortalColors,
    compact: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(if (compact) 16.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = block.displayTitle(),
            color = if (block.type == "banner") colors.focus else colors.text,
            fontSize = if (compact) 18.sp else 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionItemsBlock(
    block: ManifestBlock,
    colors: PortalColors,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val items = block.actionItems
    if (items.isEmpty()) {
        TextLikeBlock(block, colors, compact)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.label }) { item ->
                FocusableBox(
                    colors = colors,
                    modifier = Modifier
                        .height(if (compact) 42.dp else 46.dp)
                        .wrapContentWidth(),
                    onClick = { item.action?.toPortalAction()?.let(onAction) },
                ) {
                    Box(
                        modifier = Modifier
                            .background(if (item.selected) colors.accent else colors.surface)
                            .padding(horizontal = 16.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item.label,
                            color = if (item.selected) colors.background else colors.text,
                            fontSize = if (compact) 14.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbedFallbackBlock(
    block: ManifestBlock,
    colors: PortalColors,
    compact: Boolean,
) {
    val embed = block.embed
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(if (compact) 16.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = embed?.title ?: block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 18.sp else 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = embed?.url ?: "Embed URL не задано у manifest.",
            color = colors.mutedText,
            fontSize = if (compact) 13.sp else 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Native Android TV renderer не відкриває зовнішній browser для embed blocks.",
            color = colors.mutedText,
            fontSize = if (compact) 13.sp else 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RailBlock(
    block: ManifestBlock,
    manifest: UniversalManifest,
    colors: PortalColors,
    searchQuery: String,
    onAction: (PortalAction) -> Unit,
    compact: Boolean,
) {
    val items = block.contentItems(manifest)
        .filter { block.type != "searchResults" || it.matchesSearch(searchQuery) }
    if (items.isEmpty()) {
        EmptyBlock(block, colors, if (block.type == "searchResults") "Немає результатів для \"$searchQuery\"." else null)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            items(items, key = { it.id }) { item ->
                ContentCard(item, block, colors, compact) { onAction(PortalAction.OpenDetails(item.id)) }
            }
        }
    }
}

@Composable
private fun ContentCard(
    content: ManifestContentItem,
    block: ManifestBlock,
    colors: PortalColors,
    compact: Boolean,
    modifier: Modifier = Modifier.size(
        width = if (compact) 220.dp else 260.dp,
        height = if (compact) 148.dp else 176.dp,
    ),
    onClick: () -> Unit,
) {
    FocusableBox(
        colors = colors,
        modifier = modifier,
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface),
        )
        AsyncImage(
            model = content.posterUrl ?: content.backgroundUrl,
            contentDescription = content.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .align(Alignment.BottomCenter)
                .background(colors.background.copy(alpha = 0.82f)),
        )
        Text(
            text = content.cardTitle(block),
            color = colors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        )
    }
}

@Composable
private fun UnsupportedBlock(
    block: ManifestBlock,
    colors: PortalColors,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Block type `${block.type}` очікує platform-specific renderer або майбутній adapter.",
            color = colors.mutedText,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun FocusableBox(
    colors: PortalColors,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    onClick: () -> Unit,
    content: @Composable BoxScopeCompat.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocus) {
        if (autoFocus) focusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .scale(if (focused) 1.035f else 1f)
            .clip(RoundedCornerShape(8.dp))
            .border(
                border = if (focused) BorderStroke(4.dp, colors.focus) else BorderStroke(1.dp, Color.Transparent),
                shape = RoundedCornerShape(8.dp),
            )
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                if (
                    event.type == KeyEventType.KeyUp &&
                    (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(onClick = onClick),
    ) {
        BoxScopeCompat(this).content()
    }
}

private class BoxScopeCompat(private val scope: androidx.compose.foundation.layout.BoxScope) :
    androidx.compose.foundation.layout.BoxScope by scope

@Composable
private fun DetailsPanel(
    content: ManifestContentItem?,
    colors: PortalColors,
    errorMessage: String?,
    onPlay: (String) -> Unit,
    onCache: (String) -> Unit,
    onDeleteCache: (String) -> Unit,
    onUnlock: (String) -> Unit,
    cached: Boolean,
    cacheInProgress: Boolean,
    signedIn: Boolean,
    offlineCacheSizeBytes: Long,
    offlineCacheQuotaBytes: Long,
    onDeleteAllCache: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    if (content == null) return

    val panelModifier = if (compact) {
        modifier.fillMaxSize()
    } else {
        modifier
            .fillMaxHeight()
            .width(420.dp)
    }

    Column(
        modifier = panelModifier
            .background(colors.surface)
            .padding(if (compact) 24.dp else 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AsyncImage(
            model = content.posterUrl ?: content.backgroundUrl,
            contentDescription = content.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 260.dp else 220.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
        Text(
            text = content.title,
            color = colors.text,
            fontSize = if (compact) 25.sp else 26.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = content.description ?: "Опис ще не додано.",
            color = colors.mutedText,
            fontSize = 16.sp,
            maxLines = 8,
            overflow = TextOverflow.Ellipsis,
        )
        ContentBadges(content, colors, cached, signedIn)
        if (offlineCacheQuotaBytes > 0L) {
            Text(
                text = "Offline cache: ${offlineCacheSizeBytes.toSizeLabel()} / ${offlineCacheQuotaBytes.toSizeLabel()}",
                color = colors.mutedText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FocusableBox(
            colors = colors,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            autoFocus = true,
            onClick = { onPlay(content.id) },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = content.primaryActionLabel(),
                    color = colors.background,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (content.entitlement?.required == true) {
            Button(
                onClick = { onUnlock(content.id) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.focus),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(text = "Unlock / Sign In", color = colors.background, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (content.isCacheableForUi()) {
            Button(
                onClick = { if (cached) onDeleteCache(content.id) else onCache(content.id) },
                enabled = !cacheInProgress,
                colors = ButtonDefaults.buttonColors(containerColor = if (cached) colors.focus else colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                val label = when {
                    cacheInProgress -> "Caching..."
                    cached -> "Delete Offline Copy"
                    else -> "Save Offline"
                }
                Text(text = label, color = colors.background, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (offlineCacheSizeBytes > 0L) {
            Button(
                onClick = onDeleteAllCache,
                colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Text(text = "Clear Offline Cache", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (errorMessage != null) {
            Text(text = errorMessage, color = colors.focus, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ContentBadges(
    content: ManifestContentItem,
    colors: PortalColors,
    cached: Boolean,
    signedIn: Boolean,
) {
    val badges = buildList {
        content.playback?.streamFormat?.name?.uppercase()?.let { add(it) }
        if (content.captions.isNotEmpty()) add("CAPTIONS ${content.captions.size}")
        if (content.drm != null) add("DRM ${content.drm.scheme.uppercase()}")
        if (content.entitlement?.required == true) {
            add(if (signedIn) "ACCESS CHECK" else "LOCKED")
        }
        if (cached) add("OFFLINE")
    }
    if (badges.isEmpty()) return

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(badges, key = { it }) { badge ->
            Text(
                text = badge,
                color = colors.background,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(colors.focus, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF101418)),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Color(0xFF2FBF71))
    }
}

@Composable
private fun ErrorScreen(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF101418))
            .padding(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = message, color = Color(0xFFF2C94C), fontSize = 20.sp)
    }
}

private fun ManifestTab.screenId(): String? {
    val raw = route.params["screenId"] ?: route.params["id"]
    return raw?.jsonPrimitive?.content
}

private fun JsonElement.screenId(): String? =
    runCatching {
        jsonObject["route"]
            ?.jsonObject
            ?.get("params")
            ?.jsonObject
            ?.let { params -> params["screenId"] ?: params["id"] }
            ?.jsonPrimitive
            ?.contentOrNull
    }.getOrNull()

private fun JsonElement.topTabId(index: Int): String =
    runCatching {
        jsonObject["id"]?.jsonPrimitive?.contentOrNull
            ?: jsonObject["label"]?.jsonPrimitive?.contentOrNull
            ?: "tab-$index"
    }.getOrElse {
        jsonPrimitive.contentOrNull ?: "tab-$index"
    }

private fun JsonElement.topTabLabel(index: Int): String =
    runCatching {
        jsonObject["label"]?.jsonPrimitive?.contentOrNull
            ?: jsonObject["id"]?.jsonPrimitive?.contentOrNull
            ?: "Tab ${index + 1}"
    }.getOrElse {
        jsonPrimitive.contentOrNull ?: "Tab ${index + 1}"
    }

private fun ManifestBlock.displayTitle(): String =
    title ?: when (type) {
        "liveGuide" -> "Live Guide"
        "continueWatching" -> "Continue Watching"
        "providerLogoRail" -> "Providers"
        "promoMosaic" -> "Promoted"
        "bundleOffer" -> "Bundle"
        "searchKeyboard" -> "Search Keyboard"
        "searchResults" -> "Results"
        "searchPreview" -> "Preview"
        else -> id
    }

private fun ManifestBlock.contentItems(manifest: UniversalManifest): List<ManifestContentItem> =
    contentIds.mapNotNull { id -> manifest.content.firstOrNull { it.id == id } }

private fun ManifestAction.toPortalAction(): PortalAction? {
    val screenId = route?.params?.get("screenId") ?: route?.params?.get("id")
    return when (type) {
        "openCollection", "openScreen" -> screenId?.jsonPrimitive?.content?.let { PortalAction.OpenScreen(it) }
        "openDetails", "play" -> route?.params?.get("contentId")?.jsonPrimitive?.content?.let { PortalAction.OpenDetails(it) }
        else -> null
    }
}

private fun ManifestSubscriptionPlan.displayName(): String =
    buildList {
        add(name)
        if (!priceLabel.isNullOrBlank()) add(priceLabel)
    }.joinToString(" - ")

private fun ManifestSubscriptionPlan.displayDescription(): String? {
    val details = buildList {
        billingPeriod?.let { add(it) }
        trialDays?.takeIf { it > 0 }?.let { add("$it-day trial") }
        addAll(features.take(3))
    }
    return details.takeIf { it.isNotEmpty() }?.joinToString(" - ")
}

@Composable
private fun EmptyBlock(
    block: ManifestBlock,
    colors: PortalColors,
    message: String?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = message ?: "Цей block поки не має content items.",
            color = colors.mutedText,
            fontSize = 14.sp,
        )
    }
}

private fun ManifestContentItem.cardTitle(block: ManifestBlock): String =
    when {
        type == "liveChannel" || playback?.isLive == true -> "LIVE  $title"
        type == "appShortcut" -> "APP  $title"
        type == "providerLogo" -> title.uppercase()
        block.type == "bundleOffer" -> "PLAN  $title"
        else -> title
    }

private fun ManifestContentItem.matchesSearch(searchQuery: String): Boolean {
    if (searchQuery.isBlank()) return true
    val query = searchQuery.trim().lowercase()
    return title.lowercase().contains(query) ||
        description.orEmpty().lowercase().contains(query) ||
        tags.any { it.lowercase().contains(query) }
}

private fun ManifestContentItem.primaryActionLabel(): String =
    when {
        type == "appShortcut" -> "Open App"
        playback?.streamFormat == StreamFormat.Youtube -> "Open YouTube"
        playback?.streamFormat == StreamFormat.External -> "Open External"
        playback?.streamFormat == StreamFormat.WebRtc -> "Show Adapter Status"
        else -> "Play"
    }

private fun ManifestContentItem.isCacheableForUi(): Boolean {
    val playback = playback ?: return false
    return !playback.isLive && playback.streamFormat in setOf(StreamFormat.Mp4, StreamFormat.Hls, StreamFormat.Dash)
}

private fun Long.toSizeLabel(): String {
    val mb = this / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        "%.1f GB".format(mb / 1024.0)
    } else {
        "%.0f MB".format(mb)
    }
}

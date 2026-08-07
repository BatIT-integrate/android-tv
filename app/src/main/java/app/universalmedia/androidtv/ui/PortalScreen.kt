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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.universalmedia.androidtv.model.ManifestBlock
import app.universalmedia.androidtv.model.ManifestContentItem
import app.universalmedia.androidtv.model.ManifestTab
import app.universalmedia.androidtv.model.UniversalManifest
import app.universalmedia.androidtv.player.MediaPlayerScreen
import coil3.compose.AsyncImage
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun PortalScreen(
    state: PortalUiState,
    onAction: (PortalAction) -> Unit,
    getResumePositionMs: (appId: String, contentId: String) -> Long,
    modifier: Modifier = Modifier,
) {
    when (state) {
        PortalUiState.Loading -> LoadingScreen(modifier)
        is PortalUiState.Error -> ErrorScreen(state.message, modifier)
        is PortalUiState.Ready -> ReadyPortal(state, onAction, getResumePositionMs, modifier)
    }
}

@Composable
private fun ReadyPortal(
    state: PortalUiState.Ready,
    onAction: (PortalAction) -> Unit,
    getResumePositionMs: (appId: String, contentId: String) -> Long,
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
        } else if (compact) {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeContent(state.manifest, state.currentScreen, colors, onAction, compact)
                if (state.selectedContent != null) {
                    DetailsPanel(
                        content = state.selectedContent,
                        colors = colors,
                        errorMessage = state.errorMessage,
                        onPlay = { onAction(PortalAction.Play(it)) },
                        compact = true,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                SideNav(state.manifest, state.currentScreen.id, colors, onAction)
                Box(modifier = Modifier.weight(1f)) {
                    HomeContent(state.manifest, state.currentScreen, colors, onAction, compact = false)
                    if (state.selectedContent != null) {
                        DetailsPanel(
                            content = state.selectedContent,
                            colors = colors,
                            errorMessage = state.errorMessage,
                            onPlay = { onAction(PortalAction.Play(it)) },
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
            .focusable()
            .clickable(onClick = onClick),
    )
}

@Composable
private fun HomeContent(
    manifest: UniversalManifest,
    screen: app.universalmedia.androidtv.model.ManifestScreen,
    colors: PortalColors,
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
            Text(
                text = screen.title,
                color = colors.mutedText,
                fontSize = if (compact) 16.sp else 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        screen.blocks.forEach { block ->
            item {
                when (block.type) {
                    "hero" -> HeroBlock(block, manifest, colors, onAction, compact)
                    "liveGuide" -> LiveGuideBlock(block, manifest, colors, onAction, compact)
                    "grid", "promoMosaic" -> GridBlock(block, manifest, colors, onAction, compact)
                    "searchKeyboard" -> SearchKeyboardBlock(block, colors, compact)
                    "bundleOffer" -> BundleOfferBlock(block, manifest, colors, onAction, compact)
                    else -> RailBlock(block, manifest, colors, onAction, compact)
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
    compact: Boolean,
) {
    val keys = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = block.displayTitle(),
            color = colors.text,
            fontSize = if (compact) 20.sp else 22.sp,
            fontWeight = FontWeight.SemiBold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(keys, key = { it }) { key ->
                FocusableBox(
                    colors = colors,
                    modifier = Modifier.size(if (compact) 46.dp else 54.dp),
                    onClick = {},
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
    val plan = block.contentItems(manifest).firstOrNull()
    if (plan == null) {
        UnsupportedBlock(block, colors)
        return
    }

    FocusableBox(
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 190.dp else 220.dp),
        onClick = { onAction(PortalAction.OpenDetails(plan.id)) },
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
                model = plan.posterUrl ?: plan.backgroundUrl,
                contentDescription = plan.title,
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
                    text = plan.title,
                    color = colors.text,
                    fontSize = if (compact) 23.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = plan.description ?: "Subscription offer",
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
private fun RailBlock(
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
    onClick: () -> Unit,
    content: @Composable BoxScopeCompat.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .scale(if (focused) 1.035f else 1f)
            .clip(RoundedCornerShape(8.dp))
            .border(
                border = if (focused) BorderStroke(4.dp, colors.focus) else BorderStroke(1.dp, Color.Transparent),
                shape = RoundedCornerShape(8.dp),
            )
            .onFocusChanged { focused = it.isFocused }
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
        Button(
            onClick = { onPlay(content.id) },
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(text = "Play", color = colors.background, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        if (errorMessage != null) {
            Text(text = errorMessage, color = colors.focus, fontSize = 14.sp)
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

private fun ManifestContentItem.cardTitle(block: ManifestBlock): String =
    when {
        type == "liveChannel" || playback?.isLive == true -> "LIVE  $title"
        type == "appShortcut" -> "APP  $title"
        type == "providerLogo" -> title.uppercase()
        block.type == "bundleOffer" -> "PLAN  $title"
        else -> title
    }

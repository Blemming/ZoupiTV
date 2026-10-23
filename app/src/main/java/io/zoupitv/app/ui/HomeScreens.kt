package io.zoupitv.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.zoupitv.app.data.*
import kotlinx.coroutines.launch

internal val ChannelGridMinWidth = 160.dp

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun KeepWatchingRow(
    items: List<VideoItem>,
    onPlay: (VideoItem) -> Unit,
    onDismiss: (VideoItem) -> Unit,
    firstFocus: androidx.compose.ui.focus.FocusRequester? = null
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        // Room for the focus glow so it isn't clipped by the row bounds.
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        // Held ◀/▶ paces itself so leftward steps (nothing pre-composed behind
        // the pivot) stop sticking mid-scroll.
        modifier = Modifier.dpadHeldScrollThrottle(keys = DPAD_HORIZONTAL)
    ) {
        items(items.size, key = { items[it].video.url }) { index ->
            val item = items[index]
            var focused by remember { mutableStateOf(false) }
            Box(
                modifier = (if (index == 0 && firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier)
                    .onFocusChanged { focused = it.isFocused || it.hasFocus }
                    // Touch long-press and remote hold-OK both dismiss the tile.
                    .dpadLongPress { onDismiss(item) }
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onPlay(item) },
                        onLongClick = { onDismiss(item) }
                    )
                    .width(150.dp)
            ) {
                Column {
                    Box(
                        Modifier
                            .border(width = if (focused) 5.dp else 0.dp, color = if (focused) Color.White else Color.Transparent, shape = RoundedCornerShape(8.dp))
                            .border(width = if (focused) 2.dp else 0.dp, color = if (focused) ZoupiTVDarkColors.primary else Color.Transparent, shape = RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        AsyncImage(
                            model = item.video.thumbnailUrl,
                            contentDescription = item.video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        )
                        item.progress?.let { fraction -> WatchedProgressBar(fraction) }
                    }
                    Box(Modifier.padding(8.dp)) {
                        MarqueeTitle(item.video.title, focused,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (focused) Color.White else Color(0xFFB0B0B0)))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChannelGrid(
    channels: List<Source>,
    newBadges: Set<String> = emptySet(),
    keepWatching: List<VideoItem> = emptyList(),
    onPlay: (VideoItem) -> Unit = {},
    onDismissKeepWatching: (VideoItem) -> Unit = {},
    onOpen: (Source) -> Unit,
    onSurprise: () -> Unit,
    onOpenWatchlist: () -> Unit,
    hasNetworkCatalogs: Boolean = false,
    onOpenNetworkCatalogs: () -> Unit = {},
    podcasts: List<PodcastFeed> = emptyList(),
    onOpenPodcast: (PodcastFeed) -> Unit = {},
    hasWatchLater: Boolean = false,
    onOpenWatchLater: () -> Unit = {},
    hasQueue: Boolean = false,
    onOpenQueue: () -> Unit = {},
    hasDownloads: Boolean = false,
    onOpenDownloads: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    activeProfile: io.zoupitv.app.data.Profile? = null,
    onSwitchProfile: (() -> Unit)? = null,
    onSearch: (String) -> Unit = {}
) {
    if (channels.isEmpty() && !hasNetworkCatalogs && podcasts.isEmpty()) {
        EmptyHome(onOpenSettings)
        return
    }
    val podcastCovers = rememberPodcastCovers(podcasts)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = ChannelGridMinWidth),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        // Room for the focus glow on edge tiles.
        contentPadding = PaddingValues(8.dp)
    ) {
        // Branding + settings scroll away like everything else — content is king.
        item(key = "app-header", span = { GridItemSpan(maxLineSpan) }) {
            HomeHeader(onOpenSettings, activeProfile, onSwitchProfile, onSearch)
        }
        // Keep-watching scrolls away with the rest — not sticky.
        if (keepWatching.isNotEmpty()) {
            item(key = "kw-title", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Keep watching",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                )
            }
            item(key = "kw-row", span = { GridItemSpan(maxLineSpan) }) {
                KeepWatchingRow(keepWatching, onPlay = onPlay, onDismiss = onDismissKeepWatching)
            }
        }
        // First tile: Surprise — same size and shape as a channel tile.
        item(key = "surprise-tile") {
            SurpriseTile(onClick = onSurprise)
        }
        // The lined-up videos, only while there are any — an empty queue tile
        // would just be a dead end for the kid.
        if (hasQueue) {
            item(key = "queue-tile") {
                QueueTile(onClick = onOpenQueue)
            }
        }
        // Second tile: the kid's hearted videos.
        item(key = "watchlist-tile") {
            WatchlistTile(onClick = onOpenWatchlist)
        }
        if (hasNetworkCatalogs) {
            item(key = "network-catalogs-tile") {
                NetworkCatalogsTile(onClick = onOpenNetworkCatalogs)
            }
        }
        // Watch later earns its tile only once something is in it — an empty
        // shelf is a dead end for the kid, same reasoning as the queue tile.
        if (hasWatchLater) {
            item(key = "watch-later-tile") {
                WatchLaterTile(onClick = onOpenWatchLater)
            }
        }
        // The offline shelf appears once the first download lands.
        if (hasDownloads) {
            item(key = "downloads-tile") {
                SpecialTile(
                    emoji = "⬇️",
                    label = "Downloads",
                    circleColor = DownloadsTileTeal,
                    onClick = onOpenDownloads
                )
            }
        }
        items(channels, key = { it.id }) { channel ->
            ChannelTile(channel, isNew = channel.id in newBadges, onOpen = onOpen)
        }
        items(podcasts, key = { "podcast-" + it.id }) { feed ->
            PodcastTile(feed, podcastCovers[feed.id], onClick = { onOpenPodcast(feed) })
        }
    }
}

@Composable
private fun ChannelTile(
    channel: Source,
    isNew: Boolean,
    onOpen: (Source) -> Unit,
    modifier: Modifier = Modifier
) {
    ArtworkTile(
        title = channel.name + if (channel.kind == SourceKind.PLAYLIST) "  ·  playlist" else "",
        thumbnail = channel.avatarUrl,
        timePercent = channel.timeMultiplierPercent,
        isNew = isNew,
        source = SourceBadge.YOUTUBE,
        modifier = modifier,
        onClick = { onOpen(channel) }
    )
}

@Composable
internal fun ArtworkTile(
    title: String,
    thumbnail: String?,
    timePercent: Int = 100,
    isNew: Boolean = false,
    modifier: Modifier = Modifier,
    fallback: String? = null,
    source: SourceBadge? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        modifier = modifier
            .tvFocusHighlight { focused = it }
            .clickable { onClick() }
    ) {
        Column {
            // Full-bleed cover, video-tile style (1:1 — avatars are square).
            Box {
                if (thumbnail == null && fallback != null) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).background(DownloadsTileTeal), contentAlignment = Alignment.Center) {
                        Text(fallback, fontSize = androidx.compose.ui.unit.TextUnit(56f, androidx.compose.ui.unit.TextUnitType.Sp))
                    }
                } else AsyncImage(
                    model = thumbnail,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                )
                if (isNew) {
                    Text(
                        "NEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(Color(0xFF4DB6AC))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Row(
                    Modifier.align(Alignment.TopStart).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    source?.let { SourceBadgeIcon(it) }
                    // The screen-time "price tag" — shown only when it differs from
                    // normal, so kids can pick cheap/free channels knowingly.
                    timeMultiplierColor(timePercent)?.let { color ->
                        Text(
                            timeMultiplierLabel(timePercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .background(color)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Box(Modifier.padding(8.dp)) {
                MarqueeTitle(
                    text = title,
                    focused = focused
                )
            }
        }
    }
}

/**
 * First-run screen: without it a fresh install is a dead end — the settings
 * entry lives in the home header, which only renders once channels exist.
 * The button auto-focuses so a TV remote can open settings with one press.
 */
@Composable
private fun EmptyHome(onOpenSettings: () -> Unit) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            "No channels yet",
            style = MaterialTheme.typography.headlineSmall
        )
        Text("Add channels in parent settings to fill this screen.")
        Button(
            onClick = onOpenSettings,
            modifier = Modifier
                .focusRequester(focus)
                .tvFocusHighlight()
        ) {
            Text("Parent settings")
        }
    }
}

@Composable
private fun HomeHeader(
    onOpenSettings: () -> Unit,
    activeProfile: io.zoupitv.app.data.Profile? = null,
    onSwitchProfile: (() -> Unit)? = null,
    onSearch: (String) -> Unit = {}
) {
    // Collapsed by default: the field costs a full row of home space, so it
    // appears only when the search icon is tapped. State lives here so both
    // home layouts share the behavior.
    var searchOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Canvas(Modifier.size(30.dp)) {
                val s = size.width / 220f
                drawRoundRect(
                    color = Color(0xFFB3121F),
                    topLeft = androidx.compose.ui.geometry.Offset(10 * s, 10 * s),
                    size = androidx.compose.ui.geometry.Size(200 * s, 200 * s),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(48 * s)
                )
                drawCircle(
                    color = Color(0xFFFF3B3B),
                    radius = 70 * s,
                    center = androidx.compose.ui.geometry.Offset(110 * s, 110 * s)
                )
                val zPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(30 * s, 78 * s)
                    lineTo(150 * s, 78 * s)
                    lineTo(70 * s, 142 * s)
                    lineTo(190 * s, 142 * s)
                }
                drawPath(
                    path = zPath,
                    color = Color.White,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 18 * s,
                        join = androidx.compose.ui.graphics.StrokeJoin.Miter
                    )
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "ZoupiTV",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    letterSpacing = androidx.compose.ui.unit.TextUnit(0.5f, androidx.compose.ui.unit.TextUnitType.Sp)
                )
            )
        }
        // Whose home this is — always visible so a wrong pick gets noticed.
        // On shared devices it's also the way back to the who's-watching screen.
        activeProfile?.let { profile ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .let { m ->
                        if (onSwitchProfile != null) {
                            m.tvFocusHighlight()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                                .clickable { onSwitchProfile() }
                        } else m
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                ProfileAvatar(profile, size = 32)
                Spacer(Modifier.width(6.dp))
                Text(profile.name, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(6.dp))
        }
        IconButton(
            modifier = Modifier.size(48.dp),
            onClick = { searchOpen = !searchOpen }
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = if (searchOpen) "Close search" else "Search",
                modifier = Modifier.size(28.dp)
            )
        }
        IconButton(
            modifier = Modifier.size(48.dp),
            onClick = onOpenSettings
        ) {
            val updatePending by UpdateEvents.pending.collectAsState()
            Box {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(32.dp)
                )
                // Quiet "a newer build exists" nudge for the parent; settings
                // itself stays behind the PIN, so kids tapping it learn nothing.
                if (updatePending != null) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(8.dp)
                            .background(UpdateDot, androidx.compose.foundation.shape.CircleShape)
                    )
                }
            }
        }
    }
    if (searchOpen) SearchField(onSearch)
    }
}

/**
 * The ten-foot home: a vertical stack of horizontal rows — Keep watching,
 * Channels (most-watched first), Explore — with the focused tile pinned near
 * the left edge of its row. The row structure plus the pivot scroll specs is
 * what gives streaming apps their steady, predictable D-pad motion.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun TvHomeRows(
    channels: List<Source>,
    explore: List<VideoItem>,
    onShuffle: () -> Unit,
    newBadges: Set<String>,
    keepWatching: List<VideoItem>,
    onPlay: (VideoItem) -> Unit,
    onDismissKeepWatching: (VideoItem) -> Unit,
    onOpen: (Source) -> Unit,
    onOpenWatchlist: () -> Unit,
    hasNetworkCatalogs: Boolean = false,
    onOpenNetworkCatalogs: () -> Unit = {},
    onOpenNetworkFolder: (String, String) -> Unit = { _, _ -> },
    podcasts: List<PodcastFeed> = emptyList(),
    onOpenPodcast: (PodcastFeed) -> Unit = {},
    hasWatchLater: Boolean = false,
    onOpenWatchLater: () -> Unit = {},
    hasQueue: Boolean = false,
    onOpenQueue: () -> Unit = {},
    onOpenSettings: () -> Unit,
    activeProfile: io.zoupitv.app.data.Profile? = null,
    onSwitchProfile: (() -> Unit)? = null,
    onSearch: (String) -> Unit = {}
) {
    if (channels.isEmpty() && !hasNetworkCatalogs && podcasts.isEmpty()) {
        EmptyHome(onOpenSettings)
        return
    }
    val podcastCovers = rememberPodcastCovers(podcasts)
    val firstTileFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val shuffleFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Launch focus goes to the top-most row. The list scrolls to keep focus in
    // view, so a requester on a lower row (Channels sits last) opened the app
    // at the bottom. Explore fills in after the first frame; until it does,
    // its Shuffle button stands in so focus never lands below it.
    val firstRow = when {
        hasNetworkCatalogs -> HomeFirstRow.NETWORK // NetworkHomeRow places its own focus
        keepWatching.isNotEmpty() -> HomeFirstRow.KEEP_WATCHING
        podcasts.isNotEmpty() -> HomeFirstRow.PODCASTS
        channels.isNotEmpty() && explore.isNotEmpty() -> HomeFirstRow.EXPLORE
        channels.isNotEmpty() -> HomeFirstRow.SHUFFLE
        else -> HomeFirstRow.LIBRARY
    }
    var focusPlaced by remember { mutableStateOf(false) }
    LaunchedEffect(firstRow) {
        if (focusPlaced || firstRow == HomeFirstRow.NETWORK) return@LaunchedEffect
        withFrameNanos { }
        val requester = if (firstRow == HomeFirstRow.SHUFFLE) shuffleFocus else firstTileFocus
        focusPlaced = runCatching { requester.requestFocus(); true }.getOrDefault(false)
        listState.scrollToItem(0)
    }
    // Both Shuffle buttons return to the top with focus on the upper one: the
    // new feed starts there, and focus left on the bottom button would drag the
    // list straight back down on the next D-pad press.
    val shuffleToTop: () -> Unit = {
        onShuffle()
        scope.launch {
            listState.scrollToItem(0)
            runCatching { shuffleFocus.requestFocus() }
        }
    }

    androidx.compose.foundation.lazy.LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item(key = "header") {
            HomeHeader(onOpenSettings, activeProfile, onSwitchProfile, onSearch)
        }

        if (keepWatching.isNotEmpty()) {
            item(key = "kw") {
                Column {
                    TvRowTitle("Keep watching")
                    CompositionLocalProvider(
                        androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides TvRowPivot
                    ) {
                        KeepWatchingRow(
                            keepWatching, onPlay = onPlay, onDismiss = onDismissKeepWatching,
                            firstFocus = firstTileFocus.takeIf { firstRow == HomeFirstRow.KEEP_WATCHING }
                        )
                    }
                }
            }
        }

        if (hasNetworkCatalogs) item(key = "network-contents") {
            Column {
                TvRowTitle("Network shares")
                CompositionLocalProvider(
                    androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides TvRowPivot
                ) {
                    NetworkHomeRow(activeProfile?.id, firstTileFocus, onOpenNetworkFolder)
                }
            }
        }

        if (podcasts.isNotEmpty()) item(key = "podcasts") {
            Column {
                TvRowTitle("Podcasts")
                CompositionLocalProvider(
                    androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides TvRowPivot
                ) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.dpadHeldScrollThrottle(keys = DPAD_HORIZONTAL)
                    ) {
                        items(podcasts.size, key = { podcasts[it].id }) { i ->
                            PodcastTile(
                                podcasts[i], podcastCovers[podcasts[i].id],
                                modifier = (if (i == 0 && firstRow == HomeFirstRow.PODCASTS) Modifier.focusRequester(firstTileFocus)
                                    else Modifier).width(150.dp),
                                onClick = { onOpenPodcast(podcasts[i]) }
                            )
                        }
                    }
                }
            }
        }

        if (channels.isNotEmpty()) {
            item(key = "explore-heading") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvRowTitle("Explore")
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = shuffleToTop,
                        modifier = Modifier.focusRequester(shuffleFocus).tvFocusHighlight()
                    ) {
                        Text("🎲 Shuffle")
                    }
                }
            }
            if (explore.isEmpty()) item(key = "explore-empty") {
                Text("No videos ready to explore yet.", modifier = Modifier.padding(8.dp))
            }
            itemsIndexed(explore.chunked(3), key = { _, row -> "explore-${row.first().video.url}" }) { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEachIndexed { i, item ->
                        key(item.video.url) {
                            Box(Modifier.weight(1f)) {
                                VideoTile(
                                    item,
                                    firstTileFocus.takeIf { rowIndex == 0 && i == 0 && firstRow == HomeFirstRow.EXPLORE },
                                    onPlay, null, emptySet(), emptySet(), false
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item(key = "explore-shuffle-end") {
                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    OutlinedButton(onClick = shuffleToTop, modifier = Modifier.tvFocusHighlight()) {
                        Text("🎲 Shuffle feed")
                    }
                }
            }
        }

        item(key = "library") {
            Column {
                TvRowTitle("Library")
                CompositionLocalProvider(
                    androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides TvRowPivot
                ) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        // Lined-up videos lead the row while any exist.
                        if (hasQueue) {
                            item(key = "queue") {
                                QueueTile(
                                    (if (firstRow == HomeFirstRow.LIBRARY) Modifier.focusRequester(firstTileFocus)
                                    else Modifier).width(150.dp), onOpenQueue
                                )
                            }
                        }
                        item(key = "watchlist") {
                            WatchlistTile(
                                (if (!hasQueue && firstRow == HomeFirstRow.LIBRARY) Modifier.focusRequester(firstTileFocus)
                                else Modifier).width(150.dp), onOpenWatchlist
                            )
                        }
                        if (hasNetworkCatalogs) {
                            item(key = "network-catalogs") {
                                NetworkCatalogsTile(Modifier.width(150.dp), onOpenNetworkCatalogs)
                            }
                        }
                        if (hasWatchLater) {
                            item(key = "watch-later") {
                                WatchLaterTile(Modifier.width(150.dp), onOpenWatchLater)
                            }
                        }
                    }
                }
            }
        }
        if (channels.isNotEmpty()) item(key = "channels") {
            Column {
                TvRowTitle("Channels")
                CompositionLocalProvider(
                    androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides TvRowPivot
                ) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier.dpadHeldScrollThrottle(keys = DPAD_HORIZONTAL)
                    ) {
                        items(channels.size, key = { channels[it].id }) { i ->
                            ChannelTile(
                                channels[i],
                                isNew = channels[i].id in newBadges,
                                onOpen = onOpen,
                                modifier = Modifier.width(150.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class HomeFirstRow { NETWORK, KEEP_WATCHING, PODCASTS, EXPLORE, SHUFFLE, LIBRARY }

// One spelling per special tile: the phone grid and the TV row draw the same
// ones, and a repaint of one layout must not drift from the other.
@Composable
private fun SurpriseTile(modifier: Modifier = Modifier, onClick: () -> Unit) =
    SpecialTile("🎲", "Surprise me!", SurpriseTileCyan, modifier = modifier, onClick = onClick)

@Composable
private fun QueueTile(modifier: Modifier = Modifier, onClick: () -> Unit) =
    SpecialTile("📚", "Up next", QueueTilePurple, modifier = modifier, onClick = onClick)

@Composable
private fun WatchlistTile(modifier: Modifier = Modifier, onClick: () -> Unit) =
    SpecialTile("❤️", "Favorites", WatchlistTileTeal, modifier = modifier, onClick = onClick)

@Composable
private fun NetworkCatalogsTile(modifier: Modifier = Modifier, onClick: () -> Unit) =
    SpecialTile("📁", "Network shares", DownloadsTileTeal, modifier = modifier, source = SourceBadge.FOLDER, onClick = onClick)

@Composable
private fun WatchLaterTile(modifier: Modifier = Modifier, onClick: () -> Unit) =
    SpecialTile("🕒", "Watch later", WatchLaterTileTeal, modifier = modifier, onClick = onClick)

@Composable
internal fun PodcastTile(feed: PodcastFeed, cover: String?, modifier: Modifier = Modifier, onClick: () -> Unit) =
    ArtworkTile(title = feed.name, thumbnail = cover, fallback = "🎙️", source = SourceBadge.PODCAST,
        modifier = modifier, onClick = onClick)

@Composable
private fun TvRowTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
        ),
        modifier = Modifier.padding(start = 8.dp, top = 12.dp)
    )
}

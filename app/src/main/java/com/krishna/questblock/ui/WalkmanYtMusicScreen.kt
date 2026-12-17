package com.krishna.questblock.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.krishna.questblock.R
import com.krishna.questblock.data.RepeatMode
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.data.YtTrack
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin


// Main Walkman entry point + Home, Search, Library, Local, and Up Next Queue tabs.

@Composable
fun WalkmanYtMusicScreen(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        YtMusicEngine.ensureLoaded(ctx)
        if (YtMusicEngine.searchResults.isEmpty()) {
            val first = YtMusicEngine.INDIAN_MOODS.first()
            YtMusicEngine.loadMood(first.first, first.second)
        }
        if (YtMusicEngine.localTracks.isEmpty() && YtMusicEngine.hasAudioStoragePermission(ctx)) {
            YtMusicEngine.scanLocalAudio(ctx)
        }
    }

    var tab by remember { mutableStateOf(EchoTab.HOME) }
    var overlay by remember { mutableStateOf(if (SmarterPrefs.walkmanLockedAsPage) EchoOverlay.PLAYER else EchoOverlay.NONE) }
    var playlistPickerTrack by remember { mutableStateOf<YtTrack?>(null) }

    BackHandler(enabled = playlistPickerTrack != null || overlay != EchoOverlay.NONE || tab != EchoTab.HOME) {
        when {
            playlistPickerTrack != null -> playlistPickerTrack = null
            overlay == EchoOverlay.QUEUE -> overlay = EchoOverlay.PLAYER
            overlay != EchoOverlay.NONE -> overlay = EchoOverlay.NONE
            tab != EchoTab.HOME -> tab = EchoTab.HOME
        }
    }

    val walkmanPalette = remember(colors, YtMusicEngine.themeMode) {
        buildWalkmanPalette(colors, YtMusicEngine.themeMode)
    }
    CompositionLocalProvider(LocalWalkmanPalette provides walkmanPalette) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EchoBgDeep, EchoBg, EchoBg),
                ),
            ),
    ) {
        // Main Tab Content
        when (tab) {
            EchoTab.HOME -> EchoHomeTab(
                onExit = {
                    if (SmarterPrefs.walkmanLockedAsPage) {
                        Toast.makeText(ctx, "Walkman is locked. Turn LOCK off to exit.", Toast.LENGTH_SHORT).show()
                    } else {
                        onBack()
                    }
                },
                onOpenSettings = { overlay = EchoOverlay.SETTINGS },
                onOpenPlayer = { overlay = EchoOverlay.PLAYER },
                onAddToPlaylist = { playlistPickerTrack = it },
            )
            EchoTab.SEARCH -> EchoSearchTab(
                onOpenPlayer = { overlay = EchoOverlay.PLAYER },
                onAddToPlaylist = { playlistPickerTrack = it },
            )
            EchoTab.LIBRARY -> EchoLibraryTab(
                onOpenQueue = { overlay = EchoOverlay.QUEUE },
                onOpenPlayer = { overlay = EchoOverlay.PLAYER },
            )
            EchoTab.LOCAL -> EchoLocalTab(
                onOpenPlayer = { overlay = EchoOverlay.PLAYER },
                onAddToPlaylist = { playlistPickerTrack = it },
            )
        }

        // Bottom Floating Mini-Player + Enhanced Floating Pill Tab Bar (tap-leak guarded)
        if (overlay == EchoOverlay.NONE) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures {} }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, EchoBg.copy(alpha = 0.90f), EchoBg),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val cur = YtMusicEngine.currentTrack
                if (cur != null) {
                    EchoMiniPlayerBar(
                        track = cur,
                        onExpand = { overlay = EchoOverlay.PLAYER },
                    )
                }
                EchoFloatingTabBar(
                    activeTab = tab,
                    onSelect = { tab = it },
                )
            }
        }

        // Full-Screen Overlays (Player, Queue, Settings)
        when (overlay) {
            EchoOverlay.PLAYER -> EchoNowPlayingSheet(
                onCollapse = { overlay = EchoOverlay.NONE },
                onOpenSettings = { overlay = EchoOverlay.SETTINGS },
                onOpenQueue = { overlay = EchoOverlay.QUEUE },
                onAddToPlaylist = { playlistPickerTrack = it },
            )
            EchoOverlay.QUEUE -> EchoQueueScreen(
                onBack = { overlay = if (YtMusicEngine.currentTrack != null) EchoOverlay.PLAYER else EchoOverlay.NONE },
                onAddToPlaylist = { playlistPickerTrack = it },
            )
            EchoOverlay.SETTINGS -> WalkmanSettingsView(
                colors = colors,
                onBack = { overlay = EchoOverlay.NONE },
            )
            EchoOverlay.NONE -> Unit
        }

        // Add-to-Playlist Modal
        val pickTarget = playlistPickerTrack
        if (pickTarget != null) {
            EchoPlaylistPickerModal(
                track = pickTarget,
                onDismiss = { playlistPickerTrack = null },
            )
        }
    }
    }
}

// =========================================================================
// ECHO MUSIC HOME TAB
// =========================================================================
@Composable
private fun EchoHomeTab(
    onExit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlayer: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    val isLocked = SmarterPrefs.walkmanLockedAsPage
    val greeting = remember {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (h) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night"
        }
    }
    val bottomPad = if (YtMusicEngine.currentTrack != null) 178.dp else 98.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPad),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Echo Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EchoGlassIconButton(
                        icon = Icons.Rounded.ArrowBack,
                        contentDescription = "Home",
                        tint = if (isLocked) EchoMuted else EchoInk,
                        onClick = onExit,
                    )
                    Column {
                        Text(
                            text = greeting,
                            color = EchoInk,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (YtMusicEngine.isPlaying) EchoAccent else EchoMuted),
                            )
                            Text(
                                text = if (YtMusicEngine.isLoggedIn) "WM-YT · ${YtMusicEngine.accountLabel}" else "WALKMAN WM-YT · INDIA",
                                color = EchoMuted,
                                fontFamily = LcdMono,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    EchoGlassIconButton(
                        icon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = "Lock Walkman",
                        tint = if (isLocked) EchoAccent else EchoInk,
                        active = isLocked,
                        onClick = {
                            val ok = SmarterPrefs.setWalkmanLocked(ctx, !isLocked)
                            if (!ok) {
                                Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    ctx,
                                    if (!isLocked) "Walkman locked as launcher page" else "Walkman unlocked",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                    EchoGlassIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Walkman Settings",
                        onClick = onOpenSettings,
                    )
                }
            }
        }

        // Mood Pills Row (Echo segmented glass chips)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                YtMusicEngine.INDIAN_MOODS.forEach { (label, q) ->
                    val active = YtMusicEngine.activeMood == label
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) EchoAccentFill else EchoGlassFill)
                            .border(1.dp, if (active) EchoAccent else EchoGlassBorder, RoundedCornerShape(50))
                            .clickable { YtMusicEngine.loadMood(label, q) }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else EchoInk,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Recently Played Carousel
        if (YtMusicEngine.recent.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Jump back in",
                        color = EchoInk,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(YtMusicEngine.recent.take(10)) { idx, track ->
                            EchoSquareTrackCard(
                                track = track,
                                onClick = {
                                    YtMusicEngine.playFromList(ctx, YtMusicEngine.recent.toList(), idx)
                                    onOpenPlayer()
                                },
                            )
                        }
                    }
                }
            }
        }

        // Quick Picks Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Quick picks",
                        color = EchoInk,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (YtMusicEngine.isSearching) "Loading ${YtMusicEngine.activeMood}..." else "${YtMusicEngine.activeMood} · ${YtMusicEngine.searchResults.size} tracks",
                        color = EchoMuted,
                        fontSize = 12.sp,
                    )
                }
                if (YtMusicEngine.searchResults.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EchoAccentSoft)
                            .border(1.dp, EchoAccent.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .clickable {
                                YtMusicEngine.playFromList(ctx, YtMusicEngine.searchResults.toList(), 0)
                                onOpenPlayer()
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text("Play all", color = EchoAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (YtMusicEngine.isSearching && YtMusicEngine.searchResults.isEmpty()) {
            item {
                EchoGlassCard {
                    Text(
                        text = "Fetching tracks from YouTube Music...",
                        color = EchoMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        itemsIndexed(YtMusicEngine.searchResults) { idx, t ->
            EchoTrackRow(
                track = t,
                isActive = YtMusicEngine.currentTrack?.id == t.id,
                isSaved = YtMusicEngine.isDownloaded(ctx, t.id),
                dlPct = YtMusicEngine.downloadingIds[t.id],
                onPlay = {
                    YtMusicEngine.playWithRadio(ctx, t, fallbackList = YtMusicEngine.searchResults.toList())
                    onOpenPlayer()
                },
                onAddPlaylist = { onAddToPlaylist(t) },
                onDownload = { YtMusicEngine.downloadTrack(ctx, t) },
            )
        }
    }
}

// =========================================================================
// ECHO MUSIC SEARCH TAB
// =========================================================================
@Composable
private fun EchoSearchTab(
    onOpenPlayer: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val bottomPad = if (YtMusicEngine.currentTrack != null) 178.dp else 98.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Search",
            color = EchoInk,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )

        // Echo Glass Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(EchoGlassFill)
                .border(1.dp, EchoGlassBorder, RoundedCornerShape(28.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = EchoMuted, modifier = Modifier.size(20.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text("Songs, artists, Bollywood, lo-fi...", color = EchoMuted, fontSize = 14.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = EchoInk, fontSize = 14.sp),
                    cursorBrush = SolidColor(EchoAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { YtMusicEngine.search(query) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = EchoMuted,
                    modifier = Modifier.size(18.dp).clickable { query = "" },
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(EchoAccentFill)
                    .clickable { YtMusicEngine.search(query) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Go", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Quick Mood Chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YtMusicEngine.INDIAN_MOODS.forEach { (label, q) ->
                val active = YtMusicEngine.activeMood == label
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) EchoAccentFill else EchoGlassFill)
                        .border(1.dp, if (active) EchoAccent else EchoGlassBorder, RoundedCornerShape(50))
                        .clickable {
                            query = q
                            YtMusicEngine.loadMood(label, q)
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(label, color = if (active) Color.White else EchoInk, fontSize = 12.sp)
                }
            }
        }

        if (YtMusicEngine.isSearching) {
            Text("Searching YouTube Music...", color = EchoMuted, fontSize = 12.sp)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(YtMusicEngine.searchResults) { idx, t ->
                EchoTrackRow(
                    track = t,
                    isActive = YtMusicEngine.currentTrack?.id == t.id,
                    isSaved = YtMusicEngine.isDownloaded(ctx, t.id),
                    dlPct = YtMusicEngine.downloadingIds[t.id],
                    onPlay = {
                        YtMusicEngine.playWithRadio(ctx, t, fallbackList = YtMusicEngine.searchResults.toList())
                        onOpenPlayer()
                    },
                    onAddPlaylist = { onAddToPlaylist(t) },
                    onDownload = { YtMusicEngine.downloadTrack(ctx, t) },
                )
            }
        }
    }
}

// =========================================================================
// ECHO MUSIC LIBRARY TAB (Liked, Queue, Custom Playlists)
// =========================================================================
@Composable
private fun EchoLibraryTab(
    onOpenQueue: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var openPlaylistId by remember { mutableStateOf<String?>(null) }
    val bottomPad = if (YtMusicEngine.currentTrack != null) 178.dp else 98.dp

    BackHandler(enabled = openPlaylistId != null) {
        openPlaylistId = null
    }

    val activePlaylist = YtMusicEngine.playlists.firstOrNull { it.id == openPlaylistId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (activePlaylist != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EchoGlassIconButton(Icons.Rounded.ArrowBack, "Back") { openPlaylistId = null }
                    Column {
                        Text(activePlaylist.name, color = EchoInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(pluralTracks(activePlaylist.tracks.size), color = EchoMuted, fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EchoGlassIconButton(
                        icon = Icons.Rounded.PlayArrow,
                        contentDescription = "Play all",
                        tint = Color.White,
                        active = true,
                        onClick = {
                            if (activePlaylist.tracks.isNotEmpty()) {
                                YtMusicEngine.playFromList(ctx, activePlaylist.tracks, 0)
                                onOpenPlayer()
                            }
                        },
                    )
                    EchoGlassIconButton(
                        icon = Icons.Rounded.Delete,
                        contentDescription = "Delete playlist",
                        tint = EchoAccent,
                        onClick = {
                            YtMusicEngine.deletePlaylist(ctx, activePlaylist.id)
                            openPlaylistId = null
                        },
                    )
                }
            }

            if (activePlaylist.tracks.isEmpty()) {
                EchoGlassCard {
                    Text(
                        "Empty playlist. Tap + on any track in Home, Search, or Local to add songs.",
                        color = EchoMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = bottomPad),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(activePlaylist.tracks) { idx, t ->
                        EchoTrackRow(
                            track = t,
                            isActive = YtMusicEngine.currentTrack?.id == t.id,
                            isSaved = true,
                            dlPct = null,
                            showAddPlaylist = false,
                            customTrailingIcon = Icons.Rounded.Delete,
                            onPlay = {
                                YtMusicEngine.playFromList(ctx, activePlaylist.tracks, idx)
                                onOpenPlayer()
                            },
                            onAddPlaylist = {},
                            onDownload = { YtMusicEngine.removeTrackFromPlaylist(ctx, activePlaylist.id, t.id) },
                        )
                    }
                }
            }
        } else {
            Text("Library", color = EchoInk, fontFamily = FontFamily.Serif, fontSize = 26.sp, fontWeight = FontWeight.Bold)

            // Quick Smart Cards: Liked Songs & Current Queue
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EchoGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (YtMusicEngine.liked.isNotEmpty()) {
                                YtMusicEngine.playFromList(ctx, YtMusicEngine.liked.toList(), 0)
                                onOpenPlayer()
                            } else {
                                Toast.makeText(ctx, "No liked songs yet", Toast.LENGTH_SHORT).show()
                            }
                        },
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Liked Songs", color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(pluralTracks(YtMusicEngine.liked.size), color = EchoMuted, fontSize = 12.sp)
                }
                EchoGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenQueue),
                ) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = EchoInk, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Up Next", color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("${YtMusicEngine.queue.size} in queue", color = EchoMuted, fontSize = 12.sp)
                }
            }

            // Create New Playlist Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(EchoGlassFill)
                    .border(1.dp, EchoGlassBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (newName.isEmpty()) Text("Create new playlist...", color = EchoMuted, fontSize = 13.sp)
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = EchoInk, fontSize = 14.sp),
                        cursorBrush = SolidColor(EchoAccent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EchoAccent)
                        .clickable {
                            if (YtMusicEngine.createPlaylist(ctx, newName) != null) newName = ""
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("Create", color = EchoBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (YtMusicEngine.downloadingTracks.isNotEmpty()) {
                    item(key = "active_downloads_card") {
                        EchoGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(EchoAccentSoft),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Download,
                                                contentDescription = null,
                                                tint = EchoAccent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                "Downloading",
                                                color = EchoInk,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                "${pluralTracks(YtMusicEngine.downloadingTracks.size)} in progress",
                                                color = EchoMuted,
                                                fontSize = 12.sp,
                                            )
                                        }
                                    }
                                    Text(
                                        "Live",
                                        color = EchoAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                YtMusicEngine.downloadingTracks.forEach { dt ->
                                    val pct = (YtMusicEngine.downloadingIds[dt.id] ?: 0).coerceIn(0, 100)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    dt.title,
                                                    color = EchoInk,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    "${dt.artist} · $pct%",
                                                    color = EchoMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(EchoAccentSoft)
                                                    .clickable { YtMusicEngine.cancelDownload(dt.id) },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Cancel download",
                                                    tint = EchoInk,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(EchoGlassBorder),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(EchoAccent),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                itemsIndexed(YtMusicEngine.playlists) { _, pl ->
                    EchoGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openPlaylistId = pl.id },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val isNovelPl = pl.name.contains("novel", ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(EchoAccentSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isNovelPl) {
                                        Image(
                                            painter = painterResource(id = R.drawable.walkman_cover_novel),
                                            contentDescription = pl.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else if (pl.name.equals("Downloads", ignoreCase = true)) {
                                        Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(22.dp))
                                    } else {
                                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Column {
                                    Text(pl.name, color = EchoInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(pluralTracks(pl.tracks.size), color = EchoMuted, fontSize = 12.sp)
                                }
                            }
                            Text("Open", color = EchoAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// ECHO MUSIC LOCAL STORAGE TAB (MediaStore + Offline Downloads + Permission)
// =========================================================================
@Composable
private fun EchoLocalTab(
    onOpenPlayer: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    val mb = YtMusicEngine.downloadsTotalBytes(ctx) / (1024f * 1024f)
    var hasStoragePerm by remember { mutableStateOf(YtMusicEngine.hasAudioStoragePermission(ctx)) }
    var askedOnce by remember { mutableStateOf(false) }
    val bottomPad = if (YtMusicEngine.currentTrack != null) 178.dp else 98.dp

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                val nowGranted = YtMusicEngine.hasAudioStoragePermission(ctx)
                if (nowGranted && !hasStoragePerm) {
                    YtMusicEngine.scanLocalAudio(ctx)
                }
                hasStoragePerm = nowGranted
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasStoragePerm = granted || YtMusicEngine.hasAudioStoragePermission(ctx)
        if (hasStoragePerm) {
            Toast.makeText(ctx, "Audio storage access granted", Toast.LENGTH_SHORT).show()
            YtMusicEngine.scanLocalAudio(ctx)
        } else {
            Toast.makeText(ctx, "Storage permission needed to read local audio", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasStoragePerm && !askedOnce) {
            askedOnce = true
            storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Local & Offline", color = EchoInk, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${YtMusicEngine.localTracks.size} tracks · %.1f MB cached".format(mb),
                    color = EchoMuted,
                    fontSize = 12.sp,
                )
            }
            EchoGlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Rescan local audio",
                onClick = {
                    if (!YtMusicEngine.hasAudioStoragePermission(ctx)) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    } else {
                        YtMusicEngine.scanLocalAudio(ctx)
                    }
                },
            )
        }

        if (!hasStoragePerm) {
            EchoGlassCard {
                Text("Storage permission needed", color = EchoInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Allow audio storage access so Echo Walkman can scan MP3, M4A, and WAV tracks on your phone.",
                    color = EchoMuted,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EchoPillButton("Allow Storage", true, Modifier.weight(1f)) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    }
                    EchoPillButton("App Settings", false, Modifier.weight(1f)) {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
                            )
                        }
                    }
                }
            }
        }

        if (YtMusicEngine.localTracks.isEmpty()) {
            EchoGlassCard {
                Text(
                    "No local audio found yet. Download tracks or allow audio storage permission.",
                    color = EchoMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = bottomPad),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(YtMusicEngine.localTracks) { idx, t ->
                    val isOfflineDl = t.album == "OFFLINE DL"
                    EchoTrackRow(
                        track = t,
                        isActive = YtMusicEngine.currentTrack?.id == t.id,
                        isSaved = true,
                        dlPct = null,
                        customTrailingIcon = if (isOfflineDl) Icons.Rounded.Delete else Icons.Rounded.Folder,
                        onPlay = {
                            YtMusicEngine.playFromList(ctx, YtMusicEngine.localTracks.toList(), idx)
                            onOpenPlayer()
                        },
                        onAddPlaylist = { onAddToPlaylist(t) },
                        onDownload = {
                            if (isOfflineDl) YtMusicEngine.deleteDownload(ctx, t.id)
                        },
                    )
                }
            }
        }
    }
}

// =========================================================================

// ECHO MUSIC QUEUE SCREEN
// =========================================================================
@Composable
private fun EchoQueueScreen(
    onBack: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EchoBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EchoGlassIconButton(Icons.Rounded.ArrowBack, "Back", onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text("Up Next", color = EchoInk, fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                val qSub = if (YtMusicEngine.isLoadingRadio) {
                    "Fetching YT Music Radio recommendations..."
                } else {
                    "${YtMusicEngine.queueSourceLabel} · ${pluralTracks(YtMusicEngine.queue.size)}"
                }
                Text(qSub, color = EchoMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(EchoAccent)
                    .clickable { YtMusicEngine.loadRadioForCurrent() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (YtMusicEngine.isLoadingRadio) "..." else "Radio +",
                    color = EchoBg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (YtMusicEngine.queue.isEmpty()) {
            EchoGlassCard {
                Text(
                    "Queue is empty.",
                    color = EchoMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(YtMusicEngine.queue) { idx, t ->
                    EchoTrackRow(
                        track = t,
                        isActive = idx == YtMusicEngine.currentIndex,
                        isSaved = false,
                        dlPct = null,
                        customTrailingIcon = Icons.Rounded.Close,
                        onPlay = {
                            YtMusicEngine.playFromList(ctx, YtMusicEngine.queue.toList(), idx)
                            onBack()
                        },
                        onAddPlaylist = { onAddToPlaylist(t) },
                        onDownload = { YtMusicEngine.removeFromQueue(idx) },
                    )
                }
            }
        }
    }
}

// =========================================================================
// REUSABLE ECHO WALKMAN SETTINGS VIEW (Compatible with SmarterSettingsScreen)

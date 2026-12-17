package com.krishna.questblock.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.krishna.questblock.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.data.YtTrack
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

private enum class WalkmanPage { PLAYER, SEARCH, LOCAL, PLAYLISTS, QUEUE, SETTINGS }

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
        if (YtMusicEngine.localTracks.isEmpty()) {
            YtMusicEngine.scanLocalAudio(ctx)
        }
    }

    var page by remember { mutableStateOf(WalkmanPage.PLAYER) }
    var playlistPickerTrack by remember { mutableStateOf<YtTrack?>(null) }

    BackHandler(enabled = playlistPickerTrack != null || page != WalkmanPage.PLAYER) {
        if (playlistPickerTrack != null) {
            playlistPickerTrack = null
        } else {
            page = WalkmanPage.PLAYER
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        when (page) {
            WalkmanPage.PLAYER -> WalkmanPlayerPage(
                colors = colors,
                onBack = {
                    if (SmarterPrefs.walkmanLockedAsPage) {
                        Toast.makeText(ctx, "Walkman is locked. Turn LOCK off to exit.", Toast.LENGTH_SHORT).show()
                    } else {
                        onBack()
                    }
                },
                onOpenSettings = { page = WalkmanPage.SETTINGS },
                onOpenSearch = { page = WalkmanPage.SEARCH },
                onOpenLocal = { page = WalkmanPage.LOCAL },
                onOpenPlaylists = { page = WalkmanPage.PLAYLISTS },
                onOpenQueue = { page = WalkmanPage.QUEUE },
                onAddToPlaylist = { t -> playlistPickerTrack = t },
            )
            WalkmanPage.SEARCH -> WalkmanSearchPage(
                colors = colors,
                onBack = { page = WalkmanPage.PLAYER },
                onAddToPlaylist = { t -> playlistPickerTrack = t },
            )
            WalkmanPage.LOCAL -> WalkmanLocalPage(
                colors = colors,
                onBack = { page = WalkmanPage.PLAYER },
                onAddToPlaylist = { t -> playlistPickerTrack = t },
            )
            WalkmanPage.PLAYLISTS -> WalkmanPlaylistsPage(
                colors = colors,
                onBack = { page = WalkmanPage.PLAYER },
            )
            WalkmanPage.QUEUE -> WalkmanQueuePage(
                colors = colors,
                onBack = { page = WalkmanPage.PLAYER },
                onAddToPlaylist = { t -> playlistPickerTrack = t },
            )
            WalkmanPage.SETTINGS -> WalkmanSettingsView(
                colors = colors,
                onBack = { page = WalkmanPage.PLAYER },
            )
        }

        val pickTarget = playlistPickerTrack
        if (pickTarget != null) {
            PlaylistPickerModal(
                track = pickTarget,
                colors = colors,
                onDismiss = { playlistPickerTrack = null },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WalkmanPlayerPage(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLocal: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    var vuTick by remember { mutableIntStateOf(0) }
    var artBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var tapeMenuOpen by remember { mutableStateOf(false) }
    var forceGenCover by remember { mutableStateOf(false) }

    BackHandler(enabled = tapeMenuOpen) {
        tapeMenuOpen = false
    }

    val track = YtMusicEngine.currentTrack
    LaunchedEffect(track?.thumbnailUrl, track?.id) {
        forceGenCover = false
        artBitmap = if (track != null && track.thumbnailUrl.isNotBlank()) {
            YtMusicEngine.loadBitmap(track.thumbnailUrl)
        } else null
    }
    LaunchedEffect(YtMusicEngine.isPlaying) {
        while (YtMusicEngine.isPlaying) {
            vuTick += 1
            delay(110L)
        }
    }

    val isLocked = SmarterPrefs.walkmanLockedAsPage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // CLEAN TOP BAR with small Settings icon on top right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.ink)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isLocked) "LOCKED" else "< HOME",
                color = if (isLocked) colors.muted else colors.ink,
                fontFamily = LcdMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onBack),
            )
            Text(
                "WALKMAN",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (isLocked) "LOCK:ON" else "LOCK",
                    color = if (isLocked) colors.pillFg else colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(if (isLocked) colors.pillBg else Color.Transparent)
                        .border(1.dp, colors.ink)
                        .clickable {
                            SmarterPrefs.setWalkmanLocked(ctx, !isLocked)
                            Toast.makeText(
                                ctx,
                                if (!isLocked) "Walkman locked as launcher page" else "Walkman unlocked",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Walkman settings",
                    tint = colors.ink,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onOpenSettings),
                )
            }
        }

        // ALBUM ART LCD FRAME (long-press cover for Sleep Timer, Speed, AI/Procedural Cover)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.5.dp, colors.ink)
                .background(colors.surface)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { tapeMenuOpen = true },
                ),
        ) {
            val bmp = artBitmap
            val isLowResOrMissing = bmp == null || bmp.width < 220 || bmp.height < 220
            val useInbuiltCover = forceGenCover || (YtMusicEngine.autoGenCover && isLowResOrMissing)
            val monoMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
            if (useInbuiltCover && track != null) {
                val coverRes = resolveInbuiltCoverRes("${track.title}|${track.artist}", YtMusicEngine.coverStyleIndex)
                Image(
                    painter = painterResource(id = coverRes),
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = if (YtMusicEngine.lcdArtTint) ColorFilter.colorMatrix(monoMatrix) else null,
                    modifier = Modifier.fillMaxSize(),
                )
                if (YtMusicEngine.lcdArtTint) {
                    Box(Modifier.fillMaxSize().background(colors.bg.copy(alpha = 0.34f)))
                }
            } else if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = track?.title ?: "Album art",
                    contentScale = ContentScale.Crop,
                    colorFilter = if (YtMusicEngine.lcdArtTint) ColorFilter.colorMatrix(monoMatrix) else null,
                    modifier = Modifier.fillMaxSize(),
                )
                if (YtMusicEngine.lcdArtTint) {
                    Box(Modifier.fillMaxSize().background(colors.bg.copy(alpha = 0.44f)))
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        if (track == null) "NO TAPE LOADED" else "WALKMAN",
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (track == null) "OPEN SEARCH, LOCAL, OR LISTS" else YtMusicEngine.statusText,
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Status strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(colors.bg.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val sleepLabel = when {
                    YtMusicEngine.sleepEndOfTrack -> " · SLP:EOT"
                    YtMusicEngine.sleepTimerRemainingSec > 0 -> " · SLP:%02d:%02d".format(
                        YtMusicEngine.sleepTimerRemainingSec / 60,
                        YtMusicEngine.sleepTimerRemainingSec % 60,
                    )
                    else -> ""
                }
                Text(YtMusicEngine.statusText + sleepLabel, color = colors.ink, fontFamily = LcdMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (YtMusicEngine.lcdArtTint) "LCD ART" else "COLOR",
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .border(1.dp, colors.border)
                            .clickable { YtMusicEngine.toggleLcdArt(ctx) }
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                    val counter = if (YtMusicEngine.queue.isEmpty() || YtMusicEngine.currentIndex < 0) "00/00"
                    else "%02d/%02d".format(YtMusicEngine.currentIndex + 1, YtMusicEngine.queue.size)
                    Text(counter, color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Bottom track bar inside frame
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(colors.bg.copy(alpha = 0.90f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track?.title ?: "Walkman YT Music",
                            color = colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            track?.let { t ->
                                if (t.localUri.isNotBlank()) "${t.artist} · LOCAL"
                                else if (t.album.isNotBlank()) "${t.artist} · ${t.album}" else t.artist
                            } ?: "India picks · local · playlists",
                            color = colors.muted,
                            fontFamily = LcdMono,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (track != null) {
                        val liked = YtMusicEngine.isLiked(track.id)
                        Text(
                            if (liked) "LIKED" else "LIKE",
                            color = if (liked) colors.pillFg else colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(if (liked) colors.pillBg else Color.Transparent)
                                .border(1.dp, colors.ink)
                                .clickable { YtMusicEngine.toggleLike(ctx, track) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                        Text(
                            "+PL",
                            color = colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .border(1.dp, colors.ink)
                                .clickable { onAddToPlaylist(track) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                        if (track.localUri.isBlank()) {
                            val saved = YtMusicEngine.isDownloaded(ctx, track.id)
                            val dlPct = YtMusicEngine.downloadingIds[track.id]
                            Text(
                                when {
                                    dlPct != null -> "$dlPct%"
                                    saved -> "OK"
                                    else -> "DL"
                                },
                                color = if (saved) colors.pillFg else colors.ink,
                                fontFamily = LcdMono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(if (saved) colors.pillBg else Color.Transparent)
                                    .border(1.dp, colors.ink)
                                    .clickable { if (!saved && dlPct == null) YtMusicEngine.downloadTrack(ctx, track) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                YtMusicEngine.errorText?.let { err ->
                    Spacer(Modifier.height(4.dp))
                    Text(err, color = colors.ink, fontFamily = LcdMono, fontSize = 9.sp, maxLines = 2)
                }
            }
        }

        // VU METER + VOLUME
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .border(1.dp, colors.border)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("VU", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.weight(1f).height(18.dp)) {
                val bars = 16
                val gap = 3.dp.toPx()
                val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                for (i in 0 until bars) {
                    val lv = if (YtMusicEngine.isPlaying) (0.22f + 0.75f * abs(sin(vuTick * 0.55 + i * 0.72))).toFloat() else 0.12f
                    val h = size.height * lv
                    drawRect(colors.ink, Offset(i * (bw + gap), size.height - h), Size(bw, h))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                WalkmanMiniKey("-", colors) { YtMusicEngine.adjustVolume(ctx, -1) }
                Text("VOL", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                WalkmanMiniKey("+", colors) { YtMusicEngine.adjustVolume(ctx, 1) }
            }
        }

        // SEEKBAR + SHUFFLE / REPEAT
        Column(modifier = Modifier.fillMaxWidth()) {
            val dur = YtMusicEngine.durationMs.coerceAtLeast(1000L)
            val pos = YtMusicEngine.positionMs.coerceIn(0L, dur)
            Slider(
                value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                onValueChange = { f -> YtMusicEngine.seekTo((f * dur).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = colors.ink,
                    activeTrackColor = colors.ink,
                    inactiveTrackColor = colors.border,
                ),
                modifier = Modifier.fillMaxWidth().height(24.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(formatMs(pos), color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (YtMusicEngine.shuffleEnabled) "SHF:ON" else "SHF",
                        color = if (YtMusicEngine.shuffleEnabled) colors.pillFg else colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(if (YtMusicEngine.shuffleEnabled) colors.pillBg else Color.Transparent)
                            .border(1.dp, colors.border)
                            .clickable { YtMusicEngine.toggleShuffle() }
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                    Text(
                        "RPT:${YtMusicEngine.repeatMode.name}",
                        color = if (YtMusicEngine.repeatMode.name != "OFF") colors.pillFg else colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(if (YtMusicEngine.repeatMode.name != "OFF") colors.pillBg else Color.Transparent)
                            .border(1.dp, colors.border)
                            .clickable { YtMusicEngine.cycleRepeat() }
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                Text(formatMs(dur), color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
            }
        }

        // 5-KEY MECHANICAL TRANSPORT
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WalkmanKey("PREV", false, colors, Modifier.weight(1f)) { YtMusicEngine.prev(ctx) }
            WalkmanKey("-10S", false, colors, Modifier.weight(1f)) { YtMusicEngine.skipBy(-10_000L) }
            WalkmanKey(
                when {
                    YtMusicEngine.isBuffering -> "..."
                    YtMusicEngine.isPlaying -> "PAUSE"
                    else -> "PLAY"
                },
                true,
                colors,
                Modifier.weight(1.4f),
            ) { YtMusicEngine.togglePlayPause(ctx) }
            WalkmanKey("+10S", false, colors, Modifier.weight(1f)) { YtMusicEngine.skipBy(10_000L) }
            WalkmanKey("NEXT", false, colors, Modifier.weight(1f)) { YtMusicEngine.next(ctx) }
        }

        // CLEAN 4-PAGE NAV BAR (Search / Local / Playlists / Queue — Settings is on top!)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WalkmanNavKey("SEARCH", colors, Modifier.weight(1f), onOpenSearch)
            WalkmanNavKey("LOCAL", colors, Modifier.weight(1f), onOpenLocal)
            WalkmanNavKey("LISTS", colors, Modifier.weight(1f), onOpenPlaylists)
            WalkmanNavKey("QUEUE", colors, Modifier.weight(1f), onOpenQueue)
        }
    }

    if (tapeMenuOpen) {
        TapeCoverMenuModal(
            track = track,
            colors = colors,
            forceGenCover = forceGenCover,
            onSetForceGen = { forceGenCover = it },
            onAddToPlaylist = {
                tapeMenuOpen = false
                if (track != null) onAddToPlaylist(track)
            },
            onDismiss = { tapeMenuOpen = false },
        )
    }
}

// =========================================================================
// SEPARATE FULL PAGE: SEARCH (INDIA PICKS)
// =========================================================================
@Composable
private fun WalkmanSearchPage(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LcdBackHeader(title = "Search · India Picks", colors = colors, onBack = onBack)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .border(1.5.dp, colors.ink)
                    .background(colors.surface)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) Text("Search songs, Arijit, Punjabi...", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp),
                    cursorBrush = SolidColor(colors.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { YtMusicEngine.search(query) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            WalkmanKey("GO", true, colors, Modifier.height(40.dp)) { YtMusicEngine.search(query) }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            YtMusicEngine.INDIAN_MOODS.forEach { (label, q) ->
                val active = YtMusicEngine.activeMood == label
                Text(
                    label.uppercase(),
                    color = if (active) colors.pillFg else colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(if (active) colors.pillBg else colors.surface)
                        .border(1.dp, colors.ink)
                        .clickable { YtMusicEngine.loadMood(label, q) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }

        if (YtMusicEngine.isSearching) {
            Text("FETCHING TRACKS FROM YT MUSIC (IN)...", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(YtMusicEngine.searchResults) { idx, t ->
                WalkmanTrackRow(
                    track = t,
                    colors = colors,
                    isSaved = YtMusicEngine.isDownloaded(ctx, t.id),
                    dlPct = YtMusicEngine.downloadingIds[t.id],
                    onPlay = {
                        YtMusicEngine.playFromList(ctx, YtMusicEngine.searchResults.toList(), idx)
                        onBack()
                    },
                    onAddPlaylist = { onAddToPlaylist(t) },
                    onDownload = { YtMusicEngine.downloadTrack(ctx, t) },
                )
            }
        }
    }
}

// =========================================================================
// SEPARATE FULL PAGE: LOCAL STORAGE (MediaStore + offline ytm_downloads/)
// =========================================================================
@Composable
private fun WalkmanLocalPage(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    val mb = YtMusicEngine.downloadsTotalBytes(ctx) / (1024f * 1024f)
    var hasStoragePerm by remember { mutableStateOf(YtMusicEngine.hasAudioStoragePermission(ctx)) }
    var askedOnce by remember { mutableStateOf(false) }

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
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LcdBackHeader(title = "Local Storage", colors = colors, onBack = onBack)

        if (!hasStoragePerm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, colors.ink)
                    .background(colors.surface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "STORAGE PERMISSION REQUIRED",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Allow audio storage access so Walkman can scan MP3, M4A, and WAV files on your device.",
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 9.sp,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WalkmanKey("ALLOW STORAGE", true, colors, Modifier.weight(1f).height(36.dp)) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    }
                    WalkmanKey("APP SETTINGS", false, colors, Modifier.weight(1f).height(36.dp)) {
                        runCatching {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.border).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${YtMusicEngine.localTracks.size} LOCAL & OFFLINE TRACKS", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Offline cache: %.1f MB · ytm_downloads/".format(mb), color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
            }
            WalkmanNavKey(if (YtMusicEngine.isScanningLocal) "..." else "RESCAN", colors) {
                if (!YtMusicEngine.hasAudioStoragePermission(ctx)) {
                    storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                } else {
                    YtMusicEngine.scanLocalAudio(ctx)
                }
            }
        }

        if (YtMusicEngine.localTracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f).border(1.dp, colors.border), contentAlignment = Alignment.Center) {
                Text("No local audio found. Download songs or allow audio access.", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(YtMusicEngine.localTracks) { idx, t ->
                    val isOfflineDl = t.album == "OFFLINE DL"
                    WalkmanTrackRow(
                        track = t,
                        colors = colors,
                        isSaved = true,
                        dlPct = null,
                        rightLabel = if (isOfflineDl) "DEL" else "LOC",
                        onPlay = {
                            YtMusicEngine.playFromList(ctx, YtMusicEngine.localTracks.toList(), idx)
                            onBack()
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
// SEPARATE FULL PAGE: CUSTOM PLAYLISTS
// =========================================================================
@Composable
private fun WalkmanPlaylistsPage(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var openPlaylistId by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = openPlaylistId != null) {
        openPlaylistId = null
    }

    val activePlaylist = YtMusicEngine.playlists.firstOrNull { it.id == openPlaylistId }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (activePlaylist != null) {
            LcdBackHeader(title = activePlaylist.name, colors = colors, onBack = { openPlaylistId = null })
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WalkmanKey("PLAY ALL (${activePlaylist.tracks.size})", true, colors, Modifier.weight(1f).height(38.dp)) {
                    if (activePlaylist.tracks.isNotEmpty()) {
                        YtMusicEngine.playFromList(ctx, activePlaylist.tracks, 0)
                        onBack()
                    }
                }
                WalkmanKey("DELETE", false, colors, Modifier.height(38.dp)) {
                    YtMusicEngine.deletePlaylist(ctx, activePlaylist.id)
                    openPlaylistId = null
                }
            }
            if (activePlaylist.tracks.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f).border(1.dp, colors.border), contentAlignment = Alignment.Center) {
                    Text("Empty playlist. Tap +PL on any Search or Local song.", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(activePlaylist.tracks) { idx, t ->
                        WalkmanTrackRow(
                            track = t,
                            colors = colors,
                            isSaved = t.localUri.isNotBlank() || YtMusicEngine.isDownloaded(ctx, t.id),
                            dlPct = null,
                            rightLabel = "RM",
                            showPlusPl = false,
                            onPlay = {
                                YtMusicEngine.playFromList(ctx, activePlaylist.tracks, idx)
                                onBack()
                            },
                            onAddPlaylist = {},
                            onDownload = { YtMusicEngine.removeTrackFromPlaylist(ctx, activePlaylist.id, t.id) },
                        )
                    }
                }
            }
        } else {
            LcdBackHeader(title = "Playlists", colors = colors, onBack = onBack)

            // Create new playlist row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.weight(1f).height(40.dp).border(1.5.dp, colors.ink).background(colors.surface).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (newName.isEmpty()) Text("New playlist name...", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp),
                        cursorBrush = SolidColor(colors.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                WalkmanKey("ADD", true, colors, Modifier.height(40.dp)) {
                    if (YtMusicEngine.createPlaylist(ctx, newName) != null) newName = ""
                }
            }

            // Built-in Liked shortcut row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, colors.ink)
                    .background(colors.surface)
                    .clickable {
                        if (YtMusicEngine.liked.isNotEmpty()) {
                            YtMusicEngine.playFromList(ctx, YtMusicEngine.liked.toList(), 0)
                            onBack()
                        }
                    }
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Liked Songs", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("${YtMusicEngine.liked.size} tracks · tap to play", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                }
                Text("PLAY", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(YtMusicEngine.playlists) { _, pl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.border)
                            .background(colors.surface)
                            .clickable { openPlaylistId = pl.id }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${pl.tracks.size} tracks", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                        }
                        Text("OPEN >", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =========================================================================
// SEPARATE FULL PAGE: QUEUE
// =========================================================================
@Composable
private fun WalkmanQueuePage(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LcdBackHeader(title = "Queue (${YtMusicEngine.queue.size})", colors = colors, onBack = onBack)
        if (YtMusicEngine.queue.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f).border(1.dp, colors.border), contentAlignment = Alignment.Center) {
                Text("Queue is empty.", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(YtMusicEngine.queue) { idx, t ->
                    val active = idx == YtMusicEngine.currentIndex
                    WalkmanTrackRow(
                        track = if (active) t.copy(title = "> ${t.title}") else t,
                        colors = colors,
                        isSaved = active,
                        dlPct = null,
                        rightLabel = "RM",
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
// REUSABLE WALKMAN SETTINGS PAGE (InnerTube Cookie Paste + WebView + Lock + Home Hide)
// Reachable from BOTH SmarterSettingsScreen -> Walkman YT Music AND Walkman top-bar icon
// =========================================================================
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WalkmanSettingsView(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { YtMusicEngine.ensureLoaded(ctx) }
    var cookieDraft by remember { mutableStateOf("") }
    var showWebView by remember { mutableStateOf(false) }
    var hasStoragePerm by remember { mutableStateOf(YtMusicEngine.hasAudioStoragePermission(ctx)) }
    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasStoragePerm = granted || YtMusicEngine.hasAudioStoragePermission(ctx)
        if (hasStoragePerm) {
            Toast.makeText(ctx, "Audio storage access granted", Toast.LENGTH_SHORT).show()
            YtMusicEngine.scanLocalAudio(ctx)
        } else {
            Toast.makeText(ctx, "Storage permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = showWebView) {
        showWebView = false
    }

    if (showWebView) {
        Column(modifier = Modifier.fillMaxSize().background(colors.bg).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LcdBackHeader(title = "InnerTube WebView Login", colors = colors, onBack = { showWebView = false })
            WalkmanKey("SAVE SESSION COOKIES", true, colors, Modifier.fillMaxWidth().height(40.dp)) {
                val c = runCatching { CookieManager.getInstance().getCookie("https://music.youtube.com") ?: "" }.getOrDefault("")
                if (YtMusicEngine.saveLoginCookies(ctx, c, "WEBVIEW AUTH")) {
                    Toast.makeText(ctx, "InnerTube cookies saved", Toast.LENGTH_SHORT).show()
                    showWebView = false
                } else {
                    Toast.makeText(ctx, "Sign in on music.youtube.com first", Toast.LENGTH_SHORT).show()
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f).border(1.5.dp, colors.ink)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (url != null && url.contains("music.youtube.com")) {
                                        val c = CookieManager.getInstance().getCookie("https://music.youtube.com") ?: ""
                                        if (c.contains("SAPISID=") || c.contains("__Secure-3PAPISID=")) {
                                            YtMusicEngine.saveLoginCookies(context, c, "WEBVIEW AUTH")
                                        }
                                    }
                                }
                            }
                            loadUrl("https://accounts.google.com/ServiceLogin?continue=https://music.youtube.com")
                        }
                    },
                )
            }
        }
        return
    }

    val mb = YtMusicEngine.downloadsTotalBytes(ctx) / (1024f * 1024f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LcdBackHeader(title = "Walkman Settings", colors = colors, onBack = onBack)

        LcdFrameBox(colors) {
            Text("HOME & LAUNCHER", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show Walkman on Home", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Turn off to hide Walkman app tile", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                }
                LcdToggleBadge(
                    if (SmarterPrefs.walkmanShowOnHome) "ON" else "OFF",
                    SmarterPrefs.walkmanShowOnHome,
                    colors,
                    {
                        val ok = SmarterPrefs.setWalkmanShowHome(ctx, !SmarterPrefs.walkmanShowOnHome)
                        if (!ok) {
                            Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lock as Launcher Page", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Keep Walkman active as your Home", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                }
                LcdToggleBadge(
                    if (SmarterPrefs.walkmanLockedAsPage) "ON" else "OFF",
                    SmarterPrefs.walkmanLockedAsPage,
                    colors,
                    {
                        val ok = SmarterPrefs.setWalkmanLocked(ctx, !SmarterPrefs.walkmanLockedAsPage)
                        if (!ok) {
                            Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
        }

        // Album Art Display Settings
        LcdFrameBox(colors) {
            Text("ALBUM ART DISPLAY", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Full Color Album Art", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (!YtMusicEngine.lcdArtTint) "Showing original full color covers" else "Showing monochrome LCD tinted covers",
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                    )
                }
                LcdToggleBadge(
                    if (!YtMusicEngine.lcdArtTint) "ON" else "OFF",
                    !YtMusicEngine.lcdArtTint,
                    colors,
                    {
                        YtMusicEngine.setFullColorArt(ctx, YtMusicEngine.lcdArtTint)
                    },
                )
            }
        }

        // Echo-Music InnerTube Cookie Login Box
        LcdFrameBox(colors) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("INNERTUBE COOKIE LOGIN", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                Text(
                    if (YtMusicEngine.isLoggedIn) "SIGNED IN" else "GUEST",
                    color = if (YtMusicEngine.isLoggedIn) colors.pillFg else colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(if (YtMusicEngine.isLoggedIn) colors.pillBg else Color.Transparent)
                        .border(1.dp, colors.border)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            val accountDetails = buildList {
                if (YtMusicEngine.accountLabel.isNotBlank()) add(YtMusicEngine.accountLabel)
                if (YtMusicEngine.accountEmail.isNotBlank() && YtMusicEngine.accountEmail != YtMusicEngine.accountLabel) add(YtMusicEngine.accountEmail)
                if (YtMusicEngine.visitorData.isNotBlank()) add("VISITOR ID SET")
            }.joinToString(" · ")
            Text(
                if (YtMusicEngine.isLoggedIn) "Active: $accountDetails (${YtMusicEngine.rawCookiePreview})"
                else "Paste Echo-Music export block (***INNERTUBE COOKIE*** =...) or raw cookies with SAPISID / __Secure-3PAPISID.",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 9.sp,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .border(1.dp, colors.ink)
                    .background(colors.bg)
                    .padding(8.dp),
            ) {
                if (cookieDraft.isEmpty()) {
                    Text("***INNERTUBE COOKIE*** =... or SAPISID=...;", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                }
                BasicTextField(
                    value = cookieDraft,
                    onValueChange = { cookieDraft = it },
                    textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp),
                    cursorBrush = SolidColor(colors.ink),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WalkmanKey("SAVE COOKIE", true, colors, Modifier.weight(1f).height(38.dp)) {
                    if (YtMusicEngine.saveLoginCookies(ctx, cookieDraft, "COOKIE AUTH")) {
                        cookieDraft = ""
                        Toast.makeText(ctx, "InnerTube cookie saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Cookie must include SAPISID or __Secure-3PAPISID", Toast.LENGTH_SHORT).show()
                    }
                }
                WalkmanKey("WEBVIEW LOGIN", false, colors, Modifier.weight(1f).height(38.dp)) { showWebView = true }
            }
            if (YtMusicEngine.isLoggedIn) {
                Spacer(Modifier.height(8.dp))
                WalkmanKey("SIGN OUT", false, colors, Modifier.fillMaxWidth().height(36.dp)) {
                    YtMusicEngine.signOut(ctx)
                    Toast.makeText(ctx, "Signed out & cleared cookies", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Local Storage & Offline Downloads
        LcdFrameBox(colors) {
            Text("LOCAL STORAGE & CACHE", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Audio Storage Permission", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (hasStoragePerm) "Allowed for local audio scan" else "Required to read device music",
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                    )
                }
                LcdToggleBadge(
                    if (hasStoragePerm) "DONE" else "ALLOW",
                    hasStoragePerm,
                    colors,
                    {
                        if (!hasStoragePerm) {
                            storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            LcdDottedDivider(colors)
            Spacer(Modifier.height(8.dp))
            Text("${YtMusicEngine.localTracks.size} local tracks · Offline cache: %.1f MB".format(mb), color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WalkmanKey("RESCAN LOCAL", false, colors, Modifier.weight(1f).height(36.dp)) {
                    if (!YtMusicEngine.hasAudioStoragePermission(ctx)) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    } else {
                        YtMusicEngine.scanLocalAudio(ctx)
                        Toast.makeText(ctx, "Scanning device audio...", Toast.LENGTH_SHORT).show()
                    }
                }
                WalkmanKey("CLEAR CACHE", false, colors, Modifier.weight(1f).height(36.dp)) {
                    YtMusicEngine.clearDownloadsCache(ctx)
                    Toast.makeText(ctx, "Offline cache cleared", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
private fun PlaylistPickerModal(
    track: YtTrack,
    colors: SmarterLcdColors,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    var newPl by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(colors.bg)
                .border(2.dp, colors.ink)
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ADD TO PLAYLIST", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("X", color = colors.muted, fontFamily = LcdMono, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp))
            }
            Text(track.title, color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.weight(1f).height(36.dp).border(1.dp, colors.ink).background(colors.surface).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (newPl.isEmpty()) Text("Create new...", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                    BasicTextField(
                        value = newPl,
                        onValueChange = { newPl = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp),
                        cursorBrush = SolidColor(colors.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                WalkmanKey("NEW", true, colors, Modifier.height(36.dp)) {
                    val pl = YtMusicEngine.createPlaylist(ctx, newPl)
                    if (pl != null) {
                        YtMusicEngine.addTrackToPlaylist(ctx, pl.id, track)
                        newPl = ""
                        onDismiss()
                    }
                }
            }

            YtMusicEngine.playlists.forEach { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.border)
                        .background(colors.surface)
                        .clickable {
                            YtMusicEngine.addTrackToPlaylist(ctx, pl.id, track)
                            Toast.makeText(ctx, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(pl.name, color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${pl.tracks.size}", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun WalkmanTrackRow(
    track: YtTrack,
    colors: SmarterLcdColors,
    isSaved: Boolean,
    dlPct: Int?,
    rightLabel: String? = null,
    showPlusPl: Boolean = true,
    onPlay: () -> Unit,
    onAddPlaylist: () -> Unit,
    onDownload: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.border)
            .background(colors.surface)
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${track.artist}${if (track.durationSec > 0) " · ${formatMs(track.durationSec * 1000L)}" else ""}",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showPlusPl) {
            Text(
                "+PL",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.border(1.dp, colors.border).clickable(onClick = onAddPlaylist).padding(horizontal = 5.dp, vertical = 4.dp),
            )
        }
        Text(
            rightLabel ?: when {
                dlPct != null -> "$dlPct%"
                isSaved -> "OK"
                else -> "DL"
            },
            color = if (isSaved && rightLabel == null) colors.pillFg else colors.ink,
            fontFamily = LcdMono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .background(if (isSaved && rightLabel == null) colors.pillBg else Color.Transparent)
                .border(1.dp, colors.ink)
                .clickable(onClick = onDownload)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun WalkmanKey(label: String, active: Boolean, colors: SmarterLcdColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(48.dp)
            .background(if (active) colors.pillBg else colors.bg)
            .border(1.5.dp, colors.ink)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (active) colors.pillFg else colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WalkmanNavKey(label: String, colors: SmarterLcdColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(34.dp)
            .border(1.dp, colors.border)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun WalkmanMiniKey(label: String, colors: SmarterLcdColors, onClick: () -> Unit) {
    Box(modifier = Modifier.size(22.dp).border(1.dp, colors.ink).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

// =========================================================================
// INBUILT MINIMALIST ALBUM COVERS (720x720 JPG drawables for missing/low-res art)
// =========================================================================
private fun resolveInbuiltCoverRes(seedKey: String, styleIndex: Int): Int {
    val resolved = if (styleIndex in 1..4) {
        styleIndex
    } else {
        var h = 17
        for (c in seedKey) h = h * 31 + c.code
        (abs(h) % 4) + 1
    }
    return when (resolved) {
        1 -> R.drawable.walkman_cover_cassette
        2 -> R.drawable.walkman_cover_vinyl
        3 -> R.drawable.walkman_cover_rain
        else -> R.drawable.walkman_cover_headphones
    }
}

// =========================================================================
// LONG-PRESS ALBUM COVER MENU (Sleep Timer, Speed, Fade, Cover Generator)
// =========================================================================
@Composable
private fun TapeCoverMenuModal(
    track: YtTrack?,
    colors: SmarterLcdColors,
    forceGenCover: Boolean,
    onSetForceGen: (Boolean) -> Unit,
    onAddToPlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val styleName = YtMusicEngine.COVER_STYLES.getOrElse(YtMusicEngine.coverStyleIndex) { "AUTO" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .background(colors.bg)
                .border(2.dp, colors.ink)
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("TAPE CONTROLS", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("CLOSE", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onDismiss))
            }

            LcdDottedDivider(colors)

            // SLEEP TIMER
            Text("SLEEP TIMER", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, letterSpacing = 1.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(0 to "OFF", 15 to "15M", 30 to "30M", 45 to "45M", 60 to "60M").forEach { (mins, label) ->
                    val active = if (mins == 0) (YtMusicEngine.sleepTimerRemainingSec == 0 && !YtMusicEngine.sleepEndOfTrack)
                    else (YtMusicEngine.sleepTimerRemainingSec > 0 && (YtMusicEngine.sleepTimerRemainingSec + 59) / 60 == mins)
                    LcdToggleBadge(label, active, colors, { YtMusicEngine.startSleepTimer(mins) }, Modifier.weight(1f).height(34.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LcdToggleBadge(
                    "END OF TRACK",
                    YtMusicEngine.sleepEndOfTrack,
                    colors,
                    { YtMusicEngine.setSleepAtEndOfTrack(!YtMusicEngine.sleepEndOfTrack) },
                    Modifier.weight(1f).height(34.dp),
                )
                LcdToggleBadge(
                    if (YtMusicEngine.sleepFadeOut) "FADE: ON" else "FADE: OFF",
                    YtMusicEngine.sleepFadeOut,
                    colors,
                    { YtMusicEngine.toggleSleepFadeOut() },
                    Modifier.weight(1f).height(34.dp),
                )
            }

            LcdDottedDivider(colors)

            // PLAYBACK SPEED
            Text("PLAYBACK SPEED", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, letterSpacing = 1.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                    LcdToggleBadge(
                        "${spd}x",
                        YtMusicEngine.playbackSpeed == spd,
                        colors,
                        { YtMusicEngine.setSpeed(spd) },
                        Modifier.weight(1f).height(34.dp),
                    )
                }
            }

            LcdDottedDivider(colors)

            // INBUILT COVER ART
            Text("INBUILT COVER ART", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, letterSpacing = 1.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LcdToggleBadge(
                    if (YtMusicEngine.autoGenCover) "AUTO: ON" else "AUTO: OFF",
                    YtMusicEngine.autoGenCover,
                    colors,
                    { YtMusicEngine.toggleAutoGenCover() },
                    Modifier.weight(1f).height(34.dp),
                )
                LcdToggleBadge(
                    "COVER: $styleName",
                    forceGenCover,
                    colors,
                    {
                        YtMusicEngine.cycleCoverStyle()
                        onSetForceGen(YtMusicEngine.coverStyleIndex != 0)
                    },
                    Modifier.weight(1.2f).height(34.dp),
                )
            }

            if (track != null) {
                LcdDottedDivider(colors)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LcdToggleBadge("ADD PLAYLIST", false, colors, onAddToPlaylist, Modifier.weight(1f).height(36.dp))
                    LcdToggleBadge("COPY INFO", false, colors, {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Track", "${track.title} - ${track.artist}"))
                        Toast.makeText(ctx, "Copied track info", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }, Modifier.weight(1f).height(36.dp))
                }
            }
        }
    }
}

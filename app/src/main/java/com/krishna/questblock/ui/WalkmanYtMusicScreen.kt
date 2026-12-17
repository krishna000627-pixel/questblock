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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.YtMusicEngine
import com.krishna.questblock.data.YtTrack
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

private enum class WalkmanSheet { NONE, SEARCH, SAVED, LOGIN }
private enum class SavedTab { QUEUE, LIKED, OFFLINE, RECENT }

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
    }

    var sheet by remember { mutableStateOf(WalkmanSheet.NONE) }
    var savedTab by remember { mutableStateOf(SavedTab.QUEUE) }
    var vuTick by remember { mutableIntStateOf(0) }
    var artBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val track = YtMusicEngine.currentTrack
    LaunchedEffect(track?.thumbnailUrl) {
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // HEADER TELEMETRY
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.ink)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "< BACK",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onBack),
                )
                Text(
                    "WALKMAN · IN",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Text(
                    if (YtMusicEngine.isLoggedIn) "ACCT: ON" else "GUEST",
                    color = if (YtMusicEngine.isLoggedIn) colors.pillFg else colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(if (YtMusicEngine.isLoggedIn) colors.pillBg else Color.Transparent)
                        .border(1.dp, colors.border)
                        .clickable { sheet = WalkmanSheet.LOGIN }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            // ALBUM ART LCD FRAME
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.5.dp, colors.ink)
                    .background(colors.surface),
            ) {
                val bmp = artBitmap
                if (bmp != null) {
                    val monoMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = track?.title ?: "Album art",
                        contentScale = ContentScale.Crop,
                        colorFilter = if (YtMusicEngine.lcdArtTint) ColorFilter.colorMatrix(monoMatrix) else null,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (YtMusicEngine.lcdArtTint) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.bg.copy(alpha = 0.44f)),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            if (track == null) "NO TAPE LOADED" else "YT MUSIC",
                            color = colors.muted,
                            fontFamily = LcdMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (track == null) "TAP SEARCH TO PICK INDIAN SONGS" else YtMusicEngine.statusText,
                            color = colors.muted,
                            fontFamily = LcdMono,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                // Top status strip inside art frame
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(colors.bg.copy(alpha = 0.84f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = YtMusicEngine.statusText,
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (YtMusicEngine.lcdArtTint) "LCD ART" else "COLOR ART",
                            color = colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .border(1.dp, colors.border)
                                .clickable { YtMusicEngine.toggleLcdArt(ctx) }
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                        val counter = if (YtMusicEngine.queue.isEmpty() || YtMusicEngine.currentIndex < 0) {
                            "00/00"
                        } else {
                            "%02d/%02d".format(YtMusicEngine.currentIndex + 1, YtMusicEngine.queue.size)
                        }
                        Text(counter, color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Bottom overlay track info + quick Like / Download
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track?.title ?: "Walkman YT Music",
                                color = colors.ink,
                                fontFamily = LcdMono,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track?.let { t ->
                                    if (t.album.isNotBlank()) "${t.artist} · ${t.album}" else t.artist
                                } ?: "India picks · offline downloads · login",
                                color = colors.muted,
                                fontFamily = LcdMono,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (track != null) {
                            val liked = YtMusicEngine.isLiked(track.id)
                            val saved = YtMusicEngine.isDownloaded(ctx, track.id)
                            val dlPct = YtMusicEngine.downloadingIds[track.id]
                            Text(
                                text = if (liked) "LIKED" else "LIKE",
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
                                text = when {
                                    dlPct != null -> "$dlPct%"
                                    saved -> "SAVED"
                                    else -> "DL"
                                },
                                color = if (saved) colors.pillFg else colors.ink,
                                fontFamily = LcdMono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(if (saved) colors.pillBg else Color.Transparent)
                                    .border(1.dp, colors.ink)
                                    .clickable {
                                        if (!saved && dlPct == null) {
                                            YtMusicEngine.downloadTrack(ctx, track)
                                        } else if (saved) {
                                            Toast.makeText(ctx, "Saved offline in Walkman", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                    YtMusicEngine.errorText?.let { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, color = colors.ink, fontFamily = LcdMono, fontSize = 9.sp, maxLines = 2)
                    }
                }
            }

            // VU METER + VOLUME STRIP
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
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(18.dp),
                ) {
                    val bars = 16
                    val gap = 3.dp.toPx()
                    val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
                    for (i in 0 until bars) {
                        val level = if (YtMusicEngine.isPlaying) {
                            (0.22f + 0.75f * abs(sin((vuTick * 0.55 + i * 0.72)))).toFloat()
                        } else {
                            0.12f
                        }
                        val h = size.height * level
                        drawRect(
                            color = colors.ink,
                            topLeft = Offset(i * (bw + gap), size.height - h),
                            size = Size(bw, h),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    WalkmanMiniKey("-", colors) { YtMusicEngine.adjustVolume(ctx, -1) }
                    Text("VOL", color = colors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                    WalkmanMiniKey("+", colors) { YtMusicEngine.adjustVolume(ctx, 1) }
                }
            }

            // SEEKBAR + TIME + SHUFFLE/REPEAT
            Column(modifier = Modifier.fillMaxWidth()) {
                val dur = YtMusicEngine.durationMs.coerceAtLeast(1000L)
                val pos = YtMusicEngine.positionMs.coerceIn(0L, dur)
                Slider(
                    value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                    onValueChange = { frac -> YtMusicEngine.seekTo((frac * dur).toLong()) },
                    colors = SliderDefaults.colors(
                        thumbColor = colors.ink,
                        activeTrackColor = colors.ink,
                        inactiveTrackColor = colors.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(formatMs(pos), color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (YtMusicEngine.shuffleEnabled) "SHF:ON" else "SHF",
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
                            text = "RPT:${YtMusicEngine.repeatMode.name}",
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WalkmanKey("PREV", false, colors, Modifier.weight(1f)) { YtMusicEngine.prev(ctx) }
                WalkmanKey("-10S", false, colors, Modifier.weight(1f)) { YtMusicEngine.skipBy(-10_000L) }
                WalkmanKey(
                    label = when {
                        YtMusicEngine.isBuffering -> "..."
                        YtMusicEngine.isPlaying -> "PAUSE"
                        else -> "PLAY"
                    },
                    active = true,
                    colors = colors,
                    modifier = Modifier.weight(1.4f),
                ) { YtMusicEngine.togglePlayPause(ctx) }
                WalkmanKey("+10S", false, colors, Modifier.weight(1f)) { YtMusicEngine.skipBy(10_000L) }
                WalkmanKey("NEXT", false, colors, Modifier.weight(1f)) { YtMusicEngine.next(ctx) }
            }

            // 4-KEY AUXILIARY BAR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WalkmanAuxKey("QUEUE", colors, Modifier.weight(1f)) {
                    savedTab = SavedTab.QUEUE
                    sheet = WalkmanSheet.SAVED
                }
                WalkmanAuxKey("SEARCH / IN", colors, Modifier.weight(1.25f)) {
                    sheet = WalkmanSheet.SEARCH
                }
                WalkmanAuxKey("SAVED (${YtMusicEngine.downloads.size})", colors, Modifier.weight(1.1f)) {
                    savedTab = SavedTab.OFFLINE
                    sheet = WalkmanSheet.SAVED
                }
                WalkmanAuxKey(if (YtMusicEngine.isLoggedIn) "ACCOUNT" else "LOGIN", colors, Modifier.weight(0.95f)) {
                    sheet = WalkmanSheet.LOGIN
                }
            }
        }

        // OVERLAY SHEETS
        when (sheet) {
            WalkmanSheet.SEARCH -> SearchIndianSheet(colors = colors, onClose = { sheet = WalkmanSheet.NONE })
            WalkmanSheet.SAVED -> SavedLibrarySheet(
                colors = colors,
                activeTab = savedTab,
                onTabChange = { savedTab = it },
                onClose = { sheet = WalkmanSheet.NONE },
            )
            WalkmanSheet.LOGIN -> YtmLoginSheet(colors = colors, onClose = { sheet = WalkmanSheet.NONE })
            WalkmanSheet.NONE -> Unit
        }
    }
}

@Composable
private fun WalkmanKey(
    label: String,
    active: Boolean,
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .background(if (active) colors.pillBg else colors.bg)
            .border(1.5.dp, colors.ink)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) colors.pillFg else colors.ink,
            fontFamily = LcdMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
        )
    }
}

@Composable
private fun WalkmanAuxKey(
    label: String,
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .border(1.dp, colors.border)
            .background(colors.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.ink,
            fontFamily = LcdMono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun WalkmanMiniKey(label: String, colors: SmarterLcdColors, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .border(1.dp, colors.ink)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SearchIndianSheet(colors: SmarterLcdColors, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, colors.ink)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("SEARCH · INDIA PICKS", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("CLOSE", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose))
        }

        // Search input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .border(1.dp, colors.ink)
                    .background(colors.surface)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text("Search songs, Arijit, Punjabi...", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                }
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
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .background(colors.pillBg)
                    .clickable { YtMusicEngine.search(query) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("GO", color = colors.pillFg, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Indian mood chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            YtMusicEngine.INDIAN_MOODS.forEach { (label, q) ->
                val active = YtMusicEngine.activeMood == label
                Text(
                    text = label.uppercase(),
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

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(YtMusicEngine.searchResults) { idx, t ->
                TrackListRow(
                    track = t,
                    colors = colors,
                    isSaved = YtMusicEngine.isDownloaded(ctx, t.id),
                    dlPct = YtMusicEngine.downloadingIds[t.id],
                    onPlay = {
                        YtMusicEngine.playFromList(ctx, YtMusicEngine.searchResults.toList(), idx)
                        onClose()
                    },
                    onQueue = {
                        YtMusicEngine.addToQueue(t)
                        Toast.makeText(ctx, "Added to queue", Toast.LENGTH_SHORT).show()
                    },
                    onDownload = {
                        YtMusicEngine.downloadTrack(ctx, t)
                    },
                )
            }
        }
    }
}

@Composable
private fun SavedLibrarySheet(
    colors: SmarterLcdColors,
    activeTab: SavedTab,
    onTabChange: (SavedTab) -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val items: List<YtTrack> = when (activeTab) {
        SavedTab.QUEUE -> YtMusicEngine.queue
        SavedTab.LIKED -> YtMusicEngine.liked
        SavedTab.OFFLINE -> YtMusicEngine.downloads
        SavedTab.RECENT -> YtMusicEngine.recent
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, colors.ink)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("LIBRARY · ${items.size} TRACKS", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("CLOSE", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SavedTab.entries.forEach { tab ->
                val sel = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .background(if (sel) colors.pillBg else colors.surface)
                        .border(1.dp, colors.ink)
                        .clickable { onTabChange(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tab.name,
                        color = if (sel) colors.pillFg else colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (activeTab == SavedTab.OFFLINE) {
            val mb = YtMusicEngine.downloadsTotalBytes(ctx) / (1024f * 1024f)
            Text(
                "Offline cache: %.1f MB saved locally".format(mb),
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 10.sp,
            )
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, colors.border),
                contentAlignment = Alignment.Center,
            ) {
                Text("EMPTY LIST", color = colors.muted, fontFamily = LcdMono, fontSize = 11.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(items) { idx, t ->
                    TrackListRow(
                        track = t,
                        colors = colors,
                        isSaved = YtMusicEngine.isDownloaded(ctx, t.id),
                        dlPct = YtMusicEngine.downloadingIds[t.id],
                        onPlay = {
                            YtMusicEngine.playFromList(ctx, items.toList(), idx)
                            onClose()
                        },
                        onQueue = {
                            if (activeTab == SavedTab.QUEUE) {
                                YtMusicEngine.removeFromQueue(idx)
                            } else if (activeTab == SavedTab.OFFLINE) {
                                YtMusicEngine.deleteDownload(ctx, t.id)
                            } else {
                                YtMusicEngine.addToQueue(t)
                            }
                        },
                        secondaryLabel = when (activeTab) {
                            SavedTab.QUEUE -> "RM"
                            SavedTab.OFFLINE -> "DEL"
                            else -> "+Q"
                        },
                        onDownload = {
                            YtMusicEngine.downloadTrack(ctx, t)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackListRow(
    track: YtTrack,
    colors: SmarterLcdColors,
    isSaved: Boolean,
    dlPct: Int?,
    secondaryLabel: String = "+Q",
    onPlay: () -> Unit,
    onQueue: () -> Unit,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                track.title,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${track.artist}${if (track.durationSec > 0) " · ${formatMs(track.durationSec * 1000L)}" else ""}${if (isSaved) " · OFFLINE" else ""}",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            secondaryLabel,
            color = colors.ink,
            fontFamily = LcdMono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .border(1.dp, colors.border)
                .clickable(onClick = onQueue)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
        Text(
            text = when {
                dlPct != null -> "$dlPct%"
                isSaved -> "OK"
                else -> "DL"
            },
            color = if (isSaved) colors.pillFg else colors.ink,
            fontFamily = LcdMono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .background(if (isSaved) colors.pillBg else Color.Transparent)
                .border(1.dp, colors.ink)
                .clickable(onClick = onDownload)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YtmLoginSheet(colors: SmarterLcdColors, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val loginUrl = "https://accounts.google.com/ServiceLogin?continue=https://music.youtube.com"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, colors.ink)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (YtMusicEngine.isLoggedIn) "YT MUSIC · SIGNED IN" else "YT MUSIC LOGIN",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Text("CLOSE", color = colors.ink, fontFamily = LcdMono, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WalkmanKey("SAVE SESSION", true, colors, Modifier.weight(1.2f)) {
                val cookies = runCatching {
                    CookieManager.getInstance().getCookie("https://music.youtube.com") ?: ""
                }.getOrDefault("")
                if (YtMusicEngine.saveLoginCookies(ctx, cookies)) {
                    Toast.makeText(ctx, "YT Music login saved", Toast.LENGTH_SHORT).show()
                    onClose()
                } else {
                    Toast.makeText(ctx, "Sign in on music.youtube.com first", Toast.LENGTH_SHORT).show()
                }
            }
            if (YtMusicEngine.isLoggedIn) {
                WalkmanKey("SIGN OUT", false, colors, Modifier.weight(1f)) {
                    YtMusicEngine.signOut(ctx)
                    webViewRef?.loadUrl(loginUrl)
                    Toast.makeText(ctx, "Signed out", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Text(
            "Sign in below to sync personalized Indian recommendations. Cookies stay locally on this phone.",
            color = colors.muted,
            fontFamily = LcdMono,
            fontSize = 9.sp,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.5.dp, colors.ink),
        ) {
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
                                        YtMusicEngine.saveLoginCookies(context, c)
                                    }
                                }
                            }
                        }
                        loadUrl(if (YtMusicEngine.isLoggedIn) "https://music.youtube.com" else loginUrl)
                        webViewRef = this
                    }
                },
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}

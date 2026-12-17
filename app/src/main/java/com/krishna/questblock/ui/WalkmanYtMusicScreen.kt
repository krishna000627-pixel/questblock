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

// Adaptive Walkman Theme Palette (AUTO follows SmarterPhone launcher, OLED dark, PAPER light)
private data class WalkmanThemePalette(
    val bg: Color,
    val bgDeep: Color,
    val accent: Color,
    val accentFill: Color,
    val accentSoft: Color,
    val glassFill: Color,
    val glassStrong: Color,
    val glassBorder: Color,
    val ink: Color,
    val muted: Color,
    val isLight: Boolean,
)

private val DarkOledPalette = WalkmanThemePalette(
    bg = Color(0xFF000000),
    bgDeep = Color(0xFF101012),
    accent = Color(0xFFF2F2F7),
    accentFill = Color(0xFF3A3A3E),
    accentSoft = Color(0x2BFFFFFF),
    glassFill = Color(0x362A2A2E),
    glassStrong = Color(0xE8161618),
    glassBorder = Color(0x2EFFFFFF),
    ink = Color(0xFFF5F5F7),
    muted = Color(0xFF9A9AA2),
    isLight = false,
)

private val LightPaperPalette = WalkmanThemePalette(
    bg = Color(0xFFF4F3EF),
    bgDeep = Color(0xFFE8E6DF),
    accent = Color(0xFF141416),
    accentFill = Color(0xFF222226),
    accentSoft = Color(0x1C000000),
    glassFill = Color(0xCCFFFFFF),
    glassStrong = Color(0xF2FFFFFF),
    glassBorder = Color(0x24000000),
    ink = Color(0xFF111114),
    muted = Color(0xFF5D5D66),
    isLight = true,
)

private fun buildWalkmanPalette(colors: SmarterLcdColors, mode: Int): WalkmanThemePalette {
    return when (mode) {
        1 -> DarkOledPalette
        2 -> LightPaperPalette
        else -> {
            val isLight = !colors.isDark || colors.bg.luminance() > 0.45f
            if (isLight) {
                WalkmanThemePalette(
                    bg = colors.bg,
                    bgDeep = colors.surface,
                    accent = colors.pillBg,
                    accentFill = colors.pillBg,
                    accentSoft = colors.ink.copy(alpha = 0.11f),
                    glassFill = colors.surface.copy(alpha = 0.92f),
                    glassStrong = colors.surface.copy(alpha = 0.97f),
                    glassBorder = colors.border.copy(alpha = 0.55f),
                    ink = colors.ink,
                    muted = colors.muted,
                    isLight = true,
                )
            } else {
                WalkmanThemePalette(
                    bg = colors.bg,
                    bgDeep = colors.surface,
                    accent = colors.ink,
                    accentFill = colors.surface,
                    accentSoft = colors.ink.copy(alpha = 0.15f),
                    glassFill = colors.surface.copy(alpha = 0.72f),
                    glassStrong = colors.surface.copy(alpha = 0.94f),
                    glassBorder = colors.border.copy(alpha = 0.45f),
                    ink = colors.ink,
                    muted = colors.muted,
                    isLight = false,
                )
            }
        }
    }
}

private val LocalWalkmanPalette = staticCompositionLocalOf { DarkOledPalette }

private val EchoBg: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.bg
private val EchoBgDeep: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.bgDeep
private val EchoAccent: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.accent
private val EchoAccentFill: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.accentFill
private val EchoAccentSoft: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.accentSoft
private val EchoGlassFill: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.glassFill
private val EchoGlassStrong: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.glassStrong
private val EchoGlassBorder: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.glassBorder
private val EchoInk: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.ink
private val EchoMuted: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.muted

private fun pluralTracks(count: Int): String = if (count == 1) "1 track" else "$count tracks"

private enum class EchoTab { HOME, SEARCH, LIBRARY, LOCAL }
private enum class EchoOverlay { NONE, PLAYER, QUEUE, SETTINGS }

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
// ECHO MUSIC FULL-SCREEN NOW PLAYING SHEET (Blurred Art Backdrop + Glass Controls)
// =========================================================================
private fun formatPlayerClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val d = totalSec / 86_400L
    val h = (totalSec % 86_400L) / 3_600L
    val m = (totalSec % 3_600L) / 60L
    val s = totalSec % 60L
    return when {
        d > 0L -> "%d:%02d:%02d:%02d".format(d, h, m, s)
        h > 0L -> "%d:%02d:%02d".format(h, m, s)
        else -> "%02d:%02d".format(m, s)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EchoNowPlayingSheet(
    onCollapse: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onAddToPlaylist: (YtTrack) -> Unit,
) {
    val ctx = LocalContext.current
    val track = YtMusicEngine.currentTrack
    var artBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var tapeMenuOpen by remember { mutableStateOf(false) }
    var sleepSheetOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var forceInbuiltCover by remember { mutableStateOf(false) }
    var seekBadge by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(seekBadge) {
        if (seekBadge != null) {
            kotlinx.coroutines.delay(750L)
            seekBadge = null
        }
    }

    BackHandler(enabled = tapeMenuOpen || sleepSheetOpen || moreMenuOpen) {
        when {
            moreMenuOpen -> moreMenuOpen = false
            sleepSheetOpen -> sleepSheetOpen = false
            tapeMenuOpen -> tapeMenuOpen = false
        }
    }

    LaunchedEffect(track?.thumbnailUrl, track?.id) {
        forceInbuiltCover = false
        artBitmap = if (track != null && track.thumbnailUrl.isNotBlank()) {
            YtMusicEngine.loadBitmap(track.thumbnailUrl)
        } else null
    }

    val bmp = artBitmap
    val isLowResOrMissing = bmp == null || bmp.width < 220 || bmp.height < 220
    val useInbuilt = forceInbuiltCover || (YtMusicEngine.autoGenCover && isLowResOrMissing)
    val isNovelTrack = track != null && YtMusicEngine.isNovelOrAudiobook(track)
    val coverRes = remember(track?.id, YtMusicEngine.coverStyleIndex, isNovelTrack) {
        resolveInbuiltCoverRes(
            seedKey = "${track?.title.orEmpty()}|${track?.artist.orEmpty()}",
            styleIndex = YtMusicEngine.coverStyleIndex,
            preferNovel = isNovelTrack,
        )
    }
    val monoMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
    val artFilter = if (YtMusicEngine.lcdArtTint) ColorFilter.colorMatrix(monoMatrix) else null
    val isLocked = SmarterPrefs.walkmanLockedAsPage
    val sleepActive = YtMusicEngine.sleepEndOfTrack || YtMusicEngine.sleepTimerRemainingSec > 0

    val npPalette = LocalWalkmanPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(npPalette.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Segmented Mode Pill (Song | Queue | Browse) — swipe down to collapse
            Row(
                modifier = Modifier
                    .pointerInput(Unit) {
                        var totalDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f },
                            onVerticalDrag = { _, dragAmount -> totalDy += dragAmount },
                            onDragEnd = { if (totalDy > 60f) onCollapse() },
                        )
                    }
                    .clip(RoundedCornerShape(50))
                    .background(npPalette.glassFill)
                    .border(1.dp, npPalette.glassBorder, RoundedCornerShape(50))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(npPalette.accent)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = npPalette.bg, modifier = Modifier.size(14.dp))
                    Text("Song", color = npPalette.bg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenQueue)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = npPalette.muted, modifier = Modifier.size(14.dp))
                    Text("Queue", color = npPalette.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onCollapse)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = npPalette.muted, modifier = Modifier.size(14.dp))
                    Text("Browse", color = npPalette.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            // 2. Large Square Album Cover (long-press for Tape Controls)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF48484A))
                        .pointerInput(track?.id) {
                            detectTapGestures(
                                onTap = {
                                    if (track == null) onCollapse()
                                },
                                onDoubleTap = { offset ->
                                    if (track != null && YtMusicEngine.durationMs > 0L) {
                                        if (offset.x < size.width / 2f) {
                                            YtMusicEngine.skipBy(-10_000L)
                                            seekBadge = "-10s"
                                        } else {
                                            YtMusicEngine.skipBy(10_000L)
                                            seekBadge = "+10s"
                                        }
                                    }
                                },
                                onLongPress = { tapeMenuOpen = true },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (track == null || (track.localUri.isNotBlank() && isLowResOrMissing && !forceInbuiltCover && !isNovelTrack && YtMusicEngine.coverStyleIndex == 0)) {
                        // Iconic concentric music-note emblem matching OLED expressive deck
                        Canvas(modifier = Modifier.fillMaxSize(0.76f)) {
                            val radius = size.minDimension / 2f
                            drawCircle(
                                color = Color.White,
                                radius = radius * 0.94f,
                                style = Stroke(width = radius * 0.14f),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = radius * 0.64f,
                                style = Stroke(width = radius * 0.13f),
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Browse tracks",
                            tint = Color.White,
                            modifier = Modifier.size(96.dp),
                        )
                    } else if (!useInbuilt && bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            colorFilter = artFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = coverRes),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            colorFilter = artFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    val badge = seekBadge
                    if (badge != null) {
                        val isRewind = badge.startsWith("-")
                        Box(
                            modifier = Modifier
                                .align(if (isRewind) Alignment.CenterStart else Alignment.CenterEnd)
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xCC000000))
                                .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = badge,
                                color = Color.White,
                                fontFamily = LcdMono,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // 3. Track Title (Bold Serif + Marquee) + 3 Connected White Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = track?.title ?: "Walkman Ready",
                            color = npPalette.ink,
                            fontFamily = FontFamily.Serif,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(),
                        )
                        val subLine = when {
                            YtMusicEngine.errorText != null -> YtMusicEngine.errorText!!
                            YtMusicEngine.isBuffering -> YtMusicEngine.statusText
                            track != null -> track.artist
                            else -> "Tap cover or Browse to play"
                        }
                        Text(
                            text = subLine,
                            color = if (YtMusicEngine.errorText != null) npPalette.ink else npPalette.muted,
                            fontFamily = FontFamily.Serif,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // 3-Button Connected White Segmented Action Pill
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val isSaved = track != null && track.localUri.isBlank() && YtMusicEngine.isDownloaded(ctx, track.id)
                        val dlPct = track?.let { YtMusicEngine.downloadingIds[it.id] }
                        val liked = track != null && YtMusicEngine.isLiked(track.id)

                        // Left rounded pill: Download
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 40.dp)
                                .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 5.dp, bottomEnd = 5.dp))
                                .background(Color.White)
                                .clickable {
                                    if (track != null && track.localUri.isBlank() && !isSaved && dlPct == null) {
                                        YtMusicEngine.downloadTrack(ctx, track)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                contentDescription = "Download",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        // Middle button: Tape Controls / Speed
                        Box(
                            modifier = Modifier
                                .size(width = 42.dp, height = 40.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.White)
                                .clickable { tapeMenuOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Audio controls",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        // Right rounded pill: Like / Heart
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 40.dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 20.dp, bottomEnd = 20.dp))
                                .background(Color.White)
                                .clickable {
                                    if (track != null) YtMusicEngine.toggleLike(ctx, track)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Like",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // 4. Thick Flat Pill Seekbar + Crisp Timecodes (00:00 both sides when unloaded)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val hasDur = YtMusicEngine.durationMs > 0L && !YtMusicEngine.isBuffering
                    val dur = if (hasDur) YtMusicEngine.durationMs else 0L
                    val pos = if (hasDur) YtMusicEngine.positionMs.coerceIn(0L, dur) else 0L
                    val fraction = if (hasDur && dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .pointerInput(hasDur, dur) {
                                detectTapGestures { offset ->
                                    if (hasDur && dur > 0L && size.width > 0) {
                                        val pct = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        YtMusicEngine.seekTo((pct * dur).toLong(), ctx)
                                    }
                                }
                            }
                            .pointerInput(hasDur, dur) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    if (hasDur && dur > 0L && size.width > 0) {
                                        val pct = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        YtMusicEngine.seekTo((pct * dur).toLong(), ctx)
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(npPalette.accentSoft),
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(npPalette.accent),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatPlayerClock(pos),
                            color = npPalette.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = formatPlayerClock(dur),
                            color = npPalette.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                // 5. Giant Expressive Transport Row (Squircle Prev | 12-Petal White Cookie Play/Pause | Squircle Next)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 86.dp, height = 82.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(npPalette.glassFill)
                            .border(1.dp, npPalette.glassBorder, RoundedCornerShape(24.dp))
                            .clickable { YtMusicEngine.prev(ctx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = npPalette.ink,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(npPalette.accent)
                            .clickable { YtMusicEngine.togglePlayPause(ctx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (YtMusicEngine.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = npPalette.bg,
                            modifier = Modifier.size(38.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 86.dp, height = 82.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(npPalette.glassFill)
                            .border(1.dp, npPalette.glassBorder, RoundedCornerShape(24.dp))
                            .clickable { YtMusicEngine.next(ctx) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = npPalette.ink,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                // 6. Bottom Expressive Utility Dock (5 Connected Buttons + White Circle Menu)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // 1. Queue (left rounded)
                        ExpressiveDockButton(
                            icon = Icons.Rounded.QueueMusic,
                            contentDescription = "Queue",
                            active = false,
                            shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 5.dp, bottomEnd = 5.dp),
                            onClick = onOpenQueue,
                        )
                        // 2. Sleep Timer (moon)
                        ExpressiveDockButton(
                            icon = Icons.Rounded.DarkMode,
                            contentDescription = "Sleep Timer",
                            active = sleepActive,
                            shape = RoundedCornerShape(5.dp),
                            onClick = { sleepSheetOpen = true },
                        )
                        // 3. Playlist Add
                        ExpressiveDockButton(
                            icon = Icons.Rounded.PlaylistAdd,
                            contentDescription = "Add to Playlist",
                            active = false,
                            shape = RoundedCornerShape(5.dp),
                            onClick = {
                                if (track != null) onAddToPlaylist(track) else onCollapse()
                            },
                        )
                        // 4. Shuffle
                        ExpressiveDockButton(
                            icon = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            active = YtMusicEngine.shuffleEnabled,
                            shape = RoundedCornerShape(5.dp),
                            onClick = { YtMusicEngine.toggleShuffle() },
                        )
                        // 5. Repeat (right rounded)
                        val repeatIcon = if (YtMusicEngine.repeatMode == RepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        }
                        ExpressiveDockButton(
                            icon = repeatIcon,
                            contentDescription = "Repeat",
                            active = YtMusicEngine.repeatMode != RepeatMode.OFF,
                            shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                            onClick = { YtMusicEngine.cycleRepeat() },
                        )
                    }

                    // Right white circular menu button (Lock, Settings, Controls, Browse)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { moreMenuOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        if (moreMenuOpen) {
            val sleepSummary = when {
                YtMusicEngine.sleepEndOfTrack -> "End of track"
                YtMusicEngine.sleepTimerRemainingSec > 0 -> formatDurationHuman(YtMusicEngine.sleepTimerRemainingSec.toLong())
                else -> "Off"
            }
            val styleName = YtMusicEngine.COVER_STYLES.getOrElse(YtMusicEngine.coverStyleIndex) { "AUTO" }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBF000000))
                    .clickable { moreMenuOpen = false },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(Color(0xFF0F0F12))
                        .border(1.dp, Color(0xFF26262C), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .clickable(enabled = false) {}
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF3E3E44)),
                    )
                    // Track header inside options sheet
                    if (track != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = track.title,
                                    color = Color.White,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.artist,
                                    color = Color(0xFF9A9AA2),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF222226))
                                    .clickable { moreMenuOpen = false },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    ExpressiveSheetActionRow(
                        icon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        label = "Lock as Launcher Home",
                        sub = if (isLocked) "Opens directly to Album Player" else "Default home stays normal",
                        badge = if (isLocked) "ON" else "OFF",
                        badgeActive = isLocked,
                        onClick = {
                            val ok = SmarterPrefs.setWalkmanLocked(ctx, !isLocked)
                            if (!ok) {
                                Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    ctx,
                                    if (!isLocked) "Walkman locked as launcher home" else "Walkman unlocked",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    )
                    ExpressiveSheetActionRow(
                        icon = Icons.Rounded.DarkMode,
                        label = "Sleep Timer",
                        sub = "Auto-pause & 10s fade out",
                        badge = sleepSummary,
                        badgeActive = sleepActive,
                        onClick = {
                            moreMenuOpen = false
                            sleepSheetOpen = true
                        },
                    )
                    ExpressiveSheetActionRow(
                        icon = Icons.Rounded.Tune,
                        label = "Playback Speed & Cover",
                        sub = "Speed, volume & album art style",
                        badge = "${YtMusicEngine.playbackSpeed}x · $styleName",
                        badgeActive = YtMusicEngine.playbackSpeed != 1.0f,
                        onClick = {
                            moreMenuOpen = false
                            tapeMenuOpen = true
                        },
                    )
                    if (track != null) {
                        ExpressiveSheetActionRow(
                            icon = Icons.Rounded.PlaylistAdd,
                            label = "Add to Playlist",
                            sub = "Save to your custom playlists",
                            badge = null,
                            badgeActive = false,
                            onClick = {
                                moreMenuOpen = false
                                onAddToPlaylist(track)
                            },
                        )
                    }
                    ExpressiveSheetActionRow(
                        icon = Icons.Rounded.Settings,
                        label = "Walkman Settings",
                        sub = if (YtMusicEngine.isLoggedIn) YtMusicEngine.accountLabel else "Account cookies, storage & display",
                        badge = null,
                        badgeActive = false,
                        onClick = {
                            moreMenuOpen = false
                            onOpenSettings()
                        },
                    )
                    ExpressiveSheetActionRow(
                        icon = Icons.Rounded.Explore,
                        label = "Browse Library & Search",
                        sub = "Switch to Home, Search, Library or Local",
                        badge = null,
                        badgeActive = false,
                        onClick = {
                            moreMenuOpen = false
                            onCollapse()
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        if (sleepSheetOpen) {
            ExpressiveSleepTimerSheet(
                onDismiss = { sleepSheetOpen = false },
            )
        }

        if (tapeMenuOpen) {
            EchoTapeControlsModal(
                track = track,
                forceInbuiltCover = forceInbuiltCover,
                onSetForceInbuilt = { forceInbuiltCover = it },
                onAddToPlaylist = {
                    tapeMenuOpen = false
                    if (track != null) onAddToPlaylist(track)
                },
                onDismiss = { tapeMenuOpen = false },
            )
        }
    }
}

@Composable
private fun ExpressiveDockButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val p = LocalWalkmanPalette.current
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 44.dp)
            .clip(shape)
            .background(if (active) p.accent else p.glassFill)
            .border(1.dp, if (active) p.accent else p.glassBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) p.bg else p.ink,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ExpressiveSheetActionRow(
    icon: ImageVector,
    label: String,
    sub: String,
    badge: String?,
    badgeActive: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A1A1F))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (badgeActive) Color.White else Color(0xFF2A2A30)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (badgeActive) Color.Black else Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Color(0xFF9898A0), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (badgeActive) Color.White else Color(0xFF2A2A30))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = badge,
                    color = if (badgeActive) Color.Black else Color(0xFFD0D0D6),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ExpressiveSleepTimerSheet(
    onDismiss: () -> Unit,
) {
    val active = YtMusicEngine.sleepTimerRemainingSec > 0 || YtMusicEngine.sleepEndOfTrack
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF0F0F12))
                .border(1.dp, Color(0xFF26262C), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF3E3E44)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Sleep Timer",
                        color = Color.White,
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = when {
                            YtMusicEngine.sleepEndOfTrack -> "Stops at end of current track"
                            YtMusicEngine.sleepTimerRemainingSec > 0 -> "Remaining: ${formatDurationHuman(YtMusicEngine.sleepTimerRemainingSec.toLong())}"
                            else -> "Choose a duration to auto-pause"
                        },
                        color = Color(0xFF9898A0),
                        fontSize = 12.sp,
                    )
                }
                if (active) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .clickable { YtMusicEngine.cancelSleepTimer() }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text("Turn Off", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF222226))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Preset Duration Pills (2 clean rows)
            val row1 = listOf(5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m")
            val row2 = listOf(45 to "45m", 60 to "1h", 90 to "1.5h", 120 to "2h")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(row1, row2).forEach { presets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { (mins, label) ->
                            val isSelected = !YtMusicEngine.sleepEndOfTrack &&
                                YtMusicEngine.sleepTimerRemainingSec in ((mins * 60) - 59)..(mins * 60)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) Color.White else Color(0xFF1C1C22))
                                    .border(1.dp, if (isSelected) Color.White else Color(0xFF2E2E35), RoundedCornerShape(14.dp))
                                    .clickable { YtMusicEngine.startSleepTimer(mins) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated Toggles: End of Track + 10s Fade Out
            ExpressiveSheetActionRow(
                icon = Icons.Rounded.SkipNext,
                label = "Stop at End of Track",
                sub = "Finish current song or chapter before pausing",
                badge = if (YtMusicEngine.sleepEndOfTrack) "ON" else "OFF",
                badgeActive = YtMusicEngine.sleepEndOfTrack,
                onClick = { YtMusicEngine.setSleepAtEndOfTrack(!YtMusicEngine.sleepEndOfTrack) },
            )
            ExpressiveSheetActionRow(
                icon = Icons.Rounded.VolumeDown,
                label = "10-Second Gentle Fade Out",
                sub = "Gradually lowers volume before pausing",
                badge = if (YtMusicEngine.sleepFadeOut) "ON" else "OFF",
                badgeActive = YtMusicEngine.sleepFadeOut,
                onClick = { YtMusicEngine.toggleSleepFadeOut() },
            )
            Spacer(Modifier.height(4.dp))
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
// =========================================================================
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WalkmanSettingsView(
    colors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctxCheck = LocalContext.current
    LaunchedEffect(Unit) { YtMusicEngine.ensureLoaded(ctxCheck) }
    val walkmanPalette = remember(colors, YtMusicEngine.themeMode) {
        buildWalkmanPalette(colors, YtMusicEngine.themeMode)
    }
    CompositionLocalProvider(LocalWalkmanPalette provides walkmanPalette) {
    WalkmanSettingsViewContent(colors = colors, onBack = onBack)
    }
}

@Composable
private fun WalkmanSettingsViewContent(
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
        Column(
            modifier = Modifier.fillMaxSize().background(EchoBg).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EchoGlassIconButton(Icons.Rounded.ArrowBack, "Back") { showWebView = false }
                Text("YouTube Music Login", color = EchoInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            EchoPillButton("Save Session Cookies", true, Modifier.fillMaxWidth()) {
                val c = runCatching { CookieManager.getInstance().getCookie("https://music.youtube.com") ?: "" }.getOrDefault("")
                if (YtMusicEngine.saveLoginCookies(ctx, c, "WEBVIEW AUTH")) {
                    Toast.makeText(ctx, "InnerTube cookies saved", Toast.LENGTH_SHORT).show()
                    showWebView = false
                } else {
                    Toast.makeText(ctx, "Sign in on music.youtube.com first", Toast.LENGTH_SHORT).show()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, EchoGlassBorder, RoundedCornerShape(20.dp)),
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
            .background(EchoBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EchoGlassIconButton(Icons.Rounded.ArrowBack, "Back", onClick = onBack)
            Text("Walkman Settings", color = EchoInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Home & Launcher Card
        EchoGlassCard {
            Text("HOME & LAUNCHER", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Show Walkman on Home",
                subtitle = "Pin Walkman tile to SmarterPhone Home",
                checked = SmarterPrefs.walkmanShowOnHome,
                onToggle = {
                    val ok = SmarterPrefs.setWalkmanShowHome(ctx, !SmarterPrefs.walkmanShowOnHome)
                    if (!ok) Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                },
            )
            Spacer(Modifier.height(12.dp))
            EchoSettingToggleRow(
                title = "Lock as Launcher Page",
                subtitle = "Keep Walkman active as your Home screen",
                checked = SmarterPrefs.walkmanLockedAsPage,
                onToggle = {
                    val ok = SmarterPrefs.setWalkmanLocked(ctx, !SmarterPrefs.walkmanLockedAsPage)
                    if (!ok) Toast.makeText(ctx, "Home is full (32/32). Remove 1 app first.", Toast.LENGTH_SHORT).show()
                },
            )
        }

        // Album Art Display Card
        EchoGlassCard {
            Text("ALBUM ART DISPLAY", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Auto-Queue YT Music Radio",
                subtitle = if (YtMusicEngine.autoRadioEnabled) "Pulls real algorithmic Up Next picks when playing a song" else "Queues the list you tapped directly",
                checked = YtMusicEngine.autoRadioEnabled,
                onToggle = { YtMusicEngine.setAutoRadio(ctx, !YtMusicEngine.autoRadioEnabled) },
            )
            Spacer(Modifier.height(10.dp))
            val themeLabel = YtMusicEngine.THEME_MODES.getOrElse(YtMusicEngine.themeMode) { "AUTO" }
            EchoGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { YtMusicEngine.cycleThemeMode(ctx) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Walkman Theme", color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("AUTO follows QuestBlock theme, OLED dark, or PAPER light", color = EchoMuted, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EchoAccent)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(themeLabel, color = EchoBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val artCacheMb = YtMusicEngine.artCacheTotalBytes(ctx) / (1024f * 1024f)
            EchoGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Feed & Art Cache", color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Art cache: %.1f MB · Feed cached for instant launch".format(artCacheMb),
                            color = EchoMuted,
                            fontSize = 11.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EchoAccentSoft)
                            .border(1.dp, EchoGlassBorder, RoundedCornerShape(50))
                            .clickable {
                                YtMusicEngine.clearArtAndFeedCache(ctx)
                                Toast.makeText(ctx, "Art & feed cache cleared", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("Clear", color = EchoInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Full Color Album Art",
                subtitle = if (!YtMusicEngine.lcdArtTint) "Showing vibrant full color covers" else "Showing monochrome LCD tint",
                checked = !YtMusicEngine.lcdArtTint,
                onToggle = { YtMusicEngine.setFullColorArt(ctx, YtMusicEngine.lcdArtTint) },
            )
        }

        // Echo-Music InnerTube Cookie Login Card
        EchoGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("INNERTUBE COOKIE LOGIN", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (YtMusicEngine.isLoggedIn) EchoAccentSoft else EchoGlassFill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (YtMusicEngine.isLoggedIn) "Signed In" else "Guest",
                        color = if (YtMusicEngine.isLoggedIn) EchoAccent else EchoMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val accountDetails = buildList {
                if (YtMusicEngine.accountLabel.isNotBlank()) add(YtMusicEngine.accountLabel)
                if (YtMusicEngine.accountEmail.isNotBlank() && YtMusicEngine.accountEmail != YtMusicEngine.accountLabel) add(YtMusicEngine.accountEmail)
                if (YtMusicEngine.visitorData.isNotBlank()) add("Visitor ID set")
            }.joinToString(" · ")
            Text(
                if (YtMusicEngine.isLoggedIn) "Active: $accountDetails"
                else "Paste Echo-Music export block (***INNERTUBE COOKIE*** =...) or raw cookies with SAPISID / __Secure-3PAPISID.",
                color = EchoMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x6608080E))
                    .border(1.dp, EchoGlassBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                if (cookieDraft.isEmpty()) {
                    Text("***INNERTUBE COOKIE*** =... or SAPISID=...;", color = EchoMuted, fontSize = 11.sp)
                }
                BasicTextField(
                    value = cookieDraft,
                    onValueChange = { cookieDraft = it },
                    textStyle = TextStyle(color = EchoInk, fontSize = 11.sp),
                    cursorBrush = SolidColor(EchoAccent),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EchoPillButton("Save Cookie", true, Modifier.weight(1f)) {
                    if (YtMusicEngine.saveLoginCookies(ctx, cookieDraft, "COOKIE AUTH")) {
                        cookieDraft = ""
                        Toast.makeText(ctx, "InnerTube cookie saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Cookie must include SAPISID or __Secure-3PAPISID", Toast.LENGTH_SHORT).show()
                    }
                }
                EchoPillButton("WebView Login", false, Modifier.weight(1f)) { showWebView = true }
            }
            if (YtMusicEngine.isLoggedIn) {
                Spacer(Modifier.height(8.dp))
                EchoPillButton("Sign Out", false, Modifier.fillMaxWidth()) {
                    YtMusicEngine.signOut(ctx)
                    Toast.makeText(ctx, "Signed out and cleared cookies", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Local Storage & Cache Card
        EchoGlassCard {
            Text("LOCAL STORAGE & CACHE", color = EchoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            EchoSettingToggleRow(
                title = "Audio Storage Permission",
                subtitle = if (hasStoragePerm) "Allowed for local music scan" else "Required to read device audio files",
                checked = hasStoragePerm,
                onToggle = {
                    if (!hasStoragePerm) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            Text("${YtMusicEngine.localTracks.size} local tracks · %.1f MB offline cache".format(mb), color = EchoMuted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EchoPillButton("Rescan Local", false, Modifier.weight(1f)) {
                    if (!YtMusicEngine.hasAudioStoragePermission(ctx)) {
                        storagePermLauncher.launch(YtMusicEngine.audioStoragePermission())
                    } else {
                        YtMusicEngine.scanLocalAudio(ctx)
                        Toast.makeText(ctx, "Scanning device audio...", Toast.LENGTH_SHORT).show()
                    }
                }
                EchoPillButton("Clear Cache", false, Modifier.weight(1f)) {
                    YtMusicEngine.clearDownloadsCache(ctx)
                    Toast.makeText(ctx, "Offline cache cleared", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

// =========================================================================
// ECHO REUSABLE GLASS UI COMPONENTS
// =========================================================================
@Composable
private fun EchoFloatingTabBar(
    activeTab: EchoTab,
    onSelect: (EchoTab) -> Unit,
) {
    val palette = LocalWalkmanPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.glassStrong)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val items = listOf(
            Triple(EchoTab.HOME, "Home", Icons.Rounded.Home),
            Triple(EchoTab.SEARCH, "Search", Icons.Rounded.Search),
            Triple(EchoTab.LIBRARY, "Library", Icons.Rounded.LibraryMusic),
            Triple(EchoTab.LOCAL, "Local", Icons.Rounded.Folder),
        )
        items.forEach { (t, label, icon) ->
            val selected = activeTab == t
            Row(
                modifier = Modifier
                    .weight(if (selected) 1.35f else 1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) palette.accent else Color.Transparent)
                    .clickable { onSelect(t) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) palette.bg else palette.muted,
                    modifier = Modifier.size(20.dp),
                )
                if (selected) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = palette.bg,
                        fontSize = 12.sp,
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
private fun EchoMiniPlayerBar(
    track: YtTrack,
    onExpand: () -> Unit,
) {
    val ctx = LocalContext.current
    val palette = LocalWalkmanPalette.current
    val hasDur = YtMusicEngine.durationMs > 0L && !YtMusicEngine.isBuffering
    val dur = if (hasDur) YtMusicEngine.durationMs else 1000L
    val frac = if (hasDur) (YtMusicEngine.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.glassStrong)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onExpand),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EchoTrackThumb(track = track, size = 44.dp, corner = 12.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = palette.ink,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Text(
                    text = if (YtMusicEngine.isBuffering) YtMusicEngine.statusText else track.artist,
                    color = palette.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable { YtMusicEngine.togglePlayPause(ctx) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (YtMusicEngine.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play or Pause",
                    tint = palette.bg,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { YtMusicEngine.next(ctx) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = palette.ink,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(palette.accentSoft)) {
            if (frac > 0f) {
                Box(modifier = Modifier.fillMaxWidth(frac).height(3.dp).background(palette.accent))
            }
        }
    }
}

@Composable
private fun EchoSquareTrackCard(
    track: YtTrack,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(EchoGlassFill)
            .border(1.dp, EchoGlassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        EchoTrackThumb(track = track, size = 110.dp, corner = 14.dp)
        Text(
            text = track.title,
            color = EchoInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            color = EchoMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EchoTrackRow(
    track: YtTrack,
    isActive: Boolean,
    isSaved: Boolean,
    dlPct: Int?,
    showAddPlaylist: Boolean = true,
    customTrailingIcon: ImageVector? = null,
    onPlay: () -> Unit,
    onAddPlaylist: () -> Unit,
    onDownload: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (isActive) EchoAccentSoft else EchoGlassFill)
            .border(1.dp, if (isActive) EchoAccent.copy(alpha = 0.55f) else EchoGlassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        EchoTrackThumb(track = track, size = 48.dp, corner = 14.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (isActive) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = track.title,
                    color = if (isActive) EchoAccent else EchoInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${track.artist}${if (track.durationSec > 0) " · ${formatMs(track.durationSec * 1000L)}" else ""}",
                color = EchoMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showAddPlaylist) {
            Icon(
                imageVector = Icons.Rounded.PlaylistAdd,
                contentDescription = "Add to playlist",
                tint = EchoMuted,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onAddPlaylist),
            )
        }
        if (dlPct != null) {
            Text("$dlPct%", color = EchoAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        } else {
            val trailIcon = customTrailingIcon ?: if (isSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download
            Icon(
                imageVector = trailIcon,
                contentDescription = "Action",
                tint = if (isSaved && customTrailingIcon == null) EchoAccent else EchoMuted,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onDownload),
            )
        }
    }
}

@Composable
private fun EchoTrackThumb(
    track: YtTrack,
    size: Dp,
    corner: Dp,
) {
    var bmp by remember(track.thumbnailUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(track.thumbnailUrl) {
        bmp = if (track.thumbnailUrl.isNotBlank()) YtMusicEngine.loadBitmap(track.thumbnailUrl) else null
    }
    val monoMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
    val filter = if (YtMusicEngine.lcdArtTint) ColorFilter.colorMatrix(monoMatrix) else null
    val isNovel = YtMusicEngine.isNovelOrAudiobook(track)
    val fallbackRes = remember(track.id, isNovel) { resolveInbuiltCoverRes("${track.title}|${track.artist}", 0, preferNovel = isNovel) }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(EchoBgDeep),
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                colorFilter = filter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                colorFilter = filter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun EchoGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(EchoGlassFill)
            .border(1.dp, EchoGlassBorder, RoundedCornerShape(24.dp))
            .padding(14.dp),
    ) {
        content()
    }
}

@Composable
private fun EchoGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = EchoInk,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) EchoAccentSoft else EchoGlassFill)
            .border(1.dp, if (active) EchoAccent.copy(alpha = 0.6f) else EchoGlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun EchoPillButton(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (primary) EchoAccentFill else EchoGlassFill)
            .border(1.dp, if (primary) EchoAccent else EchoGlassBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (primary) Color.White else EchoInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EchoSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = EchoInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = EchoMuted, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (checked) EchoAccentFill else EchoGlassFill)
                .border(1.dp, if (checked) EchoAccent else EchoGlassBorder, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                if (checked) "ON" else "OFF",
                color = if (checked) Color.White else EchoMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun EchoPlaylistPickerModal(
    track: YtTrack,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF0F0F12))
                .border(1.dp, Color(0xFF26262C), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF3E3E44)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text("Add to Playlist", color = Color.White, fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(track.title, color = Color(0xFF9898A0), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF222226))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A1A1F))
                    .border(1.dp, Color(0xFF2C2C33), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (newName.isEmpty()) Text("New playlist name...", color = Color(0xFF7C7C84), fontSize = 13.sp)
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .clickable {
                            val pl = YtMusicEngine.createPlaylist(ctx, newName)
                            if (pl != null) {
                                YtMusicEngine.addTrackToPlaylist(ctx, pl.id, track)
                                Toast.makeText(ctx, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("Create", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (YtMusicEngine.playlists.isEmpty()) {
                Text(
                    "No playlists yet. Create one above to save this track.",
                    color = Color(0xFF8C8C94),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    YtMusicEngine.playlists.take(6).forEach { pl ->
                        ExpressiveSheetActionRow(
                            icon = Icons.Rounded.LibraryMusic,
                            label = pl.name,
                            sub = pluralTracks(pl.tracks.size),
                            badge = "Add",
                            badgeActive = false,
                            onClick = {
                                val added = YtMusicEngine.addTrackToPlaylist(ctx, pl.id, track)
                                Toast.makeText(ctx, if (added) "Added to ${pl.name}" else "Already in ${pl.name}", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun EchoTapeControlsModal(
    track: YtTrack?,
    forceInbuiltCover: Boolean,
    onSetForceInbuilt: (Boolean) -> Unit,
    onAddToPlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val styleName = YtMusicEngine.COVER_STYLES.getOrElse(YtMusicEngine.coverStyleIndex) { "AUTO" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFF0F0F12))
                .border(1.dp, Color(0xFF26262C), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF3E3E44)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Audio & Cover Controls", color = Color.White, fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Playback speed, volume & artwork style", color = Color(0xFF9898A0), fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF222226))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            // Playback Speed Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PLAYBACK SPEED", color = Color(0xFF8C8C94), fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.2.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(0.8f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { spd ->
                        val active = abs(YtMusicEngine.playbackSpeed - spd) < 0.02f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color.White else Color(0xFF1C1C22))
                                .border(1.dp, if (active) Color.White else Color(0xFF2E2E35), RoundedCornerShape(12.dp))
                                .clickable { YtMusicEngine.setSpeed(spd) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${spd}x",
                                color = if (active) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Volume Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A1A1F))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Media Volume", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2A2A30))
                            .clickable { YtMusicEngine.adjustVolume(ctx, -1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.VolumeDown, contentDescription = "Volume down", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2A2A30))
                            .clickable { YtMusicEngine.adjustVolume(ctx, 1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume up", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Cover Art & Display Toggles
            ExpressiveSheetActionRow(
                icon = Icons.Rounded.Album,
                label = "Cover Art Style",
                sub = "Cycle Auto, Novel, Cassette, Vinyl, Rain, Headphones",
                badge = styleName,
                badgeActive = YtMusicEngine.coverStyleIndex != 0,
                onClick = { YtMusicEngine.cycleCoverStyle() },
            )
            ExpressiveSheetActionRow(
                icon = Icons.Rounded.Tune,
                label = "Full Color Album Art",
                sub = if (!YtMusicEngine.lcdArtTint) "Showing original colors" else "Monochrome LCD tint active",
                badge = if (!YtMusicEngine.lcdArtTint) "ON" else "OFF",
                badgeActive = !YtMusicEngine.lcdArtTint,
                onClick = { YtMusicEngine.setFullColorArt(ctx, YtMusicEngine.lcdArtTint) },
            )
            ExpressiveSheetActionRow(
                icon = Icons.Rounded.LibraryMusic,
                label = "Force Inbuilt Banner",
                sub = "Use bundled Walkman or AI Novel cover art",
                badge = if (forceInbuiltCover) "ON" else "OFF",
                badgeActive = forceInbuiltCover,
                onClick = { onSetForceInbuilt(!forceInbuiltCover) },
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun resolveInbuiltCoverRes(
    seedKey: String,
    styleIndex: Int,
    preferNovel: Boolean = false,
): Int {
    if (styleIndex == 1) return R.drawable.walkman_cover_novel
    if (styleIndex == 0 && preferNovel) return R.drawable.walkman_cover_novel
    val resolved = if (styleIndex in 2..5) {
        styleIndex - 1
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

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val d = totalSec / 86_400L
    val h = (totalSec % 86_400L) / 3_600L
    val m = (totalSec % 3_600L) / 60L
    val s = totalSec % 60L
    return when {
        d > 0L -> "${d}d ${h}h ${m}m"
        h > 0L -> "%dh %02dm %02ds".format(h, m, s)
        else -> "%02d:%02d".format(m, s)
    }
}

private fun formatDurationHuman(totalSec: Long): String {
    val sec = totalSec.coerceAtLeast(0L)
    val d = sec / 86_400L
    val h = (sec % 86_400L) / 3_600L
    val m = (sec % 3_600L) / 60L
    val s = sec % 60L
    return when {
        d > 0L -> "${d}d ${h}h ${m}m"
        h > 0L -> "${h}h ${m}m"
        m > 0L -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

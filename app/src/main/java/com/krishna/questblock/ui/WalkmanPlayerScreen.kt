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


// Expressive OLED / theme-adaptive Walkman Now Playing screen, Sleep Timer, and control sheets.

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EchoNowPlayingSheet(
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
internal fun ExpressiveDockButton(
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
internal fun ExpressiveSheetActionRow(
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
internal fun ExpressiveSleepTimerSheet(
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

@Composable
internal fun EchoPlaylistPickerModal(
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
internal fun EchoTapeControlsModal(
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

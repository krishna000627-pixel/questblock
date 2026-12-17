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


// Walkman theme palette, state enums, reusable glass components, and formatting helpers.

// Adaptive Walkman Theme Palette (AUTO follows SmarterPhone launcher, OLED dark, PAPER light)
internal data class WalkmanThemePalette(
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

internal val DarkOledPalette = WalkmanThemePalette(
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

internal val LightPaperPalette = WalkmanThemePalette(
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

internal fun buildWalkmanPalette(colors: SmarterLcdColors, mode: Int): WalkmanThemePalette {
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

internal val LocalWalkmanPalette = staticCompositionLocalOf { DarkOledPalette }

internal val EchoBg: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.bg
internal val EchoBgDeep: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.bgDeep
internal val EchoAccent: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.accent
internal val EchoAccentFill: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.accentFill
internal val EchoAccentSoft: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.accentSoft
internal val EchoGlassFill: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.glassFill
internal val EchoGlassStrong: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.glassStrong
internal val EchoGlassBorder: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.glassBorder
internal val EchoInk: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.ink
internal val EchoMuted: Color @Composable @ReadOnlyComposable get() = LocalWalkmanPalette.current.muted

internal fun pluralTracks(count: Int): String = if (count == 1) "1 track" else "$count tracks"

internal enum class EchoTab { HOME, SEARCH, LIBRARY, LOCAL }
internal enum class EchoOverlay { NONE, PLAYER, QUEUE, SETTINGS }

internal fun formatPlayerClock(ms: Long): String {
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


@Composable
internal fun EchoFloatingTabBar(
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
internal fun EchoMiniPlayerBar(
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
internal fun EchoSquareTrackCard(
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
internal fun EchoTrackRow(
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
internal fun EchoTrackThumb(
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
internal fun EchoGlassCard(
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
internal fun EchoGlassIconButton(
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
internal fun EchoPillButton(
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
internal fun EchoSettingToggleRow(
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


internal fun resolveInbuiltCoverRes(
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

internal fun formatMs(ms: Long): String {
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

internal fun formatDurationHuman(totalSec: Long): String {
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

package com.krishna.questblock.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LockScreenArtSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val detailDesc: String,
)

val LOCK_SCREEN_ARTS: List<LockScreenArtSpec> = listOf(
    LockScreenArtSpec("plain", "Plain", "Just the color", "Pure monochrome LCD surface with zero distractions."),
    LockScreenArtSpec("grid", "Grid", "A striped sun over a floor of lines", "A retro horizon grid under a banded dithered sun."),
    LockScreenArtSpec("skyline", "Skyline", "A city at night", "Lit pixel towers silhouetted beneath a crescent moon."),
    LockScreenArtSpec("hills", "Hills", "Rolling hills, low sun", "Dithered contour ridges under a low monochrome sun."),
    LockScreenArtSpec("moon", "Moon", "A full moon over a calm sea", "A cratered lunar disc reflecting over still water."),
    LockScreenArtSpec("rays", "Rays", "A rising sun", "Radiating dithered sunbeams rising from the horizon."),
    LockScreenArtSpec("cassette", "Cassette", "A tape cassette", "A tape cassette, wound part of the way."),
    LockScreenArtSpec("floppy", "Floppy", "A floppy disk", "Classic 3.5-inch magnetic storage shell with shutter."),
    LockScreenArtSpec("equaliser", "Equaliser", "A hi-fi level display", "Segmented stereo bar meters frozen mid-beat."),
    LockScreenArtSpec("telly", "Telly", "A television test pattern", "Retro CRT set with rabbit-ear aerials and test bars."),
    LockScreenArtSpec("cubes", "Cubes", "Stacked cubes", "Isometric dithered blocks arranged in a calm stack."),
    LockScreenArtSpec("globe", "Globe", "A wire globe", "Meridians and parallels on a retro wireframe sphere."),
    LockScreenArtSpec("bonsai", "Bonsai", "A quiet desk tree", "1-bit dithered bonsai tree in a shallow ceramic tray."),
    LockScreenArtSpec("saturn", "Saturn", "Ringed planet in space", "1-bit dithered Saturn floating among distant stars."),
    LockScreenArtSpec("lighthouse", "Lighthouse", "Beacon on a rocky cliff", "Coastal lighthouse sweeping beams across calm waves."),
    LockScreenArtSpec("retropc", "Retro PC", "1984 desktop companion", "Classic compact workstation with a smiling pixel screen."),
)

private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

private fun build1BitBitmap(artId: String, inkArgb: Int): Bitmap? {
    val key = "$artId:$inkArgb"
    bitmapCache[key]?.let { return it }
    val rows = LockScreenBitmaps.getRows(artId) ?: return null
    val w = LockScreenBitmaps.WIDTH
    val h = LockScreenBitmaps.HEIGHT
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(w * h)
    for (y in 0 until minOf(h, rows.size)) {
        val hex = rows[y]
        for (byteIdx in 0 until (w / 8)) {
            val pos = byteIdx * 2
            if (pos + 2 > hex.length) break
            val b = hex.substring(pos, pos + 2).toInt(16)
            for (bit in 0 until 8) {
                if ((b and (1 shl (7 - bit))) != 0) {
                    pixels[y * w + byteIdx * 8 + bit] = inkArgb
                }
            }
        }
    }
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    bitmapCache[key] = bmp
    return bmp
}

@Composable
fun LockScreenStudioScreen(
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    SmarterPrefs.ensureLoaded(ctx)
    val uiColors = SmarterPrefs.resolveColors()
    var selectedArt by remember { mutableStateOf<LockScreenArtSpec?>(null) }

    if (selectedArt != null) {
        LockScreenDetailView(
            art = selectedArt!!,
            uiColors = uiColors,
            onBack = { selectedArt = null },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(uiColors.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        LcdBackHeader(title = "Lock screens", colors = uiColors, onBack = onBack)
        Spacer(Modifier.height(6.dp))
        LcdInvertedPill(text = "LOCK SCREENS", colors = uiColors)
        Spacer(Modifier.height(12.dp))

        LOCK_SCREEN_ARTS.forEachIndexed { idx, art ->
            val isActive = SmarterPrefs.activeLockScreen == art.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedArt = art }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, uiColors.border)
                        .padding(3.dp),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawLockScreenArtCompose(art.id, uiColors.ink)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(art.title, color = uiColors.ink, fontFamily = LcdMono, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(art.subtitle, color = uiColors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                }
                if (isActive) {
                    LcdInvertedPill(text = "ON LOCK SCREEN", colors = uiColors)
                } else {
                    Text("INCLUDED", color = uiColors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 0.8.sp)
                }
            }
            if (idx < LOCK_SCREEN_ARTS.lastIndex) LcdDottedDivider(uiColors)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LockScreenDetailView(
    art: LockScreenArtSpec,
    uiColors: SmarterLcdColors,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    var previewPalette by remember { mutableStateOf(SmarterPrefs.paletteId) }
    var previewDark by remember { mutableStateOf(uiColors.isDark) }
    val previewColors = SmarterPrefs.resolveColors(
        id = previewPalette,
        dark = previewDark,
        tint = SmarterPrefs.tintLevel,
        contrast = SmarterPrefs.contrastLevel,
    )
    val paletteSpec = SmarterPrefs.paletteSpec(previewPalette)
    val isCurrent = SmarterPrefs.activeLockScreen == art.id
    val dateStr = remember { SimpleDateFormat("EEE, MMM d", Locale.US).format(Date()) }
    val timeStr = remember { SimpleDateFormat("h:mm", Locale.US).format(Date()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(uiColors.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LcdBackHeader(title = art.title, colors = uiColors, onBack = onBack)
        Box(modifier = Modifier.fillMaxWidth()) {
            LcdInvertedPill(text = "LOCK SCREEN", colors = uiColors)
        }
        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, uiColors.border)
                .clickable {
                    val ok = applyLockScreenWallpaper(ctx, art.id, previewColors)
                    if (ok) {
                        SmarterPrefs.setActiveLock(ctx, art.id)
                        Toast.makeText(ctx, "${art.title} set on lock screen", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Could not update lock screen wallpaper", Toast.LENGTH_SHORT).show()
                    }
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isCurrent) "ON LOCK SCREEN · SET AGAIN" else "SET AS LOCK SCREEN",
                color = uiColors.ink,
                fontFamily = LcdMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "${art.detailDesc} Every color is included, in light and dark.",
            color = uiColors.muted,
            fontFamily = LcdMono,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SmarterPrefs.PALETTES.forEach { pal ->
                val sel = pal.id == previewPalette
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .border(if (sel) 2.dp else 1.dp, if (sel) uiColors.ink else uiColors.border)
                        .padding(3.dp)
                        .background(Color(pal.swatchHex))
                        .clickable { previewPalette = pal.id },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = paletteSpec.name.uppercase(),
            color = uiColors.muted,
            fontFamily = LcdMono,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
            LcdToggleBadge(
                label = "LIGHT",
                active = !previewDark,
                colors = uiColors,
                onClick = { previewDark = false },
                modifier = Modifier.width(84.dp),
            )
            LcdToggleBadge(
                label = "DARK",
                active = previewDark,
                colors = uiColors,
                onClick = { previewDark = true },
                modifier = Modifier.width(84.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .width(220.dp)
                .height(400.dp)
                .border(1.dp, uiColors.border)
                .background(previewColors.bg)
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(14.dp))
                Text(dateStr, color = previewColors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                Text(timeStr, color = previewColors.ink, fontFamily = LcdMono, fontSize = 40.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(20.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                ) {
                    drawLockScreenArtCompose(art.id, previewColors.ink)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private val BAYER_4 = arrayOf(
    intArrayOf(0, 8, 2, 10),
    intArrayOf(12, 4, 14, 6),
    intArrayOf(3, 11, 1, 9),
    intArrayOf(15, 7, 13, 5),
)

private fun renderProceduralArtBitmap(artId: String, inkArgb: Int): Bitmap {
    val key = "proc:$artId:$inkArgb"
    bitmapCache[key]?.let { return it }
    val w = 96
    val h = 112
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val px = IntArray(w * h)

    fun plot(x: Int, y: Int, on: Boolean = true) {
        if (x in 0 until w && y in 0 until h) {
            px[y * w + x] = if (on) inkArgb else 0
        }
    }

    fun ditherRect(x0: Int, y0: Int, x1: Int, y1: Int, density: Float) {
        val thr = (density * 16f).roundToInt()
        for (y in y0..y1) {
            for (x in x0..x1) {
                if (BAYER_4[y and 3][x and 3] < thr) plot(x, y)
            }
        }
    }

    fun rectOutline(x0: Int, y0: Int, x1: Int, y1: Int, t: Int = 1) {
        for (i in 0 until t) {
            for (x in x0..x1) { plot(x, y0 + i); plot(x, y1 - i) }
            for (y in y0..y1) { plot(x0 + i, y); plot(x1 - i, y) }
        }
    }

    fun line(x0: Int, y0: Int, x1: Int, y1: Int) {
        var cx = x0; var cy = y0
        val dx = kotlin.math.abs(x1 - x0)
        val dy = -kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            plot(cx, cy)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; cx += sx }
            if (e2 <= dx) { err += dx; cy += sy }
        }
    }

    when (artId) {
        "plain" -> Unit
        "grid" -> {
            val hy = 58
            val cx = 48
            val cy = 34
            val r = 22
            for (y in (cy - r)..(cy + r)) {
                if (y > hy) continue
                for (x in (cx - r)..(cx + r)) {
                    val d = sqrt(((x - cx) * (x - cx) + (y - cy) * (y - cy)).toFloat())
                    if (d <= r) {
                        val band = (y - (cy - r))
                        val cut = (y > cy - 2 && band % 5 in 0..1)
                        if (!cut) {
                            val grad = 0.95f - (y - (cy - r)) / (2f * r) * 0.45f
                            if (BAYER_4[y and 3][x and 3] < (grad * 16f).toInt()) plot(x, y)
                        }
                    }
                }
            }
            // Perspective floor
            val floorYs = listOf(58, 61, 65, 70, 77, 86, 97, 108)
            floorYs.forEach { y -> line(4, y, 91, y) }
            for (i in -5..5) {
                line(cx + i * 5, hy, cx + i * 16, 108)
            }
        }
        "skyline" -> {
            // Stars & crescent moon
            val stars = listOf(12 to 14, 24 to 22, 38 to 10, 56 to 18, 82 to 12, 70 to 26, 18 to 34)
            stars.forEach { (sx, sy) ->
                plot(sx, sy); plot(sx - 1, sy); plot(sx + 1, sy); plot(sx, sy - 1); plot(sx, sy + 1)
            }
            for (y in 12..30) for (x in 68..86) {
                val d1 = sqrt(((x - 77) * (x - 77) + (y - 21) * (y - 21)).toFloat())
                val d2 = sqrt(((x - 81) * (x - 81) + (y - 19) * (y - 19)).toFloat())
                if (d1 <= 8f && d2 > 6.5f) plot(x, y)
            }
            // Towers with lit pixel windows
            val towers = listOf(
                Triple(6, 52, 16), Triple(18, 36, 28), Triple(31, 60, 44),
                Triple(46, 26, 59), Triple(61, 44, 73), Triple(75, 54, 89),
            )
            towers.forEachIndexed { idx, (x0, topY, x1) ->
                val density = if (idx % 2 == 0) 0.85f else 0.65f
                ditherRect(x0, topY, x1, 102, density)
                rectOutline(x0, topY, x1, 102)
                if (idx == 3) { line(52, 16, 52, 26) }
                for (wy in (topY + 4)..96 step 5) {
                    for (wx in (x0 + 3)..(x1 - 3) step 4) {
                        if ((wx + wy + idx) % 3 != 0) {
                            plot(wx, wy, false); plot(wx + 1, wy, false)
                            plot(wx, wy + 1, false); plot(wx + 1, wy + 1, false)
                        }
                    }
                }
            }
            line(4, 103, 91, 103)
        }
        "hills" -> {
            // Low sun
            for (y in 20..52) for (x in 52..84) {
                val d = sqrt(((x - 68) * (x - 68) + (y - 36) * (y - 36)).toFloat())
                if (d <= 14f && BAYER_4[y and 3][x and 3] < 11) plot(x, y)
            }
            // 3 dithered rolling hills
            for (x in 4..91) {
                val h1 = (54 + sin(x * 0.065) * 10).toInt()
                val h2 = (70 + sin(x * 0.085 + 1.8) * 9).toInt()
                val h3 = (86 + sin(x * 0.055 + 3.4) * 8).toInt()
                for (y in h1 until h2) if (BAYER_4[y and 3][x and 3] < 4) plot(x, y)
                for (y in h2 until h3) if (BAYER_4[y and 3][x and 3] < 8) plot(x, y)
                for (y in h3..106) if (BAYER_4[y and 3][x and 3] < 13) plot(x, y)
                plot(x, h1); plot(x, h2); plot(x, h3)
            }
            line(4, 107, 91, 107)
        }
        "moon" -> {
            val cx = 48; val cy = 36; val r = 22
            for (y in (cy - r)..(cy + r)) {
                for (x in (cx - r)..(cx + r)) {
                    val d = sqrt(((x - cx) * (x - cx) + (y - cy) * (y - cy)).toFloat())
                    if (d <= r) {
                        val crater1 = sqrt(((x - 41) * (x - 41) + (y - 29) * (y - 29)).toFloat()) < 5f
                        val crater2 = sqrt(((x - 56) * (x - 56) + (y - 40) * (y - 40)).toFloat()) < 6f
                        val crater3 = sqrt(((x - 45) * (x - 45) + (y - 45) * (y - 45)).toFloat()) < 3.5f
                        val shade = if (crater1 || crater2 || crater3) 12 else 5
                        if (BAYER_4[y and 3][x and 3] < shade || d > r - 1.3f) plot(x, y)
                    }
                }
            }
            // Calm sea reflections
            line(6, 68, 90, 68)
            for (i in 0..9) {
                val y = 72 + i * 4
                val half = (30 - i * 2).coerceAtLeast(6)
                for (x in (cx - half)..(cx + half)) {
                    if ((x + i * 3) % 5 != 0) plot(x, y)
                }
            }
        }
        "rays" -> {
            val cx = 48; val cy = 88
            line(4, cy, 91, cy)
            for (y in 8..cy) {
                for (x in 4..91) {
                    val dx = (x - cx).toFloat()
                    val dy = (cy - y).toFloat()
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist <= 16f) {
                        plot(x, y)
                    } else if (dist <= 76f) {
                        val ang = kotlin.math.atan2(dy, dx)
                        val sector = ((ang / PI) * 18.0).toInt()
                        if (sector % 2 == 0) {
                            val fade = ((1f - dist / 78f) * 12f).toInt().coerceIn(2, 12)
                            if (BAYER_4[y and 3][x and 3] < fade) plot(x, y)
                        }
                    }
                }
            }
        }
        "cassette" -> {
            rectOutline(8, 22, 87, 86, 2)
            ditherRect(10, 24, 85, 30, 0.25f)
            rectOutline(15, 32, 80, 62, 1)
            // Two spools
            for (cx in listOf(32, 64)) {
                val cy = 47
                for (y in (cy - 10)..(cy + 10)) for (x in (cx - 10)..(cx + 10)) {
                    val d = sqrt(((x - cx) * (x - cx) + (y - cy) * (y - cy)).toFloat())
                    if (d in 8.2f..10f || d in 3.2f..4.8f) plot(x, y)
                }
            }
            rectOutline(42, 42, 54, 52, 1)
            ditherRect(43, 43, 53, 51, 0.5f)
            // Bottom trapezoid
            line(20, 86, 26, 70); line(76, 86, 70, 70); line(26, 70, 70, 70)
            for (cx in listOf(34, 62)) {
                rectOutline(cx - 2, 76, cx + 2, 80, 1)
            }
            // Corner screws
            listOf(12 to 26, 83 to 26, 12 to 82, 83 to 82).forEach { (sx, sy) ->
                plot(sx, sy); plot(sx - 1, sy); plot(sx + 1, sy); plot(sx, sy - 1); plot(sx, sy + 1)
            }
        }
        "floppy" -> {
            rectOutline(14, 14, 81, 96, 2)
            // Top bevel corner
            plot(80, 15, false); plot(81, 15, false); plot(81, 16, false)
            // Metal shutter
            rectOutline(28, 14, 68, 44, 1)
            ditherRect(29, 15, 67, 43, 0.35f)
            rectOutline(54, 19, 63, 39, 1)
            ditherRect(55, 20, 62, 38, 0.0f)
            // Label
            rectOutline(22, 52, 73, 96, 1)
            ditherRect(23, 53, 72, 60, 0.75f)
            line(28, 69, 67, 69)
            line(28, 78, 67, 78)
            line(28, 87, 56, 87)
            // Write-protect notch
            rectOutline(18, 86, 20, 90, 1)
        }
        "equaliser" -> {
            val heights = listOf(6, 11, 8, 14, 10, 13, 5, 9, 12, 7)
            val peaks = listOf(8, 13, 10, 15, 11, 14, 7, 11, 13, 9)
            heights.forEachIndexed { idx, cnt ->
                val x0 = 8 + idx * 8
                val x1 = x0 + 5
                for (b in 0 until cnt) {
                    val y1 = 96 - b * 5
                    val y0 = y1 - 3
                    ditherRect(x0, y0, x1, y1, if (b > 9) 1f else 0.75f)
                    rectOutline(x0, y0, x1, y1, 1)
                }
                val py = 96 - peaks[idx] * 5 - 2
                line(x0, py, x1, py)
            }
            line(6, 100, 89, 100)
        }
        "telly" -> {
            // Antennas
            line(34, 12, 46, 26); line(62, 12, 50, 26)
            // Outer cabinet
            rectOutline(10, 26, 85, 88, 2)
            // Inner CRT screen
            rectOutline(16, 32, 71, 82, 1)
            // Test pattern circle & crosshair
            val cx = 43; val cy = 57; val r = 19
            for (y in (cy - r)..(cy + r)) for (x in (cx - r)..(cx + r)) {
                val d = sqrt(((x - cx) * (x - cx) + (y - cy) * (y - cy)).toFloat())
                if (d in (r - 1.2f)..r.toFloat()) plot(x, y)
            }
            line(16, cy, 71, cy); line(cx, 32, cx, 82)
            // Dithered color bars inside top half
            ditherRect(20, 35, 29, 43, 0.25f)
            ditherRect(30, 35, 39, 43, 0.50f)
            ditherRect(47, 35, 56, 43, 0.75f)
            ditherRect(57, 35, 66, 43, 1.0f)
            // Side dials & speaker grille
            rectOutline(75, 36, 81, 42, 1)
            rectOutline(75, 48, 81, 54, 1)
            for (sy in 62..80 step 3) line(75, sy, 81, sy)
            // Stand feet
            line(20, 89, 16, 95); line(75, 89, 79, 95)
        }
        "cubes" -> {
            val centers = listOf(48 to 34, 30 to 60, 66 to 60, 48 to 86)
            centers.forEach { (cx, cy) ->
                val s = 16
                // Top diamond
                for (dy in 0..s) {
                    val hw = s - kotlin.math.abs(dy - s / 2) * 2
                    for (dx in -hw..hw) {
                        val x = cx + dx; val y = cy - s + dy
                        if (BAYER_4[y and 3][x and 3] < 3) plot(x, y)
                    }
                }
                // Left face (medium dither) & Right face (dark dither)
                for (i in 0..s) {
                    for (j in 0..s) {
                        val lx = cx - s + i
                        val ly = cy - s / 2 + i / 2 + j
                        if (BAYER_4[ly and 3][lx and 3] < 7) plot(lx, ly)
                        val rx = cx + i
                        val ry = cy + j - i / 2
                        if (BAYER_4[ry and 3][rx and 3] < 12) plot(rx, ry)
                    }
                }
                // Crisp wireframe edges
                line(cx, cy - s, cx + s, cy - s / 2)
                line(cx, cy - s, cx - s, cy - s / 2)
                line(cx - s, cy - s / 2, cx, cy)
                line(cx + s, cy - s / 2, cx, cy)
                line(cx - s, cy - s / 2, cx - s, cy + s / 2)
                line(cx, cy, cx, cy + s)
                line(cx + s, cy - s / 2, cx + s, cy + s / 2)
                line(cx - s, cy + s / 2, cx, cy + s)
                line(cx + s, cy + s / 2, cx, cy + s)
            }
        }
        "globe" -> {
            val cx = 48; val cy = 56; val r = 34
            // Stars around globe
            listOf(12 to 16, 82 to 20, 14 to 92, 84 to 88, 26 to 12).forEach { (sx, sy) ->
                plot(sx, sy); plot(sx - 1, sy); plot(sx + 1, sy); plot(sx, sy - 1); plot(sx, sy + 1)
            }
            for (y in (cy - r)..(cy + r)) for (x in (cx - r)..(cx + r)) {
                val dx = (x - cx).toFloat(); val dy = (y - cy).toFloat()
                val d = sqrt(dx * dx + dy * dy)
                if (d in (r - 1.3f)..r.toFloat()) plot(x, y)
                else if (d < r) {
                    // Subtle shading on right hemisphere
                    if (dx > 6f && BAYER_4[y and 3][x and 3] < ((dx / r) * 7f).toInt()) plot(x, y)
                }
            }
            line(cx - r, cy, cx + r, cy)
            line(cx, cy - r, cx, cy + r)
            // Latitude & longitude ellipses
            for (deg in 0 until 360 step 2) {
                val rad = deg * PI / 180.0
                plot((cx + cos(rad) * r * 0.55).roundToInt(), (cy + sin(rad) * r).roundToInt())
                plot((cx + cos(rad) * r).roundToInt(), (cy + sin(rad) * r * 0.5).roundToInt())
                plot((cx + cos(rad) * r * 0.85).roundToInt(), (cy + sin(rad) * r * 0.25 - r * 0.45).roundToInt())
                plot((cx + cos(rad) * r * 0.85).roundToInt(), (cy + sin(rad) * r * 0.25 + r * 0.45).roundToInt())
            }
        }
    }

    bmp.setPixels(px, 0, w, 0, 0, w, h)
    bitmapCache[key] = bmp
    return bmp
}

fun DrawScope.drawLockScreenArtCompose(artId: String, ink: Color) {
    if (artId == "plain") return
    val inkArgb = ink.toArgb()
    val bmp = build1BitBitmap(artId, inkArgb) ?: renderProceduralArtBitmap(artId, inkArgb)
    val img: ImageBitmap = bmp.asImageBitmap()
    val scale = minOf(size.width / img.width.toFloat(), size.height / img.height.toFloat())
    val dw = (img.width * scale).roundToInt().coerceAtLeast(1)
    val dh = (img.height * scale).roundToInt().coerceAtLeast(1)
    val ox = ((size.width - dw) / 2f).roundToInt()
    val oy = ((size.height - dh) / 2f).roundToInt()
    drawImage(
        image = img,
        dstOffset = IntOffset(ox, oy),
        dstSize = IntSize(dw, dh),
        filterQuality = FilterQuality.None,
    )
}

private fun applyLockScreenWallpaper(ctx: Context, artId: String, colors: SmarterLcdColors): Boolean {
    return runCatching {
        val w = 1080
        val h = 2400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(colors.bg.toArgb())

        if (artId != "plain") {
            val inkArgb = colors.ink.toArgb()
            val artBmp = build1BitBitmap(artId, inkArgb) ?: renderProceduralArtBitmap(artId, inkArgb)
            val targetW = (w * 0.78f).roundToInt()
            val targetH = (targetW * (artBmp.height.toFloat() / artBmp.width.toFloat())).roundToInt()
            val left = (w - targetW) / 2
            val top = (h * 0.43f).roundToInt()
            val paint = Paint().apply {
                isFilterBitmap = false
                isAntiAlias = false
            }
            c.drawBitmap(
                artBmp,
                null,
                android.graphics.Rect(left, top, left + targetW, top + targetH),
                paint,
            )
        }

        val wm = WallpaperManager.getInstance(ctx)
        wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
        true
    }.getOrDefault(false)
}

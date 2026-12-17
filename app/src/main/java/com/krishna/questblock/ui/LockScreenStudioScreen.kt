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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.roundToInt

data class LockScreenArtSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val detailDesc: String,
)

val LOCK_SCREEN_ARTS: List<LockScreenArtSpec> = listOf(
    LockScreenArtSpec("plain", "Plain", "Just the color", "Pure monochrome LCD surface with zero distractions."),
    LockScreenArtSpec("bonsai", "Bonsai", "A quiet desk tree", "1-bit dithered bonsai tree in a shallow ceramic tray."),
    LockScreenArtSpec("saturn", "Saturn", "Ringed planet in space", "1-bit dithered Saturn floating among distant stars."),
    LockScreenArtSpec("lighthouse", "Lighthouse", "Beacon on a rocky cliff", "Coastal lighthouse sweeping beams across calm waves."),
    LockScreenArtSpec("retropc", "Retro PC", "1984 desktop companion", "Classic compact workstation with a smiling pixel screen."),
    LockScreenArtSpec("fuji", "Mount Fuji", "Rising sun and clouds", "1-bit dithered Mount Fuji framed by drifting clouds."),
    LockScreenArtSpec("walkman", "Walkman", "Portable tape player", "Retro cassette Walkman with wired headphones."),
    LockScreenArtSpec("astronaut", "Astronaut", "Drifting in orbit", "1-bit dithered astronaut floating among starlight."),
    LockScreenArtSpec("turntable", "Turntable", "Spinning vinyl deck", "Classic analog record deck with dithered platter."),
    LockScreenArtSpec("coffee", "Coffee", "Morning cup on saucer", "Steaming ceramic mug rendered in crisp 1-bit ink."),
    LockScreenArtSpec("handheld", "Handheld", "Pocket game console", "Classic 1-bit pocket console with D-pad and buttons."),
    LockScreenArtSpec("cat", "Cat", "Curled-up sleeper", "Quiet 1-bit pixel cat napping peacefully."),
    LockScreenArtSpec("bicycle", "Bicycle", "Vintage road bike", "Classic steel-frame road bicycle in side profile."),
    LockScreenArtSpec("origami", "Origami", "Folded paper crane", "Crisp geometric paper crane with dithered facets."),
    LockScreenArtSpec("telescope", "Telescope", "Stargazing tripod", "Refractor telescope aimed at a crescent moon."),
    LockScreenArtSpec("train", "Locomotive", "Retro steam train", "Classic steam locomotive puffing along the rails."),
    LockScreenArtSpec("camera", "Camera", "35mm rangefinder", "Classic mechanical film camera in 1-bit ink."),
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
                        Toast.makeText(ctx, "${art.title} set on lock & device wallpaper", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Could not update device wallpaper", Toast.LENGTH_SHORT).show()
                    }
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isCurrent) "ON LOCK & WALLPAPER · SET AGAIN" else "SET LOCK & WALLPAPER",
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
                .height(420.dp)
                .border(1.5.dp, uiColors.ink)
                .background(previewColors.bg)
                .padding(18.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top-left Android lock clock + date (matching d2522069 layout)
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                    Spacer(Modifier.height(6.dp))
                    Text(timeStr, color = previewColors.ink, fontFamily = LcdMono, fontSize = 42.sp, fontWeight = FontWeight.Light, letterSpacing = 2.sp)
                    Spacer(Modifier.height(2.dp))
                    Text("$dateStr · 7:00", color = previewColors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                }

                // Vertically centered 1-bit Nano Banana artwork
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                ) {
                    drawLockScreenArtCompose(art.id, previewColors.ink)
                }

                // Bottom-center lock icon + device label
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(width = 10.dp, height = 8.dp)
                            .border(1.dp, previewColors.muted),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Krishna's Android", color = previewColors.muted, fontFamily = LcdMono, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

fun DrawScope.drawLockScreenArtCompose(artId: String, ink: Color) {
    if (artId == "plain") return
    val bmp = build1BitBitmap(artId, ink.toArgb()) ?: return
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

fun applyLockScreenWallpaper(ctx: Context, artId: String, colors: SmarterLcdColors): Boolean {
    return runCatching {
        val wmSys = ctx.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager
        val realBounds = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && wmSys != null) {
            wmSys.currentWindowMetrics.bounds
        } else null
        val dm = ctx.resources.displayMetrics
        val w = (realBounds?.width() ?: dm.widthPixels).coerceAtLeast(720)
        val h = (realBounds?.height() ?: dm.heightPixels).coerceAtLeast(1280)

        val bgArgb = colors.bg.toArgb()
        val inkArgb = colors.ink.toArgb()
        val lockBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val lc = android.graphics.Canvas(lockBmp)
        lc.drawColor(bgArgb)

        if (artId != "plain") {
            val rows = LockScreenBitmaps.getRows(artId)
            val srcW = LockScreenBitmaps.WIDTH
            val srcH = LockScreenBitmaps.HEIGHT
            if (rows != null) {
                // Exact integer pixel scale so every 1-bit pixel is a razor-sharp square (no fractional jag/blur)
                val maxW = (w * 0.80f).toInt()
                val maxH = (h * 0.56f).toInt()
                val scale = minOf(maxW / srcW, maxH / srcH).coerceAtLeast(1)
                val targetW = srcW * scale
                val targetH = srcH * scale
                val left = (w - targetW) / 2
                val top = (h - targetH) / 2

                val paint = Paint().apply {
                    color = inkArgb
                    style = Paint.Style.FILL
                    isAntiAlias = false
                    isDither = false
                    isFilterBitmap = false
                }
                for (y in 0 until minOf(srcH, rows.size)) {
                    val hex = rows[y]
                    val py = top + y * scale
                    var x = 0
                    for (byteIdx in 0 until (srcW / 8)) {
                        val pos = byteIdx * 2
                        if (pos + 2 > hex.length) break
                        val b = hex.substring(pos, pos + 2).toInt(16)
                        for (bit in 0 until 8) {
                            if ((b and (1 shl (7 - bit))) != 0) {
                                val px = left + x * scale
                                lc.drawRect(
                                    px.toFloat(),
                                    py.toFloat(),
                                    (px + scale).toFloat(),
                                    (py + scale).toFloat(),
                                    paint,
                                )
                            }
                            x++
                        }
                    }
                }
            }
        }

        // Also set clean borderless device home/system wallpaper at native screen size
        val sysBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val sc = android.graphics.Canvas(sysBmp)
        sc.drawColor(bgArgb)

        val crop = android.graphics.Rect(0, 0, w, h)
        val wm = WallpaperManager.getInstance(ctx)
        wm.setBitmap(lockBmp, crop, true, WallpaperManager.FLAG_LOCK)
        wm.setBitmap(sysBmp, crop, true, WallpaperManager.FLAG_SYSTEM)
        true
    }.getOrDefault(false)
}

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.SmarterLcdColors
import com.krishna.questblock.data.SmarterPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class LockScreenArtSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val detailDesc: String,
)

val LOCK_SCREEN_ARTS: List<LockScreenArtSpec> = listOf(
    LockScreenArtSpec("plain", "Plain", "Just the color", "Pure monochrome LCD surface with zero distractions."),
    LockScreenArtSpec("grid", "Grid", "A striped sun over a floor of lines", "A retro horizon grid under a banded sun."),
    LockScreenArtSpec("skyline", "Skyline", "A city at night", "Geometric towers silhouetted against a quiet sky."),
    LockScreenArtSpec("hills", "Hills", "Rolling hills, low sun", "Layered contour ridges under a low monochrome sun."),
    LockScreenArtSpec("moon", "Moon", "A full moon over a calm sea", "A crisp lunar disc reflecting over still water lines."),
    LockScreenArtSpec("rays", "Rays", "A rising sun", "Radiating monochrome sunbeams rising from the horizon."),
    LockScreenArtSpec("cassette", "Cassette", "A tape cassette", "A tape cassette, wound part of the way."),
    LockScreenArtSpec("floppy", "Floppy", "A floppy disk", "Classic 3.5-inch magnetic storage shell with shutter."),
    LockScreenArtSpec("equaliser", "Equaliser", "A hi-fi level display", "Segmented stereo bar meters frozen mid-beat."),
    LockScreenArtSpec("telly", "Telly", "A television test pattern", "Broadcast calibration bars and reticle rings."),
    LockScreenArtSpec("cubes", "Cubes", "Stacked cubes", "Isometric wireframe blocks arranged in a calm stack."),
    LockScreenArtSpec("globe", "Globe", "A wire globe", "Meridians and parallels on a retro wireframe sphere."),
)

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
                        .size(40.dp)
                        .border(1.dp, uiColors.border)
                        .padding(4.dp),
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

        // Set as lock screen button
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

        // 9 palette swatches row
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

        // LIGHT / DARK toggle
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

        // Live phone lock-screen preview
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
                Spacer(Modifier.height(16.dp))
                Text(dateStr, color = previewColors.muted, fontFamily = LcdMono, fontSize = 11.sp)
                Text(timeStr, color = previewColors.ink, fontFamily = LcdMono, fontSize = 40.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(28.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                ) {
                    drawLockScreenArtCompose(art.id, previewColors.ink)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun DrawScope.drawLockScreenArtCompose(artId: String, ink: Color) {
    val w = size.width
    val h = size.height
    val strokeW = (size.minDimension * 0.022f).coerceIn(1.2f, 4f)
    val stroke = Stroke(width = strokeW)
    when (artId) {
        "plain" -> Unit
        "cassette" -> {
            val l = w * 0.08f; val t = h * 0.16f; val bw = w * 0.84f; val bh = h * 0.68f
            drawRect(ink, Offset(l, t), Size(bw, bh), style = stroke)
            drawRect(ink, Offset(l + bw * 0.08f, t + bh * 0.12f), Size(bw * 0.84f, bh * 0.50f), style = stroke)
            val cy = t + bh * 0.37f
            val r = bh * 0.13f
            drawCircle(ink, r, Offset(l + bw * 0.32f, cy), style = stroke)
            drawCircle(ink, r * 0.45f, Offset(l + bw * 0.32f, cy), style = stroke)
            drawCircle(ink, r, Offset(l + bw * 0.68f, cy), style = stroke)
            drawCircle(ink, r * 0.45f, Offset(l + bw * 0.68f, cy), style = stroke)
            drawRect(ink, Offset(l + bw * 0.43f, cy - r * 0.55f), Size(bw * 0.14f, r * 1.1f), style = stroke)
            // Bottom trapezoid bridge
            val bt = t + bh * 0.72f
            drawLine(ink, Offset(l + bw * 0.18f, t + bh), Offset(l + bw * 0.24f, bt), strokeW)
            drawLine(ink, Offset(l + bw * 0.82f, t + bh), Offset(l + bw * 0.76f, bt), strokeW)
            drawLine(ink, Offset(l + bw * 0.24f, bt), Offset(l + bw * 0.76f, bt), strokeW)
            drawCircle(ink, strokeW * 1.4f, Offset(l + bw * 0.34f, t + bh * 0.86f), style = stroke)
            drawCircle(ink, strokeW * 1.4f, Offset(l + bw * 0.66f, t + bh * 0.86f), style = stroke)
        }
        "grid" -> {
            val hy = h * 0.52f
            val r = minOf(w, h) * 0.26f
            val cx = w * 0.5f
            drawCircle(ink, r, Offset(cx, hy - r * 0.2f), style = stroke)
            for (i in 0..4) {
                val y = hy - r * 0.2f + i * (r * 0.2f)
                drawLine(ink, Offset(cx - r, y), Offset(cx + r, y), strokeW)
            }
            for (i in 0..5) {
                val y = hy + i * ((h - hy) / 5f)
                drawLine(ink, Offset(w * 0.05f, y), Offset(w * 0.95f, y), strokeW)
            }
            for (i in -3..3) {
                drawLine(ink, Offset(cx + i * w * 0.06f, hy), Offset(cx + i * w * 0.16f, h), strokeW)
            }
        }
        "skyline" -> {
            val base = h * 0.88f
            val bars = listOf(0.12f to 0.45f, 0.24f to 0.68f, 0.36f to 0.38f, 0.48f to 0.78f, 0.62f to 0.54f, 0.74f to 0.64f)
            drawLine(ink, Offset(w * 0.06f, base), Offset(w * 0.94f, base), strokeW)
            bars.forEach { (xFrac, hFrac) ->
                val bw = w * 0.11f
                val bh = h * hFrac * 0.78f
                drawRect(ink, Offset(w * xFrac, base - bh), Size(bw, bh), style = stroke)
            }
        }
        "hills" -> {
            drawCircle(ink, minOf(w, h) * 0.16f, Offset(w * 0.72f, h * 0.32f), style = stroke)
            for (layer in 0..2) {
                val yBase = h * (0.56f + layer * 0.14f)
                var prev = Offset(w * 0.05f, yBase)
                for (step in 1..20) {
                    val x = w * 0.05f + (w * 0.9f) * (step / 20f)
                    val y = yBase - sin(step * 0.45f + layer * 1.4f).toFloat() * (h * 0.08f)
                    val cur = Offset(x, y)
                    drawLine(ink, prev, cur, strokeW)
                    prev = cur
                }
            }
        }
        "moon" -> {
            drawCircle(ink, minOf(w, h) * 0.22f, Offset(w * 0.5f, h * 0.34f), style = stroke)
            for (i in 0..5) {
                val y = h * (0.64f + i * 0.06f)
                val half = w * (0.34f - i * 0.045f)
                drawLine(ink, Offset(w * 0.5f - half, y), Offset(w * 0.5f + half, y), strokeW)
            }
        }
        "rays" -> {
            val cx = w * 0.5f; val cy = h * 0.82f
            drawLine(ink, Offset(w * 0.06f, cy), Offset(w * 0.94f, cy), strokeW)
            drawCircle(ink, minOf(w, h) * 0.18f, Offset(cx, cy), style = stroke)
            for (deg in 15..165 step 15) {
                val rad = deg * PI / 180.0
                val x1 = cx + cos(rad).toFloat() * (minOf(w, h) * 0.24f)
                val y1 = cy - sin(rad).toFloat() * (minOf(w, h) * 0.24f)
                val x2 = cx + cos(rad).toFloat() * (minOf(w, h) * 0.52f)
                val y2 = cy - sin(rad).toFloat() * (minOf(w, h) * 0.52f)
                drawLine(ink, Offset(x1, y1), Offset(x2, y2), strokeW)
            }
        }
        "floppy" -> {
            val s = minOf(w, h) * 0.72f
            val l = (w - s) / 2f; val t = (h - s) / 2f
            drawRect(ink, Offset(l, t), Size(s, s), style = stroke)
            drawRect(ink, Offset(l + s * 0.20f, t), Size(s * 0.55f, s * 0.34f), style = stroke)
            drawRect(ink, Offset(l + s * 0.54f, t + s * 0.06f), Size(s * 0.12f, s * 0.22f), style = stroke)
            drawRect(ink, Offset(l + s * 0.14f, t + s * 0.48f), Size(s * 0.72f, s * 0.52f), style = stroke)
            drawLine(ink, Offset(l + s * 0.22f, t + s * 0.64f), Offset(l + s * 0.78f, t + s * 0.64f), strokeW)
            drawLine(ink, Offset(l + s * 0.22f, t + s * 0.78f), Offset(l + s * 0.78f, t + s * 0.78f), strokeW)
        }
        "equaliser" -> {
            val heights = listOf(4, 7, 5, 9, 6, 8, 3, 6)
            val colW = (w * 0.84f) / heights.size
            heights.forEachIndexed { idx, count ->
                val x = w * 0.08f + idx * colW + colW * 0.15f
                for (b in 0 until count) {
                    val y = h * 0.86f - b * (h * 0.075f)
                    drawRect(ink, Offset(x, y), Size(colW * 0.7f, h * 0.045f), style = stroke)
                }
            }
        }
        "telly" -> {
            val l = w * 0.1f; val t = h * 0.15f; val bw = w * 0.8f; val bh = h * 0.7f
            drawRect(ink, Offset(l, t), Size(bw, bh), style = stroke)
            drawCircle(ink, minOf(bw, bh) * 0.34f, Offset(w * 0.5f, h * 0.5f), style = stroke)
            drawLine(ink, Offset(l, h * 0.5f), Offset(l + bw, h * 0.5f), strokeW)
            drawLine(ink, Offset(w * 0.5f, t), Offset(w * 0.5f, t + bh), strokeW)
            for (i in 1..4) {
                val x = l + bw * (i / 5f)
                drawLine(ink, Offset(x, t), Offset(x, t + bh * 0.22f), strokeW)
            }
        }
        "cubes" -> {
            val s = minOf(w, h) * 0.28f
            val origins = listOf(
                Offset(w * 0.36f, h * 0.24f),
                Offset(w * 0.22f, h * 0.48f),
                Offset(w * 0.50f, h * 0.48f),
            )
            origins.forEach { o ->
                drawRect(ink, o, Size(s, s), style = stroke)
                drawRect(ink, Offset(o.x + s * 0.28f, o.y - s * 0.22f), Size(s, s), style = stroke)
                drawLine(ink, o, Offset(o.x + s * 0.28f, o.y - s * 0.22f), strokeW)
                drawLine(ink, Offset(o.x + s, o.y), Offset(o.x + s * 1.28f, o.y - s * 0.22f), strokeW)
                drawLine(ink, Offset(o.x + s, o.y + s), Offset(o.x + s * 1.28f, o.y + s * 0.78f), strokeW)
            }
        }
        "globe" -> {
            val cx = w * 0.5f; val cy = h * 0.5f
            val r = minOf(w, h) * 0.36f
            drawCircle(ink, r, Offset(cx, cy), style = stroke)
            drawLine(ink, Offset(cx - r, cy), Offset(cx + r, cy), strokeW)
            drawLine(ink, Offset(cx, cy - r), Offset(cx, cy + r), strokeW)
            drawOval(ink, Offset(cx - r * 0.55f, cy - r), Size(r * 1.1f, r * 2f), style = stroke)
            drawOval(ink, Offset(cx - r, cy - r * 0.5f), Size(r * 2f, r), style = stroke)
        }
    }
}

private fun applyLockScreenWallpaper(ctx: Context, artId: String, colors: SmarterLcdColors): Boolean {
    return runCatching {
        val w = 1080
        val h = 2400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        c.drawColor(colors.bg.toArgb())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.ink.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }

        // Draw centered artwork in middle-lower zone so system lock clock sits cleanly above it
        val left = w * 0.14f
        val top = h * 0.44f
        val aw = w * 0.72f
        val ah = h * 0.24f

        when (artId) {
            "plain" -> Unit
            "cassette" -> {
                c.drawRect(left, top, left + aw, top + ah, paint)
                c.drawRect(left + aw * 0.08f, top + ah * 0.12f, left + aw * 0.92f, top + ah * 0.62f, paint)
                val cy = top + ah * 0.37f
                val r = ah * 0.13f
                c.drawCircle(left + aw * 0.32f, cy, r, paint)
                c.drawCircle(left + aw * 0.32f, cy, r * 0.45f, paint)
                c.drawCircle(left + aw * 0.68f, cy, r, paint)
                c.drawCircle(left + aw * 0.68f, cy, r * 0.45f, paint)
                c.drawRect(left + aw * 0.43f, cy - r * 0.55f, left + aw * 0.57f, cy + r * 0.55f, paint)
                val bt = top + ah * 0.72f
                c.drawLine(left + aw * 0.18f, top + ah, left + aw * 0.24f, bt, paint)
                c.drawLine(left + aw * 0.82f, top + ah, left + aw * 0.76f, bt, paint)
                c.drawLine(left + aw * 0.24f, bt, left + aw * 0.76f, bt, paint)
                c.drawCircle(left + aw * 0.34f, top + ah * 0.86f, 10f, paint)
                c.drawCircle(left + aw * 0.66f, top + ah * 0.86f, 10f, paint)
            }
            "grid" -> {
                val hy = top + ah * 0.52f
                val cx = w * 0.5f
                val r = ah * 0.32f
                c.drawCircle(cx, hy - r * 0.2f, r, paint)
                for (i in 0..5) {
                    val y = hy + i * (ah * 0.14f)
                    c.drawLine(left, y, left + aw, y, paint)
                }
                for (i in -3..3) {
                    c.drawLine(cx + i * aw * 0.08f, hy, cx + i * aw * 0.2f, hy + ah * 0.7f, paint)
                }
            }
            "moon" -> {
                c.drawCircle(w * 0.5f, top + ah * 0.32f, ah * 0.26f, paint)
                for (i in 0..5) {
                    val y = top + ah * (0.72f + i * 0.08f)
                    val half = aw * (0.38f - i * 0.05f)
                    c.drawLine(w * 0.5f - half, y, w * 0.5f + half, y, paint)
                }
            }
            "globe" -> {
                val cx = w * 0.5f; val cy = top + ah * 0.5f; val r = ah * 0.46f
                c.drawCircle(cx, cy, r, paint)
                c.drawLine(cx - r, cy, cx + r, cy, paint)
                c.drawLine(cx, cy - r, cx, cy + r, paint)
                c.drawOval(cx - r * 0.55f, cy - r, cx + r * 0.55f, cy + r, paint)
                c.drawOval(cx - r, cy - r * 0.5f, cx + r, cy + r * 0.5f, paint)
            }
            else -> {
                // Crisp framed geometric fallback for Skyline/Hills/Rays/Floppy/Equaliser/Telly/Cubes
                c.drawRect(left, top, left + aw, top + ah, paint)
                c.drawCircle(w * 0.5f, top + ah * 0.5f, ah * 0.3f, paint)
                c.drawLine(left, top + ah * 0.5f, left + aw, top + ah * 0.5f, paint)
            }
        }

        val wm = WallpaperManager.getInstance(ctx)
        wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
        true
    }.getOrDefault(false)
}

package com.krishna.questblock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna.questblock.data.SmarterLcdColors
import kotlinx.coroutines.delay

val LcdMono = FontFamily.Monospace

@Composable
fun LcdDottedDivider(
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier.fillMaxWidth().height(1.dp),
) {
    Canvas(modifier = modifier) {
        drawLine(
            color = colors.border,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f), 0f),
        )
    }
}

@Composable
fun LcdFrameBox(
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier,
    padding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.border)
            .padding(padding),
        content = content,
    )
}

@Composable
fun LcdInvertedPill(
    text: String,
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(colors.pillBg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = colors.pillFg,
            fontFamily = LcdMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
fun LcdToggleBadge(
    label: String,
    active: Boolean,
    colors: SmarterLcdColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .border(1.dp, colors.border)
            .background(if (active) colors.pillBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) colors.pillFg else colors.ink,
            fontFamily = LcdMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
fun LcdSegmentedBar(
    label: String,
    value: Int,
    colors: SmarterLcdColors,
    onChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = colors.muted, fontFamily = LcdMono, fontSize = 12.sp)
            Text(value.toString(), color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .border(1.dp, colors.border)
                    .clickable { if (value > 1) onChange(value - 1) },
                contentAlignment = Alignment.Center,
            ) {
                Text("-", color = colors.ink, fontFamily = LcdMono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            for (i in 1..10) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(16.dp)
                        .border(1.dp, colors.border)
                        .background(if (i <= value) colors.ink else Color.Transparent)
                        .clickable { onChange(i) },
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .border(1.dp, colors.border)
                    .clickable { if (value < 10) onChange(value + 1) },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = colors.ink, fontFamily = LcdMono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LcdBackHeader(
    title: String,
    colors: SmarterLcdColors,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("<  ", color = colors.ink, fontFamily = LcdMono, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = title,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun LcdBatteryIcon(
    percent: Int,
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier.size(width = 24.dp, height = 12.dp),
) {
    Canvas(modifier = modifier) {
        val bodyW = size.width * 0.86f
        val stroke = 1.3.dp.toPx()
        drawRect(
            color = colors.ink,
            topLeft = Offset(0f, 0f),
            size = Size(bodyW, size.height),
            style = Stroke(width = stroke),
        )
        drawRect(
            color = colors.ink,
            topLeft = Offset(bodyW, size.height * 0.25f),
            size = Size(size.width - bodyW, size.height * 0.5f),
        )
        val bars = ((percent.coerceIn(0, 100) + 15) / 25).coerceIn(0, 4)
        val pad = stroke * 1.6f
        val innerW = bodyW - pad * 2f
        val barW = (innerW - (3 * 1.5.dp.toPx())) / 4f
        for (i in 0 until bars) {
            drawRect(
                color = colors.ink,
                topLeft = Offset(pad + i * (barW + 1.5.dp.toPx()), pad),
                size = Size(barW.coerceAtLeast(1f), (size.height - pad * 2f).coerceAtLeast(1f)),
            )
        }
    }
}

@Composable
fun LcdPixelAppGlyph(
    label: String,
    pkg: String,
    colors: SmarterLcdColors,
    modifier: Modifier = Modifier.size(30.dp),
) {
    val lower = (label + " " + pkg).lowercase()
    val iconKey = when {
        "camera" in lower -> "camera"
        "whatsapp" in lower || "telegram" in lower || "signal" in lower -> "chat"
        "message" in lower || "sms" in lower || "mms" in lower || "chat" in lower -> "messages"
        "phone" in lower || "dialer" in lower || "telecom" in lower || "call" in lower -> "phone"
        "contact" in lower -> "contacts"
        "chrome" in lower || "browser" in lower || "firefox" in lower || "brave" in lower || "edge" in lower || "opera" in lower || "duckduckgo" in lower -> "browser"
        "gmail" in lower || "mail" in lower || "outlook" in lower -> "mail"
        "calendar" in lower -> "calendar"
        "clock" in lower || "alarm" in lower || "timer" in lower -> "clock"
        "spotify" in lower || "music" in lower || "audio" in lower || "podcast" in lower || "ytmusic" in lower -> "music"
        "anki" in lower || "flashcard" in lower -> "cards"
        "duolingo" in lower || "learn" in lower || "study" in lower -> "study"
        "book" in lower || "kindle" in lower || "epub" in lower -> "book"
        "note" in lower || "keep" in lower || "memo" in lower || "docs" in lower || "pdf" in lower || "reader" in lower || "journal" in lower || "obsidian" in lower || "notion" in lower || "word" in lower || "office" in lower -> "notes"
        "calc" in lower -> "calc"
        "gallery" in lower || "photo" in lower -> "gallery"
        "maps" in lower || "navigation" in lower || "waze" in lower || "earth" in lower -> "maps"
        "uber" in lower || "ola" in lower || "rapido" in lower || "cab" in lower -> "car"
        "swiggy" in lower || "zomato" in lower || "food" in lower -> "food"
        "compass" in lower -> "compass"
        "weather" in lower -> "weather"
        "flashlight" in lower || "torch" in lower -> "torch"
        "recorder" in lower || "voice" in lower || "mic" in lower -> "mic"
        "termux" in lower || "terminal" in lower || "shell" in lower -> "terminal"
        "github" in lower || "git" in lower || "vscode" in lower || "code" in lower -> "code"
        "wallet" in lower || "pay" in lower || "bank" in lower || "upi" in lower || "gpay" in lower || "phonepe" in lower || "paytm" in lower -> "wallet"
        "news" in lower || "rss" in lower -> "news"
        "translate" in lower || "dictionary" in lower -> "translate"
        "health" in lower || "fitness" in lower || "step" in lower || "workout" in lower -> "heart"
        "instagram" in lower || "insta" in lower -> "insta"
        "reddit" in lower -> "reddit"
        "discord" in lower -> "discord"
        "linkedin" in lower -> "briefcase"
        "facebook" in lower -> "social"
        "snapchat" in lower -> "ghost"
        "twitter" in lower || "x.com" in lower -> "spark"
        "youtube" in lower || "video" in lower || "vlc" in lower || "netflix" in lower || "prime" in lower || "hotstar" in lower || "jio" in lower || "mx" in lower -> "video"
        "setting" in lower -> "settings"
        "file" in lower || "drive" in lower || "folder" in lower -> "files"
        "play" in lower || "store" in lower || "vending" in lower || "shop" in lower || "amazon" in lower || "flipkart" in lower || "myntra" in lower || "meesho" in lower -> "store"
        "chess" in lower || "checker" in lower -> "chess"
        "snake" in lower || "brick" in lower || "raider" in lower || "solitaire" in lower || "game" in lower -> "game"
        "questblock" in lower || "focus" in lower -> "questblock"
        "vpn" in lower || "security" in lower || "authenticator" in lower || "lock" in lower -> "shield"
        else -> null
    }

    if (iconKey == null) {
        val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = initial,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    Canvas(modifier = modifier) {
        val u = size.minDimension / 12f
        fun px(x: Int, y: Int, w: Int = 1, h: Int = 1) {
            drawRect(colors.ink, Offset(x * u, y * u), Size(w * u, h * u))
        }
        when (iconKey) {
            "camera" -> {
                px(4, 2, 4, 1); px(1, 3, 10, 1); px(1, 4, 1, 6); px(10, 4, 1, 6); px(1, 9, 10, 1)
                px(5, 5, 2, 1); px(4, 6, 1, 2); px(7, 6, 1, 2); px(5, 8, 2, 1)
            }
            "messages" -> {
                px(1, 2, 10, 1); px(1, 3, 1, 5); px(10, 3, 1, 5); px(1, 8, 3, 1); px(6, 8, 5, 1)
                px(3, 9, 1, 2); px(4, 9, 2, 1)
                px(3, 4, 6, 1); px(3, 6, 4, 1)
            }
            "chat" -> {
                px(2, 1, 8, 1); px(1, 2, 1, 6); px(10, 2, 1, 6); px(2, 8, 2, 1); px(6, 8, 4, 1)
                px(2, 9, 2, 2); px(4, 4, 1, 1); px(6, 4, 1, 1); px(8, 4, 1, 1)
            }
            "phone" -> {
                px(2, 3, 8, 2); px(1, 4, 2, 2); px(9, 4, 2, 2)
                px(4, 6, 4, 1); px(3, 7, 6, 3)
            }
            "contacts" -> {
                px(4, 2, 4, 3); px(2, 7, 8, 3); px(3, 6, 6, 1)
            }
            "browser" -> {
                px(3, 1, 6, 1); px(2, 2, 1, 1); px(9, 2, 1, 1); px(1, 3, 1, 6); px(10, 3, 1, 6)
                px(2, 9, 1, 1); px(9, 9, 1, 1); px(3, 10, 6, 1)
                px(2, 5, 8, 1); px(5, 2, 2, 8)
            }
            "mail" -> {
                px(1, 2, 10, 1); px(1, 3, 1, 7); px(10, 3, 1, 7); px(1, 9, 10, 1)
                px(2, 4, 2, 1); px(4, 5, 1, 1); px(5, 6, 2, 1); px(7, 5, 1, 1); px(8, 4, 2, 1)
            }
            "calendar" -> {
                px(3, 1, 1, 2); px(8, 1, 1, 2)
                px(1, 2, 10, 2); px(1, 4, 1, 7); px(10, 4, 1, 7); px(1, 10, 10, 1)
                px(3, 6, 2, 1); px(7, 6, 2, 1); px(3, 8, 2, 1); px(7, 8, 2, 1)
            }
            "clock" -> {
                px(3, 1, 6, 1); px(2, 2, 1, 1); px(9, 2, 1, 1); px(1, 3, 1, 6); px(10, 3, 1, 6)
                px(2, 9, 1, 1); px(9, 9, 1, 1); px(3, 10, 6, 1)
                px(5, 3, 1, 4); px(5, 6, 4, 1)
            }
            "music" -> {
                px(5, 2, 5, 2); px(5, 4, 1, 5); px(9, 4, 1, 4)
                px(3, 8, 3, 2); px(7, 7, 3, 2)
            }
            "cards" -> {
                px(2, 1, 7, 1); px(2, 2, 1, 7); px(8, 2, 1, 7); px(2, 8, 7, 1)
                px(4, 10, 6, 1); px(9, 4, 1, 6); px(4, 4, 3, 1); px(4, 6, 2, 1)
            }
            "study" -> {
                px(5, 1, 2, 2); px(2, 3, 8, 1); px(1, 4, 10, 2); px(3, 6, 6, 4); px(4, 10, 4, 1)
            }
            "book" -> {
                px(1, 2, 4, 1); px(7, 2, 4, 1); px(1, 3, 1, 7); px(10, 3, 1, 7)
                px(5, 3, 2, 7); px(1, 9, 10, 1)
            }
            "notes" -> {
                px(2, 1, 8, 1); px(2, 2, 1, 9); px(9, 2, 1, 9); px(2, 10, 8, 1)
                px(4, 4, 4, 1); px(4, 6, 4, 1); px(4, 8, 3, 1)
            }
            "calc" -> {
                px(2, 1, 8, 1); px(2, 2, 1, 9); px(9, 2, 1, 9); px(2, 10, 8, 1)
                px(4, 3, 4, 2); px(4, 6, 1, 1); px(6, 6, 1, 1); px(4, 8, 1, 1); px(6, 8, 1, 1)
            }
            "gallery" -> {
                px(1, 2, 10, 1); px(1, 3, 1, 7); px(10, 3, 1, 7); px(1, 9, 10, 1)
                px(3, 4, 2, 2); px(2, 8, 3, 1); px(4, 7, 2, 1); px(6, 6, 2, 2); px(8, 7, 2, 2)
            }
            "maps" -> {
                px(4, 1, 4, 1); px(3, 2, 1, 4); px(8, 2, 1, 4); px(5, 3, 2, 2)
                px(4, 6, 1, 2); px(7, 6, 1, 2); px(5, 8, 2, 3)
            }
            "car" -> {
                px(3, 3, 6, 2); px(1, 5, 10, 3); px(2, 8, 2, 2); px(8, 8, 2, 2)
            }
            "food" -> {
                px(2, 2, 1, 4); px(4, 2, 1, 4); px(3, 5, 1, 5)
                px(8, 2, 2, 4); px(8, 6, 1, 4)
            }
            "compass" -> {
                px(3, 1, 6, 1); px(1, 3, 1, 6); px(10, 3, 1, 6); px(3, 10, 6, 1)
                px(6, 3, 2, 2); px(5, 5, 2, 2); px(4, 7, 2, 2)
            }
            "weather" -> {
                px(4, 2, 4, 1); px(3, 3, 1, 2); px(8, 3, 1, 2); px(2, 5, 8, 1)
                px(1, 6, 1, 3); px(10, 6, 1, 3); px(2, 9, 8, 1)
            }
            "torch" -> {
                px(3, 1, 6, 3); px(4, 4, 4, 7); px(5, 5, 2, 2)
            }
            "mic" -> {
                px(4, 1, 4, 5); px(2, 4, 1, 3); px(9, 4, 1, 3); px(3, 7, 6, 1); px(5, 8, 2, 2); px(3, 10, 6, 1)
            }
            "terminal" -> {
                px(1, 2, 10, 1); px(1, 3, 1, 7); px(10, 3, 1, 7); px(1, 9, 10, 1)
                px(3, 4, 1, 1); px(4, 5, 1, 1); px(3, 6, 1, 1); px(6, 6, 3, 1)
            }
            "code" -> {
                px(3, 3, 1, 1); px(2, 4, 1, 2); px(3, 6, 1, 1)
                px(8, 3, 1, 1); px(9, 4, 1, 2); px(8, 6, 1, 1)
                px(5, 7, 1, 2); px(6, 3, 1, 4)
            }
            "wallet" -> {
                px(1, 3, 10, 1); px(1, 4, 1, 6); px(10, 4, 1, 6); px(1, 9, 10, 1)
                px(7, 6, 3, 2)
            }
            "news" -> {
                px(1, 2, 10, 1); px(1, 3, 1, 7); px(10, 3, 1, 7); px(1, 9, 10, 1)
                px(3, 4, 3, 3); px(7, 4, 2, 1); px(7, 6, 2, 1); px(3, 8, 6, 1)
            }
            "translate" -> {
                px(2, 2, 3, 1); px(1, 3, 1, 5); px(5, 3, 1, 5); px(2, 5, 3, 1)
                px(7, 4, 4, 1); px(8, 5, 2, 4); px(7, 9, 4, 1)
            }
            "heart" -> {
                px(2, 2, 3, 1); px(7, 2, 3, 1); px(1, 3, 10, 3); px(2, 6, 8, 2); px(4, 8, 4, 1); px(5, 9, 2, 1)
            }
            "insta" -> {
                px(2, 1, 8, 1); px(1, 2, 1, 8); px(10, 2, 1, 8); px(2, 10, 8, 1)
                px(8, 3, 1, 1); px(4, 4, 4, 1); px(4, 7, 4, 1); px(4, 5, 1, 2); px(7, 5, 1, 2)
            }
            "reddit" -> {
                px(6, 1, 3, 1); px(5, 2, 1, 2)
                px(2, 4, 8, 1); px(1, 5, 1, 4); px(10, 5, 1, 4); px(2, 9, 8, 1)
                px(4, 6, 1, 1); px(7, 6, 1, 1); px(4, 8, 4, 1)
            }
            "discord" -> {
                px(2, 2, 8, 1); px(1, 3, 1, 6); px(10, 3, 1, 6); px(2, 9, 3, 1); px(7, 9, 3, 1)
                px(4, 5, 1, 2); px(7, 5, 1, 2)
            }
            "briefcase" -> {
                px(4, 2, 4, 1); px(1, 3, 10, 7); px(2, 5, 8, 1)
            }
            "social" -> {
                px(4, 2, 3, 3); px(2, 6, 7, 4); px(8, 3, 2, 2); px(9, 6, 2, 3)
            }
            "ghost" -> {
                px(3, 1, 6, 2); px(2, 3, 8, 6); px(4, 4, 1, 2); px(7, 4, 1, 2)
                px(2, 9, 2, 1); px(5, 9, 2, 1); px(8, 9, 2, 1)
            }
            "spark" -> {
                px(5, 1, 2, 10); px(1, 5, 10, 2); px(3, 3, 6, 6)
            }
            "settings" -> {
                px(5, 1, 2, 2); px(5, 9, 2, 2); px(1, 5, 2, 2); px(9, 5, 2, 2)
                px(3, 3, 6, 1); px(3, 8, 6, 1); px(3, 4, 1, 4); px(8, 4, 1, 4)
                px(5, 5, 2, 2)
            }
            "files" -> {
                px(1, 2, 4, 2); px(1, 4, 10, 1); px(1, 5, 1, 5); px(10, 5, 1, 5); px(1, 9, 10, 1)
            }
            "video" -> {
                px(1, 2, 10, 1); px(1, 3, 1, 7); px(10, 3, 1, 7); px(1, 9, 10, 1)
                px(5, 4, 1, 4); px(6, 5, 1, 2); px(7, 5, 1, 1)
            }
            "store" -> {
                px(4, 1, 4, 1); px(3, 2, 1, 2); px(8, 2, 1, 2)
                px(2, 4, 8, 1); px(2, 5, 1, 5); px(9, 5, 1, 5); px(2, 10, 8, 1)
                px(5, 6, 2, 2)
            }
            "chess" -> {
                px(3, 2, 6, 1); px(4, 3, 4, 3); px(3, 6, 6, 2); px(2, 8, 8, 2)
            }
            "game" -> {
                px(1, 3, 10, 1); px(1, 4, 1, 5); px(10, 4, 1, 5); px(1, 9, 10, 1)
                px(3, 6, 3, 1); px(4, 5, 1, 3); px(8, 5, 1, 1); px(7, 7, 1, 1)
            }
            "questblock" -> {
                px(2, 2, 8, 1); px(2, 3, 1, 5); px(9, 3, 1, 5); px(3, 8, 1, 1); px(8, 8, 1, 1); px(4, 9, 4, 1)
                px(5, 4, 2, 3)
            }
            "shield" -> {
                px(2, 1, 8, 1); px(2, 2, 1, 5); px(9, 2, 1, 5); px(3, 7, 1, 2); px(8, 7, 1, 2); px(4, 9, 4, 1)
                px(5, 4, 2, 3)
            }
        }
    }
}

/**
 * Two-Step Retro LCD T9 Pay Gate for Vault apps:
 * Step 1: Type desired minutes on the T9 keypad (e.g. 57) -> live calculates rounded-up Coins.
 * Step 2: Type that exact Coin PIN on the T9 keypad to pay and unlock.
 */
@Composable
private fun SmarterT9Keypad(
    colors: SmarterLcdColors,
    enabled: Boolean = true,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
) {
    val keys = listOf(
        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("DLT" to "BACK", "0" to "+", "CLR" to "RESET"),
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (key, sub) ->
                    val isAction = key == "DLT" || key == "CLR"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .border(if (isAction) 1.5.dp else 1.dp, if (isAction) colors.ink else colors.border)
                            .background(if (isAction) colors.surface else colors.bg)
                            .clickable(enabled = enabled) {
                                when (key) {
                                    "DLT" -> onDelete()
                                    "CLR" -> onClear()
                                    else -> onDigit(key)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = key,
                                color = colors.ink,
                                fontFamily = LcdMono,
                                fontSize = if (isAction) 13.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isAction) 1.sp else 0.sp,
                            )
                            if (sub.isNotEmpty()) {
                                Text(
                                    text = sub,
                                    color = colors.muted,
                                    fontFamily = LcdMono,
                                    fontSize = 7.sp,
                                    letterSpacing = 0.8.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmarterCoinPayGateView(
    appLabel: String,
    appPkg: String,
    todayMinutes: Int,
    playerCoins: Int,
    surchargePct: Int,
    paying: Boolean,
    statusMsg: String?,
    colors: SmarterLcdColors,
    calcCostForMinutes: (Int) -> Pair<Int, Int>,
    onConfirmPayBlocks: (Int) -> Unit,
    onCancel: () -> Unit,
    onOpenQuests: () -> Unit,
) {
    var step by remember { mutableStateOf(0) } // 0 = enter minutes, 1 = type coin PIN
    var minutesInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var wrongFlash by remember { mutableStateOf(false) }

    val typedMinutes = minutesInput.toIntOrNull()?.coerceIn(1, 120) ?: 0
    val (roundedBlocks, costCoins) = if (typedMinutes > 0) calcCostForMinutes(typedMinutes) else (0 to 0)
    val targetPin = costCoins.coerceAtLeast(1).toString()
    val canAfford = playerCoins >= costCoins && typedMinutes > 0

    LaunchedEffect(step, pinInput, targetPin, canAfford, paying) {
        if (step == 1 && !paying && pinInput.length == targetPin.length && targetPin.isNotEmpty()) {
            if (pinInput == targetPin) {
                if (canAfford) {
                    onConfirmPayBlocks(roundedBlocks)
                } else {
                    wrongFlash = true
                    delay(300)
                    pinInput = ""
                    wrongFlash = false
                }
            } else {
                wrongFlash = true
                delay(240)
                pinInput = ""
                wrongFlash = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LcdInvertedPill(if (step == 0) "STEP 1 · MINUTES" else "STEP 2 · PAY PIN", colors)
            Text(
                text = "BAL: $playerCoins COINS",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LcdPixelAppGlyph(label = appLabel, pkg = appPkg, colors = colors, modifier = Modifier.size(30.dp))
            Text(
                text = appLabel,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${todayMinutes}m today" + if (surchargePct > 0) " · +$surchargePct% routine" else "",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 11.sp,
            )
        }

        // Double-bordered LCD readout panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, colors.ink)
                .padding(3.dp)
                .border(1.dp, colors.border)
                .padding(14.dp),
        ) {
            if (step == 0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "TYPE MINUTES (1-120)",
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = if (minutesInput.isEmpty()) "__ MIN" else "$minutesInput MIN",
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("5", "15", "30", "60").forEach { m ->
                            LcdToggleBadge(
                                label = "${m}M",
                                active = minutesInput == m,
                                colors = colors,
                                onClick = { minutesInput = m },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    LcdDottedDivider(colors)
                    if (typedMinutes > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("ROUNDED UP COST", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp)
                            LcdInvertedPill("$costCoins COINS", colors)
                        }
                        Text(
                            text = if (canAfford) "Tap CONTINUE to enter PIN $costCoins" else "Need $costCoins coins (have $playerCoins)",
                            color = colors.muted,
                            fontFamily = LcdMono,
                            fontSize = 10.sp,
                        )
                    } else {
                        Text(
                            text = "Coins always round up, never down",
                            color = colors.muted,
                            fontFamily = LcdMono,
                            fontSize = 11.sp,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val promptText = when {
                        paying -> "UNLOCKING..."
                        !statusMsg.isNullOrBlank() -> statusMsg.uppercase()
                        !canAfford -> "NEED $costCoins COINS (HAVE $playerCoins)"
                        wrongFlash -> "TYPE $targetPin TO PAY"
                        else -> "$typedMinutes MIN · TYPE COIN PIN"
                    }
                    Text(
                        text = promptText,
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 10.sp,
                        letterSpacing = 1.1.sp,
                        textAlign = TextAlign.Center,
                    )
                    Box(
                        modifier = Modifier
                            .background(colors.pillBg)
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = targetPin.toCharArray().joinToString(" "),
                            color = colors.pillFg,
                            fontFamily = LcdMono,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in targetPin.indices) {
                            val ch = pinInput.getOrNull(i)?.toString() ?: ""
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 42.dp)
                                    .border(if (i < pinInput.length) 1.5.dp else 1.dp, if (i < pinInput.length) colors.ink else colors.border),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ch,
                                    color = colors.ink,
                                    fontFamily = LcdMono,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmarterT9Keypad(
                colors = colors,
                enabled = !paying,
                onDigit = { digit ->
                    if (step == 0) {
                        val cand = (minutesInput + digit).trimStart('0')
                        val v = cand.toIntOrNull() ?: 0
                        if (cand.length <= 3 && v <= 120) minutesInput = cand
                    } else {
                        if (pinInput.length < targetPin.length) pinInput += digit
                    }
                },
                onDelete = {
                    if (step == 0) {
                        if (minutesInput.isNotEmpty()) minutesInput = minutesInput.dropLast(1)
                    } else {
                        if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                    }
                },
                onClear = {
                    if (step == 0) minutesInput = "" else pinInput = ""
                },
            )

            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (step == 0) "NOT NOW" else "EDIT MIN",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.clickable {
                        if (step == 0) onCancel() else { step = 0; pinInput = "" }
                    }.padding(vertical = 4.dp),
                )
                if (step == 0) {
                    Text(
                        text = if (canAfford) "CONTINUE >" else "EARN COINS",
                        color = if (canAfford) colors.ink else colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.clickable {
                            if (canAfford) { step = 1; pinInput = "" } else onOpenQuests()
                        }.padding(vertical = 4.dp),
                    )
                } else {
                    Text(
                        text = "NOT NOW",
                        color = colors.muted,
                        fontFamily = LcdMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.clickable(onClick = onCancel).padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * Concept-style T9 Random Code Gate for non-Vault / non-essential apps:
 * Shows a random 4, 6, or 8-digit number (configurable in Settings -> Focus) to type on the T9 keypad.
 * Works even when zero apps are locked in Vault.
 */
@Composable
fun SmarterCodeGateView(
    appLabel: String,
    appPkg: String,
    codeLength: Int,
    colors: SmarterLcdColors,
    onPassed: () -> Unit,
    onCancel: () -> Unit,
) {
    val len = codeLength.coerceIn(4, 8)
    val targetCode = remember(appPkg, len) {
        buildString {
            repeat(len) { append(kotlin.random.Random.nextInt(0, 10)) }
        }
    }
    var typed by remember(targetCode) { mutableStateOf("") }
    var wrongFlash by remember { mutableStateOf(false) }

    LaunchedEffect(typed, targetCode) {
        if (typed.length == targetCode.length) {
            if (typed == targetCode) {
                delay(120)
                onPassed()
            } else {
                wrongFlash = true
                delay(240)
                typed = ""
                wrongFlash = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LcdInvertedPill("MINDFUL GATE", colors)
            Text("$len DIGITS", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LcdPixelAppGlyph(label = appLabel, pkg = appPkg, colors = colors, modifier = Modifier.size(32.dp))
            Text(
                text = appLabel,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (wrongFlash) "TRY AGAIN" else "TYPE THIS CODE TO OPEN",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, colors.ink)
                .padding(3.dp)
                .border(1.dp, colors.border)
                .padding(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(colors.pillBg)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = targetCode.toCharArray().joinToString(" "),
                        color = colors.pillFg,
                        fontFamily = LcdMono,
                        fontSize = if (len > 6) 18.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in targetCode.indices) {
                        val ch = typed.getOrNull(i)?.toString() ?: ""
                        Box(
                            modifier = Modifier
                                .size(width = if (len > 6) 28.dp else 34.dp, height = 40.dp)
                                .border(if (i < typed.length) 1.5.dp else 1.dp, if (i < typed.length) colors.ink else colors.border),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ch,
                                color = colors.ink,
                                fontFamily = LcdMono,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmarterT9Keypad(
                colors = colors,
                onDigit = { digit -> if (typed.length < targetCode.length) typed += digit },
                onDelete = { if (typed.isNotEmpty()) typed = typed.dropLast(1) },
                onClear = { typed = "" },
            )
            Spacer(Modifier.height(2.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "NOT NOW",
                    color = colors.ink,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.clickable(onClick = onCancel).padding(vertical = 4.dp),
                )
                Text(
                    text = "${typed.length}/$len",
                    color = colors.muted,
                    fontFamily = LcdMono,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

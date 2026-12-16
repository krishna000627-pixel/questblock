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
        "message" in lower || "sms" in lower || "mms" in lower || "whatsapp" in lower || "telegram" in lower || "signal" in lower || "chat" in lower -> "messages"
        "phone" in lower || "dialer" in lower || "telecom" in lower || "call" in lower -> "phone"
        "contact" in lower -> "contacts"
        "chrome" in lower || "browser" in lower || "firefox" in lower || "brave" in lower || "edge" in lower || "opera" in lower || "duckduckgo" in lower -> "browser"
        "gmail" in lower || "mail" in lower || "outlook" in lower -> "mail"
        "calendar" in lower -> "calendar"
        "clock" in lower || "alarm" in lower || "timer" in lower -> "clock"
        "music" in lower || "spotify" in lower || "audio" in lower || "podcast" in lower -> "music"
        "note" in lower || "keep" in lower || "memo" in lower || "docs" in lower || "pdf" in lower || "reader" in lower || "journal" in lower -> "notes"
        "calc" in lower -> "calc"
        "gallery" in lower || "photo" in lower -> "gallery"
        "maps" in lower || "navigation" in lower || "waze" in lower -> "maps"
        "setting" in lower -> "settings"
        "file" in lower || "drive" in lower || "folder" in lower -> "files"
        "youtube" in lower || "video" in lower || "vlc" in lower -> "video"
        "play" in lower || "store" in lower || "vending" in lower || "shop" in lower -> "store"
        "snake" in lower || "brick" in lower || "game" in lower -> "game"
        "questblock" in lower || "focus" in lower -> "questblock"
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
            "game" -> {
                px(1, 3, 10, 1); px(1, 4, 1, 5); px(10, 4, 1, 5); px(1, 9, 10, 1)
                px(3, 6, 3, 1); px(4, 5, 1, 3); px(8, 5, 1, 1); px(7, 7, 1, 1)
            }
            "questblock" -> {
                px(2, 2, 8, 1); px(2, 3, 1, 5); px(9, 3, 1, 5); px(3, 8, 1, 1); px(8, 8, 1, 1); px(4, 9, 4, 1)
                px(5, 4, 2, 3)
            }
        }
    }
}

/**
 * Retro LCD Vault Blocker Gate:
 * 1. Asks how many minutes you want (5m / 15m / 30m / 60m or -/+ 5m)
 * 2. Calculates the exact Coins (PTS) cost
 * 3. Displays that exact coin number and requires typing it on the T9 keypad to pay & unlock.
 */
@Composable
fun SmarterCoinPayGateView(
    appLabel: String,
    appPkg: String,
    todayMinutes: Int,
    blocks: Int,
    costCoins: Int,
    playerCoins: Int,
    surchargePct: Int,
    paying: Boolean,
    statusMsg: String?,
    colors: SmarterLcdColors,
    onChangeBlocks: (Int) -> Unit,
    onConfirmPay: () -> Unit,
    onCancel: () -> Unit,
    onOpenQuests: () -> Unit,
) {
    val targetStr = costCoins.coerceAtLeast(0).toString()
    val canAfford = playerCoins >= costCoins
    var typed by remember(targetStr) { mutableStateOf("") }
    var wrongFlash by remember { mutableStateOf(false) }

    LaunchedEffect(typed, targetStr, canAfford, paying) {
        if (!paying && typed.length == targetStr.length && targetStr.isNotEmpty()) {
            if (typed == targetStr) {
                if (canAfford) {
                    onConfirmPay()
                } else {
                    wrongFlash = true
                    delay(300)
                    typed = ""
                    wrongFlash = false
                }
            } else {
                wrongFlash = true
                delay(240)
                typed = ""
                wrongFlash = false
            }
        }
    }

    val keys = listOf(
        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("CLR" to "", "0" to "", "DEL" to ""),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top status bar: VAULT LOCK + Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LcdInvertedPill("VAULT LOCK", colors)
            Text(
                text = "BAL: $playerCoins COINS",
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // App identity + today's usage
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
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
                text = "${todayMinutes}m today" + if (surchargePct > 0) " · +$surchargePct% routine" else "",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 11.sp,
            )
        }

        // Minutes selector -> Live calculated Coins
        LcdFrameBox(colors = colors, padding = 10.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("HOW MANY MIN?", color = colors.muted, fontFamily = LcdMono, fontSize = 10.sp, letterSpacing = 1.sp)
                Text("${blocks * 5} MIN = $costCoins COINS", color = colors.ink, fontFamily = LcdMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LcdToggleBadge("-", false, colors, { if (blocks > 1) onChangeBlocks(blocks - 1) }, Modifier.width(36.dp).height(32.dp))
                listOf(1 to "5m", 3 to "15m", 6 to "30m", 12 to "60m").forEach { (b, lbl) ->
                    LcdToggleBadge(lbl, blocks == b, colors, { onChangeBlocks(b) }, Modifier.weight(1f).height(32.dp))
                }
                LcdToggleBadge("+", false, colors, { if (blocks < 24) onChangeBlocks(blocks + 1) }, Modifier.width(36.dp).height(32.dp))
            }
        }

        // Type exact calculated coin number to pay
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val promptText = when {
                paying -> "UNLOCKING..."
                !statusMsg.isNullOrBlank() -> statusMsg.uppercase()
                !canAfford -> "NEED $costCoins COINS (HAVE $playerCoins)"
                wrongFlash -> "TYPE $targetStr TO PAY"
                else -> "TYPE COIN AMOUNT TO PAY"
            }
            Text(
                text = promptText,
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
            )
            Box(
                modifier = Modifier
                    .background(colors.pillBg)
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                Text(
                    text = targetStr.toCharArray().joinToString(" "),
                    color = colors.pillFg,
                    fontFamily = LcdMono,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in targetStr.indices) {
                    val ch = typed.getOrNull(i)?.toString() ?: ""
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(34.dp),
                    ) {
                        Text(
                            text = ch,
                            color = colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.height(24.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (i < typed.length) colors.ink else colors.border),
                        )
                    }
                }
            }
        }

        // T9 keypad + bottom soft keys
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { (num, sub) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .border(1.dp, colors.border)
                                .clickable(enabled = !paying && canAfford) {
                                    when (num) {
                                        "CLR" -> typed = ""
                                        "DEL" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
                                        else -> if (typed.length < targetStr.length) typed += num
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (num == "DEL") "<X" else num,
                                    color = if (canAfford) colors.ink else colors.muted,
                                    fontFamily = LcdMono,
                                    fontSize = if (num == "CLR" || num == "DEL") 12.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (sub.isNotEmpty()) {
                                    Text(sub, color = colors.muted, fontFamily = LcdMono, fontSize = 8.sp, letterSpacing = 0.8.sp)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.clickable(onClick = onCancel).padding(vertical = 2.dp)) {
                    Text("NOT NOW", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(2.dp))
                    Box(Modifier.width(52.dp).height(3.dp).background(colors.ink))
                }
                if (!canAfford) {
                    Column(modifier = Modifier.clickable(onClick = onOpenQuests).padding(vertical = 2.dp)) {
                        Text("EARN COINS", color = colors.ink, fontFamily = LcdMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Spacer(Modifier.height(2.dp))
                        Box(Modifier.width(68.dp).height(3.dp).background(colors.ink))
                    }
                }
            }
        }
    }
}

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
import kotlin.random.Random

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
    modifier: Modifier = Modifier.size(32.dp),
) {
    val lower = (label + " " + pkg).lowercase()
    Canvas(modifier = modifier) {
        val u = size.minDimension / 12f
        fun px(x: Int, y: Int, w: Int = 1, h: Int = 1) {
            drawRect(colors.ink, Offset(x * u, y * u), Size(w * u, h * u))
        }
        when {
            "camera" in lower -> {
                px(4, 2, 4, 1); px(1, 3, 10, 1); px(1, 4, 1, 6); px(10, 4, 1, 6); px(1, 9, 10, 1)
                px(5, 5, 2, 1); px(4, 6, 1, 2); px(7, 6, 1, 2); px(5, 8, 2, 1)
            }
            "message" in lower || "sms" in lower || "chat" in lower || "whatsapp" in lower -> {
                px(1, 2, 10, 1); px(1, 3, 1, 5); px(10, 3, 1, 5); px(1, 8, 3, 1); px(6, 8, 5, 1)
                px(3, 9, 1, 2); px(4, 9, 2, 1)
                px(3, 4, 6, 1); px(3, 6, 4, 1)
            }
            "phone" in lower || "dialer" in lower || "call" in lower -> {
                px(2, 3, 8, 2); px(1, 4, 2, 2); px(9, 4, 2, 2)
                px(4, 6, 4, 1); px(3, 7, 6, 3)
            }
            "snake" in lower || "game" in lower -> {
                px(1, 3, 10, 1); px(1, 4, 1, 5); px(10, 4, 1, 5); px(1, 9, 10, 1)
                px(3, 6, 3, 1); px(4, 5, 1, 3); px(8, 5, 1, 1); px(7, 7, 1, 1)
            }
            "questblock" in lower -> {
                px(2, 2, 8, 1); px(2, 3, 1, 5); px(9, 3, 1, 5); px(3, 8, 1, 1); px(8, 8, 1, 1); px(4, 9, 4, 1)
                px(5, 4, 2, 3)
            }
            else -> {
                // Crisp monochrome letter monogram inside a pixel frame
                px(1, 1, 10, 1); px(1, 10, 10, 1); px(1, 2, 1, 8); px(10, 2, 1, 8)
                px(4, 4, 4, 4)
            }
        }
    }
}

/**
 * SmarterPhone "TYPE THIS CODE" Mindful Friction Gate with authentic T9 numeric keypad.
 * Reusable in both LauncherActivity (before non-essential apps) and BlockActivity.
 */
@Composable
fun SmarterCodeGateView(
    appLabel: String,
    appPkg: String,
    todayMinutes: Int,
    codeLength: Int,
    colors: SmarterLcdColors,
    onPassed: () -> Unit,
    onCancel: () -> Unit,
) {
    val len = if (codeLength in listOf(4, 6, 8)) codeLength else 4
    val targetCode = remember(appPkg, len) {
        buildString { repeat(len) { append(Random.nextInt(0, 10)) } }
    }
    var typed by remember(targetCode) { mutableStateOf("") }
    var wrongFlash by remember { mutableStateOf(false) }

    LaunchedEffect(typed) {
        if (typed.length == len) {
            if (typed == targetCode) {
                onPassed()
            } else {
                wrongFlash = true
                kotlinx.coroutines.delay(220)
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
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top app identity + today's usage
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 18.dp),
        ) {
            LcdPixelAppGlyph(label = appLabel, pkg = appPkg, colors = colors, modifier = Modifier.size(34.dp))
            Text(
                text = appLabel,
                color = colors.ink,
                fontFamily = LcdMono,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${todayMinutes}m today",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 12.sp,
            )
        }

        // Center code prompt + underline slots
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (wrongFlash) "TRY AGAIN" else "TYPE THIS CODE",
                color = colors.muted,
                fontFamily = LcdMono,
                fontSize = 11.sp,
                letterSpacing = 1.6.sp,
            )
            Box(
                modifier = Modifier
                    .background(colors.pillBg)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = targetCode.toCharArray().joinToString(" "),
                    color = colors.pillFg,
                    fontFamily = LcdMono,
                    fontSize = if (len <= 4) 22.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in 0 until len) {
                    val ch = typed.getOrNull(i)?.toString() ?: ""
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(if (len <= 4) 36.dp else 24.dp),
                    ) {
                        Text(
                            text = ch,
                            color = colors.ink,
                            fontFamily = LcdMono,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.height(26.dp),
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

        // Bottom T9 keypad + NOT NOW soft-key
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (num, sub) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .border(1.dp, colors.border)
                                .clickable {
                                    when (num) {
                                        "CLR" -> typed = ""
                                        "DEL" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
                                        else -> if (typed.length < len) typed += num
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (num == "DEL") "<X" else num,
                                    color = colors.ink,
                                    fontFamily = LcdMono,
                                    fontSize = if (num == "CLR" || num == "DEL") 13.sp else 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                if (sub.isNotEmpty()) {
                                    Text(
                                        text = sub,
                                        color = colors.muted,
                                        fontFamily = LcdMono,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.Start,
            ) {
                Column(
                    modifier = Modifier.clickable(onClick = onCancel).padding(vertical = 4.dp),
                ) {
                    Text(
                        text = "NOT NOW",
                        color = colors.ink,
                        fontFamily = LcdMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.width(56.dp).height(3.dp).background(colors.ink))
                }
            }
        }
    }
}

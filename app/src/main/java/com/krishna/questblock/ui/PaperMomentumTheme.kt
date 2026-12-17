package com.krishna.questblock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Paper Momentum design system (crisp paper-white canvas, ink active slabs,
 * terracotta secondary accent, electric lime reserved for completed states).
 * Gated behind Flags.get("ui_redesign_paper").
 */
object PaperMomentumColors {
    val Bg = Color(0xFFF6F4EF)
    val BgTop = Color(0xFFFAF9F5)
    val Card = Color(0xFFFFFFFF)
    val CardMuted = Color(0xFFF4F2EC)
    val Border = Color(0x1F18181B)
    val Ink = Color(0xFF161618)
    val Muted = Color(0xFF686870)
    val Terracotta = Color(0xFFC96A4A)
    val Lime = Color(0xFF65A30D)
    val LimeMid = Color(0xFFA3E635)
    val LimeSoft = Color(0xFFECFCCB)
    val LimeLight = Color(0xFFD9F99D)
}

@Composable
fun PaperMomentumCard(
    modifier: Modifier = Modifier,
    paddingDp: Int = 15,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(PaperMomentumColors.Card)
            .border(1.dp, PaperMomentumColors.Border, RoundedCornerShape(20.dp))
            .padding(paddingDp.dp),
        content = content,
    )
}

@Composable
fun PaperMomentumPill(
    text: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (accent) PaperMomentumColors.Ink else PaperMomentumColors.CardMuted)
            .border(1.dp, if (accent) Color.Transparent else PaperMomentumColors.Border, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text.uppercase(),
            color = if (accent) PaperMomentumColors.BgTop else PaperMomentumColors.Ink,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
        )
    }
}

@Composable
fun PaperMomentumKpiTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PaperMomentumColors.Card)
            .border(1.dp, PaperMomentumColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = value,
            color = PaperMomentumColors.Ink,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
        )
        Text(
            text = label,
            color = PaperMomentumColors.Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun PaperMomentumQuestRow(
    title: String,
    meta: String,
    rewardLabel: String,
    done: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (done) PaperMomentumColors.LimeSoft else PaperMomentumColors.CardMuted)
            .border(1.dp, if (done) PaperMomentumColors.Lime.copy(alpha = 0.4f) else PaperMomentumColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (done) PaperMomentumColors.Lime else Color.Transparent)
                .border(1.5.dp, if (done) PaperMomentumColors.Lime else PaperMomentumColors.Muted, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = PaperMomentumColors.Ink.copy(alpha = if (done) 0.7f else 1f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                color = PaperMomentumColors.Muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = rewardLabel,
            color = if (done) PaperMomentumColors.Lime else PaperMomentumColors.Terracotta,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun PaperMomentumHeatmap(
    levels: List<Int>,
    modifier: Modifier = Modifier,
) {
    val cols = 10
    val rows = (levels.size + cols - 1) / cols
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0 until cols) {
                    val idx = r * cols + c
                    val lvl = levels.getOrNull(idx) ?: 0
                    val bg = when {
                        lvl >= 3 -> PaperMomentumColors.Lime
                        lvl == 2 -> PaperMomentumColors.LimeMid
                        lvl == 1 -> PaperMomentumColors.LimeLight
                        else -> PaperMomentumColors.CardMuted
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(bg),
                    )
                }
            }
        }
    }
}

data class PaperNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun PaperMomentumBottomBar(
    items: List<PaperNavItem>,
    activeRoute: String,
    onSelect: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.96f))
            .navigationBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(PaperMomentumColors.Border))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val sel = activeRoute == item.route
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) PaperMomentumColors.Ink else Color.Transparent)
                        .clickable { onSelect(item.route) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (sel) PaperMomentumColors.BgTop else PaperMomentumColors.Muted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        color = if (sel) PaperMomentumColors.BgTop else PaperMomentumColors.Muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
